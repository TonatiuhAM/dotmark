---
phase: 04-outer-screen-app
plan: 01
subsystem: ui
tags: [compose, viewmodel, robolectric, di, projection, lifecycle]
status: complete

requires:
  - phase: 03-file-repository
    provides: FileRepository (write pipeline, state flow), PreferencesStore, PermissionChecker, test helpers
provides:
  - Build and test infrastructure for every Phase 4 dependency (lifecycle 2.9.4, haze 1.7.2, robolectric 4.18.1, Compose UI test, sdk=36)
  - AppContainer as the single wiring point (ARCH-02)
  - TaskUseCases.toggleDone over FileRepository.write
  - Projections.pendientes (tracer rule set) and the EntryRow/ProjectedList model
  - AppViewModel and AppRoot rendering every RepositoryState
  - TracerEndToEndTest, a tap on the circle writes one byte of one line of a temp file
  - Four new architecture guards (nine in total)
affects: [04-02, 04-03, 04-05, 04-06, 04-12, 04-18, 04-22]

actuals:
  tokens: 6000
  tasks: 2
  commits: 2
plan_head_before: d978544a4c9f001bc8e390d5cfbf9b921a0000a2
plan_head_after: fc18ebb33cbb437807f7e6a923f0d85c96d816be

tech-stack:
  added: [androidx.lifecycle viewmodel-compose and runtime-compose 2.9.4, dev.chrisbanes.haze 1.7.2, org.robolectric 4.18.1, compose ui-test-junit4 (unit tests)]
  patterns:
    - "Single DI wiring point: only di/AppContainer.kt builds a FileRepository"
    - "Projection computed off the main thread: StateFlow map over repository.state, flowOn(Default), stateIn(Eagerly)"
    - "Rows carry the model they were projected from; the use case builds the core Action from that model and the row index"
    - "Row key = epochDay|depth|rawText|occurrence, never the bare line index"
    - "Compose tests: RobolectricTestRunner, @Config(sdk = [36]), createComposeRule, temp file in TemporaryFolder"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/di/AppContainer.kt
    - app/src/main/java/dev/tonatiuham/dotmark/domain/Clock.kt
    - app/src/main/java/dev/tonatiuham/dotmark/domain/UseCaseResult.kt
    - app/src/main/java/dev/tonatiuham/dotmark/domain/TaskUseCases.kt
    - app/src/main/java/dev/tonatiuham/dotmark/domain/projection/EntryRow.kt
    - app/src/main/java/dev/tonatiuham/dotmark/domain/projection/Projections.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt
    - app/src/test/resources/robolectric.properties
    - app/src/test/java/dev/tonatiuham/dotmark/domain/TestModels.kt
    - app/src/test/java/dev/tonatiuham/dotmark/ui/TracerEndToEndTest.kt
  modified:
    - gradle/libs.versions.toml
    - app/build.gradle.kts
    - app/src/test/java/dev/tonatiuham/dotmark/data/ArchitectureGuardTest.kt

key-decisions:
  - "The lifecycleRuntimeKtx version key was removed and lifecycle-runtime-ktx repointed to the shared lifecycle = 2.9.4 key, so all lifecycle artifacts move together"
  - "Haze stays on 1.7.2 because 2.x needs Kotlin 2.4"
  - "WriteOutcome maps exhaustively (no else) to UseCaseResult: Written and NoChange to Done, Discarded to Warn, Rejected/NotWritable/Failed to RolledBack(variant name)"

patterns-established:
  - "Pure domain layer guarded by ArchitectureGuardTest (no android or androidx imports)"
  - "UI copy taken verbatim from the UI-SPEC Copywriting Contract"

requirements-completed: [ARCH-02, ACT-01, VIEW-01]

coverage:
  - id: D1
    description: "Tapping the circle of a pending task writes [x] through FileRepository.write and changes exactly one character of one line of the file"
    requirement: "ACT-01"
    verification:
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/TracerEndToEndTest.kt#tappingTheCircleWritesOneStateCharacter"
        status: pass
    human_judgment: false
  - id: D2
    description: "Repository, preferences, permission, clock and use cases are wired in AppContainer and the ViewModel reaches them only through it"
    requirement: "ARCH-02"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/ArchitectureGuardTest.kt#repositoryBuiltOnlyInContainer"
        status: pass
    human_judgment: false
  - id: D3
    description: "Pendientes projection lists every [ ] and UNKNOWN task, newest original date first and file order within a day, recomputed off the main thread from each Loaded model"
    requirement: "VIEW-01"
    verification:
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/ui/TracerEndToEndTest.kt#tappingTheCircleWritesOneStateCharacter"
        status: pass
    human_judgment: true
    rationale: "The tracer exercises one day with two rows; the multi-day ordering and the stale-projection ordering are not asserted by a dedicated test (plan 04-06 extends the projection and its tests)"
  - id: D4
    description: "domain/ is pure, and ui/ plus domain/ use no separate-window APIs and no logging"
    requirement: "ARCH-02"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/ArchitectureGuardTest.kt#domainIsPure"
        status: pass
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/ArchitectureGuardTest.kt#noSeparateWindowsInUi"
        status: pass
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/ArchitectureGuardTest.kt#noLoggingInUiOrDomain"
        status: pass
    human_judgment: false

duration: 8 min
completed: 2026-12-05
---

# Phase 4 Plan 01: Tracer bullet from circle tap to file bytes Summary

**One real path from a tap on a task circle through Compose, a ViewModel, a domain use case and FileRepository to the bytes of a temp file, plus the Gradle and Robolectric infrastructure all Phase 4 plans build on.**

## Performance

- **Duration:** 8 min
- **Started:** 2026-12-05T17:07Z (approximate, taken from the phase start in STATE.md)
- **Completed:** 2026-12-05T17:13Z
- **Tasks:** 2
- **Files:** 14 (11 created, 3 modified)

## Accomplishments

- Debug build resolves every Phase 4 dependency (lifecycle 2.9.4, Haze 1.7.2, Robolectric 4.18.1, Compose UI test) and Robolectric runs at SDK 36.
- `AppContainer` is the only place a `FileRepository` is built; `AppViewModel` reaches the repository and use cases only through it.
- `TaskUseCases.toggleDone` builds `Actions.tapCircle` from the model the row was projected from and the row index, so a stale tap is retargeted or discarded by the anchored pipeline.
- `Projections.pendientes` returns `ProjectedList(model, rows)` with stable row keys; `AppViewModel.pendientes` computes it off the main thread from each `Loaded` model.
- `AppRoot` renders every `RepositoryState` with an exhaustive `when` (no `else`) using UI-SPEC copy verbatim.
- `TracerEndToEndTest`: a tap on the first circle changes exactly one line of the file, and only the state character (space to `x`); row "a" leaves the list and "b" stays.
- `ArchitectureGuardTest` now has nine tests (domain purity, single repository construction, no separate windows in ui/, no logging in ui/ or domain/).

## Task Commits

1. **Task 1: tracer, tap the circle in Pendientes to the file bytes** - `97bac84` (feat)
2. **Task 2: architecture guards for the new layers** - `fc18ebb` (test)

## Verification

- `./gradlew :app:assembleDebug :app:testDebugUnitTest --tests '*TracerEndToEndTest*'`: BUILD SUCCESSFUL, 1 test, 0 failures.
- `./gradlew :app:assembleDebug :app:testDebugUnitTest --tests '*ArchitectureGuardTest*'`: BUILD SUCCESSFUL, 9 tests, 0 failures.
- `./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug`: BUILD SUCCESSFUL; app suite 132 tests, 0 failures (baseline 127 plus 5 new).
- Task 1 acceptance greps all returned the expected counts (`val repository` matches twice in AppViewModel, EXPECT>=1).
- Tracer gate: the tracer `<verify>` is automated-only, so it was re-run end to end after the commit (it passed as part of the full-suite run) and expansion continued.

## Deviations from Plan

None - plan executed exactly as written. One note on a name, not a behavior change: the plan text names `LineKind.Entry.Task`, but in the tree `Task` is declared directly under `LineKind` (`LineKind.Task`, which implements `Entry`), so the projection matches on `LineKind.Task`.

## Authentication Gates

None.

## Known Stubs

None. `Projections.pendientes` is intentionally the tracer rule set (state PENDING or UNKNOWN with an original date); plan 04-06 extends it with the full spec 05 rules after the 04-02 checkpoint. `onCircleTap` does not push to an undo stack yet by plan design (plan 04-05).

## Threat Flags

None. No new network endpoint, auth path or file access outside the plan's threat model; the only file write remains `FileRepository.write`.

## Issues Encountered

None.

## Next Phase Readiness

Ready for 04-02 (paused at its user checkpoint) and the remaining Phase 4 plans. Plan 04-22 adds `DotmarkApp`, the manifest entry and the observe-while-started binding on top of `AppContainer.create(app)` and `AppViewModel.repository`.

## Self-Check: PASSED

All 11 created files exist, commits `97bac84` and `fc18ebb` are in the branch history, and the full suite is green.
