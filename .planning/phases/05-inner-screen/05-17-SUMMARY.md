---
phase: 05-inner-screen
plan: 17
subsystem: ui-layout
tags: [kotlin, compose, tdd, rail, nav-pane, left-handed, hide-on-scroll, continuity, c-04, adr-211]

requires:
  - phase: 05-inner-screen
    provides: "AdaptiveRoot Box with the single key(\"content\") slot (05-01), ThumbSide (05-06), inert NavPane (05-07, 05-08), ContinuityTest (05-12), ADR-211 and spec 14 section 3.4 (05-11, 05-12)"
provides:
  - "Shell.showRail: the content shell without the rail on the inner screen, list padding clears only the +"
  - "The rail overlay at the navigation panel's outer bottom corner, with its own hide on scroll, inert under overlays"
  - "ThumbSide.opposite() and ThumbSide.filterOrigin(railInPanel)"
  - "The screens menu drawn at the window on the inner screen, opening from the rail's corner over the panel and the edge of the content pane"
  - "Tests: TwoPaneLayoutTest, LeftHandedTest, NavPaneTest, ContinuityTest for the new placement"
affects: [05-10 ticking of spec 14 section 7 (criteria Pantalla interior ... el riel ... and El modo zurdo ...; named proofs: TwoPaneLayoutTest, LeftHandedTest, NavPaneTest, ContinuityTest), 05-09 Task 2 frame measurement on the final left panel]

plan_head_before: 234a1c56203748f5617dc549be5cdb6c8a2ccd0d
plan_head_after: 934629de6092d42b719dbd05d641c1f660ffa2b2
actuals:
  tokens: 9500
  tasks: 3
  commits: 5

tech-stack:
  added: []
  patterns:
    - "Overlay drawn at the window (outside AdaptiveRoot) when it must reach across both panes, while the content slot stays untouched"
    - "A panel-owned HideOnScroll on the panel's own LazyListState, reusing railEnter and railExit"
    - "Padding applied to a Box that wraps ActionRail, not to the ActionRail modifier (see Deviations)"

key-files:
  created: []
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/Shell.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/NavPane.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/ThumbSide.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/TwoPaneLayoutTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/LeftHandedTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/ContinuityTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/DayViewTest.kt

key-decisions:
  - "ThumbSide.filterOrigin(railInPanel) holds the filter-origin rule (opposite side's corner when the rail is in the panel) so AppRoot calls one tested function instead of repeating opposite().plusOrigin()"
  - "The window-level menu is one ScreensMenuHost shared by the content screens (one pane) and AppRoot (two panes), so the arguments cannot drift"
  - "ADR-197 (undo-notice clearance) still holds unchanged: its margin is AddButtonSize + space.lg * 2, which never depended on the rail"

patterns-established:
  - "On the inner screen a tap on the panel with the menu open lands on the menu's scrim and only closes the menu; the panel is still inert (ADR-204)"
  - "After a programmatic scroll of the panel (a calendar reveal) the panel rail is hidden until a scroll back up or a fling end, exactly like the outer rail"

requirements-completed: [LAY-04, LAY-05, LAY-06, SC-07]

duration: not measured (resumed after an interruption; the first executor stopped after Task 2 RED)
completed: 2026-12-08
status: complete
---

# Phase 5 Plan 17: Rail in the navigation panel Summary

**On the inner screen Pantallas, Filtrar and Configuración now sit at the navigation panel's outer bottom corner (left in right-handed mode, right in left-handed mode), the content pane keeps only "+", the 320 dp screens menu opens from the rail's corner over the panel, the filter sheet grows from the content pane's corner nearest the rail, and the panel's rail hides when the panel list scrolls; the outer screen is unchanged.**

## Performance

- **Tasks:** 3 (Task 1 tracer, Tasks 2 and 3 TDD)
- **Files modified:** 9 (no file created)
- **Interruption:** the first executor was stopped by the user after Task 2 RED (commit 40c98e5) with the Task 2 GREEN edits uncommitted in the working tree; this run resumed from that state, reviewed the diff, finished and committed Task 2 GREEN, then did Task 3.
- **Tests:** 1166 (core plus app unit), 0 failures, 0 skipped; baseline was 1150, so 16 new tests. `:app:assembleDebug` and `:app:assembleDebugAndroidTest` build.

## Accomplishments

- **Task 1 (tracer, ecaeb5d):** `Shell(showRail)`; AppRoot decides `railInPanel = paneLayout == TWO && hasFile` once and hands the rail callbacks to `NavPaneHost`; `NavPane` draws `ActionRail` in its overlay Box below the inert overlay, not for the settings or the ritual (R1), and adds the rail's height to the panel list's bottom padding. The tracer feedback gate ran in the normal (end-of-phase, automated-only) mode: its verify command was re-run and passed.
- **Task 2 (RED 40c98e5, GREEN ac5e0cd):** `ThumbSide.opposite()` and `filterOrigin(railInPanel)`; the panel rail's side is `thumbSide.opposite()`; with `railInPanel` the screens menu is rendered once at the window (over the panel and the edge of the content pane, 320 dp) and the content screens skip their own; `Sheets` takes `railInPanel` for the filter origin. Left-handed: panel and rail on the right, "+" bottom-left of the content pane.
- **Task 3 (RED 0ace872, GREEN 934629d):** the panel LazyColumn has its own `rememberLazyListState` and `rememberHideOnScroll`; the rail is inside `AnimatedVisibility(hide.shown, railEnter(), railExit())`, so it hides on panel scroll-down and returns on scroll-up or when the scroll stops, and the content list's scroll leaves it alone while "+" keeps hiding with the content list. Inert under a sheet, "Ver qué pasó" and the menu through the panel's existing inert overlay and `hideFromAccessibility`.
- ContinuityTest: the open menu and the open filter sheet survive one pane to two panes and back in both handednesses, with the rail's place asserted on each layout; the content's saved scroll survives, which is the runtime proof of the single key("content") slot. AdaptiveRoot.kt and ScreensMenu.kt are byte-identical to a6e1c1f (checked by `git diff --stat a6e1c1f`).

## Task Commits

1. **Task 1: tracer, right-handed rail in the panel, "+" alone in the content pane** - `ecaeb5d` (feat)
2. **Task 2: left-handed mirror, menu from the rail's corner, filter origin**
   - RED `40c98e5` (test): the rewritten LeftHandedTest inner-screen cases, the menu and filter-origin cases of TwoPaneLayoutTest, with compiling stubs of `opposite()` and `filterOrigin`. It failed on the planned assertions (mirrored rail placement and menu anchoring; the stubs return `this`).
   - GREEN `ac5e0cd` (feat)
3. **Task 3: hide on panel scroll, inert rail, continuity across folds**
   - RED `0ace872` (test): `scrollingThePanelDownHidesItsRailAndScrollingUpOrStoppingBringsItBack` failed at its first assertion (`the panel rail hides while the panel scrolls down expected 0 but was 1`), the planned behavior; the inert, ritual, content-scroll and continuity tests were already satisfied by Tasks 1 and 2 and pass as regression guards.
   - GREEN `934629d` (feat)

**Plan metadata:** the docs commit that adds this SUMMARY, STATE.md and ROADMAP.md.

## TDD Gate Compliance

Task 2: `test(05-17)` 40c98e5 precedes `feat(05-17)` ac5e0cd. Task 3: `test(05-17)` 0ace872 precedes `feat(05-17)` 934629d. Semantic assessment of RED evidence: both RED runs failed on the named target assertion for the planned behavior (no compile error, no fixture fault); the format-based `gsd check tdd-red-evidence` classifier was not run because it needs a supported report file and this project's runner (Gradle JUnit XML under Robolectric) was inspected by hand instead. Task 1 is a `tracer` task and has no separate RED commit by design.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Panel rail sat 32 dp from the panel edge instead of 16 dp**
- **Found during:** Task 2 GREEN (LeftHandedTest rail position)
- **Issue:** `ActionRail(modifier = align(..).navigationBarsPadding().padding(Spacing.lg))` put the rail at double the padding (button edge 40 dp from the window edge instead of 24 dp, which is the outer screen's value). The padding passed through the glass surface's modifier chain is applied twice.
- **Fix:** the padding now sits on a wrapping `Box`, and the `ActionRail` takes no positioning modifier, the same shape `Shell` uses. In Task 3 that Box lives inside the `AnimatedVisibility`.
- **Files modified:** NavPane.kt
- **Committed in:** ac5e0cd

**2. [Rule 1 - Test adaptation] NavPaneTest calendar tests: the rail covers the calendar header in the test window**
- **Found during:** Task 2 GREEN
- **Issue:** at 704 dp tall, `performScrollToNode` left the calendar's month arrows under the panel rail, so `theArrowsSkipTheMonthsWithoutEntries` and `theArrowsMoveBetweenMonthsWithEntriesAndAreDimmedAndInertAtTheEnds` clicked the rail. Real use is unaffected (the list scrolls and its bottom padding clears the rail).
- **Fix:** `revealCalendar` swipes the panel up after revealing, bringing the calendar to the middle of the list.
- **Committed in:** ac5e0cd

**3. [Rule 1 - Test adaptation] `theOpenScreensMenuMakesThePanelInert` and `theScreensMenuOpenedFromTheDayHasNoSelectedList`**
- **Issue 1:** the window-level menu's scrim now covers the panel, so a panel tap under the menu closes the menu (the scrim's own behavior, `ScreensMenu.kt` is unchanged) instead of being swallowed with the menu staying open. The panel is still inert: no row, tag or filter changes and the file is untouched. The test now asserts that, with one tap, instead of the old "the menu is still open" with two taps.
- **Issue 2 (Task 3):** `showDay` reveals a calendar day by scrolling the panel, which hides the panel rail (Q4 A); `DayViewTest` swipes the panel back down before tapping Pantallas.
- **Committed in:** ac5e0cd, 934629d

**4. [Rule 3 - Blocking] NavPaneTest `launch` waits for the calendar header**
- **Found during:** Task 3 RED
- **Issue:** a panel long enough to scroll does not compose the "Fechas" header, so `launch` timed out.
- **Fix:** a `waitForCalendar` parameter (default true) lets the scroll tests wait on "Pantallas" instead.
- **Committed in:** 0ace872

**5. [Deviation from an acceptance criterion] `grep -c 'opposite()' AppRoot.kt` is 2, the criterion says at least 3**
- The filter-origin rule lives in `ThumbSide.filterOrigin(railInPanel)` (with its own RED test), which uses `opposite()` internally, so AppRoot calls it once instead of spelling `thumbSide.opposite().plusOrigin()` a third time. Behavior is the one the plan asks for (R3).

---

**Total deviations:** 5 (3 test adaptations to the intended design, 1 real bug fix, 1 blocking test-helper change; plus the grep count noted above).
**Impact on plan:** no scope creep. The interesting finding is deviation 1: a modifier passed to `GlassSurface` is not safe for padding, so rail placement must be done by a wrapping container.

## Issues Encountered

- A scroll made by a semantics action (`performScrollToNode`, and by extension a TalkBack scroll action) goes through the nested-scroll chain and hides the panel rail until the panel is scrolled back up or a fling ends, the same as the outer rail on the content list. Not a regression, but worth knowing for the 05-10 device check.
- Menu over the panel: a tap on the panel while the menu is open now dismisses the menu (scrim). Spec 14 section 3.4 and ADR-204 only require the panel to be inert, which it is. No spec change.

## ADR-197 (undo-notice margin) check

ADR-197's clearance is `AddButtonSize + space.lg * 2` on the thumb side of the content pane, and `undoNoticePosition` never used the rail's size. After this plan the content pane's bottom stack is "+" alone, which is exactly what that margin clears: right-handed, the notice stops short of "+" at its end; left-handed, it starts right of "+". The notice sits in the content pane and the rail is in the panel, so they cannot overlap. ADR-197 still holds as written and no change to the margin or the ADR was needed (the margin could be tightened only by changing a recorded decision, which is out of scope).

## Known Stubs

None.

## Threat Flags

None. The threat register's mitigations are covered: T-05-37 by `theRailOfThePanelIsInertAndHiddenFromAccessibilityUnderASheetAndUnderVerQuePaso` and `theRailOfThePanelIsHiddenFromAccessibilityUnderTheOpenMenu` (NavPaneTest), T-05-38 by the menu and filter-sheet flip tests in both handednesses (ContinuityTest), T-05-39 by the precondition (ADR-211 records Q2 A, Q3 A, Q4 A).

## Next Phase Readiness

- Plan 05-10 can tick the reworded spec 14 section 7 criteria for the rail in the panel and for left-handed mode against the named tests above.
- The 05-09 Task 2 frame measurement still has to run on the final left panel (calendar and rail) before 05-10, as the plan's verification says; it needs the device and was not done here.

## Self-Check: PASSED

- Files modified exist: Shell.kt, NavPane.kt, ThumbSide.kt, AppRoot.kt and the five test files (verified by the green build and `git status`).
- Commits exist on the branch: ecaeb5d, 40c98e5, ac5e0cd, 0ace872, 934629d.
- Acceptance greps: `showRail` in Shell.kt, one `ActionRail(` in NavPane.kt, `railInPanel` in AppRoot.kt, one `fun ThumbSide.opposite`, one `rememberHideOnScroll` in NavPane.kt, one non-comment `key("content")` in AdaptiveRoot.kt, one `internal fun railEnter` in Shell.kt, ScreensMenu.kt and AdaptiveRoot.kt unchanged since a6e1c1f; the one exception is the `opposite()` count noted in deviation 5.
- `./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest` exits 0 with 1166 tests, 0 failures.
