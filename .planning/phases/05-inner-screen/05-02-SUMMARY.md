---
phase: 05-inner-screen
plan: 02
subsystem: specs
tags: [spec-first, adr, foldable-layout, left-handed, navpane]

requires:
  - phase: 05-inner-screen
    provides: CONTEXT decisions D-01..D-16 and the resolved UI-SPEC questions Q1..Q12 (approved 2026-12-06)
provides:
  - ADR-181 to ADR-207 in .spec/decisions.md (D-01..D-16, Q2..Q12 answers, planning readings)
  - Phase 5 behavior wording in specs 14, 10, 09 and 01, each statement citing its ADR
affects: [05-inner-screen code plans, 05-10 spec close-out]

plan_head_before: 92757e3b77632045bae7886cb198f675e8d2b53d
plan_head_after: 5f92a5ec13d771244a974e8dbfc21c33cb6f7140
actuals:
  tokens: 8000
  tasks: 3
  commits: 3

tech-stack:
  added: []
  patterns: [every spec statement of a decision cites the ADR that records it]

key-files:
  created: []
  modified:
    - .spec/decisions.md
    - .spec/14-foldable-layout.md
    - .spec/10-migration-ritual.md
    - .spec/09-tags.md
    - .spec/01-design.md

key-decisions:
  - "ADR-195: two panes when window width and height are both >= 600 dp via WindowManager, amending D-15 and ADR-003 (Q1 = B)"
  - "ADR-207 records the planning readings of D-04, D-13, D-16 and Q7, pending user confirmation"

requirements-completed: [LAY-04, LAY-05, LAY-06]

coverage:
  - id: D1
    description: "ADR-181 to ADR-207 recorded in .spec/decisions.md, append only"
    requirement: "LAY-04"
    verification:
      - kind: other
        ref: "grep -c '^### ADR-' .spec/decisions.md == 207; ADR-207 once; ADR-195 states 600 dp"
        status: pass
    human_judgment: false
  - id: D2
    description: "Specs 14, 10, 09 and 01 carry the Phase 5 wording with ADR references; no criterion ticked, no Estado changed"
    requirement: "LAY-06"
    verification:
      - kind: other
        ref: "grep for ADR-195, ADR-188, ADR-194, ADR-190, ADR-185, ADR-199 and NavPane; git diff shows no added ticked criterion"
        status: pass
    human_judgment: false
  - id: D3
    description: "Fidelity of the wording to the user's decisions and no invented behavior"
    verification: []
    human_judgment: true
    rationale: "Whether the prose faithfully restates D-01..D-16 and Q1..Q12 and adds nothing new needs a human read of the specs and ADR-207"

duration: 15min
completed: 2026-12-07
status: complete
---

# Phase 5 Plan 02: Spec-first gate Summary

**ADR-181 to ADR-207 record every Phase 5 decision and UI-SPEC answer, and specs 14, 10, 09 and 01 now describe the inner screen, day view, panel tag tap, mirrored left-handed layout and the 600 dp two-pane rule with ADR references.**

## Performance

- **Duration:** about 15 min
- **Completed:** 2026-12-07
- **Tasks:** 3
- **Files modified:** 5

## Accomplishments

- `.spec/decisions.md`: 27 new ADRs, append only (135 lines added, 0 deleted). ADR-181..ADR-196 follow D-01..D-16 in order; ADR-195 states the two-pane rule (width and height both at least 600 dp, `androidx.window` 1.5.0, `WindowMetricsCalculator`) and amends D-15 and ADR-003 per Q1 = B. ADR-197..ADR-206 are the answers to Q2, Q3, Q4, Q5, Q6, Q8, Q9, Q10, Q11, Q12. ADR-207 holds the planning readings (a) to (e), marked pending user confirmation. Every Motivo cites its source and 2026-12-06.
- `.spec/14-foldable-layout.md` §3.4 to §3.6 and §6: sub-bullets for tag tap, Fechas and the day view, recents, settings and ritual in the right pane, sheets over the right pane, the two-pane rule, panel visibility and inertness, mirrored panes, outer-screen menu side, ritual order, what does not mirror, undo notice padding; a new row "Ventana de al menos 600 x 600 dp"; the vanished-selection row cites ADR-184 and ADR-199.
- `.spec/10-migration-ritual.md` §4: left-handed order Migrar, Cancelar, Hecha at the bottom start and "Salir" at the top end (ADR-190).
- `.spec/09-tags.md` §3.3: left-panel tag tap, shared day filter, vanished panel tag rule (ADR-185..187, ADR-198, ADR-199).
- `.spec/01-design.md` §7: `NavPane` row (ADR-203).

## Task Commits

1. Task 1: ADR-181 to ADR-207 - `3b14e7e`
2. Task 2: spec 14 wording - `bd97287`
3. Task 3: specs 10, 09 and 01 wording - `5f92a5e`

## Deviations from Plan

None - plan executed exactly as written. Judgment calls inside the plan's scope:

- Where the CONTEXT or UI-SPEC records no rejected alternative (ADR-189, ADR-197, ADR-199 to ADR-202, ADR-204 to ADR-206), "Descartadas" says "ninguna registrada" instead of inventing options (CLAUDE.md rule 6).
- The four deferred ideas (per-tag counts, collapsible months, mirrored "Deshacer", hiding the rail's Pantallas) are not written anywhere as options or decisions, in line with the plan's prohibition.
- One existing line of spec 14 §3.4 ("El mismo riel ...") was extended in place with ", abajo en el panel derecho (ADR-192)"; the only other deleted lines are the date lines and the replaced §6 row (same text plus ADR citations).
- The "Última actualización" of specs 14, 10, 09 and 01 is set to 2026-12-07 (execution date); Estado values are unchanged and no criterion is ticked (that is plan 05-10).

## Issues Encountered

None.

## Next Phase Readiness

- ADR-207 (a) to (e) are planning readings that still need the user's confirmation at plan review; code plans can follow them, but they are not approved decisions until confirmed.
- No open question blocks the other plans.

## Threat Flags

None.

## Known Stubs

None.

## Self-Check: PASSED

- Commits `3b14e7e`, `bd97287`, `5f92a5e` are on HEAD.
- All three task `<automated>` checks exit 0; `grep -c '^### ADR-'` = 207; spec 14 has 17 lines citing ADR-181..ADR-207; spec 09 has 4; spec 10 has 1; spec 01 has `NavPane`.
- `git diff` deleted lines in specs 01, 09 and 10 are only the date lines.
