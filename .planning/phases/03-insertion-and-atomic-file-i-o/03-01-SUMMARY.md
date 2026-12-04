---
phase: 03-insertion-and-atomic-file-i-o
plan: 01
subsystem: core
tags: [kotlin, insertion, markdown, line-edits, tdd]
status: complete

requires:
  - phase: 02-parser-and-writer
    provides: JournalModel, EditApplier, LineOp, TextNormalizer, SpanishDates, LineDiff
provides:
  - "insertion package in core: LineEnding, DaySection, InsertionPlanner, Insertions"
  - "Insertions.createEntry (task or note under a date: existing day, missing day, missing year, empty file)"
  - "Insertions.createChild (subtask or subnote after the parent's last descendant)"
affects: [03-02 migrate, 03-05 conflict resolver, 03-10 spec closure, app/data repository, Phase 4 use cases]

actuals:
  tokens: 10700
  tasks: 3
  commits: 5
plan_head_before: ca2fd895e4d342b65f30506489ea09ad9c1ecb14
plan_head_after: 04c70f646e00fe1e675bfd882c3f5bf0d6aec0f8

tech-stack:
  added: []
  patterns:
    - "Pure planner (model, date, texts) -> InsertionPlan(edit, indices); the caller applies and re-parses (D-14)"
    - "Test helper assertInsertion: expected lines built from the before document with LineDiff, inverse checked byte-exact"

key-files:
  created:
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/insertion/LineEnding.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/insertion/DaySection.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/insertion/InsertionPlanner.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/insertion/Insertions.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/InsertionTest.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/InsertionYearTest.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/InsertionHeadingFormatTest.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/InsertionEolTest.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/ChildInsertionTest.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/testsupport/InsertionAsserts.kt
  modified: []

key-decisions:
  - "InsertionPlan carries entryIndex, dayHeadingIndex and yearHeadingIndex besides the three planned fields, so the D-14 re-parse checks exactly the lines the plan created"
  - "A last line without final newline that ends in a lone CR in an LF file is Rejected(REPARSE_MISMATCH): adding LF would turn that CR into a CRLF and alter the line"
  - "createChild validates the parent (range, entry, first level) before normalizing the text"

requirements-completed: [INS-01, INS-02, INS-03, INS-04, SC-02]

coverage:
  - id: D1
    description: "createEntry under an existing day heading inserts one line after the last non-blank line of the first section; the section ends at any `# ` or `## ` line (OQ2); whitespace-only lines are blank (OQ3 c)"
    requirement: "INS-01"
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/InsertionTest.kt (existingDaySpecExample, blankLinesInsideSectionDoNotEndIt, firstOfDuplicateHeadings, sectionEndsAtMalformedHeading, sectionEndsAtOpaqueHeading, whitespaceOnlyLineIsBlank, sectionAtEndOfFileWithTrailingBlanks)"
        status: pass
    human_judgment: false
  - id: D2
    description: "Missing day goes before the first valid older day of the year (malformed headings skipped, D-10) with the ADR-039 block format and blank-line reuse (OQ3 a, b, e)"
    requirement: "INS-02"
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/InsertionTest.kt (newDay* tests, malformedHeadingWithDsDateIsNeitherSectionNorAnchor)"
        status: pass
    human_judgment: false
  - id: D3
    description: "Missing year creates `# AAAA`, blank, day block before the first older year or at the end (OQ5); empty and BOM-only files give the four-line block; every date of 2026 and 2028-02-29 has the fixed heading format"
    requirement: "INS-03"
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/InsertionYearTest.kt and InsertionHeadingFormatTest.kt"
        status: pass
    human_judgment: false
  - id: D4
    description: "Dominant separator (LF on tie), preserved missing final newline, BOM, text normalization, notes, D-14 rejections"
    requirement: "SC-02"
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/InsertionEolTest.kt"
        status: pass
    human_judgment: false
  - id: D5
    description: "createChild inserts after the last descendant at any depth with the parent's indent plus one dominant unit; a subtask parent or a non-entry is rejected"
    requirement: "INS-04"
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/ChildInsertionTest.kt"
        status: pass
    human_judgment: false
  - id: D6
    description: "Flagged assumption: a MalformedDayHeading carrying D's readable date is neither D's section nor an ordering anchor"
    requirement: "INS-02"
    verification: []
    human_judgment: true
    rationale: "Spec 03 section 3.8 step 5 says a malformed heading of D is not used, but is silent on ordering; the plan marks the reading for confirmation at the 03-10 review"

duration: 9 min
completed: 2026-12-04
---

# Phase 3 Plan 01: Insertion in core Summary

**Pure `core` insertion of tasks, notes and child entries by target date (existing day, missing day, missing year, empty file) with exact block format, dominant separator, preserved missing final newline and a D-14 re-parse of every created line.**

## Accomplishments

- `LineEnding.dominant` (LF on tie or no separator), `DaySection` (first heading of D by parsed date, section end at any `# ` or `## ` line, last non-blank line, blank = spaces and tabs only).
- `InsertionPlanner.underDate` implements spec 03 section 3.8 steps 1-5: existing day, D-10 placement for a missing day, OQ5 placement for a missing year, lead blank only when the line above is not blank, trailing blank only when a line follows; `InsertionPlanner.at` adds the dominant separator to an unterminated last line.
- `Insertions.createEntry` and `Insertions.createChild` normalize through the shared `TextNormalizer`, apply through `EditApplier` and re-parse (task PENDING or note, level, tags, text, `dateOf == D`, `parentOf == parent`, headings as `DayHeading(D)` and `YearHeading(Y)`), else `Rejected(REPARSE_MISMATCH)`.
- 50 new tests in five classes (InsertionTest 16, InsertionYearTest 9, InsertionHeadingFormatTest 2, InsertionEolTest 13, ChildInsertionTest 10); each Ready case asserts with `LineDiff` that only the inserted indices changed (plus the old last line's separator when applicable) and that the inverse restores the original bytes.

## Task Commits

1. Task 1 (tracer): `425b162` feat(03-01): create entry under an existing day heading, bytes to bytes. Tracer feedback gate: auto-mode not configured and `<verify>` is automated-only, so the verify command was re-run (1 test, 0 failures) before expansion: "Tracer verified end-to-end".
2. Task 2 RED `f8ab43b`, GREEN `77d5e96`.
3. Task 3 RED `88c23ac`, GREEN `04c70f6`.

## TDD Gate Compliance

The plan is `type: execute` (not `type: tdd`); tasks 2 and 3 are `tdd="true"` and each has a `test(03-01)` commit before its `feat(03-01)` commit.

- RED (Task 2): 20 of the 27 tests in the three classes failed. Evidence: the new missing-day, missing-year, empty-file and heading-format tests failed with `IllegalStateException("steps 3-5 in Task 2")`, the placeholder the plan prescribes for the unimplemented branch; they are not assertion failures, so the evidence is not an assertion-level RED. Semantic assessment: the target tests executed and failed only because the branch under test did not exist; the existing-day tests added in the same commit passed because Task 1 already implements steps 1-2 (they lock that behavior in). The `gsd_run check tdd-red-evidence` classifier was not run because the plan is not `type: tdd`.
- RED (Task 3): 13 of 22 failed on assertions (`AssertionError`): all `createChild` tests (a stub returning `Rejected(REPARSE_MISMATCH)` was committed with the tests so they compile) and the three no-final-newline tests. The CRLF, mixed-separator, note and normalization tests passed already.
- GREEN: both GREEN commits pass the full `:core:test` suite.
- No REFACTOR commit.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 2 - Missing critical functionality] Lone CR at the end of an unterminated last line**
- **Found during:** Task 3
- **Issue:** `RawLine` rejects an LF-separated line whose text ends in CR. Appending LF after a last line `- [ ] a\r` (no final newline) in an LF file would throw while planning, and writing it would turn the CR into a CRLF (an alteration of the user's line, prohibited by 03 section 3.1).
- **Fix:** `Insertions` catches the planner's `IllegalArgumentException` and returns `Rejected(REPARSE_MISMATCH)`; test `lastLineEndingInLoneCrWithoutNewlineIsRejectedInLfFile`.
- **Files modified:** `Insertions.kt`, `InsertionEolTest.kt`
- **Commit:** `04c70f6`

**2. [Rule 3 - Blocking] `InsertionPlan` extra fields and a test helper file**
- **Found during:** Task 2
- **Issue:** the D-14 post-check needs to know where the entry and the created headings landed; the planned `InsertionPlan(edit, firstInserted, insertedCount)` does not say. The plan's test files also share assertion code.
- **Fix:** added `entryIndex`, `dayHeadingIndex`, `yearHeadingIndex` (additive, defaults null) and a test-only `testsupport/InsertionAsserts.kt` (`heading`, `lf`, `modelOf`, `readyEdit`, `assertInsertion`).
- **Commits:** `425b162`, `77d5e96`

**Total deviations:** 2 auto-fixed (1 Rule 2, 1 Rule 3). **Impact:** additive only; no planned behavior changed. Phase 2 names matched the plan (`JournalModel.document`, `dominantIndentUnit.prefix`, `RejectReason`), so no renames to report.

## Known Stubs

None.

## Issues Encountered

- Phase 2 code review items WR-01/WR-02 (STATE.md blockers) concern `EditApplier` accepting an empty last line that vanishes on write and deleting a last line without final newline. Insertion never produces an empty last line (the last inserted line is always the entry, or an entry line before a trailing blank only when a line follows), so this plan is not affected; the issues remain open for the plans that delete or migrate.
- Spec bookkeeping (CLAUDE.md rule 5: ADRs for D-09, D-10, OQ2-OQ5, spec 03 section 3.8 wording, criteria checkboxes in spec 07) is not part of this plan's files; it belongs to the phase's spec closure plan (03-10), where the flagged assumption on malformed headings carrying D's date is also confirmed.

## Next Phase Readiness

Ready for 03-02. `Insertions`, `InsertionPlanner.at` and `InsertionPlanner.underDate` are the building blocks for the migration copy insertion and for the retry-on-fresh-content path of the conflict resolver.

## Self-Check: PASSED

- Files: all ten created files exist; commits `425b162`, `f8ab43b`, `77d5e96`, `88c23ac`, `04c70f6` are ancestors of HEAD.
- Acceptance criteria of all three tasks re-run and passing; `:core:test` (whole module) green.
