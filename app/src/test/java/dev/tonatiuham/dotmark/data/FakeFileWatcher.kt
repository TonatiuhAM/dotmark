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

    override fun start(directory: Path, fileName: String, onEvent: (name: String?) -> Unit) {
        starts += Start(directory, fileName)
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
