---
phase: 03-insertion-and-atomic-file-i-o
plan: 11
subsystem: data
tags: [kotlin, android, permissions, syncthing, conflict-files, tdd]
status: complete

requires:
  - phase: 03-insertion-and-atomic-file-i-o
    provides: "app/data layer and test setup (plan 03-02)"
provides:
  - "Manifest declares MANAGE_EXTERNAL_STORAGE (ADR-008); the debug APK carries it"
  - "PermissionChecker fun interface (hasAllFilesAccess) with no android import, usable from JVM tests as a lambda"
  - "AndroidPermissionChecker: stateless, asks Environment.isExternalStorageManager() on every call"
  - "SyncConflictMatcher.matches(activeFileName, candidate) and conflictsIn(activeFileName, names) over names only"
affects: [03-07 repository wiring, 03-12 repository checks, 03-09 on-device permission check]

actuals:
  tokens: 3500
  tasks: 2
  commits: 3
plan_head_before: af8a8c582eb00d5ceeac420b7f6f334c7dac048f
plan_head_after: 6ab66848b158b30a0a05874aae612d761d184acc

tech-stack:
  added: []
  patterns:
    - "Platform behind a fun interface seam; the Android adapter is the only class importing android.*"
    - "Active file name split at its last dot (unless leading) and matched literally via Regex.escape, case-sensitive"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/data/PermissionChecker.kt
    - app/src/main/java/dev/tonatiuham/dotmark/data/AndroidPermissionChecker.kt
    - app/src/main/java/dev/tonatiuham/dotmark/data/SyncConflictMatcher.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/SyncConflictMatcherTest.kt
  modified:
    - app/src/main/AndroidManifest.xml

key-decisions:
  - "The RED commit carries a skeleton SyncConflictMatcher (false / empty list) so the tests compile and fail on assertions for the planned behavior, not on a build failure"
  - "AndroidPermissionChecker keeps no cached field, so the repository sees a revocation on its next check"

requirements-completed: []

coverage:
  - id: D1
    description: "The debug APK declares MANAGE_EXTERNAL_STORAGE and the app reports All files access through a JVM-safe seam, asking the system on every call"
    requirement: "SYNC-01"
    verification:
      - kind: command
        ref: "./gradlew :app:assembleDebug && aapt2 dump permissions app-debug.apk | grep MANAGE_EXTERNAL_STORAGE"
        status: pass
    human_judgment: true
    rationale: "The real isExternalStorageManager() answer depends on the device grant state; it is checked on device in plan 03-09"
  - id: D2
    description: "Only Syncthing conflict names of the active file match (prefix siblings, other extensions, case, conflict-of-conflict and temp names do not); special characters and non-ASCII are literal; extensionless files work; conflictsIn is sorted ascending"
    requirement: "SYNC-06"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/SyncConflictMatcherTest.kt (13 tests)"
        status: pass
    human_judgment: false
---

# Phase 3 Plan 11: Permission seam and sync-conflict matcher Summary

All files access is declared and exposed through a JVM-safe `PermissionChecker` seam with a stateless Android adapter, and `SyncConflictMatcher` recognizes Syncthing `.sync-conflict` names of the active file by name alone.

## Accomplishments

- Manifest: `MANAGE_EXTERNAL_STORAGE` with `tools:ignore="ScopedStorage"`, nothing else changed; the debug APK's `aapt2 dump permissions` lists it (SYNC-01, ADR-008).
- `PermissionChecker` (`fun interface`, no android import) and `AndroidPermissionChecker` returning `Environment.isExternalStorageManager()` on each call.
- `SyncConflictMatcher` (`<base>.sync-conflict-<8 digits>-<6 digits>[-<id>]<.ext>`), 13 JVM tests green (SYNC-06, 04 section 3.8, ADR-072). It never touches a file.

## Task Commits

| Task | Name | Commit |
| ---- | ---- | ------ |
| 1 | All files access declaration and PermissionChecker seam (tracer) | 0b4af6b |
| 2 RED | Failing matcher cases | 7712a71 |
| 2 GREEN | Matcher implementation | 6ab6684 |

## TDD (Task 2)

- RED: `SyncConflictMatcherTest` against a skeleton returning `false`/`emptyList()`; 13 tests ran, 6 failed on assertions (`acceptsSyncthingConflictNameWithDeviceId`, `acceptsOlderConflictNameWithoutDeviceId`, `matchesActiveNameLiterallyWithSpecialCharacters`, `matchesNonAsciiActiveName`, `extensionlessActiveFileMatchesWithoutSuffix`, `conflictsInReturnsMatchesSortedAscending`); the negative cases passed trivially. Semantic assessment: the target tests executed and failed on the planned positive-match assertions, not on compile or fixture errors.
- GREEN: regex-based implementation; 13/13 pass (`failures="0" errors="0"`).
- REFACTOR: none needed.

## Tracer gate

Task 1 `<verify>` (assembleDebug plus aapt2 permission grep) passed end to end before expansion.

## Deviations from Plan

None - plan executed exactly as written. (The skeleton in the RED commit is the means of obtaining an assertion-based RED, not a deviation from the plan's behavior.)

## Known Stubs

None.

## Threat Flags

None. T-03-07 mitigated (Regex.escape, names compared only); T-03-08 accepted per ADR-008.

## Requirements

SYNC-01 and SYNC-06 are shared with later plans of this phase and stay open until the last declaring plan finishes.

## Self-Check: PASSED

- FOUND: PermissionChecker.kt, AndroidPermissionChecker.kt, SyncConflictMatcher.kt, SyncConflictMatcherTest.kt
- FOUND commits: 0b4af6b, 7712a71, 6ab6684
- Acceptance criteria: manifest grep 1, APK dump 1, isExternalStorageManager 1, import android in PermissionChecker 0, Regex.escape >= 1, @Test 13 >= 6, test XML failures 0 errors 0
