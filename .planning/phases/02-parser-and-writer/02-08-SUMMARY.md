---
phase: 02-parser-and-writer
plan: 08
subsystem: core
tags: [kotlin-jvm, junit4, writer, format-fixes, edit-04]

requires:
  - phase: 02-parser-and-writer
    provides: Edit, LineOp, EditApplier, EditOutcome, RejectReason (02-02); SpanishDates, HeadingParser (02-03); JournalModel with yearOf and dominantIndentUnit, EntryScanner (02-04, 02-05)
provides:
  - FixEdits.fixDayHeading returning HeadingFixOutcome (Ready(preview, edit) or Rejected(reason))
  - FixEdits.hoistMalformedEntry and FixEdits.makeChildOfPrevious returning EditOutcome
  - FixTest (17 tests)
affects: [02-09 sweep, ADRs and review checkpoint, phase 4 fix confirmation UI]

plan_head_before: 92dd21bc4478cb9c0610fe2c532d030922ddba47
plan_head_after: 7f648403c7e5897bcaf4565b234e212eb3fdf98e

actuals:
  tokens: 4250
  tasks: 3
  commits: 4

tech-stack:
  added: []
  patterns:
    - "Every fix is one ReplaceLine carrying the expected RawLine and the old eol, so a stale fix is Mismatch and the inverse restores bytes"
    - "Heading fix ignores the weekday token and recomputes it from the date; the preview is re-parsed with HeadingParser.classifyDay and must be Valid(date) (D-14)"
    - "Entry fixes re-parse with EntryScanner and require same kind, state char, rawText and the intended level (0 hoist, 1 child)"

key-files:
  created:
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/FixEdits.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixTest.kt
  modified: []

key-decisions:
  - "The heading fix drops trailing whitespace (option A of plan 02-03): `## 30.Nov.Lun ` becomes `## 30.Nov.Lun`"
  - "A `##` line before the first year heading is opaque (03 3.2), so fixDayHeading answers NOT_MALFORMED there; the no-year branch (HEADING_NOT_FIXABLE) is only a defensive guard"
  - "makeChildOfPrevious scans backwards over any line kind except Year/Day headings, so MalformedDayHeading, MalformedEntry and opaque lines do not end the scope; only Task or Note counts as the previous entry"

requirements-completed: [EDIT-04]

duration: 20min
completed: 2026-12-03
status: complete
---

# Phase 2 Plan 08: Format fixes for malformed headings and entries Summary

**Core-side corrections of 03 3.9: a malformed day heading is rewritten to `## DD.Mmm.Ddd` with the weekday recomputed and a preview for confirmation, and a malformed entry is hoisted to level 0 or made a one-unit child of the previous entry, each rewriting only its own line.**

## Performance

- **Duration:** ~20 min
- **Tasks:** 3 of 3
- **Files:** 2 created

## Accomplishments

- `fixDayHeading` handles D-15: numeric months mapped (`17.09.Mie` -> `## 17.Sep.Jue`), day padded (`1.Dic.Mar` -> `## 01.Dic.Mar`), case normalized (`30.nov.lun`), wrong weekday corrected (spec example line 16 `## 27.Nov.Lun` -> `## 27.Nov.Vie`, which also moves the following entry from 2026-11-30 to 2026-11-27), trailing space dropped. Unreadable months (`Oc`, `13`) and nonexistent dates (`31.Feb`, `29.Feb` in 2026) give `HEADING_NOT_FIXABLE` with no edit.
- `hoistMalformedEntry` strips the whole indentation; `makeChildOfPrevious` replaces it with one unit of the dominant indentation (tab on a tie or none, 4 spaces when spaces outnumber tabs) and answers `NO_PREVIOUS_ENTRY` when no Task or Note precedes the line since the last year or day heading.
- Non-malformed targets give `NOT_MALFORMED`, bad indices `INDEX_OUT_OF_RANGE`; CRLF eol is kept; applying a fix a second time gives `Mismatch` and leaves the document untouched.
- `FixTest`: `tests="17" skipped="0" failures="0" errors="0"`; full `:core:test` is 155 tests, 0 failures.

## Task Commits

1. **Task 1 (tracer): spec-example heading fix with preview, one-line edit and undo** - `cbe07e8` (feat). The tracer `<verify>` re-ran green; expansion continued.
2. **Task 2: heading fix cases of D-15** - `89158bf` (test). No RED commit: the Task 1 implementation already covered every case, so the new tests passed on first run (the plan says to fix `fixDayHeading` only where a case fails).
3. **Task 3 RED: entry fix tests** - `74c8f1e` (test, failed to compile: functions did not exist)
4. **Task 3 GREEN: hoist and make-child** - `7f64840` (feat)

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Test expectation] Heading before the first year is NOT_MALFORMED, not HEADING_NOT_FIXABLE**
- **Found during:** Task 2
- **Issue:** my first inline test expected `HEADING_NOT_FIXABLE` for `## 1.Dic.Mar` with no year above. The parser (02-04) classifies everything before the first year heading as opaque, so the line is not a MalformedDayHeading at all.
- **Fix:** the test now expects `NOT_MALFORMED` (consistent with 03 3.2); the `yearOf == null` guard in `fixDayHeading` stays as a defensive branch.
- **Files modified:** `core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixTest.kt`
- **Commit:** `89158bf`

**Total deviations:** 1 (test expectation corrected to match the existing parser contract). **Impact:** none on the plan's behavior.

Flagged assumption carried from the plan (for the user at plan 02-09's checkpoint): an unreadable weekday token (`## 12.Nov.Lum`) does not block the fix because the weekday is recomputed (03 3.9); D-15 only names month tokens. Covered by `unreadableWeekdayDoesNotBlockTheFix`.

## Authentication Gates

None.

## Known Stubs

None.

## Threat Flags

None. T-02-20 (month only from the fixed table or 1..12, java.time existence check, weekday recomputed, preview re-parsed as Valid(date)) and T-02-21 (single ReplaceLine with expected content, diff tests, re-parse check) are implemented and tested. No dependency added (T-02-SC).

## Issues Encountered

None.

## Next Phase Readiness

Ready for plan 02-09. The spec text for 03 3.2/3.9 (numeric months, trailing whitespace, one-unit child) and the ADRs for D-14, D-15 and D-18 are 02-09's job; `.spec/` was not edited here.

## Self-Check: PASSED

- Files exist: `FixEdits.kt`, `FixTest.kt`.
- Commits `cbe07e8`, `89158bf`, `74c8f1e`, `7f64840` are ancestors of HEAD; `git rev-list --count 92dd21b..HEAD` = 4.
- Acceptance greps: `fun fixDayHeading` 1, `SpanishDates.monthFromToken` 1, `fun (hoistMalformedEntry|makeChildOfPrevious)(` 2, `NO_PREVIOUS_ENTRY` in tests 3, `@Test` 17 (>= 12), `HEADING_NOT_FIXABLE` and `17.Sep.Jue` in tests >= 1; FixTest XML `failures="0" errors="0"`; `:core:test` green (155 tests).
