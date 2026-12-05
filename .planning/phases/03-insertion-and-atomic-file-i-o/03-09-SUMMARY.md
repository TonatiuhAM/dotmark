---
phase: 03-insertion-and-atomic-file-i-o
plan: 09
subsystem: app-data-device-tests
tags: [kotlin, androidTest, instrumented, file-observer, shared-storage, syncthing, all-files-access]
status: complete

requires:
  - phase: 03-insertion-and-atomic-file-i-o
    provides: "FileRepository read/write pipeline (03-07), AndroidFileWatcher and observer (03-08), AtomicWriter and FileOps (03-02), AndroidPermissionChecker (03-11), orphan temp cleanup (03-12)"
provides:
  - "SYNC-03 on the Z Fold: hidden `.<name>.dotmark-tmp` in the same directory and one ATOMIC_MOVE on shared storage; a failed rename leaves the original and no temp (RESEARCH A2, A3)"
  - "SYNC-05 on the Z Fold: real FileObserver sees a rename replacement made outside the repository, a second replacement (re-arm), an in-place rewrite and a new conflict file; own writes and stopped observing publish nothing (RESEARCH A1)"
  - "SYNC-01 on the Z Fold: All files access granted loads the file; revoked in system settings gives NoPermission and NotWritable(NO_PERMISSION) with no file read or written"
  - "SYNC-02 / D-12 on the Z Fold: 10,000-line read + fingerprint + decode + parse median 95.8 ms (limit 100 ms)"
  - "One real Syncthing round trip on the user's devices through the probe file only"
  - "androidTest support: InstrumentedFiles (newDir, deleteDir, repository, syntheticJournal)"
affects: [03-10 spec closure (A1-A4 confirmed on device, debounce 250 ms held), phase 4 lifecycle wiring]

actuals:
  tokens: 14000
  tasks: 3
  commits: 2
plan_head_before: d6be1b15eb7d6759041b1aec205405eb20ffe4eb
plan_head_after: afac260520368e3f2961e00ced94ba23b9851bc2

tech-stack:
  added: []
  patterns:
    - "Every file-touching device test starts in its own dotmark-instrumented-<UUID> directory and InstrumentedFiles.newDir() fails (never skips) without All files access, so OK (N tests) cannot pass vacuously"
    - "Device observer tests subscribe to repository.events with CoroutineStart.UNDISPATCHED before changing the file; absence checks wait 2,000 ms"
    - "Opt-in tests (expectRevoked, syncProbe) are skipped with Assume unless their instrumentation argument is given"

key-files:
  created:
    - app/src/androidTest/java/dev/tonatiuham/dotmark/data/InstrumentedFiles.kt
    - app/src/androidTest/java/dev/tonatiuham/dotmark/data/SharedStorageRenameInstrumentedTest.kt
    - app/src/androidTest/java/dev/tonatiuham/dotmark/data/FileObserverInstrumentedTest.kt
    - app/src/androidTest/java/dev/tonatiuham/dotmark/data/StoragePermissionInstrumentedTest.kt
    - app/src/androidTest/java/dev/tonatiuham/dotmark/data/ReadPerformanceInstrumentedTest.kt
    - app/src/androidTest/java/dev/tonatiuham/dotmark/data/SyncthingRoundTripInstrumentedTest.kt
  modified: []

key-decisions:
  - "No production change: the device confirmed the 03-07/03-08 pipeline and the 250 ms debounce (RESEARCH A4) without adjustment"
  - "D-12 passes with a thin margin (median 94 to 96 ms against 100 ms); recorded as a note, not a failure"

requirements-completed: [SYNC-01, SYNC-02, SYNC-03, SYNC-05]

coverage:
  - id: D1
    description: "A repository write on the Z Fold's shared storage creates the hidden temp in the same directory, replaces the file with one atomic move, leaves only the file in the directory with the expected bytes; a failing rename leaves the original bytes and no temp"
    requirement: "SYNC-03"
    verification:
      - kind: instrumented
        ref: "app/src/androidTest/java/dev/tonatiuham/dotmark/data/SharedStorageRenameInstrumentedTest.kt#writeUsesHiddenTempAndRename, #failedRenameLeavesOriginal (OK (2 tests), dotmark-03-09-t1.txt)"
        status: pass
    human_judgment: false
  - id: D2
    description: "The real AndroidFileWatcher reports a rename replacement made outside the repository, a second replacement, an in-place rewrite and a conflict file; the repository's own write and a stopped observer produce no ExternalChange"
    requirement: "SYNC-05"
    verification:
      - kind: instrumented
        ref: "app/src/androidTest/java/dev/tonatiuham/dotmark/data/FileObserverInstrumentedTest.kt (6 cases; part of OK (12 tests), dotmark-03-09-t2.txt)"
        status: pass
    human_judgment: false
  - id: D3
    description: "With All files access granted the repository loads the file; with it revoked in system settings the checker is false, the state is NoPermission, a write returns NotWritable(NO_PERMISSION) and no file is read or written"
    requirement: "SYNC-01"
    verification:
      - kind: instrumented
        ref: "app/src/androidTest/java/dev/tonatiuham/dotmark/data/StoragePermissionInstrumentedTest.kt#grantedLoads, #revokedReportsNoPermission (revoked run with -e expectRevoked true: OK (2 tests), dotmark-03-09-revoked.txt; re-grant run: OK (2 tests), dotmark-03-09-granted.txt)"
        status: pass
    human_judgment: false
  - id: D4
    description: "Reading, fingerprinting, decoding and parsing a synthetic 10,000-line file has a median of at most 100 ms over 7 runs after 2 warm-ups on the Z Fold"
    requirement: "SYNC-02"
    verification:
      - kind: instrumented
        ref: "app/src/androidTest/java/dev/tonatiuham/dotmark/data/ReadPerformanceInstrumentedTest.kt#tenThousandLinesMedianWithin100ms (DotmarkPerf median_ms=95.8; repeats 94.4 and 92.4)"
        status: pass
    human_judgment: false
  - id: D5
    description: "One real Syncthing round trip: the line written by the phone reaches the PC with no .dotmark-tmp and no sync-conflict file, and an edit made on the PC is observed on the phone; the .stignore rule is present"
    requirement: "SYNC-05"
    verification:
      - kind: instrumented
        ref: "app/src/androidTest/java/dev/tonatiuham/dotmark/data/SyncthingRoundTripInstrumentedTest.kt (OK (1 test) in 38.7 s, dotmark-03-09-sync.txt)"
        status: pass
    human_judgment: true
    rationale: "PC-side checks (no .dotmark-tmp, no sync-conflict file, the .stignore rule `.*.dotmark-tmp` present) were confirmed by the user"
  - id: D6
    description: "The user approved the device results (OQ11, D-11)"
    requirement: "SYNC-03"
    verification: []
    human_judgment: true
    rationale: "User reply 'aprobado' after being shown the 95.8 ms median"

duration: n/a (interrupted by the user-driven Task 3)
completed: 2026-12-04
---

# Phase 3 Plan 09: Device Checks on the Z Fold Summary

**Six androidTest files that prove on the Samsung Z Fold (SM-F971B) the shared-storage atomic rename, the real FileObserver on file and directory, the All files access state including revocation, the 10,000-line read + parse median (95.8 ms) and one real Syncthing round trip, closed by the user's approval**

## Performance

- **Duration:** not tracked: the plan stopped at the Task 3 checkpoint and resumed after the user-driven checks
- **Completed:** 2026-12-04
- **Tasks:** 3 (Task 1 tracer, Task 2 auto, Task 3 human-verify)
- **Files modified:** 6 created, no production file touched

## Accomplishments

- `InstrumentedFiles` gives every test its own `dotmark-instrumented-<UUID>` directory on `/storage/emulated/0`, deleted in `@After`; `newDir()` fails when All files access is missing.
- The rename test records the targets of `writeNew` and `replace` through a wrapping `FileOps`: `writeNew` targets `.bujo.md.dotmark-tmp`, `replace` moves it onto `bujo.md`, the bytes are the expected ones and the directory lists only `bujo.md`.
- The observer suite (6 cases) ran against the real `AndroidFileWatcher`: rename replacement (one `ExternalChange`), second replacement (re-arm works), in-place rewrite, own write (no `ExternalChange`), conflict file listed within 5 s and never touched, and `stopObserving`.
- The user revoked and re-granted All files access in system settings; the revoked run and the re-grant run each ended `OK (2 tests)`.
- `SyncthingRoundTripInstrumentedTest` refuses any name but `dotmark-sync-probe.md` before any I/O. Run on `/storage/emulated/0/Documents/ObsidianVault/dotmark-sync-probe.md` it ended `OK (1 test)` in 38.7 s.

## Task Commits

1. **Task 1: hidden temp and atomic rename on shared storage (tracer)** - `7679bb6` (test)
2. **Task 2: real FileObserver, permission state, 10,000-line timing, opt-in Syncthing probe** - `afac260` (test)
3. **Task 3: user-driven checks** - no commit (human-verify checkpoint, approved by the user)

**Plan metadata:** the docs commit following this summary.

## Device results

| Run | Command scope | Final line |
|-----|---------------|-----------|
| Task 1 | `-e class ...SharedStorageRenameInstrumentedTest` | `OK (2 tests)` |
| Task 2 | `-e package dev.tonatiuham.dotmark.data` (revoked and Syncthing tests skipped without their arguments) | `OK (12 tests)` |
| Task 3 revoked | `StoragePermissionInstrumentedTest -e expectRevoked true` | `OK (2 tests)` |
| Task 3 re-grant | `StoragePermissionInstrumentedTest` | `OK (2 tests)` |
| Task 3 Syncthing | `SyncthingRoundTripInstrumentedTest -e syncProbe <probe>` | `OK (1 test)` (38.7 s) |

DotmarkPerf (numbers only): `median_ms=95.8 runs_ms=118.7,102.8,95.8,96.8,88.0,88.0,79.4`; two repeats: median 94.4 (`118.4,100.8,94.4,94.5,89.4,82.4,76.6`) and 92.4 (`119.5,101.2,95.4,92.4,89.3,83.0,79.8`).

**Note, thin D-12 margin:** the median passes (at most 100 ms) in all three runs but only by 4 to 8 ms. The runs fall steadily from about 119 ms to about 77 ms, so the JIT is still warming up after the 2 warm-ups; a real cold start in the app will be slower than the measured steady state. Worth revisiting if the file grows or if Phase 4 measures the first load.

## Task 3 checks (user)

- Revocation: Ajustes > Aplicaciones > dotmark > Acceso especial > Acceso a todos los archivos (it is under "Acceso especial", not under "Permisos"); `appops` showed `deny` and then `allow` after the re-grant.
- `.stignore`: the user confirmed `.*.dotmark-tmp` is present in the Syncthing folder (also documented in README.md).
- PC side: the probe held the phone's line; no `.dotmark-sync-probe.md.dotmark-tmp` and no `*.sync-conflict-*` file appeared (user confirmation).
- User approval: "aprobado", after seeing the 95.8 ms median.

## Files Created/Modified

All under `app/src/androidTest/java/dev/tonatiuham/dotmark/data/`:

- `InstrumentedFiles.kt` - `newDir`, `deleteDir`, `repository`, `syntheticJournal` (a copy of the JVM `SyntheticJournal.text`)
- `SharedStorageRenameInstrumentedTest.kt` - `writeUsesHiddenTempAndRename`, `failedRenameLeavesOriginal`
- `FileObserverInstrumentedTest.kt` - 6 observer cases
- `StoragePermissionInstrumentedTest.kt` - `grantedLoads`, `revokedReportsNoPermission` (argument `expectRevoked`)
- `ReadPerformanceInstrumentedTest.kt` - `tenThousandLinesMedianWithin100ms` (tag `DotmarkPerf`)
- `SyncthingRoundTripInstrumentedTest.kt` - opt-in round trip (argument `syncProbe`)

## Decisions Made

- No change in `src/main` was needed; nothing in `.spec/` was touched here (spec closure stays with plan 03-10, which can now record A1 to A4 as confirmed on the device and the 250 ms debounce as held).

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] `revokedReportsNoPermission` counts file-touching calls, not every call**
- **Found during:** Task 2 (reading `FileRepository` before writing the test)
- **Issue:** the plan says the counting `FileOps` wrapper "saw zero calls". `FileRepository.publishRecents()` (03-07) calls `ops.exists(...)` on each recent path after `setActiveFile`; that is a stat and reads nothing, so a literal zero would fail by design.
- **Fix:** the wrapper counts `read`, `writeNew`, `replace`, `deleteIfExists` and `list` and leaves `exists` out. This keeps the plan's intent (no file is read or written). `src/main` is unchanged.
- **Files modified:** `StoragePermissionInstrumentedTest.kt`
- **Verification:** the revoked-path test ran and passed on the device with `-e expectRevoked true` (`OK (2 tests)`).
- **Committed in:** `afac260`

**2. [Rule 3 - Blocking] `list += path` did not compile**
- **Found during:** Task 1
- **Issue:** `Path` is `Iterable<Path>`, so `list += path` resolved to `plusAssign(Iterable)` on a `val` list.
- **Fix:** `.add(...)` in the recording wrapper.
- **Committed in:** `7679bb6`

---

**Total deviations:** 2 auto-fixed (1 bug in the plan text, 1 blocking compile error)
**Impact on plan:** no scope change.

## Issues Encountered

- A first build command piped gradle through `tail`, which hid the failing exit status and made `am instrument` run against a missing test APK; rerun with the output in a file.

## Known Stubs

None.

## Threat Flags

None. T-03-26 (tests only in their own `dotmark-instrumented-<UUID>` directory; the Syncthing test refuses any file but `dotmark-sync-probe.md`; adb allow-list kept; no `adb pull`) and T-03-27 (DotmarkPerf numbers only, logcat read only filtered by tag) were applied.

## User Setup Required

None.

## Self-Check: PASSED

- Files: all six androidTest files exist.
- Commits: `7679bb6` and `afac260` are ancestors of HEAD.
