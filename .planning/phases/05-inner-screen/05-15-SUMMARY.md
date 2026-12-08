---
phase: 05-inner-screen
plan: 15
subsystem: ui-left-panel
tags: [compose, calendar, tdd, c-01, adr-208, lay-04, lay-05]

requires:
  - phase: 05-inner-screen
    provides: "daysWithEntries/monthLabel (05-03), the Fechas list and NavPane state (05-04, 05-13), ADR-208 and the spec 14 wording (05-11, 05-12)"
provides:
  - "MonthCalendar.kt: monthWeeks, previousMonthWithEntries, nextMonthWithEntries, initialMonth, daysIn (pure java.time)"
  - "DatesCalendar composable: dim month grid, glowing accent circle on days with entries, arrows between months with entries"
  - "NavPane datesSection renders one DatesCalendar item; MonthHeader and the day rows removed"
affects: [05-09 left-panel frame measurement (now measures the calendar panel), 05-10 ticking of spec 14 section 7]

plan_head_before: 3c7ad182714962de5ffed46cb5bf22a5983f1337
plan_head_after: 7fef48b254456e71c3d401b196eff54a7771f703
actuals:
  tokens: 11000
  tasks: 2
  commits: 4

tech-stack:
  added: []
  patterns:
    - "The calendar month is rememberSaveable(activePath) as ISO text and re-derived from initialMonth when the saved month has no entries (R4)"
    - "Chevrons drawn with Canvas lines like the rail icons; no icon library"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/domain/projection/MonthCalendar.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/DatesCalendar.kt
    - app/src/test/java/dev/tonatiuham/dotmark/domain/MonthCalendarTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/NavPane.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/DayViewTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/ContinuityTest.kt

key-decisions:
  - "Day cells are square, a seventh of the panel width (31.2 dp in portrait), the whole cell is the touch area (ADR-208 Q5); arrows are 48 dp (RailButtonSize)"
  - "Calendar text uses bodySmall (the only small style of the typography tokens); no new color token: circle and glow are the accent at alpha 0.30 and 0.45, provisional per ADR-178"
  - "The highlighted cell uses selectable(role = Role.Button): that gives the click action and the selected semantics TalkBack reads as seleccionado"
  - "The panel does not move the calendar when the shown day changes while the panel stays on screen (it keeps the shown month, R4); it re-opens on the shown day's month after a fold, a file switch, or when the month loses its entries"

patterns-established:
  - "showMonth(month) test helper that taps the arrows until the month tag exists"

requirements-completed: [LAY-04, LAY-05]

duration: 40 min
completed: 2026-12-08
status: complete
---

# Phase 5 Plan 15: Fechas month calendar Summary

**The left panel's Fechas list is now one dim month calendar (Monday first, "Lun ... Dom") where each day with entries has an accent circle with a soft glow, arrows that skip empty months and dim at the ends, and an opening month taken from the day shown.**

## Performance

- **Duration:** about 40 min
- **Started:** 2026-12-08T06:32:38Z
- **Tasks:** 2 (TDD, 4 commits)
- **Files modified:** 7 (3 created, 4 modified)

## Accomplishments
- Pure, tested calendar rules in MonthCalendar.kt (12 JVM tests): Monday-first weeks, previous/next month with entries, opening month, days of a month.
- DatesCalendar.kt wired into NavPane's datesSection (key "dates-calendar"); with no days only the header shows (ADR-205). `NAV_DAY_TAG_PREFIX` and `NAV_MONTH_TAG_PREFIX` are unchanged, so InnerScreenInstrumentedTest still compiles (`:app:assembleDebugAndroidTest` green).
- NavPaneTest, DayViewTest and ContinuityTest moved from list rows to the calendar: highlighted cells, disabled arrows, skipped empty months, portrait fit (7 columns inside the 234 dp pane, square 31 dp cells, 48 dp arrows), inert under a sheet, selection kept across months, R4 reset on an external edit, opening month after a fold and unfold.

## TDD

- **RED (Task 1):** MonthCalendarTest against stubs returning empty/null: 10 of 12 failed on assertions (commit 175b54e). Two cases (empty index) pass on a stub by definition.
- **GREEN (Task 1):** 09a46f0.
- **RED (Task 2):** 13 of the NavPane/DayView/Continuity tests failed against the old list (530b86e): missing click actions and selection on cells, arrows not found or not disabled, the old month headers still present.
- **GREEN (Task 2):** 7fef48b. No REFACTOR commit.
- Semantic assessment: the failures named the planned assertions (calendar elements absent, old list still rendered); none were build or fixture faults. The `gsd check tdd-red-evidence` classifier was not run: Gradle's JUnit XML was read directly.

## Task Commits

1. **Task 1 RED:** `175b54e` (test)
2. **Task 1 GREEN:** `09a46f0` (feat)
3. **Task 2 RED:** `530b86e` (test)
4. **Task 2 GREEN:** `7fef48b` (feat)

## Verification

- `./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest`: green, 1137 tests, 0 failures (baseline 1116).
- Task verify commands (MonthCalendarTest, DaysIndexTest, NavPaneTest, DayViewTest, ContinuityTest, LeftPanelSelectionTest, TwoPaneLayoutTest, LeftHandedTest, `:app:compileDebugAndroidTestKotlin`): green.
- Acceptance greps: `fun initialMonth` 1, `@Test` count 12 (>= 7), `import android` 0, `fun DatesCalendar` 1, `DatesCalendar(` in NavPane 1, `private fun MonthHeader` 0, `NAV_DAY_TAG_PREFIX = "navDay:"` 1, `theOldestDayIsReachableByScrollingThePanel` 0. DaysIndex.kt unchanged.

## Deviations from Plan

**1. [Rule 1 - Bug] Plan behavior list gave February 2026 four weeks**
- **Found during:** Task 1 GREEN
- **Issue:** 1 February 2026 is a Sunday, so a Monday-first grid has six leading blanks and 28 days make five weeks, not four. Four weeks is February 2027 (1 Feb is a Monday). March 2026 is six weeks as the plan says.
- **Fix:** The test asserts 4 weeks for 2027-02, 5 for 2026-02 and 6 for 2026-03. The implementation is unchanged and correct.
- **Files modified:** app/src/test/java/dev/tonatiuham/dotmark/domain/MonthCalendarTest.kt
- **Committed in:** 09a46f0

**2. [Rule 1 - Bug] Plan test "calendar opens on the shown day's month" cannot be driven through the ViewModel**
- **Found during:** Task 2 RED
- **Issue:** The calendar keeps its month while the panel stays on screen (R4 and the plan's own truth), so navigating to a November day after launch does not move it. The opening rule is only observable when the panel appears with a day already shown.
- **Fix:** The opening-month tests compose NavPane directly with `shown = Screen.Day(...)` (NavPaneTest) and use the fold and unfold flip (ContinuityTest). Test-only; behavior as specified.
- **Committed in:** 530b86e, 7fef48b

**Total deviations:** 2 auto-fixed (2 test-expectation corrections). **Impact:** none on the behavior in ADR-208.

## Issues Encountered
- `performScrollToNode` fails when the panel has no scroll action (a short panel composed alone); the two NavPane-alone tests assert directly without scrolling.

## Known Stubs

None.

## Threat Flags

None. The calendar only calls the existing `onDay`; T-05-32 is covered by `anOpenSheetMakesTheCalendarDaysInertAndTappingOneDoesNothing`.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness
- Plan 05-09's left-panel frame measurement (androidTest) now measures this final panel; the instrumented test still taps `navDay:` plus an ISO date and `navMonth:` tags. Not run on a device here.
- The glow and circle alphas are provisional (ADR-178) and judged by eye on a device, as is the real wrap of the weekday row at 234 dp (Robolectric measures glyphs about one pixel wide).
- Specs 14 section 7 criterion ticking stays with plan 05-10; no spec status was changed here.

---
*Phase: 05-inner-screen*
*Completed: 2026-12-08*

## Self-Check: PASSED

All created files exist, the four commits are ancestors of HEAD, and the full suite is green.
