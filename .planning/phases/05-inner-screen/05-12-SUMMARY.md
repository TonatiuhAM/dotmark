---
phase: 05-inner-screen
plan: 12
subsystem: spec-gate
tags: [spec-first, change-requests, calendar, recents, fix-all, rail, ui-spec]
status: complete

requires:
  - phase: 05-inner-screen
    provides: ADR-208..212 (plan 05-11) and the user's answers Q1..Q9
provides:
  - "Specs 14, 01, 03, 04, 15, testing.md, glossary and 05-UI-SPEC.md carry the ADR-208..211 wording"
  - "Four new unticked criteria (spec 14 section 7 x2 counting the reworded ones, spec 15 section 7, spec 03 section 7, testing.md 4.3)"
  - "05-UI-SPEC.md Amendments 2026-12-07 for plans 05-13..05-17"
affects: [05-13 recents, 05-14 fixAll core, 05-15 calendar, 05-16 fix-all UI, 05-17 rail in panel, 05-10]

plan_head_before: 3ca3c9dde2df0d3dc0d7cf9ea497532ce0cac662
plan_head_after: e1487bd525fae4b7615e6d1fb0d810f70d8b5b83
actuals:
  tokens: 9000
  tasks: 2
  commits: 2

key-files:
  created: []
  modified:
    - .spec/14-foldable-layout.md
    - .spec/01-design.md
    - .spec/glossary.md
    - .planning/phases/05-inner-screen/05-UI-SPEC.md
    - .spec/03-markdown-format.md
    - .spec/04-file-sync.md
    - .spec/15-settings.md
    - .spec/testing.md

key-decisions:
  - "No new decision: every passage restates ADR-208, ADR-209, ADR-210 or ADR-211 and cites it"

requirements-completed: [LAY-04, LAY-06, EDIT-04, SET-02]

duration: 15 min
completed: 2026-12-08
---

# Phase 5 Plan 12: Change-request spec gate 2 Summary

The wording of ADR-208 to ADR-211 (Fechas as a month calendar, recents by name, "Corregir todo", the rail in the navigation panel) is now in specs 14, 01, 03, 04, 15, testing.md, the glossary and 05-UI-SPEC.md, so plans 05-13 to 05-17 implement approved specs.

## Task 1: layout wording (commit 4549b37)

- Spec 14: section 3.4 "Fechas" is one dimmed month calendar (glow circles, arrows only between months with entries, opening rule, tappable highlighted days); the recents item gains the name/folder rule; the old "mismo riel" line is the rail in the navigation panel with "+" in the content pane. Sections 3.2 (screens menu anchoring), 3.3 (which list hides which control), 3.6 (inner-screen left-handed bullet) and 6 (read-only row) cite ADR-211. In section 7 the two unticked criteria were reworded and one new unticked criterion names the calendar.
- Spec 01: section 6 calendar touch-target exception; section 7 `NavPane` and `ActionRail` rows, new rows `DatesCalendar` and `FixAllConfirm` (names marked as proposals); section 7.1 spoken title and arrow names; section 10 interior line; unticked section 11 touch-target criterion names the exception.
- Glossary: only the definition cells of "Riel de acciones", "Archivos recientes" and "Formato incorrecto".
- 05-UI-SPEC.md: appended "Amendments 2026-12-07 (ADR-208 to ADR-212)" (6 items: calendar, accent item 6, new copy and Q7 row formats, recents labels, rail and menu anchoring, the fix-all sheet). Earlier sections untouched.

## Task 2: format and file wording (commit e1487bd)

- Spec 03 section 3.9: "Corregir todo" bullet; section 7: one unticked criterion.
- Spec 04 section 3.2: recents display rule; section 3.5: "Corregir todo" in the all-or-nothing multi-line actions. The state card of 3.1 is unchanged (Q8 kept the full path).
- Spec 15 section 3 step 6: recents show the name (folder on repeats, full path for TalkBack and "Quitar"; "Archivo activo" keeps the full path); section 7: one unticked criterion.
- testing.md section 4.3: one unticked writer case.

## Verification

Both `<automated>` commands pass (run as the same conditions, split into plain commands). Counts: spec 14 ticked 2 and open 6; spec 01 ticked 1; testing.md ticked 49; spec 03 section 7 gains 1 open; testing.md 4.3 has 1 open; spec 15 open 2; no ticked line added since a6e1c1f; no Estado or "Ultima actualizacion" line touched; `Amendments 2026-12-07` count is 1. No Gradle run (documentation only).

Transient state until plan 05-10 ticks the new lines (as the plan says): spec 03 stays "Implementado" with one unticked criterion, and testing.md section 7 "Casos 4.1-4.5 implementados" stays ticked while 4.3 has one unticked case.

## Deviations from Plan

None - plan executed exactly as written. Notes for the reader:

- Spec 14 section 3.6 first bullet still says the "+", the rail and the menu go left "en ambas pantallas"; the plan names only the inner-screen sub-bullet, so that general line was left as is and the sub-bullet, section 7 criterion and ADR-211 qualify it. Plan 05-10 can tidy it when it ticks the criteria.
- Wording of the settings flow step 6 keeps "(ADR-176)" for the active-file-first rule, which ADR-209 does not change.
- UI-SPEC amendment item 5 lists R1 (rail only with screens that carry a rail on the outer screen) as pending the user's confirmation, as ADR-212 records.

## Known Stubs

None.

## Threat Flags

None.

## Self-Check: PASSED

- All eight modified files exist; commits 4549b37 and e1487bd are ancestors of HEAD; `git rev-list --count` from plan_head_before to HEAD is 2.
