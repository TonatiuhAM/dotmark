---
phase: 02-parser-and-writer
plan: 09
subsystem: testing
tags: [kotlin-jvm, junit4, sweep, adr, spec-bookkeeping]

requires:
  - phase: 02-parser-and-writer
    provides: StateEdits, EntryEdits, FixEdits, EditApplier, JournalModel (02-01..02-08)
provides:
  - RealFixtureSweepTest (syntheticFixturesSweep, realFixtureSweep): every action on every line, only target lines change, inverse restores the bytes
  - ADR-108 to ADR-120 in .spec/decisions.md (phase 2 decisions, code names, de-personalised real fixture, confirmed readings)
  - spec 03 and testing.md wording, ticked criteria, Estado and dates updated
  - 02-VALIDATION.md with every row green
affects: [phase 3 insertion and file I/O, phase 4 fix confirmation UI, verify-work for phase 2]

plan_head_before: 28d3eee11e0ea9e88cc6aef6612d275c015ec8db
plan_head_after: 8a9d416ebac812ad87259ce6205bf5e083ffcc63

actuals:
  tokens: 13747
  tasks: 3
  commits: 3

tech-stack:
  added: []
  patterns:
    - "Sweep messages carry label, action, index, kind and op types only; the real fixture is checked with redact = true"
    - "ADRs of a phase go in one dated section appended to decisions.md; append-only, one exception: a confirmation mark edited in place when the user confirms it"

key-files:
  created:
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/RealFixtureSweepTest.kt
  modified:
    - .spec/decisions.md
    - .spec/03-markdown-format.md
    - .spec/testing.md
    - .planning/phases/02-parser-and-writer/02-VALIDATION.md

key-decisions:
  - "ADR-108 to ADR-119 record D-04, D-07 to D-18, the code names that differ from the glossary and the de-personalised real fixture"
  - "ADR-113: tag-only text such as `$A:` is empty text; confirmed by the user 2026-12-03"
  - "ADR-120: the user confirmed two literal readings (year heading does not reset the date; every line before the first year heading is opaque) without changing 03 3.3 or 6"

patterns-established:
  - "Exhaustive sweep: parse once, try every action at every index, assert only structural properties, never a content-derived number"

requirements-completed: [SC-01, EDIT-05, TEST-01]

duration: ~45min
completed: 2026-12-03
status: complete
---

# Phase 2 Plan 09: Sweep, ADRs and spec bookkeeping Summary

**An exhaustive sweep proves that every writer action on every line of the real and every synthetic fixture touches only its own lines and undoes byte-exact, the phase decisions are recorded as ADR-108 to ADR-120, and the user approved the spec and ADR changes.**

## Performance

- **Duration:** ~45 min across the first run and the continuation after the review checkpoint
- **Tasks:** 3 of 3 (task 3 is the user review)
- **Files modified:** 5 (1 created)

## Accomplishments

- `RealFixtureSweepTest`: for each index and each action (tapCircle, cancel, uncancel, editEntry with own text and tags, editEntry with a new text, convertNoteToTask, deleteEntry, hoistMalformedEntry, makeChildOfPrevious, fixDayHeading) each Ready edit applies, changes only its target lines (deletes: the target plus `descendantsOf`), keeps every other line and its `LineKind`, and its inverse restores the original bytes. The real fixture run asserts a non-zero number of Ready outcomes without pinning any figure.
- Full `:core:test` and `:app:help` green with the real fixture present: 17 result XMLs, 157 tests, `skipped="0"`, `failures="0"`, `errors="0"` in every file.
- ADR-108 to ADR-119 appended to `.spec/decisions.md`, spec 03 (3.2, 3.5, 3.9, 3.9.1, 3.10, 3.11, the 3.12.2 example, 11 criteria, Estado) and testing.md (26 boxes, Estado) updated, VALIDATION map green.
- After the user's review ("aprobado", 2026-12-03): ADR-113 confirmation mark updated and ADR-120 appended.

## Task Commits

1. **Task 1 (tracer): exhaustive action sweep over real and synthetic fixtures** - `2cfcb8f` (test)
2. **Task 2: ADR-108..ADR-119, spec 03, testing.md, VALIDATION.md** - `bbbd5c7` (docs)
3. **Task 3: user review (checkpoint:human-verify)** - answered "aprobado"; resolution committed in `8a9d416` (docs: ADR-113 confirmation, ADR-120)

**Plan metadata:** the commit that adds this SUMMARY and the STATE, ROADMAP, REQUIREMENTS and VALIDATION updates.

## Files Created/Modified

- `core/src/test/kotlin/dev/tonatiuham/dotmark/core/RealFixtureSweepTest.kt` - the sweep over real and synthetic fixtures
- `.spec/decisions.md` - section "Parser y writer (fase 1 del roadmap, 2026-12-03)", ADR-108 to ADR-120
- `.spec/03-markdown-format.md` - agreed wording and ticked criteria
- `.spec/testing.md` - ticked boxes and Estado
- `.planning/phases/02-parser-and-writer/02-VALIDATION.md` - statuses, `nyquist_compliant`, `wave_0_complete`

## Decisions Made

- User reply "aprobado" covered: (a) weekday of a malformed heading never blocks the fix (ADR-115); (b) a year heading does not reset the original date and an entry between a year heading and that year's first valid day takes the nearest valid day above (03 3.3, pinned in `two-years.md`); (c) every line before the first year heading is opaque, entry-looking ones included (03 6); (d) calendar-impossible dates (29.Feb in a non-leap year, day 00, day 32) are `MalformedDayHeading` with no fix offered; (e) `$NOMBRE:`-only text is EMPTY_TEXT; (f) the agent-written "Motivo" of ADR-117 and ADR-119.
- (b) and (c) had no ADR: recorded as ADR-120, without editing 03 3.3 or 6.
- (e): the "pendiente de confirmación" mark of ADR-113 replaced by "confirmado por el usuario el 2026-12-03" (the only edit to existing ADR text).

## Deviations from Plan

### Auto-fixed Issues

None for code.

### Plan-level adjustments

**1. [Rule 2 - Missing critical] ADR-120 added after the review**
- **Found during:** Task 3 (user review)
- **Issue:** readings (b) and (c) were approved by the user but had no ADR (CLAUDE.md rule 5); the plan expected ADR-108 to ADR-118 and the code-names ADR is 118, the real-fixture ADR is 119.
- **Fix:** appended ADR-120 in the same dated section, append-only.
- **Files modified:** `.spec/decisions.md`
- **Committed in:** `8a9d416`

**2. [Process] Task 3 listed (d) as "one PARSE-02 edge unclassified"; the user approved it as the calendar boundaries** and it is already pinned in `DayHeadingTest`.

**Total deviations:** 1 added requirement-driven ADR. No scope creep.

## Issues Encountered

- The real fixture is git-ignored, so the sweep only runs in the main checkout. In this worktree the suite was run with the fixture present and `skipped="0"` everywhere; the fixture was never copied or staged.
- ADR-119 records that the repository's "fixture real" is a de-personalised copy; the related wording elsewhere was not changed (see open item).

## Open Items for the User

**Pending spec correction (not requested, left untouched):** the wording "fixture real" / "copia del archivo real" in `.spec/testing.md` (3, 6), `.spec/03-markdown-format.md` and in ADR-027 and ADR-079 still describes a copy of the user's real file. ADR-119 now says the repository fixture is a de-personalised copy. The user did not ask to reword those texts, so they stay as they are; a decision is needed on whether to align them.

Existing pending spec drift from earlier phases (glossary "Migrar", tag inheritance wording, "today's notes", ritual actions, widget "2x2") is unchanged.

## Known Stubs

None.

## Threat Flags

None. No new endpoint, auth path or file access; the sweep reads the git-ignored fixture in place and prints no content (T-02-22 mitigated by redacted messages, `git ls-files` on `fixtures/private` empty).

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Phase 2 (parser and writer) is complete: all 9 plans have a SUMMARY; SC-01, EDIT-05 and TEST-01 close.
- Phase 3 starts from a writer whose actions are proven line-local and invertible; migrate and un-migrate (INS-05) plus insertion are still to do there.
- Concern: the "fixture real" wording correction above is open.

## Self-Check: PASSED

- `RealFixtureSweepTest.kt` found; commits `2cfcb8f`, `bbbd5c7`, `8a9d416` are ancestors of HEAD.
- ADR-108 to ADR-120 headings present; `decisions.md` lines 1-413 hash unchanged.
- 17 test-results XMLs, all `skipped="0"`, `failures="0"`, `errors="0"`.

---
*Phase: 02-parser-and-writer*
*Completed: 2026-12-03*
