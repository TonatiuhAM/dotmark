---
phase: 05-inner-screen
fixed_at: 2026-12-08T00:00:00Z
review_path: .planning/phases/05-inner-screen/05-REVIEW.md
iteration: 1
findings_in_scope: 12
fixed: 12
skipped: 0
status: all_fixed
---

# Phase 5: Code Review Fix Report

**Fixed at:** 2026-12-08
**Source review:** .planning/phases/05-inner-screen/05-REVIEW.md
**Iteration:** 1
**Scope:** all (Critical, Warning, Info, including the necessity finding IN-05), at the user's request.

**Summary:**
- Findings in scope: 12
- Fixed: 12 (WR-04 has new copy that awaits the user's confirmation, ADR-219)
- Skipped: 0
- False positives: none. IN-04 was partly overstated and IN-02's first half could not be reproduced; see their sections.

Every behavior fix went test first. A `test(05): <ID> …` commit with a test that fails without the fix came before its `fix(05): <ID> …` commit. Where the test needed a seam that did not exist yet (WR-01 `datesPath`, IN-03 `onDay`, IN-06 `FormatProblemList.fixAll`), the red commit added the seam with no change in behavior, so it compiles and fails for the right reason.

## Verification

- **Where:** in the session's own checkout, `/home/tona/repos/dotmark/.claude/worktrees/phase-03-context` on branch `gsd/phase-03-context`. No isolated review-fix worktree was created. The numbers below can be reproduced from this tree.
- **Command:** `./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest` with `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk`. Exit 0.
- **Tests:** 1191, 0 failed (core 338, app 853). The baseline was 1166, so this adds 25. Both APKs and the androidTest APK build. The androidTest sources were updated for the new `FileRepository.write` signature; they were compiled but not run on a device.
- **Red check:** after each red commit I ran the new test on its own and confirmed it failed at the intended assertion (for example, IN-01 fails at `waitFor { count("Tarea migrada") > 0 }`). After each fix I ran the full app unit suite.

## Fixed Issues

### CR-01: A row tapped during a panel file switch writes an action built on the old file into the new one

**Files modified:** `data/FileRepository.kt`, `domain/TaskUseCases.kt`, `domain/EntryUseCases.kt`, `ui/AppViewModel.kt`, and the callers of `FileRepository.write` in unit and androidTest code. New test files: `data/GatedReadFileOps.kt`, `data/ActiveFileGuardTest.kt`, `ui/FileSwitchRaceTest.kt`.
**Commits:** 24cec81 (red), 7daf097 (fix)
**Applied fix:**
- **Every write is tied to its file.** `FileRepository.write(action, plannedOn)` takes the model the action was planned on, or the path for a new entry. The repository keeps an identity map from model to path, filled on every read and write under the mutex.
- **A stale write is refused.** When the planned file is not the active one, `writeLocked` refuses the write before touching the disk. It uses the existing discard path: `Discarded` with `TARGET_GONE`, then the banner "No se aplicó el cambio: el archivo cambió mientras tanto.", with no new copy.
- **Callers pass the file.**
  - Task actions and undo pass their model; undo passes `EditAction.base`.
  - The composer captures the active path when it opens.
- **Sheets close on a switch.** `AppViewModel` closes the composer, the edit sheet, the fix choice, the heading fix and the "Corregir todo" confirmation whenever the active path changes.

**Tests:**
- `FileSwitchRaceTest` (3 tests): a row tap, an edit-sheet save and a composer action during a held panel switch leave both files byte-identical, and the sheets close. The new file is a byte copy with the same name in another folder, the hardest case for line anchors.
- `ActiveFileGuardTest` (6 tests): line action, new entry, undo, the "Corregir todo" batch, a foreign model that is never written, and a file that is active again and is written.

### WR-01: After a file switch the calendar can open on the old file's newest month

**Files modified:** `ui/AppViewModel.kt`, `ui/layout/NavPane.kt`, `ui/layout/DatesCalendar.kt`, `test/.../LeftPanelSelectionTest.kt`, `test/.../NavPaneTest.kt`
**Commits:** dbcee98 (red, adds the `datesPath` parameter, not used yet), d53bd37 (fix)
**Applied fix:**
- `daysIndex` is now a `DatesIndex(path, months)` emitted from the same `transform` as `Loaded.path`.
- `NavPaneHost` passes `dates.path` as `datesPath`.
- `DatesCalendar` keys `rememberSaveable` on the path its days came from (`daysPath`) instead of the active path. The ADR-208 rule therefore runs on the new file's days (R4: reopens on another file).

**Tests:**
- `NavPaneTest#afterAFileSwitchTheCalendarOpensOnTheNewestMonthOfTheNewFileEvenWhenItsIndexArrivesLater`: the old file's newest month is November; the new file has November and December, so the calendar must show December.
- `LeftPanelSelectionTest#afterAFileSwitchTheDaysIndexCarriesTheNewFileWithItsDays`.

### WR-02: The active recent's "selected" state is on a node TalkBack never focuses

**Files modified:** `ui/settings/RecentFileRow.kt`
**Commits:** e26cdb9 (red), 9609710 (fix)
**Applied fix:**
- In the panel (`withMarker`), the row's semantics are `semantics(mergeDescendants = true) { selected = … }`. The active row has no click, and the unavailable rows are each one node with their full path and their state.
- "Quitar" stays its own button.
- Settings rows are unchanged.

**Tests:**
- `NavPaneTest#theActiveRecentIsOneScreenReaderNodeThatSaysItsPathAndThatItIsSelected`
- `NavPaneTest#anUnavailableRecentIsOneScreenReaderNodeWithItsPathAndItsQuitarStaysItsOwnButton`

### WR-03: The left panel stays live under the settings' time sheet

**Files modified:** `ui/settings/SettingsScreen.kt`, `ui/AppRoot.kt`, `ui/layout/NavPane.kt`, `ui/AppViewModel.kt`
**Commits:** ab74a20 (red), d05caf0 (fix)
**Applied fix:**
- `SettingsCallbacks.onTimeSheetOpen` reports when the sheet opens and closes, and reports false when the screen leaves, through a `DisposableEffect`.
- `SettingsHost` forwards it to `AppViewModel.reportContentOverlay`.
- `NavPaneHost` adds `contentOverlayOpen` to `inert`, per ADR-204 and Q10.

**Test:** `NavPaneTest#theTimeSheetOfTheSettingsMakesThePanelInertAndClosingItBringsItBack`. Under the sheet:
- the panel is hidden from accessibility;
- screen and tag taps change nothing;
- the file is byte-identical.

After back closes the sheet, the panel works again.

### WR-04: A batch discarded as `CONTEXT_CHANGED` shows identical "before" and "now" lines and no reason

**Files modified:** `ui/components/DiscardPanel.kt`, `.spec/decisions.md` (new ADR-219), `.spec/04-file-sync.md` (one sentence in §3.5)
**Commits:** 400cae5 (red), cdd5045 (fix)
**Applied fix:** for `DiscardReason.CONTEXT_CHANGED` only, "Ver qué pasó" adds one line in `textSecondary` under "Como está ahora":

> «Las líneas siguen igual, pero lo que las rodea cambió, así que la corrección ya no sería la misma.»

- **Other discards:** unchanged.
- **Spec record:** the copy is new, so it is recorded as **ADR-219**. Its Motivo says it is a reading made by the review fixer, "Pendiente de confirmación del usuario", following the ADR-212 pattern.
- **Spec line:** spec 04 §3.5 gets one sentence that cites ADR-219 as pending.
- **Ticks:** no criterion was ticked.

**Tests:** `DiscardPanelTest`:
- a `CONTEXT_CHANGED` discard shows its lines twice and the note once;
- a `TARGET_CHANGED` discard shows no note.

**Needs the user's confirmation:** the wording above (ADR-219).

### WR-05: A panel tap on a recent that can no longer be opened fails silently, after leaving the day view or the ritual

**Files modified:** `domain/EntryUseCases.kt`, `data/FileRepository.kt`, `ui/AppViewModel.kt`, `test/.../LeftPanelSelectionTest.kt`
**Commits:** a221da1 (red), eb8110f (fix)
**Applied fix:**
- `switchFile(path, beforeSwitch)` checks that the file exists before it runs `beforeSwitch`. `beforeSwitch` is the step that leaves the day view or the ritual, per ADR-207(a)(d).
- If the file is missing, the recents are read again (`FileRepository.refreshRecents`), and the recent shows as unavailable: dimmed with "Quitar" and no message text. This is the existing behavior of spec 04 §3.2, spec 15 §6 and ADR-196.
- The screen does not change.
- No new copy, so there is no ADR.

**Tests:**
- `LeftPanelSelectionTest#aPanelTapOnARecentThatNoLongerExistsLeavesTheDayViewShownAndMarksTheRecentUnavailable`
- `LeftPanelSelectionTest#aPanelTapOnARecentThatNoLongerExistsDuringTheRitualKeepsTheRitualShown`

### IN-01: Leaving the ritual from the panel while a decision is in flight loses its result notice

**Files modified:** `ui/AppViewModel.kt`, `ui/AppRoot.kt`
**Commits:** 2bd6443 (red), 0390785 (fix)
**Applied fix:**
- `AppViewModel.collectRitual(ritual)` collects `merge(ritual.results, ritual.events)` in the app's `viewModelScope`, once per ritual instance. It replaces `RitualHost`'s `LaunchedEffect`, which was cancelled when the ritual left the screen.
- `Completed` is handled as before. `RitualViewModel` only emits it while the ritual is entered, so it never pulls the user off another screen.

**Test:** `NavPaneTest#aRitualDecisionStillWritingWhenThePanelLeavesTheRitualStillShowsItsResult`.
1. "Migrar" is tapped and its write is held (`FaultyFileOps.beforeReplace`).
2. The panel leaves for Terminadas.
3. The write is released.
4. "Tarea migrada" and "Deshacer" are shown.

### IN-02: Two quick panel taps on different recents can end on the first file, and re-tapping the file being loaded reloads it

**Files modified:** `ui/AppViewModel.kt`, `test/.../data/GatedReadFileOps.kt` (adds a read counter)
**Commits:** 96c6c14 (red), f8a76c3 (fix)
**Applied fix:**
- **One switch at a time.** `AppViewModel` keeps one switch job (`switchTo`) for the panel and the state-card recents. A new tap cancels the previous switch, so the last tap wins. Cancelling is safe because `switchFile` only suspends before it clears the undo stack and after the repository already owns the change.
- **The loading file counts as active.** `pendingPath` makes the file that is still loading count as active, so a second tap on it does nothing. Before the fix, that second tap cleared the undo stack again and read the file a second time.

**Tests:**
- `LeftPanelSelectionTest#tappingTheFileThatIsLoadingAgainDoesNotLoadItTwice`: the file is read once. This failed before the fix with 2 reads.
- `LeftPanelSelectionTest#twoQuickPanelTapsOnDifferentFilesEndOnTheFileTappedLast`.

**Note:** the second test also passed before the fix. The repository's FIFO mutex already applied the two `setActiveFile` calls in tap order, so "ends on the first file" could not be reproduced deterministically. The test stays as a regression guard for the cancel path.

### IN-03: A calendar tap that races a file change can open an empty day view that stays

**Files modified:** `ui/AppViewModel.kt`, `ui/layout/NavPane.kt`
**Commits:** e1d230b (red, adds `AppViewModel.onDay`, which still navigates unconditionally), 9440e06 (fix)
**Applied fix:**
- `onDay(date)` checks the tapped day against the days the vanish rule last saw (`listedDays`, set in the existing collector).
- A day that is already gone has no entries, and a day without entries cannot be tapped (ADR-208), so the tap does nothing.
- If those days have not caught up yet, their next update applies the vanish rule to the opened day.

**Tests:**
- `LeftPanelSelectionTest#aTapOnADayThatIsNoLongerInTheFileDoesNothing`
- `LeftPanelSelectionTest#aTapOnADayOfTheFileOpensItsDayView`

### IN-04: The day-view panel-switch test passes whether or not the switch works

**Files modified:** `test/.../LeftPanelSelectionTest.kt`
**Commit:** 749369b. This is a test-only finding, so there is one commit and no fix to production code.
**Applied fix:**
- **Renamed tests:** the two tests are now `aPanelTapOnAnotherFileFromADayViewShowsPendientesOnceTheSwitchIsAccepted` and `aPanelTapOnAnotherFileFromTheRitualLeavesItAndShowsPendientesOnceTheSwitchIsAccepted`.
- **What they check:** they hold the new file's read (`GatedReadFileOps`) and assert that this read is reached while the old file is still loaded. Only then do they release and expect the new file.
- **Mutation check:** I made `onPanelRecent` navigate only, without switching. Both tests failed with "the switch reads the second file".

**Note:** the finding was partly overstated. The old test already timed out if the switch never happened. I did not adopt the reviewer's suggested ordering, which was to show Pendientes only after `Loaded(second)`. It would contradict two rules:
- ADR-196: the vanish rule would clear the Pendientes filter that the switch only prunes.
- ADR-207(d): "Salir y luego cambia".

Navigation therefore happens after the switch is accepted (the existence check, WR-05) and before the read. The real gap behind this finding was WR-05.

### IN-05: The empty-batch guard in `EntryUseCases.fixAll` (necessity)

**Files modified:** `domain/EntryUseCases.kt`, `test/.../EntryUseCasesTest.kt`
**Commits:** f3efaf2 (red), 7e9157a (fix)
**Status:** fixed: requires human verification (necessity finding)
**Applied fix:** I kept the guard and did not remove it. The use case is public, and `Actions.fixAll` `require`s a batch with items. Without the guard, a future empty call would throw instead of returning a result. The guard now returns `UseCaseResult.Done()` (nothing written, nothing pushed) instead of `RolledBack(NOTHING_TO_FIX)`, which the app would have shown as "No se pudo guardar el cambio". I removed the unused `NOTHING_TO_FIX` constant.
**Test:** `EntryUseCasesTest#fixAllWithAnEmptyBatchHasNothingToWriteAndIsNotAFailure`

### IN-06: The "Corregir todo" button and the action read the batch from two different flows

**Files modified:** `domain/projection/FormatProblems.kt`, `ui/AppViewModel.kt`, `ui/AppRoot.kt`
**Commits:** fae3b4f (red, adds `FormatProblemList.fixAll`, not read yet), be54cff (fix)
**Applied fix:**
- **One batch per load.** `FormatProblemList` carries `fixAll = FixEdits.fixAll(model)` of its own model, computed once per load in `FormatProblems.of` on the existing Default dispatcher.
- **One source for button and confirmation.** The `fixAllPreview` flow is gone. The list shows "Corregir todo" when its own list has a batch with items, and `onFixAll(problems)` opens the confirmation with that same list's model and batch.
- **Kept function.** `EntryUseCases.fixAllPreview` stays: tests use it, and ADR-213 names it.

**Test:** `FormatFixAllTest#theConfirmationListsTheBatchOfTheModelTheButtonWasShownFrom`. The confirmation holds the same batch object as the list. The race itself cannot be reproduced deterministically, so the test checks the single source instead.

## Other commit

- **b7d16ce** `test(05): the panel and race tests wait for the view model's work before resetting Main`.
  - **What failed:** a full run once failed `LifecycleObserveTest` with `UncaughtExceptionsBeforeTest`.
  - **Cause:** after `store.clear()`, a cancelled `flowOn(Dispatchers.Default)` producer of a cleared `AppViewModel` resumed on Main after `resetMain()`.
  - **Fix:** the tear-downs of `LeftPanelSelectionTest` and `FileSwitchRaceTest` now join the `viewModelScope` job before `resetMain()`.
  - **Scope:** test-only, with no change to production code.

## Pending for the user

- **ADR-219 (WR-04):** confirm or change the sentence «Las líneas siguen igual, pero lo que las rodea cambió, así que la corrección ya no sería la misma.».
- **05-REVIEW.md:** its format has no per-finding status field, only the global `status: issues_found`, which a re-review sets. It was left unchanged, and this report holds the outcome of each finding.

---

_Fixed: 2026-12-08_
_Fixer: Claude (gsd-code-fixer)_
_Iteration: 1_
