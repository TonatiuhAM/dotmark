package dev.tonatiuham.dotmark.data

import java.nio.file.Path
import java.util.concurrent.CopyOnWriteArrayList

/** Test double of [FileWatcher]: records every start and stop and delivers [emit] only while started. */
class FakeFileWatcher : FileWatcher {
    data class Start(val directory: Path, val fileName: String)

    val starts = CopyOnWriteArrayList<Start>()

    @Volatile
    var stops = 0
        private set

    @Volatile
    private var callback: ((String?) -> Unit)? = null

    val isStarted: Boolean get() = callback != null

    /** Runs once, the next time a watch is being set: the one there was is gone and the new one does not see anything yet. */
    @Volatile
    var whileBeingSet: (() -> Unit)? = null

    override fun start(directory: Path, fileName: String, onEvent: (name: String?) -> Unit) {
        callback = null
        starts += Start(directory, fileName)
        whileBeingSet?.let {
            whileBeingSet = null
            it()
        }
        callback = onEvent
    }

    override fun stop() {
        stops++
        callback = null
    }

    /** Delivers an event with [name] (null = the watched file itself) when a watch is active; otherwise nothing. */
    fun emit(name: String?) {
        callback?.invoke(name)
    }
}
