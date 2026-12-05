---
phase: 04-outer-screen-app
plan: 02
subsystem: docs
tags: [spec, adr, undo, projections, tags, ritual, copy]
status: complete

requires:
  - phase: 03-repository
    provides: ADR-133..ADR-136 and the specs 03, 04 and 06 the new ADRs clarify
provides:
  - ADR-137..ADR-143 for the approved decisions D-06..D-10, Q8, D-13 and D-14
  - ADR-144..ADR-153, one per answer a, a2, b, c, d, e, f, g, h, i of the Task 2 questions
  - Wording in specs 02, 03, 04, 05, 06, 09 and 10 that states exactly those decisions
  - Three copy rows (Aplicar filtro, Guardar hora, Cerrar) in the 04-UI-SPEC.md Copywriting Contract
affects: [04-06, 04-08, 04-13, 04-15, 04-16, 04-17]

actuals:
  tokens: 4950
  tasks: 3
  commits: 2
plan_head_before: f5b2b154ee15eed6de52945e1610f98b029a3454
plan_head_after: 4b805e32d30ca54c40d6a12c08fbd1abdaabfa3d

tech-stack:
  added: []
  patterns:
    - "Every user decision is an ADR in .spec/decisions.md and is cited by number in the spec section it clarifies"

key-files:
  created: []
  modified:
    - .spec/decisions.md
    - .spec/02-architecture.md
    - .spec/03-markdown-format.md
    - .spec/04-file-sync.md
    - .spec/05-views.md
    - .spec/06-task-actions.md
    - .spec/09-tags.md
    - .spec/10-migration-ritual.md
    - .planning/phases/04-outer-screen-app/04-UI-SPEC.md

key-decisions:
  - 'ADR-144..ADR-153 record the user answer "recommended" (option A for every question)'

requirements-completed: []

duration: 25min
completed: 2026-12-05
---

# Phase 4 Plan 02: Spec-first gate Summary

**Seventeen ADRs (ADR-137..ADR-153) record the approved decisions D-06..D-14 and the user's ten answers on hierarchy, tag filtering, dates, read-only files, ritual undo, card children, tag order, UNKNOWN tasks and three button labels, each cited in the spec section it clarifies.**

## Performance

- **Duration:** about 25 min of active work across the two segments (Task 1, then the resume after the user's answer)
- **Started:** 2026-12-05T11:09:12-06:00 (Task 1 commit)
- **Completed:** 2026-12-05T17:39Z
- **Tasks:** 3 (Task 2 is the decision checkpoint and writes no file)
- **Files modified:** 9

## Accomplishments

- Task 1: ADR-137..ADR-143 and the wording in specs 02, 03, 04 and 06. OQ7 and OQ8 left 04 §8; OQ9, OQ10 and the child-of-changed-parent question stay open; the undo promise after a format fix left 03 §3.9.
- Task 2: the user answered "recommended", which is option A for every letter.
- Task 3: ADR-144..ADR-153 and the matching rules in specs 05, 09, 10, 06 and 04 and in the UI-SPEC copy table.

## Letter to ADR map (T-04-04)

| Letter | Topic | ADR | Where it is written |
|--------|-------|-----|---------------------|
| a | Hierarchy in the four lists: ancestors as context rows, only qualifying child tasks, child notes always | ADR-144 | 05 §3.1, §3.5, §6 |
| a2 | Recent-done block counts first-level `[x]` tasks, each with its done children | ADR-145 | 05 §3.1 |
| b | Tag filter and group-by-tag evaluate effective tags; a matching child brings its parent as context | ADR-146 | 09 §3.3, §3.4 |
| c | Original date is the heading text without `## `, plus ` · AAAA` only when the year is not the current one | ADR-147 | 05 §3.1, §3.5, §6 |
| d | Non-UTF-8 file: permanent banner, empty list, every write control disabled | ADR-148 | 04 §3.3 |
| e | Undo notice in the ritual after migrate, cancel and done; undo returns the task to the queue | ADR-149 | 06 §3.6, 10 §3 |
| f | MigrationCard shows all child entries, each in its own state style, read-only | ADR-150 | 10 §3 |
| g | Tag list and group sections alphabetical by uppercase name (`Locale.ROOT`), "sin tag" last | ADR-151 | 09 §3.3, §3.4 |
| h | First-level UNKNOWN tasks dated before today enter the ritual queue | ADR-152 | 10 §3, §7 |
| i | "Aplicar filtro", "Guardar hora", "Cerrar" | ADR-153 | 04-UI-SPEC.md Copywriting Contract |

## Task Commits

1. **Task 1: Record the approved decisions D-06..D-10, Q8, Q9, D-13 and D-14 in .spec** - `d978544` (docs)
2. **Task 2: Ask the user the nine questions** - decision checkpoint; the answer "recommended" is recorded in Task 3's commit
3. **Task 3: Record the Task 2 answers as ADRs and in the specs they clarify** - `4b805e3` (docs)

**Plan metadata:** the commit that adds this SUMMARY, STATE.md and ROADMAP.md (docs: complete plan)

The measured range `plan_head_before..HEAD` holds 28 commits because plans 04-01, 04-03, 04-04, 04-05 and 04-22 committed in between; only the two commits above belong to this plan.

## Files Created/Modified

- `.spec/decisions.md` - ADR-137..ADR-153
- `.spec/02-architecture.md`, `.spec/03-markdown-format.md` - Task 1 wording (undo stack, no undo after a format fix)
- `.spec/04-file-sync.md` - §3.1 picker rule, §3.3 read-only rule, §3.5 "Ver qué pasó" rule, OQ7 and OQ8 removed from §8
- `.spec/05-views.md` - hierarchy, recent-done count, date format and two §6 rows
- `.spec/06-task-actions.md` - swipe rules, undo scope, stack, lifetime and the ritual undo line
- `.spec/09-tags.md` - effective-tag evaluation and tag order (the filter steps were renumbered 1..6)
- `.spec/10-migration-ritual.md` - UNKNOWN in the queue, card children, ritual undo
- `.planning/phases/04-outer-screen-app/04-UI-SPEC.md` - three copy rows

## Decisions Made

All decisions are the user's; the SUMMARY adds none. ADR-144..ADR-153 give each answer a number, the option chosen, the options not chosen and the source "respuesta del usuario, fase 4 del roadmap".

## Deviations from Plan

### Judgment calls

**1. `requirements-completed` left empty**
- **Why:** this plan only records decisions. ACT-02, ACT-03, ACT-05, ARCH-02, SET-02, STATE-01, ACT-04, VIEW-02, VIEW-03, TAG-02, TAG-03 and RIT-01 are built by sibling plans (04-06, 04-08, 04-13, 04-15, 04-16, 04-17 and others). `requirements.ready-ids` reported 11 of them ready, but SET-02 and the others are declared by many later plans, so checking them would mark unbuilt behavior complete. None was checked in REQUIREMENTS.md; 04-05 made the same choice.
- **Impact:** none on the specs; the later plans settle the checkboxes.

**2. Interpretation of "los hijos aparecen siempre bajo su padre" (05 §3.1)**
- ADR-144 states that a child shown is always placed under its parent (and brought with its ancestors), while only the child tasks that qualify for the list are shown. 05 §7 keeps its wording "Los hijos aparecen siempre bajo su padre, aunque el padre tenga otro estado", which stays true as a statement about placement. No other spec contradicts the answer, so nothing was stopped.

**Total deviations:** 0 auto-fixed; 2 judgment calls above.

## Issues Encountered

None.

## Notes for downstream plans

- 04-16 (ritual screen): the specs say the ritual returns to Pendientes with a closing message when the queue empties (10 §3, step 7). They do not say whether the undo notice for the last decision still shows after that return. The undo stack lives in the ViewModels layer (ADR-141), so it survives the screen change, but the notice placement is not specified. 04-16 should ask before choosing, per CLAUDE.md rule 4.
- 04-06 and 04-08: ADR-144 and ADR-146 use the same context-row rule; implement it once.

## Known Stubs

None. This plan changes specs only.

## Threat Flags

None. No code, endpoint or file access was added.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- The projection, tag and ritual plans (04-06, 04-08, 04-16) can encode ADR-144..ADR-152; the copy plans can use ADR-153.
- The spec Estado lines were not changed here; plan 04-20 does that.

## Self-Check: PASSED

- `.spec/decisions.md` has 153 ADR headings; ADR-137..ADR-153 present.
- Commits `d978544` and `4b805e3` are ancestors of HEAD.
- Verify gates: ADR-1[4-9][0-9] headings 14 (needs 8), 05, 09 and 10 cite ADR-144..ADR-153, OQ7 and OQ8 count 0, OQ9 and OQ10 count 2.

---
*Phase: 04-outer-screen-app*
*Completed: 2026-12-05*
