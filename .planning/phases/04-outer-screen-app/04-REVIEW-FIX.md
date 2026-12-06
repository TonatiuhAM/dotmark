---
phase: 04-outer-screen-app
fixed_at: 2026-12-05T19:50:00Z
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
- Fixed: 9, all in full (WR-06, WR-08 and WR-09 were first fixed in part; the user decisions of 2026-12-05, ADR-180, closed the rest)
- Skipped: 1 (WR-01, accepted by the user)

No fix changes which lines a write touches (the follow-up for ADR-180 only adds accessibility semantics). Every write still goes through `FileRepository.write` with the same anchors. Two fixes make the app write less: a repeated gesture is now ignored (WR-04), and a failed undo is not put back after a file switch (WR-02).

**Where the work ran:** in this worktree (`/home/tona/repos/dotmark/.claude/worktrees/phase-03-context`, branch `gsd/phase-03-context`) directly, as the orchestrator specified. No nested worktree and no recovery sentinel were created, so there was nothing to clean up. The verification below ran in this checkout.

## Verification

Command, run once after all commits including the ADR-180 follow-up, with `--rerun-tasks` so nothing was reused from cache:

```
JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug --offline --rerun-tasks
```

Result: `BUILD SUCCESSFUL`, 52 tasks executed.

| Suite | Tests | Failed | Errors | Skipped |
|-------|-------|--------|--------|---------|
| `:core:test` | 317 | 0 | 0 | 0 |
| `:app:testDebugUnitTest` | 634 | 0 | 0 | 0 |
| `:app:assembleDebug` | `app-debug.apk` built | | | |

The counts come from the JUnit XML reports in `core/build/test-results/test` and `app/build/test-results/testDebugUnitTest`. The total is 951. The first run of this fix (nine commits) gave 317 + 622 = 939; the ADR-180 follow-up adds 12 tests (11 in the new `PaneTitlesTest`, 1 in `SettingsScreenTest`). The instrumented tests (`app/src/androidTest`) were not run: they need a device.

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

**Status:** fixed (state names confirmed by the user, ADR-180 point 100)
**Files modified:** `app/src/main/java/dev/tonatiuham/dotmark/ui/components/TaskRow.kt`, `app/src/main/java/dev/tonatiuham/dotmark/ui/components/StateIndicators.kt`
**Tests:** `RowsTest.everyTaskStateIsReadWithTheRowNotOnlyTheNextAction`, `RowsTest.aNoteHasNoTaskStateDescription`
**Commit:** 73b442b
**Applied fix:** `EntryBody` sets `stateDescription` on the clickable row body for task rows, from `TaskState.stateName()`: Pendiente, Hecha, Migrada, Cancelada, Desconocido. These are the state names of the table in `.spec/03-markdown-format.md` (section 3.2), not new wording. The indicator keeps its action label ("Marcar como hecha" and so on).

### WR-06: Picker path mapping, and `switchFile` commits a path it never checked

**Status:** fixed (the `home:` mapping is kept as it is, by user decision, ADR-180 point 97)
**Files modified:** `app/src/main/java/dev/tonatiuham/dotmark/data/FileRepository.kt`, `app/src/main/java/dev/tonatiuham/dotmark/domain/EntryUseCases.kt`, `app/src/main/java/dev/tonatiuham/dotmark/ui/settings/SettingsViewModel.kt`
**Tests:** `EntryUseCasesTest.switchingToAPathThatDoesNotExistChangesNothing`, `SettingsViewModelTest.aPickedPathThatDoesNotExistIsToldAsNotLocalAndTheActiveFileStays`
**Commits:** a114884 (code); bc0d661 (spec and ADR-180)
**Applied fix:** `FileRepository.fileExists(path)` is new. `EntryUseCases.switchFile` checks it before it clears the undo stack or touches the preferences. A missing path gives `RolledBack(FILE_NOT_FOUND)` and nothing changes: the active file, the recents and the undo stack stay as they were. `applyPickedFile` turns that result into the existing approved message `PICK_NOT_LOCAL_MESSAGE` ("No se pudo usar ese archivo. Elige uno del almacenamiento del teléfono.", UI-SPEC D-13). A wrong mapping therefore no longer overwrites the working active file.
**User decision:** document ids with a prefix other than `primary` (`home:` and the like) keep the mapping `/storage/{prefix}/{rest}` and no secondary-profile support is added. The existence check stays, and it is now written in 04 section 3.1 and ADR-180.

### WR-08: Notices are never announced, and the sheets, menu and panels do not hide the content behind them

**Status:** fixed: requires human verification (not confirmed with TalkBack)
**Files modified:** `components/Banner.kt`, `components/UndoSnackbar.kt`, `components/DiscardPanel.kt`, `layout/Shell.kt`, `layout/ScreensMenu.kt`, `sheets/GlassSheet.kt`, `AppRoot.kt` (all under `app/src/main/java/dev/tonatiuham/dotmark/ui/`), and for the titles also `sheets/EditSheet.kt`, `sheets/EntryComposer.kt`, `sheets/FormatFixes.kt`, `filter/TagFilterSheet.kt`, `settings/TimePickerSheet.kt`
**Tests:** `UndoSnackbarTest.theNoticeTextsAreLiveRegionsSoTalkBackReadsThemWhenTheyAppear`, `SheetsFlowTest.anOpenSheetHidesTheListTheRailAndThePlusFromAccessibilityAndClosingItBringsThemBack`, `SheetsFlowTest.theScrimOfASheetIsAButtonThatSaysItCloses`, and the new `PaneTitlesTest` (11 tests: every sheet, the menu, the panel and the "Cerrar" scrims)
**Commits:** 0e9d030 (live regions, hidden background, scrims); 76acb1e (pane titles)
**Applied:**
- The text of `GlassNotice` (so the undo notice and the failure messages) and of `Banner` has `liveRegion = Polite`. The text is the live region, not the surface, so the "Deshacer" and banner buttons keep their own focus.
- `Shell` has a new `backgroundHidden` parameter. While a sheet, the screens menu or the "Ver qué pasó" panel is open, the list, the banner stack, the rail and the "+" get `hideFromAccessibility()`. Nothing is hidden visually.
- The scrims of `GlassSheet`, `ScreensMenu` and `DiscardPanel` are `Role.Button` with `onClickLabel = "Cerrar"` (the user accepted the label, ADR-180 point 98).
- `GlassSheet` takes a required `title` and sets `paneTitle` on the sheet surface. Titles are the visible names that already exist (ADR-180 point 98): composer "Agregar tarea" or "Agregar nota" (follows the switch), edit sheet "Guardar cambios" ("Corregir" for a malformed entry), malformed fix sheet "Corregir", heading fix "Corregir encabezado", format list "Problemas de formato", filter sheet "Aplicar filtro", time picker "Guardar hora". `ScreensMenu` is announced as "Pantallas" (the name of its rail button) and `DiscardPanel` as "Ver qué pasó".
**Not done:** `isTraversalGroup`, left out because no decision asks for it.

### WR-09: Unlabeled controls in Settings

**Status:** fixed: requires human verification (not confirmed with TalkBack)
**Files modified:** `app/src/main/java/dev/tonatiuham/dotmark/ui/settings/SettingsScreen.kt`
**Tests:** `SettingsScreenTest.theControlsThatOnlyHaveAGlyphOrATimeSayWhatTheyBelongTo`, `SettingsScreenTest.theStepperButtonsAreReadAsReducirYAumentarTerminadasRecientesAndKeepTheirGlyphs`
**Commits:** ed44502 (swatches, notification switches and time buttons, "Quitar" of a recent); 7371c8d (stepper)
**Applied:**
- The 14 accent swatches get `contentDescription` from the English Catppuccin names that `.spec/01-design.md` lists; the user kept them untranslated (ADR-180 point 99).
- Each notification time button keeps its visible "09:00" and reads "{kind label} {time}", for example "Revisión de la noche 19:00" (ADR-180 point 99).
- The "-" and "+" of the recent-done stepper read "Reducir terminadas recientes" and "Aumentar terminadas recientes" and keep their glyphs and button role (ADR-180 point 99).
- Not part of the user's answers, applied in ed44502 with words that already exist: each notification switch reads its kind's visible label, and each "Quitar" of an unavailable recent reads "Quitar {path}".

## Skipped Issues

### WR-01: Entry screen renders the previous screen's rows under the new screen's title

**File:** `app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt:133-141`
**Reason:** skipped by the orchestrator's instruction: accepted by the user (item 26, ADR-169), as recorded in `04-REVIEW-DISPOSITION.md`. A one-frame title over the previous rows is acceptable. No code was changed.
**Original issue:** after `navigate(...)` the new `screen` is visible to composition before the background projection of the new screen lands, so the new title and filter row show over the old list for one or more frames.

## Resolved user decisions

The user answered the open points of WR-06, WR-08, WR-09 and WR-10 on 2026-12-05 by accepting the proposals as written. They are recorded as ADR-180 in `.spec/decisions.md` and carried to `.spec/01-design.md` section 7.1, `.spec/04-file-sync.md` section 3.1, `.spec/15-settings.md` section 4 and the UI-SPEC copy table (commit bc0d661).

| # | Point | Decision (ADR-180) | Where it landed |
|---|-------|--------------------|-----------------|
| 1 | WR-06, `home:` and other non-`primary` prefixes | Mapping stays as it is | no code change |
| 2 | WR-06, secondary user profile | Not supported | no code change |
| 3 | WR-06, record the existence check | Recorded in 04 section 3.1 and ADR-180 | bc0d661 |
| 4 | WR-08, pane titles | The visible name of each surface (list above) | 76acb1e |
| 5 | WR-08, scrim label | "Cerrar" accepted | 0e9d030 |
| 6 | WR-09, stepper | "Reducir terminadas recientes" / "Aumentar terminadas recientes" | 7371c8d |
| 7 | WR-09, swatch names and time button | English Catppuccin names kept; "{kind label} {time}" | ed44502 |
| 8 | WR-10, state names | Pendiente, Hecha, Migrada, Cancelada, Desconocido | 73b442b |

## Still open (not a user decision)

- **WR-07, WR-08 and WR-10 on a device.** The tests check the semantics tree, not what TalkBack exposes (the review's own caveat). A pass on the Fold with TalkBack is still needed: custom actions on the row body, live-region announcements, pane titles read when a sheet, the menu or the panel opens, the hidden background behind sheets, and the state read out with the text.
- **Stepper value.** The number between "-" and "+" is still a detached `Text`; the decisions did not say it should read as "Terminadas recientes en el home: N", so it was not changed.

## Notes for the disposition table

- WR-02, WR-03, WR-04, WR-05, WR-06, WR-07, WR-08, WR-09, WR-10: fixed.
- WR-01: accepted (unchanged).
- The seven Info findings are untouched (scope `critical_warning`); IN-03 to IN-07 remain open, IN-01 and IN-02 remain accepted.

## Follow-up commits (ADR-180)

| Commit | What |
|--------|------|
| bc0d661 | `docs(04)`: ADR-180, 01 section 7.1, 04 section 3.1, 15 section 4, UI-SPEC copy table |
| 76acb1e | `fix(04)`: WR-08 pane titles for sheets, menu and panel; `PaneTitlesTest` |
| 7371c8d | `fix(04)`: WR-09 stepper names; `SettingsScreenTest` |

---

_Fixed: 2026-12-05_
_Fixer: Claude (gsd-code-fixer)_
_Iteration: 1_
