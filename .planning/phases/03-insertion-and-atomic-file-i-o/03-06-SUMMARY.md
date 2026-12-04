---
phase: 03-insertion-and-atomic-file-i-o
plan: 06
subsystem: core
tags: [kotlin, migration, un-migrate, conflict-policy, sweeps, tdd]
status: complete

requires:
  - phase: 02-parser-and-writer
    provides: JournalModel, findMigrationCopy, EditApplier, LineDiff, Fuzz, Fixtures
  - phase: 03-insertion-and-atomic-file-i-o
    provides: "MigrationEdits.migrate and CopyBlock (03-04), ConflictResolver, AnchoredAction, EditAction (03-05), Insertions.createChild (03-01)"
provides:
  - "MigrationEdits.unmigrate(model, index): one compound Edit, D-03 identity, copyKept"
  - "findMigrationCopy amended per OQ1: identical first-level task on a later day, or the same day after the original; ordered by date then index"
  - "MigrationActions.migrate / unmigrate / createChild as AnchoredActions for the conflict resolver"
  - "Real-fixture, synthetic and fuzz sweeps for insertion and the migrate / un-migrate round trip"
affects: [03-07 repository, 03-10 spec closure (OQ1, OQ6, flagged assumptions), 03-12, Phase 4 use cases]

actuals:
  tokens: 16000
  tasks: 3
  commits: 7
plan_head_before: 90467151019ce530bfc590deb2229a9c840a0050
plan_head_after: 8922961f12d9ca1b11c63bbc3fcabad7f2526ae3

tech-stack:
  added: []
  patterns:
    - "Un-migrate expected copy = CopyBlock.copyLines over the MIGRATED set of the original; deleted only when the found copy block equals it line for line (D-03)"
    - "Compound actions are AnchoredActions with withDescendants = true; the copy part is recomputed inside the plan on the fresh model"
    - "Sweep helper assertOnlyInserted checks that every line outside the inserted range (and the restated state lines) is byte-identical and the inverse restores the bytes"

key-files:
  created:
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/MigrationActions.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/UnmigrateTest.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/MigrationActionTest.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/InsertionRealFixtureTest.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/InsertionFuzzTest.kt
  modified:
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/migrate/MigrationEdits.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/MigrationCopy.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/MigrationCopyTest.kt

key-decisions:
  - "OQ1 (user decision 2026-12-04): findMigrationCopy also accepts an identical first-level task on the SAME day located after the original; candidates ordered by date then index, so a same-day copy beats a later day. Amends 03 section 3.9.1 and Phase 2 D-17"
  - "Un-migrate reverts every [>] descendant of the original (A12, OQ6 open); a pre-migrated descendant makes the expected block longer than the inserted copy, so the copy is kept with COPY_KEPT"
  - "createChild is anchored on the parent line only (A13, flagged): a parent not re-found unchanged is discarded, not retried under another line"
  - "The sweep treats a found copy that is not the inserted root (earlier identical line on the target day, or a same-day duplicate) as the flagged OQ1 / INS-05 adjacency case and checks only its bounds"

requirements-completed: [INS-05, INS-04, SC-02, SYNC-04]

coverage:
  - id: D1
    description: "Un-migrating the spec 3.12.5 result reverts the original and its migrated subtask and deletes exactly the untouched copy lines in one edit; the created heading stays"
    requirement: "INS-05"
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/UnmigrateTest.kt#specExampleReversed"
        status: pass
    human_judgment: false
  - id: D2
    description: "D-03 identity: a copy that differs in child text, state, added or removed child, or note is kept with copyKept; an identical copy on any later day or the same day after the original is deleted; opaque lines between copy children stay and the runs are deleted in descending order"
    requirement: "INS-05"
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/UnmigrateTest.kt (modifiedCopyTextKept, copyMarkedDoneKept, copyChildAddedKept, copyChildRemovedKept, copyNoteChangedKept, copyOnLaterDayNotTomorrow, nonContiguousCopyBlockKeepsOpaque, indentDriftStillIdentical, sameDayCopyDeleted)"
        status: pass
    human_judgment: false
  - id: D3
    description: "findMigrationCopy per OQ1: same day after the original is found, before it is not, same day wins over a later day, a same-day chain resolves link by link; every other pre-existing case unchanged"
    requirement: "INS-05"
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/MigrationCopyTest.kt (sameDayAfterOriginalFound, sameDayBeforeOriginalNotFound, sameDayWinsOverLaterDay, sameDayChain)"
        status: pass
    human_judgment: true
    rationale: "OQ1 amends 03 section 3.9.1 and Phase 2 D-17 by user decision; the spec and ADR text is updated at the 03-10 review"
  - id: D4
    description: "Migrate, un-migrate and create-child resolve all-or-nothing on fresh content: retried after an unrelated change, reuse a heading created externally, discarded on a changed or extended descendant block, COPY_KEPT when the copy changed meanwhile, undo through EditAction"
    requirement: "SYNC-04"
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/MigrationActionTest.kt"
        status: pass
    human_judgment: false
  - id: D5
    description: "Insertion for many dates and migrate + un-migrate for every pending task change only the expected lines on every synthetic fixture, on 200 fuzzed documents and on the real journal (skipped when absent), keep D-10 ordering and restore the bytes through their inverses"
    requirement: "SC-02"
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/InsertionRealFixtureTest.kt#syntheticFixturesSweep, #realFixtureSweep; InsertionFuzzTest.kt#createEntryOnFuzzedDocuments"
        status: pass
    human_judgment: false
  - id: D6
    description: "Flagged assumptions documented by tests with the literal outcome: A12/OQ6 reverts a separately migrated descendant; a task dated after tomorrow has no findable copy; a same-day duplicate is taken as the copy; an identical line already on the target day is deleted first; create-child is discarded when its parent changed"
    requirement: "INS-05"
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/UnmigrateTest.kt (revertsSeparatelyMigratedDescendant, afterTomorrowTaskCopyNotFound, sameDayDuplicateTakenAsCopy, identicalLineAlreadyOnTarget); MigrationActionTest.kt#createChildParentChangedDiscarded"
        status: pass
    human_judgment: true
    rationale: "The plan marks each as a flagged assumption to confirm at the 03-10 review"

duration: 25 min (continuation after the Task 1 checkpoint; Task 1 ran in the previous session)
completed: 2026-12-04
---

# Phase 3 Plan 06: Un-migrate, OQ1 copy relation, migration actions and sweeps Summary

**Un-migrate with the D-03 identity rule (`MigrationEdits.unmigrate`), `findMigrationCopy` amended by the user's OQ1 decision (same-day copy after the original), migrate / un-migrate / create-child as conflict-resolver actions, and synthetic, fuzz and real-journal sweeps proving that insertion and migration touch only their own lines.**

## Accomplishments

- `MigrationEdits.unmigrate` (Task 1, `f32d087`): every `[>]` task of the original block back to `[ ]`; the found copy is deleted only when its block equals `CopyBlock.copyLines` over the original now, otherwise `copyKept = true`; whole-result post-check; headings that migrate created stay.
- `findMigrationCopy` (OQ1): candidates are identical first-level tasks on a later day, or on the same day with a greater index; earliest date wins, ties by index.
- `MigrationActions.migrate`, `unmigrate` (both `withDescendants = true`, `COPY_KEPT` mapped from `copyKept`) and `createChild` (anchored on the parent line only).
- Tests: `UnmigrateTest` 19, `MigrationCopyTest` 16 (4 new), `MigrationActionTest` 10, `InsertionRealFixtureTest` 2, `InsertionFuzzTest` 1. The whole `:core:test` suite (317 tests) is green; `InsertionRealFixtureTest` ran with `skipped="0"` (the private fixture is present in this worktree) and its output carries labels, steps, indices, dates and kinds only.

## Task Commits

1. Task 1 (tracer): `f32d087` feat(03-06): un-migrate the 3.12.5 result back (previous session; tracer gate satisfied by its own `<verify>` run).
2. Task 2, OQ1 relation: RED `1b4f879`, GREEN `2135f2c`.
3. Task 2, D-03 identity cases (characterization of the Task 1 implementation): `9525a6b`.
4. Task 2, actions: RED `39a01da`, GREEN `18b3cde`.
5. Task 3: `8922961` (sweeps; test-only).

The range `plan_head_before..plan_head_after` holds 12 commits because five 03-07 commits (`477fb6e`, `ad19e8d`, `28f8e7b`, `3c49e9c`, `b8241d6`) were made in the same branch between Task 1 and the continuation; the 7 above are the commits whose scope is `03-06` (`git log --grep '(03-06)'`).

## TDD Gate Compliance

The plan is `type: execute`; Task 2 is `tdd="true"`. Each GREEN has its RED before it. `gsd_run check tdd-red-evidence` was not run (plan is not `type: tdd`); the semantic assessment is recorded here.

- RED `1b4f879`: 5 of 16 `MigrationCopyTest` tests failed on assertions for the OQ1 outcome (`copyIsNotOnTheSameOrAnEarlierDate`, `candidateUnderMalformedDayHeadingUsesTheLastValidDate`, `sameDayAfterOriginalFound`, `sameDayWinsOverLaterDay`, `sameDayChain`). `sameDayBeforeOriginalNotFound` passed because the old rule already excluded it; it guards the new boundary. Valid RED.
- GREEN `2135f2c`: the whole `:core:test` suite passes.
- UnmigrateTest cases (`9525a6b`): all 18 new cases passed on arrival. Task 1 already implemented the full algorithm (D-03 identity, copyKept, whole-result post-check), so these are characterization tests, not tests that drove new code. They are committed as `test(...)` with no `feat` after them, deliberately.
- RED `39a01da`: 5 of 10 `MigrationActionTest` tests failed on assertions (`expected Ready but was NoChange`). The commit includes a `MigrationActions` stub with real anchoring and plans returning `NoChange`, so the tests compile (same device as 03-05). The discard and undo cases passed because they depend on the real anchoring and on `EditAction`, which already existed.
- GREEN `18b3cde`: all 10 pass, whole suite green. No REFACTOR commit.

## Deviations from Plan

### User-approved deviation

**1. [Checkpoint decision, user-approved 2026-12-04] Two pre-existing `MigrationCopyTest` assertions flipped to the OQ1 outcome**
- **Found during:** Task 2 (checkpoint raised before the change)
- **Issue:** the OQ1 rule contradicts two assertions written in Phase 2 for the old "strictly later day" relation: `copyIsNotOnTheSameOrAnEarlierDate` (`assertNull(same.findMigrationCopy(2))` for `[>] a / [ ] a` on one day, OQ1 result 3) and `candidateUnderMalformedDayHeadingUsesTheLastValidDate` (`assertNull(sameDay.findMigrationCopy(2))`, OQ1 result 4).
- **Fix:** exactly those two assertions became `assertEquals(3, ...)` and `assertEquals(4, ...)`, each with a comment naming OQ1; test names left as they were. The plan's acceptance guard "no pre-existing MigrationCopyTest line removed or changed" was waived by the user for exactly those two lines; `git diff -U0 b8241d6 -- MigrationCopyTest.kt | grep '^-[^-]'` prints only those two lines. Every other pre-existing case is unchanged and green.
- **Files modified:** `core/src/test/kotlin/dev/tonatiuham/dotmark/core/MigrationCopyTest.kt`, `core/src/main/kotlin/dev/tonatiuham/dotmark/core/model/MigrationCopy.kt`
- **Commits:** `1b4f879`, `2135f2c`
- **For the 03-10 review:** the test names `copyIsNotOnTheSameOrAnEarlierDate` and `...UsesTheLastValidDate` no longer match their `same` assertions; and spec 03 section 3.9.1 and Phase 2 D-17 (ADR-086 wording) must be amended to the OQ1 rule.

### Auto-fixed Issues

**2. [Rule 2 - Missing critical functionality] Non-vacuity count split by kind in the sweep**
- **Found during:** Task 3
- **Issue:** the plan asks for a Ready-migration count greater than 0 for the real fixture; counting insertions and migrations together would have passed with zero migrations.
- **Fix:** `sweep` returns separate insertion and migration counts and both are asserted for the synthetic and the real sweep (no figure asserted).
- **Files modified:** `InsertionRealFixtureTest.kt`
- **Commit:** `8922961`

**Total deviations:** 1 user-approved, 1 auto-fixed (Rule 2). **Impact:** the user-approved one changes a Phase 2 relation as decided; the other tightens a test.

## Notes for the 03-10 review (flagged assumptions, outcomes now documented by tests)

- **OQ1 consequences:** a task the user wrote twice on the same day is taken as the copy before the real copy on a later day (`sameDayDuplicateTakenAsCopy`); a task dated after tomorrow is copied under tomorrow (earlier than the original), so its copy is never found and un-migrate only reverts the original (`afterTomorrowTaskCopyNotFound`; the OQ1 wording "(or later)" needs confirming).
- **Identical line already on the target day (INS-05 adjacency):** migrate inserts a second identical line, un-migrate finds and deletes the earliest one (the pre-existing line); the resulting bytes equal the file before migrating (`identicalLineAlreadyOnTarget`). Open question for the review, not a feature.
- **A12 / OQ6 (stays open):** un-migrate reverts every `[>]` descendant, also one migrated on its own (`revertsSeparatelyMigratedDescendant`). A descendant that was already `[>]` before the migrate makes the expected block longer than the copy, so the sweep expects `copyKept = true` for those.
- **A13:** `createChild` is anchored on its parent only; a changed parent discards the child (`createChildParentChangedDiscarded`).
- **Sweep ambiguity count:** in the sweeps a found copy that differs from the inserted root is accepted only within its bounds (date not after the target); real journals with recurring identical task lines hit this OQ1 / adjacency case, which is why the exact "copy root found" claim is not asserted there.
- Spec bookkeeping (Estado, criteria checkboxes, ADR for OQ1 and the A12/A13 notes) belongs to plan 03-10. SYNC-04 and the other requirement IDs stay open until the last declaring plan finishes.

## Known Stubs

None.

## Threat Flags

None. Pure `core` code and tests; T-03-14 (delete only an identical copy, otherwise `COPY_KEPT`) and T-03-15 (redacted sweep output, `git ls-files` shows nothing under `fixtures/private`) are mitigated as planned.

## Self-Check: PASSED

- Files: `MigrationActions.kt`, `UnmigrateTest.kt`, `MigrationActionTest.kt`, `InsertionRealFixtureTest.kt`, `InsertionFuzzTest.kt` exist; commits `f32d087`, `1b4f879`, `2135f2c`, `9525a6b`, `39a01da`, `18b3cde`, `8922961` are ancestors of HEAD.
- Acceptance criteria re-run: `fun unmigrate` 1, `CopyBlock.copyLines` 3 in `MigrationEdits.kt`, `@Test` 19 and 10, factories 3, `assumeTrue` 1, `redact = true` 1, XML `failures="0" errors="0"` for the five new or amended suites and `skipped="0"` for `InsertionRealFixtureTest`, `git ls-files core/src/test/resources/fixtures/private` empty; `:core:test` green.
