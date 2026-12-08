---
phase: 05-inner-screen
plan: 14
subsystem: core-writer
tags: [kotlin, file-integrity, tdd, fix-all, conflict-policy, c-03, adr-210, adr-126]

requires:
  - phase: 05-inner-screen
    provides: "ADR-210 (Q1 = B order, Q7 flow) and spec 03 section 3.9 / spec 04 section 3.5 wording for Corregir todo (05-11, 05-12)"
provides:
  - "FixEdits.fixAll(model, targets): FixBatch of every fixable correction, one ReplaceLine per item line"
  - "FixKind, FixItem, FixBatch"
  - "BatchAction, ActionKind.FIX_ALL, DiscardReason.CONTEXT_CHANGED, Actions.fixAll, ConflictResolver batch branch"
  - "DiscardPanel names the attempted action Corregir todo"
affects: [05-16 fix-all UI (confirmation and repository wiring), 05-10 ticking of spec 03 section 7 and testing.md 4.3]

plan_head_before: b6e5155be038b6a0650777c70f46bbc3da56db87
plan_head_after: b800f597f7bb9c0886bf8b2b95ad3498fb2a6467
actuals:
  tokens: 15000
  tasks: 2
  commits: 4

tech-stack:
  added: []
  patterns:
    - "Batch action: one anchor per item line, every anchor re-found or the whole batch discarded; the re-plan on the fresh file must equal what was confirmed"
    - "Top-down scope walk that mirrors fixing problems one by one, proved against an independent one-by-one oracle"

key-files:
  created:
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixAllTest.kt
    - core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixAllActionTest.kt
  modified:
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/FixEdits.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/Action.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/Actions.kt
    - core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/ConflictResolver.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/components/DiscardPanel.kt

key-decisions:
  - "Q1 = B implemented as a running entry-in-scope flag in one top-down pass: a valid year or day heading, or a malformed day heading that becomes an item, closes the scope; a valid Task or Note, or a malformed entry that becomes an item, opens it"
  - "The write-time re-plan runs FixEdits.fixAll restricted to the found indices; a problem outside the confirmed batch is neither fixed nor allowed to change the scope, so the plan can only equal the confirmed batch or be discarded"
  - "Batch discard on a re-plan difference uses the new DiscardReason.CONTEXT_CHANGED, with the confirmed before lines as lineBefore and the fresh lines at the found indices as lineNow"

patterns-established:
  - "Batch edits are ascending ReplaceLine ops only: indices never shift and each line keeps its own eol"

requirements-completed: [EDIT-04]

duration: 7 min
completed: 2026-12-08
status: complete
---

# Phase 5 Plan 14: Corregir todo core Summary

**FixEdits.fixAll builds one ReplaceLine batch of every fixable heading and entry correction (Q1 = B top-down), and BatchAction FIX_ALL applies it through the conflict policy all or nothing, discarding with "Corregir todo" notice data when any line or its context changed.**

## Performance

- **Duration:** 7 min
- **Started:** 2026-12-08T06:26:30Z
- **Completed:** 2026-12-08T06:33:00Z
- **Tasks:** 2 (both TDD)
- **Files modified:** 7 (2 created, 5 modified)

## Accomplishments

- `FixEdits.fixAll(model, targets)` walks the file once from the top. Fixable `MalformedDayHeading` lines become HEADING items with the same text `fixDayHeading` previews. A `MalformedEntry` becomes CHILD when an entry is in scope (judged after the fixes above it, ADR-210 Q1 = B) and HOIST otherwise. Unfixable headings (ADR-115) are not items and stay malformed. The edit is ascending `ReplaceLine` ops, or `Edit.NONE` with no items.
- `BatchAction`, `ActionKind.FIX_ALL`, `Actions.fixAll` and a `ConflictResolver` branch: every item anchor must be re-found (spec 04 section 3.5), the found indices must be strictly ascending, and the re-plan on the fresh file restricted to those indices must give the same items (kind, before, after). Otherwise the whole batch is discarded, never partially written.
- `DiscardReason.CONTEXT_CHANGED` for "the lines are there but their context changed what the batch writes", and the `Corregir todo` label in `DiscardPanel` so "Ver qué pasó" names the action (Q7).

## RED evidence and TDD gates

- Task 1 RED (`9186300`): FixAllTest with 12 tests plus compiling stubs (FixKind, FixItem, FixBatch, empty `fixAll`). 11 of 12 failed on the planned assertion (batch differs from fixing one by one, no items). `gsd-tools check tdd-red-evidence` returned `RED_EVIDENCE_OK` (target `malformedHeadingsFixtureFixesOnlyTheFixableHeadings`, JUnit XML, fresh report). Semantic assessment: the target ran and failed at the equivalence assertion because the stub returns no items, which is the planned reason; one test (no problems gives no items) passes by design.
- Task 1 GREEN (`d6d7aba`): 12/12 pass, FixTest and FixtureIntegrityTest still green.
- Task 2 RED (`021c381`): FixAllActionTest with 9 tests plus stubs (BatchAction, FIX_ALL, CONTEXT_CHANGED, a resolver branch returning NoChange, `Actions.fixAll` with no anchors). All 9 failed on assertions about the Resolution type or the missing require. The classifier was run only for Task 1.
- Task 2 GREEN (`b800f59`): 9/9 pass, whole core suite and `:app:compileDebugKotlin` green.
- Gate order: test, feat, test, feat. No REFACTOR commit.

## Task Commits

1. **Task 1 RED: failing fixAll tests** - `9186300` (test)
2. **Task 1 GREEN: FixEdits.fixAll** - `d6d7aba` (feat)
3. **Task 2 RED: failing batch action tests** - `021c381` (test)
4. **Task 2 GREEN: BatchAction FIX_ALL through the conflict policy** - `b800f59` (feat)

**Plan metadata:** the docs(05-14) commit that carries this SUMMARY, STATE.md and ROADMAP.md.

## Files Created/Modified

- `core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/FixEdits.kt` - FixKind, FixItem, FixBatch, `fixAll`
- `core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/Action.kt` - `ActionKind.FIX_ALL`, `BatchAction`
- `core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/ConflictResolver.kt` - `DiscardReason.CONTEXT_CHANGED`, `resolveBatch`
- `core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/Actions.kt` - `Actions.fixAll`
- `app/src/main/java/dev/tonatiuham/dotmark/ui/components/DiscardPanel.kt` - `FIX_ALL` label
- `core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixAllTest.kt` - byte integrity and one-by-one equivalence proofs
- `core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixAllActionTest.kt` - all-or-nothing resolver cases

## Proofs of file integrity (T-05-29, T-05-30, T-05-31)

- FixAllTest checks, on every synthetic fixture (except the non-UTF-8 one), on the ADR-210 examples, on CRLF, mixed-eol, BOM and no-final-newline documents (each with and without BOM) and on 300 seeded generated documents (more than 100 of them have items): the batch document equals the one built by fixing the problems one by one from the top with the single fixes (independent oracle that re-parses after every fix); line count, BOM and every eol equal the original; every non-item line equal; ops are one ascending `ReplaceLine` per item; `LineDiff` expectation holds; the inverse restores the original bytes; running `fixAll` on its result gives no items and `Edit.NONE`.
- FixAllActionTest checks: unchanged file gives exactly the batch edit; lines inserted above retarget every item and change nothing else; an edited item line gives TARGET_CHANGED, a deleted one TARGET_GONE, a changed duplicate count DUPLICATES_CHANGED, a valid entry inserted above a hoisted item CONTEXT_CHANGED, reordered items CONTEXT_CHANGED; each notice carries `FIX_ALL` and the confirmed and found lines; an empty batch is not an action.
- No test reads `~/documents/notas/bullet-journal.md` or `fixtures/private/` (grep count 0).

## Decisions Made

- Only the plan's recorded choices (Q1 = B, ADR-126 all or nothing); see key-decisions. Nothing new needs an ADR: `CONTEXT_CHANGED` and the restricted re-plan implement R7 of ADR-212 and ADR-210 as written.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Stubs in the RED commits so the tests compile and fail on assertions**
- **Found during:** Task 1 and Task 2 (RED)
- **Issue:** tdd.md says a compile failure is INVALID_RED, and the new tests name symbols that do not exist yet.
- **Fix:** each RED commit also carries minimal stubs (empty `fixAll`; `BatchAction` and `Actions.fixAll` stubs, a NoChange resolver branch, the enum values) so the targets fail on assertions. The `DiscardPanel` label went into the Task 2 RED commit so every commit compiles the app.
- **Files modified:** FixEdits.kt, Action.kt, ConflictResolver.kt, Actions.kt, DiscardPanel.kt
- **Verification:** `check tdd-red-evidence` returned RED_EVIDENCE_OK for Task 1; the GREEN commits replace every stub.
- **Committed in:** `9186300`, `021c381`

---

**Total deviations:** 1 auto-fixed (1 blocking, process only)
**Impact on plan:** None on behavior; the GREEN code is what the plan specifies.

## Issues Encountered

None. No spec was changed (plan 05-12 already holds the wording); ticking spec 03 section 7 and testing.md 4.3 stays with plan 05-10, which uses FixAllTest and FixAllActionTest as the named proof.

## Known Stubs

None. (The RED-commit stubs are gone in the GREEN commits.)

## Threat Flags

None. No new network, auth or file-access surface; the batch uses the existing verified write path.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Plan 05-16 can wire "Corregir todo": compute `FixEdits.fixAll(model)`, show the confirmation from `FixBatch.items` (before, after, kind), and on confirm submit `Actions.fixAll(model, batch)` through the repository. The repository only needs to route `BatchAction` like any other `Action`; `ConflictResolver.resolve` already handles it.
- No blockers.

## Self-Check: PASSED

- Files exist: FixAllTest.kt, FixAllActionTest.kt (created), FixEdits.kt, Action.kt, Actions.kt, ConflictResolver.kt, DiscardPanel.kt (modified).
- Commits `9186300`, `d6d7aba`, `021c381`, `b800f59` are in the branch history.
- Full suite `./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug` is green: 1116 tests (1095 baseline + 12 + 9), 0 failures, 0 skipped.

---
*Phase: 05-inner-screen*
*Completed: 2026-12-08*
