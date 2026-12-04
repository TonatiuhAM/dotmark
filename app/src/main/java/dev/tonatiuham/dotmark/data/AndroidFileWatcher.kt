package dev.tonatiuham.dotmark.data

import android.os.FileObserver
import java.nio.file.Path

/**
 * [FileWatcher] over one `android.os.FileObserver` on the directory and the file (spec 04 section 3.7): Syncthing
 * replaces files by rename, which ends a watch on the old inode, so the directory is the reliable source and the
 * repository re-arms the watch after each event naming the file. The only class that uses `FileObserver`.
 *
 * The observer is kept in a field for the whole watch: the framework holds observers weakly, and a collected one
 * silently stops delivering events. The callback runs on the platform's observer thread and only forwards the name:
 * no I/O, parsing or logging happens there.
 */
class AndroidFileWatcher : FileWatcher {
    private var observer: FileObserver? = null

    @Synchronized
    override fun start(directory: Path, fileName: String, onEvent: (name: String?) -> Unit) {
        stop()
        val files = listOf(directory.toFile(), directory.resolve(fileName).toFile())
        val forward = onEvent
        val created = object : FileObserver(files, MASK) {
            override fun onEvent(event: Int, path: String?) {
                // inotify adds flag bits (for example IN_ISDIR) that the framework does not strip.
                if (event and ALL_EVENTS != 0) forward(path)
            }
        }
        observer = created
        created.startWatching()
    }

    @Synchronized
    override fun stop() {
        observer?.stopWatching()
        observer = null
    }

    companion object {
        const val MASK: Int = FileObserver.CLOSE_WRITE or FileObserver.MOVED_TO or FileObserver.MOVED_FROM or
            FileObserver.CREATE or FileObserver.DELETE or FileObserver.DELETE_SELF or FileObserver.MOVE_SELF
    }
}
