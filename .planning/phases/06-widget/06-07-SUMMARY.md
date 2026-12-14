---
phase: 06-widget
plan: 07
subsystem: widget
tags: [glance, actioncallback, line-anchor, undo-stack, bytediff, robolectric, kotlin]

# Dependency graph
requires:
  - phase: 06-widget
    provides: "06-02: WidgetTaskRef (of, toLineAnchor, encode, decode); 06-05: WidgetContent ring target, «Marcar como hecha»; 06-06: WidgetRefresher pushing each write; 06-01: AppContainer.ensureStarted"
  - phase: 03
    provides: "core.action.Anchors.find, TaskUseCases.toggleDone and the verified write pipeline (spec 04 §3.5)"
provides:
  - "widget/WidgetTick.kt: object WidgetTick (DONE_GLYPH_MIN_MS = 250L, run(container, ref, render, glyphMillis)) and enum WidgetTickOutcome (WRITTEN, NOT_WRITTEN, MISSING, NOT_LOADED)"
  - "widget/WidgetTicks.kt: class WidgetTicks (keys: StateFlow<Set<String>>, add, remove)"
  - "widget/TickCallback.kt: class TickCallback : ActionCallback, companion RefKey (ActionParameters.Key<String>)"
  - "AppContainer.widgetTaskUseCases (TaskUseCases on its own UndoStack) and AppContainer.widgetTicks"
  - "WidgetContent(snapshot, palette, ticking = emptySet()): the ring runs actionRunCallback<TickCallback>; a ticking row shows widget_circle_done with no action"
  - "res/drawable/widget_circle_done.xml (24 dp stateDone disc with the onAccent check)"
affects: [06-08, 06-09]

# Actuals (#2632): chars/4 over the realized diff (32,914 added chars)
actuals:
  tokens: 8230
  tasks: 3
  commits: 5
plan_head_before: e4f61100d6f8dd8bf2e23a54eace6d142e33f691
plan_head_after: 12b7e166579c34899e91108fea0a7067dac9153e

# Tech tracking
tech-stack:
  added: []
  patterns:
    - "A widget write never trusts the picture: re-read the file, Anchors.find the render-time anchor with descendants, and write only a pending task found there, through the app's own use case"
    - "A stale widget is tested by writing the journal's bytes directly with no repository.refresh() (Syncthing with the app closed), then ticking"
    - "A run-callback action is tested by reading the node's ActionModifier: a RunCallbackAction of TickCallback whose RefKey parameter decodes to the row's WidgetTaskRef"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetTick.kt
    - app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetTicks.kt
    - app/src/main/java/dev/tonatiuham/dotmark/widget/TickCallback.kt
    - app/src/main/res/drawable/widget_circle_done.xml
    - app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetTickTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/di/AppContainer.kt
    - app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetContent.kt
    - app/src/main/java/dev/tonatiuham/dotmark/widget/TasksWidget.kt
    - app/src/test/java/dev/tonatiuham/dotmark/widget/TasksWidgetContentTest.kt

key-decisions:
  - "A Found line that is no longer a pending task is MISSING and is not written; the tick never un-ticks"
  - "WRITTEN is any UseCaseResult.Done from toggleDone; Warn and RolledBack are NOT_WRITTEN; the done glyph is kept 250 ms for every outcome except an exception, measured from before the first render"
  - "WidgetTick.run lets an exception reach its caller after the finally (the key leaves the set and the final render runs). Glance's goAsync catches and logs a throwing ActionCallback (checked in the glance-appwidget 1.2.0 bytecode), so the app process does not crash"
  - "WID-02 is not marked complete (phase rule: WID-01..03 flip only at plan 06-09)"

patterns-established:
  - "Widget-only state that must reset per test lives on AppContainer (widgetTicks), never in a global object"

requirements-completed: []  # WID-02 delivered in tests here; flipped only by plan 06-09 per the phase rules

coverage:
  - id: D1
    description: "A widget tick changes only its line, [ ] to [x], keeping CRLF and the BOM; a parent with two pending and one done subtask gets the same bytes as the app's own tap on an identical file (ADR-089)"
    requirement: WID-02
    verification:
      - kind: integration
        ref: "app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetTickTest.kt#aWidgetTickChangesOnlyItsLineFromPendingToDone, inACrlfFileTheLineEndingsAreKept, inAFileWithABomTheBomIsKept, aParentWithPendingSubtasksIsWrittenAsTheAppsTapWritesIt"
        status: pass
    human_judgment: false
  - id: D2
    description: "A widget tick pushes nothing on the app's undo stack; after an app tap and a widget tick, «Deshacer» undoes the app's tap, and the widget's own stack holds exactly the tick"
    requirement: WID-02
    verification:
      - kind: integration
        ref: "WidgetTickTest#aWidgetTickPushesNothingOnTheAppsUndoStack, afterAWidgetTickDeshacerStillUndoesTheAppsOwnLastAction"
        status: pass
    human_judgment: false
  - id: D3
    description: "A tick from a cold process (repository Loading) writes the same bytes; with no active file or no access it writes nothing and returns NOT_LOADED"
    requirement: WID-02
    verification:
      - kind: integration
        ref: "WidgetTickTest#fromAColdProcessTheTickWritesTheSameBytes, withNoActiveFileNothingIsWritten, withTheAccessRevokedNothingIsWritten"
        status: pass
    human_judgment: false
  - id: D4
    description: "A widget drawn before the file changed: lines added above still tick the drawn task; an edit, a deletion, a third identical line, a subtask added, removed or ticked, and a task already ticked in the editor write nothing (MISSING), and the task leaves the ticking set"
    requirement: WID-02
    verification:
      - kind: integration
        ref: "WidgetTickTest#withLinesAddedAboveTheDrawnTaskIsStillTheOneTicked, anEditedTaskIsLeftAsItIs, aDeletedTaskIsLeftAsItIs, aThirdIdenticalLineTheSameDayLeavesBothAsTheyAre, aSubtaskAddedRemovedOrTickedLeavesTheParentAsItIs, aTaskAlreadyTickedInTheEditorIsNotUnticked"
        status: pass
    human_judgment: false
  - id: D5
    description: "Render is called twice (key in the set, then out), also when the use case throws; the glyph shows at least 250 ms on a monotonic clock; a widget tick and an app tap launched together both write"
    requirement: WID-02
    verification:
      - kind: integration
        ref: "WidgetTickTest#theKeyIsTickingAtTheFirstRenderAndGoneAtTheFinalOne, whenTheUseCaseThrowsTheTaskStillComesBack, theDoneGlyphShowsAtLeastItsMinimumTime, aWidgetTickAndAnAppTapTogetherBothWrite"
        status: pass
    human_judgment: false
  - id: D6
    description: "Each ring runs TickCallback with its own row's reference (also for two identical rows) and opens nothing; a ticking row shows widget_circle_done untinted, reads «Hecha», has no click action, and its text still opens the task"
    requirement: WID-02
    verification:
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/widget/TasksWidgetContentTest.kt#eachRingTicksItsOwnRow, twoRowsCarryTheirOwnReferences, aRowBeingTickedShowsTheDoneGlyphAndItsCircleTakesNoTap"
        status: pass
    human_judgment: false
  - id: D7
    description: "On the Z Fold: the tick from the launcher with the app closed and open, the check seen before the task goes (A8, P-7), no flash or Recents entry from Glance's trampoline (A15), and the tick on the release APK (Pitfall 9)"
    requirement: WID-02
    verification: []
    human_judgment: true
    rationale: "A real launcher, Glance's trampoline activity, R8 on the release build and the feel of the two updates exist only on the device; plan 06-08"

# Metrics
duration: 11min
completed: 2026-12-14
status: complete
---

# Phase 6 Plan 07: The Tick From the Widget Summary

**A tap on a widget row's circle now ticks the task without opening the app. `TickCallback` decodes the row's `WidgetTaskRef` and runs `WidgetTick.run`. The row first shows the done glyph (a `stateDone` disc with the `onAccent` check) and its circle takes no tap. The repository is then started if needed and re-read. The drawn anchor is re-found with `Anchors.find`, and a pending task found there is written through `widgetTaskUseCases.toggleDone`: the app's own use case and pipeline, on an undo stack of its own. After at least 250 ms the widget is drawn again, without the task if it was written and with its ring otherwise. Every write test compares the journal's bytes.**

## Performance

- **Duration:** about 11 min
- **Started:** 2026-12-14T05:21:54Z
- **Completed:** 2026-12-14T05:33:19Z
- **Tasks:** 3 of 3
- **Files modified:** 9 (5 created, 4 modified)

## Accomplishments
- `AppContainer`:
  - `val widgetTaskUseCases = TaskUseCases(repository, UndoStack(), clock)`: the same use case and pipeline as the app's, on its own stack. So the app's «Deshacer» never undoes a widget tick (research A9, T-06-07).
  - `val widgetTicks = WidgetTicks()`.
- `WidgetTick.run(container, ref, render, glyphMillis = 250)` follows research Pattern 2:
  1. Add the key to the ticking set and render.
  2. `ensureStarted()`, then `refresh()`.
  3. If the state is not Loaded: NOT_LOADED.
  4. `Anchors.find(model, ref.toLineAnchor())`. Missing, or a line that is not a pending task: MISSING. Otherwise `widgetTaskUseCases.toggleDone`: WRITTEN, or NOT_WRITTEN when the pipeline did not write.
  5. Wait out the rest of the 250 ms.
  6. In `finally`, remove the key and render again.
- `TickCallback`: decodes `RefKey` with `WidgetTaskRef.decode` and does nothing on null (T-06-09). It renders with `TasksWidget().updateAll(context)`.
- `WidgetContent`:
  - A row not being ticked: its 48 dp ring target runs `actionRunCallback<TickCallback>(actionParametersOf(RefKey to ref.encode()))`.
  - A ticking row: `widget_circle_done`, untinted, described as `TaskState.DONE.stateName()` («Hecha»), with no action (P-15).
  - Only the circle changes (R-2). No haptic (R-1).
- `TasksWidget` collects `container.widgetTicks.keys` in the composition.

## Task Commits

1. **Task 1: A tick from the widget writes exactly what the app's tap writes, on its own undo stack** (TDD)
   - `28708bf` test (RED: 9 cases, signature-only `WidgetTick`, the container fields)
   - `4be9a30` feat (GREEN: `WidgetTick.run`)
2. **Task 2: A widget drawn before the file changed writes nothing it should not, and puts the task back** (TDD)
   - `abe90ca` test (10 cases; green on Task 1's code, see the TDD notes)
3. **Task 3: The widget's circle ticks, shows the done glyph, and cannot be tapped twice** (TDD)
   - `f6ed443` test (RED: 3 content cases, signature-only `TickCallback`, the `ticking` parameter, the drawable)
   - `12b7e16` feat (GREEN)

**Plan metadata:** see the docs commit after this SUMMARY.

## TDD / RED evidence
- **Task 1 RED** (run start in `.gsd/tdd-evidence/06-07/`, `--tests WidgetTickTest`): 9 tests ran and all 9 failed, each on an assertion. The tick cases failed with "expected:<WRITTEN> but was:<NOT_LOADED>". The no-file case failed with "expected:<NoFile> but was:<Loading>", and the no-access case with "expected:<NoPermission> but was:<Loaded…>", because the stub never reads.
  - `gsd-tools check tdd-red-evidence` (JUnit XML) gave `RED_EVIDENCE_OK` / `target_test_failed` for `aWidgetTickChangesOnlyItsLineFromPendingToDone`, `aParentWithPendingSubtasksIsWrittenAsTheAppsTapWritesIt` and `fromAColdProcessTheTickWritesTheSameBytes`.
  - Semantic check: each target ran and failed on its planned assertion against the signature-only stub. None failed on setup.
- **Task 2 (unexpected GREEN, by design):** the plan gives all six steps of Pattern 2 to Task 1 and says "RED first, then GREEN for whatever Task 1 did not already cover". All 10 new cases passed on Task 1's code at once.
  - To show the cases are not vacuous, one mutation of `WidgetTick` was run and then reverted. It ticked by `ref.index` with no `Anchors.find`, did not wait, and rendered outside `finally`.
  - 8 cases failed under it: every stale case, the glyph-time case and the throwing case. The mutation even un-ticked a task already ticked in the editor.
  - The report is kept in `.gsd/tdd-evidence/06-07/task2-mutation-report.xml`. There is no Task 2 feat commit, because no production change was needed.
- **Task 3 RED** (`--tests TasksWidgetContentTest`): 16 tests ran and 3 failed, all on assertions. `RED_EVIDENCE_OK` / `target_test_failed` for:
  - `eachRingTicksItsOwnRow` ("Marcar como hecha && ticks …, found '0'");
  - `aRowBeingTickedShowsTheDoneGlyphAndItsCircleTakesNoTap` ("ContentDescription == 'Hecha', found '0'").

  `twoRowsCarryTheirOwnReferences` also failed on its count. The 13 cases from 06-01 and 06-05 passed.
- **GREEN:** every target passes. There is no refactor commit.

## Test count (the gate)
- `bash gate.sh 06-07`: `GRADLE_EXIT=0`, **tests 2537, failures 0, errors 0**. That is the baseline 2515 plus 22 new: 19 in WidgetTickTest and 3 in TasksWidgetContentTest.
- Drift checks: verify-schema-drift, verify-codebase-drift and ui-safety-gate are all `"block": false`.
- The morph flakes did not appear, so no rerun was needed.

## Acceptance criteria
| Criterion | Result |
|---|---|
| `grep -c 'val widgetTaskUseCases = TaskUseCases(repository, UndoStack(), clock)' AppContainer.kt` == 1 | PASS (1) |
| `grep -c 'UndoStack()' AppContainer.kt` == 2 | PASS (2) |
| `grep -c 'Anchors.find' WidgetTick.kt` >= 1 | PASS (1) |
| Task 1 verify (WidgetTickTest, TaskUseCasesTest, UndoChainTest) exits 0 | PASS (9 + 24 + 10) |
| `grep -c 'DONE_GLYPH_MIN_MS = 250L' WidgetTick.kt` == 1 | PASS (1) |
| `grep -c 'finally' WidgetTick.kt` >= 1 | PASS (1) |
| Task 2 verify (WidgetTickTest, WidgetTaskRefTest, RepositoryDiffTest) exits 0 | PASS (19 + 16 + 30) |
| `grep -c 'actionRunCallback<TickCallback>' WidgetContent.kt` >= 1 | PASS (1) |
| `grep -c 'widgetTicks' TasksWidget.kt` >= 1 | PASS (1) |
| `grep -c 'WidgetTaskRef.decode' TickCallback.kt` >= 1 | PASS (1) |
| Task 3 verify (`:core:test :app:testDebugUnitTest :app:assembleDebug`) exits 0 | PASS (the gate) |

## Files Created/Modified
- `widget/WidgetTick.kt`: the testable core of the tick, and `WidgetTickOutcome`.
- `widget/WidgetTicks.kt`: the set of keys being ticked.
- `widget/TickCallback.kt`: the Glance `ActionCallback` adapter and its parameter key.
- `di/AppContainer.kt`: `widgetTaskUseCases` and `widgetTicks`.
- `widget/WidgetContent.kt`: the ring's tick action, and the done glyph with no action while ticking (`Ring` became `Circle`).
- `widget/TasksWidget.kt`: collects the ticking keys.
- `res/drawable/widget_circle_done.xml`: a 24 dp disc in `#A6E3A1` (Mocha Green, `stateDone`), with the check in `#1E1E2E` (Mocha Base, `onAccent`). The check uses `drawCheck`'s points, 2 dp, with round caps and joins.
- `test/.../widget/WidgetTickTest.kt`: 19 cases on real temp journals. `test/.../widget/TasksWidgetContentTest.kt`: 3 new cases, and `render` takes `ticking`.

## Decisions Made
- **Not a pending task:** a Found line that is no longer a pending task is MISSING, and nothing is written. In practice the text check already catches an `[x]`, because the text differs. The state check is a second guard, so the tick can never un-tick.
- **Outcomes:** WRITTEN is any `UseCaseResult.Done`; `toggleDone` from pending gives Done only when written. NOT_WRITTEN covers `Warn` (discarded by the pipeline's re-check) and `RolledBack` (rejected, not writable, failed).
- **The 250 ms:**
  - The glyph is kept for every outcome, not only on a write, so a task that comes back does not blink.
  - It is measured from just before the first render, so the final render is at least 250 ms after the first.
  - On an exception it is skipped.
- **Exceptions:** `run` does not swallow them. The `finally` still removes the key and renders, so the task comes back. Glance's `goAsync` catches and logs a throwing callback, so the process does not crash. This was checked in the bytecode of `CoroutineBroadcastReceiverKt$goAsync$2` (glance-appwidget 1.2.0).
- **No widget undo:** the widget's stack is never offered, as research A9 says. It holds at most 20 entries, like any `UndoStack`.

## Deviations from Plan

None in the product code; the plan was executed as written. Notes:
- **RED commits carry some real code.** The container fields (`widgetTaskUseCases`, `widgetTicks`) and the `widget_circle_done` drawable went into the RED commits, because the RED tests need them to compile. In both cases the targets still failed on their assertions against the stubs (`WidgetTick.run` and `TickCallback`).
- **Task 2 has no feat commit.** Its cases passed on Task 1's implementation, which the plan anticipates. A mutation check shows that they test the re-find, the wait and the `finally`.
- **Test-side adaptation.** `TasksWidgetContentTest.render` gained a `ticking` parameter with an empty default. Existing calls are unchanged, and no assertion was edited.

**Total deviations:** 0 auto-fixed.
**Impact on plan:** None.

## Known Stubs
None. The 06-05 stub (the ring with no action) is resolved here.

## Issues Encountered
- When the new content tests were first inserted, they landed between `laidOut`'s KDoc and its `@OptIn`, which caused an experimental-API compile error. They were moved above that KDoc before the RED commit.

## Threat model
- **T-06-24, T-06-06:** a fresh read, then `Anchors.find` with descendants, and a write only for a pending task on Found. Covered byte for byte by each stale case: shifted, edited, deleted, duplicated, subtask added, removed or ticked, already ticked.
- **T-06-07:** the widget's own `UndoStack`. Tested by «Deshacer» after an app tap followed by a widget tick.
- **T-06-08:** a widget tick and an app tap launched together, 10 rounds. Both are written every time, and every other byte is unchanged.
- **T-06-09:** `decode` returns null on bad text and the callback does nothing. A decoded reference must still match the fresh file.
- **T-06-10:** `ensureStarted`, then the tick writes only if the state is Loaded. Tested cold, with no file and with no access.
- **T-06-SC:** no dependency added.

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- **Plan 06-08 (device):** on the Fold, tick from the launcher with the app closed and with it open, on the debug and the release APK. Check that the check is seen before the task goes (A8, P-7), and that Glance's `InvisibleActionTrampolineActivity` neither flashes nor leaves a Recents entry (A15). Then a stale case: change the file with Syncthing while the app is closed, tick, and check that the task comes back and the file is untouched.
- **Plan 06-09 (closeout):** flip WID-02. Tick spec 12 §7 "El checkbox marca sin abrir la app y la tarea desaparece al momento" if the device check passes. Record the decisions above (the outcomes, the 250 ms for every outcome, no widget undo per A9).

---
*Phase: 06-widget*
*Completed: 2026-12-14*

## Self-Check: PASSED
- All 5 created files exist on disk; commits 28708bf, 4be9a30, abe90ca, f6ed443 and 12b7e16 are ancestors of HEAD; `git rev-list --count e4f6110..HEAD` = 5 before this SUMMARY; evaluation-scope resolves the plan's commits on this branch.
