---
phase: 03-insertion-and-atomic-file-i-o
plan: 07
subsystem: app-data
tags: [kotlin, repository, coroutines, mutex, stateflow, atomic-write, syncthing, tdd]
status: complete

requires:
  - phase: 03-insertion-and-atomic-file-i-o
    provides: "FileOps, AtomicWriter, Fingerprint (03-02); PreferencesStore, Recents (03-03); ConflictResolver, Actions, EditAction (03-05); PermissionChecker, SyncConflictMatcher (03-11)"
provides:
  - "FileRepository: single owner of the active file with StateFlow state, SharedFlow events, conflictFiles and recentFiles"
  - "Write pipeline under one Mutex: permission, re-read, ConflictResolver on the fresh model, EditApplier on the fresh document, AtomicWriter, fingerprint stored before release, Loaded published, Written emitted"
  - "RepositoryState, RepositoryEvent, WriteOutcome, NotWritableReason, RecentFile"
  - "testRepository(...) factory and SyntheticJournal.text(lines) for tests"
affects: [03-08 observer and architecture guard, 03-09 on-device checks, 03-12 write-side hardening and orphan cleanup, Phase 4 use cases and AppContainer]

actuals:
  tokens: 8000
  tasks: 2
  commits: 3
plan_head_before: f32d0871b3ac13f2c58c4dd686fa624dc30cb975
plan_head_after: 28f8e7bee6c98be86621c4a118b761891513d13f

tech-stack:
  added: []
  patterns:
    - "Every public repository function runs as scope.async { mutex.withLock { ... } }.await(); private helpers never lock (Mutex is not reentrant)"
    - "No suspension between the re-read and the rename: writeLocked, loadLocked and readLocked are plain functions over the blocking FileOps"
    - "Permission is asked anew (hasAllFilesAccess) in loadLocked, which start, setActiveFile, refresh and write all go through"
    - "Events use MutableSharedFlow(extraBufferCapacity = 16) with tryEmit so emitting never suspends inside the critical section"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/data/RepositoryState.kt
    - app/src/main/java/dev/tonatiuham/dotmark/data/FileRepository.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/TestRepository.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/ConflictPolicyRepositoryTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/FileRepositoryReadTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/PermissionStateTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/ReadPerformanceSmokeTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/SyntheticJournal.kt
  modified: []

key-decisions:
  - "The Task 1 tracer ships the complete public API; start, refresh and removeRecent were empty stubs and recents/conflicts/NotFound/ReadFailed/permission-at-every-call were left for Task 2, so the Task 2 RED fails on behavior and not on compilation"
  - "ExternalChange is emitted whenever a read finds a fingerprint different from the last known one for the active path (kept across NoPermission/NotFound states, reset on a file switch or start); an own write stores its fingerprint first, so it never triggers one"
  - "Permission and no-file are resolved in one private loadLocked, which write also uses, so a revoked write sets state NoPermission and returns NotWritable(NO_PERMISSION) without a second code path"
  - "A failing directory listing means no conflict names (empty list), never a read failure"

requirements-completed: []

coverage:
  - id: D1
    description: "A created entry reaches the file through re-read, conflict policy, hidden temp and atomic rename in one serialized critical section; the new fingerprint is published and the Written hook emitted"
    requirement: "SYNC-03"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/ConflictPolicyRepositoryTest.kt#createEntryWrittenThroughPipeline"
        status: pass
    human_judgment: false
  - id: D2
    description: "Read side reports no file, loaded (fingerprint + model), not found, read failed and read-only (non-UTF-8, write refused, no temp write attempted); reads run on the injected dispatcher; an unchanged refresh publishes nothing and a changed one publishes Loaded plus ExternalChange"
    requirement: "SYNC-02"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/FileRepositoryReadTest.kt (11 tests)"
        status: pass
    human_judgment: false
  - id: D3
    description: "Permission is checked on every start, refresh, read and write; revocation gives NoPermission / NotWritable(NO_PERMISSION) with the file untouched, and a regrant reloads"
    requirement: "SYNC-01"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/PermissionStateTest.kt (4 tests)"
        status: pass
    human_judgment: true
    rationale: "The real isExternalStorageManager() answer and the revocation flow on a device are checked in plan 03-09"
  - id: D4
    description: "Recents are published with availability (a deleted recent is unavailable and removable), setActiveFile moves the file to the top, and .sync-conflict names of the active file are listed without touching those files"
    requirement: "SYNC-06"
    verification:
      - kind: unit
        ref: "FileRepositoryReadTest.kt#recentsAvailability, #setActiveFileMovesToTop, #conflictNamesListedAndUntouched"
        status: pass
    human_judgment: false
  - id: D5
    description: "A synthetic 10,000-line journal is read and parsed through the repository within the 3 s JVM smoke bound (model size 10,000)"
    requirement: "SYNC-02"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/ReadPerformanceSmokeTest.kt#tenThousandLinesSmoke"
        status: pass
    human_judgment: true
    rationale: "The 100 ms median target on the Z Fold is measured on device in plan 03-09 (D-12)"

duration: 10 min
completed: 2026-12-04
---

# Phase 3 Plan 07: FileRepository Summary

**`FileRepository` is the single owner of the active file: it reads off the caller's thread with a SHA-256 fingerprint, keeps permission, recents (with availability) and `.sync-conflict` state, and serializes every write through re-read, conflict policy, apply, hidden temp and atomic rename under one mutex.**

## Accomplishments

- `RepositoryState` (`Loading`, `NoFile`, `NoPermission`, `NotFound`, `ReadOnly`, `ReadFailed`, `Loaded`), `RepositoryEvent` (`Written`, `ExternalChange`, `ActionDiscarded`), `WriteOutcome` (`Written` with the inverse edit for undo, `NoChange`, `Rejected`, `Discarded`, `NotWritable`, `Failed`), `NotWritableReason` and `RecentFile`.
- Write pipeline (spec 04 section 3.4): no active file -> `NotWritable(NO_FILE)`; permission and re-read through `loadLocked`; `ConflictResolver.resolve` on the fresh model; `EditApplier.apply` on the fresh document; `AtomicWriter.write` of `LosslessCodec` bytes; the new fingerprint is stored before the mutex is released, `Loaded` is published and `Written` emitted. `IOException` becomes `Failed(<class simple name>)` with the state unchanged.
- Read side (sections 3.1 to 3.3, 3.8, 6): a published `Loaded` only when the fingerprint changes, `ExternalChange` on a differing fingerprint, `NotFound` / `ReadFailed` / `ReadOnly`, `NoPermission` on every entry point, `conflictFiles` from `SyncConflictMatcher.conflictsIn` (names only), `recentFiles` with availability, `removeRecent`.
- 17 new JVM tests over real `TemporaryFolder` files: `ConflictPolicyRepositoryTest` 1, `FileRepositoryReadTest` 11, `PermissionStateTest` 4, `ReadPerformanceSmokeTest` 1; the whole `:app:testDebugUnitTest` suite is green.

## Task Commits

| Task | Name | Commit |
| ---- | ---- | ------ |
| 1 (tracer) | Create an entry through the repository pipeline | 477fb6e |
| 2 RED | Failing read-side cases | ad19e8d |
| 2 GREEN | Repository read side | 28f8e7b |

## Tracer gate

Task 1 `<verify>` (`ConflictPolicyRepositoryTest`, `failures="0" errors="0"`) passed end to end before the expansion task. Auto mode was not active and the `<verify>` is automated-only, so no checkpoint was synthesized: "Tracer verified end-to-end".

## TDD (Task 2)

- RED: 16 tests compiled and ran; 10 failed on the unimplemented behavior (`noActiveFileIsNoFile`, `missingFileIsNotFound`, `readErrorIsReadFailed`, `refreshAfterExternalChangePublishes`, `recentsAvailability`, `setActiveFileMovesToTop`, `conflictNamesListedAndUntouched`, `noPermissionAtStart`, `revocationDetectedOnRefresh`, `regrantReloads`). Failures were assertion errors, plus two uncaught `IOException`/`NoSuchFileException` from the Task 1 read (the planned NotFound/ReadFailed mapping did not exist yet). The other 6 passed at RED because the Task 1 tracer already implements them (load, off-thread read, read-only, unchanged refresh, revoked write, smoke bound); they lock that behavior in. Semantic assessment: the target tests executed and failed for the planned reason, not on compile, import or fixture faults. `gsd_run check tdd-red-evidence` was not run because the plan is `type: execute`.
- GREEN: all 16 pass, and the full app suite is green.
- REFACTOR: none needed.

## Deviations from Plan

**1. [Rule 1 - Bug] Test helper thread name under the coroutine debug agent**
- **Found during:** Task 2 (RED run)
- **Issue:** `readRunsOffCallerThread` compared the recorded thread name to `dotmark-io-test`, but the coroutine debug agent appends ` @coroutine#N` to the name while a coroutine runs.
- **Fix:** `SpyFileOps` strips the ` @coroutine` suffix before recording the name (test code only).
- **Files modified:** `app/src/test/java/dev/tonatiuham/dotmark/data/FileRepositoryReadTest.kt` (fixed before the RED commit)

**2. [Plan interpretation] Test helpers placed in `FileRepositoryReadTest.kt`**
`SpyFileOps` (counts reads, records read threads, can make reads fail) and `collectEvents`/`EventLog` are internal top-level declarations in `FileRepositoryReadTest.kt`, shared with `PermissionStateTest`, instead of a new file, so the plan's file list stays exact. No behavior change.

**Total deviations:** 1 auto-fixed (test bug). **Impact:** none on production code.

## Known Stubs

None. (`start`, `refresh` and `removeRecent` were empty in the Task 1 commit by design and are implemented in the Task 2 GREEN commit.)

## Threat Flags

None. T-03-17 (non-UTF-8 never written; the test asserts `FaultyFileOps.beforeWriteNew` is never called) and T-03-20 (no `Log`/`println` in `FileRepository`, grep gate 0; `Failed` carries only a class name) are mitigated. T-03-19 and T-03-21 are accepted as planned: no pre-rename fingerprint re-check (OQ9) and no read-size cap (OQ10) were added. T-03-16 (concurrent writes) and T-03-18 (orphan cleanup) belong to plan 03-12.

## Issues Encountered

- Spec bookkeeping for spec 04 (status, acceptance checkboxes, ADRs; CLAUDE.md rule 5) is not part of this plan's files; it belongs to the phase's spec closure plan, as in 03-02. The orphan temp cleanup (D-14), write-side hardening and the observer are plans 03-12 and 03-08.
- Plan 03-06 is paused at a user decision checkpoint and was not touched by this plan.

## Requirements

SYNC-01, SYNC-02, SYNC-03, SYNC-04 and SYNC-06 are shared with later plans of this phase (03-08, 03-12 and others) and stay open until the last declaring plan finishes.

## Next Phase Readiness

Ready for plan 03-12 (write-side hardening, serialization, cancellation, I/O failure, orphan cleanup) and 03-08 (observer through `testRepository`).

## Self-Check: PASSED

- FOUND: RepositoryState.kt, FileRepository.kt, TestRepository.kt, ConflictPolicyRepositoryTest.kt, FileRepositoryReadTest.kt, PermissionStateTest.kt, ReadPerformanceSmokeTest.kt, SyntheticJournal.kt
- FOUND commits: 477fb6e, ad19e8d, 28f8e7b (ancestors of HEAD)
- Acceptance criteria: `ConflictResolver.resolve` 1, `withLock` 2, `Log.|println` 0, `import android` 0, `SyncConflictMatcher.conflictsIn` 1, `hasAllFilesAccess` 1, `@Test` in FileRepositoryReadTest 11 (>= 11); result XMLs for ConflictPolicyRepositoryTest, FileRepositoryReadTest, PermissionStateTest and ReadPerformanceSmokeTest have `failures="0" errors="0"`
