---
phase: 03-insertion-and-atomic-file-i-o
plan: 12
subsystem: app-data
tags: [kotlin, repository, conflict-policy, mutex, atomic-write, orphan-temp, tdd]
status: complete

requires:
  - phase: 03-insertion-and-atomic-file-i-o
    provides: "FileRepository write pipeline and testRepository (03-07); AtomicWriter.cleanupOrphan and FaultyFileOps (03-02); ConflictResolver, Actions, EditAction (03-05)"
provides:
  - "Repository-level proof of the 04 section 3.5 conflict policy: moved line retried, changed line or dragged block discarded with nothing written"
  - "Repository-level proof of serialized writes (max 1 active, no lost entry), cancellation safety, I/O failure leaving the original, no-op writes and undo through the same pipeline"
  - "D-14: start() and setActiveFile() remove only the active file's own orphan temp, after the permission check and before the read"
affects: [03-08 observer, 03-09 on-device checks, spec 04 closure]

actuals:
  tokens: 9000
  tasks: 3
  commits: 4
plan_head_before: 441d36ba1518e263215f57a5ffff19ead0514e1d
plan_head_after: 98112f960dfaf87828b6d1e8b7c2181346ac848d

tech-stack:
  added: []
  patterns:
    - "loadLocked(cleanOrphanTemp) is the single read entry; only start and setActiveFile pass true, so refresh and write never delete anything"
    - "Orphan cleanup failure (IOException) is swallowed: the leftover stays and the next write deletes it before creating its own temp"

key-files:
  created:
    - app/src/test/java/dev/tonatiuham/dotmark/data/WriteSerializationTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/OrphanTempCleanupTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/data/FileRepository.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/ConflictPolicyRepositoryTest.kt

key-decisions:
  - "No production change was needed for Tasks 1 and 2: the 03-07 write pipeline (re-read, ConflictResolver on the fresh model, apply, AtomicWriter, fingerprint before release, publish, event, scope.async + Mutex) already satisfies every write-side case; this plan adds the tests that prove it"
  - "Orphan cleanup is wired through a cleanOrphanTemp flag on loadLocked instead of a second permission check, so the permission gate and the cleanup cannot drift apart"

requirements-completed: []

coverage:
  - id: D1
    description: "An action on an externally changed file is resolved on the re-read content: a moved line is written at its new index, an insertion is recomputed, a changed line or dragged block is discarded with nothing written, the fresh state is published and DiscardInfo is returned and emitted"
    requirement: "SYNC-04"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/ConflictPolicyRepositoryTest.kt#lineActionRetriedAfterExternalShift, #changedLineDiscardedNothingWritten, #insertionRetriedAfterExternalChange, #dragBlockChangedDiscarded"
        status: pass
    human_judgment: false
  - id: D2
    description: "A failed rename returns Failed with the original bytes, no temp and the previous state; NoChange performs no write; undo as EditAction(base = Written.model) restores the original bytes"
    requirement: "SYNC-03"
    verification:
      - kind: unit
        ref: "ConflictPolicyRepositoryTest.kt#ioFailureLeavesOriginal, #noChangeWritesNothing, #undoThroughRepository"
        status: pass
    human_judgment: false
  - id: D3
    description: "20 concurrent writes never overlap between temp write and rename and each entry lands exactly once; a cancelled caller cannot abandon a started write; each write re-reads the previous result"
    requirement: "SYNC-03"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/WriteSerializationTest.kt#concurrentWritesNeverOverlap, #cancelledCallerDoesNotAbandonWrite, #eachWriteRereads"
        status: pass
    human_judgment: false
  - id: D4
    description: "start() and setActiveFile() delete only .<active-name>.dotmark-tmp, only with permission, and a missing temp is not an error"
    requirement: "SYNC-03"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/OrphanTempCleanupTest.kt (4 tests)"
        status: pass
    human_judgment: false
---

# Phase 3 Plan 12: Write-side hardening and orphan temp cleanup Summary

**The repository's write side is now proven on the JVM: conflict policy on externally changed files (retry where a line only moved, discard where it changed), serialized and cancellation-safe writes, I/O failures that keep the original, and D-14 cleanup of the active file's orphan temp at start and on switch.**

## Accomplishments

- `ConflictPolicyRepositoryTest` grew from 1 to 8 cases: `lineActionRetriedAfterExternalShift` (tracer), `changedLineDiscardedNothingWritten`, `insertionRetriedAfterExternalChange`, `dragBlockChangedDiscarded` (D-07, `BLOCK_CHANGED`), `ioFailureLeavesOriginal`, `noChangeWritesNothing`, `undoThroughRepository`, plus the 03-07 case. External edits are simulated with `Files.write` on the `TemporaryFolder` file without `refresh()`, so the repository only sees them through the re-read inside `write`.
- `WriteSerializationTest` (3 cases): 20 concurrent `createEntry` writes on a 4-thread dispatcher with a 10 ms hold between temp write and rename (max active 1, each `- [ ] tN` exactly once, no temp left); a caller cancelled while the write is blocked in the temp write still completes it (Pitfall 6); a write after an external change re-reads and keeps the external line.
- `OrphanTempCleanupTest` (4 cases) and the only production change: `start()` and `setActiveFile()` call `AtomicWriter.cleanupOrphan` through `loadLocked(cleanOrphanTemp = true)` after the permission check and before the read. `refresh()` and `write()` never delete anything.

## Task Commits

| Task | Name | Commit |
| ---- | ---- | ------ |
| 1 (tracer) | External shift retried, changed line discarded | f1010c0 |
| 2 | Write outcomes, serialization, cancellation | 06e6d06 |
| 3 RED | Failing orphan temp cleanup cases | b6a3984 |
| 3 GREEN | Orphan temp removed at start and on switch | 98112f9 |

## Tracer gate

Task 1 `<verify>` (`ConflictPolicyRepositoryTest`, 3 tests, `failures="0" errors="0"`) passed end to end before the expansion task. Auto mode was not active and `<verify>` is automated-only, so no checkpoint was synthesized: "Tracer verified end-to-end".

## TDD

- **Task 2 RED: unexpected green, investigated.** All 8 `ConflictPolicyRepositoryTest` and 3 `WriteSerializationTest` cases passed on the first run, because the 03-07 pipeline already implements the behavior (Discarded publishes the re-read state through `readLocked`; `scope.async { mutex.withLock { ... } }.await()` gives serialization and cancellation safety; `IOException` maps to `Failed(<class name>)`; NoChange and Rejected return before `AtomicWriter`). Per the fail-fast rule the tests were checked for validity rather than trusted: with the mutex temporarily removed from `serialized`, `WriteSerializationTest` failed (1 of 3, `concurrentWritesNeverOverlap`); the mutex was restored and the production file is unchanged from 03-07 for this task. The tests were committed as a `test(03-12)` commit with no GREEN pair, as no implementation was missing.
- **Task 3 RED:** `startDeletesOnlyActiveTemp` and `switchDeletesNewActiveTemp` failed on their assertions (the orphan temps were still listed); `noPermissionNoCleanup` and `missingTempIsFine` passed as guards of behavior that must not change. Semantic assessment: the target tests executed and failed on the planned assertion, not on compile, import or fixture faults. `gsd_run check tdd-red-evidence` was not run because the plan is `type: execute`.
- **Task 3 GREEN:** all 4 pass, plus `FileRepositoryReadTest` (11), `PermissionStateTest` (4) and the whole `:app:testDebugUnitTest` suite. REFACTOR: none needed.

## Deviations from Plan

None - plan executed exactly as written. (The plan allowed changing `FileRepository` "only where a case fails"; for Tasks 1 and 2 no case failed, so only tests were committed.)

## Known Stubs

None.

## Threat Flags

None. T-03-16 (concurrent writes) is covered by `WriteSerializationTest` with a mutation check; T-03-18 (orphan cleanup) by `OrphanTempCleanupTest` (only the exact `.<active-name>.dotmark-tmp`, only after the permission check); T-03-31 (write on an externally changed file) by the discard and retry cases. No pre-rename fingerprint re-check (OQ9) and no read-size cap (OQ10) were added; `FileRepository` has 0 `Log.`/`println` lines.

## Issues Encountered

None. Spec bookkeeping for spec 04 (status, acceptance checkboxes, ADRs; CLAUDE.md rule 5) is not part of this plan's files and belongs to the phase's spec closure plan, as in 03-02 and 03-07.

## Requirements

SYNC-03 and SYNC-04 are shared with later plans of this phase and stay open until the last declaring plan finishes.

## Next Phase Readiness

Ready for plan 03-08 (observer through `testRepository`).

## Self-Check: PASSED

- FOUND: WriteSerializationTest.kt, OrphanTempCleanupTest.kt, ConflictPolicyRepositoryTest.kt, FileRepository.kt
- FOUND commits: f1010c0, 06e6d06, b6a3984, 98112f9 (ancestors of HEAD)
- Acceptance criteria: `@Test` in ConflictPolicyRepositoryTest 8 (>= 8), WriteSerializationTest 3 (>= 3); `cleanupOrphan` in FileRepository 1 (>= 1); `Log.|println` 0; result XMLs for ConflictPolicyRepositoryTest, WriteSerializationTest, OrphanTempCleanupTest, FileRepositoryReadTest and PermissionStateTest have `failures="0" errors="0"`; full `:app:testDebugUnitTest` green
