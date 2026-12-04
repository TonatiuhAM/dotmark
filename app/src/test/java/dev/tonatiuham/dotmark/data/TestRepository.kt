package dev.tonatiuham.dotmark.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** The one factory for repository tests, so the watcher of plan 03-08 can be added in a single place. */
fun testRepository(
    ops: FileOps = NioFileOps(),
    prefs: PreferencesStore = InMemoryPreferencesStore(),
    permission: PermissionChecker = PermissionChecker { true },
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + dispatcher),
): FileRepository = FileRepository(ops, prefs, permission, dispatcher, scope)
