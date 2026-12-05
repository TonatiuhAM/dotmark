---
phase: 04-outer-screen-app
plan: 22
subsystem: ui
tags: [lifecycle, repeatOnLifecycle, application, di, robolectric, compose]
status: complete

requires:
  - phase: 04-outer-screen-app
    provides: 04-01 AppContainer.create, AppViewModel.factory, AppRoot and the tracer harness
  - phase: 03-repository
    provides: FileRepository start, refresh, startObserving, stopObserving and the NoFile/NoPermission publication in loadLocked
provides:
  - observeWhileStarted(lifecycle, repository) and RepositoryLifecycleEffect(repository) in ui/RepositoryLifecycle.kt
  - DotmarkApp, the single owner of the process-wide AppContainer
  - MainActivity hosting DotmarkTheme { AppRoot(viewModel) } with the viewModels delegate and AppViewModel.factory
  - manifest android:name=".DotmarkApp" (nothing else changed)
  - LifecycleObserveTest (5 tests) and MainActivitySmokeTest (1 test)
affects: [04-17, 04-13, 04-16]

actuals:
  tokens: 3200
  tasks: 2
  commits: 3
plan_head_before: 74e4c3aafa7e24ecb447d82910a5b347d90a796e
plan_head_after: 186ed9ecf4feab8ceb58965f580422b8272a5caa

tech-stack:
  added: []
  patterns:
    - "Observation is bound to the host lifecycle with repeatOnLifecycle(STARTED): refresh, then startObserving, then awaitCancellation, with stopObserving in finally under NonCancellable"
    - "A Composable effect (RepositoryLifecycleEffect) is the only place that calls repository.start(); the root composable calls it first"
    - "The Application subclass owns the AppContainer through a lazy property; Activities read it and pass it to the ViewModel factory"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/RepositoryLifecycle.kt
    - app/src/main/java/dev/tonatiuham/dotmark/DotmarkApp.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/LifecycleObserveTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/MainActivitySmokeTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt
    - app/src/main/java/dev/tonatiuham/dotmark/MainActivity.kt
    - app/src/main/AndroidManifest.xml

key-decisions:
  - "No permission check was added: FileRepository.loadLocked already publishes NoFile (no stored path) and NoPermission (checker denies) before any read, as the plan required verifying"
  - "NonCancellable around stopObserving is kept as defense in depth: FileRepository.serialized already runs the stop in the repository's own scope, so the stop survives a cancelled caller even without it (see Deviations)"

requirements-completed: [ARCH-02, SC-03]

coverage:
  - id: D1
    description: "The active file is refreshed and observed while the lifecycle is STARTED, an external change reloads after the 250 ms debounce, STOP and cancellation stop the watcher, and the next START re-reads the file"
    requirement: "SC-03"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/LifecycleObserveTest.kt (5 tests)"
        status: pass
    human_judgment: false
  - id: D2
    description: "A launch with no stored active file reaches NoFile (Antes de empezar) because AppRoot calls repository.start() on entering composition"
    requirement: "SC-03"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/MainActivitySmokeTest.kt#launchShowsNoFileAndRecreationKeepsTheContainer"
        status: pass
    human_judgment: false
  - id: D3
    description: "DotmarkApp owns one AppContainer per process; the real MainActivity hosts AppRoot through it and an Activity recreation reuses the same container instance"
    requirement: "ARCH-02"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/MainActivitySmokeTest.kt#launchShowsNoFileAndRecreationKeepsTheContainer"
        status: pass
      - kind: other
        ref: "./gradlew :app:assembleDebug"
        status: pass
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/ArchitectureGuardTest.kt (9 tests, repositoryBuiltOnlyInContainer)"
        status: pass
    human_judgment: false
  - id: D4
    description: "The app opens on a real device or emulator and shows the NoFile card on a clean install, then the list after a file is chosen"
    verification: []
    human_judgment: true
    rationale: "Robolectric proves the wiring; launching the signed debug APK on hardware is a device check that no unit test asserts"

duration: 15min
completed: 2026-12-05
---

# Phase 04 Plan 22: Lifecycle Binding and Real App Entry Summary

**Active file observed only while the app is STARTED (refresh on every start, watcher stopped under NonCancellable), and the launcher now opens AppRoot through a DotmarkApp-owned AppContainer that survives Activity recreation.**

## Performance

- **Duration:** about 15 min
- **Tasks:** 2 (Task 1 as RED then GREEN)
- **Files:** 4 created, 3 modified (production 5, tests 2)
- **Commits:** 3 (`ea5359a` RED, `f95245e` Task 1 GREEN, `186ed9e` Task 2)

## Accomplishments

- `observeWhileStarted` wraps `repeatOnLifecycle(STARTED)`: `refresh()` then `startObserving()` then `awaitCancellation()`, and `stopObserving()` runs in `finally` under `NonCancellable` (SC-03, T-04-39, T-04-40).
- `RepositoryLifecycleEffect` calls `repository.start()` once when `AppRoot` enters composition and binds `observeWhileStarted` to `LocalLifecycleOwner`, so a launch with no stored file leaves `Loading` for `NoFile`. It is the first call of `AppRoot` and uses the existing `viewModel.repository` accessor.
- `DotmarkApp` is the only caller of `AppContainer.create`; `MainActivity` lost the Android Studio template (Greeting and its preview) and now gets the `AppViewModel` through `viewModels { AppViewModel.factory(container) }` inside `DotmarkTheme { AppRoot(viewModel) }`.
- Manifest: only `android:name=".DotmarkApp"` added. `uses-permission` count 1 and `exported="true"` count 1 are unchanged (T-04-03).

## Task Commits

1. **Task 1 RED:** `ea5359a` test(04-22): five failing lifecycle tests plus a no-op skeleton so they fail on assertions
2. **Task 1 GREEN:** `f95245e` feat(04-22): RepositoryLifecycle.kt and the AppRoot call
3. **Task 2:** `186ed9e` feat(04-22): DotmarkApp, manifest name, MainActivity, MainActivitySmokeTest

## Verification

- `./gradlew :app:assembleDebug :app:testDebugUnitTest --tests '*MainActivitySmokeTest*' --tests '*LifecycleObserveTest*' --tests '*TracerEndToEndTest*' --tests '*ArchitectureGuardTest*'` passed: MainActivitySmokeTest 1/1, LifecycleObserveTest 5/5, TracerEndToEndTest 1/1, ArchitectureGuardTest 9/9, 0 failures.
- Plan-level: `./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug` exits 0 (full suite green).
- Acceptance greps: `NonCancellable` 3, `repeatOnLifecycle` 2, `RepositoryLifecycleEffect` in AppRoot 1, `android:name=".DotmarkApp"` 1, `uses-permission` 1, `exported="true"` 1, `Greeting` in MainActivity 0, `DotmarkApp` in MainActivity 1, `class DotmarkApp` 1.
- Prohibitions: every test uses a TemporaryFolder file with synthetic text or the empty Robolectric DataStore; no logging in `ui/` (ArchitectureGuardTest `noLoggingInUiOrDomain` passes).

## Deviations from Plan

### Findings (no code deviation)

**1. [Test coverage gap] The cancellation test does not discriminate the NonCancellable wrapper**
- **Found during:** Task 1, mutation check on T-04-39
- **Issue:** With `withContext(NonCancellable)` removed, `LifecycleObserveTest` still passes. `FileRepository.serialized` runs its block with `scope.async { ... }.await()`, so the stop executes in the repository's own scope even when the collecting coroutine is already cancelled; only the caller's `await` throws.
- **Impact:** The behavior the threat model cares about (the watcher is stopped after a cancelled collector) holds and is asserted by `cancellationStillStopsObserving`. `NonCancellable` stays as the plan specifies (acceptance grep requires it) and as protection if `serialized` ever changes. The test guards the outcome, not the wrapper itself.
- **Files modified:** none (mutation reverted; verified clean with `git diff`)

### Rule 3 - test-side fix during RED

The first RED run did not compile because `setMain`/`resetMain` are extensions on `Dispatchers`; fixed in the test before the RED commit. Not a plan deviation.

**Total deviations:** 0 auto-fixed. **Impact:** none.

## Authentication Gates

None.

## Known Stubs

None added. `AppRoot` still renders plain `Text` for the non-list states as the 04-01 tracer left it; later plans replace them (documented in its KDoc, not a stub of this plan's goal).

## Threat Flags

None. No new endpoint, auth path, file access pattern or schema; the manifest change is the Application class name only.

## Issues Encountered

None.

## Next Phase Readiness

- `DotmarkTheme` is called with the content lambda only; plan 04-17 passes the theme and accent settings values.
- The app builds as a debug APK. A real-device launch (coverage D4) is not run by this plan.

## Self-Check: PASSED

- Created files exist: RepositoryLifecycle.kt, DotmarkApp.kt, LifecycleObserveTest.kt, MainActivitySmokeTest.kt (verified on disk).
- Commits `ea5359a`, `f95245e`, `186ed9e` are ancestors of HEAD; `git rev-list --count 74e4c3a..HEAD` was 3 before this SUMMARY.
