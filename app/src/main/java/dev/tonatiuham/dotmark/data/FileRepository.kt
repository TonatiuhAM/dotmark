package dev.tonatiuham.dotmark.data

import dev.tonatiuham.dotmark.core.action.Action
import dev.tonatiuham.dotmark.core.action.AnchoredAction
import dev.tonatiuham.dotmark.core.action.BatchAction
import dev.tonatiuham.dotmark.core.action.ConflictResolver
import dev.tonatiuham.dotmark.core.action.DiscardInfo
import dev.tonatiuham.dotmark.core.action.DiscardReason
import dev.tonatiuham.dotmark.core.action.EditAction
import dev.tonatiuham.dotmark.core.action.InsertAction
import dev.tonatiuham.dotmark.core.action.Resolution
import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.nio.file.InvalidPathException
import java.nio.file.NoSuchFileException
import java.nio.file.Paths
import java.util.WeakHashMap

/**
 * The single owner of the active file (spec 04, spec 02 section 4). Every public function runs inside one [Mutex]
 * in the repository's own [scope], so reads and writes are serialized and a cancelled caller never leaves a write
 * half done. Blocking file work runs on [ioDispatcher] (through [scope]), never on the caller's thread.
 *
 * [debounceMillis] (250 ms) is a flagged assumption of the research (A4) to confirm on the device.
 *
 * While observing (between [startObserving] and [stopObserving]) one [FileWatcher] watches the active file and its
 * directory. Its callback only enqueues the event name; a consumer coroutine coalesces bursts after [debounceMillis]
 * and refreshes under the same mutex, so the repository's own writes are recognized by fingerprint and publish
 * nothing (spec 04 section 3.7).
 *
 * Between the re-read of a write and its rename there is no suspension point: the helpers below are plain
 * functions and never take the lock (the mutex is not reentrant). Nothing here logs or exposes journal content.
 */
class FileRepository(
    private val ops: FileOps,
    private val prefs: PreferencesStore,
    private val permission: PermissionChecker,
    private val watcher: FileWatcher,
    ioDispatcher: CoroutineDispatcher,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + ioDispatcher),
    private val debounceMillis: Long = 250,
) {
    private val mutex = Mutex()
    private val writer = AtomicWriter(ops)

    private val _state = MutableStateFlow<RepositoryState>(RepositoryState.Loading)
    val state: StateFlow<RepositoryState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<RepositoryEvent>(extraBufferCapacity = EVENT_BUFFER)
    val events: SharedFlow<RepositoryEvent> = _events.asSharedFlow()

    private val _conflictFiles = MutableStateFlow<List<String>>(emptyList())
    val conflictFiles: StateFlow<List<String>> = _conflictFiles.asStateFlow()

    private val _recentFiles = MutableStateFlow<List<RecentFile>>(emptyList())
    val recentFiles: StateFlow<List<RecentFile>> = _recentFiles.asStateFlow()

    // Guarded by [mutex].
    private var activePath: String? = null
    private var lastFingerprint: String? = null
    private var observing = false
    private var watchEvents: Channel<String?>? = null
    private var consumer: Job? = null

    /**
     * The path of the file each model this repository handed out was read from or written to (review CR-01). Every model
     * the app plans an action on comes from here ([state] or a [WriteOutcome.Written]), so a write planned on a model can be
     * told apart from the active file. Weak keys: an entry goes when nothing holds its model any more. [JournalModel] has
     * identity equality, so two equal files never share an entry.
     */
    private val sources = WeakHashMap<JournalModel, String>()

    /** Loads the stored active file and the recents (spec 04 section 3.1 step 5: permission is checked here too). */
    suspend fun start() {
        serialized {
            activePath = prefs.activeFile()
            lastFingerprint = null
            publishRecents()
            if (observing) restartWatcherLocked()
            loadLocked(cleanOrphanTemp = true)
        }
    }

    /** Makes [path] the active file (it also goes to the top of the recents) and reads it. */
    suspend fun setActiveFile(path: String) {
        serialized {
            prefs.useFile(path)
            activePath = path
            lastFingerprint = null
            publishRecents()
            if (observing) restartWatcherLocked()
            loadLocked(cleanOrphanTemp = true)
        }
    }

    /** Re-reads the active file. Publishes only when the fingerprint changed. */
    suspend fun refresh() {
        serialized {
            loadLocked()
            publishRecents()
        }
    }

    /**
     * Starts watching the active file and its directory for external changes (SYNC-05, spec 04 section 3.7), and then
     * re-reads it as [refresh] does: nothing tells of a change that came before the watch. The app calls it when it
     * enters the foreground (Phase 4); nothing is watched otherwise, there is no background service (ADR-062).
     */
    suspend fun startObserving() {
        serialized {
            observing = true
            endConsumerLocked()
            val events = Channel<String?>(Channel.UNLIMITED)
            watchEvents = events
            consumer = scope.launch { consume(events) }
            armWatcherLocked()
            loadLocked()
            publishRecents()
        }
    }

    /** Stops watching and discards pending events; called when the app leaves the foreground (ADR-062). */
    suspend fun stopObserving() {
        serialized {
            observing = false
            endConsumerLocked()
            watcher.stop()
        }
    }

    /** Whether [path] exists now; false for a path the filesystem cannot even represent. Reads nothing and changes no state. */
    suspend fun fileExists(path: String): Boolean = serialized {
        try {
            ops.exists(Paths.get(path))
        } catch (_: InvalidPathException) {
            false
        }
    }

    /**
     * Reads which recents exist again and publishes them (spec 04 section 3.2: a recent that no longer exists is marked
     * unavailable). Reads no journal and changes no other state.
     */
    suspend fun refreshRecents() {
        serialized { publishRecents() }
    }

    /** Removes [path] from the recents only (spec 04 section 3.2); the active file is not changed. */
    suspend fun removeRecent(path: String) {
        serialized {
            prefs.removeRecent(path)
            publishRecents()
        }
    }

    /**
     * Writes [action], planned on [plannedOn], through the full pipeline (spec 04 section 3.4): permission, re-read,
     * conflict policy on the fresh model, apply on the fresh document, hidden temp + atomic rename, new fingerprint stored
     * before the mutex is released. [plannedOn] must be a model this repository handed out: the action is written only
     * when the file that model was read from is still the active file (review CR-01).
     */
    suspend fun write(action: Action, plannedOn: JournalModel): WriteOutcome = serialized { writeLocked(action, sources[plannedOn]) }

    /**
     * Writes [action], planned while [plannedOn] was the active file (an insertion that has no model of its own, such as
     * a new entry from the composer), through the same pipeline as the other overload.
     */
    suspend fun write(action: Action, plannedOn: String): WriteOutcome = serialized { writeLocked(action, plannedOn) }

    /**
     * The active file is checked first, under the same lock as the write: an action planned on another file (the user
     * switched files between acting and this write, review CR-01) is refused before anything is read or written. The
     * refusal goes through the discard of spec 04 section 3.5: the target is not in the active file ("Ya no existe").
     */
    private fun writeLocked(action: Action, plannedOn: String?): WriteOutcome {
        val path = activePath ?: return WriteOutcome.NotWritable(NotWritableReason.NO_FILE)
        if (plannedOn != path) {
            val info = DiscardInfo(action.attempted, plannedLines(action), null, DiscardReason.TARGET_GONE)
            _events.tryEmit(RepositoryEvent.ActionDiscarded(info))
            return WriteOutcome.Discarded(info)
        }
        val fresh = when (val read = loadLocked()) {
            is ReadResult.Ok -> read.loaded
            is ReadResult.Unreadable -> return WriteOutcome.NotWritable(read.reason)
        }
        val ready = when (val resolution = ConflictResolver.resolve(action, fresh.model)) {
            is Resolution.Discarded -> {
                _events.tryEmit(RepositoryEvent.ActionDiscarded(resolution.info))
                return WriteOutcome.Discarded(resolution.info, fresh.model)
            }
            Resolution.NoChange -> return WriteOutcome.NoChange
            is Resolution.Rejected -> return WriteOutcome.Rejected(resolution.reason)
            is Resolution.Ready -> resolution
        }
        val applied = when (val result = EditApplier.apply(fresh.model.document, ready.edit)) {
            is ApplyResult.Applied -> result
            is ApplyResult.Rejected -> return WriteOutcome.Failed("EditApplier")
        }
        val newBytes = LosslessCodec.write(applied.document)
        try {
            writer.write(Paths.get(path), newBytes)
        } catch (failure: IOException) {
            return WriteOutcome.Failed(failure.javaClass.simpleName)
        }
        val fingerprint = Fingerprint.of(newBytes)
        val model = JournalParser.parse(applied.document)
        sources[model] = path
        lastFingerprint = fingerprint
        _state.value = RepositoryState.Loaded(path, fingerprint, model)
        _events.tryEmit(RepositoryEvent.Written(path, fingerprint))
        return WriteOutcome.Written(fingerprint, model, applied.inverse, ready.warnings)
    }

    /** "Como estaba" of a refused action: the lines it was anchored on in its own file (none for an insertion or an undo). */
    private fun plannedLines(action: Action): List<String> = when (action) {
        is AnchoredAction -> action.anchor.block
        is BatchAction -> action.anchors.flatMap { it.block }
        is EditAction, is InsertAction -> emptyList()
    }

    private sealed interface ReadResult {
        data class Ok(val loaded: RepositoryState.Loaded) : ReadResult

        data class Unreadable(val reason: NotWritableReason) : ReadResult
    }

    /**
     * Permission check, then a read of the active file (every start, refresh, read and write asks the system anew,
     * so a revocation shows up on the next call). Also lists the conflict names of the active file. With
     * [cleanOrphanTemp] (start and active-file change only, D-14) the active file's own orphan temp is removed
     * once permission is known to be granted and before the read; nothing else is ever deleted.
     */
    private fun loadLocked(cleanOrphanTemp: Boolean = false): ReadResult {
        val path = activePath
        if (path == null) {
            _state.value = RepositoryState.NoFile
            _conflictFiles.value = emptyList()
            return ReadResult.Unreadable(NotWritableReason.NO_FILE)
        }
        if (!permission.hasAllFilesAccess()) {
            _state.value = RepositoryState.NoPermission
            _conflictFiles.value = emptyList()
            return ReadResult.Unreadable(NotWritableReason.NO_PERMISSION)
        }
        if (cleanOrphanTemp) removeOrphanTemp(path)
        val result = readLocked(path)
        _conflictFiles.value = conflictNamesOf(path)
        return result
    }

    /** A temp left by a crashed write of [path] is deleted; a failure to delete it must not block reading. */
    private fun removeOrphanTemp(path: String) {
        try {
            writer.cleanupOrphan(Paths.get(path))
        } catch (_: IOException) {
            // the leftover stays; the next write deletes it before creating its own temp
        }
    }

    /** Names only (spec 04 section 3.8): a failing listing means no conflicts are known. */
    private fun conflictNamesOf(path: String): List<String> {
        val file = Paths.get(path)
        val directory = file.parent ?: return emptyList()
        return try {
            SyncConflictMatcher.conflictsIn(file.fileName.toString(), ops.list(directory))
        } catch (_: IOException) {
            emptyList()
        }
    }

    // ---- observer (all of it under [mutex] except the consumer's wait) ------------------------------------------

    private fun endConsumerLocked() {
        consumer?.cancel()
        consumer = null
        watchEvents?.close()
        watchEvents = null
    }

    /** Watches the directory and the file; the callback only enqueues the name (no I/O on the observer thread). */
    private fun armWatcherLocked() {
        val events = watchEvents ?: return
        val file = activePath?.let { Paths.get(it) } ?: return
        val directory = file.parent ?: return
        val name = file.fileName?.toString() ?: return
        watcher.start(directory, name) { eventName -> events.trySend(eventName) }
    }

    /**
     * A replaced inode is no longer watched, so the watch is dropped and set again (RESEARCH Pitfall 3). Nothing tells of a
     * change in between, so it is always before a read of the file: that one has every change until then, and the watch
     * tells of the later ones.
     */
    private fun restartWatcherLocked() {
        watcher.stop()
        armWatcherLocked()
    }

    /** Waits for the first event, lets the burst settle for [debounceMillis], then handles it as one batch. */
    private suspend fun consume(events: Channel<String?>) {
        for (first in events) {
            delay(debounceMillis)
            val batch = ArrayList<String?>()
            batch += first
            while (true) {
                val next = events.tryReceive()
                if (!next.isSuccess) break
                batch += next.getOrNull()
            }
            mutex.withLock { refreshForEventsLocked(batch) }
        }
    }

    /**
     * Names are only compared, never opened (spec 04 section 3.8): the active file (or a null name from the file
     * watch) triggers the read and a re-arm; a conflict name of the active file recomputes the conflict list through
     * the same read; temp names and unrelated files are ignored. The read comes after the re-arm and publishes only when
     * the fingerprint changed, so an own write publishes nothing.
     */
    private fun refreshForEventsLocked(batch: List<String?>) {
        if (!observing) return
        val file = activePath?.let { Paths.get(it) } ?: return
        val name = file.fileName?.toString() ?: return
        val namesActiveFile = batch.any { it == null || it == name }
        val relevant = namesActiveFile || batch.any { it != null && SyncConflictMatcher.matches(name, it) }
        if (!relevant) return
        if (namesActiveFile) restartWatcherLocked()
        loadLocked()
    }

    private suspend fun publishRecents() {
        _recentFiles.value = prefs.recents().map { RecentFile(it, ops.exists(Paths.get(it))) }
    }

    /** Reads [path], publishes the state when the fingerprint changed and returns what was read. */
    private fun readLocked(path: String): ReadResult {
        val bytes = try {
            ops.read(Paths.get(path))
        } catch (_: NoSuchFileException) {
            _state.value = RepositoryState.NotFound(path)
            return ReadResult.Unreadable(NotWritableReason.NOT_FOUND)
        } catch (_: IOException) {
            _state.value = RepositoryState.ReadFailed(path)
            return ReadResult.Unreadable(NotWritableReason.READ_FAILED)
        }
        val fingerprint = Fingerprint.of(bytes)
        val previous = lastFingerprint
        lastFingerprint = fingerprint
        val current = _state.value
        if (current is RepositoryState.Loaded && current.path == path && current.fingerprint == fingerprint) {
            return ReadResult.Ok(current)
        }
        if (previous != null && previous != fingerprint) {
            _events.tryEmit(RepositoryEvent.ExternalChange(path, fingerprint))
        }
        return when (val parsed = LosslessCodec.read(bytes)) {
            is ParseResult.ReadOnly -> {
                _state.value = RepositoryState.ReadOnly(path)
                ReadResult.Unreadable(NotWritableReason.READ_ONLY)
            }
            is ParseResult.Ok -> {
                val loaded = RepositoryState.Loaded(path, fingerprint, JournalParser.parse(parsed.document))
                sources[loaded.model] = path
                _state.value = loaded
                ReadResult.Ok(loaded)
            }
        }
    }

    private suspend fun <T> serialized(block: suspend () -> T): T =
        scope.async { mutex.withLock { block() } }.await()
}

// No companion object on purpose: the repository has no global instance (one per process, wired in Phase 4).
private const val EVENT_BUFFER = 16
