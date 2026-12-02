---
phase: 01-glass-and-motion-research
plan: 04
subsystem: research
tags: [android, gfxinfo, framestats, haze, renderEffect, galaxy-z-fold-8, material3]

requires:
  - phase: 01-glass-and-motion-research
    provides: "perf spike APK, measure.sh and summarize.py (01-01), research doc skeleton with POR_MEDIR markers (01-02), look scene that prints the M3 type baseline (01-03)"
provides:
  - "Outer-screen blur cost of base / Haze / native RenderEffect at default and max radius+noise, from 15 complete runs on the Z Fold 8"
  - "Device and outer-screen conditions (section 6.1) and per-run detail (section 6.4, exterior block)"
  - "Material 3 (material3 1.4.0) type baseline printed on the device; five type.* tokens confirmed"
affects: [01-05 interior measurement and conclusions, 01-06 tokens into 01-design.md]

actuals:
  tokens: 2900
  tasks: 2
  commits: 1
plan_head_before: b0a47ead4fa25166dbe39103be4622056ff1c7f4
plan_head_after: 9f0bb959bc84d42a99fa9b39b86bfb57bd5055c5

tech-stack:
  added: []
  patterns: ["every figure in sections 6.3/6.4 is copied from summarize.py output; runs with incomplete capture are deleted and repeated"]

key-files:
  created: []
  modified: [.spec/research/glass-motion.md]

key-decisions:
  - "Smoke run used run number 9 (measure.sh rejects run 0); its files were deleted so they never reached the tables"
  - "base run 1 kept despite a 0,9 s stall in its first 0,2 s of capture (warm-up, before scroll starts); capture is complete and p90 is unaffected"
  - "No conclusions written in 6.5; plan 01-05 compares both screens"

requirements-completed: [RSRCH-01]

coverage:
  - id: D1
    description: "Outer-screen rows for base, haze-def, native-def, haze-max and native-max in glass-motion.md 6.3, each from 3 complete runs on the Z Fold 8"
    requirement: RSRCH-01
    verification:
      - kind: other
        ref: "python3 -I spike-glass/scripts/summarize.py --dir spike-glass/out --screen exterior --refresh-hz 120"
        status: pass
    human_judgment: false
  - id: D2
    description: "Device conditions in 6.1 and device-printed Material 3 type baseline in section 8.3"
    requirement: RSRCH-01
    verification:
      - kind: other
        ref: "plan 01-04 Task 2 verify command (grep over 6.1, 6.3, 8.3 plus summarize.py --self-test)"
        status: pass
    human_judgment: false

duration: 85min
completed: 2026-12-02
status: complete
---

# Phase 1 Plan 04: Outer-screen blur measurement Summary

**Outer-screen cost of blur measured on the real Z Fold 8: p90 frame time 5,4 ms with no blur, 8,2 ms Haze and 6,9 ms native at default radii, 9,4 ms Haze and 7,4 ms native at max radius and noise, from 15 complete runs.**

## Performance

- **Duration:** about 85 min of wall-clock, including the wait at the checkpoint and the crash diagnosis (start time was not captured at the first launch)
- **Completed:** 2026-12-02T16:16Z
- **Tasks:** 2 (Task 1 resolved by the orchestrator, Task 2 executed)
- **Files modified:** 1

## Accomplishments

- Pipeline proven end to end with a real smoke run (5 s, 601 frames) before the matrix. The parser needed no change: the device's CamelCase `framestats` header and the `gfxinfo` aggregate labels matched, and `--self-test` still prints `self-test OK`.
- Section 6.3 exterior rows (3 complete runs per arm, 120 Hz, refresh used in `--refresh-hz`):

  | Arm | p50 | p90 | p99 | % > 1 vsync | GPU p90 | Dispersion p90 | Delta p90 vs base |
  |---|---|---|---|---|---|---|---|
  | base | 4,4 | 5,4 | 7,3 | 0,2 | 2,0 | 5,3 to 5,4 | n/a |
  | haze-def | 7,0 | 8,2 | 10,9 | 9,3 | 3,0 | 8,2 to 8,3 | 2,9 |
  | native-def | 5,7 | 6,9 | 10,1 | 3,8 | 3,0 | 6,8 to 7,1 | 1,6 |
  | haze-max | 8,1 | 9,4 | 12,1 | 35,9 | 4,0 | 9,3 to 9,4 | 4,0 |
  | native-max | 6,1 | 7,4 | 10,6 | 5,0 | 3,0 | 7,1 to 7,4 | 2,0 |

  Base janky share is 0,2 %, far under the 30 % invalidity threshold. Haze and native p90 do not overlap in their dispersions at either setting (the tie rule would not apply); the interpretation is left to plan 01-05, which has both screens.
- Section 6.1 filled for everything except the two interior rows: SM-F971B, Android 17 (SDK 37), One UI 90000, 120 Hz (Adaptable, 1 to 120 Hz range), outer screen 1248x1972 px, 420 dpi, 475,4 x 751,2 dp, battery saver off, `Thermal Status: 0` before round 1 and after round 3.
- Section 8.3: the 15 styles printed by the spike from material3 1.4.0 are in the doc, and the five `type.*` rows carry the printed values, which equal the remembered candidates (titleLarge 22/28 w400, bodyLarge 16/24 w400, bodySmall 12/16 w400, labelMedium 12/16 w500, labelLarge 14/20 w500).

## Task Commits

1. **Task 1: connect the phone (checkpoint:human-action)** - resolved by the orchestrator, no commit. Motion smoothness recorded as "Adaptable (leído del dispositivo: refresh_rate_mode=1; el usuario respondió 'listo' a la instrucción de dejarlo en Adaptable)". Verified: `adb get-state` device, manufacturer samsung, model SM-F971B, `low_power` 0.
2. **Task 2: smoke test, device conditions, type baseline, outer matrix** - `9f0bb95` (docs)

**Plan metadata:** committed after this SUMMARY (docs: complete plan)

## Files Created/Modified

- `.spec/research/glass-motion.md` - 6.1 device rows, 6.2 method notes, 6.3 exterior rows, 6.4 exterior per-run lines, 8.3 printed type baseline and confirmed type tokens
- `spike-glass/out/exterior-*-run{1,2,3}.{framestats,summary,meta}.txt` - raw runs (gitignored, removed with the module in plan 01-07)

## Decisions Made

- Smoke run used run number 9 because `measure.sh` rejects run 0; its three files were deleted right after, so `ls spike-glass/out/exterior-*-run0.*` finds nothing and no smoke data reached the tables.
- A run is "complete" when the capture span is about 20 s. Three runs (`haze-def` 1, `native-max` 2, `base` 3) passed `measure.sh`'s marker check but their `framestats` spanned only 13,2, 12,4 and 18,3 s (frames missing, the phone was seen alternating between launcher and Settings during the rounds). They were deleted and re-run once; the repeats span 20,2 s. Discarded runs are not in any table.
- `base` run 1 was kept: its capture is complete (21,2 s); the one 0,9 s stall sits 0,2 s into the capture, during the 3 s warm-up and before scrolling begins.

## Deviations from Plan

### Authorized by the orchestrator

**1. [Rule 3 - Blocking] Spike crashed at startup; R8 `packageScope` removed**
- **Found during:** Task 2 (first smoke attempt; `am start` returned ok but the spike never reached the foreground)
- **Issue:** `IllegalAccessError` in `ProcessLifecycleInitializer`: R8 optimizing only `packageScope = androidx/kotlin/kotlinx` repackaged a `kotlin.collections` class that its app subclass could no longer access.
- **Fix:** commit `b0a47ea` (made by the orchestrator, not this plan) removed `packageScope` from `spike-glass/build.gradle.kts`. Every measurement in this plan is therefore on a **whole-APK R8** build, not package-scoped R8. The build is still release-like (non-debuggable, profileable), so the comparison between arms is unaffected, but absolute numbers are for this configuration. Noted in section 6.2 of the research doc.
- **Files modified:** `spike-glass/build.gradle.kts` (outside this plan)
- **Committed in:** b0a47ea

**2. One authorized exception to the adb verb list**
- The user approved a single read of `adb logcat -d -b crash -T <30 min ago>` filtered with `grep -A40 dev.tonatiuham.dotmark.spike` to diagnose the crash above. It was run by the orchestrator, not by this executor, and was not repeated. Apart from this, every adb command below stays within the plan's allowed-verb list.

### Auto-fixed by this executor

**3. [Rule 3 - Blocking] `measure.sh` does not accept run 0 and the plan's smoke run uses run 0**
- **Found during:** Task 2 step 2
- **Issue:** `measure.sh exterior haze-def 0 5` prints the usage text (it requires CORRIDA >= 1).
- **Fix:** ran the smoke test as run 9 and deleted its files; no script change.
- **Verification:** `ls spike-glass/out/exterior-*-run0.*` finds nothing; `spike-glass/out` held no run 9 after deletion.

**4. [Rule 1 - Bug in my own invocation] shell word splitting**
- A first attempt to repeat the three discarded runs failed because the shell used did not word-split `$AR`; `measure.sh` printed its usage and exited, no data was written. Repeated with explicit arguments.

---

**Total deviations:** 2 authorized by orchestrator, 2 auto-fixed by this executor.
**Impact on plan:** none on scope. The R8 configuration is the one thing a reader of the numbers must remember.

## Issues Encountered

- The first launch left Settings on top and the spike off screen (the crash above); the orchestrator diagnosed and fixed it, then the plan continued.
- Three runs were truncated while the phone was apparently being used (top activity alternated between launcher and Settings). They were repeated; see Decisions Made. If more of this happens in plan 01-05, ask the user to leave the phone alone during each round.
- The device runs "Adaptable" refresh with a 1 to 120 Hz range, so the "% > 1 vsync" column (computed against 8,33 ms) assumes 120 Hz; this was the active render rate at the start and frames per run (about 2400 in 20 s) are consistent with it.

## adb commands run by this executor (audit list, T-01-13 / T-01-14)

- `adb get-state`
- `adb install -r spike-glass/build/outputs/apk/perf/spike-glass-perf.apk` (before the fix, then the orchestrator reinstalled the fixed build)
- `adb shell getprop` for `ro.product.model`, `ro.build.version.release`, `ro.build.version.sdk`, `ro.build.version.oneui`
- `adb shell wm size`, `adb shell wm density`
- `adb shell settings get global low_power`, `adb shell settings get secure refresh_rate_mode` (read only; the second also re-read after round 3 to confirm it was still 1)
- `adb shell dumpsys display` (output filtered with grep), `adb shell dumpsys thermalservice` (filtered to `Thermal Status`), several times
- `adb shell dumpsys activity activities` (filtered to `topResumedActivity`), to check the spike was resumed
- `adb shell am start -n dev.tonatiuham.dotmark.spike/.SpikeActivity --es scene look` (with and without `-W`) and `adb shell am force-stop dev.tonatiuham.dotmark.spike`
- `adb shell "date '+%m-%d %H:%M:%S.000'"`, then `adb logcat -d -T '12-02 09:57:07.000' -s SpikeType:I` (a first `-T` call with an empty time printed only a warning and no data)
- Inside `measure.sh` for each run (15 complete runs plus one smoke run and three discarded runs): `adb get-state`, `am start` with the scene extras, `am force-stop`, `dumpsys gfxinfo dev.tonatiuham.dotmark.spike [reset|framestats]`, `wm size`, `wm density`, `dumpsys thermalservice`

No `settings put`, no `logcat -c`, no unfiltered logcat, no `cmd device_state`, and no pulls outside the spike's own files.

## Known Stubs

None. The only pending markers left in the research doc are the interior rows (6.1 and 6.3), section 6.4 interior and section 6.5, which belong to plan 01-05.

## Threat Flags

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Plan 01-05 needs the phone UNFOLDED (inner screen) for the interior rounds; the same measurement script and 120 Hz refresh value apply. Ask the user to leave the phone untouched during each round, since truncation happened here.
- Section 6.5 conclusions and `glass.backend.default` are deliberately left for plan 01-05, which can compare both screens.

## Self-Check: PASSED

- `.spec/research/glass-motion.md` exists and holds 5 exterior rows with no POR_MEDIR, 0 POR_MEDIR in the five `type.*` rows, 0 in the general 6.1 rows, 1 `- **exterior**` block.
- Commit `9f0bb95` is on HEAD's history; 15 exterior run summaries in `spike-glass/out`; `summarize.py --self-test` prints `self-test OK`; no `run0` files.

---
*Phase: 01-glass-and-motion-research*
*Completed: 2026-12-02*
