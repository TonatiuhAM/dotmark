---
phase: 01-glass-and-motion-research
plan: 01
subsystem: research-tooling
tags: [compose, haze, renderEffect, gfxinfo, adb, android, spike]

requires:
  - phase: none
    provides: stock Android Studio scaffold (:app) and the pinned toolchain (AGP 9.5.3, Kotlin 2.2.10, Compose BOM 2026.02.01)
provides:
  - "Throwaway :spike-glass module (applicationId dev.tonatiuham.dotmark.spike) with a non-debuggable, profileable perf build type"
  - "Blur scene with three arms (none, haze, native) over an auto-scrolling 1000-row list, glass rail, glass plus and glass sheet as siblings of the list"
  - "measure.sh: host capture of one (pantalla, brazo, corrida) of gfxinfo framestats and aggregate stats, non-zero exit on incomplete runs"
  - "summarize.py: framestats and aggregate parser producing the 15-column glass-motion.md table rows, with --self-test"
affects: [01-02, 01-03, 01-04, 01-05, 01-06, 01-07]

actuals:
  tokens: 11666
  tasks: 2
  commits: 2

plan_head_before: 3abccd1db4ce51059fe4a004a8455c68f077a1f3
plan_head_after: 12ec517f8d3d953e117badf2d4d08b6749f1466e

tech-stack:
  added: [dev.chrisbanes.haze:haze 1.7.2 (spike only)]
  patterns:
    - "Spike-local SpikeGlassBackend seam (not the real GlassBackend of ADR-076)"
    - "Same draw order on every arm: underlay, blur, tint, noise, rim; rim is the outermost modifier"
    - "Parse gfxinfo framestats by header name (CamelCase or UPPER_SNAKE), dedupe by IntendedVsync"

key-files:
  created:
    - spike-glass/build.gradle.kts
    - spike-glass/.gitignore
    - spike-glass/src/main/AndroidManifest.xml
    - spike-glass/src/main/java/dev/tonatiuham/dotmark/spike/SpikeActivity.kt
    - spike-glass/src/main/java/dev/tonatiuham/dotmark/spike/Backend.kt
    - spike-glass/src/main/java/dev/tonatiuham/dotmark/spike/SceneBlur.kt
    - spike-glass/scripts/measure.sh
    - spike-glass/scripts/summarize.py
  modified:
    - settings.gradle.kts
    - gradle/libs.versions.toml

key-decisions:
  - "Haze pinned to 1.7.2 (never 2.x: needs Kotlin 2.4 and Compose 1.12)"
  - "NativeGlassBackend is a class (NoGlassBackend and HazeGlassBackend are objects) so backendFor creates one instance per scene"
  - "summarize.py prints a markdown separator line under the 15-column header so the output pastes as a valid table"

patterns-established:
  - "Spike code lives only in spike-glass/; app/ has zero hits for haze, BlurEffect, HapticFeedbackConstants, dampingRatio, profileable, SpikePick"

requirements-completed: [RSRCH-01]

coverage:
  - id: D1
    description: "Throwaway spike-glass module builds a non-debuggable profileable perf APK next to the untouched :app"
    requirement: RSRCH-01
    verification:
      - kind: other
        ref: "JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :spike-glass:assemblePerf :app:assembleDebug"
        status: pass
    human_judgment: false
  - id: D2
    description: "Blur scene with none/haze/native arms and shared draw order, launched through adb extras"
    requirement: RSRCH-01
    verification:
      - kind: other
        ref: "./gradlew :spike-glass:assemblePerf; grep class NativeGlassBackend, BlurEffect( in Backend.kt"
        status: pass
    human_judgment: true
    rationale: "Compiles, but never run on a device in this plan; visual parity of the arms (Pitfall 5) is judged on the Z Fold 8 in plans 01-04/01-05"
  - id: D3
    description: "measure.sh capture script and summarize.py reducer agree on the arm table and the 15-column row format"
    requirement: RSRCH-01
    verification:
      - kind: unit
        ref: "python3 -I spike-glass/scripts/summarize.py --self-test"
        status: pass
      - kind: other
        ref: "bash -n spike-glass/scripts/measure.sh"
        status: pass
    human_judgment: true
    rationale: "measure.sh has not been run against a device (none connected); its adb behaviour is first exercised in plan 01-04"

duration: 1d (wall clock across two sessions; the first stopped at the protected-branch guard)
completed: 2026-12-02
status: complete
---

# Phase 1 Plan 01: Blur Measurement Path Summary

**Throwaway `:spike-glass` module with Haze 1.7.2, native RenderEffect and no-blur arms over an auto-scrolling list, plus `measure.sh` (gfxinfo capture) and `summarize.py` (percentile table rows in the glass-motion.md column order).**

## Performance

- **Duration:** wall clock about one day, mostly waiting on the branch change after the first session stopped at the protected-branch guard; hands-on work was a few tens of minutes
- **Tasks:** 2 (Task 1 tracer, Task 2 auto)
- **Files:** 8 created, 2 modified
- **Commits:** 2 task commits

## Accomplishments

- `:spike-glass:assemblePerf` produces `spike-glass/build/outputs/apk/perf/spike-glass-perf.apk` (about 2 MB) and `:app:assembleDebug` still builds; `app/` has no diff.
- Blur scene: 1000 seeded rows, glass rail with three 48 dp buttons, separate 56 dp Mauve "+" and a bottom-40 % glass sheet, all siblings of the list; auto-scroll alternates +-1600 px per second after a warm-up.
- Backends: `NoGlassBackend` (tint, noise tile, rim), `HazeGlassBackend` (Haze 1.7.2) and `NativeGlassBackend` (source `GraphicsLayer` plus per-surface layer with `BlurEffect`), selected by the `backend` extra.
- `measure.sh` validates arguments and arm table, requires `adb get-state` = device, polls framestats every 0.5 s and deletes the run's files with a non-zero exit when `---PROFILEDATA---` or `Total frames rendered` is missing.
- `summarize.py --self-test` passes (dedupe, flag exclusion, nearest-rank percentiles, CamelCase and UPPER_SNAKE headers, `no disponible` GPU path, `no medido` rows, missing-label errors).

## Task Commits

1. **Task 1: End-to-end blur measurement path** - `ba0c62c` (feat)
2. **Task 2: Native backdrop arm and noise parity** - `12ec517` (feat)

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Missing imports for `drawOutline` and `animateScrollBy`**
- **Found during:** Task 1 first build
- **Fix:** added `androidx.compose.ui.graphics.drawOutline` and `androidx.compose.foundation.gestures.animateScrollBy`
- **Files modified:** Backend.kt, SceneBlur.kt
- **Commit:** ba0c62c

**2. [Rule 1 - Bug] Clip order in the Haze surface**
- **Found during:** Task 1
- **Issue:** the plan sketch applies `hazeEffect` and then clips; a clip placed after the effect does not round the blurred area.
- **Fix:** modifier chain is `glassRim` (outermost, draws over and unclipped), `clip(shape)`, then `hazeEffect`.
- **Commit:** ba0c62c

**3. [Rule 3 - Blocking] `NativeGlassBackend` declared as a class**
- **Found during:** Task 2 acceptance check, which greps for `class NativeGlassBackend`
- **Fix:** declared as `class NativeGlassBackend` (instantiated once per scene in `backendFor`) instead of an `object`.
- **Commit:** 12ec517

**Total deviations:** 3 auto-fixed (1 bug, 2 blocking). **Impact:** none on scope.

## Issues Encountered

- The first session stopped before any commit because HEAD was on the protected branch `main` and no override was configured. The coordinator re-homed the work onto `gsd/phase-01-glass-and-motion-research` and the uncommitted files came across unchanged.

## Known Limitations (not stubs)

- Nothing was run on a device: no phone was connected. `measure.sh` was only syntax-checked (`bash -n`) and exercised for its argument-error path; the `adb` paths and the real gfxinfo header spelling are first exercised in plan 01-04. `summarize.py` tolerates both header spellings for that reason.
- The native arm reads the surface position in draw (moving surfaces invalidate) and does not handle API 31/32 RenderNode invalidation; both caveats are recorded in the code comment for the research doc (RESEARCH Pitfall 4).
- Haze 1.7.3 exists on Maven Central but its dependency set was not inspected; 1.7.2 stays pinned.

## Threat Flags

None. The exported `SpikeActivity` clamps every extra and the manifest has no permissions (T-01-01); the Haze dependency is an exact pin (T-01-SC); `app/` guard grep is 0 (T-01-03).

## Next Phase Readiness

Plan 01-02 can write the measurement table header (15 columns, text matching `summarize.py` `HEADER`). Plans 01-03 onward add scenes to `SpikeMenu` and `SpikeActivity`. Plan 01-04 needs the Z Fold 8 connected over adb before running `measure.sh`.

## Self-Check: PASSED

- Files exist: all 10 key files present.
- Commits `ba0c62c` and `12ec517` are ancestors of HEAD.
- `:spike-glass:assemblePerf :app:assembleDebug` exits 0, perf APK present, `bash -n` clean, `self-test OK`, app guard grep prints 0.
