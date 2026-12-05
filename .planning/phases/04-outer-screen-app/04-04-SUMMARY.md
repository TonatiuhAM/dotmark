---
phase: 04-outer-screen-app
plan: 04
subsystem: ui
tags: [compose, motion, springs, haptics, overscroll, reduce-motion, tokens]
status: complete

requires:
  - phase: 04-outer-screen-app
    provides: 04-01 build infrastructure (Robolectric SDK 36, Compose UI test) and the ui/ layer
provides:
  - Springs, SpringToken, MotionTokens and motionSpring with the spec 01 section 8 values (ADR-106)
  - LocalReduceMotion, isReduceMotion and rememberSystemReduceMotion
  - HapticMoment, hapticConstantFor, Haptics, LocalHaptics and rememberViewHaptics (ADR-107)
  - PressFeedback and rememberPressFeedback
  - RubberBandOverscrollEffect, rubberBandOffset and ProvideRubberBandOverscroll
affects: [04-05, 04-07, 04-08, 04-09, 04-10, 04-11, 04-12, 04-13, 04-14, 04-15, 04-16, 04-17, 04-18, 04-19]

actuals:
  tokens: 4250
  tasks: 2
  commits: 4
plan_head_before: 219ee89584ba29d71a3ccf1523c36e126b6c948f
plan_head_after: 3303dea697ed4df56ecb14572b9bfcc6b47d854a

tech-stack:
  added: []
  patterns:
    - "Every animated value takes its spring from motionSpring(Springs.x) so reduce motion swaps all of them to spring.reduced in one place"
    - "Reduce motion and haptics are composition locals with safe defaults (false, no-op), provided once at the root by plan 04-11"
    - "Overscroll is provided through LocalOverscrollFactory with a data-class factory, applied to the wrapped list only so glass siblings never deform"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/motion/Springs.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/motion/ReduceMotion.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/motion/Haptics.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/motion/Press.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/motion/RubberBandOverscrollEffect.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/motion/MotionTokensTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/motion/RubberBandOverscrollTest.kt
  modified: []

key-decisions:
  - "RubberBandOverscrollEffect takes a reduceMotion Boolean instead of a CoroutineScope: the fling-back uses the suspend animate() inside applyToFling, so no scope is needed, and the factory (which is not composable) needs the reduce-motion value to pick spring.reduced"
  - "ProvideRubberBandOverscroll reads LocalReduceMotion and remembers a data-class OverscrollFactory keyed by it, so toggling reduce motion recreates the effects"
  - "GESTURE_THRESHOLD_ACTIVATE and SEGMENT_TICK are chosen with sdkInt >= UPSIDE_DOWN_CAKE (34), falling back to CONTEXT_CLICK on API 31-33, exactly as the ADR-107 table states"

patterns-established:
  - "Pure token functions (hapticConstantFor, isReduceMotion, rubberBandOffset) take their inputs as arguments so they are asserted on the plain JVM"
  - "Haptics is a fun interface with a no-op default local, so previews and tests need no view"

requirements-completed: [LAY-03, ACT-01, ACT-02, ACT-03, RIT-01]

coverage:
  - id: D1
    description: "Spring, fade, press and overscroll tokens equal spec 01 section 8 (ADR-106)"
    requirement: "LAY-03"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/motion/MotionTokensTest.kt#springsEqualSpecSection8, #timingAndPressTokensEqualSpecSection8"
        status: pass
    human_judgment: false
  - id: D2
    description: "Reduce motion is on only when ANIMATOR_DURATION_SCALE is 0, and every spring then resolves to spring.reduced"
    requirement: "ACT-01"
    verification:
      - kind: unit
        ref: "MotionTokensTest#reduceMotionIsOnlyAnimatorScaleZero"
        status: pass
    human_judgment: true
    rationale: "The Settings.Global read is best effort (assumption A6); whether the Samsung switch drives it is checked on the device in plan 04-19"
  - id: D3
    description: "Haptic constants per moment and API level equal the ADR-107 table"
    requirement: "ACT-02"
    verification:
      - kind: unit
        ref: "MotionTokensTest#checkIsKeyboardTapOnEveryApiLevel, #swipeThresholdUsesGestureThresholdOnApi34AndContextClickBefore, #migrateIsContextClickOnEveryApiLevel, #ritualDecisionUsesSegmentTickOnApi34AndContextClickBefore"
        status: pass
    human_judgment: true
    rationale: "The constants are asserted; whether each haptic feels right on the Z Fold is a physical judgment made on the device"
  - id: D4
    description: "The iOS rubber-band formula (c 0,55) and its composition with a LazyColumn through LocalOverscrollFactory under Robolectric SDK 36"
    requirement: "ACT-03"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/motion/RubberBandOverscrollTest.kt (6 tests)"
        status: pass
    human_judgment: true
    rationale: "Robolectric proves the formula and that the list composes and settles; how the band feels under a finger is judged on the device"
  - id: D5
    description: "Press response animates scale 0,96 and brighten +0,10 with spring.press"
    requirement: "RIT-01"
    verification: []
    human_judgment: true
    rationale: "rememberPressFeedback is exercised by the glass surfaces that consume it (plans 04-05 onward); its target values are asserted through MotionTokens, the animation itself is judged on the device"

duration: 8 min
completed: 2026-12-05
---

# Phase 4 Plan 04: Motion tokens, haptics and rubber-band overscroll Summary

**The spec 01 section 8 catalogue as tested code: five spring tokens with a reduce-motion swap, per-API haptic constants behind a no-op-default local, a press response, and a custom iOS rubber-band OverscrollEffect (c 0,55) provided through LocalOverscrollFactory.**

## Performance

- **Duration:** 8 min
- **Completed:** 2026-12-05T17:25Z
- **Tasks:** 2 (both TDD)
- **Files:** 7 created (5 main, 2 test)
- **Tests:** MotionTokensTest 7, RubberBandOverscrollTest 6, all passing; `:core:test :app:testDebugUnitTest` exits 0

## Accomplishments

- `Springs` (smooth, snappy, bouncy, press, reduced) and `MotionTokens` (fade 180 ms, fade reduced 150 ms, press scale 0,96, press brighten 0,10, overscroll resistance 0,55) equal spec 01 section 8, proven by value in `MotionTokensTest`.
- `motionSpring(token)` returns `Springs.reduced` whenever `LocalReduceMotion` is true. `rememberSystemReduceMotion()` reads `ANIMATOR_DURATION_SCALE` with a default of 1 and falls back to motion on if the read fails (T-04-08).
- `hapticConstantFor(moment, sdkInt)` implements the ADR-107 table with API 34 as the boundary. `LocalHaptics` defaults to a no-op; `rememberViewHaptics()` plays through the current view.
- `rememberPressFeedback(interactionSource)` animates scale and brighten with `spring.press`, ready for `GlassSurface` (04-03 already exposes a `brighten` parameter).
- `RubberBandOverscrollEffect`, `rubberBandOffset` and `ProvideRubberBandOverscroll` port the spike class with the spec values: the fling-back uses `spring.smooth` instead of the spike's damping 0,8 / stiffness 200.

## Task Commits

1. **Task 1 RED: failing test for spring, timing, press and haptic tokens** - `93b6e00` (test)
2. **Task 1 GREEN: spring tokens, reduce motion, press response and haptic mapping** - `5bb1ebc` (feat)
3. **Task 2 RED: failing test for the rubber-band formula and composition** - `cc525a3` (test)
4. **Task 2 GREEN: iOS rubber-band OverscrollEffect on the list node** - `3303dea` (feat)

**Plan metadata:** the docs commit that adds this SUMMARY, STATE.md and ROADMAP.md.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking design detail] RubberBandOverscrollEffect takes `reduceMotion`, not a `CoroutineScope`**
- **Found during:** Task 2
- **Issue:** The plan signature was `RubberBandOverscrollEffect(scope: CoroutineScope)`, but `OverscrollFactory.createOverscrollEffect()` is not composable, so `motionSpring` (which reads a composition local) cannot be called from the effect. The fling-back runs inside the suspend `applyToFling`, so it needs no scope.
- **Fix:** The effect takes `reduceMotion: Boolean`; `ProvideRubberBandOverscroll` reads `LocalReduceMotion` and hands it to a data-class factory, and the effect uses `Springs.smooth.spec(reduceMotion)`. Behavior is the one the plan states (spring.smooth, spring.reduced under reduce motion).
- **Files modified:** `RubberBandOverscrollEffect.kt`
- **Commit:** `3303dea`

**Total deviations:** 1 (a constructor parameter swap with identical behavior). **Impact:** none on later plans; callers only use `ProvideRubberBandOverscroll`.

## Requirements

`LAY-03`, `ACT-01`, `ACT-02`, `ACT-03` and `RIT-01` are copied into `requirements-completed` as the plan declares them, but this plan only supplies the motion and haptic building blocks. `requirements.ready-ids` reports all five blocked by sibling plans that also declare them, so none was checked in REQUIREMENTS.md; the plans that build the rail, swipes and ritual settle them.

## Known Stubs

None.

## Threat Flags

None. T-04-08 (reduce-motion read) is mitigated: the read is wrapped in `runCatching` with a default of 1f.

## Issues Encountered

None.

## Next Phase Readiness

Ready for plans that consume the tokens. Plan 04-11 must provide `LocalReduceMotion` (from `rememberSystemReduceMotion()`) and `LocalHaptics` (from `rememberViewHaptics()`) once at the root, and screens must wrap only the list in `ProvideRubberBandOverscroll`, keeping glass overlays outside it.

## Self-Check: PASSED

- Files present: Springs.kt, ReduceMotion.kt, Haptics.kt, Press.kt, RubberBandOverscrollEffect.kt, MotionTokensTest.kt, RubberBandOverscrollTest.kt
- Commits present: 93b6e00, 5bb1ebc, cc525a3, 3303dea
- `./gradlew :core:test :app:testDebugUnitTest` exits 0
