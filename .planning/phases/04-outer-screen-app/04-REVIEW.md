---
phase: 04-outer-screen-app
reviewed: 2026-12-05T00:00:00Z
depth: standard
files_reviewed: 66
files_reviewed_list:
  - app/src/main/AndroidManifest.xml
  - app/src/main/java/dev/tonatiuham/dotmark/DotmarkApp.kt
  - app/src/main/java/dev/tonatiuham/dotmark/MainActivity.kt
  - app/src/main/java/dev/tonatiuham/dotmark/data/PreferencesStore.kt
  - app/src/main/java/dev/tonatiuham/dotmark/di/AppContainer.kt
  - app/src/main/java/dev/tonatiuham/dotmark/domain/Clock.kt
  - app/src/main/java/dev/tonatiuham/dotmark/domain/EntryInput.kt
  - app/src/main/java/dev/tonatiuham/dotmark/domain/EntryUseCases.kt
  - app/src/main/java/dev/tonatiuham/dotmark/domain/FilePathResolver.kt
  - app/src/main/java/dev/tonatiuham/dotmark/domain/TaskUseCases.kt
  - app/src/main/java/dev/tonatiuham/dotmark/domain/UndoStack.kt
  - app/src/main/java/dev/tonatiuham/dotmark/domain/UseCaseResult.kt
  - app/src/main/java/dev/tonatiuham/dotmark/domain/projection/DateLabel.kt
  - app/src/main/java/dev/tonatiuham/dotmark/domain/projection/EntryRow.kt
  - app/src/main/java/dev/tonatiuham/dotmark/domain/projection/FormatProblems.kt
  - app/src/main/java/dev/tonatiuham/dotmark/domain/projection/Projections.kt
  - app/src/main/java/dev/tonatiuham/dotmark/domain/ritual/RitualQueue.kt
  - app/src/main/java/dev/tonatiuham/dotmark/domain/settings/AppSettings.kt
  - app/src/main/java/dev/tonatiuham/dotmark/domain/tags/AvailableTags.kt
  - app/src/main/java/dev/tonatiuham/dotmark/domain/tags/OwnTags.kt
  - app/src/main/java/dev/tonatiuham/dotmark/domain/tags/TagFilter.kt
  - app/src/main/java/dev/tonatiuham/dotmark/domain/tags/TagGrouping.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/RepositoryLifecycle.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/RowOverrides.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/Screen.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/components/Banner.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/components/DiscardPanel.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/components/MalformedBadge.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/components/NoteRow.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/components/SectionHeader.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/components/StateIndicators.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/components/SwipeRow.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/components/TagChip.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/components/TaskRow.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/components/UndoSnackbar.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/filter/ActiveFilterRow.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/filter/TagFilterSheet.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/glass/GlassBackend.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/glass/NativeGlassBackend.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/ActionRail.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/AddButton.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/HideOnScroll.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/ScreensMenu.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/Shell.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/lists/EmptyStates.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/lists/EntryList.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/motion/Haptics.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/motion/ReduceMotion.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/motion/RubberBandOverscrollEffect.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/permissions/SystemSettings.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/ritual/MigrationCard.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/ritual/RitualScreen.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/ritual/RitualViewModel.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/settings/MarkdownPicker.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/settings/SettingsScreen.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/settings/SettingsViewModel.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/settings/TimePickerSheet.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/sheets/EditSheet.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/sheets/EntryComposer.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/sheets/FormatFixes.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/sheets/GlassSheet.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/sheets/TagField.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/states/FirstUseScreen.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/states/StateCard.kt
findings:
  critical: 0
  warning: 10
  info: 7
  total: 17
  necessity: 2
status: issues_found
---

# Phase 4: Code Review Report

**Reviewed:** 2026-12-05
**Depth:** standard (with cross-file tracing of the write path: UI -> `AppViewModel` -> use cases -> `FileRepository` -> core `ConflictResolver`)
**Files Reviewed:** 66 (all of `app/src/main` changed since `f5b2b15`; `core/` and `FileRepository` were read only to confirm the contracts the UI relies on)
**Status:** issues_found

## Summary

The markdown-integrity story holds up. Every write in Phase 4 goes through `FileRepository.write`, which re-reads the file, re-resolves the action against the fresh model (`ConflictResolver`, anchors by text and descendant block) and applies it atomically under one mutex. The UI never builds text and never writes outside that pipeline. I traced the paths the brief singled out:

- **Lines other than the action's:** each gesture and sheet action is built from the model the row was projected from and re-found by anchor on the fresh file. A stale tap yields `Discarded`, not a write on another line.
- **Lost writes:** `FileRepository.serialized` runs the write in the repository's own scope, so a cancelled `viewModelScope` caller cannot half-write.
- **Double-applied undo:** `UndoStack.pop()` happens before the write, so one entry cannot be applied twice. The only hole is the stale restore in WR-02.
- **Read-only file:** `ReadOnlyScreen` has no rows and a disabled "+", and the repository refuses writes (`NotWritable(READ_ONLY)`) regardless of what the UI does.

I found no data-corruption path, so there are no Critical findings. The Warnings fall into four groups:

- **Undo and optimistic state races:** WR-01, WR-02, WR-04. All of them end in a discarded write or a stale offer, never in a wrong write.
- **Startup and robustness:** WR-03, WR-05, WR-06.
- **Accessibility regressions:** WR-07 to WR-10, the biggest group. Several controls and the swipe actions are unreachable or unlabeled for TalkBack, and failure notices are never announced. The 923 passing tests assert the Compose semantics tree, not what TalkBack exposes, so they cannot catch these.
- **Dead code and small robustness items:** the Info findings.

Visual polish is deferred to Phase 8 (ADR-178) and is not reported.

## Warnings

### WR-01: Entry screen renders the previous screen's rows under the new screen's title

**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt:133-141` (source of the skew: `AppViewModel.kt:186-192`, `203-217`)
**Issue:** `AppRoot` reads `screen` directly from `viewModel.screen`. It reads `content` and `recentDone` from StateFlows that are recomputed on `Dispatchers.Default` through `flowOn` and `stateIn`. After `navigate(Screen.Entries(TERMINADAS))` the new `screen` is visible to composition immediately, while `content` still holds the projection of the old screen until the background recompute lands. `ScreenContent` and `ProjectedList` do not record which screen they belong to, so `AppRoot` cannot detect the mismatch. For one or more frames, longer on a large journal, the screen shows the new title and filter chip row (`views.getValue(screen.list)`) over the old list. `recentDone` has the same skew when leaving Pendientes: the recent-done block and "Ver todas" stay on Terminadas until it recomputes. Taps in that window go through `onCircleTap(list, row)` with rows from the wrong list. They are still anchored to real lines, so nothing is corrupted, but the user sees and acts on rows that do not belong to the screen they chose.
**Fix:** Tag the projection with its screen and gate the render on it.
```kotlin
class ScreenContent(val screen: ListScreen, val list: ProjectedList, val sections: List<TagSection>?, val filteredEmpty: Boolean)
// AppViewModel.content: ScreenContent(screen, ...)
// AppRoot:
if (shownContent != null && shown is Screen.Entries && shownContent.screen == shown.list) { EntriesScreen(...) }
// give recentDone the same guard (recentDone only when shown == Screen.Home)
```

### WR-02: A failed undo can push a stale entry back after the file switch cleared the stack

**File:** `app/src/main/java/dev/tonatiuham/dotmark/domain/TaskUseCases.kt:52-76` (`undo` and `restore`)
**Issue:** `run()` guards its push with `generationBeforeWrite` and `pushIfGeneration`, and `EntryUseCases.switchFile` calls `undo.clear()` so that "no entry of the previous file can run against the new one" (D-10). `undo()` has no such guard. It pops the entry, awaits `repository.write`, and on `NotWritable` or `Failed` calls `restore`, which does an unconditional `undo.push(entry)`. Sequence: the user taps "Deshacer" while the file is missing or unreadable (a notice from before the file vanished). `undo()` pops E and the write is in flight. The user picks another file, so `switchFile` clears the stack and bumps the generation. The undo write returns `NotWritable`, and `restore` re-pushes E, an entry anchored on the old file's model, onto the new file's stack. After the next action on the new file is undone, the notice offers E, and `EditRetargeter` re-anchors it by text on the new file. It is discarded unless the same lines happen to exist there. When they do exist, the inverse edit is applied to the new file for an action the user never took on it.
**Fix:** Capture the generation before the pop and restore conditionally.
```kotlin
suspend fun undo(): UseCaseResult {
    val generation = undo.generation
    val entry = undo.pop() ?: return UseCaseResult.Done()
    return when (val outcome = repository.write(entry.action)) {
        // ...
        is WriteOutcome.NotWritable -> restore(entry, generation, "NotWritable")
        is WriteOutcome.Failed -> restore(entry, generation, "Failed")
    }
}
private fun restore(entry: UndoEntry, generation: Long, reason: String): UseCaseResult {
    undo.pushIfGeneration(entry, generation)   // not push()
    return UseCaseResult.RolledBack(reason)
}
```
`pop()` and the generation read should happen under one lock (add `UndoStack.popWithGeneration()`) so a `clear()` cannot fall between them.

### WR-03: Startup race between `start()` and the observer's `refresh()`, and `start()` re-runs on every fold/unfold

**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/RepositoryLifecycle.kt:36-40`
**Issue:** The two `LaunchedEffect`s are independent coroutines. `start()` loads the stored `activePath`, and `observeWhileStarted` calls `refresh()` as soon as the lifecycle is STARTED. Both end up in `FileRepository.serialized`, which dispatches to the IO pool and then takes the mutex, so nothing orders `start()` before `refresh()`. If `refresh()` wins, `activePath` is still null and `loadLocked` publishes `RepositoryState.NoFile`. A user who has an active file then sees the first-use screen "Antes de empezar" until `start()` runs, and `observeWhileStarted` also calls `startObserving()` with no path to arm. Separately, the KDoc says "starts the repository once", but `LaunchedEffect(Unit)` is tied to the composition and re-runs after every Activity recreation, which is the fold/unfold case this app exists for. Each recreation re-reads the preferences, resets `lastFingerprint = null`, runs `removeOrphanTemp` and re-reads the file. It is harmless today, but it suppresses the `ExternalChange` event for a change that happened during the recreation.
**Fix:** Sequence them in one coroutine, and start the repository from the ViewModel or the `Application` so it runs once per process.
```kotlin
LaunchedEffect(lifecycleOwner) {
    repository.start()                       // idempotent, runs before observation
    observeWhileStarted(lifecycleOwner.lifecycle, repository)
}
```
Better, call `start()` from `AppViewModel.init` (viewModelScope), which survives configuration changes.

### WR-04: A second tap on an optimistically-updated row sends a stale-model action and shows a false "No se aplicó el cambio"

**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt:562-566, 588-596`; `app/src/main/java/dev/tonatiuham/dotmark/ui/ritual/RitualViewModel.kt:137-152`
**Issue:** Gestures pass the `list` captured by the current composition (model M1). `perform` sets the override (row shown as DONE) and starts the write. Until the new model M2 is published and re-projected, the screen still holds `list` for M1. A second tap on the same circle is read as "done to pending" from the overridden `row.kind`, but `toggleDone(list.model, row.index)` is called with M1, where the line is still `[ ]`. The action it builds is "mark done" again. The repository finds the line already `[x]`, so the anchor misses and the result is `Discarded`. The user gets the "No se aplicó el cambio: el archivo cambió mientras tanto" banner, which is false because the file did not change, and the row stays done although the second tap was meant to revert it. The ritual has the same window: `decide()` resets `_busy` in `finally` as soon as the result is emitted, while the next queue is derived asynchronously on `Dispatchers.Default`. For a few milliseconds the buttons are enabled again on the already-decided card, and a second decision on it produces the same false discard. No line is written wrongly in either case, since the anchor protects the file. The cost is a misleading banner and an input that is silently dropped.
**Fix:** While a row has an override in flight, ignore further gestures on it: in `perform`, `if (_overrides.value[row.key] != null) return`. In the ritual, keep `_busy` true until `loadedQueue` has emitted a queue different from the card's model, or compare `card.model === (repository.state.value as? Loaded)?.model` in `decide` and ignore the call when it is stale.

### WR-05: A corrupt or unreadable preferences file crashes the app on every launch

**File:** `app/src/main/java/dev/tonatiuham/dotmark/data/PreferencesStore.kt:186-190` (`create`), `:68` (`settings()`); consumers `AppViewModel.kt:127-128`, `RepositoryLifecycle.kt:38` via `FileRepository.start()` -> `prefs.activeFile()`
**Issue:** `PreferenceDataStoreFactory.create` is called without a `corruptionHandler`, and none of the `dataStore.data` consumers has a `.catch`. A `CorruptionException` or `IOException` from DataStore therefore propagates out of three places: the `stateIn(Eagerly)` collector in `AppViewModel` (viewModelScope), the `SettingsViewModel` twin, and `prefs.activeFile()` / `recents()` inside `start()`, which runs in a `LaunchedEffect`. All of them are uncaught, so the process dies. The next launch hits the same file, so the app crashes at launch until the user clears its data. The comment on `readSettings` (T-04-14) promises fallback to defaults for bad stored values, but only value-level failures are covered, not file-level ones.
**Fix:**
```kotlin
PreferenceDataStoreFactory.create(
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
    scope = scope, produceFile = { file },
)
// and in each reader:
dataStore.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }
```

### WR-06: Picker path mapping treats every non-`primary` document-id prefix as a storage volume, and `switchFile` commits a path it never checked

**File:** `app/src/main/java/dev/tonatiuham/dotmark/domain/FilePathResolver.kt:46-51`; `app/src/main/java/dev/tonatiuham/dotmark/domain/EntryUseCases.kt:118-123`
**Issue:** `resolve` maps `HEAD:rest` to `/storage/HEAD/rest` for any `HEAD` other than `primary`. That is right for an SD-card volume id (`1234-ABCD:...`), but the external-storage provider also hands out ids on non-volume roots. As I recall AOSP, `home:` is the Documents root, mapping to `/storage/emulated/0/Documents`, so `home:Notas/bujo.md` would resolve to `/storage/home/Notas/bujo.md`. I could not verify this on a device. Assumption A5 and `PickerPathInstrumentedTest` only cover `primary:`. `primary` is also hard-wired to `/storage/emulated/0`, which is wrong for a secondary user profile (`/storage/emulated/<userId>`). `switchFile` then calls `repository.setActiveFile(path)` without checking the path exists, so `prefs.useFile(path)` overwrites the working active file and puts the bad path at the top of the recents. The user lands on "No se encontró el archivo" for a file they just picked. The old file is still in the recents, but the app has silently replaced the active file with one that does not exist.
**Fix:** Do not persist a path before it is known to be readable. `switchFile` should check existence first (for example through the repository) and return a "No se pudo usar ese archivo" message instead of switching. Map `home:` explicitly (`Environment.DIRECTORY_DOCUMENTS` under the primary root) or refuse unknown non-volume heads as `NotLocal`, and add instrumented cases for `home:` and for a secondary profile.

### WR-07: TalkBack custom actions for Migrar/Cancelar sit on a non-merged container, so they are likely unreachable

**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/components/SwipeRow.kt:224-232` (attached around `lists/EntryList.kt:140-150`, `ritual/MigrationCard.kt:60-72`)
**Issue:** ADR-162 replaces the swipe with TalkBack custom actions, and `SwipeRow` attaches them with `Modifier.semantics { customActions = ... }` on the wrapper `Box` without `mergeDescendants`. The row content is a `StateIndicator` (clickable, role Button) and an `EntryBody` (clickable), each its own accessibility node. TalkBack focuses those two children. The wrapper is neither a leaf nor a merging node, so as far as I know it is not an accessibility focus stop, and the actions menu of the focused child does not include actions declared on an ancestor. A TalkBack user then has no way to migrate or cancel a task, since the swipe is the only other route. `SwipeRowTest` asserts the actions in the semantics tree, which passes whether or not a screen reader can reach them. I have not confirmed this on a device.
**Fix:** Put the actions on a node TalkBack focuses, for example the row body:
```kotlin
// in EntryItem: pass the actions down, and in EntryBody:
Modifier.clickable(onClick = onClick).semantics { customActions = actions }
```
or wrap the row in `semantics(mergeDescendants = true)` and keep the circle as a custom action too. Verify with TalkBack on the Fold.

### WR-08: Failure and undo notices are never announced, and the in-window sheets, menu and panels do not hide the content behind them

**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/components/UndoSnackbar.kt:72-117` (`GlassNotice`), `components/Banner.kt:42-90`, `sheets/GlassSheet.kt:72-135`, `layout/ScreensMenu.kt:86-135`, `components/DiscardPanel.kt:76-123`
**Issue:** No `liveRegion`, `paneTitle`, traversal or modal semantics appear anywhere in `ui/` (a grep for `liveRegion|paneTitle|isTraversalGroup|traversalIndex` finds nothing). Compose does not announce newly composed nodes on its own, so a TalkBack user hears nothing for "Tarea completada, Deshacer", for "No se pudo guardar el cambio. El archivo no se modificó.", for the discard banner "No se aplicó el cambio", or for "La copia ya se modificó". A failed write is therefore invisible to them, which is a data-trust problem and not just polish. The sheets, the screens menu and the discard panel are deliberately not windows (`Dialog` is avoided to keep the native glass). Nothing then removes the list, the rail and the "+" from the accessibility tree while they are open, so TalkBack can still focus and activate the "+" behind an open edit sheet. `openComposer()` then sets a composer while `editTarget` is still set. The scrim is a bare `clickable` with no role or label, and a sheet has no pane title announcing that it opened.
**Fix:** `Modifier.semantics { liveRegion = LiveRegionMode.Polite }` on the `GlassNotice` and `Banner` surfaces. For sheets, the menu and the panel, add `Modifier.semantics { paneTitle = "..." ; isTraversalGroup = true }` on the panel. Hide the siblings with `Modifier.semantics { hideFromAccessibility() }` (or `clearAndSetSemantics {}`) on the list, rail and "+" while `sheetOpen || menuOpen || discardOpen`. Give the scrim `onClickLabel = "Cerrar"`, `role = Role.Button`.

### WR-09: Unlabeled controls in Settings (notification switches and times, stepper, accent swatches)

**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/settings/SettingsScreen.kt:511-531` (notification rows), `:554-580` (stepper), `:471-482` (swatches)
**Issue:** Each notification row is `Text(kind name)` beside two separate controls. The time is a button whose label is only "09:00". The switch is a `toggleable` Box wrapping just the `Switch`. TalkBack therefore reads "Switch, on" and "09:00, button" three times with nothing saying which notification they belong to. The recent-done stepper buttons are labeled "-" and "+", which TalkBack reads as "guion" and "más", and the value is a detached `Text`. The 14 accent swatches are `selectable(role = RadioButton)` boxes with no label, so the choice is a color only: 14 identical "radio button, not selected". The "Quitar" button of each unavailable recent likewise does not say which file it forgets. These are the only way to change those settings.
**Fix:** Give each control a name: `Modifier.semantics { contentDescription = "${kind.displayName()}: activada" }` or wrap the row with `toggleable` and `mergeDescendants` so the label is part of the switch. Use descriptions "Reducir terminadas recientes" and "Aumentar terminadas recientes" for the stepper, `contentDescription = accent.displayName` on swatches (the enum has no name function yet), and `"Quitar ${recent.path}"` on the recent button.

### WR-10: A task's state is exposed to screen readers only through its next action

**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/components/StateIndicators.kt:49-62`; `components/TaskRow.kt:79-117`
**Issue:** The state glyph is drawn on a `Canvas` and the strike-through is a `TextDecoration`. The only semantics the row exposes are the indicator's `contentDescription`: "Marcar como pendiente" when done, "Marcar como hecha" for every other state. A migrated, cancelled or `UNKNOWN` task is therefore announced as "Marcar como hecha", and nothing says it is migrated or cancelled. A TalkBack user hears the same label for a pending task and for a cancelled one. The row body has no `stateDescription` and no `Role`, and Malformed rows have only a visible badge. The state vocabulary (hecha, pendiente, migrada, cancelada, desconocida) is the core of the app.
**Fix:** `Modifier.semantics { stateDescription = state.spanishName() }` on the indicator, or `semantics(mergeDescendants = true) { stateDescription = ... }` on the row body so one focus stop reads "Comprar leche, migrada". Keep the action label for the click.

## Info

### IN-01: Unreachable "Loading with previous content" branch, `lastContent` and the `loading` parameter

**Category:** necessity
**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt:144-153, 258-266, 347`; `AppViewModel.kt:219-224`
**Issue:** `AppRoot` keeps the last list under a progress bar when the state is `Loading`, backed by `lastContent`. `FileRepository` sets `RepositoryState.Loading` only as its initial value (`FileRepository.kt:58`) and never returns to it; `loadLocked` and `readLocked` publish `Loaded`, `NotFound`, `ReadFailed`, `ReadOnly`, `NoFile` or `NoPermission` directly. `grep` over `app/src/main` finds no other writer of `Loading`. At the only moment the state is `Loading` (cold start) `lastContent` is still null, so the `previous != null` arm, the `loading` flag of `EntriesScreen` and the top progress overlay cannot be reached. A file switch goes straight from `Loaded` to `Loaded` or `NotFound`.
**Fix:** Either remove `lastContent`, the `loading` parameter and the branch, or make the repository publish `Loading` during `setActiveFile` and `refresh` (which would also need the interaction guard from WR-04). Pick one so the code states a real behavior.

### IN-02: `dismissDiscard()` is never called

**Category:** necessity
**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt:636-641`
**Issue:** ADR-172 (spec 04 section 3.8) says the discard banner has no close and stays until a newer discard replaces it or the process dies. `dismissDiscard` is the opposite behavior, and a grep finds no caller in `app/src`. It is reachable only as dead API.
**Fix:** Delete it, or add the spec'd behavior if the product owner wants a close.

### IN-03: `run()` offers an undo for an entry that was not pushed

**File:** `app/src/main/java/dev/tonatiuham/dotmark/domain/TaskUseCases.kt:84-90`
**Issue:** `undo.pushIfGeneration(...)` returns false when the file was switched while the write was in flight, but `run()` ignores the result and returns `Done(offerUndo = pushKind)`. The notice "Tarea completada, Deshacer" is shown for an entry that is not on the stack. "Deshacer" then pops whatever older entry is on top, or nothing.
**Fix:** `val pushed = undo.pushIfGeneration(...)` and `UseCaseResult.Done(if (pushed) pushKind else null, outcome.warnings)`.

### IN-04: Overrides of a published model are kept until the next gesture

**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt:588-601`
**Issue:** After a `Written` result, `removeOverride` runs only if `currentModel() === list.model`, which is false once the write published the new model. The override stays in `_overrides`, bound to the old `JournalModel`, until the next `perform` filters it out. `applyOverrides` ignores it, so behavior is right, but the whole previous model and its document stay reachable indefinitely after the last gesture, and every `content`/`recentDone` combine runs `none { ... }` over it.
**Fix:** Drop the override once the write result is `Done`, since `applyOverrides` already ignores it for the new model: `removeOverride(row.key, override)` unconditionally.

### IN-05: `onNoticeTimeout()` cannot tell whether the notice that timed out is still the current one

**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt:653-656`
**Issue:** The callback takes no id and clears or replaces whatever `_notice.value` is at that moment. `GlassNotice` is keyed by `shown.id`, so a replaced notice's timer is cancelled with its composable, but a timer that fires in the same frame as a new `handle()` can still hide the new notice early. It is a narrow window.
**Fix:** `fun onNoticeTimeout(id: Long) { if (_notice.value?.id != id) return ... }` and pass `shown.id` from `Notices`.

### IN-06: A pasted run of words is glued into one string when one of them is not a valid tag

**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/sheets/TagField.kt:143-150`
**Issue:** When a word is not a valid tag, `words.drop(firstInvalid).joinToString("")` puts the remaining words into `pending` with the whitespace removed. ADR-160 says nothing the user typed is changed silently, but "año uno dos" becomes "añounodos" in the field. The inline error shows, so nothing invalid is written. The text in the field is still not what was pasted.
**Fix:** Do not rewrite what was typed: keep the original `typed` string in `pending` (so the user sees exactly what they pasted) and let `tagError` explain why it is not committed, or commit the valid leading words and leave only the first invalid word in `pending`.

### IN-07: Reduce motion is read once per composition and never updated

**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/motion/ReduceMotion.kt:20-27`
**Issue:** `ANIMATOR_DURATION_SCALE` is read in `remember(resolver)`, so turning animations off while the app is open has no effect until the Activity is recreated. This is an accessibility preference rather than visual polish, so it is not covered by the Phase 8 deferral. It also reads only the developer animator scale and not the "Remove animations" accessibility setting (assumption A6, to be confirmed on the device).
**Fix:** Register a `ContentObserver` on `Settings.Global.ANIMATOR_DURATION_SCALE`, or re-read it on `ON_RESUME`.

---

_Reviewed: 2026-12-05_
_Reviewer: Claude (gsd-code-reviewer)_
_Depth: standard_
