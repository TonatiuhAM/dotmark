---
phase: 01-glass-and-motion-research
verified: 2026-12-02T18:00:00Z
status: human_needed
score: 7/8 must-haves verified
covered_files:
  - .planning/phases/01-glass-and-motion-research/01-01-PLAN.md
  - .planning/phases/01-glass-and-motion-research/01-01-SUMMARY.md
  - .planning/phases/01-glass-and-motion-research/01-02-PLAN.md
  - .planning/phases/01-glass-and-motion-research/01-02-SUMMARY.md
  - .planning/phases/01-glass-and-motion-research/01-03-PLAN.md
  - .planning/phases/01-glass-and-motion-research/01-03-SUMMARY.md
  - .planning/phases/01-glass-and-motion-research/01-04-PLAN.md
  - .planning/phases/01-glass-and-motion-research/01-04-SUMMARY.md
  - .planning/phases/01-glass-and-motion-research/01-05-PLAN.md
  - .planning/phases/01-glass-and-motion-research/01-05-SUMMARY.md
  - .planning/phases/01-glass-and-motion-research/01-06-PLAN.md
  - .planning/phases/01-glass-and-motion-research/01-06-SUMMARY.md
  - .planning/phases/01-glass-and-motion-research/01-07-PLAN.md
  - .planning/phases/01-glass-and-motion-research/01-07-SUMMARY.md
  - .spec/01-design.md
  - .spec/02-architecture.md
  - .spec/README.md
  - .spec/decisions.md
  - .spec/research/glass-motion.md
covered_digest: "v4:sha256:44a2913feaf368257e89ac719f369dd52e2a38d7854187fb9715c355d9d6fbe0"
behavior_unverified: 0
overrides_applied: 0
human_verification:
  - test: "Confirm the throwaway spike app is no longer installed on the Z Fold 8 (run `adb shell pm path dev.tonatiuham.dotmark.spike`, or look for 'dotmark spike' in the app list), and uninstall it if present (`adb uninstall dev.tonatiuham.dotmark.spike`)."
    expected: "`pm path` prints nothing; the app 'dotmark spike' is absent."
    why_human: "No phone was connected during verification (`adb devices` lists nothing) and plan 01-07 SUMMARY records that the uninstall was not done. Device state cannot be checked from the repo."
---

# Phase 1: Glass and Motion Research Verification Report

**Phase Goal:** The look-and-feel decisions of the app rest on documented, user-approved research instead of guesses: how Liquid Glass behaves, how to reproduce frosted glass in Compose on both Z Fold screens, which springs and haptics to use, and the resulting spacing, radius, type, opacity and spring tokens.
**Verified:** 2026-12-02
**Status:** human_needed
**Re-verification:** No, initial verification

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
|---|-------|--------|----------|
| 1 | SC1: `.spec/research/glass-motion.md` exists and covers the four research areas of 01 §8.1 (Liquid Glass; frosted glass Haze vs `RenderEffect` with perf on both screens, radii, tint, noise, borders, scrolling lists; motion with iOS spring to `spring(dampingRatio, stiffness)`, overscroll, durations; haptics per ADR-069 moment with per-API alternatives) | ✓ VERIFIED | File is 495 lines. §2 (2.1-2.8) covers lens/refraction, specular, morphing, background adaptation, touch. §3 covers Haze 1.7.2 vs native `RenderEffect`, API 31/32, draw order, legibility, sweeps. §4 has the conversion (stiffness = (2π/duration)², ζ = 1 − bounce, check 157,9 / 17,6), a candidate table with overshoot, overscroll (§4.5), reduced motion, durations (§4.7). §5 lists the constants, the API 31-33 fallbacks (§5.2) and candidates per ADR-069 moment (§5.4). §6 has 10 measured rows (exterior and interior, 3 runs per arm) plus per-run detail and conclusions. §7 holds the user's picks and §8 the tokens. |
| 2 | SC2: Resulting spacing, radii, type scale, opacities and spring tokens are written into spec 01 (§3.1, §5, §6, §8) as concrete values | ✓ VERIFIED | `.spec/01-design.md` has the five token tables: glass §3.1 (L32-44), type §5 (L103-109), spacing and radii §6 (L120-132), springs and motion §8 (L185-196), haptics §8 (L219-224). Each token has one value, a reason and a source. Values match `glass-motion.md` §8.1-8.5 row by row. No `POR_MEDIR` or `POR_DECIDIR` marker remains in either file. |
| 3 | SC3: User reviewed and approved the tokens, and spec 01 Estado and date reflect it | ✓ VERIFIED | Each of the five groups reads `Estado del grupo: Aprobado (ADR-10x, 2026-12-02)`. ADR-103 to ADR-107 exist in `.spec/decisions.md` L390-415 under a heading recording the user's verdict «aprobar todo» (2026-12-02). §13 reads `Aprobado (...ADR-103 a ADR-107)`, updated 2026-12-02. The §11 box is ticked and §12 reads "Ninguna por ahora." The approval itself is a conversational event; the record of it in the ADRs is internally consistent but cannot be independently re-observed. |
| 4 | RSRCH-02 / SC3: No glass, spacing, typography, spring or haptic value is fixed in code | ✓ VERIFIED | `git diff 3abccd1 HEAD -- app settings.gradle.kts gradle` is empty. `grep -riE "haze\|blur\|spring(\|HapticFeedback\|dampingRatio\|glass"` over `app/` Kotlin, KTS and XML finds nothing. |
| 5 | Plan 01-07: one ADR per group, numbered after the highest existing (102), decisions.md lines 1-384 unchanged | ✓ VERIFIED | ADR-103..107 appended. `git diff 3abccd1 HEAD -- .spec/decisions.md` shows 0 removed lines; the baseline file has 384 lines. |
| 6 | Plan 01-06: spec 01 changes confined to §3.1, §5, §6, §8 (after the "Deshacer" row) and the bookkeeping lines (§11 box, §12, §13) | ✓ VERIFIED | Diff against baseline removes only: three "saldrán de la investigación" pointer lines, the §11 box, the §12 bullet and the §13 Estado and date. The other §1-§4, §7, §8 table and §9-§10 lines are unchanged. |
| 7 | Plan 01-07 / D-05: the spike is gone and the build files are back to their pre-phase state | ✓ VERIFIED | `spike-glass/` does not exist. `settings.gradle.kts` and `gradle/libs.versions.toml` have no diff versus the baseline commit `3abccd1`. The spike's history is intact (commits ba0c62c..9f650c0). `app/` is unchanged. |
| 8 | Plan 01-07: the spike app is uninstalled from the phone | ? UNCERTAIN | 01-07-SUMMARY states the uninstall was not done (no device connected). `adb devices` is empty now. Routed to human verification. |

**Score:** 7/8 truths verified (0 present, behavior-unverified)

### Required Artifacts

| Artifact | Expected | Status | Details |
|----------|----------|--------|---------|
| `.spec/research/glass-motion.md` | Research doc, sections 1-10, Estado Aprobado | ✓ VERIFIED | 495 lines, H2 sections 1-10, `Estado: Aprobado`, 2026-12-02. Substantive, with a data table and no stub text. |
| `.spec/01-design.md` | Five approved token groups | ✓ VERIFIED | See truths 2, 3 and 6. |
| `.spec/decisions.md` | ADR-103..107 | ✓ VERIFIED | See truth 5. |
| `.spec/README.md` | Index lists the research doc, nothing pending | ✓ VERIFIED | Row at L42; "Nada pendiente por ahora" at L56. |
| `.spec/roadmap.md` | Fase 0 done-when ("research written and tokens approved") | ✓ VERIFIED (content) | The done-when condition is met by the files above. |

### Key Link Verification

| From | To | Via | Status | Details |
|------|----|-----|--------|---------|
| spec 01 token tables | `glass-motion.md` §6-§8 | "[research](research/glass-motion.md) §x" source cells | ✓ WIRED | Every token row cites a research section; the cited sections exist (§2.2, §2.7, §3.6, §4.2-4.8, §5.1, §5.4, §6.5, §7, §8.x). |
| spec 01 token rows | ADR-103..107 | `Estado del grupo` lines | ✓ WIRED | Each group line cites its ADR, and each ADR describes the same values as its table. |
| README index | research doc | table row | ✓ WIRED | |

### Data-Flow Trace (Level 4)

Not applicable: the phase produces documentation only. No code artifact renders dynamic data.

### Behavioral Spot-Checks

Step 7b: SKIPPED (no runnable entry points; the only code, `spike-glass/`, was deliberately deleted).

Arithmetic spot check of the research document: stiffness for 0,5 s = (2π/0,5)² = 157,9 and damping 4π·0,7/0,5 = 17,6, which match the Apple example quoted in §4.2. Overshoot of ζ 0,70 = exp(−0,7π/√0,51) ≈ 4,6 %, which matches the table.

### Probe Execution

Step 7c: SKIPPED. No probes are declared and none exist.

### Requirements Coverage

| Requirement | Source Plans | Description | Status | Evidence |
|-------------|-------------|-------------|--------|----------|
| RSRCH-01 | 01-01, 01-02, 01-03, 01-04, 01-05, 01-06 | Research written in `glass-motion.md` covering Liquid Glass, frosted glass in Compose on both screens, springs and haptics | ✓ SATISFIED | Truth 1. `REQUIREMENTS.md` marks it `[x]`, Complete. |
| RSRCH-02 | 01-01 (guard), 01-03, 01-06, 01-07 | Tokens in spec 01 (§3.1, §5, §6, §8), approved by the user, none fixed in code before approval | ✓ SATISFIED | Truths 2, 3, 4, 5. `REQUIREMENTS.md` marks it `[x]`, Complete. |

Every ID in the PLAN frontmatter (RSRCH-01 and RSRCH-02) is present in `REQUIREMENTS.md`, and the traceability table maps both to Phase 1. No orphaned requirements.

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
|------|------|---------|----------|--------|
| `.spec/research/glass-motion.md` | 16 | "El *spike* se borra tras aprobar los tokens" (future tense) and §3.2 "no es un candidato de producción" | Info | The spike is already deleted, so the tense is stale. Cosmetic. |
| `.spec/02-architecture.md` | 117 | Open question added to an Aprobado spec, and the date bumped | Info | Outside the plan's token scope, but added as an open question per CLAUDE.md rule 6 (not as a requirement), and `app/` was untouched. See notes. |

No `TBD`, `FIXME` or `XXX` markers in the changed files. The "TODO" hits from the grep are false positives from "Todoist" and "Todos".

### Human Verification Required

#### 1. Spike app removed from the Z Fold 8

**Test:** With the phone connected, run `adb shell pm path dev.tonatiuham.dotmark.spike`, or look for "dotmark spike" in the app list. If it is there, run `adb uninstall dev.tonatiuham.dotmark.spike`.
**Expected:** `pm path` prints nothing and the app is absent.
**Why human:** No device was reachable during verification, and the 01-07 SUMMARY says the uninstall was not done. This is device state the repo cannot show. It does not affect the research or the tokens.

### Gaps Summary

There are no goal-blocking gaps. All three ROADMAP success criteria hold in the repository:

- The research document is substantive and covers all four areas of §8.1.
- The five token groups sit in spec 01 with one value each and are marked approved by ADR-103 to ADR-107.
- Nothing in `app/` fixes a glass, spacing, type, spring or haptic value.

The throwaway spike is gone as intended, and its build-file edits are fully reverted.

Notes for the developer:

1. **Spike still on the phone.** This is the only unverified plan truth. The cleanup is trivial but unconfirmed.
2. **Measured numbers cannot be re-derived.** The raw `out/` captures and `picks.txt` were deleted with the spike, as D-05 asks. The §6 and §7 figures rest on the document and on the user's «Confirmo» confirmation (2026-12-02). The document discloses its limits: the 12 dp rail radius was not measured, API 31/32 and 60 Hz were not measured, and even the native backend exceeds the 8,33 ms 120 Hz budget on the inner screen (p90 8,8 ms).
3. **Spec 02 touched.** `02-architecture.md` §10 gained an open question about R8 `packageScope` in the app's `release` build, with the date moved to 2026-12-02. It is not a goal item. It is an open question that blocks the first `release` build, and the developer should answer it before then.
4. **Open research questions (§9).** Whether the Samsung "Quitar animaciones" switch writes `ANIMATOR_DURATION_SCALE` is unconfirmed. This is recorded as an open question and does not block the phase.
5. **Code review skipped.** No net source change remains, so none was needed.

---

_Verified: 2026-12-02_
_Verifier: Claude (gsd-verifier)_
