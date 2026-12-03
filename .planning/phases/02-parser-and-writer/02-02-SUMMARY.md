---
phase: 02-parser-and-writer
plan: 02
subsystem: core
tags: [kotlin-jvm, junit4, line-ops, undo, lossless-roundtrip]

requires:
  - phase: 02-parser-and-writer
    provides: RawLine / Document / LosslessCodec from plan 02-01
provides:
  - LineOp (ReplaceStateChar, ReplaceLine, InsertLines, DeleteLines) with derivable inverses
  - Edit (ordered ops, inverse(), NONE) and verified all-or-nothing EditApplier returning Applied(document, inverse) or Rejected(EditError)
  - EditOutcome (Ready / NoChange / Rejected) and RejectReason (11 constants) shared by the writer plans
  - Test support Docs.kt (doc, bytes, fixtureDoc) and LineDiff (expected-lines DSL, redacting assertLines, assertInverseRestores)
affects: [02-04 to 02-09 writers, phase 3 repository, phase 4 undo stack]

plan_head_before: f6eb4fc6cc88eba45add3c19ee2b06f6ea0f4fe3
plan_head_after: 959a288b709babfe1fb491793154b17971f8a4d9

actuals:
  tokens: 6500
  tasks: 2
  commits: 2

tech-stack:
  added: []
  patterns:
    - "Every op carries the full expected RawLine (text and eol) and the written content; apply verifies each op against the evolving working copy before mutating"
    - "Rejection returns before any result exists; the input Document is never mutated"
    - "Post-apply Document.isWellFormed() guards separators and surrogates; a RawLine invariant violation while writing a state char maps to InvalidResult"
    - "Real-fixture tests report indices only (LineDiff redact mode), never line text"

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
  - "ReplaceStateChar validates in init that from and to are single code points and that from sits at offset in expected.text; a written line that breaks a RawLine invariant (to = CR before an LF eol, or LF) is caught in apply and returned as InvalidResult"
  - "Edit ops index the document at the moment each op applies; writers emit non-contiguous deletes in descending order and the inverse re-inserts ascending"

patterns-established:
  - "Tests build the expected line list independently with LineDiff.expect(before).replace/delete and assert inverse restores bytes"

requirements-completed: [EDIT-05]

duration: 12min
completed: 2026-12-03
status: complete
---

# Phase 2 Plan 02: Line operations and verified edit application Summary

**Four line operations carrying expected and new content, an all-or-nothing `EditApplier` that returns the recorded inverse, and a shared writer outcome type, proven byte-exact on the spec example, the real journal and 500 seeded random edits.**

## Performance

- **Duration:** ~12 min
- **Tasks:** 2 of 2
- **Files:** 7 created

## Accomplishments

- `LineOp`, `Edit` and `EditApplier` implement the four operations of `.spec/02-architecture.md` section 4; `apply` compares the full expected `RawLine` (text and eol) of every target, rejects with `Mismatch`, `OutOfRange` or `InvalidResult`, and never touches the input.
- Forward then inverse restores `LosslessCodec.write` bytes for single ops, multi-op edits, adjacent descending deletes, delete of the last line of a file with no final newline (`a\nb` -> `a\n` -> `a\nb`), zero-line documents, BOM files and 500 random edits (1 to 4 ops each).
- Real fixture: toggling the first `- [ ] ` line changes only that line index and the inverse restores the exact bytes; `EditInverseTest` XML shows `tests="14" skipped="0" failures="0" errors="0"`. Failure messages carry indices and seeds only.
- `EditOutcome` and `RejectReason` exist as the single shared contract for the wave-5 writer plans.

## Task Commits

1. **Task 1 (tracer): ops, applier, test support, spec example and real fixture toggle** - `cbf4ad6` (feat)
2. **Task 2: all four ops, rejections, well-formedness, random round trips, EditOutcome** - `959a288` (feat)

Tracer gate: `<verify>` re-run end to end passed (2 tests, `skipped="0"`), no `blocking-human` gate, so expansion continued.

## Deviations from Plan

**1. [Process] Task 2 tests passed on first run (no RED phase)**
- `EditApplier` was already complete from Task 1, so the Task 2 tests exercised existing code and went green immediately; the plan allows RED only "where they exercise new code". `EditOutcome` has no behavior to test.

**2. [Plan wording] `ReplaceStateChar` fails fast in `init`**
- The plan says apply requires `from` at `offset` (Mismatch). `init` additionally requires it, so a malformed op cannot be constructed; the stale-content case (line changed since) is still reported as `Mismatch` because apply compares the whole expected `RawLine`.

No other deviations.

## Authentication Gates

None.

## Known Stubs

None.

## Threat Flags

None. No network, auth or file-system surface; the plan adds pure Kotlin only. Mitigations T-02-05 (full expected-line check, idempotency test), T-02-06 (post-apply `isWellFormed`, `InvalidResult`) and T-02-07 (redacted diff) are implemented and tested.

## Issues Encountered

None. Spec bookkeeping (status, acceptance ticks, ADRs for D-13 to D-20 reasons) was not part of this plan and is left to the plans that implement those behaviors, as in 02-01.

## Self-Check: PASSED

- Files exist: `LineOp.kt`, `Edit.kt`, `EditApplier.kt`, `EditOutcome.kt`, `Docs.kt`, `LineDiff.kt`, `EditInverseTest.kt`.
- Commits `cbf4ad6` and `959a288` are ancestors of HEAD; `git rev-list --count f6eb4fc..HEAD` = 2.
- `:core:test` green; `EditInverseTest` 14 tests, 0 failures, 0 skipped; `@Test` count 14 (>= 10).
