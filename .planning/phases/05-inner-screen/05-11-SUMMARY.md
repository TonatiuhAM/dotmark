---
phase: 05-inner-screen
plan: 11
subsystem: spec-gate
tags: [adr, spec-first, change-requests, calendar, recents, fix-all, rail]
status: complete

requires:
  - phase: 05-inner-screen
    provides: ADR-181..207 and the 2026-12-07 context addendum (C-01..C-04)
provides:
  - ADR-208 (C-01 Fechas as one month calendar), ADR-209 (C-02 recents by name), ADR-210 (C-03 "Corregir todo"), ADR-211 (C-04 rail in the navigation panel)
  - ADR-212 (planning readings (a)-(f) and R1-R8, pending user confirmation where Q1-Q9 do not cover them)
  - "Modificada por" lines on ADR-176, 183, 188, 192, 196, 202 (x2) and 203
  - LAY-04, LAY-06, EDIT-04, SET-02 wording and ROADMAP Phase 5 success criteria 1 and 3 aligned
affects: [05-12 spec wording, 05-13 recents, 05-14 fixAll core, 05-15 calendar, 05-16 fix-all UI, 05-17 rail in panel, 05-09, 05-10]

plan_head_before: cad0a4b05fd1823cfb7daa87420d6c3da20c33fb
plan_head_after: c56e47d
actuals:
  tokens: 9000
  tasks: 2
  commits: 1

key-files:
  created: []
  modified:
    - .spec/decisions.md
    - .planning/REQUIREMENTS.md
    - .planning/ROADMAP.md

key-decisions:
  - "Task 1 (blocking-human checkpoint) resolved by the user's answers of 2026-12-08, recorded in 05-CONTEXT-ADDENDUM.md (commit cad0a4b): all nine recommendations accepted (Q1=B, Q2=A, Q3=A, Q4=A, Q5=A, Q6/Q7/Q8/Q9 as recommended)"
  - "No plan needs re-planning: every answer equals the recommendation the plans 05-13..05-17 were written for"

requirements-completed: [LAY-04, LAY-05, LAY-06, SC-07, EDIT-04, SET-02]
---

# Phase 5 Plan 11: Change-request spec gate 1 Summary

ADR-208 to ADR-212 record the four change requests of 2026-12-07 and the user's answers Q1 to Q9, so no code plan of the change requests starts without an approved decision.

## Task 1: checkpoint resolved (not executed as a stop)

The orchestrator relayed the user's answers on 2026-12-08, recorded in `05-CONTEXT-ADDENDUM.md`, section "User answers to the planner's open questions (2026-12-08)": "All nine recommendations accepted": Q1 = B, Q2 = A, Q3 = A, Q4 = A, Q5 = A, and Q6, Q7, Q8, Q9 as recommended. The checkpoint was not auto-selected; the answers are the user's. Readings R1 to R8 and the addendum readings not covered by Q1 to Q9 stay pending confirmation.

## Task 2: what was written (commit c56e47d)

- ADR-208 (C-01, Q5, Q6, Q9): one dimmed month calendar, glowing accent circles, arrows only between months with entries, square cells as a calendar-only exception to 01 §6, Monday-first weeks, "Lun Mar Mie Jue Vie Sab Dom", TalkBack names, `selection` background for the shown day.
- ADR-209 (C-02, Q8): file name as stored, folder prefix on collisions, full path kept for TalkBack, "Quitar", "Archivo activo" and the "No se encontró el archivo" card.
- ADR-210 (C-03, Q1, Q7): "Corregir todo", top-to-bottom judging of "Hacer subtarea de la anterior" with both examples, confirmation copy, one all-or-nothing verified write, no "Deshacer".
- ADR-211 (C-04, Q2, Q3, Q4): rail in the navigation panel at the screen-edge bottom corner, "Pantallas" kept with its 320 dp menu from that corner, rail follows the panel in left-handed mode, hides on panel scroll, "+" stays in the content pane.
- ADR-212: readings (a) to (f) and R1 to R8. The Motivo marks as "Pendientes de confirmación del usuario" what Q1 to Q9 do not cover (R1 to R8 and the uncovered part of (d), (e), (f)); (a), (b), (c) and the covered parts are noted as confirmed by Q9, Q8, Q2, Q3, Q7.
- "Modificada por" lines (9 matches of ADR-208/209/211): ADR-183, 202 (208 and 209), 203, 176, 196, 188 (Q2 = A), 192. No existing line was deleted (`git diff --numstat a6e1c1f -- .spec/decisions.md` shows 34 added, 0 deleted).
- REQUIREMENTS.md: LAY-04 and LAY-06 rewritten; EDIT-04 and SET-02 got the "Amended in Phase 5" sentence; no checkbox or traceability change. ROADMAP.md: Phase 5 success criteria 1 and 3 rewritten; plan list untouched.

## Verification

The Task 2 `<automated>` conditions all hold: 5 new ADR headings, 9 "Modificada por ADR-208/209/211" lines (>= 6), ADR-211 and ADR-210 present in REQUIREMENTS.md, 0 deleted lines in decisions.md since a6e1c1f. Also: "Pendientes de confirmación del usuario" count 2 (ADR-207, ADR-212); spec 14 still has 2 ticked criteria; no Estado line or criterion changed. No Gradle run (documentation only).

## Re-planning needed

None: every answer equals the recommendation (05-13 Q8, 05-14 Q1, 05-15 Q5/Q6/Q9, 05-16 Q7, 05-17 Q2 to Q4 were written for these).

## Deviations from Plan

None. Notes: the specs themselves (14, 01, 03, 04, 15, ...) are aligned in plan 05-12, as ADR-211 states; ADR-197 (undo-notice margin in left-handed mode) is unchanged because the notice still clears "+" in the content pane, but 05-17 should confirm that when the rail leaves the pane. No stubs, no threat flags.

## Known Stubs

None.

## Self-Check: PASSED

- ADR-208..212 headings found in `.spec/decisions.md`; commit c56e47d is an ancestor of HEAD.
