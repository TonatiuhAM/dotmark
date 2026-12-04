---
phase: 02-parser-and-writer
plan: 06
subsystem: core
tags: [kotlin-jvm, junit4, state-edits, parent-drag, edit-01, edit-02]

requires:
  - phase: 02-parser-and-writer
    provides: EditApplier, LineOp.ReplaceStateChar, EditOutcome, RejectReason, LineDiff (plan 02-02); JournalModel hierarchy (plans 02-04, 02-05)
provides:
  - StateEdits.tapCircle, cancel and uncancel returning EditOutcome, each a list of ReplaceStateChar ops
  - Parent drag (ADR-089, D-09, D-10) for every tap that writes `x` and for cancel
  - StateEditTest and ParentDragTest
affects: [02-09, phase-03, phase-04]

actuals:
  tokens: 9000
  tasks: 3
  commits: 3
plan_head_before: df65098b32b0ed45aadfe1a451591dfb34a3b92b
plan_head_after: 5cf0ca0a7af42cd805a51bf489294b27bd05da99

tech-stack:
  added: []
  patterns:
    - "One private change() routine takes a state-to-Target function (target char plus drag flag); the three public actions are only transition tables"
    - "Every written line is re-scanned with EntryScanner and must be the same Task (level, rawText, tags) with the intended state before Ready is returned"
    - "Ops are the parent first, then descendants from descendantsOf (ascending); each op carries the full expected RawLine"

key-files:
  created:
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/StateEdits.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/StateEditTest.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/ParentDragTest.kt
  modified: []

key-decisions:
  - "A PENDING/UNKNOWN task nested under a note is dragged when the ancestor task is completed or cancelled, because descendantsOf includes it (any depth, D-07, D-09); the note itself is never written"
  - "tapCircle on CANCELLED or MIGRATED writes `x` and drags like PENDING (A7, D-09); only DONE -> ` ` is parent-only"

patterns-established:
  - "Drag boundaries are asserted by exact changed-index sets plus byte-identical checks on the lines that must not move"

requirements-completed: [EDIT-01, EDIT-02]

coverage:
  - id: D1
    description: "tapCircle, cancel and uncancel change only the state character at stateOffset, for every state in states.md, with the listed transitions and TRANSITION_NOT_SUPPORTED for the rest"
    requirement: EDIT-01
    verification:
      - kind: unit
        ref: "StateEditTest#tapCircleOnEveryStateInStatesFixture,cancelWritesDashOnPendingAndUnknownOnly,uncancelWritesSpaceOnCancelledOnly,existingSlashIsNeverRewrittenByOtherEditsOnItsNeighbours"
        status: pass
    human_judgment: false
  - id: D2
    description: "NOT_A_TASK for notes, headings, blanks, opaque and malformed lines; INDEX_OUT_OF_RANGE; empty-text task; code-point state and its inverse"
    requirement: EDIT-01
    verification:
      - kind: unit
        ref: "StateEditTest#nonTaskTargetsAreNotATask,indexOutsideTheDocumentIsRejected,emptyTextTaskCompletes,codePointStateIsReplacedAndTheInverseWritesItBack"
        status: pass
    human_judgment: false
  - id: D3
    description: "Applying the same edit twice or onto a changed document is Rejected(Mismatch) and never mutates the input"
    requirement: EDIT-01
    verification:
      - kind: unit
        ref: "StateEditTest#applyingTheSameEditTwiceIsAMismatchAndLeavesTheDocumentUnchanged,staleDocumentIsRejectedAndTheInputIsNeverMutated,everyOpCarriesTheExactExpectedLine"
        status: pass
    human_judgment: false
  - id: D4
    description: "Spec example: completing task 1 also completes its pending subtask (D-09); the already-done subtask is untouched; inverse restores the bytes"
    requirement: EDIT-02
    verification:
      - kind: unit
        ref: "StateEditTest#specExampleTapCircleTask1"
        status: pass
    human_judgment: false
  - id: D5
    description: "children.md: tap and cancel on the parent change exactly lines 3, 4, 6, 9, 11; reverting the parent changes only the parent; uncancel changes only the parent"
    requirement: EDIT-02
    verification:
      - kind: unit
        ref: "ParentDragTest#tapCircleOnParentDragsEveryPendingOrUnknownDescendant,cancelOnParentWritesDashOnTheSameLines,revertingACompletedParentChangesOnlyTheParent,uncancellingACancelledParentChangesOnlyTheParent"
        status: pass
    human_judgment: false
  - id: D6
    description: "Adjacency, empty and ordering edges: sibling, its subtree and the entry after a heading untouched; one op when nothing is dragged; grandchild under a done child; ops parent-first ascending"
    requirement: EDIT-02
    verification:
      - kind: unit
        ref: "ParentDragTest#taskWithNoPendingDescendantsYieldsExactlyOneOp,dragStopsAtTheParentsHierarchy,siblingDragStaysInsideItsOwnSubtree,dragReachesAPendingGrandchildUnderADoneChild,nonPendingDescendantsAndNotesAreSkippedButAPendingTaskUnderANoteIsReached,opsAreParentFirstThenAscendingAndTheInverseRestoresRegardlessOfOrder"
        status: pass
    human_judgment: false

duration: 8 min
completed: 2026-12-04
status: complete
---

# Phase 2 Plan 06: State Edits and Parent Drag Summary

**`StateEdits.tapCircle`, `cancel` and `uncancel` turn the spec 06 sections 3.1 and 3.3 gestures into `ReplaceStateChar` ops that change only the state character, and completing or cancelling a parent also writes the same character on every PENDING/UNKNOWN descendant task at any depth while leaving done, migrated, cancelled, notes and malformed lines alone.**

## Performance

- **Duration:** 8 min
- **Completed:** 2026-12-04
- **Tasks:** 3 (1 tracer, 2 TDD)
- **Files created:** 3 (1 main, 2 test)

## Accomplishments

- `StateEdits` with the three public actions over one shared routine; transitions: tap PENDING/UNKNOWN/MIGRATED/CANCELLED -> `x` (drag), DONE -> ` `; cancel PENDING/UNKNOWN -> `-` (drag, never `/`); uncancel CANCELLED -> ` `; everything else `TRANSITION_NOT_SUPPORTED`, non-task `NOT_A_TASK`, bad index `INDEX_OUT_OF_RANGE`. No migrate action (D-06).
- Tracer: from `spec-example.md` bytes, `tapCircle(5)` is two ops (lines 5 and 6), the diff is exactly those two lines and the inverse restores the bytes; `StateEditTest` ran with `skipped="0"` before expansion.
- All state table, rejection, code-point, empty-text, double-apply and stale-document cases are green; drag boundaries on `children.md` and inline documents are asserted by exact index set.
- Whole `:core:test` green: 13 result files, none with failures or errors; `StateEditTest` 12 tests, `ParentDragTest` 10 tests, all `skipped="0"`.

## Task Commits

1. **Task 1 (tracer): StateEdits and the spec-example tap** - `de8d7c5` (feat)
2. **Task 2: full state table, rejections, idempotency, stale edit tests** - `91eea40` (test)
3. **Task 3: parent drag and boundary tests** - `5cf0ca0` (test)

No REFACTOR commit was needed.

## TDD Gate Compliance

Tasks 2 and 3 are `tdd="true"` but their tests passed on first run: the tracer commit already contained the complete algorithm (the tracer is production quality, not a throwaway), and both plan actions say to change `StateEdits` only if a case fails. No case failed, so there is no GREEN `feat` commit after the `test` commits and no genuine RED was observed (same situation as plan 02-02). No test was weakened to get there; the tests assert exact index sets and bytes built independently with `LineDiff`.

## Deviations from Plan

None - plan executed exactly as written.

Minor notes:
- Compound `git` shell lines were refused by the worktree command checker and re-run as separate plain commands. No effect on results.
- Extra tests beyond the plan list, all inside must_haves: `siblingDragStaysInsideItsOwnSubtree`, `everyOpCarriesTheExactExpectedLine`, `existingSlashIsNeverRewrittenByOtherEditsOnItsNeighbours`.

**Total deviations:** 0. **Impact:** none.

## Authentication Gates

None.

## Known Stubs

None.

## Threat Flags

None. T-02-15 (drag limited to `descendantsOf` filtered to PENDING/UNKNOWN tasks, exact index sets asserted) and T-02-16 (full expected `RawLine` per op, Mismatch and idempotency tests) are mitigated as planned; T-02-SC accepted, no dependency added.

## Spec drift to report (not fixed here)

- `.spec/03-markdown-format.md` section 3.12.2 shows only the parent line changing when "Tarea 1 de psico" is completed, but ADR-089 and D-09 also complete its pending subtask (line 6), and `StateEditTest#specExampleTapCircleTask1` follows D-09. Plan 02-09 proposes the section 3.12.2 correction to the user.

## Spec bookkeeping

No spec Estado or acceptance checkbox was changed here (CLAUDE.md rule 5 is applied when the phase finishes; spec 06 sections 3.1 and 3.3 still need the Phase 3 gestures). Plan 02-09 owns the spec status updates and the `.spec/decisions.md` entries (D-09, D-10, A7).

## Next Phase Readiness

Ready for 02-07, 02-08 and 02-09. `StateEdits` is available to Phase 3 and 4; migrate and un-migrate remain out of scope (D-06).

## Self-Check: PASSED

- Created files exist: StateEdits.kt, StateEditTest.kt, ParentDragTest.kt.
- Commits `de8d7c5`, `91eea40`, `5cf0ca0` are ancestors of HEAD; `git rev-list --count` from `plan_head_before` is 3.
- `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :core:test` is green with no skipped tests; acceptance greps: 3 public functions, `descendantsOf` used, 12 and 10 `@Test`.
