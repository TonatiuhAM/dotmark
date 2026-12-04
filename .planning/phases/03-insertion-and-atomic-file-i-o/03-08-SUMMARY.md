---
phase: 03-insertion-and-atomic-file-i-o
plan: 08
subsystem: app-data
tags: [kotlin, coroutines, file-observer, debounce, architecture-guard, byte-diff, tdd]
status: complete

requires:
  - phase: 03-insertion-and-atomic-file-i-o
    provides: "FileRepository read/write pipeline, fingerprint and testRepository (03-07); SyncConflictMatcher (03-11); write-side hardening and orphan cleanup (03-12); core Actions and MigrationActions (03-05, 03-06)"
provides:
  - "SYNC-05: while observing, one FileWatcher on the active file and its directory; events are debounced (250 ms), refreshed under the repository mutex, own writes recognized by fingerprint, watcher re-armed after events naming the file"
  - "SYNC-06 observer half: conflict list recomputed on relevant directory events; conflict files are only listed"
  - "AndroidFileWatcher: the only FileObserver user (List<File> constructor, strong reference, ALL_EVENTS mask, forwards only the name)"
  - "ARCH-01: ArchitectureGuardTest source scan (file-mutating APIs only in data/FileOps.kt, android and FileObserver only in the adapters, core pure, no global repository instance)"
  - "SC-02: RepositoryDiffTest, a byte-level LCS line diff for every action type written through the repository"
affects: [03-09 on-device checks, 03-10 spec closure, phase 4 AppContainer and app lifecycle (startObserving/stopObserving)]

actuals:
  tokens: 12600
  tasks: 3
  commits: 5
plan_head_before: c92c18eafa40dfedb210f2b4abbfc246f8908459
plan_head_after: 0ea756afa9aca5f5b6c3e7cb9d8b71463e42dae8

tech-stack:
  added: []
  patterns:
    - "Watcher callback only does Channel.trySend; one consumer coroutine in the repository scope drains a batch after delay(debounceMillis) and refreshes under the mutex"
    - "Own-write recognition has no time window: the only criterion is fingerprint equality under the mutex"
    - "Tests drive the debounce in virtual time (StandardTestDispatcher over the test scheduler, file I/O inline)"
    - "Architecture rules are enforced as a text scan of src/main with comments stripped, with non-vacuity asserts"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/data/FileWatcher.kt
    - app/src/main/java/dev/tonatiuham/dotmark/data/AndroidFileWatcher.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/FakeFileWatcher.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/ExternalChangeReloadTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/ArchitectureGuardTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/ByteDiff.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/RepositoryDiffTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/data/FileRepository.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/TestRepository.kt

key-decisions:
  - "[FLAGGED ASSUMPTION] Debounce is 250 ms (RESEARCH A4, CONTEXT discretion), a constructor parameter debounceMillis; to confirm at the 03-10 review and on the Z Fold in 03-09"
  - "Batch rule: a null name (the file watch) or the active file name triggers the read and a watcher re-arm; a name accepted by SyncConflictMatcher triggers the read (conflict list) without re-arming; .dotmark-tmp, Syncthing temp names and unrelated files are dropped"
  - "The FileRepository private constants moved out of the companion object to a file-level private const, so the architecture guard can forbid any companion object (no global repository instance, ARCH-02 wired in Phase 4)"
  - "ByteDiff tie rule: forward walk, equal lines matched as early as possible, otherwise the old line is dropped first when that keeps the common length; byte-identical migrate copies therefore align with the pre-migration original, documented in the migrate test"

requirements-completed: [SYNC-05, SYNC-06, ARCH-01, SC-02]

coverage:
  - id: D1
    description: "An external replacement of the active file (Syncthing rename) is observed, debounced and reloaded once with one ExternalChange; bursts coalesce; the repository's own write, temp names and unrelated files cause no reload; null name means the active file; the watcher is re-armed so a second replacement is also seen"
    requirement: "SYNC-05"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/ExternalChangeReloadTest.kt#externalReplacementReloads, #burstCoalesced, #ownWriteNoReload, #ignoredNames, #nullNameIsActiveFile, #rearmAfterActiveFileEvent, #secondReplacementAlsoObserved"
        status: pass
    human_judgment: false
  - id: D2
    description: "Conflict files appearing or disappearing in the directory update conflictFiles on directory events without being opened, touched or deleted; stopObserving stops the watcher; setActiveFile restarts it on the new file; refresh() reloads without an observer"
    requirement: "SYNC-06"
    verification:
      - kind: unit
        ref: "ExternalChangeReloadTest.kt#conflictAppearsOnDirectoryEvent, #conflictRemovedOnDirectoryEvent, #stopObservingStopsWatcher, #setActiveFileRestartsWatcher, #resumeRefreshWithoutObserver"
        status: pass
    human_judgment: false
  - id: D3
    description: "ArchitectureGuardTest fails when a file-mutating API appears outside data/FileOps.kt, when android code or FileObserver leaves the adapters, when core uses file I/O or android, or when FileRepository declares a companion object; it cannot pass vacuously"
    requirement: "ARCH-01"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/ArchitectureGuardTest.kt (5 cases; a temporary violating file made 2 of them fail, then was removed)"
        status: pass
    human_judgment: false
  - id: D4
    description: "Every action type written through the repository changes exactly the expected lines of the file on disk (create variants, child, tap with drag, cancel, uncancel, edit, convert, delete with descendants, fixes, migrate, un-migrate, undo, discard, no-change, back-to-back writes); the diff pair reconstructs both files"
    requirement: "SC-02"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/RepositoryDiffTest.kt (29 cases)"
        status: pass
    human_judgment: false
  - id: D5
    description: "The real FileObserver delivers directory and file events on the device and survives a replaced inode; AndroidFileWatcher only compiles against the platform here"
    requirement: "SYNC-05"
    verification: []
    human_judgment: true
    rationale: "android.os.FileObserver and inotify behavior cannot run in a JVM test; exercised on the Z Fold in plan 03-09 (D-11)"

duration: 15min
completed: 2026-12-04
---

# Phase 3 Plan 08: External Change Observer, Architecture Guard and SC-02 Diff Summary

**Debounced file-and-directory observer in FileRepository (own writes recognized by fingerprint, watcher re-armed after rename replacements, conflict list followed on directory events), the AndroidFileWatcher FileObserver adapter, an ARCH-01 source-scan guard and a 29-case byte-level LCS diff test of every action through the repository**

## Performance

- **Duration:** about 15 min (start time not recorded at launch; estimated from the first commit)
- **Started:** 2026-12-04T20:14Z (approximate)
- **Completed:** 2026-12-04T20:29Z
- **Tasks:** 3 (Task 1 tracer, Task 2 auto, Task 3 auto tdd)
- **Files modified:** 9 (7 created, 2 modified)

## Accomplishments

- `FileRepository.startObserving()` / `stopObserving()`: the watcher callback only `trySend`s the name into an unbounded channel; one consumer coroutine in the repository scope waits for the first name, delays 250 ms, drains the burst, and under the mutex runs the normal read (fingerprint comparison, conflict list, `Loaded` + `ExternalChange` only on change). Events for the active file (or a null name) also re-arm the watcher (`stop` then `start`); `setActiveFile` while observing restarts it on the new file.
- Own writes publish nothing: the write stores the new fingerprint before releasing the mutex, so the refresh that follows the temp and rename events finds equal bytes (`ownWriteNoReload` asserts the same state instance and no `ExternalChange`).
- `AndroidFileWatcher`: one `FileObserver(listOf(directory, file), MASK)` held in a field, event masked with `ALL_EVENTS`, callback forwards only the name; `stop` calls `stopWatching` and clears the field.
- `ArchitectureGuardTest` (5 cases) with non-vacuity asserts (scanned count > 0, `FileOps.kt` among them) and sorted `path: token` reports.
- `RepositoryDiffTest` (29 cases) with `ByteDiff` (LCS over separator-preserving ISO-8859-1 lines); each case also checks that the removed/added sets reconstruct both files, and the compound cases check the exact resulting text.

## Task Commits

1. **Task 1: External replacement observed, debounced and reloaded once (tracer)**
   - RED `ad716c2` (test): FileWatcher seam, FakeFileWatcher, `testRepository(watcher, debounceMillis)`, no-op `startObserving`/`stopObserving`, 12 virtual-time cases; 10 failed on their assertions
   - GREEN `0635a5d` (feat): the observer in `FileRepository`
2. **Task 2: FileObserver adapter and ARCH-01 guard** - `9ba5ad1` (feat)
3. **Task 3: Repository diff test for every action type (tdd)**
   - RED `41d7824` (test): `ByteDiff` placeholder reporting no differences; 26 of 29 cases failed on removed/added assertions
   - GREEN `0ea756a` (feat): `ByteDiff` LCS implementation; 29 of 29 pass

**Plan metadata:** the docs commit following this summary.

## TDD Gate Compliance

- Task 1 (tracer) and Task 3 (tdd) both have a `test(03-08)` commit followed by a `feat(03-08)` commit that descends from it. No refactor commit was needed.
- RED evidence, Task 3: `RepositoryDiffTest` compiled against the placeholder `ByteDiff` and 26 cases failed with `AssertionError: removed (old indices) expected:<[3]> but was:<[]>` style messages (planned assertions, intended reason); the 3 that passed (identical inputs, discarded action, no-change action) expect empty diffs, which the placeholder also reports. Semantic assessment: valid RED for the 26. The plan is `type: execute`, so the `gsd_run check tdd-red-evidence` classifier was not required.
- RED evidence, Task 1: 10 of 12 failed on assertions with the no-op placeholders (`ownWriteNoReload` passes vacuously and `resumeRefreshWithoutObserver` already holds through `refresh()`; both are regression guards).

## Tracer feedback gate

Task 1 `<verify>` is automated-only and `HUMAN_VERIFY_MODE` is end-of-phase: the verify command (`ExternalChangeReloadTest`, `ConflictPolicyRepositoryTest`, `FileRepositoryReadTest`) was re-run after the GREEN commit and again as part of the full suite; both passed, so expansion proceeded. No checkpoint was synthesized.

## Files Created/Modified

- `app/src/main/java/dev/tonatiuham/dotmark/data/FileWatcher.kt` - watch seam (`start`, `stop`), no android import
- `app/src/main/java/dev/tonatiuham/dotmark/data/AndroidFileWatcher.kt` - `FileObserver` adapter, `MASK`
- `app/src/main/java/dev/tonatiuham/dotmark/data/FileRepository.kt` - `watcher` and `debounceMillis` parameters, observer code, constants out of the companion object
- `app/src/test/java/dev/tonatiuham/dotmark/data/FakeFileWatcher.kt` - `starts`, `stops`, `emit`, `isStarted`
- `app/src/test/java/dev/tonatiuham/dotmark/data/TestRepository.kt` - `watcher` and `debounceMillis` parameters
- `app/src/test/java/dev/tonatiuham/dotmark/data/ExternalChangeReloadTest.kt` - 12 cases in virtual time
- `app/src/test/java/dev/tonatiuham/dotmark/data/ArchitectureGuardTest.kt` - ARCH-01 scan
- `app/src/test/java/dev/tonatiuham/dotmark/data/ByteDiff.kt` - LCS byte-line diff
- `app/src/test/java/dev/tonatiuham/dotmark/data/RepositoryDiffTest.kt` - 29 cases

## Decisions Made

- 250 ms debounce kept as the flagged assumption A4 (constructor parameter, KDoc says to confirm on the device).
- Relevance is decided under the mutex against the current active file name, so a late batch after `setActiveFile` cannot trigger a read for the wrong file.
- The directory-only conflict event does not re-arm the watcher; only an event naming the active file does.
- No `publishRecents()` on observer refreshes: recents availability is refreshed on `refresh()` (resume), the spec only requires the file read, fingerprint comparison and re-parse for events.
- Spec updates (Estado, criteria, ADRs, A4 value, 04 section 3.7 wording) stay with plan 03-10, which lists `.spec/04-file-sync.md` and `.spec/decisions.md` in its files; nothing in `.spec/` was changed here.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] FileRepository had a companion object that the new guard forbids**
- **Found during:** Task 2 (ArchitectureGuardTest `noGlobalRepositoryInstance`)
- **Issue:** `FileRepository` held `EVENT_BUFFER` and the debounce default in a `private companion object`; the plan's own guard (and the truth "FileRepository.kt declares no companion object") would fail.
- **Fix:** `EVENT_BUFFER` became a file-level `private const val`; the debounce default is the literal `250` in the constructor with KDoc.
- **Files modified:** `app/src/main/java/dev/tonatiuham/dotmark/data/FileRepository.kt`
- **Verification:** `ArchitectureGuardTest` 5/5; a temporary file with `import android.util.Log` and `.delete()` in `data/` made `androidImportsOnlyInAdapters` and `onlyFileOpsMutatesFiles` fail, then was removed
- **Committed in:** `9ba5ad1`

**2. [Rule 3 - Blocking] Plan commit ledger could not be persisted**
- **Found during:** before the first commit
- **Issue:** the sandbox refuses writes into the shared `.git/worktrees/...` directory, so the per-plan ledger file of the commit protocol (0c) could not be created.
- **Fix:** the base commit (`c92c18e`, HEAD at plan start) was recorded from `git rev-parse HEAD` before any commit and used for `plan_head_before`; `commits: 5` is `git rev-list --count c92c18e..HEAD` measured before this summary commit.
- **Files modified:** none

---

**Total deviations:** 2 auto-fixed (1 bug, 1 blocking)
**Impact on plan:** no scope change; the companion move is required by the plan's own guard.

## Issues Encountered

- The first RED run of Task 1 needed no-op `startObserving`/`stopObserving` placeholders and the `FileWatcher` seam in the RED commit so the cases compile and fail on assertions rather than on missing symbols.
- LCS ties between identical lines (blank lines, the byte-identical migrate copy) make the reported indices depend on the tie rule; the rule is fixed and documented in `ByteDiff`, and the compound cases additionally assert the exact resulting text so the index sets cannot hide a wrong edit.

## Known Stubs

None. The only placeholders (no-op observer methods, empty `ByteDiff`) existed in RED commits and were replaced in the GREEN commits.

## Threat Flags

None. The surface added (inotify event names from other processes) is the plan's T-03-22..T-03-25: names are only compared, never opened; bursts are debounced; the callback does no I/O.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- 03-09 can exercise `AndroidFileWatcher` on the device (replacement by rename seen twice, own write silent, directory events for `.sync-conflict`) and confirm or change the 250 ms debounce.
- 03-10 carries the spec wording (04 section 3.7 observer design, A4 value) and the decisions record.
- Phase 4 wires `startObserving()`/`stopObserving()` to the app lifecycle and creates the single repository in `AppContainer`.

## Self-Check: PASSED

- Created files exist: FileWatcher.kt, AndroidFileWatcher.kt, FakeFileWatcher.kt, ExternalChangeReloadTest.kt, ArchitectureGuardTest.kt, ByteDiff.kt, RepositoryDiffTest.kt, FileRepository.kt, TestRepository.kt (verified with `[ -f ]`).
- Commits `ad716c2`, `0635a5d`, `9ba5ad1`, `41d7824`, `0ea756a` are ancestors of HEAD.
- Acceptance criteria: `interface FileWatcher` 1; `startObserving|stopObserving` 2; ExternalChangeReloadTest 12 `@Test`, `failures="0" errors="0"`; `ALL_EVENTS` 1, `startWatching` 1; ArchitectureGuardTest 5 `@Test`, `failures="0" errors="0"`; `MigrationActions.` 3; RepositoryDiffTest 29 `@Test`, `failures="0" errors="0"`.
- Plan verification: `:core:test :app:testDebugUnitTest :app:assembleDebug` BUILD SUCCESSFUL.

---
*Phase: 03-insertion-and-atomic-file-i-o*
*Completed: 2026-12-04*
