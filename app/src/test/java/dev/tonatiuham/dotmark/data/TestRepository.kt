package dev.tonatiuham.dotmark.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking

/** The one factory for repository tests. */
fun testRepository(
    ops: FileOps = NioFileOps(),
    prefs: PreferencesStore = InMemoryPreferencesStore(),
    permission: PermissionChecker = PermissionChecker { true },
    watcher: FileWatcher = FakeFileWatcher(),
    debounceMillis: Long = 250,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + dispatcher),
): FileRepository = FileRepository(ops, prefs, permission, watcher, dispatcher, scope, debounceMillis)

/**
 * Whether the app over this repository has started: it watches the file, with [watcher], and has read it on its own for
 * the last time. A test that rewrites the file for the app not to know waits for this, or the app may read it yet.
 */
fun FileRepository.hasStarted(watcher: FakeFileWatcher): Boolean {
    if (!watcher.isStarted) return false
    // The app reads the file in the same step that watches it, and this waits for that step to end.
    runBlocking { refreshRecents() }
    return true
}
