package dev.tonatiuham.dotmark.data

import dev.tonatiuham.dotmark.core.action.Action
import dev.tonatiuham.dotmark.core.action.ConflictResolver
import dev.tonatiuham.dotmark.core.action.Resolution
import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.nio.file.Paths

/**
 * The single owner of the active file (spec 04, spec 02 section 4). Every public function runs inside one [Mutex]
 * in the repository's own [scope], so reads and writes are serialized and a cancelled caller never leaves a write
 * half done. Blocking file work runs on [ioDispatcher] (through [scope]), never on the caller's thread.
 *
 * Between the re-read of a write and its rename there is no suspension point: the helpers below are plain
 * functions and never take the lock (the mutex is not reentrant). Nothing here logs or exposes journal content.
 */
class FileRepository(
    private val ops: FileOps,
    private val prefs: PreferencesStore,
    private val permission: PermissionChecker,
    ioDispatcher: CoroutineDispatcher,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + ioDispatcher),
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

    suspend fun start() {
        serialized { }
    }

    /** Makes [path] the active file (it also goes to the top of the recents) and reads it. */
    suspend fun setActiveFile(path: String) {
        serialized {
            prefs.useFile(path)
            activePath = path
            lastFingerprint = null
            readLocked()
        }
    }

    suspend fun refresh() {
        serialized { }
    }

    suspend fun removeRecent(path: String) {
        serialized { }
    }

    /**
     * Writes [action] through the full pipeline (spec 04 section 3.4): permission, re-read, conflict policy on the
     * fresh model, apply on the fresh document, hidden temp + atomic rename, new fingerprint stored before the
     * mutex is released.
     */
    suspend fun write(action: Action): WriteOutcome = serialized { writeLocked(action) }

    private fun writeLocked(action: Action): WriteOutcome {
        val path = activePath ?: return WriteOutcome.NotWritable(NotWritableReason.NO_FILE)
        if (!permission.hasAllFilesAccess()) {
            _state.value = RepositoryState.NoPermission
            return WriteOutcome.NotWritable(NotWritableReason.NO_PERMISSION)
        }
        val fresh = when (val read = readLocked()) {
            is ReadResult.Ok -> read.loaded
            is ReadResult.Unreadable -> return WriteOutcome.NotWritable(read.reason)
        }
        val ready = when (val resolution = ConflictResolver.resolve(action, fresh.model)) {
            is Resolution.Discarded -> {
                _events.tryEmit(RepositoryEvent.ActionDiscarded(resolution.info))
                return WriteOutcome.Discarded(resolution.info)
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
        lastFingerprint = fingerprint
        _state.value = RepositoryState.Loaded(path, fingerprint, model)
        _events.tryEmit(RepositoryEvent.Written(path, fingerprint))
        return WriteOutcome.Written(fingerprint, model, applied.inverse, ready.warnings)
    }

    private sealed interface ReadResult {
        data class Ok(val loaded: RepositoryState.Loaded) : ReadResult

        data class Unreadable(val reason: NotWritableReason) : ReadResult
    }

    /** Reads the active file, publishes the state when the fingerprint changed and returns what was read. */
    private fun readLocked(): ReadResult {
        val path = checkNotNull(activePath)
        val bytes = ops.read(Paths.get(path))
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
                _state.value = loaded
                ReadResult.Ok(loaded)
            }
        }
    }

    private suspend fun <T> serialized(block: suspend () -> T): T =
        scope.async { mutex.withLock { block() } }.await()

    private companion object {
        const val EVENT_BUFFER = 16
    }
}
