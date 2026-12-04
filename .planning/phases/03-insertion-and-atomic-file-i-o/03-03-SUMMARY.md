---
phase: 03-insertion-and-atomic-file-i-o
plan: 03
subsystem: app-data
tags: [kotlin, datastore, coroutines, recents, preferences, tdd]
status: complete

requires:
  - phase: 03-insertion-and-atomic-file-i-o
    provides: "app -> :core dependency, FileOps/AtomicWriter (plan 03-02)"
provides:
  - "kotlinx-coroutines 1.11.0 and DataStore Preferences 1.3.0 in the version catalog and the app module"
  - "MAX_RECENTS = 5, recentsAfterUse, recentsAfterRemove (D-13)"
  - "PreferencesStore interface and DataStorePreferencesStore (active_file, recent_0..recent_4, create(file, scope))"
  - "InMemoryPreferencesStore test double with the same observable behavior"
affects: [03-07 repository, 03-11 permission and conflict matcher (same wave, disjoint files)]

actuals:
  tokens: 6000
  tasks: 3
  commits: 4
plan_head_before: c76ba49b1f1c3211c599e54d1ebb4f544602ef0b
plan_head_after: 5ed43e367cba0e47b1352d2a23a7f1d20d2d0fc3

tech-stack:
  added:
    - "org.jetbrains.kotlinx:kotlinx-coroutines-core 1.11.0 (+ -test, test scope)"
    - "androidx.datastore:datastore-preferences 1.3.0"
  patterns:
    - "Recents are ordered string keys recent_0..recent_4, never a set or joined string"
    - "useFile is one DataStore edit (active file and recents together); removeRecent edits the list only"
    - "Contract cases are private functions over PreferencesStore, run once per implementation"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/data/Recents.kt
    - app/src/main/java/dev/tonatiuham/dotmark/data/PreferencesStore.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/PreferencesStoreTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/RecentsTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/InMemoryPreferencesStore.kt
  modified:
    - gradle/libs.versions.toml
    - app/build.gradle.kts

key-decisions:
  - "Paths are compared as exact strings (no canonicalization): two spellings of one file are two recents"
  - "removeRecent never changes active_file; the active file is kept even when it leaves the recents"

requirements-completed: [SYNC-01]

coverage:
  - id: D1
    description: "Using a file sets the active file and puts it first in the recents, through a real DataStore on the JVM; a store on a new file starts empty"
    requirement: "SYNC-01"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/PreferencesStoreTest.kt#useFileSetsActiveAndTopRecent"
        status: pass
    human_judgment: false
  - id: D2
    description: "Recents ordering (D-13): at most 5, most recent first, no duplicates, explicit removal, exact-string paths"
    requirement: "SYNC-01"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/RecentsTest.kt"
        status: pass
    human_judgment: false
  - id: D3
    description: "DataStorePreferencesStore and InMemoryPreferencesStore satisfy the same contract: empty, sixth drops oldest, use again moves to top, removal keeps the active file, absent removal is a no-op, 20 concurrent useFile calls end with 5 distinct recents and active == recents[0]"
    requirement: "SYNC-01"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/PreferencesStoreTest.kt (dataStore* and inMemory* cases)"
        status: pass
    human_judgment: false
  - id: D4
    description: "Only the active path and recent paths are stored; no task data (prohibition, 04 section 5)"
    requirement: "SYNC-01"
    verification: []
    human_judgment: true
    rationale: "Judgment prohibition: the interface exposes only paths; reviewer confirms nothing else is ever added to preferences"
---

# Phase 3 Plan 03: Local preferences and recents Summary

**`app/data` now persists the active file and the D-13 recents (last 5, most recent first) in DataStore Preferences under `active_file` and `recent_0..recent_4`, with an in-memory twin that passes the same contract (including 20 concurrent `useFile` calls).**

## Accomplishments

- Catalog and build: `kotlinxCoroutines = 1.11.0`, `datastore = 1.3.0`, three library entries, `implementation` of coroutines-core and datastore-preferences, `testImplementation` of coroutines-test. No other dependency.
- `recentsAfterUse` / `recentsAfterRemove` / `MAX_RECENTS` as pure functions; `DataStorePreferencesStore` has no `android.*` import and is created with `create(file, scope)`.
- `useFile` is one `dataStore.edit` that sets `active_file` and rewrites the five recent keys (removing keys beyond the new size); `removeRecent` edits the list only.
- 23 new JVM tests (RecentsTest 10, PreferencesStoreTest 13), all green; `:core:test` still green.

## Task Commits

1. Task 1 (tracer): `af50ef6` feat(03-03). Tracer feedback gate: auto mode not configured and `<verify>` is automated-only, so the verify command was re-run (green) before expansion: "Tracer verified end-to-end".
2. Task 2 RED: `4a37c10` test(03-03) (recents cases).
3. Task 3 RED: `0897739` test(03-03) (store contract cases + stub), GREEN: `5ed43e3` feat(03-03) (InMemoryPreferencesStore).

## TDD Gate Compliance

The plan is `type: execute`; Tasks 2 and 3 are `tdd="true"`. `gsd_run check tdd-red-evidence` was not run (not a `type: tdd` plan).

- Task 2 RED: `RecentsTest` (10 cases) passed at RED because the tracer in Task 1 already implemented the full `Recents.kt` (the plan says "change `Recents.kt` only where a case fails"). No failing RED exists for this task; the tests lock the D-13 behavior in. No GREEN commit was needed for it.
- Task 3 RED: 6 of 13 `PreferencesStoreTest` cases failed with `kotlin.NotImplementedError` from the `InMemoryPreferencesStore` stub committed with the tests so they compile (not assertion failures; same pattern as plan 03-02). The 7 DataStore cases passed at RED, as the DataStore store was already complete from Task 1. Semantic assessment: the failing cases ran and failed only because the in-memory behavior did not exist.
- GREEN: 13 of 13 pass. No REFACTOR commit.

## Deviations from Plan

None - plan executed exactly as written. Minor note: the plan's tracer test used `backgroundScope` for the DataStore scope and it worked unchanged, including for the concurrency case (virtual-time test dispatcher plus real `Dispatchers.Default` callers).

**Total deviations:** 0.

## Threat Surface

T-03-06 (only paths stored, app-private DataStore file) and T-03-SC (pinned first-party artifacts from the catalog, nothing else added) are implemented as planned. `./gradlew` resolved both artifacts. No new security-relevant surface; no threat flags.

## Known Stubs

None.

## Issues Encountered

- Gradle prints a JDK warning from DataStore's bundled protobuf (`sun.misc.Unsafe::arrayBaseOffset`); harmless, from the library.
- `kotlin-stdlib` resolves to 2.2.20 transitively while the project compiler is 2.2.10, as the research predicted; compile and tests are green.
- Spec bookkeeping (CLAUDE.md rule 5: spec 04 status and checkboxes, the D-13 ADR and the 04 section 3.2 wording) is not in this plan's files; it belongs to the phase's spec closure plan (03-10).

## Next Phase Readiness

Ready for the next plan: `PreferencesStore` (+ `InMemoryPreferencesStore`) can be wired by the repository (03-07). One `DataStore` instance per file per process must be created once by the future `AppContainer`.

## Self-Check: PASSED

- Files: all five created files and two modified files exist; commits `af50ef6`, `4a37c10`, `0897739`, `5ed43e3` are ancestors of HEAD.
- Acceptance criteria re-run: coroutines-core catalog line 1, datastore line 1, build entries 3, `stringSetPreferencesKey` 0, RecentsTest 10 `@Test` and `failures="0" errors="0"`, PreferencesStoreTest 13 `@Test` and `failures="0" errors="0"`, `class InMemoryPreferencesStore` 1.
