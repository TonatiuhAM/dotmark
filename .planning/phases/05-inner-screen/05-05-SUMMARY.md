---
phase: 05-inner-screen
plan: 05
subsystem: ui-tags-panel
tags: [tags, left-panel, tag-tap, panel-tag, vanished-tag, outlined-chip, tdd]

requires:
  - phase: 05-inner-screen
    provides: ViewKey, Screen.Listing and the shared day filter slot, the vanish-rule pattern and the marked place for Tags in NavPane (05-04)
provides:
  - AppViewModel.onTagTap, the single entry point of D-05, D-06 and D-07
  - AppViewModel.panelTags, the alphabetical available tags that the Tags section draws
  - The remembered panel tag and its vanish rule (Q4, ADR-199)
  - OutlinedTagChip in ui/components, shared by the filter sheet and the panel
  - The Tags section of the left panel, NAV_TAG_TAG_PREFIX
affects: [05-06 left-handed, 05-07 recents, 05-09 device check, 05-10 spec close-out]

plan_head_before: f99d8f7ee427539069e0e9462012acaf45aab28a
plan_head_after: e5d11222de451067caccd2452fea67ed0dd42cfd
actuals:
  tokens: 10500
  tasks: 2
  commits: 4

tech-stack:
  added: []
  patterns:
    - "The panel remembers only the (ViewKey, tag) pair its last tap set; any other way of setting or clearing that filter forgets it"
    - "The vanish rule clears the Pendientes filter before it changes the screen, as the vanished-day rule of 05-04 does"
    - "Panel flows (daysIndex, panelTags) hold their last value while Loading and are empty in every state without a file to read"

key-files:
  created:
    - app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/components/TagChip.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/filter/TagFilterSheet.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/NavPane.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/LeftPanelSelectionTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/DayViewTest.kt

key-decisions:
  - "Tapping the only included tag clears the whole filter (exclusions too), since the rule is 'the included set is exactly that tag'; tapping a tag of a larger included set replaces the filter by that tag"
  - "The panel tag is a single remembered pair, not one per screen: a tap on another screen replaces it"
  - "On the ritual and the settings no chip is selected, because those screens have no filter"

requirements-completed: [LAY-04]

coverage:
  - id: F1
    description: "A tag tap replaces the filter of the shown list or the shared day slot with 'includes that tag' only (combiner AND, no exclusions, group mode kept); tapping the only included tag clears it"
    requirement: "LAY-04"
    verification:
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftPanelSelectionTest.kt#aTagTapReplacesTheWholeFilterOfTheShownListAndKeepsTheGroupMode"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftPanelSelectionTest.kt#tappingTheOnlyIncludedTagClearsTheFilterAndAnotherTagReplacesIt"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftPanelSelectionTest.kt#onADayViewATagTapChangesTheSharedDaySlot"
        status: pass
    human_judgment: false
  - id: F2
    description: "From the ritual or the settings a tag tap opens Pendientes filtered by that tag and writes nothing"
    requirement: "LAY-04"
    verification:
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftPanelSelectionTest.kt#aTagTapFromTheSettingsOpensPendientesFilteredByItAndWritesNothing"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftPanelSelectionTest.kt#aTagTapFromTheRitualOpensPendientesFilteredByItKeepingTheGroupModeAndWritesNothing"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt#aTagTapFromTheSettingsShowsPendientesFilteredByIt"
        status: pass
    human_judgment: false
  - id: F3
    description: "A tag set by a panel tap that vanishes from the file returns to Pendientes without a filter when its screen is still shown; a sheet-set filter only gets the spec 09 prune"
    requirement: "LAY-04"
    verification:
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftPanelSelectionTest.kt#aTagSetByAPanelTapThatVanishesReturnsToPendientesWithoutAFilter"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftPanelSelectionTest.kt#aTagSetThroughTheFilterSheetThatVanishesIsPrunedAndTheScreenStays"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftPanelSelectionTest.kt#aTagSetByAPanelTapThatVanishesWhileAnotherScreenIsShownLeavesThatScreenAlone"
        status: pass
    human_judgment: false
  - id: F4
    description: "The Tags section lists the tags alphabetically as chips between Pantallas and Fechas in boxes of at least 48 dp; a tap filters and a second tap clears, the included tag is exposed as selected; empty sections show only their header"
    requirement: "LAY-04"
    verification:
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt"
        status: pass
    human_judgment: false
  - id: F5
    description: "Visual quality of the filled and outlined chips in the glass panel (the fill versus outline is not asserted by a test, only the selected semantics are)"
    verification: []
    human_judgment: true
    rationale: "Look and feel need the device (plan 05-09)"

duration: 14 min
completed: 2026-12-07
status: complete
---

# Phase 5 Plan 05: Tags section and tag tap Summary

**A tag tapped in the left panel replaces the filter of the screen in the content pane with that tag alone (toggling off when it is the only one), opens Pendientes from the ritual or the settings, and a panel tag that vanishes from the file returns the app to Pendientes without a filter, all through one ViewModel entry point and with nothing written.**

## Accomplishments

- `AppViewModel.onTagTap(tag)` (D-05, D-06, D-07): on a list or the day view it sets `TagFilter(included = {tag})` (AND, no exclusions) and keeps the group mode; when the included set is exactly that tag it clears the filter instead; on the ritual or the settings it sets the Pendientes filter and then navigates to Pendientes. It only touches navigation and in-memory filters.
- `AppViewModel.panelTags`: `availableTags` of a Loaded file, held while Loading, empty in every other state, computed off the main thread.
- The remembered panel tag (Q4, ADR-199): a `(ViewKey, tag)` pair set by a tap and forgotten by `applyView`, `clearFilter` or a toggle-off of its key. In the existing prune collector, before pruning, a remembered tag missing from the new available set returns the app to Pendientes with its filter cleared (group mode kept) when its screen is the one shown, and is forgotten in every case. A filter set from the sheet gets the spec 09 prune only.
- `OutlinedTagChip` moved to `ui/components/TagChip.kt` as internal; the filter sheet uses it with an unchanged look.
- NavPane Tags section: divider, "Tags" header and a `FlowRow` (spacing `Spacing.xs`, inset `Spacing.md`) of `selectable` boxes of at least 48 x 48 dp with `NAV_TAG_TAG_PREFIX` tags; a filled `TagChip` when the tag is in the included set of the shown screen's filter, an `OutlinedTagChip` otherwise, in the stable per-tag color (never the accent). No count and no text when empty.
- 18 new tests (12 `LeftPanelSelectionTest`, 6 `NavPaneTest`). Full suite `:core:test :app:testDebugUnitTest :app:assembleDebug`: 1013 tests, 0 failures, 0 skipped (baseline 995).

## Task Commits

1. Task 1 RED: `2ca2a6c` test(05-05) failing tag tap and panel tag tests (9 of 21 failing on assertions or timeouts; skeleton `onTagTap` and `panelTags` so it compiles; the other 3 new tests guard behavior that already held)
2. Task 1 GREEN: `f8bfed9` feat(05-05) onTagTap, panelTags and the remembered panel tag
3. Task 2 RED: `14490fb` test(05-05) failing Tags section UI tests (6 of 6 failing; only the `NAV_TAG_TAG_PREFIX` constant added)
4. Task 2 GREEN: `e5d1122` feat(05-05) Tags section of the left panel with filled and outlined chips

## TDD Gate Compliance

Both tasks have a `test(05-05)` RED commit before the `feat(05-05)` GREEN commit. The plan is `type: execute`, so the RED-evidence classifier was not required; each RED run was checked by hand (named tests failing on their assertions or on a `waitFor` timeout, not on a build error).

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking, test only] DayViewTest could no longer reach the lower day rows**
- **Found during:** Task 2 GREEN (9 of 9 `DayViewTest` cases failed on launch)
- **Issue:** the new Tags section sits above Fechas, so the day rows of the test journal fall below the fold of the 704 dp window; a lazy panel does not compose them, and the Pendientes row scrolls out of composition once the panel is scrolled down.
- **Fix:** `DayViewTest` waits for the Fechas header, scrolls the panel to the day row, and a `reveal(tag)` helper scrolls to a row before the test reads or taps it (`showDay`, the Pendientes and Terminadas rows). No production code changed for this. Same cause and same remedy as deviation 3 of 05-04.
- **Files modified:** `DayViewTest.kt`
- **Commit:** `e5d1122`

**Total deviations:** 1 auto-fixed (blocking, test side). **Impact:** none on the plan's behavior; the plan did not list `DayViewTest.kt` in `files_modified`.

## Known Stubs

None. (The RED-commit skeletons of `onTagTap` and `panelTags` were replaced in the GREEN commit.)

## Threat Flags

None. T-05-11: `onTagTap` only navigates and sets in-memory filters; `LeftPanelSelectionTest` compares the file bytes after a tap from the settings, a tap from the ritual state and a vanish, and `NavPaneTest` after a tap and a toggle-off. T-05-12: tag names are drawn by Compose `Text`, uppercased for display only. No dependency was added.

## Notes for the user and later plans

- Spec files were not touched; Estado, criteria and the close-out are plan 05-10 (ADR-185 to ADR-187 and ADR-199 already exist).
- The ritual case is proven at ViewModel level (state `Screen.Ritual`, no host): the ritual's host disposal that exits it without writing (D-13) belongs to the ritual screen from plan 05-02 and is not re-tested here.
- "Filled when selected" is asserted through the `selected` semantics only; the fill versus outline look is not checked by a pixel test and is left to the device check (05-09).
- While a day view or a list has a complex filter from the sheet (several included tags or exclusions), no chip is tapped as "only included": the first tap replaces the filter by that tag alone, as D-05 says.

## Self-Check: PASSED

- Created file exists: `NavPaneTest.kt` (FOUND)
- Commits `2ca2a6c`, `f8bfed9`, `14490fb`, `e5d1122` are ancestors of HEAD (FOUND)
- Acceptance greps: `fun onTagTap` 1, `panelTags` in AppViewModel 2, LeftPanelSelectionTest `@Test` 21 (>= 12), `fun OutlinedTagChip` in TagChip.kt 1, `private fun OutlinedTagChip` in TagFilterSheet.kt 0, `onTagTap` in NavPane 1, NavPaneTest `@Test` 6 (>= 5)
- `./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug`: build successful, 1013 tests, 0 failures, 0 skipped
