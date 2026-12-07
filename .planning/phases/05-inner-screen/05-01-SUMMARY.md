---
phase: 05-inner-screen
plan: 01
subsystem: ui-layout
tags: [two-pane, adaptive-layout, window-manager, glass, continuity, tracer]

requires:
  - phase: 05-inner-screen
    provides: ADR-195 (two panes at 600 x 600 dp) and the Phase 5 wording in spec 14, from plan 05-02
provides:
  - androidx.window 1.5.0 in the version catalog and the app module
  - PaneLayout ONE/TWO, paneLayoutFor(widthDp, heightDp) and rememberPaneLayout() over WindowMetricsCalculator
  - AdaptiveRoot, the one-Row host with the fixed content slot (key "content"), nav 1f and content 2f
  - NavPane and NavPaneHost, the glass left panel with its first section, Pantallas
  - MenuEntry (internal, with a tag parameter) and SelectionMarker, shared by the screens menu and the panel
  - AppRoot with a paneLayout parameter and the routing moved into ContentHost
affects: [05-03, 05-04, 05-05, 05-06, 05-07, 05-08, 05-09]

plan_head_before: fc5048f17821b123e64f809713218309562c7630
plan_head_after: 98dd250cccfb45b9d57184eb0586c8ef0f9bcdcf
actuals:
  tokens: 11000
  tasks: 2
  commits: 3

tech-stack:
  added: ["androidx.window:window 1.5.0 (already on the runtime classpath; now declared in the catalog)"]
  patterns:
    - "Pure classifier with named constants behind a thin composable that reads the window (as HideOnScroll)"
    - "One fixed content call site wrapped in key so rememberSaveable keeps its composite key across layouts"
    - "Glass panel as GlassScreen over a flat background plus a full-pane GlassSurface(SHEET, RectangleShape), as the settings screen"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/PaneLayout.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/AdaptiveRoot.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/NavPane.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/TwoPaneLayoutTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/PaneLayoutTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/ContinuityTest.kt
  modified:
    - gradle/libs.versions.toml
    - app/build.gradle.kts
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/ScreensMenu.kt

key-decisions:
  - "The panel shows only with two panes and a file (Loaded, ReadOnly, or Loading with previous content), per ADR-201; state cards and the first load stay full width"
  - "The ritual row of the panel does nothing in ReadOnly (ADR-177), via a ritualEnabled parameter of the stateless NavPane"
  - "Left-handed pane order and ThumbSide are not in this plan; AdaptiveRoot always puts the navigation pane first (plan 05-06)"

requirements-completed: [LAY-04, LAY-05, SC-06]

coverage:
  - id: C1
    description: "On a window of at least 600 x 600 dp the navigation pane is 1/3 and the content 2/3 of the window width; smaller windows and the default Robolectric window keep one pane"
    requirement: "LAY-04"
    verification:
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/TwoPaneLayoutTest.kt#anUnfoldedWindowShowsTheNavigationPaneAtOneThirdAndTheContentAtTwoThirds"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/TwoPaneLayoutTest.kt#theDefaultNarrowWindowKeepsTheOnePaneLayout"
        status: pass
    human_judgment: false
  - id: C2
    description: "Tapping a screen in the left panel shows it in the content pane, selects its row and writes nothing to the file"
    requirement: "LAY-04"
    verification:
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/TwoPaneLayoutTest.kt#tappingAScreenInThePanelShowsItInTheContentPaneAndSelectsItWithoutWriting"
        status: pass
    human_judgment: false
  - id: C3
    description: "The rail and + sit at the bottom end of the content pane and Pantallas still opens the screens menu"
    requirement: "LAY-04"
    verification:
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/TwoPaneLayoutTest.kt#theRailAndThePlusSitAtTheBottomEndOfTheContentPaneAndPantallasOpensTheMenu"
        status: pass
    human_judgment: false
  - id: C4
    description: "The panel appears only with a file; first use and the other state cards fill the window; in ReadOnly the panel shows and its ritual row does nothing"
    requirement: "LAY-04"
    verification:
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/TwoPaneLayoutTest.kt#withoutAFileThereIsNoPanelAndTheStateCardFillsTheWindow"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/TwoPaneLayoutTest.kt#aReadOnlyFileShowsThePanelAndItsRitualRowDoesNothing"
        status: pass
    human_judgment: false
  - id: C5
    description: "The 600 x 600 dp rule classifies the real Z Fold windows (inner two panes in both orientations, outer and split-screen half one pane) and the thresholds are inclusive"
    requirement: "LAY-04"
    verification:
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/PaneLayoutTest.kt"
        status: pass
    human_judgment: false
  - id: C6
    description: "List scroll position, an open composer with its text, the screen and the open menu survive a ONE-TWO-ONE layout flip across a save and restore, with the file untouched"
    requirement: "LAY-05"
    verification:
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/ContinuityTest.kt"
        status: pass
    human_judgment: false
  - id: C7
    description: "Real fold and unfold on the Z Fold recreates the Activity and shows the same screen, scroll and sheet (SC-06)"
    requirement: "SC-06"
    verification: []
    human_judgment: true
    rationale: "Robolectric emulates the save and restore, not the hardware fold; the device run is plan 05-09"
  - id: C8
    description: "Visual quality of the glass left panel and its frame cost on the inner screen"
    verification: []
    human_judgment: true
    rationale: "Glass look and 120 Hz frame budget need the device (UI-SPEC backstop, plan 05-09)"

duration: 30min
completed: 2026-12-07
status: complete
---

# Phase 5 Plan 01: Two-pane tracer Summary

**On a window of at least 600 x 600 dp a loaded file shows the glass left panel (1/3) beside the content (2/3), a panel tap navigates without writing, and one fixed content call site keeps scroll, composer text, screen and menu across the layout flip (androidx.window 1.5.0, WindowMetricsCalculator).**

## Performance

- **Duration:** about 30 min
- **Completed:** 2026-12-07
- **Tasks:** 2 (a tracer and a TDD task)
- **Files modified:** 10 (6 created, 4 modified)

## Accomplishments

- `PaneLayout.kt`: `PaneLayout { ONE, TWO }`, the pure `paneLayoutFor(widthDp, heightDp)` with the named constants `TWO_PANE_MIN_WIDTH_DP` and `TWO_PANE_MIN_HEIGHT_DP` (600 dp, ADR-195), and `rememberPaneLayout()` computing `WindowMetricsCalculator` metrics inside `remember` keyed on the configuration.
- `AdaptiveRoot.kt`: one `Row`; the navigation pane (weight 1) is composed only when shown, before the content, which is composed once inside `key("content")` with weight 2 (1 when alone). No divider, not resizable.
- `NavPane.kt`: `NavPaneHost` (collects screen, ritual-done-today and repository state) and the stateless `NavPane` on `GlassScreen` over `backgroundSecondary` with a full-pane `GlassSurface(SHEET, RectangleShape)` and one `LazyColumn` inside `ProvideRubberBandOverscroll`. First section "Pantallas": heading plus the five lists and the ritual row with "✓ hecho hoy". The section constants for Tags, Fechas and Archivos recientes are declared for plans 05-04, 05-05 and 05-07.
- `ScreensMenu.kt`: `MenuEntry` is `internal` with a `tag` parameter (menu behavior unchanged) and the accent marker is the reusable `SelectionMarker`.
- `AppRoot.kt`: new `paneLayout` parameter (default `rememberPaneLayout()`); the existing routing moved verbatim into `ContentHost`; `AdaptiveRoot` shows the panel when the layout is TWO and the state is Loaded, ReadOnly, or Loading with previous content. Sheets, notices, menu, rail and "+" stay inside the content hosts, so they anchor to the content pane.
- Tests: `TwoPaneLayoutTest` (6), `PaneLayoutTest` (5), `ContinuityTest` (3). Full suite `:core:test :app:testDebugUnitTest :app:assembleDebug` is green: 965 tests, 0 failures (baseline 951 plus 14).

## Task Commits

1. Task 1 RED: failing two-pane tests, the dependency and tag constants - `8d72174`
2. Task 1 GREEN: panes, panel, routing - `a39c514`
3. Task 2: pane classifier table and continuity proof - `98dd250`

## TDD Gate Compliance

- Task 1 RED (`8d72174`): all 6 `TwoPaneLayoutTest` cases failed on a missing content pane node (constants-only stubs let the test compile; build errors are not RED). Task 1 GREEN (`a39c514`) made them pass. `TwoPaneLayoutTest` and its helper were not changed afterwards.
- Task 2 (`98dd250`): the production code already existed from the tracer, so its tests were green on first run. To show they can fail, the content was temporarily moved out of the fixed slot (separate `if`/`else` branches): `theListScrollPositionSurvivesOneToTwoPanesAndBack` and `anOpenComposerKeepsItsTextAcrossTheFlipAndNothingIsWritten` failed, then the file was restored byte for byte. There is no separate `feat` commit after the Task 2 test commit because nothing was missing.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] `emulateSaveAndRestore` does not exist on the rule-based tester**
- **Found during:** Task 2
- **Issue:** The plan names `emulateSaveAndRestore()`. `StateRestorationTester` of `ui-test-junit4` (the one that accepts `createAndroidComposeRule`) exposes `emulateSavedInstanceStateRestore()`; `emulateSaveAndRestore()` belongs to the new common tester that needs `runComposeUiTest`.
- **Fix:** Used the junit4 tester and a private test helper named `emulateSaveAndRestore()` that calls it (same save, dispose, restore mechanism), so the three tests read as the plan describes.
- **Files modified:** `app/src/test/java/dev/tonatiuham/dotmark/ui/ContinuityTest.kt`
- **Verification:** `grep -c emulateSaveAndRestore ContinuityTest.kt` = 7 (criterion is at least 3); the mutation run above fails the scroll and composer tests.
- **Commit:** `98dd250`

**Total deviations:** 1 auto-fixed (1 blocking). **Impact:** none on behavior; naming only.

Judgment calls inside the plan's scope:

- Assumption A2 held: the default Robolectric window is narrow, so every Phase 4 test (including all of `ShellLayoutTest`) stays one pane without changes.
- The Robolectric qualifier `w933dp-h704dp` is read correctly by `WindowMetricsCalculator` (`PaneLayoutTest` and `TwoPaneLayoutTest` pass), so no deviation to plan 05-09 is needed for the qualifier case.
- The plan's `key("content")` grep (EXPECT==1) is met by keeping the KDoc free of the literal.
- No `paneTitle` was put on the panel in this tracer (not in the plan); the rail's "Pantallas" content description stays the only node with that description, and the panel's header has its own test tag.

## Issues Encountered

None.

## Next Phase Readiness

- Plans 05-03 onward can add Tags, Fechas and Archivos recientes as further sections in `NavPane` (the `LazyColumn` content is a list of section functions) and reuse `MenuEntry(tag = ...)` and `SelectionMarker`.
- `AdaptiveRoot` has no `ThumbSide` yet: plan 05-06 adds the left-handed pane order. The overlay inertness of the panel while a sheet or menu is open (ADR-204) is not part of this plan.
- Device checks remain for plan 05-09: real fold/unfold, panel glass frame cost.

## Threat Flags

None. Panel rows call only `navigate` and `openRitual`; `TwoPaneLayoutTest` and `ContinuityTest` assert unchanged file bytes (T-05-01); every test writes a `TemporaryFolder` file (T-05-02); the window metrics are read inside `remember` keyed on the configuration (T-05-03); the only dependency is the already-resolved `androidx.window:window` 1.5.0 (T-05-SC).

## Known Stubs

None.

## Self-Check: PASSED

- Created files exist: `PaneLayout.kt`, `AdaptiveRoot.kt`, `NavPane.kt`, `TwoPaneLayoutTest.kt`, `PaneLayoutTest.kt`, `ContinuityTest.kt`.
- Commits `8d72174`, `a39c514`, `98dd250` are on HEAD.
- Acceptance greps: `androidx-window` 1, `libs.androidx.window` 1, `fun paneLayoutFor` 1, `WindowMetricsCalculator` 2, `key("content")` 1, `internal fun MenuEntry` 1, `paneLayout` 2 (more in AppRoot), `fun ContentHost` 1, `@Test` in PaneLayoutTest 5, `emulateSaveAndRestore` 7.
- `./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug`: build successful, 965 tests, 0 failures, 0 skipped.
