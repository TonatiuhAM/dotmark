---
phase: 03-insertion-and-atomic-file-i-o
plan: 05
subsystem: core
tags: [kotlin, conflict-policy, undo, actions, tdd]
status: complete

requires:
  - phase: 02-parser-and-writer
    provides: JournalModel, EditApplier, StateEdits, EntryEdits, FixEdits, LineDiff
  - phase: 03-insertion-and-atomic-file-i-o
    provides: "Insertions.createEntry (plan 03-01)"
provides:
  - "action package in core: Action, InsertAction, AnchoredAction, EditAction, LineAnchor, Anchors, ConflictResolver, Resolution, DiscardInfo, Actions"
  - "ConflictResolver.resolve(action, fresh): Ready(edit, warnings) | NoChange | Rejected(reason) | Discarded(DiscardInfo)"
  - "Action factories for createEntry and every Phase 2 writer (tap, cancel, uncancel, edit, convert, delete, fix heading, hoist, make child)"
  - "Undo as an EditAction over the recorded inverse, re-targeted with the same rules (D-08)"
affects: [03-06 migrate action factories, 03-07 repository, 03-10 spec closure, Phase 4 use cases and Ver que paso UI]

actuals:
  tokens: 17000
  tasks: 3
  commits: 5
plan_head_before: 5209a5e0e903b4bd592dd4719663c6224944a0bf
plan_head_after: 4abfbb0ac1e20d05ecca19c05b8151571e66466a

tech-stack:
  added: []
  patterns:
    - "Repository receives an Action (intent), never a precomputed Edit; every retry is re-planned on the fresh model at the re-found index, no index shifting"
    - "Anchor = region (valid day heading above, else year) + target text + ordinal among identical lines + identical count + optional descendant block"
    - "Undo rebuilt from a simulated position map: replaces first, then deletes and inserts by fresh position descending"

key-files:
  created:
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/Action.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/LineAnchor.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/ConflictResolver.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/Actions.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/EditAction.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/ConflictResolverTest.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/UndoActionTest.kt
  modified: []

key-decisions:
  - "Resolution of an EditAction lives in an internal EditRetargeter inside EditAction.kt so ConflictResolver keeps a single `fun resolve`"
  - "After rebuilding an undo edit, a trial EditApplier.apply on the fresh document decides: an invalid result (for example a restored missing final newline with lines appended after it) is Discarded(BLOCK_CHANGED), not left for the repository to fail on"
  - "Actions factories require an in-range index (programming error otherwise); the writers' INDEX_OUT_OF_RANGE only surfaces for a re-found index, which cannot be out of range"

requirements-completed: [SYNC-04]

coverage:
  - id: D1
    description: "A line action planned on one version of the file is re-found by content in its day and re-planned at the shifted index with no index arithmetic; unchanged file gives the writer's own edit"
    requirement: "SYNC-04"
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/ConflictResolverTest.kt#shiftedLineRetried"
        status: pass
    human_judgment: false
  - id: D2
    description: "Changed, gone, moved-to-another-day, duplicate-count-changed and block-changed targets are discarded with DiscardInfo (attempted, line before, line now or null, reason); single-line actions ignore child changes"
    requirement: "SYNC-04"
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/ConflictResolverTest.kt (changedLineDiscarded, goneLineDiscarded, movedToAnotherDayDiscarded, duplicatesSameCountUsesOrdinal, duplicatesCountChangedDiscarded, parentDrag*, deleteBlockChangedDiscarded, parentWithoutChildrenGainsChildDiscarded, singleLineEditIgnoresChildChanges)"
        status: pass
    human_judgment: false
  - id: D3
    description: "Insertions are always re-planned on fresh content (existing heading or year reused) and never discarded; NoChange and Rejected pass through; every factory equals the direct writer at the shifted index"
    requirement: "SYNC-04"
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/ConflictResolverTest.kt (insertionRetriedOnNewContent, insertionNeverDiscarded, passThrough, factoriesMatchDirectWriters)"
        status: pass
    human_judgment: false
  - id: D4
    description: "Undo as an EditAction: unchanged file gives the inverse as is; shifted file re-finds and rebuilds it; changed target, new child under a dragged parent, or changed duplicate count discard it"
    requirement: "SYNC-04"
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/UndoActionTest.kt"
        status: pass
    human_judgment: false
  - id: D5
    description: "Flagged assumptions: re-submitting an AnchoredAction after it was written is Discarded(TARGET_CHANGED); re-submitting an InsertAction inserts again; lineNow is the fresh line at the original index when still in the same region (OQ7 stays open)"
    requirement: "SYNC-04"
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/ConflictResolverTest.kt (resubmitAnchoredAfterWriteIsDiscarded, resubmitInsertInsertsAgain)"
        status: pass
    human_judgment: true
    rationale: "Spec 04 is silent on re-submission and on how 'how it is now' is computed; the plan marks both for confirmation at the 03-10 review"

duration: 20 min
completed: 2026-12-04
---

# Phase 3 Plan 05: Conflict resolver and undo actions Summary

**Pure `core` action layer that applies spec 04 section 3.5 on freshly read content: insertions re-planned, line actions re-found by content within their day (ordinal and count for duplicates, whole descendant block for multi-line actions) and re-run through the Phase 2/3 writers, discards carrying the "Ver qué pasó" data, and undo as the same mechanism over a recorded inverse.**

## Accomplishments

- `Anchors` (D-05, D-06, D-07): `Region(date, year)`, `LineAnchor(index, region, withDescendants, block, ordinal, identicalCount)`, `Anchors.anchor/find` returning `Found(index)` or `Missing(reason, lineNow)`.
- `ConflictResolver.resolve(action, fresh)` returns `Ready(edit, warnings)`, `NoChange`, `Rejected(reason)` or `Discarded(DiscardInfo(attempted, lineBefore, lineNow, reason))`; it always resolves on the fresh model, also for an unchanged file.
- `Actions`: `createEntry` (InsertAction) and nine anchored factories; tap, cancel and delete anchor the whole descendant block, un-cancel, edit, convert and the three fixes only their own line.
- `EditAction` for undo (D-08): unchanged file returns the recorded inverse; otherwise ops are simulated on a position map, every touched base line is re-found (descendant blocks too when the edit touches more than one line), and the edit is rebuilt on fresh lines at fresh indices.
- 28 tests: `ConflictResolverTest` 17, `UndoActionTest` 11; the whole `:core:test` suite (281 tests) is green.

## Task Commits

1. Task 1 (tracer): `0546dcf` feat(03-05): re-find a line action by content in its day and re-plan it on fresh content. Tracer feedback gate: auto mode not configured and `<verify>` is automated-only, so the verify command was re-run (1 test, 0 failures) before expansion: "Tracer verified end-to-end - expanding".
2. Task 2 RED `e9faa36`, GREEN `9734bd3`.
3. Task 3 RED `5dc081f`, GREEN `4abfbb0`.

## TDD Gate Compliance

The plan is `type: execute`; tasks 2 and 3 are `tdd="true"` and each has a `test(03-05)` commit before its `feat(03-05)` commit.

- RED (Task 2): 6 of 17 tests failed, all on assertions (`expected Ready but was Rejected(REPARSE_MISMATCH)`, `expected NoChange`, edit inequality). Cause: `Actions.kt` was committed with stub factories whose plan returns `Rejected(REPARSE_MISMATCH)` so the tests compile. Semantic assessment: the failing tests are the ones that exercise the factories; the discard-rule tests that build their action through `Actions.tapCircle` and similar still passed because the stub keeps the real anchor, and their behavior (anchor find, block check) was already implemented by the Task 1 tracer, so they lock it in rather than drive it. `gsd_run check tdd-red-evidence` was not run (plan is not `type: tdd`).
- RED (Task 3): 10 of 11 tests failed on assertions (`expected Ready/Discarded but was Rejected(REPARSE_MISMATCH)`), because `EditRetargeter.retarget` was a stub returning that rejection. The eleventh test (`editTouchingItsOwnInsertedLineIsRejected`) expects exactly that result and passed.
- GREEN: both GREEN commits pass the whole `:core:test` suite. The Task 3 GREEN commit also corrects one test (`twoInsertsAtTheSameAnchorKeepTheirOrder` used the post-write model as `base` instead of the model the edit applies to); the production behavior it checks was not changed by that correction.
- No REFACTOR commit.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 2 - Missing critical functionality] Trial apply of a rebuilt undo edit**
- **Found during:** Task 3
- **Issue:** after every touched line is re-found, the rebuilt edit can still produce an invalid document on the fresh content (for example restoring a missing final newline on a line that now has appended lines after it). Left alone, the repository would fail on `EditApplier` instead of getting a Resolution.
- **Fix:** `EditRetargeter` applies the rebuilt edit to the fresh document; if `EditApplier` rejects it the result is `Discarded(DiscardInfo(..., BLOCK_CHANGED))` with the touched lines before and now. Not in the plan's step list; additive.
- **Files modified:** `EditAction.kt`
- **Commit:** `4abfbb0`

**2. [Rule 3 - Blocking] `EditRetargeter` as an internal helper**
- **Found during:** Task 3
- **Issue:** the acceptance criterion `grep -c 'fun resolve' ConflictResolver.kt == 1` leaves no room for a second function with that prefix in `ConflictResolver.kt`.
- **Fix:** the EditAction branch of `resolve` calls `EditRetargeter.retarget`, an `internal object` in `EditAction.kt`.
- **Commit:** `9734bd3` / `4abfbb0`

**Total deviations:** 2 auto-fixed (1 Rule 2, 1 Rule 3). **Impact:** additive; no planned behavior changed.

## Notes for later plans and the 03-10 review

- Conservative behavior to confirm: anchoring is per line within a region, so an undo whose deleted run contains blank lines (undo of a created day block) is discarded when the number of identical blank lines in that year region changes. Safe (it never writes on changed content) but stricter than a block-level match.
- `Actions` factories throw `IllegalArgumentException` for an out-of-range index at creation time (the UI acts on a line of the model it holds); a re-found index is always in range.
- `ActionKind` already has `MIGRATE`, `UNMIGRATE` and `CREATE_CHILD`; the migrate, un-migrate and create-child factories are added by plan 03-06 as the plan states.
- Spec bookkeeping (ADRs for D-05..D-08, spec 04 section 3.5 wording, criteria checkboxes) belongs to the spec closure plan 03-10; SYNC-04 stays open until the last declaring plan (03-06, 03-07, 03-10, 03-12) finishes.

## Known Stubs

None.

## Threat Flags

None. The plan adds pure `core` code with no new network, auth, file-access or trust-boundary surface; T-03-11, T-03-12 and T-03-13 are mitigated by the re-find, ordinal and count rules, the descendant-block rule and the undo re-targeting above.

## Self-Check: PASSED

- Files: all seven created files exist; commits `0546dcf`, `e9faa36`, `9734bd3`, `5dc081f`, `4abfbb0` are ancestors of HEAD.
- Acceptance criteria of all three tasks re-run and passing (`sealed interface Action` 1, `fun resolve` 1, `identicalCount` 4, factories 10, `DUPLICATES_CHANGED` 1, `BLOCK_CHANGED` 5, `@Test` 17 and 11, `class EditAction` 1, `is EditAction` 1, XML `failures="0" errors="0"`); `:core:test` green.
