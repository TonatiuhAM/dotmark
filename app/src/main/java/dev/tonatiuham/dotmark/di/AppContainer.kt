package dev.tonatiuham.dotmark.di

import android.app.Application
import dev.tonatiuham.dotmark.data.AndroidFileWatcher
import dev.tonatiuham.dotmark.data.AndroidPermissionChecker
import dev.tonatiuham.dotmark.data.DataStorePreferencesStore
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.NioFileOps
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.PreferencesStore
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.EntryUseCases
import dev.tonatiuham.dotmark.domain.SystemClock
import dev.tonatiuham.dotmark.domain.TaskUseCases
import dev.tonatiuham.dotmark.domain.UndoStack
import dev.tonatiuham.dotmark.widget.WidgetDraw
import dev.tonatiuham.dotmark.widget.WidgetRefresher
import dev.tonatiuham.dotmark.widget.WidgetTicks
import dev.tonatiuham.dotmark.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

/**
 * The single wiring point (ARCH-02): the repository, the preferences, the permission checker, the clock and the use
 * cases. ViewModels reach them only through this class. [create] is the only place a [FileRepository] is built in
 * production code; the Android entry that owns the container is the application class (plan 04-22). [widgetUpdater]
 * draws the home-screen widget: [create] gives it [WidgetDraw], which returns once the launcher has the views, and starts
 * the [WidgetRefresher] on it (WID-03); by default it does nothing.
 */
class AppContainer(
    val repository: FileRepository,
    val preferences: PreferencesStore,
    val permission: PermissionChecker,
    val clock: Clock,
    val widgetUpdater: WidgetUpdater = WidgetUpdater {},
) {
    /** The undo stack lives with the process (D-10, ADR-141): it survives fold, screen and configuration changes. */
    val undoStack = UndoStack()
    val taskUseCases = TaskUseCases(repository, undoStack, clock)
    val entryUseCases = EntryUseCases(repository, undoStack, clock)

    /**
     * The widget's tick (WID-02, D-08): the app's own use case and pipeline, on an undo stack of its own. The widget offers
     * no undo, and the app's "Deshacer" must never undo a widget tick instead of the app's own last action (research A9).
     */
    val widgetTaskUseCases = TaskUseCases(repository, UndoStack(), clock)

    /** The keys of the widget rows being ticked now: their circle shows the done glyph and takes no tap (UI-SPEC P-15). */
    val widgetTicks = WidgetTicks()

    private val startMutex = Mutex()

    /**
     * Starts the repository when nothing has started it yet in this process (research Pitfall 3): a process the launcher
     * creates for the widget has a repository still Loading, since the app's own start runs in its ViewModel. It starts it
     * once, also when called concurrently, and does nothing once the repository has left Loading. It only reads.
     */
    suspend fun ensureStarted() {
        startMutex.withLock {
            if (repository.state.value == RepositoryState.Loading) repository.start()
        }
    }

    companion object {
        fun create(app: Application): AppContainer {
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            val preferences = DataStorePreferencesStore.create(
                File(app.filesDir, "datastore/dotmark.preferences_pb"),
                scope,
            )
            val permission = AndroidPermissionChecker()
            val repository = FileRepository(
                ops = NioFileOps(),
                prefs = preferences,
                permission = permission,
                watcher = AndroidFileWatcher(),
                ioDispatcher = Dispatchers.IO,
                scope = scope,
            )
            val container = AppContainer(repository, preferences, permission, SystemClock, WidgetDraw(app))
            // The widget follows every change of the file and of its display settings while the process lives (ADR-062);
            // while a row is being ticked, the tick's own final render draws the change.
            WidgetRefresher(repository.state, preferences.settings(), container.widgetUpdater, { container.clock.today() }, container.widgetTicks.keys)
                .start(scope)
            return container
        }
    }
}
