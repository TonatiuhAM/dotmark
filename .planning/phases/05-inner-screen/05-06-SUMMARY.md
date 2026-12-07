---
phase: 05-inner-screen
plan: 06
subsystem: ui-left-handed
tags: [left-handed, thumb-side, rail, screens-menu, ritual, two-pane, undo-notice, tdd]

requires:
  - phase: 05-inner-screen
    provides: AdaptiveRoot with the fixed content key, the NavPane and the content-pane anchoring of overlays (05-01 to 05-05)
provides:
  - ThumbSide (Start/End), thumbSideOf(leftHanded) and ThumbSide.plusOrigin() in ui/layout/ThumbSide.kt
  - Shell, ScreensMenu, RitualScreen and AdaptiveRoot take an explicit thumbSide
  - TagFilterSheet takes an origin; the composer and the filter sheet grow from the thumb-side corner
  - The undo notice clears the "+" stack on the start side in left-handed mode (Q2, ADR-197)
  - LeftHandedTest, 19 tests
affects: [05-09 device check, 05-10 spec close-out]

plan_head_before: a47ca5aa1814c5545aa6b2856b72af06c2ae3f35
plan_head_after: d4e3afd55171b12aabebe48c9f56094bb587cb81
actuals:
  tokens: 8500
  tasks: 2
  commits: 4

tech-stack:
  added: []
  patterns:
    - "One ThumbSide derived once in AppRoot from settings.leftHanded and passed explicitly (no CompositionLocal, no RTL); absolute Start/End alignment"
    - "AdaptiveRoot composes the two panes in a fixed order and mirrors them only by alignment, so the content keeps its saved state when the side changes"
    - "Only thumb controls change side: swipe directions, sheets, banners, titles and list margins stay put (D-11)"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/ThumbSide.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/LeftHandedTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/Shell.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/ScreensMenu.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/layout/AdaptiveRoot.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/ritual/RitualScreen.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/filter/TagFilterSheet.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt

key-decisions:
  - "AdaptiveRoot is a Box with the nav and content panes aligned to opposite edges (fillMaxWidth 1/3 and 2/3), not a Row whose child order flips, so the content group never moves when 'Modo zurdo' is toggled from the settings (which are the content pane)"
  - "The undo notice position became one helper (undoNoticePosition) shared by the entry list and the read-only shell: bottom start anchor, padding on the thumb side clears the stack"
  - "The ritual's own notices keep their bottom-start position above the buttons, which already clears the buttons in both handednesses"

requirements-completed: [LAY-06, SC-07]

coverage:
  - id: F1
    description: "With Modo zurdo on, the outer screen's + and rail sit at the bottom start, left-aligned, same order and gap, every target at least 48 dp; right-handed layout unchanged"
    requirement: "LAY-06"
    verification:
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftHandedTest.kt#leftHandedPlacesThePlusAndTheRailAtTheBottomStartWithTargetsOf48dp"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftHandedTest.kt#leftHandedKeepsTheSameOrderAndGapAsRightHanded"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftHandedTest.kt#rightHandedKeepsThePlusAndTheRailAtTheBottomEnd"
        status: pass
    human_judgment: false
  - id: F2
    description: "The screens menu opens from the bottom start edge (mirror of ADR-167); the undo notice keeps its bottom-start anchor and sits right of the + stack"
    requirement: "LAY-06"
    verification:
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftHandedTest.kt#leftHandedMenuOpensFromTheStartEdgeAndKeepsItsWidth"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftHandedTest.kt#leftHandedUndoNoticeSitsRightOfThePlusStack"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftHandedTest.kt#rightHandedMenuStillOpensFromTheEndEdge"
        status: pass
    human_judgment: false
  - id: F3
    description: "Toggling Modo zurdo in the settings mirrors the layout at once without recreating the activity; swipe directions do not change"
    requirement: "LAY-06"
    verification:
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftHandedTest.kt#turningModoZurdoOnInSettingsMirrorsTheLayoutAtOnceWithoutRestarting"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftHandedTest.kt#leftHandedRightSwipeStillMigratesNotCancels"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftHandedTest.kt#leftHandedLeftSwipeStillCancelsNotMigrates"
        status: pass
    human_judgment: false
  - id: F4
    description: "Ritual in left-handed mode: Migrar, Cancelar, Hecha left to right at the bottom start, Salir at the top end, each button writes its own decision; right-handed order unchanged"
    requirement: "LAY-06"
    verification:
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftHandedTest.kt#leftHandedRitualShowsMigrarCancelarHechaAtTheBottomStartAndSalirAtTheTopEnd"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftHandedTest.kt#leftHandedMigrarWritesTheMigrationOfTheCardsTask"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftHandedTest.kt#leftHandedCancelarAndHechaEachWriteTheirOwnDecision"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftHandedTest.kt#rightHandedRitualKeepsHechaCancelarMigrarAtTheBottomEndAndSalirAtTheTopStart"
        status: pass
    human_judgment: false
  - id: F5
    description: "Inner screen in left-handed mode: content 2/3 on the left, navigation 1/3 on the right, + and rail at the bottom start of the content pane, menu 320 dp at its bottom start, ritual mirrored inside the content pane"
    requirement: "LAY-06"
    verification:
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftHandedTest.kt#leftHandedInnerScreenPutsTheContentOnTheLeftAtTwoThirdsAndTheNavigationOnTheRight"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftHandedTest.kt#leftHandedInnerScreenAnchorsThePlusAndTheRailAtTheBottomStartOfTheContentPane"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftHandedTest.kt#leftHandedInnerScreenMenuIs320dpAndAnchoredAtTheContentPanesBottomStart"
        status: pass
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftHandedTest.kt#leftHandedInnerScreenRitualHasItsButtonsAtTheContentPanesBottomStartAndSalirAtItsTopEnd"
        status: pass
    human_judgment: false
  - id: F6
    description: "Thumb reach on the real device: + , the rail and the ritual's Migrar and Cancelar are comfortably under the dominant thumb on the Z Fold in both handednesses, and the sheet growth from the mirrored corner reads well"
    requirement: "SC-07"
    verification: []
    human_judgment: true
    rationale: "Reach and motion feel need the device; the plan assigns the manual confirmation to plan 05-09. Bounds, target sizes and mirroring are asserted by tests."

duration: 31 min
completed: 2026-12-07
status: complete
---

# Phase 5 Plan 06: Left-handed mode on both screens Summary

**"Modo zurdo" now mirrors the thumb controls live on the outer and inner screens through one explicit `ThumbSide`: the "+" stack, the screens menu, the ritual buttons (Migrar, Cancelar, Hecha) with "Salir", and the two panes (content 2/3 left, navigation 1/3 right), while swipes, sheets, banners and titles stay where they were.**

## Accomplishments

- `ThumbSide.kt`: `enum class ThumbSide { Start, End }`, `thumbSideOf(leftHanded)` and `ThumbSide.plusOrigin()` (`(1, 1)` or `(0, 1)`). `AppRoot` collects `viewModel.settings` once and passes the value as an explicit parameter; no CompositionLocal, no RTL.
- `Shell`: the rail/"+" `AnimatedVisibility` aligns `BottomStart` or `BottomEnd` and its column aligns Start or End (same order, same `space.sm` gap). `ScreensMenu`: for Start it aligns `BottomStart`, scales from `(0, 1)` and slides in from a negative quarter of its width (D-09); width stays 80% of its container capped at 320 dp, so on the inner screen it is measured against the content pane.
- Undo notice (Q2, ADR-197): the new `undoNoticePosition(thumbSide)` helper keeps the bottom-start anchor and swaps its clearing padding (`AddButtonSize + space.lg * 2`) to the start side, so the notice sits right of the "+" stack; wording and "Deshacer" are untouched. Used by the entry screens and the read-only shell.
- `RitualScreen`: for Start, "Salir" moves to the top end and the decision buttons to the bottom start in the order Migrar, Cancelar, Hecha; each button is still bound to its own `Decision`. The card and the empty state do not move.
- `AdaptiveRoot`: for Start the content pane is at the window start (2/3) and the navigation pane at its end (1/3). `TagFilterSheet` gained an `origin` parameter; `AppRoot` passes `thumbSide.plusOrigin()` as the origin of the composer and the filter sheet (position and size unchanged, D-11).
- `LeftHandedTest`: 19 tests (outer screen bounds and 48 dp targets, menu side and width, undo notice clearance, live toggle through the real settings switch with the same Activity instance, swipe directions, ritual order, position and per-button decisions, inner-screen panes, "+", menu and ritual, `ThumbSide` unit checks). Full suite `:core:test :app:testDebugUnitTest :app:assembleDebug`: 1032 tests, 0 failures, 0 skipped (baseline 1013).

## Task Commits

1. Task 1 RED: `7d8a64c` test(05-06) failing left-handed outer-screen tests (4 failing on assertions, 5 regression guards passing)
2. Task 1 GREEN: `d9e0f1e` feat(05-06) mirror the + stack, screens menu and undo notice
3. Task 2 RED: `23b2a22` test(05-06) failing left-handed ritual and inner-screen tests (5 failing on assertions, the rest guards)
4. Task 2 GREEN: `d4e3afd` feat(05-06) mirror the ritual buttons, the inner panes and the sheet origins

## TDD Gate Compliance

Both tasks have a `test(05-06)` RED commit before the `feat(05-06)` GREEN commit. The plan is `type: execute`, but each RED run was also submitted to `gsd check tdd-red-evidence` (JUnit report format) and returned `RED_EVIDENCE_OK`. Semantic assessment, RED 1: target `leftHandedPlacesThePlusAndTheRailAtTheBottomStartWithTargetsOf48dp` ran and failed on "Pantallas is in the start half" (controls were still at the bottom end), plus three other planned-behavior failures (menu side, undo notice position, live toggle); the swipe, right-handed and gap tests passed as regression guards. RED 2: target `leftHandedRitualShowsMigrarCancelarHechaAtTheBottomStartAndSalirAtTheTopEnd` failed on "Migrar is nearest the left thumb" (order was Hecha, Cancelar, Migrar); the four inner-screen tests failed on the mirrored pane, "+", menu and ritual bounds. No build errors: the RED tests compile against the Task 1 API. The evidence records live in the ignored `.gsd/tdd-evidence/05-06/`.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug avoided by design] AdaptiveRoot mirrors by alignment instead of reordering Row children**
- **Found during:** Task 2, before writing the GREEN code
- **Issue:** the plan says the nav slot comes before or after the content by `thumbSide`. With a `Row`, that changes the source position of the `key("content")` call between the two sides. Toggling "Modo zurdo" is done in the settings, which are the content pane, so a moved call site could reset the settings' saved state (scroll, an open sheet), against the continuity contract (D-08, ADR-188).
- **Fix:** one `Box` composes the nav pane and then the content in the same order for both sides; each is aligned to opposite edges with `fillMaxWidth(1/3)` and `fillMaxWidth(2/3)`. The visible result is the one the plan describes (nav before the content for End, after it for Start) and `ThumbSide.Start` is read in `AdaptiveRoot`.
- **Files modified:** `AdaptiveRoot.kt`
- **Verification:** `TwoPaneLayoutTest` (exact 1/3 and 2/3 within 1 px), `ContinuityTest`, and the mirrored-pane test in `LeftHandedTest` pass.
- **Commit:** `d4e3afd`

**Total deviations:** 1 (design refinement, no behavior difference from the plan's description). **Impact:** none on scope; no existing test needed a change.

## Known Stubs

None.

## Threat Flags

None. T-05-13: `SwipeRow` was not touched and `LeftHandedTest` asserts that, with the mode on, a right swipe writes `[>]` (not `[-]`) and a left swipe writes `[-]`. T-05-14: each `DecisionButton` keeps its label bound to its `Decision` (the order is only a reversed list), and the tests click Migrar, Cancelar and Hecha in left-handed mode and assert their own writes. No dependency was added.

## Notes for the user and later plans

- Spec files were not touched; Estado, criteria ticks and the close-out are plan 05-10 (ADR-188 to ADR-191 and ADR-197 already exist).
- SC-07 (thumb reach) is asserted by bounds and 48 dp targets under Robolectric; the manual confirmation on the Z Fold stays with plan 05-09 as the plan says.
- The ritual's own notices stay at the bottom start above the buttons in both handednesses (they already clear the buttons), and the settings notices are unchanged; neither is in the D-08 to D-11 list.
- The `LeftHandedTest` menu assertions use a measured 24 dp inner inset of the glass panel (`menuEdgeToEntry`), pinned by the right-handed menu test in the same class.

## Self-Check: PASSED

- Created files exist: `ThumbSide.kt`, `LeftHandedTest.kt` (FOUND)
- Commits `7d8a64c`, `d9e0f1e`, `23b2a22`, `d4e3afd` are ancestors of HEAD (FOUND)
- Acceptance greps: `enum class ThumbSide` 1; `thumbSide` in Shell 5, ScreensMenu 3, AppRoot 18+, RitualScreen 12; `ThumbSide.Start` in AdaptiveRoot 2; `origin: TransformOrigin` in TagFilterSheet 1; `@Test` in LeftHandedTest 19 (>= 10)
- `./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug`: build successful, 1032 tests, 0 failures, 0 skipped
