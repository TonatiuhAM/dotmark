---
phase: "03"
slug: "insertion-and-atomic-file-i-o"
# status lifecycle: draft (seeded by plan-phase) → validated (set by validate-phase §6)
# audit-milestone §5.5 distinguishes NOT-VALIDATED (draft) from PARTIAL (validated + nyquist_compliant: false) (#2117)
status: draft
nyquist_compliant: true
wave_0_complete: true
created: "2026-12-04"
---

# Phase 03 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution. Source: `03-RESEARCH.md` § Validation Architecture.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4.13.2 (JVM: `core`, `app/src/test`), `kotlinx-coroutines-test` 1.11.0, AndroidX `AndroidJUnitRunner` (`app/src/androidTest`) |
| **Config file** | `core/build.gradle.kts` (Phase 2), `app/build.gradle.kts` (this phase adds deps) |
| **Quick run command** | `JAVA_HOME=/usr/local/android-studio/jbr ./gradlew :core:test --tests '<Class>'` / `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :app:testDebugUnitTest --tests '<Class>'` |
| **Full suite command** | `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :core:test :app:testDebugUnitTest` |
| **Estimated runtime** | ~60 seconds (JVM); device suite separate |

---

## Sampling Rate

- **After every task commit:** Run the class-scoped quick command for the code touched
- **After every plan wave:** Run the full JVM suite command
- **Before `/gsd-verify-work`:** Full JVM suite green with real fixture present (`skipped="0"`), plus instrumented suite on the Z Fold (`OK (N tests)`, 10,000-line median ≤ 100 ms) and manual items
- **Max feedback latency:** 120 seconds

---

## Per-Task Verification Map

To be filled from PLAN.md tasks during execution. Requirement → test map:

| Requirement | Test Type | Automated Command | File Exists | Status |
|-------------|-----------|-------------------|-------------|--------|
| INS-01 | unit + diff | `:core:test --tests '*InsertionTest*'` | ✅ | ✅ green |
| INS-02 | unit + diff | `:core:test --tests '*InsertionTest*' --tests '*InsertionHeadingFormatTest*'` | ✅ | ✅ green |
| INS-03 | unit + diff | `:core:test --tests '*InsertionYearTest*'` | ✅ | ✅ green |
| INS-04 | unit + diff | `:core:test --tests '*ChildInsertionTest*' --tests '*InsertionEolTest*'` | ✅ | ✅ green |
| INS-01..04 / SC-02 | sweep + fuzz | `:core:test --tests '*InsertionRealFixtureTest*' --tests '*InsertionFuzzTest*'` | ✅ | ✅ green |
| INS-05 (migrate) | unit + diff | `:core:test --tests '*MigrateTest*'` | ✅ | ✅ green |
| INS-05 (un-migrate, incl. same-day copy OQ1) | unit + diff | `:core:test --tests '*UnmigrateTest*'` | ✅ | ✅ green |
| SYNC-04 | unit | `:core:test --tests '*ConflictResolverTest*'`; `:app:testDebugUnitTest --tests '*ConflictPolicyRepositoryTest*'` | ✅ | ✅ green |
| SYNC-03 | unit + device | `:app:testDebugUnitTest --tests '*AtomicFileWriterTest*' --tests '*WriteSerializationTest*' --tests '*OrphanTempCleanupTest*'` | ✅ | ✅ green |
| SYNC-02 | unit + device | `:app:testDebugUnitTest --tests '*FileRepositoryReadTest*' --tests '*ReadPerformanceSmokeTest*'` | ✅ | ✅ green |
| SYNC-05 | unit + device | `:app:testDebugUnitTest --tests '*ExternalChangeReloadTest*'` | ✅ | ✅ green |
| SYNC-06 | unit | `:app:testDebugUnitTest --tests '*SyncConflictMatcherTest*'` | ✅ | ✅ green |
| SYNC-01 | unit + device | `:app:testDebugUnitTest --tests '*RecentsTest*' --tests '*PreferencesStoreTest*' --tests '*PermissionStateTest*'` | ✅ | ✅ green |
| ARCH-01 | source scan | `:app:testDebugUnitTest --tests '*ArchitectureGuardTest*'` | ✅ | ✅ green |
| SC-02 | unit | `:app:testDebugUnitTest --tests '*RepositoryDiffTest*'` | ✅ | ✅ green |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- [x] Phase 2 executed (`:core` parser/writer types and test helpers exist)
- [x] Build wiring: `app` → `:core`, coroutines/DataStore catalog entries, manifest permission, `.kotlin/` in `.gitignore`
- [x] `app/src/test` helpers built: `FaultyFileOps`, `FakeFileWatcher` (instead of `FakeChangeWatcher`), in-memory `PreferencesStore`, `ByteDiff`
- [x] Synthetic insertion fixtures (empty, no year, duplicates, malformed D heading, blank gaps, trailing blanks, CRLF/mixed, no final newline, BOM, tab/4-space/none indentation)
- [x] Device instrumented test classes built (five: `SharedStorageRenameInstrumentedTest`, `FileObserverInstrumentedTest`, `StoragePermissionInstrumentedTest`, `ReadPerformanceInstrumentedTest`, `SyncthingRoundTripInstrumentedTest`, plus the `InstrumentedFiles` support object)

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Result (plan 03-09) |
|----------|-------------|------------|---------------------|
| Instrumented suite on Z Fold (observer, shared-storage rename, permission, 10,000-line timing) | SYNC-01/02/03/05 | Needs physical device | ✅ device run OK: rename `OK (2 tests)`, package `OK (12 tests)`; 10,000-line median 95.8 ms (repeats 94.4 and 92.4) from DotmarkPerf, on synthetic data, against the 100 ms limit |
| Permission revocation shows error state | SYNC-01 | System settings interaction | ✅ revocation OK: revoked run `OK (2 tests)` (NoPermission, `NotWritable(NO_PERMISSION)`), re-grant run `OK (2 tests)` |
| Real Syncthing round trip | SYNC-05 | Needs PC + Syncthing | ✅ round trip OK: `OK (1 test)` in 38.7 s through the probe file; no `.dotmark-tmp` and no sync-conflict file on the PC (user confirmed) |
| `.stignore` rule documented | SYNC-03 | Doc check | ✅ `grep -c 'dotmark-tmp' README.md` ≥ 1 |

---

## Validation Sign-Off

- [x] All tasks have `<automated>` verify or Wave 0 dependencies
- [x] Sampling continuity: no 3 consecutive tasks without automated verify
- [x] Wave 0 covers all MISSING references
- [x] No watch-mode flags
- [x] Feedback latency < 120s
- [x] `nyquist_compliant: true` set in frontmatter

**Approval:** 2026-12-04
