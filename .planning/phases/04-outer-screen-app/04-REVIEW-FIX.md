---
phase: 04-outer-screen-app
fixed_at: 2026-12-05T17:45:00Z
review_path: .planning/phases/04-outer-screen-app/04-REVIEW.md
iteration: 1
findings_in_scope: 10
fixed: 9
skipped: 1
status: partial
---

# Phase 4: Code Review Fix Report

**Fixed at:** 2026-12-05
**Source review:** `.planning/phases/04-outer-screen-app/04-REVIEW.md`
**Iteration:** 1
**Scope:** `critical_warning` (CR/WR only; the seven IN findings are out of scope and stay open in the disposition table).

**Summary:**
- Findings in scope: 10 (WR-01 to WR-10; there are no Critical findings)
- Fixed: 9 (6 in full, 3 partly: WR-06, WR-08, WR-09, with the rest under "Needs user decision")
- Skipped: 1 (WR-01, accepted by the user)

No fix changes which lines a write touches. Every write still goes through `FileRepository.write` with the same anchors. Two fixes make the app write less: a repeated gesture is now ignored (WR-04), and a failed undo is not put back after a file switch (WR-02).

**Where the work ran:** in this worktree (`/home/tona/repos/dotmark/.claude/worktrees/phase-03-context`, branch `gsd/phase-03-context`) directly, as the orchestrator specified. No nested worktree and no recovery sentinel were created, so there was nothing to clean up. The verification below ran in this checkout.

## Verification

Command, run once after all nine commits, with `--rerun-tasks` so nothing was reused from cache:

```
JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug --offline --rerun-tasks
```

Result: `BUILD SUCCESSFUL`, 52 tasks executed.

| Suite | Tests | Failed | Errors | Skipped |
|-------|-------|--------|--------|---------|
| `:core:test` | 317 | 0 | 0 | 0 |
| `:app:testDebugUnitTest` | 622 | 0 | 0 | 0 |
| `:app:assembleDebug` | `app-debug.apk` built | | | |

The counts come from the JUnit XML reports in `core/build/test-results/test` and `app/build/test-results/testDebugUnitTest`. The total is 939; the review reported 923, so this run adds 16 tests. The instrumented tests (`app/src/androidTest`) were not run: they need a device.

## Fixed Issues

### WR-02: A failed undo can push a stale entry back after the file switch cleared the stack

**Status:** fixed: requires human verification (logic change)
**Files modified:** `app/src/main/java/dev/tonatiuham/dotmark/domain/UndoStack.kt`, `app/src/main/java/dev/tonatiuham/dotmark/domain/TaskUseCases.kt`
**Tests:** `UndoChainTest.aFailedUndoDoesNotPushItsEntryBackAfterTheStackWasCleared`, `UndoStackTest.popWithGenerationReturnsTheEntryAndItsGenerationAndNullWhenEmpty`
**Commit:** 3bd8da1
**Applied fix:** `UndoStack.popWithGeneration()` pops the entry and reads the generation under the same lock. `TaskUseCases.restore` now puts the entry back with `pushIfGeneration`, so a `clear()` from a file switch while the undo write was in flight drops the entry instead of re-pushing it onto the new file's stack. Plain `pop()` and `push()` stay for the other callers.

### WR-03: Startup race between `start()` and the observer's `refresh()`, and `start()` re-runs on every fold/unfold

**Status:** fixed: requires human verification (ordering and lifecycle change)
**Files modified:** `app/src/main/java/dev/tonatiuham/dotmark/ui/RepositoryLifecycle.kt`, `app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt`, `app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt`
**Tests:** new `RepositoryStartupTest` (2 tests)
**Commit:** 96e5247
**Applied fix:** `RepositoryLifecycleEffect` is now one `LaunchedEffect`: `ensureStarted()` and then `observeWhileStarted(...)`, so the first `refresh()` can never run before the stored active file is loaded. `AppViewModel.ensureRepositoryStarted()` runs `repository.start()` through a lazy `viewModelScope` job. It starts once per ViewModel and later calls only wait. An Activity recreation (fold or unfold) therefore no longer re-runs `start()`, resets the fingerprint or suppresses the `ExternalChange` event. The review suggested `AppViewModel.init`. I did not do that, because many tests build an `AppViewModel` over repositories they set up themselves, and starting from `init` would change what they observe. The lazy job gives the same once-per-process behavior. The first test gates `start()` and checks that the state stays `Loading` (never `NoFile`) until it is released. The second checks that repeated calls do not read the file again.

### WR-04: A second tap on an optimistically-updated row sends a stale-model action and shows a false "No se aplicó el cambio"

**Status:** fixed: requires human verification (logic change)
**Files modified:** `app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt`, `app/src/main/java/dev/tonatiuham/dotmark/ui/ritual/RitualViewModel.kt`
**Tests:** new `DoubleTapGuardTest`, `RitualViewModelTest.aSecondDecisionOnTheCardThatWasJustDecidedIsIgnoredNotReportedAsADiscard`
**Commit:** 8a0bcc1
**Applied fix:**
- Lists: `perform` returns at once when the row already has an override bound to the same model the gesture was built from. An override bound to an older model does not block, so a tap on the re-projected list still works. I checked that `DoubleTapGuardTest` fails with the guard disabled.
- Ritual: `RitualViewModel` remembers the last card (model and index) whose decision came back `Done`, and `decide` ignores that same card. I did not use the review's "compare `card.model` with the loaded model" variant. It would also swallow a genuine stale decision after an external edit, which must still produce the discard banner. The existing `aDecisionOnALineThatChangedOutside...` test covers that and still passes.

### WR-05: A corrupt or unreadable preferences file crashes the app on every launch

**Status:** fixed
**Files modified:** `app/src/main/java/dev/tonatiuham/dotmark/data/PreferencesStore.kt`
**Tests:** `PreferencesStoreTest.aCorruptPreferencesFileReadsAsEmptyDefaultsAndStaysUsable` (fails without the fix)
**Commit:** 6a98a51
**Applied fix:** `PreferenceDataStoreFactory.create` gets `ReplaceFileCorruptionHandler { emptyPreferences() }`. All three readers (`activeFile`, `recents`, `settings`) go through one `data` flow that catches `IOException` and emits `emptyPreferences()`, so a bad file reads as spec defaults with no active file. Other exceptions still propagate. Write failures (`dataStore.edit` on a full disk) are not covered; the review did not ask for that.

### WR-07: TalkBack custom actions for Migrar/Cancelar sit on a non-merged container

**Status:** fixed: requires human verification (not confirmed with TalkBack)
**Files modified:** `app/src/main/java/dev/tonatiuham/dotmark/ui/components/SwipeRow.kt`, `app/src/main/java/dev/tonatiuham/dotmark/ui/components/TaskRow.kt`
**Tests:** `SwipeRowTest.theCustomActionsOfARealRowSitOnItsClickableBodyAndNotOnTheWrapper`; the existing custom-action tests in `SwipeRowTest` and `ActionsUiTest` were adapted or pass unchanged
**Commit:** 1652586
**Applied fix:** `SwipeRow` no longer puts `customActions` on its wrapper. It builds them once (same labels, same `onSwipe` call, no haptic: ADR-162 and ADR-164) and provides them through `LocalSwipeCustomActions`. A new internal `Modifier.swipeCustomActions()` attaches them to a node. `EntryBody`, the clickable body of every task row, uses it, so the actions sit on a node TalkBack focuses. The tests prove the actions are on one clickable node and not on the wrapper. Whether TalkBack really lists them in the actions menu still needs a device check, as the review itself said. The ritual card has no consumer of the local. Migrar and Cancelar are buttons on the ritual screen, so no TalkBack user is left without them.

### WR-10: A task's state is exposed to screen readers only through its next action

**Status:** fixed (uses state names from spec 03; see "Needs user decision")
**Files modified:** `app/src/main/java/dev/tonatiuham/dotmark/ui/components/TaskRow.kt`, `app/src/main/java/dev/tonatiuham/dotmark/ui/components/StateIndicators.kt`
**Tests:** `RowsTest.everyTaskStateIsReadWithTheRowNotOnlyTheNextAction`, `RowsTest.aNoteHasNoTaskStateDescription`
**Commit:** 73b442b
**Applied fix:** `EntryBody` sets `stateDescription` on the clickable row body for task rows, from `TaskState.stateName()`: Pendiente, Hecha, Migrada, Cancelada, Desconocido. These are the state names of the table in `.spec/03-markdown-format.md` (section 3.2), not new wording. The indicator keeps its action label ("Marcar como hecha" and so on).

## Partly fixed

### WR-06: Picker path mapping, and `switchFile` commits a path it never checked

**Status:** partly fixed: requires human verification
**Files modified:** `app/src/main/java/dev/tonatiuham/dotmark/data/FileRepository.kt`, `app/src/main/java/dev/tonatiuham/dotmark/domain/EntryUseCases.kt`, `app/src/main/java/dev/tonatiuham/dotmark/ui/settings/SettingsViewModel.kt`
**Tests:** `EntryUseCasesTest.switchingToAPathThatDoesNotExistChangesNothing`, `SettingsViewModelTest.aPickedPathThatDoesNotExistIsToldAsNotLocalAndTheActiveFileStays`
**Commit:** a114884
**Applied (defensive part):** `FileRepository.fileExists(path)` is new. `EntryUseCases.switchFile` checks it before it clears the undo stack or touches the preferences. A missing path gives `RolledBack(FILE_NOT_FOUND)` and nothing changes: the active file, the recents and the undo stack stay as they were. `applyPickedFile` turns that result into the existing approved message `PICK_NOT_LOCAL_MESSAGE` ("No se pudo usar ese archivo. Elige uno del almacenamiento del teléfono.", UI-SPEC D-13). A wrong mapping therefore no longer overwrites the working active file. The recents `onRecent` path goes through the same check; an available recent exists by definition.
**Not done:** the `home:` mapping and the secondary-profile root. See "Needs user decision".

### WR-08: Notices are never announced, and the sheets, menu and panels do not hide the content behind them

**Status:** partly fixed
**Files modified:** `components/Banner.kt`, `components/UndoSnackbar.kt`, `components/DiscardPanel.kt`, `layout/Shell.kt`, `layout/ScreensMenu.kt`, `sheets/GlassSheet.kt`, `AppRoot.kt` (all under `app/src/main/java/dev/tonatiuham/dotmark/ui/`)
**Tests:** `UndoSnackbarTest.theNoticeTextsAreLiveRegionsSoTalkBackReadsThemWhenTheyAppear`, `SheetsFlowTest.anOpenSheetHidesTheListTheRailAndThePlusFromAccessibilityAndClosingItBringsThemBack`, `SheetsFlowTest.theScrimOfASheetIsAButtonThatSaysItCloses`
**Commit:** 0e9d030
**Applied:**
- The text of `GlassNotice` (so the undo notice and the failure messages) and of `Banner` has `liveRegion = Polite`. The text is the live region, not the surface, so the "Deshacer" and banner buttons keep their own focus. A failed write or a discard is now announced.
- `Shell` has a new `backgroundHidden` parameter. While a sheet (`sheetOpen`), the screens menu or the "Ver qué pasó" panel is open, the list, the banner stack, the rail and the "+" get `hideFromAccessibility()`. TalkBack can no longer reach the "+" behind an open edit sheet. The notices and the overlays themselves stay reachable. Nothing is hidden visually.
- The scrims of `GlassSheet`, `ScreensMenu` and `DiscardPanel` are now `Role.Button` with `onClickLabel = "Cerrar"`. "Cerrar" is the approved close label already used by the discard panel (UI-SPEC).
**Not done:** pane titles for the sheets, menu and panel. See "Needs user decision".

### WR-09: Unlabeled controls in Settings

**Status:** partly fixed
**Files modified:** `app/src/main/java/dev/tonatiuham/dotmark/ui/settings/SettingsScreen.kt`
**Tests:** `SettingsScreenTest.theControlsThatOnlyHaveAGlyphOrATimeSayWhatTheyBelongTo`
**Commit:** ed44502
**Applied, using only words that already exist:**
- The 14 accent swatches get `contentDescription` from the Catppuccin names that `.spec/01-design.md` already lists (Rosewater, Flamingo, Pink, Mauve ... Lavender), built from the `Accent` enum names.
- Each notification switch gets the kind's visible label as its description ("Ritual de migración", "Revisión de la tarde", "Revisión de la noche").
- Each notification time button keeps its visible "09:00" and gets the description "{kind label} {time}", for example "Revisión de la noche 19:00".
- Each "Quitar" of an unavailable recent gets "Quitar {path}", so it says which file it forgets.
**Not done:** the "-" and "+" of the recent-done stepper. See "Needs user decision".

## Skipped Issues

### WR-01: Entry screen renders the previous screen's rows under the new screen's title

**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt:133-141`
**Reason:** skipped by the orchestrator's instruction: accepted by the user (item 26, ADR-169), as recorded in `04-REVIEW-DISPOSITION.md`. A one-frame title over the previous rows is acceptable. No code was changed.
**Original issue:** after `navigate(...)` the new `screen` is visible to composition before the background projection of the new screen lands, so the new title and filter row show over the old list for one or more frames.

## Needs user decision

Each item below is the part I did not apply, because the specs, ADRs and UI-SPEC do not define it. CLAUDE.md rules 3, 4 and 6 apply: I did not choose a behavior or invent copy.

1. **WR-06, `home:` and other non-volume document-id prefixes.** `FilePathResolver.resolve` maps any head other than `primary` to `/storage/{head}/{rest}`. `.spec/04-file-sync.md` only says that a URI that cannot be turned into a real path is rejected, and A5 only covers `primary:`. Question: should `home:` map to `Documents` under the primary root, should unknown non-volume heads be refused as `NotLocal`, or should the mapping stay as it is? The existence check above already protects the active file, but a `home:` pick is still reported as "not local" instead of working. The review itself says `home:` was not verified on a device.
2. **WR-06, secondary user profile.** `primary` is fixed to `/storage/emulated/0`; a secondary profile uses `/storage/emulated/<userId>`. Question: is a secondary profile a supported case? If yes, how should the user id be obtained?
3. **WR-06, record the new rule?** `switchFile` now refuses a path that does not exist and tells it with the existing "No se pudo usar ese archivo..." text. Question: do you want this recorded as a new ADR in `.spec/decisions.md` (and mentioned in `.spec/04-file-sync.md` "Selección del archivo"), or is it covered by ADR-143? I did not edit `.spec/`.
4. **WR-08, pane titles.** A screen reader hears no announcement when a sheet, the screens menu or the discard panel opens. A `paneTitle` needs a spoken name for each: edit sheet, composer, filter sheet, format-problem list, malformed-fix sheet, screens menu, "Ver qué pasó". None is in the UI-SPEC copy table. Question: which wording, or are the visible headings of each sheet enough as titles? `isTraversalGroup` was left out for the same reason.
5. **WR-08, scrim label.** I reused "Cerrar" for the scrims. Question: is that acceptable for sheets and the menu, or do you want a different spoken label?
6. **WR-09, stepper.** The "-" and "+" buttons of "Terminadas recientes en el home" are still read as "guion" and "más", and the number is a detached `Text`. The review proposes "Reducir terminadas recientes" and "Aumentar terminadas recientes". Neither is in the UI-SPEC. Question: confirm that wording (or give another), and whether the number should read as "Terminadas recientes en el home: N".
7. **WR-09, the descriptions I did compose.** The swatch names are the English Catppuccin names, left untranslated as in spec 01. The time button reads "{kind label} {time}". Question: do you want the swatch names translated, or a different time-button phrasing?
8. **WR-10, state names.** I used the state names from the spec 03 table (Pendiente, Hecha, Migrada, Cancelada, Desconocido) as the spoken state. Question: is that the wording you want for a screen reader, in particular "Desconocido" for an unknown state?
9. **WR-07, WR-08, WR-10 on a device.** The tests check the semantics tree, not what TalkBack exposes (the review's own caveat). A pass on the Fold with TalkBack is still needed: custom actions on the row body, live-region announcements, the hidden background behind sheets, and the state read out with the text. I added them to the human check list in this report because the review disposition has no entry for them.

## Notes for the disposition table

- WR-02, WR-03, WR-04, WR-05, WR-07, WR-10: fixed.
- WR-06, WR-08, WR-09: partly fixed, rest open as listed above.
- WR-01: accepted (unchanged).
- The seven Info findings are untouched (scope `critical_warning`); IN-03 to IN-07 remain open, IN-01 and IN-02 remain accepted.

---

_Fixed: 2026-12-05_
_Fixer: Claude (gsd-code-fixer)_
_Iteration: 1_
