package dev.tonatiuham.dotmark.data

import java.nio.file.Path

/**
 * The watch seam of the repository (spec 04 section 3.7, ADR-009): one watch over the active file and its
 * directory (Syncthing replaces files by rename, so the directory is the reliable source). It has no Android
 * import; the platform adapter is [AndroidFileWatcher] and tests use a fake.
 *
 * [onEvent] may be called from any thread and must only record the name: no I/O happens in the callback.
 */
interface FileWatcher {
    /**
     * Starts watching [directory] and the file [fileName] inside it, replacing any previous watch. [onEvent]
     * receives the name of the entry an event refers to, or null when the event names the watched file itself.
     */
    fun start(directory: Path, fileName: String, onEvent: (name: String?) -> Unit)

    /** Stops watching; no event is delivered afterwards. Calling it when nothing is watched does nothing. */
    fun stop()
}
