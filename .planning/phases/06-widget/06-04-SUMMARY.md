---
phase: 06-widget
plan: 04
subsystem: ui
tags: [compose, lazycolumn, animatable, robolectric, compose-ui-test, kotlin]

# Dependency graph
requires:
  - phase: 06-widget
    provides: "06-03: AppViewModel.scrollTarget / scrollTargetHandled, onWidgetRequest (Task clears a hiding Pendientes filter, then sets the target)"
  - phase: 05.1-liquid-glass-navigation
    provides: "ListFrame (per-screen LazyListState, screen-title item), EntriesScreen list lambda, homeBlockRows, groupedRows, EntryItem(fill), MotionTokens, FullSpeed, LocalReduceMotion, TITLE_BLOCK_DP"
provides:
  - "ui/lists/RowHighlight: RowHighlight (start, fillOf), rememberRowHighlight(), HIGHLIGHT_HOLD_MS = 600, HighlightedRow test semantics"
  - "entryRows, groupedRows, homeBlockRows: fill: (EntryRow) -> Color = { Color.Unspecified }; EntryItem(highlighted)"
  - "ListFrame(scrollRequest: ListScrollRequest?, onScrolled); data class ListScrollRequest(index, key)"
  - "AppRoot: rememberWidgetScrollRequest, widgetScrollRequest(section, key)"
  - "ScreenContent.view (the ScreenView it was made with)"
affects: [06-08, 06-09]

# Actuals (#2632) — chars/4 over the realized diff (35,654 added chars)
actuals:
  tokens: 8900
  tasks: 2
  commits: 5
plan_head_before: d24d463748dcca6ce6de945a5e7ef360dd619cb1
plan_head_after: dc4bed759e4b3aa9e2371831c749c742a612e158

# Tech tracking
tech-stack:
  added: []
  patterns:
    - "A flash as one linear timeline (fade + hold + fade) on one Animatable at FullSpeed, so its length is exactly its tokens on the frame clock and reduce motion does not end it at once"
    - "A one-shot UI target is used only once the list shows the loaded model's rows with the current view (identity of list and model, equality of view); otherwise it waits"
    - "Scroll-into-view: read the layout one frame after the request, no scroll when the item is wholly in view, else scrollToItem(index, -60 dp)"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/lists/RowHighlight.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/WidgetHighlightTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/Shell.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/lists/EntryList.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/lists/HomeBlocks.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/ArchitectureGuardTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/WidgetRequestUiTest.kt

key-decisions:
  - "Reading for the device review and the closeout ADR: in group-by-tag mode the task is reached and flashed at its first list item only (the first that isItemOf its row, section headers counted), the literal reading of spec 12 §3"
  - "'Wholly in view' is between the top of the list's content (below its top padding: status bar or banners) and the bottom of the list's viewport"
  - "The target is used only when Pendientes shows the loaded model's rows made with its current view; ScreenContent now carries that view, because right after 06-03 clears a hiding filter the rows still follow the old filter for a few frames and would wrongly read as 'row gone'"
  - "The highlight applies only to Pendientes as it is shown, never to a list that is leaving"

patterns-established:
  - "Paused-clock flash timing tests: count from the first frame the HighlightedRow semantics appears; with effectContext = StandardTestDispatcher() + a settable MotionDurationScale for the system's animation scale"

requirements-completed: []  # WID-02 continued (app side of a task tap); flipped only by plan 06-09 per the phase rules

coverage:
  - id: D1
    description: "A task far down (25th of 30) is scrolled into view below the title block, wholly inside the list; its row flashes 180 + 600 + 180 ms, once; scrollTarget is null after the scroll"
    requirement: WID-02
    verification:
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/WidgetHighlightTest.kt#aTaskFarDownIsScrolledIntoViewBelowTheTitleBlockAndFlashesOnce"
        status: pass
    human_judgment: false
  - id: D2
    description: "A row already wholly in view is not scrolled to and still flashes"
    requirement: WID-02
    verification:
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/WidgetHighlightTest.kt#aTaskAlreadyWhollyInViewIsNotScrolledToAndStillFlashes"
        status: pass
    human_judgment: false
  - id: D3
    description: "Timings: with reduce motion (system animations at scale 0) the fades are 150 ms and the flash is over by 930 ms; without it the flash still runs at 930 ms"
    requirement: WID-02
    verification:
      - kind: automated_ui
        ref: "WidgetHighlightTest#withReduceMotionTheFlashIsOverBy930Milliseconds, withoutReduceMotionTheFlashStillRunsAt930Milliseconds"
        status: pass
    human_judgment: false
  - id: D4
    description: "Stale: a key the view model does not find, or a row gone (external change) before the list takes the target, scrolls nothing and flashes nothing; the target is cleared"
    requirement: WID-02
    verification:
      - kind: automated_ui
        ref: "WidgetHighlightTest#aStaleKeyScrollsNothingAndFlashesNothing, aTaskWhoseRowIsGoneWhenTheListComesIsNeitherScrolledToNorFlashed"
        status: pass
    human_judgment: false
  - id: D5
    description: "The right row is reached with an active filter row above it, in group-by-tag mode (first item only, group-by-tag stays), and after 06-03 clears a hiding filter (no frame shows the old filter)"
    requirement: WID-02
    verification:
      - kind: automated_ui
        ref: "WidgetHighlightTest#withAnActiveFilterRowAboveTheRowReachedIsStillTheRightOne, inGroupByTagTheFirstItemOfTheTaskIsReachedAndOnlyItFlashes, aTaskTheFilterHidIsReachedInTheUnfilteredListWithNoFrameOfTheOldFilter"
        status: pass
    human_judgment: false
  - id: D6
    description: "Once only: neither a recreation nor a return to Pendientes scrolls or flashes again; a second request stops the running flash at once and runs its own"
    requirement: WID-02
    verification:
      - kind: automated_ui
        ref: "WidgetHighlightTest#afterTheFlashARecreationNeitherScrollsNorFlashesAgain, afterTheFlashAReturnToPendientesNeitherScrollsNorFlashesAgain, aSecondRequestWhileTheFirstFlashRunsStopsItAtOnceAndRunsItsOwn"
        status: pass
    human_judgment: false
  - id: D7
    description: "The new animation is in ArchitectureGuardTest's motions table ('lists/RowHighlight.kt', Animatable x1)"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/ArchitectureGuardTest.kt#openingsOnlyThroughMorph"
        status: pass
    human_judgment: false
  - id: D8
    description: "On the Z Fold: the flash reads as a brief selection highlight, 60 dp clears the floating circles, and the first-item reading in group-by-tag mode is right for the user"
    requirement: WID-02
    verification: []
    human_judgment: true
    rationale: "Visual judgment and the group-by-tag reading belong to the device review (plan 06-08) and the closeout ADR (06-09)"

# Metrics
duration: 26min
completed: 2026-12-14
status: complete
---

# Phase 6 Plan 04: The Highlight of a Task Opened from the Widget Summary

**When the widget opens a task, Pendientes now scrolls to it and flashes its row once. It does not scroll when the row is already wholly in view. Otherwise the row's top goes 60 dp below the content top, with no animation. The fill goes from `surface` to `selection` over `surface` in 180 ms, holds 600 ms and goes back in 180 ms (150 ms fades with reduce motion). There is no haptic. In group-by-tag mode only the task's first item is used. A stale key scrolls nothing and flashes nothing, and the target is used once.**

## Performance

- **Duration:** about 26 min
- **Started:** 2026-12-14T04:19:45Z
- **Completed:** 2026-12-14T04:45:48Z
- **Tasks:** 2 of 2
- **Files modified:** 9 (2 created, 7 modified)

## Accomplishments
- `ui/lists/RowHighlight.kt`: `RowHighlight.start(item)` replaces any running flash. `fillOf(item, colors)` returns `lerp(surface, selection.compositeOver(surface), strength)` for the flashing item and `Color.Unspecified` for every other one. Each `Flash` runs one linear timeline of fade + 600 + fade ms on one `Animatable`, inside `withContext(FullSpeed)`. `rememberRowHighlight()` runs each flash in a `LaunchedEffect`. While a flash runs, its item carries the `HighlightedRow` test semantics. No haptic.
- `entryRows`, `groupedRows` and `homeBlockRows` each take `fill: (EntryRow) -> Color`, which defaults to Unspecified. They pass it to `EntryItem(fill, highlighted)`. A notes-card row with no highlight keeps its amber card fill.
- `ListFrame(scrollRequest, onScrolled)`: only on the shown screen's list. It waits one frame, then scrolls only if the item is not wholly in view, using `scrollToItem(index, -(TITLE_BLOCK_DP + space.sm))`. Then it calls `onScrolled`.
- `EntriesScreen`: the index comes from the same section data the list lambda emits, in order: title, then the filter's chip row, then the grouped section headers and rows, or the home block headers and rows, or the flat rows. After the scroll it calls `scrollTargetHandled()` and starts the flash. If there is no item for the key, it calls `scrollTargetHandled()` only.

## Task Commits

1. **Task 1: A task opened from the widget is scrolled into view and its row flashes once** (TDD)
   - `b34710e` test (RED: WidgetHighlightTest 7 cases, the guard table entry, a stub with only the semantics key)
   - `841f8f7` test (harness: WidgetRequestUiTest holds the list still in its target cases, see Deviations)
   - `6abbd80` feat (GREEN)
2. **Task 2: The highlight in group-by-tag mode, after a cleared filter, and never twice** (TDD)
   - `391c3c8` test (RED: 5 more cases)
   - `dc4bed7` feat (GREEN: the grouped index through `isItemOf`)

**Plan metadata:** see the docs commit after this SUMMARY.

## TDD / RED evidence
- **Task 1 RED** (run start 2026-12-14T04:30:44Z, `--tests WidgetHighlightTest --tests ArchitectureGuardTest`): 18 tests ran and 7 failed. `gsd-tools check tdd-red-evidence` (JUnit XML) returned `RED_EVIDENCE_OK` / `target_test_failed` for `WidgetHighlightTest#aTaskFarDownIsScrolledIntoViewBelowTheTitleBlockAndFlashesOnce` ("a row flashes not met"). Semantic check: the target ran and failed on its planned assertion, since nothing scrolled or flashed. The other failures were five flash cases and the guard ("animations of the table that are no more: lists/RowHighlight.kt"). `aStaleKeyScrollsNothingAndFlashesNothing` passed by design, as a guard.
- **Task 2 RED** (`--tests WidgetHighlightTest`): 12 tests ran and 1 failed. The result was `RED_EVIDENCE_OK` / `target_test_failed` for `inGroupByTagTheFirstItemOfTheTaskIsReachedAndOnlyItFlashes` ("a row flashes not met"; Task 1 left grouped mode with no item). The other four new cases passed on Task 1's code, as the plan allows. That run's start time was not captured: the record gives it as the report's mtime minus 120 s.
- **GREEN:** every target passes. No refactor commit.
- **Mutation checks**, run by hand and reverted:
  - Leaving out the filter chip row in the index fails `withAnActiveFilterRowAbove…` (the row landed 220 dp down).
  - Running the flash without `FullSpeed` fails `withReduceMotion…` (nothing flashes at scale 0).

## Test count (the gate)
- `bash gate.sh 06-04`: `GRADLE_EXIT=0`, **tests 2486, failures 0, errors 0**. That is the baseline of 2474 plus 12 new tests in WidgetHighlightTest. Drift checks: verify-schema-drift, verify-codebase-drift and ui-safety-gate all `"block": false`. No morph flake this time.
- Task 1 verify (WidgetHighlightTest, WidgetRequestUiTest, ArchitectureGuardTest, HomeBlocksUiTest) exits 0: 52 tests.
- Task 2 verify (WidgetHighlightTest, WidgetRequestUiTest, InlineFilterTest, ArchitectureGuardTest) exits 0: 51 tests.

## Acceptance criteria
| Criterion | Result |
|---|---|
| `grep -c '"lists/RowHighlight.kt"' ArchitectureGuardTest.kt` == 1 | PASS (1) |
| `grep -c 'FADE_REDUCED_MS' lists/RowHighlight.kt` >= 1 | PASS (1) |
| `grep -c 'scrollTargetHandled' ui/AppRoot.kt` >= 1 | PASS (2) |
| `grep -c 'performHapticFeedback\|LocalHapticFeedback' lists/RowHighlight.kt` == 0 | PASS (0) |
| `grep -c 'isItemOf(' ui/AppRoot.kt` >= 2 | PASS (2) |
| Task 1 and Task 2 verify commands exit 0 | PASS |

## Files Created/Modified
- `ui/lists/RowHighlight.kt`: the highlight state, the flash timeline, the test semantics and `rememberRowHighlight`.
- `ui/lists/EntryList.kt`, `ui/lists/HomeBlocks.kt`: the per-row `fill` and `EntryItem(highlighted)`.
- `ui/layout/Shell.kt`: `ListScrollRequest`, `ListFrame(scrollRequest, onScrolled)`, and `bringIntoView`.
- `ui/AppRoot.kt`: `rememberWidgetScrollRequest`, `widgetScrollRequest`, and the highlight wired into `EntriesScreen`.
- `ui/AppViewModel.kt`: `ScreenContent.view`.
- Tests: `WidgetHighlightTest.kt` (12 cases), plus `ArchitectureGuardTest.kt` (one table entry) and `WidgetRequestUiTest.kt` (`holdTheList`).

## Decisions Made
- **Group-by-tag reading.** The scroll and the flash use the task's first list item only. Recorded as a reading for the device review (06-08) and the closeout ADR (06-09), as the plan asks. `.spec/` is untouched (phase rule: specs and their Estados change in 06-09).
- **When the target is used.** EntriesScreen uses it only when all of these hold:
  - Pendientes is shown;
  - the snapshot's list is the current `content` list;
  - that content was made with the current view;
  - its model is the loaded one.

  Without the view check, the stale filtered rows from right after 06-03 cleared a hiding filter would read as "row gone" and the flash would be lost.
- **One timeline.** The flash is a single linear timeline rather than fade, `delay`, fade. Its end then lands on the frame of fade + 600 + fade with no per-step frame rounding. This is what keeps "over by 930 ms" true with 150 ms fades.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] WidgetRequestUiTest's target cases raced the new behavior**
- **Found during:** Task 1 (GREEN, its verify command)
- **Issue:** Five 06-03 cases assert the `scrollTarget` that a request sets. AppRoot is composed with the clock running, so Pendientes now takes the target and clears it right away, and they failed ("expected key but was null", "the target not met").
- **Fix:** add `holdTheList()` (`mainClock.autoAdvance = false`) before the request in those five cases. The view model runs as before. No assertion was changed or removed. In `pendingClearsTheTargetATaskLeft`, holding the list makes the null it asserts come from Pending again.
- **Files modified:** app/src/test/java/dev/tonatiuham/dotmark/ui/WidgetRequestUiTest.kt
- **Verification:** WidgetRequestUiTest 15/15 in both verify runs and in the gate.
- **Committed in:** `841f8f7` (its own `test(06-04)` commit)

**2. [Rule 1/2 - Correctness] `ScreenContent` gained `view` (AppViewModel.kt, which is not in the plan's files list)**
- **Found during:** Task 1 (design of the "not found" path)
- **Issue:** The plan says a target with no item is handled with no scroll or flash. Right after 06-03 clears a hiding filter, though, `content` still holds the filtered rows for a few frames. Those would read as "no item", and the flash the plan requires (Task 2's filter case) would be lost.
- **Fix:** `ScreenContent(…, view: ScreenView? = null)`, set by `screenContent()`. EntriesScreen waits until that view equals the current one.
- **Files modified:** app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt (3 lines plus its doc)
- **Committed in:** `6abbd80`

---

**Total deviations:** 2 auto-fixed (1 test harness, 1 correctness).
**Impact on plan:** None on what any list shows. Neither touches file writing.

## Issues Encountered
- I found a behavior outside this plan's scope and logged it as open in `deferred-items.md`; it is not fixed. A section the user comes back to keeps its scroll position instead of starting at the top, as ListFrame's doc says it should. This happens with none of this plan's code involved (shown by a manual-scroll test that was not kept). It also holds after a restoration. To work around it, `afterTheFlashAReturnToPendientesNeitherScrollsNorFlashesAgain` scrolls back to the top by hand before leaving. It then checks only that the return neither scrolls to the task nor flashes.
- Note for the gate: none of the known morph flakes appeared.

## Threat model
- T-06-17: the key must be an item of the list Pendientes shows, projected from the loaded model with the current view. Otherwise nothing scrolls or flashes. Tests cover a stale key, a row gone, the filter row, grouped mode and a cleared filter. The highlight only colors a row. Every case compares the journal's bytes, and nothing is written.
- T-06-SC: no dependency added.

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Spec 05 §7's criterion "Al abrir desde el widget, la tarea indicada se resalta" now holds in tests. Plan 06-09 ticks it after the device review.
- For the device review (06-08), check these:
  - how the flash looks;
  - whether 60 dp clears the circles on both Fold screens;
  - the first-item reading in group-by-tag mode.

---
*Phase: 06-widget*
*Completed: 2026-12-14*

## Self-Check: PASSED
- Files found: ui/lists/RowHighlight.kt, ui/WidgetHighlightTest.kt, 06-04-SUMMARY.md
- Commits on HEAD: b34710e, 841f8f7, 6abbd80, 391c3c8, dc4bed7 (plus docs 253eafe and 90db5d6)
- Acceptance greps re-run: all pass. Gate: 2486 tests, 0 failures.
