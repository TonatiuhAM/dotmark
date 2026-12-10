package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.action.EditAction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The undoable actions (D-07, ADR-138, ADR-240): only these push an entry. */
enum class UndoKind { COMPLETED, MIGRATED, CANCELLED, DELETED, CONVERTED_TO_NOTE, CONVERTED_TO_TASK }

/** One undo level: what was done and the recorded inverse, as an action anchored on the model it was written to. */
data class UndoEntry(val kind: UndoKind, val action: EditAction)

/** An entry taken off the stack together with the generation it was taken in. */
class PoppedEntry(val entry: UndoEntry, val generation: Long)

/**
 * Multi-level undo stack (D-08 to D-10, ADR-139 and ADR-141): newest first, at most [capacity] entries, the oldest
 * dropped on overflow. Ordering is the push order only; there are no timestamps. All mutations are guarded by one
 * lock; [top] mirrors the current head after every mutation so the UI can offer it. [generation] increments on
 * [clear], so a write that finishes after the file was switched cannot push an entry of the old file.
 */
class UndoStack(private val capacity: Int = 20) {
    private val lock = Any()
    private val entries = ArrayDeque<UndoEntry>()
    private var currentGeneration = 0L
    private val head = MutableStateFlow<UndoEntry?>(null)

    init {
        require(capacity > 0) { "capacity must be positive" }
    }

    val generation: Long get() = synchronized(lock) { currentGeneration }

    val size: Int get() = synchronized(lock) { entries.size }

    /** The current head, or null when empty. */
    val top: StateFlow<UndoEntry?> get() = head

    fun push(entry: UndoEntry) {
        synchronized(lock) { pushLocked(entry) }
    }

    /** Pushes only when no [clear] happened since [generation] was read; true when the entry was pushed. */
    fun pushIfGeneration(entry: UndoEntry, generation: Long): Boolean = synchronized(lock) {
        if (currentGeneration != generation) return@synchronized false
        pushLocked(entry)
        true
    }

    fun pop(): UndoEntry? = synchronized(lock) {
        val entry = entries.removeLastOrNull()
        head.value = entries.lastOrNull()
        entry
    }

    /**
     * Pops the newest entry and reads [generation] under the same lock, so a [clear] cannot fall between the two. The
     * entry may be put back with [pushIfGeneration] and the returned generation (a failed undo must not leak an entry
     * of the previous file into the current one).
     */
    fun popWithGeneration(): PoppedEntry? = synchronized(lock) {
        val entry = entries.removeLastOrNull() ?: return@synchronized null
        head.value = entries.lastOrNull()
        PoppedEntry(entry, currentGeneration)
    }

    fun peek(): UndoEntry? = synchronized(lock) { entries.lastOrNull() }

    fun clear() {
        synchronized(lock) {
            entries.clear()
            currentGeneration++
            head.value = null
        }
    }

    private fun pushLocked(entry: UndoEntry) {
        entries.addLast(entry)
        while (entries.size > capacity) entries.removeFirst()
        head.value = entry
    }
}
