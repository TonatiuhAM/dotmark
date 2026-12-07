---
phase: 05-inner-screen
plan: 03
subsystem: domain
tags: [projection, day-view, fechas, month-label, tdd, pure-kotlin]

requires:
  - phase: 05-inner-screen
    provides: CONTEXT decisions D-01 and D-03, Q5, ADR-207 reading (b) for notes in the day view
provides:
  - Projections.day(model, date) with the same row keys as the five lists
  - daysWithEntries(model) and MonthGroup grouped by month, newest first
  - monthLabel(YearMonth) and MONTH_NAMES (full Spanish names)
affects: [05-04 day view and Fechas section, 05-10 spec close-out]

plan_head_before: eb5a340a27b56a3d24030b6bec2ab476f70fe8d2
plan_head_after: 07fbbd0af5441435dc326898a9970a26b58fa2de
actuals:
  tokens: 14000
  tasks: 2
  commits: 4

tech-stack:
  added: []
  patterns: [pure projection over JournalModel, one linear pass, rows built by the shared RowFactory]

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/domain/projection/DaysIndex.kt
    - app/src/test/java/dev/tonatiuham/dotmark/domain/DayProjectionTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/domain/DaysIndexTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/domain/projection/Projections.kt
    - app/src/main/java/dev/tonatiuham/dotmark/domain/projection/DateLabel.kt

key-decisions:
  - "Projections.day has no ListOptions parameter: notes are always shown in the day view (D-01, ADR-207 reading b)"
  - "daysWithEntries applies the availableTags rule: a day counts only through a dated valid Task or Note"

requirements-completed: [LAY-04]

coverage:
  - id: D1
    description: "Projections.day lists a day's valid entries in file order with children at depth + 1, no context rows, no malformed lines, list-equal keys, notes always shown"
    requirement: "LAY-04"
    verification:
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/domain/DayProjectionTest.kt"
        status: pass
    human_judgment: false
  - id: D2
    description: "daysWithEntries groups days by month newest first, future days included, no empty/malformed-only/undated days, duplicates once"
    requirement: "LAY-04"
    verification:
      - kind: test
        ref: "app/src/test/java/dev/tonatiuham/dotmark/domain/DaysIndexTest.kt"
        status: pass
    human_judgment: false
  - id: D3
    description: "monthLabel reads the full Spanish month name and year from a fixed table; domain stays free of android imports"
    requirement: "LAY-04"
    verification:
      - kind: test
        ref: "DaysIndexTest#monthLabelIsTheFullSpanishNameAndTheYear; ArchitectureGuardTest"
        status: pass
    human_judgment: false

duration: 10 min
completed: 2026-12-07
status: complete
---

# Phase 5 Plan 03: Day projection and days index Summary

**Pure `Projections.day` (a day's valid entries in file order with list-equal keys) and `daysWithEntries` (days by month, newest first) plus the fixed-table Spanish `monthLabel`, all proven on the JVM.**

## Accomplishments

- `Projections.day(model, date)`: first-level Task and Note lines of the date in file order, children at depth + 1, MalformedEntry left out (Q5), no context rows, built by `RowFactory` so keys equal those of Pendientes. Notes always appear (no `ListOptions`).
- `daysWithEntries(model)` and `MonthGroup`: single pass, set of dates with a dated valid entry, grouped by `YearMonth`, months and days descending, future days included.
- `monthLabel(YearMonth)` and `MONTH_NAMES` (Enero to Diciembre) in `DateLabel.kt`, no JDK formatter or locale.
- 12 new tests (7 day projection, 5 days index). Full suite `:core:test :app:testDebugUnitTest :app:assembleDebug` green: 977 tests, 0 failures (baseline 965).

## Task Commits

1. Task 1 RED: `ec70819` test(05-03) failing day projection tests
2. Task 1 GREEN: `5618c4f` feat(05-03) Projections.day
3. Task 2 RED: `64f12ce` test(05-03) failing days index and month label tests
4. Task 2 GREEN: `07fbbd0` feat(05-03) days index and month label

## Deviations from Plan

None - plan executed exactly as written.

## Known Stubs

None.

## Threat Flags

None. The functions only read the model; ArchitectureGuardTest `domainIsPure` passes (T-05-07), each function is a single linear pass (T-05-06).

## Notes

Spec files were not touched by this plan (no spec criteria are tied to it); the Estado and criteria close-out is plan 05-10.

## Self-Check: PASSED

- Created files exist: DaysIndex.kt, DayProjectionTest.kt, DaysIndexTest.kt (FOUND)
- Commits ec70819, 5618c4f, 64f12ce, 07fbbd0 are ancestors of HEAD (FOUND)
- Acceptance greps: `fun day(` 1, DayProjectionTest `@Test` 7, `fun daysWithEntries` 1, `Septiembre` 1, `import android` in DaysIndex.kt 0
