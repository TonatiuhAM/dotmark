---
phase: 02-parser-and-writer
plan: 08
subsystem: core
tags: [kotlin-jvm, junit4, fix-edits, malformed-heading, malformed-entry, edit-04]

requires:
  - phase: 02-parser-and-writer
    provides: EditApplier, LineOp, EditOutcome, RejectReason, LineDiff (plan 02-02); HeadingParser, SpanishDates (plan 02-03); JournalModel.dominantIndentUnit and yearOf, LineKind.MalformedEntry (plans 02-04, 02-05)
provides:
  - FixEdits.fixDayHeading returning HeadingFixOutcome (Ready with preview and Edit, or Rejected)
  - FixEdits.hoistMalformedEntry and FixEdits.makeChildOfPrevious returning EditOutcome
  - FixTest (16 tests)
affects: [02-09, phase-03, phase-04]

actuals:
  tokens: 4200
  tasks: 3
  commits: 4
plan_head_before: 6bf956bb5aedf1ea13af1114fdfd8082ffcb04c6
plan_head_after: 5e83b3a9adf8cd2e48f7e0a949b2ec0f46680a93

tech-stack:
  added: []
  patterns:
    - "Every fix is one ReplaceLine carrying the expected RawLine, so a stale fix is rejected by EditApplier with Mismatch and the document is untouched"
    - "Every fixed line is re-parsed (HeadingParser.classifyDay or EntryScanner.scan) before Ready is returned (D-14)"
    - "hoist and make-child share one private rewrite function that differs only in the new indentation, the expected level and whether a previous entry is required"

key-files:
  created:
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/FixEdits.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixTest.kt
  modified: []

key-decisions:
  - "The weekday token of a malformed heading is ignored and recomputed, so an unreadable weekday (`Lum`) does not block the fix (FLAGGED ASSUMPTION, see below)"
  - "A MalformedDayHeading with no year heading above it (yearOf null) is reported as HEADING_NOT_FIXABLE; the parser never produces it today because lines before the first year are opaque, so this is only a defensive branch"
  - "Only Task and Note count as a previous entry for make-child; a MalformedEntry does not (D-10)"

patterns-established:
  - "Entry fix tests use assertEntryFix: one op, only that index differs (LineDiff), inverse restores bytes, and the re-parsed line has the expected level with the same class, state character and rawText as the malformed line's inner entry"

requirements-completed: [EDIT-04]

coverage:
  - id: D1
    description: "fixDayHeading on spec-example.md line 16 gives preview `## 27.Nov.Vie` and a single ReplaceLine; the following entries become dated 2026-11-27; the inverse restores the bytes"
    requirement: EDIT-04
    verification:
      - kind: unit
        ref: "FixTest#specExampleWrongWeekday"
        status: pass
    human_judgment: false
  - id: D2
    description: "Every malformed-headings.md heading fix: 01.Dic.Mar, 27.Nov.Vie, 30.Nov.Lun (also the trailing-space line, option A), 17.Sep.Jue and 12.Oct.Lun (numeric month mapped), 03.Dic.Jue; nonexistent dates and unreadable months are HEADING_NOT_FIXABLE; non-malformed targets and bad indices are rejected"
    requirement: EDIT-04
    verification:
      - kind: unit
        ref: "FixTest#malformedHeadingsFixturePreviews,fixedHeadingDatesTheFollowingEntries,unreadableOrNonexistentDatesAreNotFixable,nonMalformedTargetsAndBadIndicesAreRejected"
        status: pass
    human_judgment: false
  - id: D3
    description: "Heading fix keeps CRLF, recomputes an unreadable weekday, and a stale fix is rejected with Mismatch leaving the document untouched"
    requirement: EDIT-04
    verification:
      - kind: unit
        ref: "FixTest#unreadableWeekdayDoesNotBlockTheFix,rewrittenHeadingKeepsCrlf,fixAppliedAfterTheLineChangedIsRejectedAndLeavesTheDocument"
        status: pass
    human_judgment: false
  - id: D4
    description: "hoistMalformedEntry removes the whole indentation (task and note kept); makeChildOfPrevious writes exactly one dominant unit (tab by default and in tab files, four spaces when spaces dominate)"
    requirement: EDIT-04
    verification:
      - kind: unit
        ref: "FixTest#hoistRemovesTheWholeIndentation,makeChildUsesTabWhenNoValidIndentedEntryExists,makeChildInTabFileKeepsTheFollowingSiblingUntouched,makeChildUsesFourSpacesWhenSpacesDominate"
        status: pass
    human_judgment: false
  - id: D5
    description: "makeChildOfPrevious is NO_PREVIOUS_ENTRY without a Task or Note since the last valid heading (also after a valid heading or only malformed entries) and works across a MalformedDayHeading; non-malformed targets and bad indices are rejected for both fixes; CRLF kept and stale apply rejected"
    requirement: EDIT-04
    verification:
      - kind: unit
        ref: "FixTest#makeChildNeedsAPreviousEntryInTheDay,malformedHeadingDoesNotEndTheScopeOfThePreviousEntry,entryFixesRejectNonMalformedTargets,entryFixKeepsCrlfAndRejectsStaleApply"
        status: pass
    human_judgment: false

duration: 15 min
completed: 2026-12-04
status: complete
---

# Phase 2 Plan 08: Fix Edits Summary

**`FixEdits` turns the spec 03 section 3.9 corrections into single-line edits: a malformed day heading becomes `## DD.Mmm.Ddd` with the weekday recomputed (numeric months mapped, nonexistent dates and unreadable months refused as not fixable), and a malformed entry is hoisted to first level or made a child of the previous entry with exactly one dominant indentation unit.**

## Performance

- **Duration:** about 15 min
- **Completed:** 2026-12-04
- **Tasks:** 3 (1 tracer, 2 TDD)
- **Files created:** 2 (1 main, 1 test)

## Accomplishments

- Tracer: `fixDayHeading(spec-example.md, 16)` returns preview `## 27.Nov.Vie` plus one `ReplaceLine`; re-parsing the result dates line 17 as 2026-11-27 (it was 2026-11-30), and the inverse restores the bytes.
- All D-15 cases of `malformed-headings.md`, including the trailing-space line, which follows the user's option A at plan 02-03 (trailing spaces/tabs: malformed, fixed by dropping them).
- `hoistMalformedEntry` and `makeChildOfPrevious` on `indent-invalid.md`, `children.md` and inline documents, including the no-previous-entry scope rules of D-18 and D-08.
- Every Ready fix changes only its own line, re-parses as the intended heading or entry, and is undone by its inverse; a stale fix is rejected with `Mismatch`.
- Whole `:core:test` is green; `FixTest` has 16 tests, no failures, errors or skips.

## Task Commits

1. **Task 1 (tracer): fix a malformed day heading from bytes** - `40e788a` (feat)
2. **Task 2: every heading fix case of D-15** - `e43e930` (test)
3. **Task 3 RED: failing tests for malformed entry fixes** - `788b539` (test)
4. **Task 3 GREEN: hoist and make-child-of-previous** - `5e83b3a` (feat)

No REFACTOR commit was needed.

## TDD Gate Compliance

- **Task 3** has a genuine RED (`788b539`): the two entry-fix functions existed only as stubs returning `Rejected(NOT_MALFORMED)`, so 8 of 16 `FixTest` tests failed on assertions for the planned behavior (7 `AssertionError`, 1 `ClassCastException` from casting the stub's `Rejected` to `Ready`); then GREEN (`5e83b3a`) made all 16 pass. The stubs were needed so the tests compile; an uncompilable test would be INVALID_RED. The machine classifier `check tdd-red-evidence` was not run (no evidence record was produced); the semantic assessment above is the RED record.
- **Task 2** has no RED commit: the tracer commit already contained the whole `fixDayHeading` (it is about 25 lines and the task cases are inputs to the same function), and the plan says to change it "only where one fails". The 8 tests passed on first run, apart from one test whose own expectation was wrong (I assumed the entry after a malformed heading had no date; it keeps the last valid heading's date). That was a test bug and was fixed in the test, not in production code.

## Deviations from Plan

None - plan executed as written. The `HEADING_NOT_FIXABLE` result for a missing year is an extra defensive branch inside the specified range check, not a behavior change.

## Flagged Assumption (for plan 02-09's checkpoint)

An unreadable weekday token (`## 12.Nov.Lum`) does not block the heading fix, because the weekday is recomputed (spec 03 section 3.9). D-15 names only month tokens as blockers. Covered by `unreadableWeekdayDoesNotBlockTheFix`.

## Known Stubs

None.

## Threat Flags

None. T-02-20 (wrong date written) and T-02-21 (entry fix touching other lines) are mitigated as planned: the month comes only from the fixed table or 1..12, `LocalDate.of` checks existence, the weekday is recomputed, and the preview must re-parse as `Valid(date)`; each fix is one `ReplaceLine` with the expected content and the diff tests show only the target line changes.

## Self-Check: PASSED

- FOUND: core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/FixEdits.kt
- FOUND: core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixTest.kt
- FOUND: commits 40e788a, e43e930, 788b539, 5e83b3a (all ancestors of HEAD)
