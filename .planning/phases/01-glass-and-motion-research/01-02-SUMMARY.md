---
phase: 01-glass-and-motion-research
plan: 02
subsystem: research-docs
tags: [liquid-glass, haze, renderEffect, springs, haptics, tokens, spec]

requires:
  - phase: 01-glass-and-motion-research
    provides: "plan 01-01 measurement path (arms table and 15-column summarize.py header)"
provides:
  - ".spec/research/glass-motion.md (Spanish, Estado Borrador) with the desk research and the empty tables later plans fill"
  - "Section 8 token tables for the five approval groups with one starting value or POR_DECIDIR/POR_MEDIR marker each"
  - "Section 6.3 measurement table whose header matches summarize.py HEADER byte for byte"
  - "Section 7 session table with the 30 keys the spike logs in plan 01-03"
affects: [01-03, 01-04, 01-05, 01-06, 01-07]

actuals:
  tokens: 9543
  tasks: 2
  commits: 2

plan_head_before: 7987ef33ea3584ab0905434b3dd4023a519f4011
plan_head_after: b2db80bc4564109652826671c6f798609b1f6d2d

tech-stack:
  added: []
  patterns:
    - "Pending data is always an explicit marker: POR_MEDIR (device) or POR_DECIDIR (user pick), never an invented number"
    - "External figures (Haze Pixel 6 benchmark) are labelled 'referencia externa, no medida en el Z Fold'"

key-files:
  created:
    - .spec/research/glass-motion.md
  modified: []

key-decisions:
  - "Spring conversion shown with mass 1: stiffness = (2pi/duration)^2, dampingRatio = 1 - bounce; worked check 157,9 and 17,6 matches Apple's Spring page"
  - "Refraction is documented with its AGSL RuntimeShader cost and gets no token (D-13)"
  - "spring.bouncy starts at zeta 0,80 / stiffness 195,0 with candidates 0,70 to 0,85; if the user lands on 0,85 the springs ADR must clarify that 'bouncy' in spec 01 section 8 means that value"

patterns-established:
  - "glass-motion.md section order 1 to 10 is the contract the later plans fill by replacing markers"

requirements-completed: [RSRCH-01]

coverage:
  - id: D1
    description: "glass-motion.md exists in Spanish with all ten H2 sections, Liquid Glass and frosted-glass research, and the 6.3 table header equal to summarize.py HEADER"
    requirement: RSRCH-01
    verification:
      - kind: other
        ref: "heading loop plus grep -cE '^\\| (exterior|interior) \\| ...' >= 10 over .spec/research/glass-motion.md"
        status: pass
      - kind: other
        ref: "python3 -I: header line of 6.3 == summarize.HEADER"
        status: pass
    human_judgment: true
    rationale: "Factual accuracy of the desk research against Apple and Haze sources is not asserted by any test; the user reviews it when approving the token groups"
  - id: D2
    description: "Motion (spring conversion and overshoot table, overscroll, reduce motion, press feedback) and haptics (constants per API, API 31 to 33 fallbacks, candidates per ADR-069 moment)"
    requirement: RSRCH-01
    verification:
      - kind: other
        ref: "grep 157,9 / 17,6 / 4,6 % / GESTURE_THRESHOLD_ACTIVATE / ANIMATOR_DURATION_SCALE in glass-motion.md"
        status: pass
      - kind: other
        ref: "python3: exp(-z*pi/sqrt(1-z^2)) and (2*pi/d)^2 reproduce every rigidez and rebase in the 4.2 table"
        status: pass
    human_judgment: false
  - id: D3
    description: "Section 8 lists all 41 tokens of the five approval groups with starting value or marker, motivo and fuente; no lens or refraction token"
    requirement: RSRCH-01
    verification:
      - kind: other
        ref: "token-name loop over 41 backticked names; grep -ciE 'glass\\.(lens|refrac)' prints 0"
        status: pass
    human_judgment: true
    rationale: "Starting values are agent proposals; the user approves them per group in plan 01-06 (D-19)"

duration: 9min
completed: 2026-12-02
status: complete
---

# Phase 1 Plan 02: Glass and Motion Research Document Summary

**`.spec/research/glass-motion.md` in Spanish: Liquid Glass behavior, Haze 1.7.2 vs native `RenderEffect`, iOS spring to Compose conversion with the 157,9 / 17,6 check, haptic constants with API 31 to 33 fallbacks, and the 41-token tables with POR_MEDIR / POR_DECIDIR markers for everything that needs the device or the user.**

## Performance

- **Duration:** about 9 min
- **Tasks:** 2
- **Files:** 1 created (399 lines)
- **Commits:** 2 task commits

## Accomplishments

- Document with the ten contract H2 sections and `### 6.1` to `### 6.5`; Estado Borrador, dated 2026-12-02.
- Section 2 explains lens, specular rim, morphing, background adaptation, touch, variants, tint and containers, each with the Apple quote and a "Decisión en dotmark" line; refraction documented only with its `RuntimeShader` cost, no token (D-13).
- Section 3 covers why `Modifier.blur` is not a backdrop, the native `GraphicsLayer` recipe and caveats, Haze 1.7.2 and why not 2.x, the two Haze statements on API 31/32 quoted and marked "no medido", and the WCAG contrast method with the legibility conclusions (D-14). Haze's Pixel 6 numbers appear only as "referencia externa".
- Section 4: Apple presets, conversion with the worked check (157,9 and 17,6), a 10-row table of ζ, rigidez and rebase (each recomputed with python), "bouncy" vs ADR-065 note, overscroll trade-offs, reduce motion via `ANIMATOR_DURATION_SCALE`, fades and press feedback.
- Section 5: `HapticFeedbackConstants` with API level and value, the API 31 to 33 fallback table, Compose `HapticFeedbackType` availability, and four ADR-069 moments with a principal candidate and alternates.
- Sections 6 and 7: device, method, 10-row measurement table (header identical to `summarize.py`) and the 30-key session table, every pending cell a marker.
- Section 8: five token tables (11 glass, 11 spacing and radii, 5 type, 10 springs and motion, 4 haptics).

## Task Commits

1. **Task 1: Skeleton, method, Liquid Glass and frosted glass** - `6c28502` (docs)
2. **Task 2: Motion, haptics and token tables** - `b2db80b` (docs)

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 2 - Missing critical] Empty cells in the session and haptics tables**
- **Found during:** Task 2 final review against the truth "never an empty cell"
- **Issue:** the first draft of the section 7 table left "Alternativas descartadas" and some "Notas" cells blank, and the haptics reference table had blank "Notas" cells.
- **Fix:** pending cells hold `POR_DECIDIR`, empty notes read "Sin notas todavía." and reference-only notes read an em dash.
- **Files modified:** `.spec/research/glass-motion.md`
- **Commit:** `b2db80b` (same commit as the rest of Task 2, applied before committing)

**Total deviations:** 1 auto-fixed (1 missing critical). **Impact:** none on scope.

## Decisions and Judgment Calls

- Starting values beyond RESEARCH: `radius.chip` candidates 8 and 12, `radius.row` 8/12/16, `radius.surface` 16/20/24, `radius.sheet` 24/28, `spring.bouncy` start at ζ 0,80, `spring.press` start at 987,0, `spring.reduced` start at 438,6, `press.scale` start 0,96. These are marked `POR_DECIDIR — punto de partida ...` and are the user's to pick (D-16).
- `glass.noise` has no starting point on purpose: D-12 says the user decides by comparing off, 0,05 and 0,15.
- Type tokens carry `POR_MEDIR — confirmar con la tipografía de material3 1.4.0 impresa por el spike` as the plan requires, because the M3 baseline values are from memory (RESEARCH A6).

## Issues Encountered

None.

## Known Stubs

None in the code sense. The `POR_MEDIR` and `POR_DECIDIR` markers are the designed placeholders that plans 01-04, 01-05 and 01-06 replace; they are not defects.

## Threat Flags

None. No code, dependency or runtime surface was added; `app/` and `spike-glass/` are untouched.

## Next Phase Readiness

Plan 01-03 can log the 30 session keys of section 7 from the spike. Plans 01-04 and 01-05 replace `POR_MEDIR` in sections 6.1, 6.3 to 6.5 and the `glass.backend.default` token, which needs the Z Fold 8 wide connected over adb. Plan 01-06 turns the section 8 tables into spec 01 text and runs the per-group approvals.

## Self-Check: PASSED

- `.spec/research/glass-motion.md` exists (399 lines).
- Commits `6c28502` and `b2db80b` are ancestors of HEAD.
- All ten H2 headings, 10 measurement rows, all 41 token names and all 30 session keys present; `glass.(lens|refrac)` count 0; 6.3 header equals `summarize.py` `HEADER`.
