package dev.tonatiuham.dotmark.widget

import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.domain.settings.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/** Pushes the widget's current content to the launcher. */
fun interface WidgetUpdater {
    suspend fun refresh()
}

/** Signature only (RED): it does not refresh yet. */
class WidgetRefresher(
    private val state: Flow<RepositoryState>,
    private val settings: Flow<AppSettings>,
    private val updater: WidgetUpdater,
) {
    fun start(scope: CoroutineScope): Job = scope.launch { }
}
