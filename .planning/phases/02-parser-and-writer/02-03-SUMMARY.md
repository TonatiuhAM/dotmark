---
phase: 02-parser-and-writer
plan: 03
subsystem: core
tags: [kotlin-jvm, junit4, headings, spanish-dates, parse-02]

requires:
  - phase: 02-parser-and-writer
    provides: LosslessCodec, Document, RawLine and Fixtures from plan 02-01
provides:
  - SpanishDates (fixed DAYS / MONTHS tables, formatDayHeading, monthFromToken)
  - HeadingParser (parseYear, dayShape, classifyDay) with DayShape and DayHeadingParse (Valid / Malformed / NotDayHeading)
  - DayHeadingTest (9 tests) covering PARSE-02 heading validation
affects: [02-04 document parse, 02-08 heading fix, 02-09 ADR and review checkpoint]

plan_head_before: 605c511ba9375b88786ae1fd6bdc4b79168ba78d
plan_head_after: 09ecd4c3f9df4307e774afa89debb50ce445dd98

actuals:
  tokens: 5500
  tasks: 3
  commits: 3

tech-stack:
  added: []
  patterns:
    - "Heading grammar is one anchored regex with single-level character classes and ASCII-only digits; validity (exact tables, java.time existence and weekday) is checked after the shape match"
    - "Date names come from fixed tables, never a JDK locale"

key-files:
  created:
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/dates/SpanishDates.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/parse/HeadingParser.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/DayHeadingTest.kt
  modified: []

key-decisions:
  - "Task 2 decision, option A (user reply: \"Opcion A\"): `## DD.Mmm.Ddd` followed only by trailing spaces or tabs is MalformedDayHeading and its fix rewrites the line to `## DD.Mmm.Ddd` without the trailing whitespace; `## DD.Mmm.Ddd` followed by any other trailing text (for example `## 30.Nov.Lun nota`) is OpaqueLine (free-text heading)"

requirements-completed: [PARSE-02]

duration: 15min
completed: 2026-12-03
status: complete
---

# Phase 2 Plan 03: Spanish dates and heading grammar Summary

**Fixed Spanish date tables and a linear heading classifier that separates valid day headings, date-shaped malformed ones (numeric months, wrong weekdays, impossible dates, trailing whitespace) and free-text headings, proven on the real fixture bytes and on every day of 2026.**

## Performance

- **Duration:** ~15 min (Task 3 after the checkpoint)
- **Tasks:** 3 of 3 (Task 2 was the user decision checkpoint)
- **Files:** 3 created

## Accomplishments

- `SpanishDates` holds the 03 section 3.3 tables, `formatDayHeading` and `monthFromToken` (case-insensitive ASCII abbreviation, or 1-2 digit number 1..12, `09` -> 9; `Oc`, `13`, `00`, `Sept`, empty -> null) for the plan 02-08 fix.
- `HeadingParser.classifyDay` returns Valid only for two ASCII digits, exact table tokens, an existing date in the year and a matching weekday; every other date-shaped line is Malformed; others are NotDayHeading.
- `formatDayHeading` of each of the 365 days of 2026 classifies back as Valid with the same date (12 months and 7 weekdays asserted). Leap day valid in 2024 (`## 29.Feb.Jue`), malformed in 2026; `## 00.Nov.Lun`, `## 32.Dic.Lun`, accented, lowercase and uppercase tokens are Malformed; Arabic-Indic and full-width digits are NotDayHeading.
- 200,000-char lines (three shapes) classify within the 5 s timeout (T-02-08).
- `DayHeadingTest`: `tests="9" skipped="0" failures="0" errors="0"`; full `:core:test` green.

## Decisions

Task 2 (checkpoint:decision, blocking-human), answered by the user in session: **"Opcion A"**.

Rule as implemented: `## DD.Mmm.Ddd` followed only by trailing spaces or tabs = MalformedDayHeading, whose fix rewrites the line to `## DD.Mmm.Ddd` without the trailing whitespace; `## DD.Mmm.Ddd` followed by any other trailing text (for example `## 30.Nov.Lun nota`) = OpaqueLine (free-text heading).

Implementation: `dayShape` captures `([ \t]*)` after the weekday token as `DayShape.trailing`; `classifyDay` treats a non-empty `trailing` as Malformed. In malformed-headings.md, line 14 (`## 30.Nov.Lun` plus a space) is Malformed with `trailing == " "`.

For plan 02-08: the heading fix of line 14 must produce `## 30.Nov.Lun` (weekday recomputed/kept as the date requires) with no trailing whitespace. For plan 02-09: the ADR text for this rule is that plan's job; spec 03 section 3.2 is silent on trailing characters and was not edited here, nor was `.spec/decisions.md` (the plan assigns the ADR to 02-09).

## Task Commits

1. **Task 1 (tracer): Spanish date tables and heading classification from fixture bytes** - `7d437b1` (feat)
2. **Task 2: trailing-characters decision** - user checkpoint, no commit (answer recorded above)
3. **Task 3 RED: edge-case tests and trailing rule** - `8729628` (test)
4. **Task 3 GREEN: `dayShape` captures trailing spaces/tabs** - `09ecd4c` (feat)

## Deviations from Plan

None - plan executed exactly as written. (Only the `trailing` capture changed in `HeadingParser`; no API was added beyond Task 1's.)

## Authentication Gates

None.

## Known Stubs

None.

## Threat Flags

None. Pure Kotlin string classification; T-02-08 (linear anchored pattern, long-line test) and T-02-09 (strict validity, every date-shaped invalid heading surfaces as Malformed) are implemented and tested.

## Issues Encountered

None. The flagged assumption about the calendar-boundary edge is covered by tests and stays for the user's confirmation at plan 02-09's review checkpoint.

## Self-Check: PASSED

- Files exist: `SpanishDates.kt`, `HeadingParser.kt`, `DayHeadingTest.kt`.
- Commits `7d437b1`, `8729628`, `09ecd4c` are ancestors of HEAD; `git rev-list --count 605c511..HEAD` = 3.
- `@Test` count 9 (>= 8); `fun monthFromToken` count 1; no `Locale("es` in `SpanishDates.kt`.
