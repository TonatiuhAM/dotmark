---
phase: 02-parser-and-writer
plan: 02
subsystem: core
tags: [kotlin-jvm, junit4, line-ops, undo, edit-applier, all-or-nothing]

requires:
  - phase: 02-parser-and-writer
    provides: RawLine / Document / LosslessCodec, Fixtures and Fuzz test support (plan 02-01)
provides:
  - LineOp (ReplaceStateChar, ReplaceLine, InsertLines, DeleteLines) with derivable inverses
  - Edit (ordered ops, inverse = reversed inverses, Edit.NONE)
  - EditApplier.apply: verified all-or-nothing apply returning Applied(document, inverse) or Rejected(EditError)
  - EditOutcome (Ready, NoChange, Rejected) and RejectReason (11 constants) shared by the writer plans
  - test support doc / Document.bytes / fixtureDoc and LineDiff (expected-lines DSL, redacting diff, assertInverseRestores)
affects: [02-04, 02-06, 02-07, 02-08, 02-09, phase-03, phase-04]

actuals:
  tokens: 7500
  tasks: 2
  commits: 3
plan_head_before: 1aa18ebd7548b54859e3269fac923d38ee242198
plan_head_after: e418fb2d2873dca73501e2a60a8e360590be5f1d

tech-stack:
  added: []
  patterns:
    - "Every LineOp carries the full expected RawLine (text and eol) and the content it writes, so inverse() needs no document"
    - "apply works on a copy of the lines, checks each op against the evolving copy, and builds a Document only if every op passed and isWellFormed() holds"
    - "RawLine invariant violations raised while applying (LF in text, CR before an LF eol) are caught and reported as EditError.InvalidResult"
    - "Multi-run deletes are emitted in descending index order; the inverse re-inserts ascending"
    - "Errors and test messages carry indices only, never line text (private fixture rule, ADR-079)"

key-files:
  created:
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/LineOp.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/Edit.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/EditApplier.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/edit/EditOutcome.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/testsupport/Docs.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/testsupport/LineDiff.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/EditInverseTest.kt
  modified: []

key-decisions:
  - "ReplaceStateChar keeps from/to as one code point each (init-checked) and the applier, not init, checks that from sits at offset, so a stale op is a Mismatch rather than a construction error"
  - "EditApplier maps IllegalArgumentException from RawLine invariants to InvalidResult, because RawLine's own init already makes a CR-ending text before LF unconstructible by ReplaceLine, so the only way to reach it is a ReplaceStateChar whose result violates the invariant"
  - "assertInverseRestores returns the document after the forward edit so tests can also assert the diff without applying twice"

patterns-established:
  - "Tests build expected lines with LineDiff.expect(before).replace/delete independently of production edit code"
  - "A rejection test snapshots bytes and lines of the input and re-checks them after the Rejected result"

requirements-completed: [EDIT-05]

coverage:
  - id: D1
    description: "Edits are lists of line ops carrying expected and new content; nothing in core rewrites a Document from a parsed model"
    requirement: EDIT-05
    verification:
      - kind: unit
        ref: "EditInverseTest#replaceLineChangesEolAndInverts,insertLinesInverts,deleteLinesInverts,emojiStateCharRoundTrip,inverseIsReversedListOfInverses"
        status: pass
    human_judgment: false
  - id: D2
    description: "apply is all-or-nothing: Mismatch, OutOfRange and InvalidResult return Rejected and leave the input untouched; applying the same edit twice is Mismatch"
    requirement: EDIT-05
    verification:
      - kind: unit
        ref: "EditInverseTest#mismatchOnTextOrOnEolOnly,stateCharMismatchOnFromAndInvalidCodePoints,outOfRangeRejected,invalidResultRejected,rejectionIsAllOrNothing,applyingTheSameEditTwiceIsMismatch"
        status: pass
    human_judgment: false
  - id: D3
    description: "Forward then inverse restores LosslessCodec.write bytes for single ops, multi-op edits and 500 seeded random edits"
    requirement: EDIT-05
    verification:
      - kind: unit
        ref: "EditInverseTest#multiOpEditAppliesInOrderAndInverts,fiveHundredSeededRandomEditsRoundTrip"
        status: pass
    human_judgment: false
  - id: D4
    description: "Real fixture: toggling the first '- [ ] ' line and applying the inverse restores the original bytes; only that index changes; no line text printed"
    requirement: EDIT-05
    verification:
      - kind: unit
        ref: "EditInverseTest#realFixtureFirstPendingTaskToggle (skipped=0 on this machine)"
        status: pass
    human_judgment: false
  - id: D5
    description: "Adjacency, empty and ordering edges: descending/adjacent deletes, delete of last line without final newline, Edit.NONE identity, zero-line document accepts only InsertLines at 0"
    requirement: EDIT-05
    verification:
      - kind: unit
        ref: "EditInverseTest#descendingAndAdjacentDeletesInvert,deleteLastLineWithoutFinalNewline,deleteEveryLineThenInsertIntoZeroLines,zeroLineDocumentOnlyAcceptsInsertAtZero,editNoneIsIdentity"
        status: pass
    human_judgment: false
  - id: D6
    description: "Shared EditOutcome and RejectReason (11 constants) exist for the writer plans"
    requirement: EDIT-05
    verification:
      - kind: unit
        ref: "EditInverseTest#outcomeContractExists"
        status: pass
    human_judgment: false

duration: 5 min
completed: 2026-12-04
status: complete
---

# Phase 2 Plan 02: Line Operations, Verified Apply and Inverse Summary

**Four line operations that carry their expected and new content, and an all-or-nothing `EditApplier.apply` that verifies every target against the evolving document, rejects stale or non-well-formed edits without a partial change, and returns the inverse that restores the original bytes exactly (spec example, real journal, 500 random edits).**

## Performance

- **Duration:** 5 min
- **Completed:** 2026-12-04
- **Tasks:** 2 (1 tracer, 1 TDD)
- **Files created:** 7 (4 main, 3 test)

## Accomplishments

- `LineOp`, `Edit` and `EditApplier` implemented per spec 02 section 4 and RESEARCH Pattern 3, with `RawLine` (text and eol) in every op.
- Tracer: a `ReplaceStateChar` on line 5 of `spec-example.md` and on the first `- [ ] ` line of the real journal changes only that line (03 section 3.12.2) and its recorded inverse restores the bytes; `EditInverseTest` reported `skipped="0"` before any expansion. The real-fixture test prints no line text.
- All four ops, descending and adjacent deletes, the `a\nb` -> `a\n` case, zero-line documents, `Edit.NONE`, multi-op ordering and a 500-seed random round trip are green.
- `EditOutcome` / `RejectReason` defined once so plans 02-06, 02-07 and 02-08 do not edit the same file.
- Whole `:core:test` is green: `EditInverseTest` 22, `RoundTripTest` 13, `FixtureIntegrityTest` 9, all `skipped="0"`.

## Task Commits

1. **Task 1 (tracer): ops, applier, test support, spec example and real-fixture toggle** - `ec5ef11` (feat)
2. **Task 2 RED: behavior, rejection and random tests** - `725ee9a` (test)
3. **Task 2 GREEN: EditOutcome and RejectReason** - `e418fb2` (feat)

No REFACTOR commit was needed.

## TDD Gate Compliance

The RED commit (`725ee9a`) failed at compile time on the missing `EditOutcome` / `RejectReason`. The behavior tests for the four ops and for rejection did not fail individually because the tracer commit already contained the complete `EditApplier` algorithm described in the plan (the tracer is production quality, not a throwaway), so those tests passed on first run once the file compiled. No test was weakened to get there. The GREEN commit added only `EditOutcome.kt`.

## Deviations from Plan

### Auto-fixed Issues

None for bugs or blockers.

### Minor adaptations

**1. [Interpretation] CR-ending text before LF is reached through ReplaceStateChar, not ReplaceLine**
- **Found during:** Task 2 test design
- **Issue:** The plan lists "a CR-ending text before LF" as an InvalidResult case, but `RawLine.init` (plan 02-01) already throws when an LF line ends in CR, so a `ReplaceLine` carrying such a line cannot even be built.
- **Fix:** `EditApplier.apply` catches `IllegalArgumentException` while applying an op and returns `EditError.InvalidResult`. The test uses `ReplaceStateChar` with `to = "\r"` on the last character of an LF line (and `to = "\n"` for the line-split case).
- **Files modified:** EditApplier.kt, EditInverseTest.kt

**2. [Environment] Commands split to satisfy the worktree command checker**
- Compound `git`/`gradle` shell lines were refused by the sandbox and re-run as separate plain commands. No effect on results.

Extra tests beyond the plan list (all within must_haves): `stateCharKeepsBomAndEol`, `stateCharMismatchOnFromAndInvalidCodePoints`, `rejectionIsAllOrNothing`, `outcomeContractExists`.

**Total deviations:** 0 auto-fixed, 2 minor adaptations. **Impact:** none on behavior or later plans.

## Authentication Gates

None.

## Known Stubs

None.

## Threat Flags

None. T-02-05 (stale edits: full expected RawLine, Mismatch/OutOfRange before any change, idempotency test), T-02-06 (post-apply `isWellFormed()` plus invariant catch) and T-02-07 (index-only messages, `redact = true` for the real fixture) are mitigated as planned; T-02-SC accepted, no dependency added.

## Spec bookkeeping

No spec Estado or acceptance checkbox was changed here: the edit layer is the shared base for the writer plans, and the spec sections it supports (02 section 4, 03 sections 3.9 to 3.12, testing 4.3) complete only after plans 02-04 to 02-09. Those plans own the spec status updates and any `.spec/decisions.md` entries.

## Next Phase Readiness

Ready for the parser and writer plans: `Edit`, `EditApplier`, `EditOutcome`, `RejectReason`, `doc(...)`, `Document.bytes()` and `LineDiff` are available. Writers must emit multiple non-contiguous deletes in descending index order, and insertion after a last line without a final newline must include a `ReplaceLine` giving that line an eol (an `InsertLines` there is rejected as `InvalidResult`).

## Self-Check: PASSED

- Created files exist: LineOp.kt, Edit.kt, EditApplier.kt, EditOutcome.kt, Docs.kt, LineDiff.kt, EditInverseTest.kt.
- Commits `ec5ef11`, `725ee9a`, `e418fb2` are ancestors of HEAD; `git rev-list --count` from `plan_head_before` is 3.
- `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :core:test` is green with no skipped tests; `fixtures/private` is git-ignored and untracked.
