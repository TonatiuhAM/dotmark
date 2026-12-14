package dev.tonatiuham.dotmark.di

import android.app.Application
import dev.tonatiuham.dotmark.data.AndroidFileWatcher
import dev.tonatiuham.dotmark.data.AndroidPermissionChecker
import dev.tonatiuham.dotmark.data.DataStorePreferencesStore
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.NioFileOps
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.PreferencesStore
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.EntryUseCases
import dev.tonatiuham.dotmark.domain.SystemClock
import dev.tonatiuham.dotmark.domain.TaskUseCases
import dev.tonatiuham.dotmark.domain.UndoStack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File

/**
 * The single wiring point (ARCH-02): the repository, the preferences, the permission checker, the clock and the use
 * cases. ViewModels reach them only through this class. [create] is the only place a [FileRepository] is built in
 * production code; the Android entry that owns the container is the application class (plan 04-22).
 */
class AppContainer(
    val repository: FileRepository,
    val preferences: PreferencesStore,
    val permission: PermissionChecker,
    val clock: Clock,
) {
    /** The undo stack lives with the process (D-10, ADR-141): it survives fold, screen and configuration changes. */
    val undoStack = UndoStack()
    val taskUseCases = TaskUseCases(repository, undoStack, clock)
    val entryUseCases = EntryUseCases(repository, undoStack, clock)

    /** Stub: signature only. */
    suspend fun ensureStarted() {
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
            return AppContainer(repository, preferences, permission, SystemClock)
        }
    }
}
