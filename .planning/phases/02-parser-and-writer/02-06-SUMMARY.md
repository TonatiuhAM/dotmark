---
phase: 02-parser-and-writer
plan: 06
subsystem: core
tags: [kotlin-jvm, junit4, writer, state-edits, parent-drag, edit-01, edit-02]

requires:
  - phase: 02-parser-and-writer
    provides: Edit, LineOp.ReplaceStateChar, EditApplier, EditOutcome (02-02); JournalModel hierarchy and descendantsOf (02-05)
provides:
  - StateEdits.tapCircle, cancel, uncancel (EditOutcome, ReplaceStateChar ops only)
  - Parent drag to PENDING/UNKNOWN descendant tasks at any depth (D-09, D-10)
  - StateEditTest, ParentDragTest
affects: [02-07, 02-08 writers, 02-09 ADR and review checkpoint, phase 4 use cases]

plan_head_before: f40759e92996883b4f0865ab55846c2aa79fd22b
plan_head_after: 4337396a7128c6cbc43ae8d48f57da1e22fc68fd

actuals:
  tokens: 7500
  tasks: 3
  commits: 3

tech-stack:
  added: []
  patterns:
    - "Every state edit is a list of ReplaceStateChar ops carrying the full expected RawLine; staleness and double application surface as Mismatch from EditApplier"
    - "Written lines are re-scanned with EntryScanner before returning Ready (REPARSE_MISMATCH otherwise)"

key-files:
  created:
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/StateEdits.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/StateEditTest.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/ParentDragTest.kt
  modified: []

key-decisions:
  - "tapCircle on MIGRATED or CANCELLED writes `x` and drags like a PENDING task (A7, D-09); tapCircle on DONE and uncancel change only the target"
  - "cancel writes `-` only on PENDING/UNKNOWN; cancel on DONE, MIGRATED or CANCELLED and uncancel on a non-cancelled task are TRANSITION_NOT_SUPPORTED (D-20)"

requirements-completed: [EDIT-01, EDIT-02]

duration: 10min
completed: 2026-12-03
status: complete
---

# Phase 2 Plan 06: State edits and parent drag Summary

**`StateEdits.tapCircle`/`cancel`/`uncancel` turn a tap or swipe into one-code-point `ReplaceStateChar` ops, dragging the same state onto every PENDING/UNKNOWN descendant task at any depth and nothing else.**

## Performance

- **Duration:** ~10 min
- **Tasks:** 3 of 3 (Task 1 tracer)
- **Files:** 3 created

## Accomplishments

- `StateEdits` (object in `core.writer`): index outside the document gives `INDEX_OUT_OF_RANGE`; a non-Task (Note, headings, opaque line, `MalformedEntry`) gives `NOT_A_TASK`; unlisted transitions give `TRANSITION_NOT_SUPPORTED`. Ops are the target first, then dragged descendants in ascending index order; each written line is re-scanned with `EntryScanner` and must be the same task with only its state changed.
- Tracer `specExampleTapCircleTask1`: on `spec-example.md`, `tapCircle(model, 5)` yields two ops (line 5 and the pending subtask on line 6); the already-done line 7 is untouched; the inverse restores the bytes.
- `children.md`: `tapCircle(3)` and `cancel(3)` write on exactly lines 3, 4, 6, 9, 11 (across the opaque `==SECCION==` line and the malformed-indent line, per D-08/D-10); lines 5, 7, 8, 10 and 12 to 16 are identical. `tapCircle(3)` on the completed result changes only line 3.
- Full state table over `states.md` lines 3..10, `empty-task.md` (`- [ ]` to `- [x]`), a code-point state (party popper replaced as one code point, inverse writes it back), CRLF and no-final-newline eol preservation, double application (second apply is `Mismatch`, document unchanged) and a stale document (`Mismatch`, input never mutated).
- Drag boundaries: sibling, its child and the entry after a heading untouched; notes and `[>]`/`[-]` descendants untouched; a PENDING grandchild under a DONE child is reached; a task with no pending descendants yields exactly one op.
- Verification: `:core:test` (all suites) green; `StateEditTest` 10 tests and `ParentDragTest` 7 tests, `failures="0" errors="0" skipped="0"`.

## Task Commits

1. **Task 1 (tracer): tap on the circle with parent drag from bytes to bytes** - `2fbd82c` (feat)
2. **Task 2: full state table, rejected transitions, idempotency, stale rejection** - `48935e6` (test)
3. **Task 3: parent drag at any depth, boundaries, parent-only revert** - `4337396` (test)

## Deviations from Plan

**1. [Process] No RED commits for Tasks 2 and 3**
- **Found during:** Tasks 2 and 3 (`tdd="true"`)
- **Issue:** The tracer implemented the complete transition table and drag rule, so the Task 2 and Task 3 behavior cases passed on first run; there was no failing state to commit. The plan itself says to "adjust `StateEdits` only if a case fails".
- **Fix:** Tests committed on their own as `test(...)` commits; no production change was needed after Task 1.
- **Commits:** `48935e6`, `4337396`

**Total deviations:** 1 (process only). **Impact:** none on behavior or scope.

## Authentication Gates

None.

## Known Stubs

None.

## Threat Flags

None. T-02-15 (drag limited to `descendantsOf` filtered to PENDING/UNKNOWN Tasks; diff tests assert the exact changed index set) and T-02-16 (full expected `RawLine` per op; Mismatch tests for double and stale application) are implemented as planned. No dependency added.

## Issues Encountered

None.

## Notes for later plans

- Spec drift, not fixed here (as instructed): `.spec/03-markdown-format.md` 3.12.2 shows only the parent line changing when "Tarea 1 de psico" is completed, but ADR-089/D-09 also complete its pending subtask (line 6). Implemented per D-09; plan 02-09 proposes the 3.12.2 correction to the user.
- Per CLAUDE.md rule 5, spec statuses, acceptance checkboxes and `.spec/decisions.md` entries are left to plan 02-09; `.spec/` was not edited here.
- Migrate and un-migrate are not added (D-06, Phase 3).

## Self-Check: PASSED

- `StateEdits.kt`, `StateEditTest.kt` and `ParentDragTest.kt` exist on disk.
- Commits `2fbd82c`, `48935e6`, `4337396` are ancestors of HEAD; `git rev-list --count f40759e..HEAD` = 3.
- Acceptance greps: 3 `fun tapCircle|cancel|uncancel`, `descendantsOf` present, 10 `@Test` in StateEditTest, 7 in ParentDragTest, `TRANSITION_NOT_SUPPORTED` present in StateEditTest.
