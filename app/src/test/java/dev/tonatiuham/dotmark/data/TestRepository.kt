package dev.tonatiuham.dotmark.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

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
