---
phase: 04-outer-screen-app
plan: 06
subsystem: domain
tags: [projection, kotlin, views, notes, spec-05, spec-08, tdd]
status: complete

requires:
  - phase: 04-outer-screen-app
    provides: 04-01 EntryRow/ProjectedList/Projections tracer and modelOf test helper
  - phase: 04-outer-screen-app
    provides: 04-02 ADR-144..ADR-147 (hierarchy, recent-done count, date label)
provides:
  - Projections.pendientes/terminadas/migradas/canceladas(model, ListOptions), notas(model), recentDone(model, count), forScreen
  - ListOptions(showNotes) and ListScreen (PENDIENTES, TERMINADAS, MIGRADAS, CANCELADAS, NOTAS)
  - originalDateLabel(date, today)
  - FormatProblems.of(model) with ProblemKind, FormatProblem, FormatProblemList.count
affects: [04-08, 04-12, 04-14, 04-15, 04-21]

actuals:
  tokens: 8300
  tasks: 3
  commits: 7
plan_head_before: 66c972544920cb1b3894a4937caf24e019523b72
plan_head_after: da320680b8a279db9604aa3d6216e5ece605ecc4

tech-stack:
  added: []
  patterns:
    - "One generic list builder: a qualifying pass per screen, a reverse pass that pulls the ancestors of every qualifying task, then a block per first-level root newest date first and file order within a day"
    - "findMigrationCopy runs once per [>] task and only for Pendientes"
    - "Row key = [recent|]epochDay|depth|rawText|occurrence; the recent-done block carries a prefix so its keys never collide with context rows of Pendientes in one lazy list"
    - "Date label built from SpanishDates.DAYS and MONTHS with padStart, never DateTimeFormatter"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/domain/projection/DateLabel.kt
    - app/src/main/java/dev/tonatiuham/dotmark/domain/projection/FormatProblems.kt
    - app/src/test/java/dev/tonatiuham/dotmark/domain/ProjectionTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/domain/NotesTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/domain/projection/EntryRow.kt
    - app/src/main/java/dev/tonatiuham/dotmark/domain/projection/Projections.kt

key-decisions:
  - "Context rows follow ADR-144 literally: every ancestor of a qualifying task is shown as a context row in its own state style, and child notes are shown under every shown entry, context rows included"
  - "A day counts as having a visible task only through qualifying Task rows (a MalformedEntry does not make its day's notes appear)"
  - "In Pendientes a [>] original counts as pending-copy only when findMigrationCopy returns a task in state PENDING (an UNKNOWN copy does not keep the original on the home)"
  - "In Notas a note whose parent is a task is listed at depth 0; depth counts only note ancestors because tasks are not part of that list"

patterns-established:
  - "recentDone keys are prefixed so one LazyColumn can hold Pendientes rows and the recent-done block"

requirements-completed: []

coverage:
  - id: D1
    description: "Pendientes lists every [ ] and UNKNOWN task, [>] originals whose copy is pending, malformed entries and day notes, newest date first then file order, never an undated entry"
    requirement: "VIEW-01"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/domain/ProjectionTest.kt#pendientesOrdersByDateDescendingThenFileOrderIncludingFutureDays, #unknownTasksAreIncludedAndUndatedEntriesAreNot, #migratedOriginalIsShownOnlyWhilePendingCopyExists, #taskMigratedSeveralTimesShowsOnlyTheOriginalWhoseCopyIsPending, #malformedEntryWithDateIsShownAsMalformed, #dayNotesAppearInFileOrderOnlyOnDaysWithAVisibleTask"
        status: pass
    human_judgment: false
  - id: D2
    description: "Hierarchy rule of ADR-144: a qualifying child is preceded by its ancestors as context rows; only child tasks that qualify and every child note appear under a shown entry"
    requirement: "VIEW-01"
    verification:
      - kind: unit
        ref: "ProjectionTest#doneParentWithPendingChildBringsTheParentAsContext, #pendingParentShowsChildNotesButNotChildrenOfOtherStates, #ancestorsAreBroughtAllTheWayUp, #hierarchyAppliesToEveryList"
        status: pass
    human_judgment: false
  - id: D3
    description: "The recent-done block holds the N newest first-level [x] tasks with their done children, empty for N = 0 or no done tasks"
    requirement: "VIEW-01"
    verification:
      - kind: unit
        ref: "ProjectionTest#recentDoneHoldsTheNewestFirstLevelDoneTasks, #recentDoneCarriesEachTasksDoneChildrenOnly, #recentDoneIsEmptyWithZeroOrNoDoneTasksAndShortWithFewer, #recentDoneWithNoPendingStillWorks, #recentDoneKeysNeverCollideWithPendientesKeys"
        status: pass
    human_judgment: false
  - id: D4
    description: "Terminadas, Migradas and Canceladas hold exactly their states ([-] and [/] together), newest heading date first, and every [>] appears in Migradas whether or not it has a copy"
    requirement: "VIEW-02"
    verification:
      - kind: unit
        ref: "ProjectionTest#eachStateListHoldsOnlyItsOwnStateNewestDayFirstThenFileOrder, #emptyStateListsAreEmpty, #migradasListsEveryMigratedTaskEvenWithoutACopy, #dayNotesFollowTheSameRuleInEveryList, #forScreenDispatchesToTheFiveProjections, #stateListKeysSurviveChangesElsewhere"
        status: pass
    human_judgment: false
  - id: D5
    description: "Notas lists every dated note newest first with date, uppercase tags and indented child notes; empty and single cases; text unchanged"
    requirement: "NOTE-01"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/domain/NotesTest.kt (8 tests)"
        status: pass
    human_judgment: false
  - id: D6
    description: "The original date label is the heading text without '## ' plus ' · YYYY' only outside the current year (ADR-147), checked against the heading formatter over 401 days"
    requirement: "VIEW-02"
    verification:
      - kind: unit
        ref: "ProjectionTest#dateLabelOmitsTheYearOnlyInTheCurrentYear, #dateLabelEqualsTheHeadingTextWithoutTheMarker"
        status: pass
    human_judgment: false
  - id: D7
    description: "FormatProblems.of lists every MalformedEntry and MalformedDayHeading in file order with kind, index and text, count zero on a clean file"
    requirement: "VIEW-01"
    verification:
      - kind: unit
        ref: "ProjectionTest#formatProblemsListsEveryMalformedLineInFileOrder, #cleanFileHasNoFormatProblems"
        status: pass
    human_judgment: false
  - id: D8
    description: "Projecting a 10,000-line synthetic journal for the five lists plus the format scan stays under 1 s (measured 84 ms for the test run)"
    requirement: "VIEW-01"
    verification:
      - kind: unit
        ref: "ProjectionTest#projectingTenThousandLinesStaysUnderOneSecond"
        status: pass
    human_judgment: false
  - id: D9
    description: "VIEW-03 edge classes are exactly spec 05 section 6 plus the 04-02 answers; no other class is implemented (plan assumption, flagged unresolved in the plan)"
    requirement: "VIEW-03"
    verification: []
    human_judgment: true
    rationale: "No test asserts that the edge-case set is complete; the user must confirm that spec 05 section 6 is the whole VIEW-03 list. Each listed row is covered by D1-D4."

duration: approx 30 min
completed: 2026-12-05
---

# Phase 4 Plan 06: Entry-screen projections Summary

**Pure projections for Pendientes, Terminadas, Migradas, Canceladas and Notas with the ADR-144 context-row hierarchy, the ADR-145 recent-done block, the ADR-147 date label and the format-problem list, proven on synthetic models and a 10,000-line journal.**

## Performance

- **Duration:** approx 30 min (start time was not captured at launch)
- **Completed:** 2026-12-05
- **Tasks:** 3 (all TDD, RED then GREEN each)
- **Files:** 4 created (2 main, 2 test), 2 modified
- **Tests:** ProjectionTest 33, NotesTest 8; `:core:test :app:testDebugUnitTest` exits 0 (ArchitectureGuardTest included)

## Accomplishments

- `Projections` has one private list builder shared by Pendientes, Terminadas, Migradas and Canceladas. A qualifying pass marks the entries of the screen, a reverse pass pulls every ancestor of a qualifying task (parents always have a lower index), and roots are emitted newest date first then file order. Pendientes qualifies `[ ]`, UNKNOWN, `[>]` whose `findMigrationCopy` is a PENDING task, and MalformedEntry; `findMigrationCopy` is called once per `[>]` and only for Pendientes.
- With `ListOptions.showNotes`, the first-level notes of a day appear in file order among that day's rows only when the day has a qualifying Task row. Child notes of any shown entry always appear; child tasks appear only when they or a descendant qualify.
- `recentDone(model, count)` takes the `count` newest first-level `[x]` tasks (ADR-145) with their done children only; `count <= 0` or no done tasks gives an empty list.
- `notas(model)` lists every dated note newest first and in file order within a day, children indented under the parent note, no context rows and no dependency on the day-notes setting. `forScreen` dispatches to the five.
- `originalDateLabel(date, today)` gives `01.Dic.Mar` and `01.Dic.Lun · 2025` from `SpanishDates` tables; a test compares it with `SpanishDates.formatDayHeading` for 401 consecutive days.
- `FormatProblems.of(model)` returns `FormatProblemList(model, items)` whose `count` feeds the "Hay N problemas de formato" banner (plan 04-12 already consumes this shape).

## Task Commits

1. **Task 1 RED: failing Pendientes and recent-done tests** - `90e641c` (test)
2. **Task 1 GREEN: Pendientes with hierarchy, migrated originals, day notes and recent-done** - `7cbd233` (feat)
3. **Task 2 RED: failing state-list, Notas and date-label tests** - `2c8f430` (test)
4. **Task 2 GREEN: Terminadas, Migradas, Canceladas, Notas, forScreen, date label** - `04bcd72` (feat)
5. **Task 3 RED: failing format-problem and smoke tests** - `0a15ee1` (test)
6. **Task 3 GREEN: format-problem list** - `7808021` (feat)
7. **Deviation fix: recent-done keys disjoint from Pendientes keys** - `da32068` (fix)

## 04-02 answers applied

Questions a (ADR-144), a2 (ADR-145) and c (ADR-147) were all recorded as option A, which is what the plan's behavior lists were written for, so no expectation was changed. The date label follows ADR-147 and spec 05 section 3.1.

## Decisions Made

- Context rows and child notes: ADR-144 says child notes "se muestran siempre" under a shown entry. A context row is a shown entry, so its child notes are shown too. Recorded here because the spec does not say it separately; the rule is one line in `buildList` if the user wants context rows to hide their notes.
- A day's "visible task" (spec 05 section 3.1) counts only qualifying Task rows; a MalformedEntry does not bring the day's notes.
- A `[>]` original stays on the home only when its copy is `[ ]` (PENDING), as the plan states; an UNKNOWN copy does not. Spec 05 says "copia sigue pendiente" and does not mention UNKNOWN copies.
- Notas depth counts note ancestors only; a note under a task is at depth 0 and `firstLevel = false`.
- No requirement is marked complete: VIEW-01..03 and NOTE-01 also need the screens (plans 04-11, 04-12) and STATE-01 was already complete. `requirements-completed` is empty.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Recent-done keys could collide with Pendientes context-row keys**
- **Found during:** Task 3, while checking what plan 04-12 does with the two projections
- **Issue:** Plan 04-12 renders Pendientes and the recent-done block in one lazy list. A done parent shown as a context row in Pendientes and the same line in the recent-done block produced the same key (`epochDay|depth|rawText|0`), which makes a `LazyColumn` throw on duplicate keys.
- **Fix:** `recentDone` builds its rows with the key prefix `recent|`. Everything else in the key stays as in plan 04-01.
- **Files modified:** `app/src/main/java/dev/tonatiuham/dotmark/domain/projection/Projections.kt`, `app/src/test/java/dev/tonatiuham/dotmark/domain/ProjectionTest.kt`
- **Verification:** `ProjectionTest#recentDoneKeysNeverCollideWithPendientesKeys`
- **Commit:** `da32068`

**Total deviations:** 1 auto-fixed (1 bug). **Impact:** none on the plan's contracts; one added test and a key prefix.

## Issues Encountered

- Two test expectations written in the RED step were wrong, not the code: the weekday of 2027-12-31 (Friday, not Thursday) and the 10,000-line smoke assuming every list is non-empty (the synthetic journal has no migrated or cancelled tasks). Both were corrected in the tests before the GREEN commits.

## Known Stubs

None.

## Threat Flags

None. Pure in-memory transforms; no new endpoint, file access or schema.

## Next Phase Readiness

- Plans 04-12 (screens), 04-08 and 04-15 (tag filter and grouping over `EntryRow.tags` and `isContext`) and 04-14 (format list over `FormatProblemList.items`) can consume these functions as written.
- Open item for the user: confirm that spec 05 section 6 is the complete VIEW-03 edge list (plan assumption, still unresolved).

## Self-Check: PASSED

- Files exist: DateLabel.kt, FormatProblems.kt, ProjectionTest.kt, NotesTest.kt, plus the modified EntryRow.kt and Projections.kt.
- Commits 90e641c, 7cbd233, 2c8f430, 04bcd72, 0a15ee1, 7808021 and da32068 are ancestors of HEAD; `git rev-list --count` from plan_head_before is 7.
- `:core:test :app:testDebugUnitTest` exits 0; acceptance greps: `fun recentDone` 1, `enum class ListScreen` 1, `fun notas` 1, `DateTimeFormatter` in DateLabel.kt 0, `object FormatProblems` 1.
