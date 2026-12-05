---
phase: 04-outer-screen-app
plan: 20
subsystem: docs
tags: [spec, adr, spec-drift, glossary, tags, notes, ritual, widget]
status: complete

requires:
  - phase: 04-outer-screen-app
    provides: plan 04-02 (ADR-137..ADR-153, the last free ADR number was 154)
provides:
  - Six stale `.spec/` texts corrected so they match ADR-041, ADR-061, ADR-085, ADR-090, ADR-093 and ADR-123
  - ADR-154 recording the D-12 approval
  - PROJECT.md "Pending Spec Corrections" table replaced by a one-line status
affects: [04-06, 04-08, 04-16]

actuals:
  tokens: 2900
  tasks: 2
  commits: 2
plan_head_before: 8af8f524e515179583d48c9cf9adbdec4fe002d0
plan_head_after: ab365d56826d529e83956f6e9ca8fad9f8ccedf5

tech-stack:
  added: []
  patterns:
    - "A spec correction is approved by the user, recorded as an ADR, and then applied line by line citing the ADR"

key-files:
  created: []
  modified:
    - .spec/glossary.md
    - .spec/09-tags.md
    - .spec/00-overview.md
    - .spec/08-notes.md
    - .spec/decisions.md
    - .planning/PROJECT.md

key-decisions:
  - 'ADR-154 records the six D-12 corrections (spec text only, no behavior change)'

requirements-completed: []

duration: 1min
completed: 2026-12-05
---

# Phase 4 Plan 20: Spec drift corrections (D-12) Summary

**Six stale texts in the glossary and specs 09, 00 and 08 now say what ADR-041, ADR-061, ADR-085, ADR-090, ADR-093 and ADR-123 already decided, the approval is ADR-154, and the PROJECT.md pending table is replaced by "None pending".**

## Performance

- **Duration:** about 1 min of active work
- **Started:** 2026-12-05T17:41:17Z
- **Completed:** 2026-12-05T17:42Z
- **Tasks:** 2
- **Files modified:** 6

## Accomplishments

- Task 1: four glossary rows (Migrar, Ritual de migración, Widget, Copia de migración), 09 §3.1 third bullet and §6 last row, 00 §3 item 3 and 08 §2 "No incluye" bullet now cite their governing ADR. Diff per file (numstat, added = deleted): glossary 4, 09-tags 2, 00-overview 2, 08-notes 2, all inside the plan's bound.
- Task 2: ADR-154 "Corrección de seis textos desfasados en `.spec/` (D-12)" added with Decisión, Descartadas and Motivo; the six rows and the table header under "Pending Spec Corrections" in PROJECT.md became the line "None pending: the six corrections were applied in Phase 4 (ADR-154)."; the footer reads "2026-12-05 after Phase 4 plan 20".

## Task Commits

1. **Task 1: Correct the six stale texts in the glossary and specs 09, 00 and 08** - `ce09ca5` (docs)
2. **Task 2: Record the D-12 approval and clear the PROJECT.md table** - `ab365d5` (docs)

**Plan metadata:** the commit that adds this SUMMARY, STATE.md and ROADMAP.md (docs: complete plan)

## Files Created/Modified

- `.spec/glossary.md` - rows Migrar, Ritual de migración, Widget and Copia de migración
- `.spec/09-tags.md` - §3.1 third bullet and §6 last row (effective tags are the union, ADR-085)
- `.spec/00-overview.md` - §3 item 3 (each day's notes next to that day's visible tasks, ADR-090) and the date line
- `.spec/08-notes.md` - §2 "No incluye" bullet about notes in Pendientes (ADR-090) and the date line
- `.spec/decisions.md` - ADR-154
- `.planning/PROJECT.md` - pending corrections table replaced, footer updated

## Decisions Made

ADR-154 records the user's D-12 approval. The SUMMARY adds no decision of its own.

## Deviations from Plan

### Judgment calls

**1. Date lines: only two of the four files needed the change**
- `.spec/09-tags.md` already read "Última actualización: 2026-12-05" (plan 04-02 set it) and `.spec/glossary.md` has no "Última actualización" line. Neither was touched for this; `00-overview.md` and `08-notes.md` moved from 2026-12-01 to 2026-12-05. Inventing a date line in the glossary would add a line the plan did not approve. The numstat counts (4, 2, 2, 2) are below the plan's maxima (5, 3, 2, 2).

**2. The 08 §2 bullet sits under "No incluye"**
- The bullet about notes in Pendientes is in the "No incluye" list of 08 §2 (it names what the notes screen does not do, pointing to 05). The corrected sentence stays in that list with the plan's exact wording.

**3. `requirements-completed` left empty**
- **Why:** this plan only fixes spec wording. TAG-01, VIEW-01, NOTE-01 and RIT-01 are delivered by the projection, tag, notes and ritual plans (04-06, 04-08, 04-16 and others). None was marked in REQUIREMENTS.md; 04-02 and 04-05 made the same choice.

**4. Estado lines of the specs not changed**
- The 04-02 SUMMARY says "plan 04-20 does that" about the spec Estado lines, but this plan's task text lists only the six corrections and dates. Nothing was changed beyond the plan (CLAUDE.md rule 6). The Estado lines (Aprobado -> Implementado) belong to the plans that implement each spec.

**Total deviations:** 0 auto-fixed; 4 judgment calls above.

## Issues Encountered

None.

## Known Stubs

None. This plan changes specs and planning text only.

## Threat Flags

None. No code, endpoint or file access was added. T-04-37 (tampering with `.spec`) mitigated: the per-file numstat shows only the corrected lines changed, each with equal added and deleted counts.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Plans 04-06 and 04-08 now read 09 §3.1 and §6, 00 §3 and 08 §2 without contradiction with ADR-085 and ADR-090.
- `.planning/PROJECT.md` "Pending Spec Corrections" has no open item.

## Self-Check: PASSED

- Commits `ce09ca5` and `ab365d5` are ancestors of HEAD.
- Task 1 verify gate exits 0; task 2 verify gate exits 0; `ADR-061 and` count in PROJECT.md is 0.
- `.spec/decisions.md` contains the heading "ADR-154 — Corrección de seis textos desfasados en `.spec/` (D-12)".

---
*Phase: 04-outer-screen-app*
*Completed: 2026-12-05*
