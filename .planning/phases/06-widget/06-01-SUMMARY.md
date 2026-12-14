---
phase: 06-widget
plan: 01
subsystem: widget
tags: [glance, glance-appwidget, appwidget, robolectric, kotlin, compose-runtime]

# Dependency graph
requires:
  - phase: 05.1-liquid-glass-navigation
    provides: "homeBlocks / Projections.pendientes (the Pendientes block and its order), dotmarkColors.glassUnderlay, AppContainer and FileRepository"
provides:
  - "Glance 1.2.0 in the build (glance-appwidget; glance-testing and glance-appwidget-testing for unit tests)"
  - "domain/projection/WidgetTasks: WidgetSnapshot (Loading, Message, Tasks), WidgetMessage, WidgetRow, MAX_ROWS = 5, contentOf(state, showNotes)"
  - "AppContainer.ensureStarted(): starts the repository once, only while Loading (cold widget process)"
  - "widget/TasksWidget (GlanceAppWidget), widget/TasksWidgetReceiver (not exported), widget/WidgetContent (Glance-only panel + LazyColumn)"
  - "res/xml/tasks_widget_info.xml (2x2, resizable both ways, min 2x2, updatePeriodMillis 0) and strings widget_label / widget_description"
affects: [06-02, 06-03, 06-05, 06-06, 06-07, 06-08, 06-09]

# Actuals (#2632) — chars/4 over the realized diff (27,194 added chars)
actuals:
  tokens: 6800
  tasks: 1
  commits: 2
plan_head_before: 1358b7993cbe0f8178fe6d0acfb137aac351e605
plan_head_after: 29761e7dbaa9bfd829f4e2b9beaedb882ed92496

# Tech tracking
tech-stack:
  added: ["androidx.glance:glance-appwidget 1.2.0", "androidx.glance:glance-testing 1.2.0 (test)", "androidx.glance:glance-appwidget-testing 1.2.0 (test)"]
  patterns:
    - "Widget as a passive renderer of the one repository: provideGlance awaits ensureStarted, then reads state and settings with collectAsState inside provideContent (research Pattern 5)"
    - "Widget rows come from the home's own projection (homeBlocks(Projections.pendientes(...)).pending) filtered to depth 0, [ ] and not context, never a second sort"
    - "Stable non-negative LazyColumn item ids from the row key (FNV-1a 64-bit, masked), clear of Glance's reserved negative range"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/domain/projection/WidgetTasks.kt
    - app/src/main/java/dev/tonatiuham/dotmark/widget/TasksWidget.kt
    - app/src/main/java/dev/tonatiuham/dotmark/widget/TasksWidgetReceiver.kt
    - app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetContent.kt
    - app/src/main/res/xml/tasks_widget_info.xml
    - app/src/test/java/dev/tonatiuham/dotmark/domain/WidgetTasksTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetManifestTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetStartTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/widget/TasksWidgetContentTest.kt
  modified:
    - gradle/libs.versions.toml
    - app/build.gradle.kts
    - app/src/main/AndroidManifest.xml
    - app/src/main/res/values/strings.xml
    - app/src/main/java/dev/tonatiuham/dotmark/di/AppContainer.kt

key-decisions:
  - "Glance 1.2.0 resolves and compiles with AGP 9.5.3, Kotlin 2.2.10 and Compose BOM 2026.02.01; debug APK builds (research A1, build half). The release APK and the device run are Task 2, pending"
  - "ensureStarted uses its own Mutex in AppContainer and checks repository.state == Loading before start(); AppViewModel's start path is unchanged"
  - "TasksWidget keeps Glance's default SizeMode (Single) in this plan; the Responsive buckets are plan 06-05"
  - "WID-01 is not marked complete here (orchestrator rule: WID-01..03 flip only at plan 06-09)"

patterns-established:
  - "RED with signature-only stubs so the Kotlin test source set compiles and every new test fails on its assertion (05.1 precedent)"
  - "Widget declarations tested as XML from the sources (manifest, provider metadata, strings) in a plain JVM test"

requirements-completed: []  # WID-01 begun (list, size, panel); not flipped before plan 06-09 per the phase rules

coverage:
  - id: D1
    description: "Glance 1.2.0 builds with the project's AGP, Kotlin and Compose versions; debug APK assembles"
    requirement: WID-01
    verification:
      - kind: other
        ref: "./gradlew :app:testDebugUnitTest --tests 'dev.tonatiuham.dotmark.widget.*' --tests 'dev.tonatiuham.dotmark.domain.WidgetTasksTest' --tests 'dev.tonatiuham.dotmark.data.ArchitectureGuardTest' --tests 'dev.tonatiuham.dotmark.ui.MainActivitySmokeTest' :app:assembleDebug"
        status: pass
    human_judgment: false
  - id: D2
    description: "The widget rows are the first-level open [ ] tasks of the home's Pendientes block, in its order, at most 5, with the projection's keys; each state without a model gives Loading or its message kind"
    requirement: WID-01
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/domain/WidgetTasksTest.kt (7 tests)"
        status: pass
    human_judgment: false
  - id: D3
    description: "A cold process's repository is started once by ensureStarted (also concurrently), nothing changes when already Loaded, NoFile without an active file, no byte written"
    requirement: WID-01
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetStartTest.kt (5 tests)"
        status: pass
    human_judgment: false
  - id: D4
    description: "Receiver not exported with the update filter, provider metadata 2x2 resizable both ways, never below 2x2, updatePeriodMillis 0; picker copy «Pendientes» and its description"
    requirement: WID-01
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetManifestTest.kt (4 tests)"
        status: pass
    human_judgment: false
  - id: D5
    description: "The Glance content of a Loaded model shows every widget row's text and no subtask, done task or note"
    requirement: WID-01
    verification:
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/widget/TasksWidgetContentTest.kt#theContentOfALoadedModelShowsEveryWidgetRowAndNoSubtaskOrDoneTask"
        status: pass
    human_judgment: false
  - id: D6
    description: "Task 2: the widget in the launcher picker, placed and resized on both Fold displays from a cold process, in debug and release, reading the journal copy only (A1 runtime, A2, A5, A6, A16, Pitfall 9)"
    requirement: WID-01
    verification: []
    human_judgment: true
    rationale: "Pending: deferred to the orchestrator's device session with the user. The picker, the launcher's cells, Glance's session worker, the cold process and R8 on the release APK only show on the device"

# Metrics
duration: 15min
completed: 2026-12-14
status: complete
---

# Phase 6 Plan 01: Glance Spike and Widget Tracer Summary

**Glance 1.2.0 in the build and a home-screen widget that renders the journal's first-level open `[ ]` tasks (the home's Pendientes block, at most 5) through AppContainer's one repository, started once from a cold process by ensureStarted; Task 2 (the Z Fold run, debug and release) is pending, deferred to the user's device session.**

## Performance

- **Duration:** about 15 min (Task 1 only)
- **Started:** 2026-12-14T03:13:48Z
- **Completed:** 2026-12-14T03:28:00Z
- **Tasks:** 1 of 2 done; Task 2 pending (device session)
- **Files modified:** 14 (9 created, 5 modified)

## Accomplishments
- Glance 1.2.0 resolves and compiles with AGP 9.5.3, Kotlin 2.2.10 and the Compose BOM 2026.02.01; the debug APK builds with the receiver in the merged manifest (research A1, build half).
- `WidgetTasks.contentOf` reuses `homeBlocks(Projections.pendientes(model, ListOptions(showNotes)))` and keeps only depth-0, `[ ]`, non-context rows, the first 5, with the projection's own keys (D-05, ADR-258).
- `AppContainer.ensureStarted()` starts a cold process's repository once, under a Mutex, only while it is Loading; the constructor and AppViewModel's start are unchanged.
- `TasksWidget` reads the state and settings inside `provideContent` (Pattern 5); `WidgetContent` is a Glance-only full-size panel in `glassUnderlay` with the system widget corner radius and a `LazyColumn` of row texts in `textPrimary`.
- Receiver `.widget.TasksWidgetReceiver` (`exported="false"`), provider metadata at 2x2 resizable both ways with no periodic update, and the approved picker copy.

## Task Commits

1. **Task 1: The journal's first-level pending tasks show in a home-screen widget, read by a cold process** (tracer, TDD)
   - `17d86ed` test (RED: the four test classes plus Glance in the build and signature-only stubs)
   - `29761e7` feat (GREEN)
   - Tracer feedback gate (interactive, `end-of-phase`, `<verify>` automated only): verify re-run after the commit, green.
2. **Task 2: The widget is placed on the Z Fold, debug and release, with the journal copy only** - **PENDING.** Not run by this executor: deferred to the orchestrator's device session with the user (see "Task 2: pending device steps" below).

**Plan metadata:** see the docs commit after this SUMMARY.

## TDD / RED evidence
- RED run (`:app:testDebugUnitTest` on the four classes, run start 2026-12-14T03:19:38Z): 17 tests, 15 failed, all on their assertions. `gsd-tools check tdd-red-evidence` (JUnit XML) gave `RED_EVIDENCE_OK` / `target_test_failed` for `WidgetTasksTest#theRowsAreTheFirstLevelOpenTasksOfThePendientesBlockInItsOrder` ("expected the task rows, got Loading"), `WidgetStartTest#aColdRepositoryIsLoadingAndEnsureStartedLoadsTheStoredFile` ("expected Loaded, got Loading"), `WidgetManifestTest#theReceiverIsDeclaredNotExportedWithItsLabel` ("one .widget.TasksWidgetReceiver in the manifest expected:<1> but was:<0>") and `TasksWidgetContentTest#theContentOfALoadedModelShowsEveryWidgetRowAndNoSubtaskOrDoneTask` ("Expected '1' node(s) matching text == 'segunda', but found '0'").
- Semantic check: each target ran and failed on the planned assertion, not on setup. The first content-test run failed with "No nodes found" (the stub emitted nothing); the stub was changed to an empty Glance `Column` before the RED commit so it fails on the text assertion instead.
- The two tests that passed on the stubs are guards by design: `loadingGivesTheLoadingSnapshot` and `onARepositoryTheAppAlreadyLoadedItChangesNothing`.
- GREEN: all 17 pass; no refactor commit.

## Test count (the gate)
- `bash gate.sh 06-01`: `GRADLE_EXIT=0`, **tests 2425, failures 0, errors 0** (baseline 2408 + 17 new: WidgetTasksTest 7, WidgetStartTest 5, WidgetManifestTest 4, TasksWidgetContentTest 1). Drift checks: verify-schema-drift, verify-codebase-drift and ui-safety-gate all `"block": false`.
- No existing test edited.

## Acceptance criteria (Task 1)
| Criterion | Result |
|---|---|
| `grep -c 'glance = "1.2.0"' gradle/libs.versions.toml` == 1 | PASS (1) |
| `grep -c 'implementation(libs.androidx.glance.appwidget)' app/build.gradle.kts` == 1 | PASS (1) |
| `grep -c 'TasksWidgetReceiver' app/src/main/AndroidManifest.xml` == 1 | PASS (1) |
| `grep -c 'android:exported="false"' app/src/main/AndroidManifest.xml` == 1 | PASS (1) |
| `grep -c 'updatePeriodMillis="0"' app/src/main/res/xml/tasks_widget_info.xml` == 1 | PASS (1) |
| `grep -c 'suspend fun ensureStarted' .../di/AppContainer.kt` == 1 | PASS (1) |
| `grep -c 'homeBlocks(' .../domain/projection/WidgetTasks.kt` >= 1 | PASS (1) |
| `grep -c 'FileRepository(' .../widget/TasksWidget.kt` == 0 | PASS (0); guard mutation checked: a `"FileRepository("` probe in TasksWidget.kt made `ArchitectureGuardTest.repositoryBuiltOnlyInContainer` fail, then the probe was removed |
| The verify command exits 0 | PASS |

## Files Created/Modified
- `gradle/libs.versions.toml`, `app/build.gradle.kts` - Glance 1.2.0 version and three aliases; `glance-appwidget` as implementation, the two testing artifacts as testImplementation. Nothing else (no WorkManager pin, release optimization block unchanged).
- `domain/projection/WidgetTasks.kt` - the pure widget projection and its snapshot types.
- `di/AppContainer.kt` - `ensureStarted()` under its own Mutex.
- `widget/TasksWidget.kt`, `widget/TasksWidgetReceiver.kt`, `widget/WidgetContent.kt` - the GlanceAppWidget, its receiver, the Glance content.
- `res/xml/tasks_widget_info.xml`, `res/values/strings.xml`, `AndroidManifest.xml` - provider metadata, picker copy, receiver declaration.
- Four test classes under `app/src/test/.../widget/` and `.../domain/WidgetTasksTest.kt`.

## Decisions Made
- `TasksWidget` keeps Glance's default `SizeMode` in this plan; the plan names no size mode, and the Compact/Regular buckets belong to plan 06-05.
- `settings()` is wrapped in `remember` inside the composition so each recomposition does not open a new DataStore collection.
- Row item ids are a 64-bit FNV-1a hash of the row key, masked non-negative (Glance reserves the range below `ReservedItemIdRangeEnd` = -2^62).
- `requirements-completed` is left empty: WID-01..03 are flipped only by plan 06-09 (phase rules).

## Deviations from Plan

None in the code: Task 1 was executed as written. Task 2 was not executed by design (the orchestrator runs all device work in one later session with the user), so the plan's device report, the release build verify and the A2 answer are still open.

## Known Stubs
Intentional, each owned by a later plan of this phase:
- `WidgetTasks.kt`: `overflow = 0` always; the real "+N más" count is plan 06-02.
- `WidgetContent.kt`: the `Loading` and `Message` snapshots render the empty panel only (no text, no "+"); the empty, loading and message states, the circle, tags, counter, "+" and sizes are plan 06-05; clicks are plans 06-03 and 06-07.
- No `WidgetRefresher` yet: a live session follows `repository.state`, but nothing pushes an update after a write in another session; refresh triggers are plan 06-06.

## Task 2: pending device steps (for the orchestrator's device session)
Not run here. Safety (T-06-03): never rotate, fold or unlock by adb; never uninstall; install only with `adb install -r`; only the journal copy `/storage/emulated/0/Documents/bullet-journal.md` may be active, checked read-only first; never the live journal.
1. Precondition: `/home/tona/Android/Sdk/platform-tools/adb devices` lists exactly one device in state `device` (the Z Fold, unlocked by the user, USB debugging authorized); the user is present; `/home/tona/.config/claude/jobs/89ef0cbb/tmp/no-package-scope.init.gradle` exists (it does, checked read-only).
2. Build and install debug: `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :app:assembleDebug`, then `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
3. Active-file check (read-only; stop everything on any other value): `adb exec-out run-as dev.tonatiuham.dotmark cat files/datastore/dotmark.preferences_pb | strings -n 3 | grep -A1 -m1 '^active_file' | tail -1` must print exactly `/storage/emulated/0/Documents/bullet-journal.md`.
4. Record `adb shell stat -c '%s %Y' /storage/emulated/0/Documents/bullet-journal.md`.
5. User checks on debug (answers verbatim into this SUMMARY):
   a. Outer display: long-press home, Widgets, find dotmark. Expected: one widget «Pendientes», description «Marca tus pendientes y crea tareas desde la pantalla de inicio.» (A6).
   b. Swipe dotmark away from Recents first. Place it at default size on the outer display; unfold and place a second on the inner display. Expected: rounded panel in the app's panel colour, the copy's first-level open tasks in the Pendientes order, at most 5, scrolls when they do not fit; no crash dialog, no blank widget (A1, A2).
   c. Resize each: wider, taller, 3x3, and try below 2x2. Expected: resizes both ways, never below 2x2, content readable (A5, A16).
6. Release: `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew -I /home/tona/.config/claude/jobs/89ef0cbb/tmp/no-package-scope.init.gradle :app:assembleRelease -Pandroid.injected.signing.store.file=$HOME/.android/debug.keystore -Pandroid.injected.signing.store.password=android -Pandroid.injected.signing.key.alias=androiddebugkey -Pandroid.injected.signing.key.password=android`, then `adb install -r app/build/outputs/apk/release/app-release.apk`.
   d. User check on release: look at both widgets and resize one. Expected: same as debug, no crash (Pitfall 9).
7. `adb shell dumpsys appwidget`: copy only the lines of provider `dev.tonatiuham.dotmark/.widget.TasksWidgetReceiver` (sizes and cells per display, A5, A16). `adb logcat -d -b crash` and the `WM-` tags since the install: tags and exception class names only, never message text.
8. A2: if the widget stays blank or WorkManager reports session-worker failures, pinning `androidx.work:work-runtime-ktx` 2.11.2 is a dependency choice for the user; do not apply it unasked.
9. Finish: `adb install -r app/build/outputs/apk/debug/app-debug.apk`; read the copy's size and mtime again (must equal step 4); leave the widget on the home screen for plan 06-08; `git diff --quiet HEAD -- app gradle` must exit 0.

## Issues Encountered
- First RED compile failed on a misplaced parenthesis in `WidgetTasksTest` (test-only typo), fixed before the RED run.

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- Ready for plan 06-02 (pure content: overflow, tags, subtask count, tap reference), which builds on `WidgetTasks`/`WidgetSnapshot`.
- Open until the device session: Glance at run time on the Fold (A1 runtime half), A2 (WorkManager), A5/A16 (cells), A6 (picker with `exported="false"`), and R8 on the release APK (Pitfall 9).

---
*Phase: 06-widget*
*Completed: 2026-12-14 (Task 1; Task 2 pending)*

## Self-Check: PASSED
- All 9 created files exist on disk; commits `17d86ed` and `29761e7` are ancestors of HEAD; `git rev-list --count 1358b79..HEAD` = 2.
