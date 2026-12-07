---
phase: 05-inner-screen
plan: 07
subsystem: ui-left-panel-recents
tags: [recents, left-panel, inert-panel, read-only, recent-file-row, active-path, tdd]

requires:
  - phase: 05-inner-screen
    provides: NavPane with Pantallas, Tags and Fechas sections, the day view and the tag tap (05-01 to 05-05), AdaptiveRoot with the fixed content key (05-06)
provides:
  - RecentFileRow and MAX_LISTED_RECENTS in ui/settings, shared by the settings and the left panel, with a selected state
  - activePathOf(state), used by SettingsViewModel and AppViewModel
  - AppViewModel.activePath, removeRecent and onPanelRecent
  - The "Archivos recientes" section of the left panel, NAV_RECENT_TAG_PREFIX and NAV_REMOVE_TAG_PREFIX
  - The inert state of the panel under a sheet, the screens menu or "Ver qué pasó" (Q10)
affects: [05-08 (if it touches the panel), 05-09 device check, 05-10 spec close-out]

plan_head_before: e329009c25a37591bd5f4b61df2ba1af0667d548
plan_head_after: d2ff1f0f13bebcdf1973ee17ecde97899e366819
actuals:
  tokens: 14000
  tasks: 2
  commits: 4

tech-stack:
  added: []
  patterns:
    - "One recent-file row for two screens: the settings leave the selection look off, the panel turns it on with reserveMarker so the paths line up"
    - "Both ViewModels derive the active path with the same activePathOf(state); the flow holds the last path while Loading"
    - "An inert region is a semantics hideFromAccessibility on its root plus a full-size pointer-consuming Box above its list"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/settings/RecentFileRow.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/settings/SettingsScreen.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/settings/SettingsViewModel.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/NavPane.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/LeftPanelSelectionTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt

key-decisions:
  - "onPanelRecent compares with the active path before anything else, so tapping the active file does nothing even in NotFound or ReadOnly"
  - "RecentFileRow got one extra parameter, reserveMarker (default false), so the panel keeps the marker's space on unselected rows while the settings look does not change"
  - "In the panel every recent row exposes its selected state (true or false); the settings rows carry no selection semantics"
  - "The inert panel hides itself from accessibility on its own root and blocks input with a pointer-consuming Box above the LazyColumn, not through the content pane's overlays"

requirements-completed: [LAY-04]

coverage:
  - id: R1
    description: "'Archivos recientes' is the last section of the left panel: at most 5 rows, active file on top and selected, tapping it does nothing, no 'Elegir otro', no message text"
    requirement: "LAY-04"
    verification:
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt#archivosRecientesIsTheLastSectionWithTheActiveFileOnTopSelectedAndNoElegirOtro"
        status: pass
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt#onlyFiveRecentRowsShowWhenThereAreMore"
        status: pass
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt#tappingTheActiveFileDoesNothing"
        status: pass
    human_judgment: false
  - id: R2
    description: "Tapping another available recent switches the file at once, clears the undo stack and prunes the filters; from the day view or the ritual it shows Pendientes after the switch, from the settings they stay"
    requirement: "LAY-04"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftPanelSelectionTest.kt#aPanelTapOnAnotherFileSwitchesAtOnceAndClearsTheUndoStack"
        status: pass
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftPanelSelectionTest.kt#aPanelTapOnAnotherFilePrunesTheFiltersToTheTagsOfTheNewFile"
        status: pass
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftPanelSelectionTest.kt#aPanelTapOnAnotherFileFromADayViewShowsPendientesAfterTheSwitch"
        status: pass
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftPanelSelectionTest.kt#aPanelTapOnAnotherFileFromTheRitualLeavesItAndShowsPendientesAfterTheSwitch"
        status: pass
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftPanelSelectionTest.kt#aPanelTapOnAnotherFileFromTheSettingsKeepsTheSettingsShown"
        status: pass
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt#tappingAnotherAvailableRecentShowsItsContentAndMarksItSelected"
        status: pass
    human_judgment: false
  - id: R3
    description: "An unavailable recent is dimmed, not tappable, with 'Quitar' and no message; Quitar only forgets the entry and never touches a file on disk"
    requirement: "LAY-04"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftPanelSelectionTest.kt#removingARecentForgetsItAndLeavesEveryFileOnDiskUntouched"
        status: pass
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt#anUnavailableRecentIsDimmedDoesNothingOnATapAndItsQuitarRemovesTheRowWritingNoFile"
        status: pass
    human_judgment: false
  - id: R4
    description: "The ritual and the settings open in the content pane with the panel visible; a panel tap during the ritual acts as Salir and writes nothing; back from the settings returns to where they were opened"
    requirement: "LAY-04"
    verification:
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt#theRitualOpensInTheContentPaneWithThePanelVisibleAndAPanelTapLeavesItWritingNothing"
        status: pass
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt#tappingADayDuringTheRitualShowsThatDayAndWritesNothing"
        status: pass
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt#theSettingsFillTheContentPaneWithThePanelVisibleAndBackReturnsToWhereTheyWereOpened"
        status: pass
    human_judgment: false
  - id: R5
    description: "While a sheet, the screens menu or 'Ver qué pasó' is open, the panel stays visible, ignores taps and is hidden from accessibility; it works again when the overlay closes"
    requirement: "LAY-04"
    verification:
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt#anOpenSheetMakesThePanelInertAndHiddenFromAccessibilityAndClosingItBringsItBack"
        status: pass
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt#theOpenScreensMenuMakesThePanelInert"
        status: pass
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt#theWhatHappenedPanelMakesThePanelInert"
        status: pass
    human_judgment: false
  - id: R6
    description: "ReadOnly: Pantallas (ritual row inert) and Archivos recientes have rows, Tags and Fechas show headers only, an unavailable recent is dimmed with Quitar and no message"
    requirement: "LAY-04"
    verification:
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt#aReadOnlyFilePanelShowsPantallasAndRecentsAndOnlyTheHeadersOfTagsAndFechas"
        status: pass
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt#anUnavailableRecentInAReadOnlyPanelIsDimmedWithQuitarAndNoMessage"
        status: pass
    human_judgment: false
  - id: R7
    description: "At 234 dp the panel is about 234 dp wide, the ritual row is taller than 48 dp with its mark at the end and text allowed to wrap, recent paths are one line with a middle ellipsis in a 48 dp row, a 40-character tag chip stays inside the pane, the oldest day is reachable by scrolling and day rows keep one height"
    requirement: "LAY-04"
    verification:
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt#inPortraitThePanelIsAboutTwoHundredAndThirtyFourDpWide"
        status: pass
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt#theOldestDayIsReachableByScrollingThePanel"
        status: pass
    human_judgment: false
  - id: R8
    description: "Real line breaks and text fit at 234 dp on the Z Fold inner screen in portrait (the name 'Ritual de migración' on two lines, no clipped text)"
    verification: []
    human_judgment: true
    rationale: "Robolectric measures glyphs about one pixel wide, so a test cannot see a line break; the tests assert the wrapping policy and the placement, and the real wrap is checked on the device (plan 05-09)."

duration: 30 min
completed: 2026-12-07
status: complete
---

# Phase 5 Plan 07: Panel recents, inert panel and 234 dp Summary

**The left panel now ends with "Archivos recientes", drawn with the same `RecentFileRow` as the settings (active file selected, unavailable ones dimmed with "Quitar"), a tap switches the file at once through `AppViewModel.onPanelRecent` (leaving the day view or the ritual for Pendientes first), and the whole panel goes inert and hidden from accessibility while a sheet, the screens menu or "Ver qué pasó" is open.**

## Performance

- **Duration:** about 30 min
- **Completed:** 2026-12-07T20:03:19Z
- **Tasks:** 2
- **Files modified:** 7 (1 created)

## Accomplishments

- `RecentFileRow` (ui/settings) holds the recent row that used to be private in `SettingsScreen`, plus `MAX_LISTED_RECENTS`; `SettingsButton` is internal. The settings use it with `selected = false`, so its look is unchanged. With `selected` it draws the `selection` background clipped to `radius.row` and the shared `SelectionMarker` (Q9), is exposed as selected and its tap does nothing.
- `activePathOf(state)` replaces the duplicated `when`; `SettingsViewModel.activePath` and the new `AppViewModel.activePath` both use it and hold the last path while the file reloads.
- `AppViewModel.onPanelRecent(path)`: nothing for the active path; from `Screen.Day` or `Screen.Ritual` it navigates to Pendientes first (D-04, D-13; ADR-207 a and d), then `onRecent` (`switchFile` empties the undo stack, ADR-141; the existing collector prunes the filters, Q7); from the settings the screen stays. `removeRecent(path)` only forgets the entry.
- NavPane: after Fechas a divider, the "Archivos recientes" header and `recentFiles.take(5)` as `RecentFileRow` (`NAV_RECENT_TAG_PREFIX`, `NAV_REMOVE_TAG_PREFIX`), the active file selected. No "Elegir otro" and no placeholder or count text.
- Inert panel (Q10, ADR-204): with `sheetOpen || menuOpen || discardOpen` the pane root carries `hideFromAccessibility()` and a transparent full-size Box above the list consumes every pointer event (taps and scrolls); the panel stays drawn.
- 29 new tests (9 in `LeftPanelSelectionTest`, 20 in `NavPaneTest`). Full suite `:core:test :app:testDebugUnitTest :app:assembleDebug`: 1061 tests, 0 failures, 0 skipped (baseline 1032).

## Task Commits

1. Task 1 RED: `08c0302` test(05-07) failing panel recents ViewModel tests (8 of 30 failing on assertions or timeouts; compile-only skeletons)
2. Task 1 GREEN: `be65971` feat(05-07) shared recent-file row and panel recents in the ViewModel
3. Task 2 RED: `bd608a7` test(05-07) failing panel recents, inert and 234 dp tests (11 of 26 failing; NavPane skeleton parameters and tag constants only)
4. Task 2 GREEN: `d2ff1f0` feat(05-07) Archivos recientes and the inert state in the left panel

## TDD Gate Compliance

Both tasks have a `test(05-07)` RED commit before the `feat(05-07)` GREEN commit. The plan is `type: execute`, so the RED-evidence classifier was not required; each RED run was checked by hand (named tests failing on their own assertions or on a `waitFor` timeout, never on a build error). The tests that already held (active file tap, ritual, settings, 234 dp structure) are regression guards and passed in RED.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking, test only] A flaky 05-05 assertion in LeftPanelSelectionTest**
- **Found during:** Task 1 GREEN (one run of `aTagSetByAPanelTapThatVanishesReturnsToPendientesWithoutAFilter` failed on `assertFalse(viewOf(terminadas()).filter.isActive)` right after the screen changed; the next runs passed)
- **Issue:** the spec 09 prune of the Terminadas filter runs in its own collector and may land just after the vanish rule changes the screen. The assertion read it with no wait.
- **Fix:** `waitFor { !viewOf(terminadas()).filter.isActive }`. No production code changed.
- **Files modified:** `LeftPanelSelectionTest.kt`
- **Commit:** `be65971`

**2. [Rule 2 - Missing critical, small API extension] `reserveMarker` on RecentFileRow and always-on selected semantics in the panel**
- **Found during:** Task 1 and 2 design
- **Issue:** the plan fixes the row's parameters, but without the marker's space on unselected rows the paths of the panel would not line up, and the settings look must not change.
- **Fix:** one extra defaulted parameter `reserveMarker: Boolean = false`; the panel passes `true`, which also exposes `selected = true/false` on every panel row (the tests assert the not-selected state). The settings pass nothing.
- **Files modified:** `RecentFileRow.kt`, `NavPane.kt`
- **Commit:** `be65971`, `d2ff1f0`

**3. [Rule 3 - Blocking] Robolectric cannot show a line break at 234 dp**
- **Found during:** Task 2 RED
- **Issue:** Robolectric measures glyphs about one pixel wide (an 11-character mark is 12 px wide, "Ritual de migración" stays on one line at 234 dp), so "wraps to two lines" and "a 40-character chip never wider than the pane" cannot fail under it.
- **Fix:** the tests assert what is measurable: the pane width (about 234 dp), the ritual row taller than 48 dp, the mark inside the row at its end and not under the name, the text layout input (`maxLines = Int.MAX_VALUE`, soft wrap on, no ellipsis for the ritual row; `maxLines = 1` with `MiddleEllipsis` for a recent path) and a 48 dp recent row. The real line breaks are left to the device check (coverage item R8).
- **Files modified:** `NavPaneTest.kt`
- **Commit:** `bd608a7`

**Total deviations:** 3 (test-side flake fix, a small API extension, a test-environment limit). **Impact:** none on scope; no spec was changed.

## Issues Encountered

None beyond the deviations above. The repository already caps the recents at 5, so the "7 recents, 5 rows" case is tested by composing `NavPane` directly with 7 `RecentFile` values.

## Known Stubs

None. (The RED skeletons of `activePath`, `onPanelRecent`, `removeRecent`, `activePathOf` and the unused `NavPane` parameters were replaced in the GREEN commits.)

## Threat Flags

None. T-05-15: only paths from `repository.recentFiles` are offered, unavailable ones are not clickable, and the switch goes through `switchFile` (undo stack emptied). T-05-16: `LeftPanelSelectionTest` and `NavPaneTest` assert that "Quitar" creates or deletes no file and leaves the active file byte-identical. T-05-18: `NavPaneTest` asserts that, with the composer, the screens menu or the "Ver qué pasó" panel open, a tap on a panel row and on a tag chip changes nothing and the nodes are hidden from accessibility. No dependency was added.

## Notes for the user and later plans

- Spec files were not touched; Estado, criteria ticks and the close-out are plan 05-10 (ADR-196, ADR-201 to ADR-205 and ADR-207 already exist; ADR-207 a and d remain "pendientes de confirmación del usuario" as that ADR says).
- Plan 05-06's invariant is kept: `AdaptiveRoot` was not touched (one `key("content")` call site, the panes aligned to opposite edges).
- Device check (05-09) should confirm: the ritual row wrapping to two lines at 234 dp, recent paths shortening in the middle, the look of the selected active file, and that nothing in the inert panel reacts.

## Self-Check: PASSED

- Created file exists: `RecentFileRow.kt` (FOUND)
- Commits `08c0302`, `be65971`, `bd608a7`, `d2ff1f0` are on the branch (FOUND in `git log e329009..HEAD`)
- Acceptance greps: `fun RecentFileRow` 1; `private fun RecentRow` in SettingsScreen 0; `fun activePathOf` 1; `fun removeRecent` in AppViewModel 1; `fun onPanelRecent` 1; `NAV_RECENT_TAG_PREFIX` in NavPane 2; `hideFromAccessibility` in NavPane 2; `ACTION_PICK_OTHER` in NavPane 0; `@Test` in NavPaneTest 26 (>= 13)
- `./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug`: build successful, 1061 tests, 0 failures, 0 skipped
