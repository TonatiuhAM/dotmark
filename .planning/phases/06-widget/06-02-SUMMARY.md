---
phase: 06-widget
plan: 02
subsystem: domain
tags: [kotlin, projection, line-anchor, codec, junit]

# Dependency graph
requires:
  - phase: 06-widget
    provides: "06-01: WidgetTasks.contentOf, WidgetSnapshot, WidgetRow(key, text), MAX_ROWS"
  - phase: 03
    provides: "core.action.Anchors (anchor, find), LineAnchor, Region; UseCaseFixture"
provides:
  - "WidgetRow(key, text, tags, pendingSubtasks, ref); WidgetSnapshot.Tasks.overflow filled (D-04, D-06)"
  - "domain/projection/WidgetTaskRef: of(model, row), toLineAnchor(), encode(), decode(text)"
affects: [06-05, 06-07, 06-08, 06-09]

# Actuals (#2632) — chars/4 over the realized diff (24,611 added chars)
actuals:
  tokens: 6150
  tasks: 2
  commits: 4
plan_head_before: 1db8afcbb2a1cbc35640a59653d6a5f5c8b49046
plan_head_after: f19159f18a7d97f23f63fddb2a1a0537707d5553

# Tech tracking
tech-stack:
  added: []
  patterns:
    - "A tap reference is the render-time LineAnchor with descendants plus the row key; matching is Anchors.find itself, never a line index"
    - "Untrusted string codec: versioned, every field length-prefixed in UTF-16 units, canonical numbers only, so decode(s) is null or the one reference whose encode is s; never throws"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/domain/projection/WidgetTaskRef.kt
    - app/src/test/java/dev/tonatiuham/dotmark/domain/WidgetTaskRefTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/domain/projection/WidgetTasks.kt
    - app/src/test/java/dev/tonatiuham/dotmark/domain/WidgetTasksTest.kt

key-decisions:
  - "Reading for the closeout ADR and the device review: the subtask counter counts only the task's direct children in [ ] (ADR-037); a pending grandchild and a [ ] child under a note child are not counted"
  - "decode rejects any reference Anchors.find could not use safely: index, ordinal or counts negative, ordinal >= identicalCount, an empty block, an epoch day outside LocalDate's range"
  - "06-01's WidgetTasksTest helper now compares (key, text) pairs, because WidgetRow has more fields; the compared values are the same as before"

patterns-established:
  - "Codec property test: seeded mutations and random strings, every non-null decode re-encodes to the exact input"

requirements-completed: []  # WID-01, WID-02 begun (content, tap safety); flipped only by plan 06-09 per the phase rules

coverage:
  - id: D1
    description: "Overflow: more than 5 open first-level tasks give 5 rows and N = total - 5; 5 or none give 0; done parents, [?] tasks, notes and subtasks do not count"
    requirement: WID-01
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/domain/WidgetTasksTest.kt#withMoreThanFiveOpenFirstLevelTasksTheOverflowIsTheRest, withExactlyFiveOrNoOpenTasksThereIsNoOverflow, aDoneParentAnUnknownTaskANoteAndASubtaskDoNotCountTowardTheOverflow"
        status: pass
    human_judgment: false
  - id: D2
    description: "Each row carries the projection row's tags in order and the number of its direct [ ] subtasks (2, 1, 0; [x] and note children not counted)"
    requirement: WID-01
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/domain/WidgetTasksTest.kt#eachRowCountsItsOpenSubtasksOnly, anOpenSubtaskIsCountedOnceAndItsOwnChildrenAreNot, aRowsTagsAreThoseOfItsProjectionRowInTheirOrder"
        status: pass
    human_judgment: false
  - id: D3
    description: "A widget row's key equals the key of the same line in Projections.pendientes with showNotes on and off (same-text note and task the same day)"
    requirement: WID-02
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/domain/WidgetTasksTest.kt#eachRowKeyIsTheKeyOfTheSameLineInPendientesForEitherValueOfShowNotes"
        status: pass
    human_judgment: false
  - id: D4
    description: "The tap reference round-trips hostile text; empty, garbage, every truncation, impossible counts and another version decode to null; any decoded text re-encodes to itself"
    requirement: WID-02
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/domain/WidgetTaskRefTest.kt (7 codec tests)"
        status: pass
    human_judgment: false
  - id: D5
    description: "The drawn reference re-finds its line when unchanged or shifted (also through its string), and finds nothing after an edit, a deletion, a third identical line, a subtask added/removed/ticked, or a move to another day; every widget row carries WidgetTaskRef.of with its key"
    requirement: WID-02
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/domain/WidgetTaskRefTest.kt (9 matching tests); WidgetTasksTest.kt#everyRowCarriesTheReferenceOfItsLineWithItsKey"
        status: pass
    human_judgment: false

# Metrics
duration: 8min
completed: 2026-12-14
status: complete
---

# Phase 6 Plan 02: Widget Content and Tap Reference Summary

**Widget rows now carry their tags, the count of their direct open `[ ]` subtasks and a render-time `WidgetTaskRef`, and the snapshot carries the "+N más" overflow. A `WidgetTaskRef` is the line's `Anchors.anchor(..., withDescendants = true)` plus the row key. It travels as one versioned, length-prefixed string that decodes to the exact reference or to null, and through `Anchors.find` it re-finds its line on a changed file only while the line, its identical lines and its subtasks are as drawn.**

## Performance

- **Duration:** about 8 min
- **Started:** 2026-12-14T04:09:59Z
- **Completed:** 2026-12-14T04:18:06Z
- **Tasks:** 2 of 2
- **Files modified:** 4 (2 created, 2 modified)

## Accomplishments
- `WidgetTasks.contentOf`: `overflow = open.size - MAX_ROWS` when positive, over the same first-level open rows of the home's Pendientes block (D-06). `tags = row.tags`. `pendingSubtasks` = direct children of the row that are `[ ]` tasks (ADR-037, D-04). The order and the keys still come only from `homeBlocks(Projections.pendientes(...))` (D-05).
- `WidgetTaskRef(key, epochDay, year, index, ordinal, identicalCount, block)`:
  - `of(model, row)` builds it from `Anchors.anchor(model, row.index, withDescendants = true)`.
  - `toLineAnchor()` gives back the `LineAnchor` for `Anchors.find`, with descendants, and the region from the epoch day or the year.
  - `encode()` / `decode(text)` are the string form described below.
- Every widget row has `ref = WidgetTaskRef.of(model, row)`.

## Task Commits

1. **Task 1: Widget rows carry tags, pending subtasks and the overflow count, with the app's own keys** (TDD)
   - `bdfb16b` test (RED)
   - `e8d9c88` feat (GREEN)
2. **Task 2: A tap reference taken at render time re-finds its line, or nothing, on a changed file** (TDD)
   - `571a304` test (RED: signature-only `WidgetTaskRef` stub, `WidgetRow.ref` wired to it)
   - `f19159f` feat (GREEN)

**Plan metadata:** see the docs commit after this SUMMARY.

## TDD / RED evidence
- **Task 1 RED** (run start 2026-12-14T04:10:55Z, `--tests WidgetTasksTest`):
  - 14 tests ran and 5 failed, all on their assertions.
  - `gsd-tools check tdd-red-evidence` (JUnit XML) gave `RED_EVIDENCE_OK` / `target_test_failed` for `withMoreThanFiveOpenFirstLevelTasksTheOverflowIsTheRest` ("expected:<2> but was:<0>"), `eachRowCountsItsOpenSubtasksOnly` ("expected:<[2, 1, 0]> but was:<[0, 0, 0]>") and `aRowsTagsAreThoseOfItsProjectionRowInTheirOrder` ("[[CASA, URGENTE], [TRABAJO], []] but was [[], [], []]").
  - Semantic check: each target ran and failed on the planned assertion against the stubbed fields. The tests that passed are guards by design: the overflow of 5 or no tasks is 0, and the keys were already right in 06-01.
- **Task 2 RED** (run start recorded in `.gsd/tdd-evidence/06-02/`, `--tests WidgetTaskRefTest --tests WidgetTasksTest`):
  - 31 tests ran and 8 failed, all on assertions.
  - `RED_EVIDENCE_OK` / `target_test_failed` for `everyReferenceGoesThroughItsStringAndBack` (stub decode gave null), `linesAddedAboveDoNotLoseTheLine` ("expected Found(index=7) but was Missing(TARGET_GONE)") and `everyRowCarriesTheReferenceOfItsLineWithItsKey` ("expected 5 but was -1").
  - Passing by design: the decode-to-null cases, the fuzz property (the stub decodes nothing) and the "Missing" matching cases.
- **GREEN:** every target passes. There is no refactor commit.

## Test count (the gate)
- `bash gate.sh 06-02`: `GRADLE_EXIT=0`, **tests 2474, failures 0, errors 0**. That is the baseline 2450 plus 24 new: 8 in WidgetTasksTest and 16 in WidgetTaskRefTest.
- Drift checks: verify-schema-drift, verify-codebase-drift and ui-safety-gate are all `"block": false`.
- The morph flakes did not appear, so no rerun was needed.

## Acceptance criteria
| Criterion | Result |
|---|---|
| `grep -c 'pendingSubtasks' WidgetTasks.kt` >= 1 | PASS (3) |
| `grep -c 'childrenOf(' WidgetTasks.kt` >= 1 | PASS (1) |
| Task 1 verify (WidgetTasksTest, HomeBlocksTest, ArchitectureGuardTest) exits 0 | PASS (14 + 8 + 11) |
| `grep -c 'fun decode' WidgetTaskRef.kt` >= 1 | PASS (1) |
| `grep -c 'withDescendants = true' WidgetTaskRef.kt` >= 1 | PASS (2) |
| `grep -c 'WidgetTaskRef.of(' WidgetTasks.kt` >= 1 | PASS (1) |
| Task 2 verify (`:core:test`, WidgetTaskRefTest, WidgetTasksTest, ArchitectureGuardTest) exits 0 | PASS |

## Files Created/Modified
- `domain/projection/WidgetTasks.kt`: the overflow, tags, the open-subtask count and `ref` on each row.
- `domain/projection/WidgetTaskRef.kt`: the render-time anchor of a widget row and its string codec. Pure Kotlin.
- `test/.../domain/WidgetTasksTest.kt`: 8 new cases. 06-01's helper now compares (key, text).
- `test/.../domain/WidgetTaskRefTest.kt`: 7 codec tests and 9 matching tests, on a real temp journal through `UseCaseFixture.externalRewrite`.

## Decisions Made
- **Counter reading (to record in the closeout ADR and check in the device review):** the counter counts only the task's direct `[ ]` children (ADR-037: subtasks are one level deep). A pending grandchild is not counted. Neither is a `[ ]` child of a note child.
- **The string format:**
  - Each field is written as its length in UTF-16 units, `:`, then the field itself.
  - The fields are, in order: version `1`, key, epochDay, year, index, ordinal, identicalCount, the block line count, then the block lines.
  - A null number is written as an empty field. Numbers must be canonical: no sign other than `-`, no leading zero, no `-0`.
  - So `decode(s)` is either null or the one reference whose `encode()` is exactly `s`.
- **What decode rejects:**
  - any field that is malformed, too short or past the end of the text;
  - another version, or a field count that does not match;
  - a negative index or ordinal, `identicalCount < 1`, or `ordinal >= identicalCount`;
  - an empty block, or an epoch day outside `LocalDate`'s range.

  Each of these would make `Anchors.find` or `toLineAnchor` throw on a tampered intent (T-06-20). This is part of the planned mitigation, not extra scope.

## Deviations from Plan

None in the product code; the plan was executed as written. One test-side adaptation is noted here:
- 06-01's `WidgetTasksTest.expected` built `WidgetRow(key, text)`, which no longer compiles once WidgetRow has five fields. It now builds (key, text) pairs and compares them with `keyed(rows)`. The same values are compared as before, so the 06-01 cases are unchanged in substance and none was weakened.

## Issues Encountered
None.

## Threat model
- **T-06-20:** the format is versioned and length-prefixed, and decode returns null on anything malformed and never throws. This is covered by the garbage, truncation, impossible-count and other-version cases, plus 6000 seeded fuzz inputs.
- **T-06-05:** the reference is the full `LineAnchor` with descendants, and matching is `Anchors.find`. The tests cover shifted, edited, deleted, duplicated, moved and child-changed lines.
- **T-06-18** (size) and **T-06-SC** (no dependency added) are accepted as planned.

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Plan 06-05 can draw `tags` (uppercased in the widget), the counter ("1 subtarea" / "N subtareas") and "+N más" from `WidgetSnapshot.Tasks`.
- Plan 06-07's tick callback can carry `row.ref.encode()` in its `ActionParameters`, and `decode` plus `Anchors.find(fresh, ref.toLineAnchor())` before `toggleDone`.

---
*Phase: 06-widget*
*Completed: 2026-12-14*

## Self-Check: PASSED
- Both created files exist on disk; commits bdfb16b, e8d9c88, 571a304 and f19159f are ancestors of HEAD; `git rev-list --count 1db8afc..HEAD` = 4; evaluation-scope resolves the plan's commits on this branch.
