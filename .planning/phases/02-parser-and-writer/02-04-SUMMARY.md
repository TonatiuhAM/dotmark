---
phase: 02-parser-and-writer
plan: 04
subsystem: core
tags: [kotlin-jvm, junit4, parser, classification, tags, original-date, parse-01, parse-02, parse-03, parse-04, parse-05]

requires:
  - phase: 02-parser-and-writer
    provides: Document, RawLine, LosslessCodec and test support (02-01); HeadingParser (02-03)
provides:
  - TaskState (+ fromStateChar), LineKind (YearHeading, DayHeading, MalformedDayHeading, OpaqueLine, Entry, Task, Note, MalformedEntry)
  - JournalModel (size, kindAt, dateOf, yearOf) over a Document
  - EntryScanner.scan (context-free entry grammar, the D-14 re-parse oracle), TagScanner.scan, JournalParser.parse
  - ClassificationTest, TaskStateTest, TagTest, OriginalDateTest
affects: [02-05 effective tags, 02-06 to 02-08 writers, 02-09 ADR and review checkpoint, phase 3 insertion, phase 4 use cases]

plan_head_before: 72ead4889efd398c40d64400fe119764bc2cea34
plan_head_after: 9be27bcb6ecaac0837859ad8caaf2e56b04e3b47

actuals:
  tokens: 6800
  tasks: 3
  commits: 3

tech-stack:
  added: []
  patterns:
    - "Classification is one read-only top-to-bottom pass threading currentYear and lastValidDay; the Document is never touched"
    - "Entry grammar, indentation and tags are hand-written linear scanners; MalformedEntry is outside the Entry hierarchy and carries the parsed inner entry"
    - "Real-fixture tests report line index and kind only (ADR-079)"

key-files:
  created:
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/TaskState.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/LineKind.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/JournalModel.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/EntryScanner.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/TagScanner.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/JournalParser.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/ClassificationTest.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/TaskStateTest.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/TagTest.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/OriginalDateTest.kt
  modified: []

key-decisions:
  - "A year heading does not reset the original date (flagged assumption, literal 03 section 3.3): an entry after `# AAAA` and before that year's first valid day heading takes the nearest valid DayHeading above; two-years.md pins it. For the user at plan 02-09's checkpoint."
  - "dateOf is non-null only for Task, Note and MalformedEntry; headings and opaque lines (including ==SECCION== inside a day) have no original date"
  - "stateOffset is indent.length + 3 relative to the scanned text; inside a MalformedEntry the inner task has indent empty, so its offset is relative to the text after the invalid indentation"

requirements-completed: [PARSE-01, PARSE-02, PARSE-03, PARSE-04, PARSE-05]

duration: 10min
completed: 2026-12-03
status: complete
---

# Phase 2 Plan 04: Line classification, own tags and original dates Summary

**A single read-only pass classifies every line into exactly one kind (year, day, malformed day heading, task with exact state code point, note, malformed entry, opaque), reading indentation validity and own tags with linear scanners and attaching each entry's original date, proven on the spec example, every synthetic fixture and the real fixture.**

## Performance

- **Duration:** ~10 min
- **Tasks:** 3 of 3 (Task 1 tracer, Tasks 2 and 3 test-driven)
- **Files:** 10 created (6 main, 4 test)

## Accomplishments

- `JournalParser.parse` follows the 03 section 3.2 precedence (YearHeading, DayHeading, MalformedDayHeading, Task, Note, MalformedEntry, OpaqueLine); everything before the first `# AAAA` is OpaqueLine (03 section 6).
- `EntryScanner.scan` is context-free: valid indentation is empty, only tabs, or only spaces in multiples of 4; anything else makes an entry-looking line a `MalformedEntry` holding the parsed inner Task or Note. The state is exactly one code point (`- [🎉]` is UNKNOWN with `stateOffset` 3); `- [ ]`, `- [ ] ` and `- [ ]texto` give text empty, empty and `texto`; `- []` and `- [ab]` are Notes.
- `TagScanner.scan` reads leading `$NAME: ` prefixes (ASCII letters, digits, `_`; exactly one space consumed), uppercases with `Locale.ROOT` (verified under a Turkish default locale), and leaves `$PSICO:texto`, `$CAFÉ:`, `$Ñ:`, `$: x` and mid-text `$` as text. Text is never trimmed.
- Original dates: malformed headings keep the last valid date, duplicate valid headings both date their entries, entries with no valid day above have `null`, and `# AAAA` does not reset the date.
- `ClassificationTest.realFixtureEveryLineOneKind` ran on the real fixture (`skipped="0"`): model size equals the line count, every line before the first year heading is OpaqueLine, and the document bytes are unchanged after parsing. Failure messages carry index and kind only.
- Full `:core:test` green: 6 suites, `failures="0" errors="0" skipped="0"` throughout. A mutation check (indent modulus 4 to 2) made `TaskStateTest.indentationValidity` fail, so the tests discriminate.

## Task Commits

1. **Task 1 (tracer): bytes to classified, dated model** - `37d3985` (feat)
2. **Task 2: states, empty texts, code-point state, indentation validity, precedence** - `61cc30a` (test)
3. **Task 3: own tags and original dates** - `9be27bc` (test)

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Plan wording] dateOf assertion range in the spec example**
- **Found during:** Task 1
- **Issue:** The plan lists `dateOf 5..14 and 17 = 2026-11-30`, but line 9 (`==PSICOLOGA==`) is an OpaqueLine inside that range and the plan's own model rule gives non-entries a null date (03 section 3.3 defines the original date for entries only).
- **Fix:** The test asserts the date on entry lines only (5-8, 10-14, 17) and asserts null for line 9 and the non-entry lines. No production change.
- **Files modified:** `ClassificationTest.kt`
- **Commit:** `37d3985`

### TDD gate note (Tasks 2 and 3)

The Task 1 tracer, as specified in the plan, already implements the complete entry grammar, tag scanner and date threading, so the Task 2 and Task 3 tests passed on first run and a failing RED could not be produced (tdd.md "Unexpected GREEN" rule). Investigated: the tests are not vacuous (mutation check above), and the plan itself says to fix production code "only where a case fails". The tests were committed as `test(02-04)` with no `feat` follow-up; this is a missing RED/GREEN split, flagged here per the fail-fast rule, not a defect.

**Total deviations:** 1 auto-fixed (plan wording), 1 TDD-gate note. **Impact:** none on behavior or scope.

## Authentication Gates

None.

## Known Stubs

None.

## Threat Flags

None. T-02-10 (spec-ordered classification, MalformedEntry kept out of Entry), T-02-11 (linear scanners, no regex added here) and T-02-12 (index and kind only for the real fixture) are implemented as planned.

## Issues Encountered

None.

## Notes for later plans

- 02-05 builds effective (inherited) tags on top of `Entry.level` and `Entry.tags`; this plan exposes own tags only.
- 02-07 and 02-08 can call `EntryScanner.scan` as the D-14 re-parse check; a `MalformedEntry`'s `inner.stateOffset` is relative to the text after the invalid indentation.
- 02-09 must list the flagged assumption (year heading does not reset the original date) for the user, and record the glossary-name deviations as an ADR.

## Self-Check: PASSED

- All ten created files exist on disk (6 main, 4 test).
- Commits `37d3985`, `61cc30a`, `9be27bc` are ancestors of HEAD; `git rev-list --count 72ead48..HEAD` = 3 at the last task commit.
- Acceptance greps: 6 data classes in `LineKind.kt`, 1 `data object OpaqueLine`, 1 `EntryScanner.scan` in `JournalParser.kt`, `@Test` counts 9 / 5 / 7 (TaskStateTest / TagTest / OriginalDateTest), 1 `Locale.ROOT` in `TagScanner.kt`.
