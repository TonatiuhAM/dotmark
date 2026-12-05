---
phase: 04-outer-screen-app
plan: 13
subsystem: ui
tags: [compose, optimistic-ui, undo, notices, swipe, talkback, accessibility, robolectric]
status: complete

requires:
  - phase: 04-outer-screen-app
    provides: 04-05 TaskUseCases, UseCaseResult and UndoStack; 04-10 SwipeRow and rows; 04-11 Shell; 04-12 entry lists, banners
provides:
  - Optimistic row overrides (RowOverride, applyOverrides) applied over current and recentDone before they are exposed
  - AppViewModel gestures (onCircleTap, onSwipe), notice queue (Notice.Undo, Notice.Message), discard banner state, onUndo, onNoticeTimeout
  - GlassNotice, UndoSnackbar and noticeTimeoutMillis (5 s or the accessibility recommendation when longer)
  - DiscardPanel ("Ver qué pasó": Qué se intentó, Como estaba, Como está ahora or Ya no existe, Cerrar)
  - TalkBack custom actions Desmigrar and Descancelar (ADR-162) and cancel-on-window-change for a swipe in progress (ADR-163)
affects: [04-14, 04-16, 04-19, 04-21]

actuals:
  tokens: 14800
  tasks: 3
  commits: 6
plan_head_before: c53e7ec49eb08e5f65fd1a6ceed2edd353b81b19
plan_head_after: 26d7856e38b2b404a46efa57986d4d714ec695f3

tech-stack:
  added: []
  patterns:
    - "Optimistic overrides are bound to the JournalModel instance they were set against (identity), so the projection of the model a write publishes replaces them with no flicker back; any non-Done result removes the override at once"
    - "A notice carries a unique id; the countdown LaunchedEffect is keyed by it, so a new notice with the same text restarts the 5 s"
    - "The swipe AnchoredDraggableState is remembered per window signature (width, height, smallest width, orientation, density): a fold, unfold or resize replaces it, dropping the gesture without ever settling it"
    - "UI tests that wait for file writes poll in real time (waitFor): waitUntil counts the test clock and gave up before the IO thread finished"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/RowOverrides.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/components/UndoSnackbar.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/components/DiscardPanel.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/ActionsUiTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/UndoSnackbarTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/lists/EntryList.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/components/SwipeRow.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/SwipeRowTest.kt
    - .spec/04-file-sync.md
    - .spec/06-task-actions.md

key-decisions:
  - "The notice comes only from the UseCaseResult (WriteOutcome); RepositoryEvent.ActionDiscarded is not observed, so one discarded write shows one banner (IN-01)"
  - "After a Done result the override stays until the projection of the new model replaces it (it only applies to the model it was set against); every other result removes it immediately"
  - "A discarded undo shows its warning as a Message that carries the next entry; the next undo notice appears when the warning times out"
  - "TalkBack custom actions are derived from the anchored swipe directions, so they cannot drift from the swipes"

requirements-completed: [ACT-03]

coverage:
  - id: D1
    description: "Circle tap and completed swipes update the row at once and call the matching TaskUseCases function; any outcome other than Done returns the row to its previous state"
    requirement: "ACT-01"
    verification:
      - kind: unit
        ref: "ActionsUiTest#circleTapCompletesOnlyThatLineOffersUndoAndUndoRestoresTheBytes, #rightSwipePastTheThresholdMigratesTheTaskAndOffersUndo, #leftSwipePastTheThresholdCancelsTheTaskAndOffersUndo, #aFailedWriteRollsTheRowBackAndShowsTheFailureNotice"
        status: pass
    human_judgment: false
  - id: D2
    description: "Undo chain: Deshacer undoes the newest entry and offers the next, a timeout hides the notice without popping its entry, no notice after uncheck, an empty stack shows no notice"
    requirement: "ACT-05"
    verification:
      - kind: unit
        ref: "ActionsUiTest#undoChainOffersTheNextEntryAndTheLastUndoRestoresTheOriginalBytes, #aNoticeThatTimesOutHidesButTheStackKeepsItsEntry, #uncheckingADoneTaskShowsNoNotice"
        status: pass
      - kind: unit
        ref: "UndoSnackbarTest#noticeTimeoutIsFiveSecondsOrTheAccessibilityRecommendationWhenLonger, #theNoticeTimesOutOnceAfterItsTimeoutAndNotBefore, #aLongerTimeoutKeepsTheNoticeLonger, #aNewNoticeWithTheSameTextRestartsTheCountdown, #deshacerCallsOnUndoAndNeverTheTimeout"
        status: pass
    human_judgment: false
  - id: D3
    description: "A discarded undo shows its warning, drops the entry and offers the next one; a discarded write shows exactly one banner and the Ver qué pasó panel with the repository's data as is, or Ya no existe"
    requirement: "STATE-01"
    verification:
      - kind: unit
        ref: "ActionsUiTest#anUndoWhoseLinesChangedOutsideShowsItsWarningThenOffersTheNextEntry, #aWriteDiscardedByAnExternalChangeShowsOneBannerAndTheWhatHappenedPanel, #theWhatHappenedPanelSaysYaNoExisteWhenTheLineIsGone"
        status: pass
    human_judgment: true
    rationale: "Glass look, placement and motion of the notice, banner and panel are judged on the device in plan 04-19; tests prove texts, state and file bytes only"
  - id: D4
    description: "Un-migrate with a modified copy keeps the copy and shows 'La copia ya se modificó, así que se dejó como está.'; un-migrate with an unmodified copy deletes it"
    requirement: "ACT-02"
    verification:
      - kind: unit
        ref: "ActionsUiTest#unMigratingWithAModifiedCopyKeepsTheCopyAndSaysSo, #theDesmigrarTalkBackActionUnMigratesLikeTheRightSwipe"
        status: pass
    human_judgment: false
  - id: D5
    description: "ADR-162: [>] rows expose Desmigrar and [-]/[/] rows Descancelar as TalkBack custom actions that call the same use cases as the swipes and play no haptic"
    requirement: "ACT-03"
    verification:
      - kind: unit
        ref: "SwipeRowTest#migratedRowExposesDesmigrarAndNothingElse, #cancelledRowExposesDescancelarAndNothingElse, #theCustomActionsOfEveryRowMirrorItsSwipeDirections, #pendingRowExposesMigrarAndCancelarAsCustomActions, #doneNoteAndMalformedRowsExposeNoCustomActions"
        status: pass
      - kind: unit
        ref: "ActionsUiTest#theDesmigrarTalkBackActionUnMigratesLikeTheRightSwipe, #theDescancelarTalkBackActionUnCancelsLikeTheLeftSwipe"
        status: pass
    human_judgment: true
    rationale: "Whether the labels read well with a real TalkBack session is judged on the device in plan 04-19"
  - id: D6
    description: "ADR-163: a fold, unfold or window resize during a swipe cancels the gesture and writes nothing"
    requirement: "ACT-02"
    verification:
      - kind: unit
        ref: "SwipeRowTest#aConfigurationChangeMidSwipeCancelsTheGestureAndCallsNothing, #aConfigurationChangeMidLeftSwipeCancelsTheGestureToo, #afterACancelledGestureTheRowSwipesNormallyAgain"
        status: pass
      - kind: unit
        ref: "ActionsUiTest#foldingOrUnfoldingMidSwipeCancelsTheGestureAndWritesNothing"
        status: pass
    human_judgment: true
    rationale: "The tests change the Compose Configuration; a real fold on the Z Fold (the system may also recreate the activity) is checked in the device run of plan 04-19"

duration: 15 min
completed: 2026-12-05
---

# Phase 4 Plan 13: Task actions, undo notices and the discard flow Summary

**Circle tap and the four swipes now write through the TaskUseCases with optimistic rows and rollback, a multi-level glass UndoSnackbar chain, failure and copy-kept messages, and a discarded-write banner whose "Ver qué pasó" panel shows the repository's data as is; plus the user-approved Desmigrar/Descancelar TalkBack actions and cancel-on-fold for a swipe in progress.**

## Performance

- **Duration:** 15 min (start 2026-12-05T20:13:33Z)
- **Tasks:** 3 plus the two user-approved additions
- **Commits:** 6 (measured from the ledger, `c53e7ec..26d7856`)
- **Files:** 5 created, 7 modified (4 main, 1 test, 2 specs)

## Accomplishments

- `AppViewModel.onCircleTap` and `onSwipe` set an optimistic `RowOverride` and call `toggleDone`, `migrate`, `unmigrate`, `cancel` or `uncancel`. The override is applied by `applyOverrides` over `current` and `recentDone` (so also `lastContent`): a row whose overridden kind no longer belongs on the screen leaves at once with the rows nested under it (a done row leaves Pendientes), context rows never leave.
- Results map exhaustively (no `else`): `Done` offers `UndoNotice(kind)` and, with `COPY_KEPT`, the copy-kept message; `Warn` sets the discard banner; `UndoDiscarded` shows "No se pudo deshacer: esas líneas cambiaron por fuera." and then offers the next entry; `RolledBack` shows "No se pudo guardar el cambio. El archivo no se modificó."; `NotReady` does nothing. `RepositoryEvent.ActionDiscarded` is not observed (IN-01).
- `GlassNotice`/`UndoSnackbar` are in-window glass notices (`GlassLevel.RAIL`, `radius.surface`) with a 48 dp action; the timeout is `max(5000, getRecommendedTimeoutMillis(5000, TEXT or CONTROLS))` and a timeout only hides the notice (the stack keeps its entry, D-09).
- `DiscardPanel` (scrim sibling plus `GlassSurface` SHEET, `radius.sheet`) lists Qué se intentó, Como estaba and Como está ahora or Ya no existe, with a 48 dp "Cerrar" (ADR-153); back and a scrim tap also close it (back closes the panel before the menu).
- `EntryList` wraps task rows (not notes, not malformed entries) in `SwipeRow`; `AppRoot` adds the discard `Banner` with "Ver qué pasó", the notice at the bottom start and the panel.
- ADR-162: `SwipeRow` derives its TalkBack custom actions from the anchored directions: Migrar/Cancelar (pending, UNKNOWN), Desmigrar (`[>]`), Descancelar (`[-]`, `[/]`); they call `onSwipe` and play no haptic (ADR-164).
- ADR-163: the swipe state is remembered per window signature, so a fold, unfold or resize mid-swipe drops the gesture without calling `onSwipe`.
- Specs 04 §7 (conflict policy criterion) and 06 §7 (circle tap, migrate, cancel, un-migrate copy deletion, release before the threshold) ticked.

## Task Commits

1. **Task 1: optimistic gestures, outcome mapping, notice state** - `b62df48` feat(04-13)
2. **Task 2: UndoSnackbar, discard banner and Ver qué pasó panel** - `73dd148` feat(04-13)
3. **Task 3: ActionsUiTest and UndoSnackbarTest** - `7e964df` test(04-13)
4. **Addition 1 (ADR-162): Desmigrar and Descancelar TalkBack actions** - `2ff077a` feat(04-13)
5. **Addition 2 (ADR-163): window change mid-swipe cancels the gesture** - `1520417` feat(04-13)
6. **Spec acceptance criteria ticked** - `26d7856` docs(04-13)

## Verification

- `./gradlew :core:test :app:testDebugUnitTest` exits 0 (448 app tests, 0 failures, 0 skipped).
- Plan verify commands: Task 1 (`assembleDebug`, `ListScreensTest`, `TracerEndToEndTest`), Task 2 (`ArchitectureGuardTest`, `ShellLayoutTest`), Task 3 (`ActionsUiTest` 14 tests, `UndoSnackbarTest` 5 tests) all pass.
- Acceptance greps: `fun onUndo`, `fun onNoticeTimeout`, `SwipeRow` in EntryList, `getRecommendedTimeoutMillis` in UndoSnackbar.kt, `Ya no existe` in DiscardPanel.kt all present; `class ActionsUiTest` present with at least 7 passing tests.
- Mutation checks: never removing the override on a non-Done result fails `aFailedWriteRollsTheRowBackAndShowsTheFailureNotice`; keying the swipe state on nothing instead of the window fails the three SwipeRowTest cases and the ActionsUiTest fold case.

## Decisions Made

- Overrides are bound to the model instance they were set against instead of a plain `Map<String, RowKind>`: the projection of the model a write publishes replaces them without a flicker back, and a stale override can never apply to another model.
- A discarded undo is a `Notice.Message` carrying the next `UndoKind`; when it times out the next undo notice appears. Notices have a unique id so equal texts restart the countdown.
- No new ADR: ADR-162 and ADR-163 already record the two additions ("implementado en el plan 04-13"); the points below are undecided and stay open questions, not ADRs.

## Deviations from Plan

### User-approved additions (recorded as the user asked)

**1. [User-approved - ADR-162] Desmigrar and Descancelar TalkBack actions**
- **Found during:** orchestrator brief for this plan (spec 06 §3.2/§3.3, UI-SPEC copy table)
- **Fix:** `SwipeRow` exposes one custom action per anchored direction (labels in `SwipeAction.talkBackLabel`); wiring to the use cases is the same `onSwipe` path as the swipes (`AppViewModel.onSwipe` maps UNMIGRATE to `unmigrate`, UNCANCEL to `uncancel`).
- **Files modified:** `SwipeRow.kt`, `SwipeRowTest.kt` (the old "rows that do not migrate or cancel expose no custom actions" test was split: done/note/malformed still none, migrated and cancelled now expose their action), `ActionsUiTest.kt`
- **Verification:** `SwipeRowTest` (labels per state, same call as the swipe, no haptic) and `ActionsUiTest` (both actions against real temp files)
- **Commit:** `2ff077a`

**2. [User-approved - ADR-163] Window change mid-swipe cancels the gesture**
- **Found during:** orchestrator brief (spec 06 §6, spec 14 §6, UI-SPEC swipe rules)
- **Fix:** the `AnchoredDraggableState` is `remember`ed per `WindowSignature` (width, height, smallest width, orientation, density from `LocalConfiguration`); `side`, `crossed` and the anchor effect are keyed on the state.
- **Files modified:** `SwipeRow.kt`, `SwipeRowTest.kt`, `ActionsUiTest.kt`
- **Verification:** three `SwipeRowTest` cases and one `ActionsUiTest` case over a real file (nothing written, no notice)
- **Commit:** `1520417`

### Plan-level adjustments

**3. [Rule 3 - Blocking/structure] `RowOverrides.kt` added**
- The override type and `applyOverrides`/`staysOn` live in a new small file instead of growing `AppViewModel.kt` (not in the plan's `files_modified`).

**4. [Rule 1 - Bug avoided] `noticeKey` parameter on `GlassNotice` and `UndoSnackbar`**
- The plan's `UndoSnackbar(kindText, onUndo, onTimeout)` could not restart the countdown for a second notice with the same text (a StateFlow drops an equal value and a LaunchedEffect keyed by text keeps running), so the notice id is passed as `noticeKey`. `UndoSnackbarTest` covers the restart.

**5. [Test-only] real-time polling in ActionsUiTest**
- `waitUntil` counts the test clock and timed out before the IO thread finished a write; the test uses a `waitFor` helper that polls in real time.

**Total deviations:** 2 user-approved additions, 3 plan-level adjustments. **Impact:** none on behavior beyond the two additions.

## Open questions for the user

Nothing below blocks this plan. Each was implemented in the most conservative way the plan names, or left out.

1. **What removes the "No se aplicó el cambio" banner?** The plan names `dismissDiscard()` but no trigger. Implemented: closing the "Ver qué pasó" panel (Cerrar, back, scrim) closes only the panel; the banner stays until a newer discarded write replaces it or the process ends. Should it go away when the panel is closed, after some time, or by another control?
2. **Does a discarded undo also show the banner and "Ver qué pasó"?** `UseCaseResult.UndoDiscarded` carries a `DiscardInfo` (its KDoc says it feeds "Ver qué pasó"), but plan 04-13 only asks for the message "No se pudo deshacer..." and the next offer. Implemented: message and next offer only, no banner.
3. **The warning and the next undo offer are shown one after the other** (the warning for the notice duration, then "Tarea completada" + "Deshacer"), because there is a single notice slot. Should both show together?
4. **One notice at a time, newest wins.** A failure or copy-kept message replaces a showing undo notice (the entry stays in the stack, only its offer disappears), and a new undo offer replaces a message. Message notices last the same 5 s (or the accessibility timeout) as the undo notice; the specs only give the duration of the undo notice. Confirm.
5. **Words for "Qué se intentó".** The panel names the attempted action with copy the UI-SPEC already fixes, but `ActionKind` has more values than labels: Agregar tarea o nota, Añadir subtarea o subnota, Marcar como hecha o pendiente, Cancelar, Descancelar, Guardar cambios, Convertir en tarea, Borrar, Corregir encabezado, Pasar a nivel superior, Hacer subtarea de la anterior, Migrar, Desmigrar, Deshacer, followed by the target line as is. Is this wording acceptable, or should the panel show only the target line?
6. **Notice position.** The UI-SPEC says "bottom start above the '+'/rail zone [DEFAULT]". Implemented: bottom start, bottom-aligned with the "+" and rail stack, with end padding that keeps it clear of the "+" (beside the stack, not stacked above it). Confirm, or should it float above the stack?
7. **No enter/exit motion for the notice, the banner or the panel.** The motion table gives sheets scale/opacity/offset with `spring.bouncy`; the plan's Task 2 does not ask for it, so the notice and panel appear and disappear without animation. Which plan owns it (04-19 device run, or a later polish)?
8. **A row that leaves a list takes the rows nested under it with it for the frame before the projection arrives** (a completed parent hides its pending children at once). This is the closest match to the final projection, but it is not written in any spec.

## Requirements

ACT-03 is marked complete: every plan of this phase that declares it (04-02, 04-04, 04-05, 04-10, 04-13) now has a SUMMARY. ACT-01, ACT-02, ACT-05, STATE-01 and ARCH-02 stay pending through the shared-ID gate: other plans that declare them have no SUMMARY yet (delete in 04-14, ritual in 04-16, device and integration runs in 04-19 and 04-21); STATE-01 was already Complete before this plan.

## Known Stubs

None. Every callback is wired to a use case or to the view model; no component renders mock or empty data.

## Threat Flags

None. T-04-22 is mitigated: every non-Done result removes the override and shows its notice (`ActionsUiTest` covers the failure and the discard). T-04-23 accepted: the panel shows lines of the user's own file on their own screen and nothing is logged (the architecture guard still passes).

## Self-Check: PASSED

- Created files exist: `RowOverrides.kt`, `UndoSnackbar.kt`, `DiscardPanel.kt`, `ActionsUiTest.kt`, `UndoSnackbarTest.kt`.
- Commits `b62df48`, `73dd148`, `7e964df`, `2ff077a`, `1520417`, `26d7856` are ancestors of HEAD; `git rev-list --count c53e7ec..HEAD` was 6 before this SUMMARY commit.
- No file deletions in any task commit; `.planning/state.json` was not staged.
