---
phase: 01-glass-and-motion-research
plan: 06
subsystem: design-tokens
tags: [tokens, spec-01, glass, springs, haptics, galaxy-z-fold-8]

requires:
  - phase: 01-glass-and-motion-research
    provides: "measurements and conclusions in glass-motion.md section 6 (01-04, 01-05), the user's feel-session picks in the spike (01-05), document contract and token names (01-02, 01-03)"
provides:
  - "glass-motion.md section 7 filled with the user's picks (latest per key, discarded alternatives, timestamps) and the user's 2026-12-02 confirmation; no POR_DECIDIR left"
  - "glass-motion.md section 8: one value, motivo and fuente per token (37 non-haptic rows plus 4 haptic rows); values the user did not pick are marked 'propuesta del agente'"
  - "spec 01 (01-design.md) with five proposed token groups (vidrio in 3.1, tipografia in 5, espaciado y radios in 6, springs y movimiento and hapticos in 8), each 'Propuesto (pendiente de aprobacion)', and a springs-per-moment mapping table"
affects: [01-07 approval per group, ADRs, spike-glass removal, Phase 4 and Phase 8 token code]

actuals:
  tokens: 9600
  tasks: 2
  commits: 2
plan_head_before: 7bdedf6bf438476e5f7d05ea59fe0db2ab803570
plan_head_after: 24899ffe8ad4e211fbacc7f8acf50eb50158b001

tech-stack:
  added: []
  patterns: ["spec 01 tables are generated from glass-motion.md section 8 by script and compared value by value (41 tokens, 0 differences)", "spec 01 integrity hash 778b36d4... printed before and after the edit"]

key-files:
  created: []
  modified: [.spec/research/glass-motion.md, .spec/01-design.md]

key-decisions:
  - "The user's 2026-12-02 'Confirmo' settles the four multi-tap keys: haptic.check = KEYBOARD_TAP, haptic.ritualDecision = SEGMENT_TICK, radius.chip = 8 dp, glass.parity = iguales (supports glass.backend.default = nativo). Every other key takes its last logged value; picks.txt has no reset line."
  - "spring.bouncy = the spring.rail pick (zeta 0,70, rigidez 157,9). zeta 0,70 is below 0,85, so no wording clarification of 'bouncy' in spec 01 section 8 is needed."
  - "The spring.reflow pick (sutil-0.75, zeta 0,75, rigidez 246,7) equals none of the three tokens; it maps to spring.bouncy (closest by dampingRatio) and the token row says 'decidir en la aprobacion'. No sixth spring token was created."
  - "No haptic.silent line exists in picks.txt, so no constant is marked as not vibrating and there is no conflict with the four chosen constants."
  - "No spacing or typography comments exist (the user replied only 'Hecho'; session comments: none), so space.* and type.* stay agent proposals."

requirements-completed: [RSRCH-01, RSRCH-02]

coverage:
  - id: D1
    description: "Section 7 of glass-motion.md holds the latest pick of each of the 26 required keys, equal to the last line of spike-glass/out/picks.txt, plus discarded alternatives, observed keys and the user's confirmation; no POR_DECIDIR anywhere"
    requirement: RSRCH-02
    verification:
      - kind: other
        ref: "plan 01-06 Task 1 verify command (rc 0) and a script comparing each key with the last picks.txt line"
        status: pass
    human_judgment: false
  - id: D2
    description: "Section 8 of glass-motion.md has one value per token (no ranges), motivo and fuente, with agent proposals labelled"
    requirement: RSRCH-02
    verification:
      - kind: other
        ref: "plan 01-06 Task 1 verify command: token rows >= 37, range check 0, four haptic constants present"
        status: pass
    human_judgment: false
  - id: D3
    description: "Spec 01 carries five Propuesto groups with 41 token rows equal to glass-motion.md section 8, and every other line is unchanged"
    requirement: RSRCH-02
    verification:
      - kind: other
        ref: "plan 01-06 Task 2 verify command (rc 0): integrity hash 778b36d4899c0ab0c94b7e3b7e9f4f29a046775726c4eca7a96f782ab92877e4, preserved-line loop, 5 group status lines, 41 tokens, no ranges"
        status: pass
    human_judgment: false
  - id: D4
    description: "Whether the proposed values are the ones the user wants to approve (per group, plan 01-07), including the items under 'Para la aprobacion'"
    requirement: RSRCH-02
    verification: []
    human_judgment: true
    rationale: "Approval is the user's decision (D-19); values are proposals until plan 01-07."

duration: 25min
completed: 2026-12-02
status: complete
---

# Phase 1 Plan 06: Tokens from the picks into research section 7/8 and spec 01 Summary

**The user's Z Fold 8 session picks are traced line by line to `picks.txt`, every token has one value with motivo and fuente in `glass-motion.md`, and spec 01 holds five "Propuesto (pendiente de aprobacion)" token groups (41 tokens) with every other line unchanged (integrity hash identical before and after).**

## Performance

- **Duration:** about 25 min (10:35 to 10:57 device time, adb read at the start)
- **Tasks:** 2 (both `type="auto"`, no checkpoints)
- **Files modified:** 2 (`.spec/research/glass-motion.md`, `.spec/01-design.md`)

## Accomplishments

- Copied the evidence: `spike-glass/out/picks.txt` (45 lines) and `spike-glass/out/picks-logcat.txt` (45 `SpikePick` lines plus the buffer header). The two sources agree line for line. Both are gitignored (`/out`).
- Section 7: every key has its latest pick, the other candidates the spike offered, earlier different taps, and the picks.txt timestamp (UTC). The user's "Confirmo" of 2026-12-02 is recorded in the section 7 intro and in the rows of the four confirmed keys.
- Section 8: one single value per token with units and decimal comma; springs written as `ζ 0,80 · rigidez 195,0 (iOS 0,45 s, bounce 0,20)`; haptic fallbacks from section 5.2.
- Spec 01: group blocks in 3.1, 5, 6 and 8 with their own status line, the three anchor bullets replaced, the two new 8 bullets (reduced motion D-09, press feedback D-15), the springs-per-moment table and the haptics table.

## User confirmation (2026-12-02, reply "Confirmo")

Final values of the four keys tapped several times (last tap, as shown in "Resumen de elecciones"): `haptic.check` = `KEYBOARD_TAP`, `haptic.ritualDecision` = `SEGMENT_TICK`, `radius.chip` = 8 dp, `glass.parity` = iguales (supports `glass.backend.default` = nativo, section 6.5). Session comments: none. No value was chosen or invented by the agent.

## Picks recorded (key, value, picks.txt timestamp of the last line, UTC 2026-12-02)

| Key | Value | Time |
|---|---|---|
| spring.rail | bouncy (ζ 0,70, k 157,9) | 16:40:42Z |
| spring.sheet | bouncy (ζ 0,70, k 157,9) | 16:40:54Z |
| spring.reflow | sutil-0.75 (ζ 0,75, k 246,7) | 16:41:07Z |
| spring.press | press-0.20 (ζ 0,90, k 987,0) | 16:41:36Z |
| spring.reduced | reducido-0.35 (ζ 1,00, k 322,3) | 16:42:07Z |
| press.scale | 0,96 | 16:41:35Z |
| press.brighten | +0,10 | 16:41:43Z |
| motion.overscroll | rubber (banda elástica) | 16:42:26Z |
| haptic.check | KEYBOARD_TAP (confirmed) | 16:43:32Z |
| haptic.swipeThreshold | GESTURE_THRESHOLD_ACTIVATE | 16:43:50Z |
| haptic.migrate | CONTEXT_CLICK | 16:43:58Z |
| haptic.ritualDecision | SEGMENT_TICK (confirmed) | 16:44:13Z |
| glass.blur.rail | 12 dp | 16:45:32Z |
| glass.blur.sheet | 28 dp | 16:45:44Z |
| glass.tint.dark | 0,72 | 16:45:57Z |
| glass.tint.light | 0,80 | 16:49:02Z |
| glass.rim.style | vertical | 16:46:06Z |
| glass.rim.top | 0,35 | 16:46:14Z |
| glass.rim.side | 0,10 | 16:46:18Z |
| glass.rim.width | 1 dp | 16:46:23Z |
| glass.noise | 0,00 | 16:46:26Z |
| glass.parity | iguales (confirmed) | 16:48:51Z |
| radius.chip | 8 dp (confirmed) | 16:46:54Z |
| radius.row | 12 dp | 16:47:06Z |
| radius.surface | 16 dp | 16:47:17Z |
| radius.sheet | 28 dp | 16:47:19Z |

Observed keys: `reduceMotion.systemScale` = 1,00 (read once, 16:40:25Z); `haptic.silent` has no line (nothing marked as not vibrating); `comentarios.espaciado` and `comentarios.tipografia`: none.

## Para la aprobación

Items the user should look at in plan 01-07, none of them resolved by the agent:

1. **`spring.reflow` equals no token.** The user picked ζ 0,75 · rigidez 246,7 (`sutil-0.75`) for row reflow. The plan maps it to `spring.bouncy` (ζ 0,70 · rigidez 157,9), the closest by dampingRatio, so the rows that reflow (marcar, migrar, entrada nueva, recarga externa, deshacer, swipe al soltar) get a spring the user did not pick for that moment. Decide: keep the mapping, add a token with ζ 0,75 · 246,7, or re-pick.
2. **`spring.snappy` has no moment.** Because sheets, rail and reflow all land on `spring.bouncy`, `spring.snappy` (agent proposal, Apple preset) is used by no row of the mapping. Keep it or drop it.
3. **"Bouncy" vs D-07.** D-07 asked for a subtle overshoot "like `.snappy`". The user picked the iOS `.bouncy` preset (ζ 0,70, rebase 4,6 %) for rail and sheets. Spec 01 section 8 and ADR-065 already say "bouncy", so the wording needs no clarification, but the overshoot is larger than D-07 described.
4. **`glass.blur.rail` 12 dp was never measured.** Measurements use 20/28 dp and 40/40 dp; the chosen 12 dp for the rail is outside them (section 6.5 says nothing about its cost).
5. **Frame budget.** Even native at default radii exceeds 8,33 ms on the inner screen (p90 8,8 ms, 11,8 % of frames over, section 6.5). 60 Hz was not measured and API 31/32 were not measured.
6. **`motion.overscroll` = banda elástica** means a custom `OverscrollEffect` in Phase 8 (section 4.5), with the glass kept outside the scrolling node.
7. **Reduce-motion detection (open question, added to research section 9).** `reduceMotion.systemScale` was read once (1,00) and never changed, so it is not confirmed that Samsung's "Quitar animaciones" writes `ANIMATOR_DURATION_SCALE` (RESEARCH A3).
8. **Spacing and typography have no user input.** The user left no comments; `space.*` and `type.*` (and `glass.tint.accent`, `radius.pill`, `motion.fade*`, `spring.smooth`, `spring.snappy`) are agent proposals.
9. **No haptic conflict.** No constant was marked as not vibrating, so nothing conflicts with the four chosen haptics. On API 31 to 33, `haptic.swipeThreshold` and `haptic.ritualDecision` both fall back to `CONTEXT_CLICK`, which is also `haptic.migrate`'s own constant.

## Task Commits

1. **Task 1: collect the picks, fill section 7 and 8 of the research document** - `4bf6f61` (docs)
2. **Task 2: write the five proposed token groups into spec 01** - `24899ff` (docs)

**Plan metadata:** committed after this SUMMARY (docs: complete plan)

## Files Created/Modified

- `.spec/research/glass-motion.md` - section 7 (picks), section 8 (one value per token), section 9 (open question A3), two sentences reworded so no `POR_DECIDIR` remains
- `.spec/01-design.md` - 3.1, 5, 6 and 8 token groups with status lines, mapping table, two 8 bullets, 13 date
- `spike-glass/out/picks.txt`, `spike-glass/out/picks-logcat.txt` - evidence copies (gitignored, removed in plan 01-07)

## Deviations from Plan

**1. [Rule 3 - Blocking] The mapping row for "Deshacer" breaks the integrity hash**
- **Found during:** Task 2 verify (hash printed 01ffaf2b... instead of 778b36d4...)
- **Issue:** the plan asks for a mapping row per moment "using its exact first-cell text", and the hash `awk` treats any line starting with `| Deshacer |` as the preserved last row of the section 8 table and prints it, so a second `| Deshacer |` row changes the hash. A diff of the two awk outputs showed that row and nothing else. Plan 01-07 uses the same hash.
- **Fix:** the first cell of that one mapping row is `Deshacer (la fila vuelve a su sitio)`. The other 11 rows use the exact text.
- **Files modified:** `.spec/01-design.md`
- **Verification:** hash prints 778b36d4899c0ab0c94b7e3b7e9f4f29a046775726c4eca7a96f782ab92877e4; Task 2 verify rc 0
- **Commit:** `24899ff`

**2. [Rule 2 - Missing critical] Open question for the unconfirmed reduce-motion setting**
- **Found during:** Task 1 (`reduceMotion.systemScale`)
- **Issue:** the plan asks to state whether the Samsung toggle changed the scale; the log only has one read of 1,00, so the assumption stays unconfirmed. CLAUDE.md rule 6 says missing information becomes an open question.
- **Fix:** one checkbox in research section 9 and item 7 above; nothing was assumed in the token values.
- **Files modified:** `.spec/research/glass-motion.md`
- **Commit:** `4bf6f61`

**Total deviations:** 2 (1 blocking, 1 missing critical). **Impact:** none on scope; token values are untouched by both.

## Issues Encountered

None beyond the deviations. The `reset`-line rule did not apply (picks.txt has no `reset` line). No package was installed.

## adb commands run by this executor (audit list)

- `adb get-state`
- `adb shell cat /sdcard/Android/data/dev.tonatiuham.dotmark.spike/files/picks.txt` (redirected into `spike-glass/out/picks.txt`)
- `adb logcat -d -v threadtime -T "12-02 10:35:54.000" -s SpikePick:I`
- `adb shell pm path dev.tonatiuham.dotmark.spike`

No `settings put`, no `logcat -c`, no unfiltered logcat.

## Known Stubs

None. No placeholders in either file; all token cells hold a concrete value. The `.planning` scan found no TODO or FIXME in the changed lines.

## Threat Flags

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

Plan 01-07 can present the five groups for approval, one by one. Spec 01 section 11 (research box), section 12 (first bullet) and section 13 Estado are untouched, as the plan requires. Start from the "Para la aprobacion" list above, especially items 1 and 2.

## Self-Check: PASSED

- `.spec/research/glass-motion.md`: `grep -c POR_DECIDIR` is 0; 37 or more token rows, 0 ranges, 19 "propuesta del agente".
- `.spec/01-design.md`: integrity hash 778b36d4899c0ab0c94b7e3b7e9f4f29a046775726c4eca7a96f782ab92877e4; 5 group status lines; 41 token rows; every value equal to glass-motion.md section 8 (script, 0 differences); `se aprobarán aparte` count 1.
- Commits `4bf6f61` and `24899ff` are on HEAD's history; `spike-glass/out/picks.txt` exists and is not empty.

---
*Phase: 01-glass-and-motion-research*
*Completed: 2026-12-02*
