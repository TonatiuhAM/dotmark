---
phase: 01-glass-and-motion-research
plan: 05
subsystem: research
tags: [android, gfxinfo, framestats, haze, renderEffect, galaxy-z-fold-8, feel-session]

requires:
  - phase: 01-glass-and-motion-research
    provides: "perf spike APK, measure.sh and summarize.py (01-01), research doc with exterior rows and device conditions (01-04), feel scenes and pick recorder (01-03)"
provides:
  - "Inner-screen blur cost of base / Haze / native RenderEffect at default and max radius+noise, from 15 complete runs on the unfolded Z Fold 8"
  - "Section 6.5 conclusions for both screens, tie rule applied, glass.backend.default recommendation (native)"
  - "The user's feel-session picks for all 26 required keys, in the spike's SpikePick log and picks.txt"
  - "spike-glass/out/session-start.txt (12-02 10:35:54.000), the logcat filter for plan 01-06"
affects: [01-06 tokens into 01-design.md, 01-07 cleanup of spike-glass/out]

actuals:
  tokens: 4300
  tasks: 3
  commits: 1
plan_head_before: bb64962f52cfb35468207ee09443206ea9369ff3
plan_head_after: 6869ea3adfbdb85acaadddd46a7c7722218049aa

tech-stack:
  added: []
  patterns: ["every figure in sections 6.3/6.4/6.5 is copied from summarize.py output; the tie rule (|diff| <= max run-to-run p90 spread) is written before the numbers and applied per screen and per setting"]

key-files:
  created: []
  modified: [.spec/research/glass-motion.md]

key-decisions:
  - "glass.backend.default recommendation: native (RenderEffect). Native p90 is lower by a measurable margin on both screens and both settings (exterior 6,9 vs 8,2 ms, 9,4 vs 7,4 ms at max; interior 8,8 vs 9,4 ms, 9,2 vs 10,6 ms at max); no 'sin diferencia medible' case. Conditional on the user's visual parity pick; ADR-076 keeps both backends."
  - "Even native at default exceeds the 8,33 ms (120 Hz) budget on the inner screen (p90 8,8 ms, 11,8 % of frames over). 60 Hz was not measured."
  - "API 31/32 not measured; Haze statements stay as the two quoted claims of section 3.4."

requirements-completed: [RSRCH-01]

coverage:
  - id: D1
    description: "Interior rows in glass-motion.md 6.3 for base, haze-def, native-def, haze-max, native-max, each from 3 complete runs (20,2 s capture, about 2400 frames) on the unfolded Z Fold 8"
    requirement: RSRCH-01
    verification:
      - kind: other
        ref: "python3 -I spike-glass/scripts/summarize.py --dir spike-glass/out --screen interior --refresh-hz 120"
        status: pass
    human_judgment: false
  - id: D2
    description: "Section 6.5 conclusions (per-screen blur cost, Haze vs native with tie rule, sensitivity, API 31/32 not measured, backend recommendation) and no POR_MEDIR left in the document"
    requirement: RSRCH-01
    verification:
      - kind: other
        ref: "plan 01-05 Task 2 verify command (grep over interior rows, POR_MEDIR count 0, interior block, session-start.txt)"
        status: pass
    human_judgment: false
  - id: D3
    description: "All 26 required feel-session pick keys present after the user's session"
    requirement: RSRCH-01
    verification:
      - kind: other
        ref: "plan 01-05 Task 3 verify loop over picks.txt plus SpikePick log since 12-02 10:35:54.000 (miss=0)"
        status: pass
    human_judgment: true
    rationale: "Presence of the keys is checked; whether the user judged both screens, and which of repeated taps is the final choice, is not recorded by the pick log and is for plan 01-06 to confirm."

duration: 30min
completed: 2026-12-02
status: complete
---

# Phase 1 Plan 05: Inner-screen measurement, conclusions and feel session Summary

**Inner-screen Z Fold 8 blur cost measured (p90 6,0 ms no blur, 9,4 Haze, 8,8 native at default radii), native RenderEffect measurably faster than Haze on both screens and recommended as the starting `glass.backend.default`, and the user's feel session recorded with all 26 pick keys present.**

## Performance

- **Duration:** about 30 min from the first device command (16:20Z) to the session verification (16:50Z), excluding the wait for the user's session
- **Tasks:** 3 (Task 1 resolved by the orchestrator, Task 2 executed, Task 3 is the user's session, verified here)
- **Files modified:** 1 (`.spec/research/glass-motion.md`)

## Accomplishments

- Interior matrix: 3 rounds, 5 arms, 15 complete runs, none discarded (all captures 20,2 s, 2401 to 2409 frames each). `wm size` 2448x1848 on all 15 runs, `Thermal Status: 0` on all 15, 120 Hz as in plan 01-04.
- Section 6.3 interior rows (from `summarize.py`):

  | Arm | p50 | p90 | p99 | % > 1 vsync | GPU p90 | Dispersion p90 | Delta p90 vs base |
  |---|---|---|---|---|---|---|---|
  | base | 4,8 | 6,0 | 7,8 | 0,4 | 3,0 | 5,9 to 6,0 | n/a |
  | haze-def | 8,0 | 9,4 | 11,8 | 32,6 | 5,0 | 9,3 to 9,4 | 3,4 |
  | native-def | 7,0 | 8,8 | 11,4 | 11,8 | 4,0 | 8,8 to 8,8 | 2,8 |
  | haze-max | 9,3 | 10,6 | 13,7 | 78,9 | 5,0 | 10,5 to 10,9 | 4,6 |
  | native-max | 7,6 | 9,2 | 11,9 | 18,2 | 5,0 | 9,1 to 9,3 | 3,2 |

- Section 6.5 (Spanish): per-screen blur cost against base with the 8,33 ms vsync budget; Haze vs native with the tie rule applied to all four screen/setting cases (native faster and measurable in all four, none "sin diferencia medible"); sensitivity to 40 dp plus noise 0,15 (Haze +1,2 ms on both screens, native +0,5 exterior and +0,4 interior); "API 31/32: no medido"; Haze's Pixel 6 figures only as external reference; recommendation native, conditional on the user's parity pick. Section 8.1 `glass.backend.default` row filled with that value and its reason (cites section 6.5).
- No `POR_MEDIR` remains in the document (the two explanatory sentences that named the marker were reworded).

## Feel session (Task 3)

The user ran the session in the spike. No pick was made or suggested by the agent: the agent only gave the measured costs from section 6.5 and the plan's instructions, then read the log.

Verify loop result: all 26 required keys present, `miss=0`, over `picks.txt` plus `adb logcat -d -v threadtime -T "12-02 10:35:54.000" -s SpikePick:I` (both sources agree line for line, 45 events).

Picks found, `key = value`. Repeated taps are listed in order; the last is the latest value in the log:

| Key | Value(s) in log order |
|---|---|
| spring.rail | bouncy (ζ 0,70, k 157,9) |
| spring.sheet | bouncy (ζ 0,70, k 157,9) |
| spring.reflow | sutil-0.75 (ζ 0,75, k 246,7) |
| spring.press | press-0.20 (ζ 0,90, k 987,0), logged twice |
| spring.reduced | reducido-0.35 (ζ 1,00, k 322,3) |
| press.scale | 0,96 (logged twice) |
| press.brighten | +0,10 |
| motion.overscroll | rubber (logged twice) |
| haptic.check | CONFIRM, then TOGGLE_ON, then KEYBOARD_TAP |
| haptic.swipeThreshold | GESTURE_THRESHOLD_ACTIVATE |
| haptic.migrate | CONTEXT_CLICK |
| haptic.ritualDecision | SEGMENT_TICK, SEGMENT_TICK, REJECT, SEGMENT_TICK |
| glass.blur.rail | 12 dp |
| glass.blur.sheet | 28 dp |
| glass.tint.dark | 0,72 |
| glass.tint.light | 0,80 |
| glass.rim.style | vertical |
| glass.rim.top | 0,35 |
| glass.rim.side | 0,10 |
| glass.rim.width | 1 dp |
| glass.noise | 0,00 |
| glass.parity | iguales, then iguales, distintos, iguales (second block) |
| radius.chip | 8 dp, then pill, then 8 dp |
| radius.row | 12 dp (three times) |
| radius.surface | 16 dp (twice) |
| radius.sheet | 28 dp (three times) |

Also logged: `reduceMotion.systemScale=1,00` (read once, 10:40:25 device time).

Things the log does not show, for plan 01-06 to confirm with the user before turning picks into tokens:
- Which taps are final choices. The log is a stream of taps, so multi-valued keys (`haptic.check`, `haptic.ritualDecision`, `radius.chip`, `glass.parity`) need the spike's "Resumen de elecciones" screen or SharedPreferences to settle the final value. The values above are what was logged, not an interpretation of intent.
- Whether the session covered both screens. Log lines carry no screen tag; the repeated radius and parity taps are consistent with two passes but that is not proof. Also not recorded: the "No vibra" marks and whether any key stayed yellow in the summary screen.
- A `haptic.check` value was logged with three different candidates and no marker of which one was kept.

## Comentarios de la sesión

ninguno (el usuario respondió solo "Hecho")

## Task Commits

1. **Task 1: unfold the phone (checkpoint:human-action)** - resolved by the orchestrator ("desplegado"), no commit. Verified read-only: `adb get-state` device, `wm size` 2448x1848 (outer screen 1248x1972), `wm density` 420.
2. **Task 2: inner measurement, conclusions, session prep** - `6869ea3` (docs)
3. **Task 3: feel session (checkpoint:human-action)** - the user's taps on the device; no repo change, no commit.

**Plan metadata:** committed after this SUMMARY (docs: complete plan)

## Files Created/Modified

- `.spec/research/glass-motion.md` - 6.1 interior rows, 6.2 interior rounds note, 6.3 interior rows, 6.4 interior block, 6.5 conclusions, 8.1 `glass.backend.default`, two sentences reworded to drop the pending-marker name
- `spike-glass/out/interior-*-run{1,2,3}.{framestats,summary,meta}.txt` and `spike-glass/out/session-start.txt` - raw data (gitignored, removed in plan 01-07)

## Deviations from Plan

**1. [Rule 3 - Blocking] First `adb shell date '+%m-%d …'` call failed**
- **Found during:** Task 2 step 5
- **Issue:** the unquoted format string was split by the remote shell ("date: Max 1 argument"), so `session-start.txt` was empty and the verify check failed.
- **Fix:** repeated as `adb shell "date '+%m-%d %H:%M:%S.000'"`, as plan 01-04 did. The spike had already been launched to the menu a few seconds before the recorded start time; the earliest pick is at 10:40, so no pick is outside the window.
- **Files modified:** none (gitignored output file only)

**2. [Rule 1 - Doc wording] Task 2 acceptance wants zero `POR_MEDIR` anywhere**
- Two explanatory sentences in the document (header note and the section 8 intro) named the marker; they were reworded to say that device-dependent values are already measured.

**Total deviations:** 2 auto-fixed. **Impact:** none on scope or data.

## Issues Encountered

- A first inspection of `dumpsys display` printed far more than needed (a long brightness table). I did not use or store it; later calls were filtered with `grep`. No personal data was involved.
- The inner screen is slower than the outer even without blur (p90 6,0 vs 5,4 ms); the cause was not investigated. The inner-screen default blur already exceeds the 8,33 ms budget at 120 Hz for both backends.

## adb commands run by this executor (audit list, T-01-16 / T-01-17)

- `adb get-state`
- `adb shell wm size`, `adb shell wm density`
- `adb shell settings get secure refresh_rate_mode`, `adb shell settings get global low_power` (read only)
- `adb shell dumpsys thermalservice` (filtered to `Thermal Status`), `adb shell dumpsys display` (filtered with grep, three times; the first call's filter was too loose), `adb shell dumpsys activity activities` (filtered to `topResumedActivity`, used before each round and after launching the menu)
- `adb shell "date '+%m-%d %H:%M:%S.000'"` (one failed unquoted attempt, then the working call)
- `adb shell am start -n dev.tonatiuham.dotmark.spike/.SpikeActivity` (no extras, once, to leave the menu open)
- Inside `measure.sh` for the 15 complete interior runs: `adb get-state`, `am start` with scene extras, `am force-stop`, `dumpsys gfxinfo dev.tonatiuham.dotmark.spike [reset|framestats|summary]`, `wm size`, `wm density`, `dumpsys thermalservice`
- Task 3 verification: `adb shell cat /sdcard/Android/data/dev.tonatiuham.dotmark.spike/files/picks.txt` and `adb logcat -d -v threadtime -T "12-02 10:35:54.000" -s SpikePick:I`

No `settings put`, no `logcat -c`, no unfiltered logcat, no `cmd device_state`, no pulls outside the spike's own files.

## Known Stubs

None. No placeholder markers remain in `.spec/research/glass-motion.md` for device measurements; the `POR_DECIDIR` values of section 7/8 are filled by plan 01-06 from the picks above.

## Threat Flags

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Plan 01-06 can read the picks from `spike-glass/out/session-start.txt` plus the SpikePick log (or the spike's SharedPreferences). Confirm the multi-valued keys listed above with the user before they become tokens.
- The `glass.backend.default` proposal is native, conditional on `glass.parity`. The log's last `glass.parity` is "iguales", but there are earlier "distintos" taps, so confirm it.

## Self-Check: PASSED

- `.spec/research/glass-motion.md` exists; `grep -c POR_MEDIR` is 0; 5 interior rows; `- **interior**` block present.
- Commit `6869ea3` is on HEAD's history; 15 interior run summaries in `spike-glass/out`; `session-start.txt` is non-empty.
- Task 3 verify loop printed no "falta elección" line (all 26 keys present).

---
*Phase: 01-glass-and-motion-research*
*Completed: 2026-12-02*
