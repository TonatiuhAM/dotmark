---
phase: 06-widget
plan: 03
subsystem: ui
tags: [android-intent, onNewIntent, robolectric, activityscenario, compose-ui-test, kotlin]

# Dependency graph
requires:
  - phase: 05.1-liquid-glass-navigation
    provides: "AppViewModel (openComposer, closeSheets, navigate, _views, leaveVanishedDay's filter-before-screen order), Projections.forScreen, filteredBy, MainActivity over DotmarkApp's container"
provides:
  - "widget/WidgetRequest: sealed interface WidgetRequest (Create, Task(key), Pending, Open), WidgetRequest.toIntent(context), Intent.toWidgetRequest(), Intent.withoutWidgetRequest(), WIDGET_REQUEST_ACTION"
  - "MainActivity hands a widget request over once: onCreate only when savedInstanceState == null, and onNewIntent; the activity keeps the intent without the request"
  - "AppViewModel.onWidgetRequest(request): waits for the first non-Loading state, acts only on Loaded, only navigates"
  - "AppViewModel.scrollTarget (StateFlow<String?>) and scrollTargetHandled(), for plan 06-04's scroll and highlight"
  - "Test shadow ui/AllFilesAccessEnvironment (all-files access granted)"
affects: [06-04, 06-05, 06-07, 06-08, 06-09]

# Actuals (#2632) — chars/4 over the realized diff (31,904 added chars)
actuals:
  tokens: 8000
  tasks: 2
  commits: 5
plan_head_before: 1bf2da66226bc2e64f5096afd64185b06efb9f49
plan_head_after: 991f84f0021a63b62e0cf2e6cf37633882b96c21

# Tech tracking
tech-stack:
  added: []
  patterns:
    - "Widget-to-app intent contract: explicit component, one fixed action, kind and row key as extras only, NEW_TASK|CLEAR_TOP|SINGLE_TOP, lenient parse (null, never an exception)"
    - "Consume once: hand over on a fresh launch (savedInstanceState == null) and in onNewIntent, then setIntent to a copy without the request"
    - "A request waits in viewModelScope for repository.state.first { it != Loading } and is dropped on any state but Loaded; a newer request cancels one still waiting"
    - "A hiding Pendientes filter is cleared before the screen changes (as leaveVanishedDay), so no frame shows the old filter"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetRequest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetRequestTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/WidgetRequestUiTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/AllFilesAccessEnvironment.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/MainActivity.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt

key-decisions:
  - "'Every open panel' is closeSheets plus the filter sheet, the format-problem list and the 'Ver qué pasó' panel (closePanels); navigate closes the 'Más' popover. The discard banner itself stays"
  - "'Hidden by the filter' is computed as the app computes it: the key is not among filteredBy(unfiltered Pendientes, filter) rows. A row the filter keeps only as a context row is shown, so its filter stays (spec 12 §3 'si un filtro de tag la ocultaba')"
  - "A stale Task key and a Pending request both leave scrollTarget null, so an unconsumed older target never scrolls to another row"
  - "The row key is looked up in Projections.forScreen(PENDIENTES) with the stored showNotes read from the preferences (container.preferences.settings().first()), the same projection and setting the widget's rows come from"
  - "WID-02 is not marked complete (orchestrator rule: WID-01..03 flip only at plan 06-09)"

patterns-established:
  - "Reach the activity's own AppViewModel in a test with ViewModelProvider(activity, AppViewModel.factory(container))[AppViewModel::class.java] (same key as by viewModels)"
  - "Deliver a new intent to a running activity in Robolectric with Instrumentation.callActivityOnNewIntent"
  - "An ActivityScenario whose activity ends up with an intent of another action cannot close (it tracks the activity by Intent.filterEquals): launch it with an intent of the same action"

requirements-completed: []  # WID-02 begun (the app side of the widget's taps); not flipped before plan 06-09 per the phase rules

coverage:
  - id: D1
    description: "Intent contract: every request round-trips; explicit MainActivity, fixed action, NEW_TASK|CLEAR_TOP|SINGLE_TOP, no data, only the kind and the key in the extras; launcher, unknown kind, wrong extra type, task without key and empty intents give null; the stripped copy gives null"
    requirement: WID-02
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetRequestTest.kt (10 tests)"
        status: pass
    human_judgment: false
  - id: D2
    description: "'+' opens Crear on Tarea with the field focused on a loaded file and after a cold start (Loading first), planned on the loaded file; dropped on NoFile also after a file is chosen; an open edit panel closes first; no byte written"
    requirement: WID-02
    verification:
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/WidgetRequestUiTest.kt#create* (4 tests)"
        status: pass
    human_judgment: false
  - id: D3
    description: "A task from Configuración, a day and Terminadas shows Pendientes with its key as scrollTarget; a hiding Pendientes filter is cleared and group-by-tag stays; a non-hiding filter stays; a stale key shows Pendientes with no target and the view unchanged; Pending closes every panel and clears the target; Open keeps the screen; no byte written"
    requirement: WID-02
    verification:
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/WidgetRequestUiTest.kt (aTask*, pending*, scrollTargetHandledClearsTheTarget, openKeepsTheScreen; 8 tests)"
        status: pass
    human_judgment: false
  - id: D4
    description: "Real MainActivity over DotmarkApp's container and a temp journal: a Create launch opens the composer and a recreation does not open it again; a Pending intent delivered while open shows Pendientes; a launcher intent changes nothing; the activity keeps the intent without the request; no byte written"
    requirement: WID-02
    verification:
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/WidgetRequestUiTest.kt#mainActivity* (3 tests)"
        status: pass
    human_judgment: false
  - id: D5
    description: "On the Z Fold: a widget tap reaches the open instance through Glance's trampoline (CLEAR_TOP + SINGLE_TOP, research A7) without a second MainActivity, and a cold tap opens the composer with the keyboard"
    requirement: WID-02
    verification: []
    human_judgment: true
    rationale: "The launcher, Glance's ActionTrampolineActivity and the soft keyboard only exist on the device; the widget's buttons that send these intents are plan 06-05, the device review is plan 06-08"

# Metrics
duration: 35min
completed: 2026-12-14
status: complete
---

# Phase 6 Plan 03: Widget Requests in the App Summary

**The app side of the widget's taps: a WidgetRequest intent contract (explicit MainActivity, fixed action, kind and row key as extras only, lenient parse), MainActivity handing each request over once (fresh launch or onNewIntent, then the extras are dropped), and AppViewModel.onWidgetRequest that waits for the loaded file and only navigates: "+" opens Crear on Tarea, a task opens Pendientes with its key as scrollTarget (clearing only a Pendientes filter that hid it), "+N más" opens Pendientes, a message only opens the app.**

## Performance

- **Duration:** about 35 min
- **Started:** 2026-12-14T03:31:47Z
- **Completed:** 2026-12-14T04:06:25Z
- **Tasks:** 2 of 2
- **Files modified:** 6 (4 created, 2 modified)

## Accomplishments
- `widget/WidgetRequest.kt`: `Create`, `Task(key)`, `Pending`, `Open`; `toIntent` builds an explicit `MainActivity` intent with the fixed action `dev.tonatiuham.dotmark.action.WIDGET_REQUEST`, the kind and the key as extras only, no data, and `NEW_TASK | CLEAR_TOP | SINGLE_TOP` (research Pattern 3, Pitfall 7, T-06-12). `toWidgetRequest` returns null for anything unexpected, including a parcel that does not unparcel (T-06-11).
- `MainActivity`: `onCreate` hands the intent over only when `savedInstanceState == null`; `onNewIntent` calls `setIntent` and hands it over; after a hand-off the activity keeps `intent.withoutWidgetRequest()` (T-06-13).
- `AppViewModel.onWidgetRequest`: a newer request cancels one still waiting; it waits for the first non-Loading state and drops the request on anything but `Loaded`. `Create`: closes every panel, shows Pendientes, `openComposer()` (Tarea, keyboard; D-09, ADR-094). `Task(key)`: see below. `Pending`: closes every panel, clears the target, shows Pendientes. `Open`: nothing. No use case is reached from it.
- `Task(key)` looks the key up in the unfiltered Pendientes projected with the stored "Mostrar notas"; if the Pendientes filter hides that row, only the filter is cleared (group-by-tag stays, UI-SPEC R-4), before the screen changes; then `scrollTarget = key`. A stale key only shows Pendientes (UI-SPEC step 4).
- `scrollTarget` / `scrollTargetHandled()` are in place for plan 06-04.

## Task Commits

1. **Task 1: The widget's "+" opens the composer, through an intent contract that only navigates** (TDD)
   - `0b9ec89` test (RED: WidgetRequestTest, WidgetRequestUiTest Create cases, signature-only stubs)
   - `f698c2a` feat (GREEN: WidgetRequest, MainActivity hand-off and onNewIntent, onWidgetRequest Create)
2. **Task 2: A task, "+N más" and the message open Pendientes or the app, once, also while it is open** (TDD)
   - `448c081` test (RED: task, filter, stale, Pending, Open and the three MainActivity cases; AllFilesAccessEnvironment; scrollTarget stubs)
   - `975f9e6` test (harness fix of a RED case, see Deviations)
   - `991f84f` feat (GREEN: scrollTarget, showTask, Pending)

**Plan metadata:** see the docs commit after this SUMMARY.

## TDD / RED evidence
- Task 1 RED (run start 2026-12-14T03:34:33Z, `--tests WidgetRequestTest --tests WidgetRequestUiTest`): 14 tests, 8 failed, all on their assertions. `gsd-tools check tdd-red-evidence` (JUnit XML) gave `RED_EVIDENCE_OK` / `target_test_failed` for `WidgetRequestTest#everyRequestGoesThroughItsIntentAndBack` ("expected:<Create> but was:<null>") and `WidgetRequestUiTest#createOverALoadedJournalOpensTheComposerOnTareaWithTheFieldFocused` ("the composer is open not met"). Semantic check: each target ran and failed on the planned assertion (the stubs return an empty intent, null and do nothing). The 6 passing ones are guards by design: the null-parse cases and `createWithNoFileIsDroppedAlsoAfterAFileIsChosen`.
- Task 2 RED (`--tests WidgetRequestUiTest`): 15 tests, 8 failed, all on their assertions. `RED_EVIDENCE_OK` / `target_test_failed` for `aTaskHiddenByThePendientesFilterClearsOnlyThatFilterAndTheGroupingStays` and `mainActivityHandlesAPendingRequestThatArrivesWhileItIsOpen` ("Pendientes not met"). Passing by design: Task 1's four Create cases, `openKeepsTheScreen`, `mainActivityChangesNothingForALauncherIntent` (guards) and `mainActivityLaunchedWithCreateOpensTheComposerOnlyOnce` (Task 1 already built the hand-off, as the plan allows).
- GREEN: every target passes; no refactor commit.

## Test count (the gate)
- `bash gate.sh 06-03-rerun`: `GRADLE_EXIT=0`, **tests 2450, failures 0, errors 0** (baseline 2425 + 25 new: WidgetRequestTest 10, WidgetRequestUiTest 15). Drift checks: verify-schema-drift, verify-codebase-drift and ui-safety-gate all `"block": false`.
- The first gate run (`gate.sh 06-03`) had 2 failures in paused-clock morph tests that run none of this plan's code; a rerun of those two classes failed a third, different case; the full rerun with no change was green. Logged in `deferred-items.md` (open), not fixed here.
- No existing test edited.

## Acceptance criteria
| Criterion | Result |
|---|---|
| `grep -c 'fun Intent.toWidgetRequest' widget/WidgetRequest.kt` == 1 | PASS (1) |
| `grep -c 'FLAG_ACTIVITY_CLEAR_TOP' widget/WidgetRequest.kt` >= 1 | PASS (1) |
| `grep -c 'setData\|\.data = ' widget/WidgetRequest.kt` == 0 | PASS (0) |
| `grep -c 'fun onWidgetRequest' ui/AppViewModel.kt` == 1 | PASS (1) |
| `grep -c 'override fun onNewIntent' MainActivity.kt` == 1 | PASS (1) |
| `grep -c 'savedInstanceState == null' MainActivity.kt` >= 1 | PASS (1) |
| `grep -c 'val scrollTarget' ui/AppViewModel.kt` == 1 | PASS (1) |
| Task 1 verify (WidgetRequestTest, WidgetRequestUiTest, MainActivitySmokeTest, TracerEndToEndTest) exits 0 | PASS |
| Task 2 verify (WidgetRequestUiTest, WidgetRequestTest, MainActivitySmokeTest, ProcessDeathTest, InlineFilterTest) exits 0 | PASS (49 tests) |

## Files Created/Modified
- `widget/WidgetRequest.kt` - the request type, the intent builder, the lenient parser and the stripped copy.
- `MainActivity.kt` - consume-once hand-off in `onCreate` and `onNewIntent`.
- `ui/AppViewModel.kt` - `onWidgetRequest`, `showTask`, `closePanels`, `scrollTarget`, `scrollTargetHandled`.
- `test/.../widget/WidgetRequestTest.kt`, `test/.../ui/WidgetRequestUiTest.kt` - 25 tests; `test/.../ui/AllFilesAccessEnvironment.kt` - test shadow, access granted.

## Decisions Made
- "Every open panel" = `closeSheets()` plus the filter sheet, the format-problem list and the "Ver qué pasó" panel; `navigate` already closes the "Más" popover. The UI-SPEC says "close any open panel"; `closeSheets` alone would leave the filter sheet or the format list over Pendientes.
- Hidden = not among the rows the app shows with that filter (`filteredBy`, context rows included). The plan's wording "does not match the row's tags" differs only when a child matches and the row stays as a context row; then it is not hidden, so per spec 12 §3 its filter stays.
- A stale key and a Pending request clear any unconsumed target; the plan says a stale key "changes nothing else" and the test asks for a null target, which this also satisfies when an older target was pending.
- The key lookup reads the stored showNotes from the preferences rather than the `settings` StateFlow, which holds defaults until the first read (plan: "made with the stored showNotes").

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] RED test harness: `ActivityScenario.close()` waited forever in the Pending-while-open case**
- **Found during:** Task 2 (GREEN run)
- **Issue:** the case launched `MainActivity` with a launcher intent and then delivered the Pending intent; the activity then keeps the widget's action, and `ActivityScenario` tracks its activity by `Intent.filterEquals`, so `close()` never saw it reach DESTROYED and the test executor hung (the RED run with `use {}` hung the same way after its assertion failed).
- **Fix:** that case is launched with `WidgetRequest.Open` (same action), which also checks Open on the real activity (`assertEquals(Screen.Home, ...)` added); scenarios are closed only on the success path (`.let` + `close()`, so a failure cannot hang the run). No assertion removed or weakened.
- **Files modified:** app/src/test/java/dev/tonatiuham/dotmark/ui/WidgetRequestUiTest.kt
- **Verification:** the three MainActivity cases pass in 0.4 to 7 s; Task 2 verify and the gate are green.
- **Committed in:** `975f9e6` (its own `test(06-03)` commit, before the GREEN commit)

---

**Total deviations:** 1 auto-fixed (1 blocking, test harness only)
**Impact on plan:** none on the product code; the plan's behaviours are all covered.

## Issues Encountered
- Morph flakes in the first gate (see "Test count"); the rerun was green. Logged as an open item in `.planning/phases/06-widget/deferred-items.md`.

## Threat model
- T-06-11: no path from `onWidgetRequest` reaches a use case (it calls only `closePanels`, `navigate`, `openComposer`, `_views`/`_scrollTarget` updates); parse returns null on anything unexpected; every UI case compares the journal's bytes.
- T-06-12: only the row key travels, in an extra; no data URI (acceptance grep 0); the action is a constant.
- T-06-13: hand-off only when `savedInstanceState == null`, and the request extras are removed after it; `mainActivityLaunchedWithCreateOpensTheComposerOnlyOnce` recreates the activity.

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Plan 06-04 consumes `scrollTarget` / `scrollTargetHandled()` for the scroll and the highlight; nothing reads `scrollTarget` yet (by design: the plan's success criterion leaves the scroll and highlight to 06-04).
- Plan 06-05 builds the widget's click actions with `WidgetRequest.toIntent(context)`.
- Open until the device review (06-08): the trampoline and `CLEAR_TOP` on the Fold launcher (A7), and the keyboard on a cold "+".

---
*Phase: 06-widget*
*Completed: 2026-12-14*

## Self-Check: PASSED
- All 4 created files exist on disk; commits 0b9ec89, f698c2a, 448c081, 975f9e6 and 991f84f are ancestors of HEAD; `git rev-list --count 1bf2da6..HEAD` = 5; evaluation-scope resolves the plan's commits on this branch.
