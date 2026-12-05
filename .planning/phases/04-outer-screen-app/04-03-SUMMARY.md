---
phase: 04-outer-screen-app
plan: 03
subsystem: ui
tags: [compose, theme, glass, haze, renderEffect, tokens, catppuccin]
status: complete

requires:
  - phase: 04-outer-screen-app
    provides: 04-01 build infrastructure (Haze 1.7.2, Robolectric SDK 36, Compose UI test) and the ui/ and domain/ layers with their architecture guards
provides:
  - Spec 01 tokens as code (Spacing, Radii, GlassTokens) and the type scale (DotmarkTypography)
  - dotmarkColors(dark, accent) with the section 4.2 and 4.3 roles, and Accent with the 14 Mocha accents
  - DotmarkTheme(themeMode, accent) with LocalDotmarkColors, dynamic color removed
  - GlassBackend interface with native, Haze and no-blur implementations switched at DEFAULT_GLASS_BACKEND
  - GlassScreen, GlassSurface, GlassLevel, glassListSource, LocalGlassBackend, LocalGlassSource
affects: [04-04, 04-05, 04-07, 04-08, 04-09, 04-10, 04-11, 04-12, 04-13, 04-14, 04-15, 04-16, 04-17, 04-18, 04-19, 04-20, 04-21, 04-22]

actuals:
  tokens: 9500
  tasks: 3
  commits: 5
plan_head_before: 8d79f0e9a82d49edf826f7375153fe778a4c9c78
plan_head_after: be914b2d1caba9583621f9e83ef084fd10b07603

tech-stack:
  added: []
  patterns:
    - "One glass backend chosen at a single constant (DEFAULT_GLASS_BACKEND); no file outside ui/glass knows which one is active"
    - "Draw order in every backend: opaque underlay, blur, tint, noise, rim; the rim is the outermost modifier"
    - "Glass surfaces are in-window siblings drawn after the list inside GlassScreen, never separate windows"
    - "Spec roles are read from LocalDotmarkColors; the Material ColorScheme is derived from them so stock components never draw a Material default color"
    - "TDD with a skeleton RED: the test commit carries placeholder implementations so the target tests fail on assertions, validated with gsd_run check tdd-red-evidence"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/domain/settings/ThemeMode.kt
    - app/src/main/java/dev/tonatiuham/dotmark/domain/settings/Accent.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/theme/Tokens.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/glass/GlassBackend.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/glass/NativeGlassBackend.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/glass/HazeGlassBackend.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/glass/NoBlurGlassBackend.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/glass/GlassSurface.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/theme/ThemeTokensTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/glass/GlassBackendTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/theme/Color.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/theme/Type.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/theme/Theme.kt

key-decisions:
  - "Backends are objects (NativeGlassBackend, HazeGlassBackend, NoBlurGlassBackend), so glassBackendFor returns stable instances and tests compare by identity"
  - "DotmarkColors carries isDark and glassUnderlay (Surface0 in dark, Latte Base in light) so GlassSurface needs no theme branching of its own"
  - "GlassSource records the list's root position (origin) and each native surface translates by its own position minus that origin, so the source need not start at the root"
  - "Letter spacing keeps the Material 3 baseline values; spec 01 section 5 fixes size, line height and weight only"
  - "The native backend keeps the noise tile path (drawn only when noise > 0) so the spec draw order holds in every arm; the approved token 0,00 never draws it"

patterns-established:
  - "Pure helpers glassTintFor and glassParamsFor build GlassParams from DotmarkColors, testable through a recording GlassBackend"
  - "Compose glass tests provide a backend through LocalGlassBackend under Robolectric SDK 36"

requirements-completed: [LAY-01, STATE-01, SET-01]

coverage:
  - id: D1
    description: "Spacing, radii, glass tokens, Mocha and Latte roles, accent order and the type scale equal spec 01 exactly"
    requirement: "SET-01"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/theme/ThemeTokensTest.kt (10 tests)"
        status: pass
    human_judgment: false
  - id: D2
    description: "DotmarkTheme renders Claro, Oscuro or Automático with a configurable accent, defaulting to Mauve, with dynamic color off"
    requirement: "SET-01"
    verification:
      - kind: unit
        ref: "ThemeTokensTest#accentFollowsTheChoice, #darkRolesAreMocha, #lightRolesAreLatteNeutralsWithMochaAccentFills; grep dynamicDarkColorScheme = 0 in Theme.kt"
        status: pass
    human_judgment: true
    rationale: "The role values are asserted, but how the theme looks in each mode and with each accent is a visual judgment made on the device (plan 04-22 and Phase 8)"
  - id: D3
    description: "Three glass backends behind one interface; one constant selects the default and NATIVE below API 33 resolves to the no-blur arm"
    requirement: "LAY-01"
    verification:
      - kind: unit
        ref: "GlassBackendTest#nativeResolvesToNativeFromApi33, #nativeFallsBackToNoBlurOnApi31And32, #hazeAndNoBlurAreChosenByKind, #defaultBackendIsNative"
        status: pass
    human_judgment: false
  - id: D4
    description: "Every backend composes a GlassSurface over a 30-row list under Robolectric SDK 36 and its text is displayed; the surface receives the rail blur, the theme tint over the underlay, the accent tint when requested and the press brighten"
    requirement: "STATE-01"
    verification:
      - kind: unit
        ref: "GlassBackendTest#nativeBackendComposesAGlassSurfaceOverAList, #hazeBackendComposesAGlassSurfaceOverAList, #noBlurBackendComposesAGlassSurfaceOverAList, #surfaceUsesRailBlurAndTheDarkTintOverSurface0, #accentTintUsesTheAccentWithTheThemeTintAlpha, #brightenRaisesTintAndRimAlpha"
        status: pass
    human_judgment: true
    rationale: "Robolectric proves composition and parameters, not the blur pixels or text legibility through the glass; that is the on-device backstop (UI-SPEC UI Considerations)"
  - id: D5
    description: "No glass surface is rendered in a separate window"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/ArchitectureGuardTest.kt#noSeparateWindowsInUi"
        status: pass
    human_judgment: false

duration: 5 min
completed: 2026-12-05
---

# Phase 4 Plan 03: Theme tokens and the three-backend glass foundation Summary

**Spec 01 tokens, the light/dark/automatic Catppuccin theme with a 14-accent choice, and a GlassBackend with native RenderEffect, Haze 1.7.2 and no-blur arms switched at one constant, drawn by GlassScreen and GlassSurface as in-window siblings of the list.**

## Performance

- **Duration:** 5 min
- **Started:** 2026-12-05T17:15:03Z
- **Completed:** 2026-12-05T17:20Z
- **Tasks:** 3 (two of them TDD)
- **Files:** 13 (10 created, 3 modified)

## Accomplishments

- `Spacing`, `Radii`, `GlassTokens` and `DotmarkTypography` equal spec 01 exactly (ADR-103 to ADR-105), proven by value in `ThemeTokensTest`.
- `dotmarkColors(dark, accent)` returns the section 4.2 Mocha roles in dark and Latte neutrals with Mocha accent fills and Mocha Base content in light; `Accent` lists the 14 accents in the `tagColors` order.
- `DotmarkTheme(themeMode, accent)` resolves AUTOMATIC from the system, provides `LocalDotmarkColors`, and derives the Material `ColorScheme` and `Shapes` from the roles and radii. The template Purple/Pink palette and `dynamic*ColorScheme` are gone; `MainActivity` keeps compiling with the default arguments.
- `GlassBackend` has three implementations behind `DEFAULT_GLASS_BACKEND = GlassBackendKind.NATIVE`, the only place that names the active backend. `glassBackendFor` maps NATIVE below API 33 to the no-blur arm (T-04-06).
- `GlassScreen` makes the list the glass source and draws overlays after it in one `Box`; `GlassSurface` builds its parameters from the theme roles and glass tokens (accent tint for the "+", `brighten` for the press response of 04-04).

## Task Commits

1. **Task 1 RED: failing test for tokens, roles and typography** - `20d527e` (test)
2. **Task 1 GREEN: tokens, roles, type scale and theme** - `ccf2eaf` (feat)
3. **Task 2: GlassBackend with native, Haze and no-blur arms** - `174f4bc` (feat)
4. **Task 3 RED: failing test for GlassSurface parameters and backend composition** - `b7b235d` (test)
5. **Task 3 GREEN: GlassSurface and GlassScreen** - `be914b2` (feat)

**Plan metadata:** the docs commit that adds this SUMMARY, STATE.md and ROADMAP.md.

## TDD Gate Compliance

Both TDD tasks have a RED commit before the GREEN commit. The RED commits carry placeholder skeletons so the target tests fail on assertions (no build failure). `gsd_run check tdd-red-evidence` returned `RED_EVIDENCE_OK` for both.

- **Task 1 RED:** `ThemeTokensTest` against skeleton Color, Tokens, Type and Theme: 10 tests, 8 failed (target `darkRolesAreMocha`: expected background `#1e1e2e`, skeleton gave black). Semantic assessment: the target executed and failed on the planned color assertion for the intended reason. `accentOrderIsTagColorsOrder` and the typography test passed on the skeleton because `Accent` was real data and Material's default scale equals the spec sizes; they are still real assertions and stay green on the final code.
- **Task 3 RED:** `GlassBackendTest` against a skeleton `GlassSurface`: 10 tests, 2 failed (target `accentTintUsesTheAccentWithTheThemeTintAlpha`: the skeleton never calls the backend, so no params were recorded). Semantic assessment: failure is the missing behavior, not a fixture fault. The three "composes and shows text" tests passed on the skeleton by design (it renders content); they gain meaning on the real code, where each backend draws the surface.
- **GREEN:** both suites pass: `ThemeTokensTest` 10/10, `GlassBackendTest` 10/10.
- **REFACTOR:** none needed.

## Decisions Made

- Backends are `object`s, so `glassBackendFor` returns stable instances and the mapping test compares by identity.
- `DotmarkColors` carries `isDark` and `glassUnderlay` so `GlassSurface` has no theme branching.
- The native backend translates each surface by its position minus the source's recorded root position, so the list need not start at the window origin.
- Letter spacing keeps the Material 3 baseline (the spec fixes size, line height and weight only).
- The noise tile path is kept (drawn only when `noise > 0`) so the spec draw order holds in every arm; `glass.noise` 0,00 never draws it.

## Deviations from Plan

**1. [Rule 2 - Missing critical] `GlassSource.origin` added to the native arm**
- **Found during:** Task 2
- **Issue:** The spike translated the recorded layer by the surface's root position, which is only correct when the list starts at the window origin. The plan's `GlassSource(hazeState, layer)` shape had no place for the source position.
- **Fix:** `GlassSource` gets an internal mutable `origin` written by the native `glassSource` modifier; the surface subtracts it. The constructor signature the plan names is unchanged.
- **Files modified:** `GlassBackend.kt`, `NativeGlassBackend.kt`
- **Committed in:** `174f4bc`

**2. [Rule 3 - Blocking] The RED commits of both TDD tasks carry skeleton sources**
- **Found during:** Task 1 and Task 3
- **Issue:** `tdd="true"` needs a RED that fails on an assertion; a test that names missing symbols only fails to compile (INVALID_RED, `build_failure`).
- **Fix:** Placeholder `Color`, `Tokens`, `Type`, `Theme` (Task 1) and `GlassSurface` (Task 3) in the RED commit, replaced in the GREEN commit. Same pattern as 03-11.
- **Committed in:** `20d527e`, `b7b235d`

**Total deviations:** 2 auto-fixed (1 Rule 2, 1 Rule 3). **Impact:** no scope change; both inside the plan's files.

## Issues Encountered

None.

## Known Stubs

None.

## Threat Flags

None. No new network endpoint, auth path or file access; the glass code only draws. T-04-06 is mitigated by `glassBackendFor` and covered by `GlassBackendTest`; T-04-07 and T-04-SC are accepted per the plan (no new dependency).

## User Setup Required

None - no external service configuration required.

## Verification

- `./gradlew :app:testDebugUnitTest --tests '*ThemeTokensTest*' --tests '*TracerEndToEndTest*'`: BUILD SUCCESSFUL (10 + 1 tests).
- `./gradlew :app:assembleDebug :app:testDebugUnitTest --tests '*ArchitectureGuardTest*'`: BUILD SUCCESSFUL (9 tests; `noSeparateWindowsInUi` covers the no-separate-window prohibition).
- `./gradlew :app:testDebugUnitTest --tests '*GlassBackendTest*'`: BUILD SUCCESSFUL (10 tests, 0 failures).
- `./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug`: BUILD SUCCESSFUL; app suite 152 tests, 0 failures, 0 skipped.
- Acceptance greps: `dynamicDarkColorScheme` 0 in Theme.kt; `LocalDotmarkColors` 2; `LAVENDER` 1; `DEFAULT_GLASS_BACKEND = GlassBackendKind.NATIVE` 1; `BlurEffect` 3; `hazeEffect` 3; `GlassBackendKind.NATIVE` named in one file under `app/src/main/java`.

## Next Phase Readiness

Every later UI plan can wrap content in `GlassSurface` inside `GlassScreen` and read colors and tokens from `LocalDotmarkColors`, `Spacing`, `Radii` and `GlassTokens`. Plan 04-04 adds the press response through `GlassSurface(brighten = ...)`. `MainActivity` still shows the template greeting; plan 04-22 replaces it with the real shell and passes the persisted `ThemeMode` and `Accent` (04-07).

On-device checks not provable in Robolectric (blur pixels, text legibility through each backend in light and dark, the API 31/32 fallback look) remain the Z Fold backstop of the UI-SPEC.

## Self-Check: PASSED

All 10 created files exist, the five commits (`20d527e`, `ccf2eaf`, `174f4bc`, `b7b235d`, `be914b2`) are in the branch history, and the full suite is green.

---
*Phase: 04-outer-screen-app*
*Completed: 2026-12-05*
