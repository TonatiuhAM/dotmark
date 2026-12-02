---
phase: 01-glass-and-motion-research
plan: 03
subsystem: research-tooling
tags: [compose, springs, overscroll, haptics, glass, spike, android]

requires:
  - phase: 01-glass-and-motion-research
    provides: ":spike-glass module, SpikeMenu router, SpikeGlassBackend (Haze, native, none), GlassParams/RimParams (plan 01-01); session keys and token names (plan 01-02)"
provides:
  - "Picks recorder: logcat tag SpikePick, SharedPreferences spike_picks (latest per key), timestamped picks.txt in the app's external files dir"
  - "Springs scene: candidates for rail, sheet and row reflow side by side, press feedback via IndicationNodeFactory, reduced-motion preview, ANIMATOR_DURATION_SCALE reader, overscroll demo (stretch vs rubber band)"
  - "RubberBandOverscrollEffect with the (1 - 1/(x*0.55/d + 1))*d curve"
  - "Haptics scene: candidate grid for exactly the four ADR-069 moments with API 31-33 fallbacks and a no-vibra flag"
  - "Look scene: glass variants in dark/light, Haze/native parity buttons, contrast readout, spacing and type sample, material3 Typography() log under SpikeType"
  - "Resumen scene listing all 30 session keys, missing required keys in yellow, reset button"
affects: [01-04, 01-05, 01-06, 01-07]

actuals:
  tokens: 16100
  tasks: 2
  commits: 2

plan_head_before: b70d9e24d79c646797760d4816cabecb5a54cca0
plan_head_after: 057d779376bb6ae451363e78ce69ce7a8271a0db

tech-stack:
  added: []
  patterns:
    - "Every pick goes through Picks.record(ctx, key, value) with the literal section 7 key"
    - "Spring candidates are (durationS, bounce) pairs converted with stiffness (2pi/d)^2 and dampingRatio 1-bounce"
    - "Glass is always a sibling of the scrolling/overscrolled node"

key-files:
  created:
    - spike-glass/src/main/java/dev/tonatiuham/dotmark/spike/Picks.kt
    - spike-glass/src/main/java/dev/tonatiuham/dotmark/spike/SceneSprings.kt
    - spike-glass/src/main/java/dev/tonatiuham/dotmark/spike/Overscroll.kt
    - spike-glass/src/main/java/dev/tonatiuham/dotmark/spike/SceneHaptics.kt
    - spike-glass/src/main/java/dev/tonatiuham/dotmark/spike/SceneLook.kt
  modified:
    - spike-glass/src/main/java/dev/tonatiuham/dotmark/spike/SpikeActivity.kt

key-decisions:
  - "Springs, press, reduced motion and overscroll share one SceneSprings with two tabs (Springs, Overscroll) because a LazyColumn inside a verticalScroll column would hand its edge delta to the page and never show overscroll"
  - "SpikeActivity gets a BackHandler for the new scenes so the user can return to the menu without relaunching; the blur scene keeps default back behaviour"

patterns-established:
  - "Spike code stays under spike-glass/; app/ guard grep prints 0"

requirements-completed: [RSRCH-01, RSRCH-02]

coverage:
  - id: D1
    description: "Pick recorder (logcat, SharedPreferences, picks.txt) and Resumen scene with all 30 session keys"
    requirement: RSRCH-01
    verification:
      - kind: other
        ref: "JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :spike-glass:assemblePerf; grep of every session key as a string literal"
        status: pass
    human_judgment: true
    rationale: "Compiles and keys are present, but the three write paths were never executed on a device (none connected)"
  - id: D2
    description: "Springs scene: candidates per moment, press indication, reduced-motion preview, rubber-band and stretch overscroll"
    requirement: RSRCH-02
    verification:
      - kind: other
        ref: "assemblePerf; grep springFromIos, IndicationNodeFactory, class RubberBandOverscrollEffect, ANIMATOR_DURATION_SCALE"
        status: pass
    human_judgment: true
    rationale: "Feel (overshoot, press, rubber band) is judged by the user on the Z Fold 8; nothing was run on a device"
  - id: D3
    description: "Haptics grid for the four ADR-069 moments and Look scene with glass variants, parity, contrast, spacing/type sample and Typography() log"
    requirement: RSRCH-02
    verification:
      - kind: other
        ref: "assemblePerf; key loop over haptic.*, glass.*, radius.*; app guard grep = 0; GESTURE_THRESHOLD_DEACTIVATE count 0"
        status: pass
    human_judgment: true
    rationale: "Haptic feel and visual parity are user judgements on the device; the SpikeType log lines have not been printed yet"

duration: 6 min
completed: 2026-12-02
status: complete
---

# Phase 1 Plan 03: Feel Scenes and Pick Recorder Summary

**Spike scenes for spring candidates (rail, sheet, reflow, press, reduced motion), stretch vs rubber-band overscroll, ADR-069 haptic candidates and glass look variants, all logging picks under the section 7 keys via `Picks`.**

## Performance

- **Duration:** 6 min
- **Tasks:** 2 (both `auto`)
- **Files:** 5 created, 1 modified
- **Commits:** 2 task commits

## Accomplishments

- `Picks.record` writes each choice to logcat (`SpikePick key=value`), SharedPreferences and `picks.txt`; `SceneResumen` lists the 30 keys, flags missing required ones in yellow and can reset.
- `SceneSprings`: five motion candidates (smooth, snappy, sutil-0.80, sutil-0.75, bouncy) side by side for rail, sheet and reflow, each labelled with decimal-comma `ζ`, `k` and overshoot; press feedback through a custom `IndicationNodeFactory`; reduced-motion preview (critically damped springs, sheet crossfade); `ANIMATOR_DURATION_SCALE` read on every resume and recorded on change; overscroll tab with `rememberOverscrollEffect()` vs `RubberBandOverscrollEffect` and a glass rail outside the list.
- `SceneHaptics`: Marcar, Umbral del swipe, Migrar, Decisión del ritual only; API-34 constants guarded by `SDK_INT`, fallback buttons per the androidx table, per-candidate "No vibra" recorded as `haptic.silent`.
- `SceneLook`: all glass and radius sweeps, theme and backend switches, WCAG contrast readout (warning below 4,5:1), parity buttons, spacing/type sample in dark and light, and the 15 material3 `Typography()` styles logged under `SpikeType`.
- `:spike-glass:assemblePerf` exits 0 after each task; `app/` guard grep prints 0.

## Task Commits

1. **Task 1: Pick recorder, springs scene, rubber-band overscroll** - `d8365ad` (feat)
2. **Task 2: Haptic grid and look scene** - `057d779` (feat)

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Overscroll demo placed in its own tab**
- **Found during:** Task 1 design
- **Issue:** a 100-row list inside the page's vertical scroll would pass its edge delta to the parent, so no overscroll would ever show.
- **Fix:** `SceneSprings` has a Springs tab (scrolling page) and an Overscroll tab (non-scrolling column with the list).
- **Files modified:** SceneSprings.kt
- **Commit:** d8365ad

**2. [Rule 2 - Missing critical functionality] BackHandler to return to the menu**
- **Found during:** Task 1
- **Issue:** with scenes launched from the menu the only way back was to kill the activity, losing flow during a feel session.
- **Fix:** `BackHandler` enabled for every scene except `menu` and `blur`.
- **Files modified:** SpikeActivity.kt
- **Commit:** d8365ad

**3. [Rule 3 - Blocking] `enabled` flag on `ChoiceChips`/`PickButton`**
- **Found during:** Task 2
- **Issue:** the plan asks the tint selector of the inactive theme to be disabled.
- **Fix:** added defaulted `enabled` parameters in Picks.kt.
- **Commit:** 057d779

**Total deviations:** 3 auto-fixed (1 bug, 1 missing functionality, 1 blocking). **Impact:** none on scope; all inside `spike-glass/`.

## Issues Encountered

None.

## Known Limitations (not stubs)

- No device was connected: nothing was run. Spring feel, press scale, rubber-band curve (assumption A5), haptic waveforms (A4), Samsung's reduce-motion key (A3), Haze/native parity and the printed `SpikeType` lines are all unverified until the on-device session.
- `PressIndication` brightens with a white circle overlay, not the rim/tint alpha itself; the user judges whether +0,06/+0,10 reads as intended.
- The stretch overscroll uses the platform effect, so on the Overscroll tab it deforms the list but not the sibling rail, as intended.
- The press demo and overscroll demo always use the Haze backend; the Look scene is where the backend is switched.

## Threat Flags

None. `picks.txt` and the log lines carry only spike choice keys and values (T-01-09, accepted); no new dependency (T-01-SC); `app/` guard grep is 0 and no file outside `spike-glass/` changed (T-01-12).

## Next Phase Readiness

Plans 01-04 and 01-05 still need the Z Fold 8 connected over adb to run `measure.sh`. Plan 01-06 reads the picks from `picks.txt` / logcat `SpikePick` using the exact keys of the document contract.

## Self-Check: PASSED

- Files exist: Picks.kt, SceneSprings.kt, Overscroll.kt, SceneHaptics.kt, SceneLook.kt, SpikeActivity.kt.
- Commits `d8365ad` and `057d779` are ancestors of HEAD; `commits: 2` measured from `b70d9e2..HEAD`.
- `:spike-glass:assemblePerf` exits 0; every session key literal present; app guard grep prints 0.
