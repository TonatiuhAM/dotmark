---
phase: 05-inner-screen
plan: 04
subsystem: ui-day-view
tags: [day-view, fechas, view-key, left-panel, vanished-day, tdd]

requires:
  - phase: 05-inner-screen
    provides: NavPane with the Pantallas section, MenuEntry and SelectionMarker (05-01); Projections.day, daysWithEntries, monthLabel (05-03)
provides:
  - ViewKey (OfList, OfDay) and Screen.Listing, the key of every per-screen filter and group mode
  - Screen.Day(date) shown by the existing entry list screen, titled with the ADR-147 day label
  - AppViewModel.daysIndex and the vanished-day rule (screen and remembered return screen)
  - The Fechas section of the left panel with month headers, NAV_DAY_TAG_PREFIX and NAV_MONTH_TAG_PREFIX
  - ScreensMenu(current: ListScreen?) so no list is selected while a day is shown
affects: [05-05 Tags section and the tag-tap rules, 05-06 left-handed, 05-07 recents, 05-10 spec close-out]

plan_head_before: 7ab54092dde744a5fdb67a10975b605dee18dfc8
plan_head_after: 6c7747c8c0f5e839257996f35cf0f97b1bfc7248
actuals:
  tokens: 11000
  tasks: 3
  commits: 6

tech-stack:
  added: []
  patterns:
    - "One filter slot per ViewKey; every day view shares ViewKey.OfDay (Q3)"
    - "Vanish rule driven by Loaded models only, clearing the filter before the screen changes, never touching the write path"
    - "Lazy panel sections as LazyListScope extension functions keyed by month and ISO date"

key-files:
  created:
    - app/src/test/java/dev/tonatiuham/dotmark/ui/LeftPanelSelectionTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/DayViewTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/Screen.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/RowOverrides.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/ScreensMenu.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/NavPane.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/FilterUiTest.kt

key-decisions:
  - "The vanish rule clears the Pendientes filter (group mode kept) before it changes the screen or the remembered return screen, so Pendientes never shows with its old filter"
  - "A day view has no unfiltered empty state (UI-SPEC); only the filter-empty state with Quitar filtro"
  - "Fechas is preceded by a divider (UI-SPEC: each section after the first) and the place between Pantallas and Fechas is left for the Tags section of 05-05"

requirements-completed: [LAY-04]

coverage:
  - id: E1
    description: "Fechas lists every day with an entry grouped by month under a 'Diciembre 2026' header, newest month and day first, the future migration day above today, scrolling with the panel; the shown day is selected"
    requirement: "LAY-04"
    verification:
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/DayViewTest.kt#fechasListsTheMonthsAndTheirDaysNewestFirstWithTheFutureDayAboveToday"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/DayViewTest.kt#tappingADayShowsItsLabelAndItsEntriesInFileOrderAndSelectsTheRow"
        status: pass
    human_judgment: false
  - id: E2
    description: "The day view is fully interactive: circle tap, right swipe, undo and + (which still creates under today); it shares one filter slot across days and shows the filter-empty state"
    requirement: "LAY-04"
    verification:
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/DayViewTest.kt"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftPanelSelectionTest.kt#oneFilterSlotServesEveryDay"
        status: pass
    human_judgment: false
  - id: E3
    description: "A write from the day view built from a stale model is discarded through the Phase 4 pipeline, the row rolls back and the discard banner shows"
    requirement: "LAY-04"
    verification:
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/DayViewTest.kt#aWriteBuiltFromAStaleModelIsDiscardedAndTheRowRollsBack"
        status: pass
    human_judgment: false
  - id: E4
    description: "Back or another panel row leaves the day; a shown or remembered day that vanishes returns to Pendientes without a filter and writes nothing"
    requirement: "LAY-04"
    verification:
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftPanelSelectionTest.kt"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/DayViewTest.kt#backFromTheDayShowsPendientesAndAnotherPanelRowLeavesIt"
        status: pass
    human_judgment: false
  - id: E5
    description: "In ReadOnly the title is the day label; the screens menu has no selected list while a day is shown"
    requirement: "LAY-04"
    verification:
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/DayViewTest.kt#inReadOnlyTheTitleOfTheDayViewIsTheDayLabel"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/DayViewTest.kt#theScreensMenuOpenedFromTheDayHasNoSelectedList"
        status: pass
    human_judgment: false
  - id: E6
    description: "Visual quality of the day rows and the Fechas section in the glass panel on the real inner screen"
    verification: []
    human_judgment: true
    rationale: "Look and feel need the device (plan 05-09)"

duration: 11 min
completed: 2026-12-07
status: complete
---

# Phase 5 Plan 04: Day view and Fechas Summary

**A day tapped in Fechas opens a fully interactive day view (Screen.Day, one shared ViewKey.OfDay filter slot, ADR-147 title), the panel lists days by month newest first, and a day that vanishes from the file returns to Pendientes without a filter and without a write.**

## Accomplishments

- `ViewKey` (`OfList`, `OfDay`) and `Screen.Listing` replace `ListScreen` as the key of the per-screen filter and group mode; `staysOn(key)` keeps every row kind on the day slot. A pure refactor first, with `FilterUiTest` assertions unchanged except the key type.
- `Screen.Day(date)` projects through `Projections.day` off the main thread, and the filter sheet, `applyView` and `clearFilter` follow the shown view key, so one filter serves every day (Q3).
- `AppViewModel.daysIndex`: `daysWithEntries` of a Loaded file, held while Loading, empty for every other state (ReadOnly included).
- Vanished-day rule: a shown `Screen.Day`, or a `Screen.Day` remembered as the return screen of settings or ritual, that is no longer in the file returns to Pendientes with that list's filter cleared and its group mode kept; it never calls a use case or the repository write path.
- `NavPane` Fechas section: divider, header, month headers (`Diciembre 2026`, `bodySmall`, `textSecondary`, heading semantics) and one `MenuEntry` per day with the ADR-147 label, selected while its day is shown, lazy items keyed by month and ISO date, no collapse control.
- `EntriesScreen` takes a `Screen.Listing`: the day title is `dateLabel`, a day has no unfiltered empty state, no recent-done block, and the same rail, "+", rows and sheets as a list. `ReadOnlyScreen` titles with the day label; `ScreensMenu(current: ListScreen?)` selects nothing for a day.
- 18 new tests (9 `LeftPanelSelectionTest`, 9 `DayViewTest`). Full suite `:core:test :app:testDebugUnitTest :app:assembleDebug`: 995 tests, 0 failures (baseline 977).

## Task Commits

1. Task 1 refactor: `373f6ef` refactor(05-04) key the per-screen view state by ViewKey
2. Task 2 RED: `1e80846` test(05-04) failing day view ViewModel tests (7 of 9 failing on assertions; `Screen.Day` and a stub `daysIndex` let it compile)
3. Task 2 GREEN: `b7e346c` feat(05-04) day projection, days index and the vanished-day rule
4. Task 3 RED: `a3debb6` test(05-04) failing day view and Fechas UI tests (9 of 9 failing; tag constants only)
5. Task 3 GREEN: `02029f2` feat(05-04) day view on screen and the Fechas section
6. Fix: `6c7747c` fix(05-04) clear the Pendientes filter before a vanished day leaves the screen

## TDD Gate Compliance

Tasks 2 and 3 each have a `test(05-04)` RED commit before the `feat(05-04)` GREEN commit. As in 05-01, the RED commits carry only the minimum skeleton (`Screen.Day`, a stub `daysIndex`, two tag constants) so the tests fail on assertions or timeouts, not on a build error. Task 1 is a behavior-neutral refactor covered by the existing suite.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] The vanish rule changed the screen before it cleared the filter**
- **Found during:** full-suite run after Task 3 (`LeftPanelSelectionTest` failed once under load)
- **Issue:** `leaveVanishedDay` set the screen to Home first and cleared the Pendientes filter second, so Pendientes could show for a moment with its old filter (and a poller saw the half-applied state).
- **Fix:** the filter is cleared first, then `previousScreen` and the screen are set.
- **Files modified:** `AppViewModel.kt`
- **Verification:** three clean reruns of the app suite
- **Commit:** `6c7747c`

**2. [Rule 3 - Blocking, test only] Tests that waited on the wrong content and leaked the ViewModel scope**
- **Found during:** full-suite run after Task 3
- **Issue:** `LeftPanelSelectionTest` waited for "content has rows", which was still Pendientes' content right after `navigate`; and its ViewModel scope outlived the test `Main` dispatcher, which made the unrelated `LifecycleObserveTest` fail with "uncaught exceptions before the test started".
- **Fix:** wait for rows that all belong to the shown date; hold the ViewModel in a `ViewModelStore` and clear it in `tearDown`.
- **Files modified:** `LeftPanelSelectionTest.kt`
- **Commit:** `6c7747c`

**3. [Rule 3 - Blocking, test only] Fechas test needed to scroll the panel**
- **Found during:** Task 3 GREEN
- **Issue:** November is below the fold of the 704 dp window, so a lazy panel does not compose it. The plan's behavior text does not say so.
- **Fix:** `DayViewTest` scrolls the panel (`performScrollToNode`) before asserting the older month, which also proves "it scrolls with the panel".
- **Commit:** `02029f2`

**Total deviations:** 3 auto-fixed (1 bug, 2 blocking test-side). **Impact:** none on the plan's behavior or files.

## Known Stubs

None. (The RED-commit stub `daysIndex` was replaced in the GREEN commit.)

## Threat Flags

None. T-05-08: day writes go through `perform` with the shown list's model, and `DayViewTest` asserts the stale write is discarded, rolled back and bannered with the file unchanged. T-05-09: `LeftPanelSelectionTest` compares the file bytes after a vanish with what the test wrote. T-05-10: the day projection and the days index run under `flowOn(Dispatchers.Default)`. No dependency was added.

## Notes for the user and later plans

- Spec files were not touched; the Estado, criteria and ADR close-out is plan 05-10.
- `ADR-207` reading (c) (a vanished day remembered as the return screen is replaced by Pendientes without a filter) is implemented as planned and still awaits your confirmation.
- The place between Pantallas and Fechas in `NavPane` is marked for the Tags section (05-05). The tag tap rules (ADR-185..187, ADR-199) are not part of this plan.
- A day tapped in a panel index that is a few milliseconds stale (the model changed between the index and the tap) would show an empty day until the next model, when the vanish rule moves the app to Pendientes. I judged it too narrow to add a check to `navigate`.

## Self-Check: PASSED

- Created files exist: `LeftPanelSelectionTest.kt`, `DayViewTest.kt` (FOUND)
- Commits `373f6ef`, `1e80846`, `b7e346c`, `a3debb6`, `02029f2`, `6c7747c` are ancestors of HEAD (FOUND)
- Acceptance greps: `sealed interface ViewKey` 1, `ViewKey` in AppViewModel 10+, `fun currentListScreen` 0, `data class Day` 1, `Projections.day` 1, `daysIndex` in AppViewModel 1, LeftPanelSelectionTest `@Test` 9, `current: ListScreen?` 1, `NAV_DAY_TAG_PREFIX` in NavPane 2, `monthLabel` in NavPane 2, DayViewTest `@Test` 9
- `./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug`: build successful, 995 tests, 0 failures, 0 skipped
