---
phase: 02-parser-and-writer
plan: 03
subsystem: core
tags: [kotlin-jvm, junit4, headings, spanish-dates, parse-02, malformed-day-heading]

requires:
  - phase: 02-parser-and-writer
    provides: RawLine / Document / LosslessCodec and fixtureDoc test support (plan 02-01)
provides:
  - SpanishDates (DAYS, MONTHS fixed tables, formatDayHeading, monthFromToken with numeric months per D-15)
  - HeadingParser (parseYear, dayShape, classifyDay) with DayShape and DayHeadingParse (Valid, Malformed, NotDayHeading)
  - DayHeadingTest (11 tests: fixture sweep, trailing-characters rule, every day of 2026, calendar boundaries, case/accent, non-ASCII digits, long lines)
affects: [02-04, 02-08, 02-09, phase-03]

actuals:
  tokens: 6500
  tasks: 3
  commits: 3
plan_head_before: 1534a00aa0aed2ff93ac3422349e74a756933d6d
plan_head_after: eece7ee8a1066d2613897596e6dbbf1cceaa8c9a

tech-stack:
  added: []
  patterns:
    - "Heading grammar is one anchored linear regex with single-level character classes; ASCII digits only, tokens stop at the first dot or whitespace"
    - "Classification is separate from rewriting: a date-shaped invalid heading is only reported (Malformed carries the DayShape), the fix lives in plan 02-08"
    - "Spanish names come from literal tables, never a JDK locale or formatter"

key-files:
  created:
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/dates/SpanishDates.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/HeadingParser.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/DayHeadingTest.kt
  modified: []

key-decisions:
  - "Trailing characters after the weekday token: option A chosen by the user (see Decisions)"
  - "monthFromToken accepts only ASCII letters for abbreviations, so a non-ASCII lookalike never matches a month"

patterns-established:
  - "The Task 1 contracts (DayShape fields, DayHeadingParse variants, function signatures) stayed unchanged while the trailing rule was added inside dayShape only"

requirements-completed: [PARSE-02]

coverage:
  - id: D1
    description: "Year headings are exactly `# ` plus 4 ASCII digits; valid day headings need two digits, exact month and weekday tables, an existing date and a matching weekday"
    requirement: PARSE-02
    verification:
      - kind: unit
        ref: "DayHeadingTest#malformedHeadingsFixture,parseYearIsStrict,everyDayOf2026FormatsAndParsesBack,calendarBoundaries,caseAndAccentAreMalformed"
        status: pass
    human_judgment: false
  - id: D2
    description: "Date-shaped invalid headings (one digit, wrong weekday, lowercase, nonexistent date, numeric or unknown month) are MalformedDayHeading; other ## lines are not day headings"
    requirement: PARSE-02
    verification:
      - kind: unit
        ref: "DayHeadingTest#malformedHeadingsFixture,nonAsciiDigitsAreNotDayHeadings,nonDateShapedLines"
        status: pass
    human_judgment: false
  - id: D3
    description: "monthFromToken reads abbreviations case-insensitively and 1-2 digit numbers 1..12, null otherwise"
    requirement: PARSE-02
    verification:
      - kind: unit
        ref: "DayHeadingTest#monthFromTokenReadsAbbreviationsAndNumbers"
        status: pass
    human_judgment: false
  - id: D4
    description: "Trailing whitespace after a valid-looking day heading is Malformed with the whitespace kept in DayShape.trailing; other trailing text is NotDayHeading; 200,000-char lines classify within 5 s"
    requirement: PARSE-02
    verification:
      - kind: unit
        ref: "DayHeadingTest#trailingCharactersFollowUserDecision,veryLongHeadingLineIsClassifiedQuickly"
        status: pass
    human_judgment: false

duration: 25min
completed: 2026-12-04
status: complete
---

# Phase 02 Plan 03: Heading grammar and Spanish dates Summary

**Year and day heading classification from fixed Spanish tables (valid, date-shaped MalformedDayHeading including numeric months and trailing whitespace, or not a heading), with a month-token reader for the heading fix.**

## Performance

- **Duration:** about 25 min across the checkpoint
- **Completed:** 2026-12-04
- **Tasks:** 3 (1 tracer, 1 decision checkpoint, 1 TDD)
- **Files created:** 3

## Accomplishments

- `SpanishDates` holds the literal `DAYS` and `MONTHS` tables from spec 03 section 3.3, `formatDayHeading` (two-digit day, `Locale.ROOT`) and `monthFromToken` (D-15 numeric months, case-insensitive ASCII abbreviations).
- `HeadingParser.classifyDay(text, year)` returns `Valid(date)`, `Malformed(shape)` or `NotDayHeading`; every heading line of `malformed-headings.md` is classified from its bytes as the plan specifies.
- Every day of 2026 round-trips through `formatDayHeading` and `classifyDay`; 29 Feb is valid in 2024 and malformed in 2026.
- The 200,000-character line cases (digits, token, trailing spaces) finish well inside the 5 s timeout (T-02-08).

## Task Commits

1. **Task 1 (tracer): date tables and heading classification** - `daad013` (feat)
2. **Task 2 (checkpoint:decision): trailing characters** - no commit; answered by the user (below)
3. **Task 3 (TDD): edge cases and the trailing rule** - `2906906` (test, RED), `eece7ee` (feat, GREEN)

## Decisions

**Task 2 checkpoint, user answer (verbatim): "A: whitespace=malformed (Recommended)".**

Meaning of option A as presented to the user: `## DD.Mmm.Ddd` followed only by spaces or tabs is `MalformedDayHeading` (its fix rewrites the line to `## DD.Mmm.Ddd`). Any other trailing text (for example `## 30.Nov.Lun nota`) is `OpaqueLine` (free-text heading). Fixture line 14 of `malformed-headings.md` (`## 30.Nov.Lun` plus a trailing space) is therefore `MalformedDayHeading` with `DayShape.trailing == " "`.

Implementation: `dayShape` ends its pattern with `([ \t]*)$` and stores the group as `trailing`. A line such as `## 30.Nov.Lun extra` does not match and falls to `NotDayHeading`.

For later plans:
- Plan 02-08 (heading fix of line 14): the fix drops `trailing`; `Malformed.shape.trailing` is the whitespace to remove.
- Plan 02-09 (ADR text for D-15 and spec 03 section 3.2): record this rule. `.spec/decisions.md` and spec 03 were deliberately not edited here, because plan 02-09 owns them and guards their prefix hash.

## Files Created/Modified

- `core/src/main/kotlin/dev/tonatiuham/dotmark/core/dates/SpanishDates.kt` - fixed tables, heading formatter, month token reader
- `core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/HeadingParser.kt` - year parse, day shape, classification
- `core/src/test/kotlin/dev/tonatiuham/dotmark/core/DayHeadingTest.kt` - PARSE-02 heading tests

## Deviations from Plan

None - plan executed exactly as written. Task 3 was split into a RED test commit and a GREEN implementation commit per the TDD flow.

## Flagged Assumption

The plan flags that the edge probe's one `unclassified` PARSE-02 edge was assumed to be the calendar-boundary case (`## 29.Feb.Dom` in 2026, `## 00.Nov.Lun`, `## 32.Dic.Lun`, non-ASCII day digits). All are covered and pass; the user confirms or corrects this at plan 02-09's review checkpoint.

## Known Stubs

None.

## Threat Flags

None. No new endpoints, auth paths or schema; the only boundary is journal line text into `HeadingParser`, already covered by T-02-08 and T-02-09.

## Verification

- `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :core:test --tests '*DayHeadingTest*'`: BUILD SUCCESSFUL, `tests="11" failures="0" errors="0"`.
- Acceptance greps: table literals each appear once, no `Locale("es`, 11 `@Test` (at least 8 required), one `fun monthFromToken`.

## Self-Check: PASSED

Created files exist, commits `daad013`, `2906906` and `eece7ee` are ancestors of HEAD.
