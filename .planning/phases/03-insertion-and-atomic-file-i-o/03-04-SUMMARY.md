---
phase: 03-insertion-and-atomic-file-i-o
plan: 04
subsystem: core
tags: [kotlin, migrate, markdown, line-edits, tdd]
status: complete

requires:
  - phase: 03-insertion-and-atomic-file-i-o
    provides: "InsertionPlanner.underDate (plan 03-01) used to insert the copy block"
  - phase: 02-parser-and-writer
    provides: JournalModel (parentOf, descendantsOf, dateOf), LineOp.ReplaceStateChar, EditApplier, RejectReason, LineDiff
provides:
  - "migrate package in core: CopyBlock, MigrationOutcome, MigrationEdits.migrate"
  - "migrate(model, index, targetDate): one all-or-nothing Edit (state change to [>] plus the copy under targetDate)"
affects: [03-06 un-migrate and copy relation, 03-10 spec closure, app/data repository, Phase 4 use cases, migration ritual]

actuals:
  tokens: 5500
  tasks: 2
  commits: 2
plan_head_before: 44e0fbcb0978d58cf95245d4b360f8cb77a5ff85
plan_head_after: 77067898789f26cf01fc67d8cc96de20f44045e4

tech-stack:
  added: []
  patterns:
    - "Compound edit = state ops + insertion ops planned on the intermediate (state-changed) document, so a separator fix expects the changed last line"
    - "D-14 post-check maps original-side indices through the insertion (indices at or after firstInserted shift by insertedCount)"

key-files:
  created:
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/migrate/CopyBlock.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/migrate/MigrationEdits.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/MigrateTest.kt
  modified: []

key-decisions:
  - "CopyBlock exposes copyParents(model, set) (position of the nearest copied ancestor) besides the planned copySet and copyLines; copyLines and the D-14 post-check share it"
  - "Copy indentation is a function of the original block only (each node's own unit kind times its copy depth), never the file's current dominant unit (A11)"
  - "A last line that ends in a lone CR in an LF file makes migrate Rejected(REPARSE_MISMATCH): the separator would alter that line (same rule as Insertions in 03-01)"

requirements-completed: []

coverage:
  - id: D1
    description: "migrate on a PENDING/UNKNOWN task returns one Edit: [>] on the task and each copied task descendant, then the copy under targetDate; spec 03 section 3.12.5 reproduced line for line"
    requirement: "INS-05"
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/MigrateTest.kt#specExample3125"
        status: pass
    human_judgment: false
  - id: D2
    description: "Copy set: pending/unknown tasks at any depth even under done/cancelled intermediates (D-01), notes of copied branches only (D-02); done/cancelled subtasks, their notes, opaque and malformed lines stay unchanged and uncopied"
    requirement: "INS-05"
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/MigrateTest.kt (pendingGrandchildUnderDoneIsMigratedAndRehung, grandchildUnder*CancelledIsMigratedAndRehung, unknownSubtaskMigrated, unknownStateWithSupplementaryCodePointMigrated, notesOfCopiedBranchesAreCopiedAndOriginalNotesUntouched, opaqueAndMalformedInsideBlockNotCopied)"
        status: pass
    human_judgment: false
  - id: D3
    description: "Copy lines hang from the nearest copied ancestor with the node's own unit kind; a subtask migrated alone gives a first-level copy (D-04); text reused code unit for code unit"
    requirement: "INS-05"
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/MigrateTest.kt (subtaskAloneBecomesFirstLevelCopy, fourSpaceBlockKeepsFourSpaces, lowercaseTagAccentsEmojiAndHighlightKept)"
        status: pass
    human_judgment: false
  - id: D4
    description: "Targets and separators: existing day, same-day copy after the section's last non-blank line, new year above the older year, missing final newline kept, CRLF, equal inputs give equal edits; every Ready case asserts with LineDiff and the inverse restores the bytes (SC-02)"
    requirement: "SC-02"
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/MigrateTest.kt (noDescendantsIsOneStateChangeAndOneCopyLine, newYearTargetCreatesYearBlockAboveTheOlderYear, sameDayCopyGoesAfterTheLastNonBlankLineOfTheSection, sameDayAtEndWithoutFinalNewlineKeepsItMissing, crlfFileGetsCrlfOnCopyLines, equalInputsGiveEqualEdits)"
        status: pass
    human_judgment: false
  - id: D5
    description: "Rejections: DONE/CANCELLED/MIGRATED -> TRANSITION_NOT_SUPPORTED, non-tasks -> NOT_A_TASK, bad index -> INDEX_OUT_OF_RANGE, a result that cannot be written intact -> REPARSE_MISMATCH with nothing produced"
    requirement: "INS-05"
    verification:
      - kind: unit
        ref: "core/src/test/kotlin/dev/tonatiuham/dotmark/core/MigrateTest.kt (doneCancelledAndMigratedAreNotSupported, nonTasksAreNotATask, badIndexIsOutOfRange, lastLineEndingInLoneCrIsRejectedInLfFileAndNothingIsProduced)"
        status: pass
    human_judgment: false

duration: 2 min
completed: 2026-12-04
---

# Phase 3 Plan 04: Migrate in core Summary

**Pure `core` migrate: original and pending descendants to `[>]` plus the copy (pending branches and their notes, re-indented without orphan levels) inserted under a caller-supplied target date through the 03-01 insertion algorithm, as one Edit verified by a whole-result re-parse or nothing.**

## Accomplishments

- `CopyBlock.copySet` (D-01 any depth under done/cancelled intermediates, D-02 notes of copied branches), `copyParents` and `copyLines` (root first-level `- [ ] `, others hung from the nearest copied ancestor with their own original unit kind).
- `MigrationEdits.migrate(model, index, targetDate)`: state ops (`ReplaceStateChar` to `>`, ascending) followed by the `InsertionPlanner.underDate` ops planned on the intermediate document; no clock is read (the date is a parameter).
- Post-check on the whole result (Phase 2 D-14): copy root first-level PENDING with the original rawText and `dateOf == targetDate`, each copied line with the same kind, rawText and expected copy parent, every original-side task MIGRATED; else `Rejected(REPARSE_MISMATCH)`.
- 21 tests in `MigrateTest`; each Ready case asserts with `LineDiff` the exact changed and inserted lines and that the inverse restores the original bytes.

## Task Commits

1. Task 1 (tracer): `d327e9c` feat(03-04): migrate Tarea 1 de psico as one edit, bytes to bytes. Tracer feedback gate: `<verify>` is automated-only, so the verify command was re-run on the committed code (1 test, 0 failures): "Tracer verified end-to-end — expanding".
2. Task 2 (tdd): `7706789` test(03-04): migrate hierarchy, indentation, targets, separators and rejections. No GREEN commit (see TDD Gate Compliance).

## TDD Gate Compliance

The plan is `type: execute` (not `type: tdd`); Task 2 is `tdd="true"`.

- RED (Task 2): the 20 new cases were written against the Task 1 implementation and all passed (21 of 21 including the tracer). This is an unexpected GREEN that was investigated rather than ignored: the plan's Task 1 action already specifies the complete algorithm (full `CopyBlock`, the whole `migrate` with checks, state ops, insertion and post-check), so the hierarchy, target and rejection behavior of Task 2 exists from Task 1 and the Task 2 tests lock it in. There is no `feat(03-04)` commit after the `test(03-04)` commit because nothing needed fixing. The `gsd_run check tdd-red-evidence` classifier was not run (the plan is not `type: tdd` and there is no failing run to classify).
- Sanity check that the new tests can fail: a temporary mutation of `CopyBlock.copyLines` (copy depth taken from the original depth, i.e. orphan levels) made 3 tests fail (`pendingGrandchildUnderDoneIsMigratedAndRehung` and the two cancelled variants); the file was restored with `git checkout -- <file>` and the suite is green. The mutation was not committed.
- No REFACTOR commit.

## Deviations from Plan

None - plan executed exactly as written. (Additive only: `CopyBlock.copyParents` was added as a shared helper, and four extra cases beyond the plan's list were included: separate `[-]` and `[/]` intermediates, an unknown state written with a supplementary-plane character, and a lone-CR last line that must be rejected.)

**Total deviations:** 0 auto-fixed. **Impact:** none.

## Known Stubs

None.

## Issues Encountered

- Phase 2 review items WR-01/WR-02 (STATE.md blockers; `EditApplier` accepting an empty last line that vanishes on write, and deleting a last line without final newline) do not affect migrate: it never deletes lines and never produces an empty last line. They stay open for the delete and un-migrate plans.
- Spec bookkeeping (CLAUDE.md rule 5: ADRs for D-01, D-02, D-04, spec 03 section 3.8.1 and spec 06 section 3.2 wording, acceptance checkboxes) is not part of this plan's files; it belongs to the phase's spec closure plan (03-10). The requirement ids INS-05 (un-migrate and the copy relation are plan 03-06) and SC-02 are shared with later plans of this phase and stay open.

## Threat Flags

None: no new network, auth, file-access or schema surface; T-03-09 and T-03-10 are mitigated as planned (one Edit applied by `EditApplier` with expected content, whole-result re-parse before `Ready`, LineDiff asserts nothing else changed).

## Next Phase Readiness

Ready for the next wave plans. `MigrationEdits.migrate` and `CopyBlock` (the same generator un-migrate needs for the D-03 comparison) are available for 03-06.

## Self-Check: PASSED

- Files: `CopyBlock.kt`, `MigrationEdits.kt` and `MigrateTest.kt` exist; commits `d327e9c` and `7706789` are ancestors of HEAD.
- Acceptance criteria re-run: `fun migrate` count 1, `InsertionPlanner.underDate` count 1, `Clock|LocalDate.now` count 0, `@Test` count 21 (>= 16), `REPARSE_MISMATCH` count 3 (>= 1), MigrateTest XML `failures="0" errors="0"` (21 tests), InsertionTest 16 tests 0 failures; whole `:core:test` green.
