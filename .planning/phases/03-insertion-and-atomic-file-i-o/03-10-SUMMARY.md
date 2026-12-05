---
phase: 03-insertion-and-atomic-file-i-o
plan: 10
subsystem: spec-closure
tags: [specs, adr, validation, spanish-specs, gate]
status: complete

requires:
  - phase: 03-insertion-and-atomic-file-i-o
    provides: "Insertion and migrate in core (03-01..03-06), repository and watcher (03-07, 03-08), device results (03-09), permission and orphan cleanup (03-11, 03-12)"
provides:
  - "Full JVM gate green with the real journal: 444 tests, failures 0, errors 0, skipped 0, nothing under fixtures/private tracked"
  - "ADR-119..ADR-136 in .spec/decisions.md (18 ADRs, append only)"
  - "Specs 03, 04, 06 and testing.md carry the decided wording, the ticks and the still-open points"
  - "03-VALIDATION.md map green, nyquist_compliant and wave_0_complete true"
  - "Pending spec correction 6 in PROJECT.md (glossary 'Copia de migración')"
affects: [phase 4 use cases and UI (reads the specs), verify-work for phase 3]

actuals:
  tokens: 40000
  tasks: 3
  commits: 3
plan_head_before: fb7d0bfaa34472eeec61f4b11eabb0fe8388aa4b
plan_head_after: 0c2de06d68a9407ad7f8da6f90b680868c632d6a

tech-stack:
  added: []
  patterns:
    - "Spec closure: append-only ADR section, wording in the specs cites the ADR numbers, open points stay as questions in section 8"

key-files:
  created: []
  modified:
    - .spec/decisions.md
    - .spec/03-markdown-format.md
    - .spec/04-file-sync.md
    - .spec/06-task-actions.md
    - .spec/testing.md
    - .planning/phases/03-insertion-and-atomic-file-i-o/03-VALIDATION.md
    - .planning/PROJECT.md

key-decisions:
  - "ADR-119..ADR-136 record D-01..D-14, OQ1..OQ5 and the code names; no ADR for OQ6..OQ10 or any flagged reading"
  - "OQ1 '(or later)' versus 03 section 3.8.1 point 4 stays an open question (reading b): the code follows point 4 and the user delegated it"
  - "Dates use Mexico City local date (TZ=America/Mexico_City): 2026-12-04"

requirements-completed: [INS-01, INS-02, INS-03, INS-04, INS-05, SYNC-01, SYNC-02, SYNC-03, SYNC-04, SYNC-05, SYNC-06, ARCH-01, SC-02]

coverage:
  - id: D1
    description: "The whole JVM suite (:core:test and :app:testDebugUnitTest) passes on the real fixture with failures 0, errors 0 and skipped 0; nothing under fixtures/private is tracked"
    requirement: "SC-02"
    verification:
      - kind: unit
        ref: "./gradlew :core:cleanTest :core:test :app:cleanTestDebugUnitTest :app:testDebugUnitTest (29 core and 15 app result XMLs, 444 tests, none with failures, errors or skipped)"
        status: pass
    human_judgment: false
  - id: D2
    description: "Every phase decision is an ADR and the specs say what the code does: 18 ADRs, 17 ticks in spec 03 section 7, 4 in spec 04 section 7, 49 in testing.md, open points listed in section 8"
    requirement: "INS-05"
    verification:
      - kind: other
        ref: "Task 2 verify checks (append-only decisions.md, tick counts, ADR cross references, 09-tags and glossary untouched), re-run after the user's edits"
        status: pass
    human_judgment: false
  - id: D3
    description: "The user reviewed the ADR and spec diffs, the literal readings (a) to (j) and pending correction 6, and approved them"
    requirement: "INS-05"
    verification: []
    human_judgment: true
    rationale: "User reply 'Aprobado' to the Task 3 checkpoint; their decisions on the date, OQ1 reading b, the testing.md Estado and the 04 section 3.7 line were applied"

duration: n/a (stopped at the Task 3 checkpoint and resumed after the user's reply)
completed: 2026-12-04
---

# Phase 3 Plan 10: Spec Closure Summary

**Green JVM gate on the real journal, ADR-119..ADR-136 and the spec 03, 04, 06 and testing.md wording for insertion, migration and atomic file I/O, approved by the user**

## Accomplishments

- The full JVM gate ran with the real fixture: 444 tests, no failure, error or skip, and `InsertionRealFixtureTest` and `RealFixtureSweepTest` ran (2 tests each, `skipped="0"`). Nothing under `fixtures/private` is tracked.
- `03-VALIDATION.md`: every row green, Wave 0 ticked with the helpers as built (`FakeFileWatcher`, five device classes), Manual-Only rows carry the 03-09 device results, `nyquist_compliant: true`, `wave_0_complete: true` (`status` left for validate-phase).
- `.spec/decisions.md`: ADR-119..ADR-136 under `## Inserción y E/S atómica (fase 2 del roadmap, 2026-12-04)`, no existing line changed.
- Spec 03: §3.8, §3.8.1 (new point 6 for a subtask migrated alone), §3.9.1, §3.10, §8 (four open points), §7 (17 ticked, only "corregir" open), §9 `Implementado`.
- Spec 04: §3.2, §3.3, §3.5, §3.6, §3.7 (250 ms grouping, added by the user's request), §7 (4 ticked), §8 (five open points).
- Spec 06 §3.2 and testing.md (49 ticked, six §4.6 boxes open, §4.5 target of 100 ms).
- `.planning/PROJECT.md`: pending spec correction 6 (glossary "Copia de migración" says "en un día posterior"; OQ1 also accepts the same day after the original).

## Task Commits

1. **Task 1: gate, VALIDATION map, correction 6** - `00753d2` (docs)
2. **Task 2: ADRs and spec updates** - `3b55fdb` (docs)
3. **Task 3: user review (human-verify)** - no commit of its own; the user's decisions were applied in `0c2de06` (date 2026-12-04 instead of 2026-12-05, 250 ms line in spec 04 §3.7)

**Plan metadata:** the docs commit following this summary.

## Decisions Made

- No ADR or rule for OQ6, OQ7, OQ9, OQ10, OQ1 "(or later)" or any flagged reading: they are listed as questions in spec 03 §8 and spec 04 §8.
- The testing.md Estado was extended to `Aprobado (§4.1–§4.5 implementados; §4.6 queda para las fases de UI, widget, plegable y DeX)` because the old text said migrate and un-migrate were pending; the user kept it.
- The glossary and `.spec/09-tags.md` were not edited.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 2 - Missing critical correctness] testing.md Estado text**
- **Found during:** Task 2
- **Issue:** the plan only asks for the §9 date, but the Estado said migrate and un-migrate "pasan a la fase 2 del roadmap", false after this phase.
- **Fix:** rewrote the Estado parenthesis; approved by the user at Task 3.
- **Files modified:** `.spec/testing.md`
- **Commit:** `3b55fdb`

### User-directed changes at the checkpoint

**2. Date and §3.7**
- The user replaced 2026-12-05 with the Mexico City date 2026-12-04 everywhere this plan wrote it (also 03-09-SUMMARY and the STATE.md "Last activity" line) and asked for one added line in spec 04 §3.7 for the 250 ms grouping (ADR-136). Commit `0c2de06`.
- Consequence for the plan's Task 2 verify: it requires a changed `Última actualización` line in each of the four files. Spec 03 and testing.md already carried 2026-12-04, so their date line cannot change; the check passes for specs 04 and 06 only. Everything else in the check passes.

**Total deviations:** 1 auto-fixed, 1 user-directed. **Impact:** none on code.

## Verification Results

- Gate: `./gradlew :core:cleanTest :core:test :app:cleanTestDebugUnitTest :app:testDebugUnitTest` succeeded; 29 core and 15 app result XMLs; no `failures`, `errors` or `skipped` above 0.
- Task 2 checks re-run against `00753d2`: 0 removed lines in `decisions.md`, 18 new ADR headings, D-01..D-14 and OQ1..OQ5 all present, every ADR cited in the specs has an entry, spec 03 §7 has 17 ticked with only "corregir" open, spec 04 §7 has 4, testing.md 49 ticked and 6 open, spec 03 §8 has 4 bullets and spec 04 §8 has 5, `Ninguna por ahora` count 0 in both, `09-tags.md` and `glossary.md` unchanged.

## Known Stubs

None.

## Threat Flags

None. T-03-28: no fixture-derived number in the ADRs, specs, VALIDATION or this summary (the 95.8 ms median is from synthetic data); T-03-29: append-only and tick-count checks passed and the user reviewed the diffs; T-03-30: only the user's own reply counted.

## Self-Check: PASSED

- Files: `03-VALIDATION.md`, `.spec/decisions.md`, specs 03, 04, 06 and `testing.md` exist and carry the edits.
- Commits: `00753d2`, `3b55fdb` and `0c2de06` are ancestors of HEAD.
