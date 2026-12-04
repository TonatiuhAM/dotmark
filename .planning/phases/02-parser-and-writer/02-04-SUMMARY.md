---
phase: 02-parser-and-writer
plan: 04
subsystem: core
tags: [kotlin-jvm, junit4, parser, line-kind, entry-scanner, tags, original-date, parse-01, parse-03, parse-05]

requires:
  - phase: 02-parser-and-writer
    provides: Document / LosslessCodec and fixtureDoc / doc test support (plan 02-01)
  - phase: 02-parser-and-writer
    provides: HeadingParser (parseYear, classifyDay) and DayShape (plan 02-03)
provides:
  - TaskState (+ fromStateChar) and sealed LineKind with Entry, Task, Note, MalformedEntry, YearHeading, DayHeading, MalformedDayHeading, OpaqueLine
  - JournalModel (document, size, kindAt, dateOf, yearOf), immutable
  - EntryScanner.scan (context-free entry grammar, the D-14 re-parse oracle for plans 02-07 and 02-08)
  - TagScanner.scan (own tags, uppercased with Locale.ROOT)
  - JournalParser.parse (single top-to-bottom classification pass, read-only)
  - ClassificationTest, TaskStateTest, TagTest, OriginalDateTest
affects: [02-05, 02-06, 02-07, 02-08, 02-09, phase-03, phase-04]

actuals:
  tokens: 7500
  tasks: 3
  commits: 3
plan_head_before: 98cffe932d9ac5b2af3244c2e156ed1b8a06740d
plan_head_after: df50692eb24347e000f3ac803b32e819b02f707a

tech-stack:
  added: []
  patterns:
    - "Classification is one pass threading currentYear and lastValidDay; kinds, dates and years are parallel per-line lists indexed like the Document"
    - "MalformedEntry is not an Entry (D-10); its inner Task/Note is scanned with indent \"\" and level 0, so inner.stateOffset is relative to the text after the invalid indent"
    - "Scanners are hand-written and linear (indent, checkbox, tags); no regex for entries or tags"
    - "Tests on the real fixture report index and kind only, never line text (ADR-079)"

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
  - "A `# AAAA` line does not reset the original date (flagged assumption, literal 03 section 3.3); two-years.md pins it and plan 02-09's checkpoint lists it for the user"
  - "Only entries (Task, Note, MalformedEntry) carry a date; headings, opaque lines (including ==SECCION==) have dateOf null"
  - "Line text never enters the model: kinds carry only parsed fields, the Document stays the source of truth for bytes"

patterns-established:
  - "JournalModel line i is Document line i; counts of each kind sum to the line count on every synthetic fixture"

requirements-completed: [PARSE-01, PARSE-02, PARSE-03]
requirements-partial: [PARSE-04, PARSE-05]  # indentation validity and own tags only; hierarchy and effective tags are plan 02-05

coverage:
  - id: D1
    description: "Every line has exactly one LineKind in spec order; lines before the first year are OpaqueLine; spec-example.md classifies as listed in 03 section 3.12.1"
    requirement: PARSE-01
    verification:
      - kind: unit
        ref: "ClassificationTest#specExample,realFixtureEveryLineOneKind (skipped=0),precedencePutsHeadingsBeforeOpaqueAndEntriesBeforeNotes,modelLineIndexMatchesDocumentLineIndex,parsingDoesNotChangeTheDocument"
        status: pass
      - kind: unit
        ref: "TaskStateTest#everySyntheticFixtureHasOneKindPerLine,beforeFirstYearIsOpaque,sectionMarkerAndWhitespaceOnlyLinesAreOpaque,emptyDocumentHasZeroLines"
        status: pass
    human_judgment: false
  - id: D2
    description: "States map exactly (space, x, >, - and /, any other code point UNKNOWN); empty texts; state is one code point at stateOffset indent.length + 3"
    requirement: PARSE-03
    verification:
      - kind: unit
        ref: "TaskStateTest#fromStateCharMapsEveryCode,statesFixture,emptyTextsFixture,codePointStateAtOffsetWithIndent,precedenceAndOpaqueShapes"
        status: pass
    human_judgment: false
  - id: D3
    description: "Indentation validity: empty, tabs only, or spaces in multiples of 4 is valid; 1-3 or 5 spaces and any tab/space mix are MalformedEntry keeping the inner task or note"
    requirement: PARSE-04
    verification:
      - kind: unit
        ref: "TaskStateTest#indentationValidityFixtures"
        status: pass
    human_judgment: false
  - id: D4
    description: "Own tags: leading $NAME: prefixes, ASCII only, uppercased with Locale.ROOT, one space consumed, non-conforming prefixes are text; scanner is linear on 200,000-char inputs"
    requirement: PARSE-05
    verification:
      - kind: unit
        ref: "TagTest#tagsFixture,inlineEdges,scannerKeepsRemainderUnmodified,longAdversarialPrefixesStayLinear"
        status: pass
    human_judgment: false
  - id: D5
    description: "Original date is the nearest valid DayHeading above; malformed headings keep the last date; duplicates date both; undated entries null; year heading does not reset the date"
    requirement: PARSE-02
    verification:
      - kind: unit
        ref: "OriginalDateTest#malformedHeadingKeepsTheLastValidDate,duplicateValidHeadingsBothDateTheirEntries,entryWithNoDayHeadingAboveHasNoDate,entriesBeforeTheFirstYearHaveNoDateAndNoYear,yearHeadingDoesNotResetTheOriginalDate,dayHeadingsUseTheirOwnYear,malformedEntryIsDatedToo,nonEntryLinesCarryNoDate"
        status: pass
    human_judgment: false

duration: 15min
completed: 2026-12-04
status: complete
---

# Phase 2 Plan 04: Line classification, own tags and original dates Summary

**A single read-only pass that gives every journal line exactly one LineKind (headings with year context, tasks with their exact state code point, notes, malformed entries, opaque lines), parses own `$TAG: ` prefixes and attaches each entry's original date, proven on the spec example, 23 versioned fixtures and the real journal.**

## Performance

- **Duration:** about 15 min
- **Completed:** 2026-12-04
- **Tasks:** 3 (1 tracer, 2 TDD)
- **Files created:** 10 (6 main, 4 test)

## Accomplishments

- Tracer: `spec-example.md` classifies exactly as 03 section 3.12.1 lists (18 lines) and the real fixture parses with every pre-year line `OpaqueLine`, bytes unchanged; `ClassificationTest` reported `skipped="0"` before any expansion.
- `EntryScanner` is context-free and reusable by the D-14 re-parse checks of the writer plans: it handles one-code-point states (emoji at `stateOffset` indent+3), empty texts, tab/space/mixed indentation and returns `MalformedEntry` while keeping the parsed inner task or note.
- `TagScanner` consumes exactly one space per prefix, keeps the remainder unmodified and stays linear on 200,000-character names and 50,000 chained prefixes.
- `JournalModel` exposes `kindAt`, `dateOf`, `yearOf`; kind counts sum to the line count on every synthetic fixture.
- Whole `:core:test` is green: 82 tests, all `skipped="0"` (DayHeading 11, FixtureIntegrity 9, OriginalDate 8, Classification 5, RoundTrip 13, Tag 4, TaskState 10, EditInverse 22).

## Task Commits

1. **Task 1 (tracer): classified, dated model for the spec example and the real fixture** - `0d40fa3` (feat)
2. **Task 2 (TDD): states, empty texts, code-point state, indentation validity, precedence** - `0808def` (test)
3. **Task 3 (TDD): own tags and original dates** - `df50692` (test)

No GREEN commits followed Tasks 2 and 3 because no production change was needed (see TDD Gate Compliance).

## TDD Gate Compliance

Tasks 2 and 3 are `tdd="true"`, but the Task 1 tracer already contained the complete, production-quality `EntryScanner`, `TagScanner` and `JournalParser` described in the plan. The new tests were written first and ran green on the first execution; there was no failing RED stage and nothing to turn GREEN, so those tasks are single `test(...)` commits and no `feat` commit follows. No test was weakened to reach green. The only failing run was in Task 1 (below) and it was a test expectation, not production code.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Test expectation] `dateOf` for line 9 of spec-example.md**
- **Found during:** Task 1 first test run
- **Issue:** The plan says "dateOf 5..14 and 17 = 2026-11-30", but line 9 is `==PSICOLOGA==`, an OpaqueLine. By the plan's own rule (date recorded for Task, Note and MalformedEntry, null for other kinds) its date is null.
- **Fix:** The test asserts the date for entries only (5..14 except 9, and 17) and asserts null for line 9 and the other non-entry lines.
- **Files modified:** `ClassificationTest.kt`
- **Commit:** `0d40fa3`

### Minor adaptations

**2. [Interpretation] Test placement**
- Task 2 lists extra `ClassificationTest` cases; the fixture-sweep, precedence and empty-document cases live in `TaskStateTest` (same task, same files list) with two additions (`precedencePutsHeadingsBeforeOpaqueAndEntriesBeforeNotes`, `modelLineIndexMatchesDocumentLineIndex`) in `ClassificationTest`.

**3. [Environment] Commands split to satisfy the worktree command checker**
- Compound shell lines (heredocs, chained git commands) were refused by the sandbox and re-run as plain separate commands or with the Write tool. No effect on results.

Extra tests beyond the plan list (all within must_haves): `parsingDoesNotChangeTheDocument`, `scannerKeepsRemainderUnmodified`, `longAdversarialPrefixesStayLinear`, `dayHeadingsUseTheirOwnYear`, `malformedEntryIsDatedToo`, `nonEntryLinesCarryNoDate`, `entriesBeforeTheFirstYearHaveNoDateAndNoYear`.

**Total deviations:** 1 auto-fixed (test expectation), 2 minor adaptations. **Impact:** none on behavior or later plans.

## Flagged Assumptions (for plan 02-09's checkpoint)

- A `# AAAA` line does not reset the original date: in `two-years.md`, the entry on line 6 (after `# 2026`, before 2026's first valid day heading) is dated 2027-01-01, the nearest valid DayHeading above. This is the literal reading of 03 section 3.3 and is pinned by `OriginalDateTest#yearHeadingDoesNotResetTheOriginalDate`.
- Day headings after the user decision of plan 02-03 (trailing whitespace is Malformed, other trailing text is opaque) flow through unchanged; `malformed-headings.md` line 14 is `MalformedDayHeading` and later lines keep the last valid date.

## Authentication Gates

None.

## Known Stubs

None.

## Threat Flags

None. T-02-10 (spec-ordered classification, exhaustive fixture tests, MalformedEntry kept out of Entry), T-02-11 (linear hand-written scanners, 200,000-character tests) and T-02-12 (real-fixture messages carry index and kind only) are mitigated as planned; T-02-SC accepted, no dependency added.

## Spec bookkeeping

No spec Estado, acceptance checkbox or `.spec/decisions.md` entry was changed here. Names follow `.spec/glossary.md` (`Entry`, `Task`, `Note`, `TaskState`, `MalformedEntry`, `MalformedDayHeading`); the glossary-level deviation (MalformedEntry not an Entry, JournalModel) and the spec status updates are owned by plan 02-09.

## Next Phase Readiness

Ready for 02-05 onward: `JournalParser.parse`, `JournalModel`, `LineKind` and `EntryScanner.scan` are available. Writers must re-parse produced lines with `EntryScanner.scan`; note that `MalformedEntry.inner.stateOffset` is relative to the text after the invalid indent, not to the line start.

## Self-Check: PASSED

- Created files exist: all 10 sources and tests listed under key-files.
- Commits `0d40fa3`, `0808def`, `df50692` are ancestors of HEAD; `git rev-list --count` from `plan_head_before` is 3.
- `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :core:test` is green with no skipped tests; `fixtures/private` is git-ignored and untracked.
