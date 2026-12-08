---
phase: 05-inner-screen
reviewed: 2026-12-08T00:00:00Z
depth: standard
files_reviewed: 49
files_reviewed_list:
  - app/build.gradle.kts
  - app/src/androidTest/java/dev/tonatiuham/dotmark/ui/InnerScreenInstrumentedTest.kt
  - app/src/main/java/dev/tonatiuham/dotmark/domain/EntryUseCases.kt
  - app/src/main/java/dev/tonatiuham/dotmark/domain/RecentNames.kt
  - app/src/main/java/dev/tonatiuham/dotmark/domain/projection/DateLabel.kt
  - app/src/main/java/dev/tonatiuham/dotmark/domain/projection/DaysIndex.kt
  - app/src/main/java/dev/tonatiuham/dotmark/domain/projection/MonthCalendar.kt
  - app/src/main/java/dev/tonatiuham/dotmark/domain/projection/Projections.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/RowOverrides.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/Screen.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/components/DiscardPanel.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/components/TagChip.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/filter/TagFilterSheet.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/AdaptiveRoot.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/DatesCalendar.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/NavPane.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/PaneLayout.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/ScreensMenu.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/Shell.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/ThumbSide.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/ritual/RitualScreen.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/settings/RecentFileRow.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/settings/SettingsScreen.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/settings/SettingsViewModel.kt
  - app/src/main/java/dev/tonatiuham/dotmark/ui/sheets/FormatFixes.kt
  - app/src/test/java/dev/tonatiuham/dotmark/domain/DayProjectionTest.kt
  - app/src/test/java/dev/tonatiuham/dotmark/domain/DaysIndexTest.kt
  - app/src/test/java/dev/tonatiuham/dotmark/domain/EntryUseCasesTest.kt
  - app/src/test/java/dev/tonatiuham/dotmark/domain/MonthCalendarTest.kt
  - app/src/test/java/dev/tonatiuham/dotmark/domain/RecentNamesTest.kt
  - app/src/test/java/dev/tonatiuham/dotmark/ui/ContinuityTest.kt
  - app/src/test/java/dev/tonatiuham/dotmark/ui/DayViewTest.kt
  - app/src/test/java/dev/tonatiuham/dotmark/ui/FilterUiTest.kt
  - app/src/test/java/dev/tonatiuham/dotmark/ui/FormatFixAllTest.kt
  - app/src/test/java/dev/tonatiuham/dotmark/ui/LeftHandedTest.kt
  - app/src/test/java/dev/tonatiuham/dotmark/ui/LeftPanelSelectionTest.kt
  - app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt
  - app/src/test/java/dev/tonatiuham/dotmark/ui/PaneLayoutTest.kt
  - app/src/test/java/dev/tonatiuham/dotmark/ui/SettingsScreenTest.kt
  - app/src/test/java/dev/tonatiuham/dotmark/ui/TwoPaneLayoutTest.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/Action.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/Actions.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/ConflictResolver.kt
  - core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/FixEdits.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixAllActionTest.kt
  - core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixAllTest.kt
  - gradle/libs.versions.toml
findings:
  critical: 1
  warning: 5
  info: 6
  total: 12
  necessity: 1
status: issues_found
---

# Phase 5: Code Review Report

**Reviewed:** 2026-12-08
**Depth:** standard. The write path was traced across files: UI, then `AppViewModel`, then use cases, then `FileRepository.writeLocked`, then core `ConflictResolver`, `Anchors` and `EditApplier`. `FileRepository`, `LineAnchor.kt`, `EditApplier`, `Hierarchy` and `RitualViewModel` are outside the diff. I read them only to confirm the contracts the new code relies on.
**Files Reviewed:** 49 (`git diff --name-only 92757e3..HEAD`, excluding `.planning/`)
**Status:** issues_found

## Summary

"Corregir todo" (05-14 and 05-16) holds up under adversarial tracing. `FixEdits.fixAll` emits only `ReplaceLine` ops. Each op is built from the original `RawLine` and keeps that line's `eol`. Indices never shift, and `EditApplier` checks every `expected` line before it writes, so no other line, end of line, BOM or final newline can change. `BatchAction` re-finds every anchor on the fresh file. It requires strictly ascending indices, which also rejects duplicates, and it re-plans on the fresh model. The write goes ahead only if every item matches the confirmed batch exactly: index, kind, `before` and `after`. Any mismatch discards the whole batch, so a partial write cannot happen. No undo entry is pushed. `onConfirmFixAll` writes the batch the user confirmed, never a recomputed one. I found no way for the batch to write a line the user did not confirm.

The one Critical finding is about the active file, not the batch. Phase 5 adds a file switch from the left panel while the previous file's rows are still on screen and accept taps. Actions carry no file identity, and `FileRepository.writeLocked` writes to whatever file is active when the write gets the mutex. A row tap, or an edit sheet opened just after the switch, can therefore be applied to the new file (CR-01).

The Warnings group as follows:

- **Calendar state:** WR-01, a file switch can open the calendar on a stale month.
- **Accessibility and touch:** WR-02 and WR-03. In WR-02 the active recent's "selected" state is not on a node TalkBack focuses, and the test asserts on a node a screen reader never reaches. In WR-03 the panel stays live under the settings' own time sheet, which breaks ADR-204 and Q10.
- **User feedback:** WR-04 and WR-05. In WR-04 the `CONTEXT_CHANGED` notice shows identical "before" and "now" lines and gives no reason. In WR-05 a panel tap on a recent that can no longer be opened fails silently.

The continuity work holds: `AdaptiveRoot`'s single `key("content")` slot, the fixed composition order and the move of the rail between the content and the panel (05-17). `recentLabels` is correct on every collision and edge case I constructed. `monthWeeks` and the month navigation functions are correct.

## Critical Issues

### CR-01: A row tapped during a panel file switch writes an action built on the old file into the new one

**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt:140-145` (`onPanelRecent`), `:768-805` (`onCircleTap`, `onSwipe`, `perform`), `:522` (`openEdit`); `app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt:398-416` (rows stay interactive); cross-checked against `app/src/main/java/dev/tonatiuham/dotmark/data/FileRepository.kt:90-98, 158-159`
**Issue:** Before Phase 5, a file switch could only start from the settings or from a state card, and neither shows rows. `onPanelRecent` (D-16, ADR-196) now switches from the left panel while the list in the content pane stays fully interactive.

`switchFile` calls `repository.setActiveFile(B)`. That call sets `activePath = B` under the mutex, then rewrites the preferences, reads and parses B, and only then publishes `Loaded(B)`. `RepositoryState.Loading` is not re-published, so until `Loaded(B)` arrives the content pane shows `Loaded(A)`'s rows with every gesture enabled.

Actions carry no path. `writeLocked` resolves the action against `activePath`, whatever it is when the write gets the mutex. The mutex is FIFO, so a circle tap or swipe that lands after `setActiveFile` has queued runs against B:
- `toggleDone(A.model, i)` is anchored by text, date region, ordinal and duplicate count.
- If B has the same line in the same day with the same count, the toggle is written to B. That happens when B is a copy, backup or sync copy of A, which is exactly the "same name in two folders" case C-02 and ADR-209 were built for.
- Otherwise the result is a false "No se aplicó el cambio" banner about a file the user never touched.

A wider variant: a body tap in that window opens the edit sheet with `EditTarget.model = A.model`. The sheet stays open after `Loaded(B)` (`openEdit` does not compare paths, and the panel is inert only while the sheet is open, not before). "Guardar cambios", "Borrar" or a child composer then target B with an action planned on A. An undo entry is pushed for B, because `switchFile` already bumped the generation.

This is a write to a file the user did not act on, which breaks the overriding integrity rule in `CLAUDE.md` and spec 04. It is not caught because `aPanelTapOnAnotherFileSwitchesAtOnceAndClearsTheUndoStack` and the other panel tests never interact with rows during the switch.
**Fix:** Give every write the identity of the file it was planned on, and refuse it in the repository when that file is no longer active:
```kotlin
// core/app boundary: the use cases pass the path of the model's file
suspend fun write(action: Action, expectedPath: String): WriteOutcome = serialized {
    if (activePath != expectedPath) return@serialized WriteOutcome.Discarded(/* TARGET_GONE info */)
    writeLocked(action)
}
// Loaded already carries path; ProjectedList / EditTarget / FixAll keep it next to the model.
```
As a second layer, in `AppViewModel` ignore gestures and sheet confirmations whose `model !== currentModel()` once a switch has started. Close every sheet in `onPanelRecent` and in `onRecent`. Add a test that taps a row of A right after `onPanelRecent(B)` with a slow fake read of B, and checks that B is byte-identical.

## Warnings

### WR-01: After a file switch the calendar can open on the old file's newest month instead of the new file's

**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/layout/DatesCalendar.kt:86-90`; the sources are `AppViewModel.kt:123-126` (`activePath`, no `flowOn`) and `:206-215` (`daysIndex`, `flowOn(Dispatchers.Default)`)
**Issue:** `rememberSaveable(activePath)` re-runs `initialMonth(shownDay, days)` when the path changes. `activePath` is a plain `map` collected on Main, while `daysIndex` is recomputed on `Dispatchers.Default`. When `Loaded(B)` is published, `activePath` becomes B one dispatch earlier than `daysIndex` does. The re-initialisation therefore runs with A's index and stores A's newest month, for example `2026-11`.

When B's index arrives, `kept` keeps that month whenever B also has entries in it. The R4 fallback (`LaunchedEffect`) only fires when the month is absent from B. Example: A's newest month is November, and B has November and December. After the switch the calendar shows November, although UI-SPEC item 1 and ADR-208 say it "reopens by the opening rule each time the panel appears (unfold, another file)", which gives December. `onPanelRecent` navigates a day view to Pendientes first, so `shownDay` is null and the rule should give B's newest month.
**Fix:** Key the reset on the index of the new file rather than the path alone. For example, publish `(path, days)` as one value from the ViewModel, `daysIndex: StateFlow<Pair<String?, List<MonthGroup>>>`, computed in the same `transform` from `Loaded.path`. Then use `rememberSaveable(indexPath)` so the re-initialisation always sees the index of the same file.

### WR-02: The active recent's "selected" state is on a node TalkBack never focuses, and the test asserts on that node

**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/settings/RecentFileRow.kt:76-90`; test `app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt:294, 452, 467, 778`
**Issue:** The row sets `Modifier.semantics { selected = ... }` without `mergeDescendants`. Only available, non-active rows get `clickable`, which merges. The active row (`selected = true`) is therefore a non-merging node that has no text and no action, and TalkBack does not stop on it. Focus goes to the child `Text`, whose content description is the path, so TalkBack reads the path but never "seleccionado".

UI-SPEC item 2 and Q9 require the active file to be "exposed as selected". The calendar cells (`selectable`) and the screen rows (`MenuEntry`) do this correctly. `recent(path).assertIsSelected()` passes because it reads the unmerged row node, which is the same semantics-tree versus TalkBack gap that the Phase 4 review found in WR-07.
**Fix:**
```kotlin
.then(if (withMarker) Modifier.semantics(mergeDescendants = true) { this.selected = selected } else Modifier)
```
A `clickable` child such as "Quitar" stays its own node. Assert on the merged tree, `onNodeWithTag(..., useUnmergedTree = false)` plus `assertIsSelected()`, and also check that the merged node carries the path as its content description.

### WR-03: The left panel stays live and focusable while the settings' time sheet is open over the content pane

**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/layout/NavPane.kt:124, 150`; `app/src/main/java/dev/tonatiuham/dotmark/ui/settings/SettingsScreen.kt:186, 271`
**Issue:** `inert = sheetOpen || menuOpen || discardOpen` only covers sheets owned by `AppViewModel`. `SettingsScreen` draws its own in-window `TimePickerSheet` from `rememberSaveable` state (`editing`), and nothing reports that sheet to the root. In two-pane mode with "Revisión de la mañana" open, the panel is not hidden from accessibility and accepts taps:
- A tag tap runs `onTagTap`, which navigates to Pendientes and drops the open sheet without a word.
- A recent tap switches the file.
- TalkBack can move focus from the sheet into the panel.

ADR-204 and Q10 make the panel inert while "a sheet ... is open over the content pane". The ritual's in-window `DiscardPanel` is covered, because it uses `app.discardOpen`, but the settings sheet is not.
**Fix:** Hoist the settings sheet's open state into `SettingsViewModel`, or add `AppViewModel.reportContentOverlay(open: Boolean)` and call it from `SettingsScreen`. Then include it in `inert`. Add a NavPane test with the time sheet open.

### WR-04: A batch discarded as `CONTEXT_CHANGED` shows identical "before" and "now" lines and no reason

**File:** `core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/Actions.kt:89-96`; rendered by `app/src/main/java/dev/tonatiuham/dotmark/ui/components/DiscardPanel.kt:114-115`
**Issue:** The `CONTEXT_CHANGED` discard fills `lineBefore` with `items.map { it.before }` and `lineNow` with `found.map { fresh.document.lines[it].text }`. Every anchor was found by exact text, so the two lists are always equal; `FixAllActionTest.aValidEntryAboveAHoistedItem...` asserts exactly that. `DiscardPanel` shows "Antes" and "Ahora" and never shows `reason`. The user sees "No se aplicó el cambio", opens "Ver qué pasó", and gets N lines listed twice with nothing changed between them. For a data-trust notice this reads as a malfunction: the user cannot tell that a new entry or heading around the lines changed what the batch would do.
**Fix:** Either put the changed surroundings in `lineNow`, for example the replanned `after` of the first item that differs (`now.after` versus `confirmed.after`, or "ya no se corrige" when the item disappeared), or give `DiscardPanel` a line for `DiscardReason.CONTEXT_CHANGED`, such as "Las líneas siguen ahí, pero lo que las rodea cambió". Any new copy needs spec approval under `CLAUDE.md` rule 6, so raise it as an open question before adding it.

### WR-05: A panel tap on a recent that can no longer be opened fails silently, after the app has already left the day view or the ritual

**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt:115-117, 140-145`
**Issue:** `onPanelRecent` navigates a day view or the ritual to Pendientes, then calls `onRecent`, which launches `switchFile(path)` and discards its result. Since the Phase 4 WR-06 fix, `switchFile` returns `RolledBack(FILE_NOT_FOUND)` for a path that does not exist. Availability is only computed when recents are published, so a file deleted or unmounted since then (an SD card, a sync folder) still shows as available. Tapping it does this:
- the screen changes to Pendientes,
- nothing switches,
- no message appears,
- the recent stays listed as available.

The settings path (`applyPickedFile`) does map a refusal to a message.
**Fix:** Map the result, and only leave the day view or the ritual once the switch is accepted:
```kotlin
fun onPanelRecent(path: String) {
    if (path == activePath.value) return
    viewModelScope.launch {
        when (container.entryUseCases.switchFile(path)) {
            is UseCaseResult.RolledBack -> { showMessage(PICK_NOT_LOCAL_MESSAGE); container.repository.refresh() }
            else -> { val s = _screen.value; if (s is Screen.Day || s == Screen.Ritual) navigate(Screen.Home) }
        }
    }
}
```
The copy must come from the spec. Calling `refresh()` republishes the recents, so the row shows as unavailable with "Quitar".

## Info

### IN-01: Leaving the ritual from the panel while a decision is in flight loses its result notice

**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt:542-555` (`RitualHost` collector); `RitualViewModel.kt:104` (`MutableSharedFlow` with no replay)
**Issue:** The left panel adds several new ways out of the ritual: screen rows, tags, days and recents. Each one disposes `RitualHost` and cancels the collector of `ritual.results`. The decision's write continues in the repository, but its `UseCaseResult` is emitted with no subscriber and dropped. That result can be the "Tarea migrada · Deshacer" offer, the discard banner or "No se pudo guardar el cambio". The ritual's own "Salir" already had this gap; Phase 5 widens it.
**Fix:** Collect `ritual.results` in `AppViewModel` (or give the flow `replay = 1` and consume it once), so results are not tied to the ritual's composition.

### IN-02: Two quick panel taps on different recents can end on the first file, and re-tapping the file being loaded reloads it

**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt:115-117, 140-145`
**Issue:** Each tap launches its own `switchFile`. Both calls run `fileExists` (serialized), then `undo.clear()` and `setActiveFile`. The coroutines interleave at every suspension, so the final active file depends on scheduling, not on the order of the taps. Separately, `activePath` keeps the previous path until the new file is `Loaded`, so tapping B again while B loads passes the `path == activePath.value` guard and reloads B.
**Fix:** Keep one switch job: `switchJob?.cancel(); switchJob = viewModelScope.launch { ... }`. Also compare against a `pendingPath`.

### IN-03: A calendar tap that races a file change can open an empty day view that stays

**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/layout/NavPane.kt:145`; `AppViewModel.kt:283-296`
**Issue:** `navigate(Screen.Day(d))` does not check that `d` is still in the latest index. The vanish rule only runs when the repository publishes a new state. A day tapped from a calendar that has not yet recomposed with the new index therefore stays shown with no rows. Per the UI-SPEC it has no empty state either (`AppRoot.kt` omits `emptyStateItem` for `Screen.Day`). The user sees an empty pane under a date title until the next file change.
**Fix:** In `onDay`, navigate only if `d` is in `daysIndex.value`, or have `leaveVanishedDay` also re-check on `_screen` changes (`combine(listedDays, _screen)`).

### IN-04: `aPanelTapOnAnotherFileFromADayViewShowsPendientesAfterTheSwitch` passes whether or not the switch works

**File:** `app/src/test/java/dev/tonatiuham/dotmark/ui/LeftPanelSelectionTest.kt:545-554` (and `:557-568` for the ritual)
**Issue:** `onPanelRecent` sets `Screen.Home` synchronously, before the switch starts, so `assertEquals(Screen.Home, ...)` holds even if the switch fails or never runs. The `waitFor { loadedPath() == second }` checks the switch, but the screen assertion does not prove "after the switch". The test therefore cannot catch the ordering problem in WR-05.
**Fix:** After WR-05, assert that the screen is still `Day(d2)` while the switch is pending, using a slow fake read, and is `Home` only after `Loaded(second)`.

### IN-05: Already-defended-elsewhere: the empty-batch guard in `EntryUseCases.fixAll`

**File:** `app/src/main/java/dev/tonatiuham/dotmark/domain/EntryUseCases.kt:106-109`
**Category:** necessity
**Issue:** The only caller is `AppViewModel.onConfirmFixAll` (`AppViewModel.kt:649-652`). It writes `_fixAll.value.batch`, and that is only set in `onFixAll` after `if (batch.items.isEmpty()) return` (`:560`). `Actions.fixAll` also `require`s a non-empty batch. The `RolledBack(NOTHING_TO_FIX)` branch cannot be reached from the app. If it were reached, it would show "No se pudo guardar el cambio. El archivo no se modificó.", which is the wrong message for "nothing to fix". The guard rests on judgment, because the use case is public, so this is Info.
**Fix:** Keep the `require` in core as the single guard and drop the branch, or return `UseCaseResult.Done()` (nothing to write) instead of a failure.

### IN-06: The "Corregir todo" button and the action read the batch from two different flows

**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt:716` (`fixAllPreview?.items?.isNotEmpty()`); `AppViewModel.kt:557-562` (`onFixAll` recomputes from `formatProblems.value?.model`)
**Issue:** `fixAllPreview` and `formatProblems` are separate `stateIn` flows, each recomputed on `Dispatchers.Default`. Right after an external change, the button can show from one model while `onFixAll` plans on the other. The tap then does nothing (an empty batch), or the sheet lists changes that the button's model did not have. Neither case writes anything wrong, because the confirmation lists exactly what will be written. `fixAllPreview` also runs `FixEdits.fixAll` over the whole file on every load just to show a button.
**Fix:** Derive the batch from `formatProblems` (one flow, one model), for example `FormatProblemList(model, items, fixAll = FixEdits.fixAll(model))`, and have both the button and `onFixAll` read it.

---

_Reviewed: 2026-12-08_
_Reviewer: Claude (gsd-code-reviewer)_
_Depth: standard_
