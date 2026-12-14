---
phase: 06-widget
plan: 06
subsystem: widget
tags: [glance, updateAll, kotlin-flow, distinctUntilChanged, robolectric, architecture-guard]

# Dependency graph
requires:
  - phase: 06-widget
    provides: "06-01: TasksWidget, AppContainer.ensureStarted; 06-02: WidgetTasks.contentOf with rows, tags, counters, overflow and WidgetTaskRef; 06-04: the app side of widget requests"
provides:
  - "widget/WidgetRefresher.kt: fun interface WidgetUpdater { suspend fun refresh() }, WidgetUpdater.refreshOrSkip(), class WidgetRefresher(state, settings, updater).start(scope): Job"
  - "AppContainer: fifth constructor parameter widgetUpdater (default no-op); create() uses TasksWidget().updateAll(app) and starts the refresher in the container scope"
  - "AppViewModel.refreshWidget(), called by AppRoot's ON_RESUME effect after refreshPermission"
  - "ArchitectureGuardTest: widget/ in the no-logging check (with a found-sources assertion) and a new widgetUsesNoComposeUiComponents check"
affects: [06-07, 06-08, 06-09]

# Actuals (#2632): chars/4 over the realized diff (16,940 added chars)
actuals:
  tokens: 4235
  tasks: 2
  commits: 4
plan_head_before: 9e5d1979367ed70c9047a82ea9e62d7fd27ca098
plan_head_after: fdd9127073656c80d69b7a16840c6e151550775a

# Tech tracking
tech-stack:
  added: []
  patterns:
    - "Testing a flow collector for 'no update' without waiting: run it on a StandardTestDispatcher over a TestCoroutineScheduler the test owns; a StateFlow set on another thread enqueues the collector at once, so advanceUntilIdle() after the write returns has seen it"
    - "A side effect that must never crash the app or stop a collector: refreshOrSkip() drops exceptions but rethrows CancellationException"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetRefresher.kt
    - app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetRefresherTest.kt
  modified:
    - app/src/main/java/dev/tonatiuham/dotmark/di/AppContainer.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt
    - app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt
    - app/src/test/java/dev/tonatiuham/dotmark/data/ArchitectureGuardTest.kt

key-decisions:
  - "ADR-062 reading (research A14), for the closeout ADR in 06-09: an in-process collector on repository.state and the settings counts as 'refresh after writes', not as a background watcher. It adds no service, alarm, periodic work or updatePeriodMillis, and does nothing once the process is gone"
  - "The refresher distinguishes on (WidgetTasks.contentOf(state, showNotes), themeMode, accent, showNotes). A write that changes nothing the widget shows pushes nothing, and neither does any other setting"
  - "A failed widget update is dropped, both in the refresher and on resume: the next change or the next resume pushes again. An uncaught exception there would end the collector or crash the app on every resume"
  - "WID-03 is not marked complete (phase rule: WID-01..03 flip only at plan 06-09)"

patterns-established:
  - "Every widget push goes through WidgetUpdater; tests count pushes with a fake, and production uses TasksWidget().updateAll(app) only in AppContainer.create"

requirements-completed: []  # WID-03 delivered in tests here; flipped only by plan 06-09 per the phase rules

coverage:
  - id: D1
    description: "Once started, the refresher pushes one update. Ticking a first-level task pushes one more, and editing a note of a past day pushes none"
    requirement: WID-03
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetRefresherTest.kt#onceStartedItPushesOneUpdate, tickingAFirstLevelTaskPushesOneUpdate, editingANoteOfAPastDayPushesNothing"
        status: pass
    human_judgment: false
  - id: D2
    description: "Each of these pushes one update: an external rewrite picked up through the watcher while the app observes, switching the active file, and losing the access (NoPermission)"
    requirement: WID-03
    verification:
      - kind: integration
        ref: "WidgetRefresherTest#anExternalChangeTheOpenAppPicksUpPushesOneUpdate, switchingTheActiveFilePushesOneUpdate, losingTheAccessPushesOneUpdate"
        status: pass
    human_judgment: false
  - id: D3
    description: "Theme, accent and showNotes push one update each; leftHanded and recentDoneCount push none"
    requirement: WID-03
    verification:
      - kind: unit
        ref: "WidgetRefresherTest#theThemeTheAccentAndShowNotesPushOneUpdateEach, leftHandedAndTheRecentDoneCountPushNothing"
        status: pass
    human_judgment: false
  - id: D4
    description: "An update that throws does not stop later ones. Cancelling the scope ends the collector, and the refresher never writes the file"
    requirement: WID-03
    verification:
      - kind: unit
        ref: "WidgetRefresherTest#anUpdateThatFailsDoesNotStopTheNextOnes, cancellingTheScopeStopsTheCollector"
        status: pass
    human_judgment: false
  - id: D5
    description: "AppRoot in a resumed activity refreshes the widget once, and viewModel.refreshWidget() refreshes it again with nothing changed (spec 04 §3.7, §7)"
    requirement: WID-03
    verification:
      - kind: automated_ui
        ref: "WidgetRefresherTest#theAppOpenedRefreshesTheWidgetAndEachRefreshWidgetRefreshesItAgain"
        status: pass
    human_judgment: false
  - id: D6
    description: "widget/ is scanned by the no-logging guard and found; widget/ imports no androidx.compose.foundation/material3/material (both checks catch a planted violation)"
    verification:
      - kind: unit
        ref: "app/src/test/java/dev/tonatiuham/dotmark/data/ArchitectureGuardTest.kt#noLoggingInUiOrDomain, widgetUsesNoComposeUiComponents"
        status: pass
    human_judgment: false
  - id: D7
    description: "On the Z Fold, the real launcher widget follows a write, an external Syncthing change with the app open, a file switch, a theme change and a return to the app, and shows the last state with the app closed"
    requirement: WID-03
    verification: []
    human_judgment: true
    rationale: "updateAll reaching a real AppWidgetHost exists only on the device; plan 06-08"

# Metrics
duration: 11min
completed: 2026-12-14
status: complete
---

# Phase 6 Plan 06: Widget Refresh Summary

**One in-process `WidgetRefresher`, started by `AppContainer.create`, follows `repository.state` and the settings. It calls `TasksWidget().updateAll(app)` once for each distinct value of (widget content, theme, accent, "mostrar notas"). So every write, every external reload with the app open, every file switch and every access change reaches the widget. A write the widget does not show pushes nothing. Every resume of the app pushes one more update through `AppViewModel.refreshWidget()`. There is no service, alarm or periodic work (ADR-062).**

## Performance

- **Duration:** about 11 min
- **Started:** 2026-12-14T05:10:57Z
- **Completed:** 2026-12-14T05:22Z
- **Tasks:** 2 of 2
- **Files modified:** 6 (2 created, 4 modified), plus deferred-items.md

## Accomplishments
- `WidgetRefresher.start(scope)` combines:
  - `WidgetTasks.contentOf(state, showNotes)`;
  - the settings' `Display(themeMode, accent, showNotes)`, with its own `distinctUntilChanged`.

  It applies `distinctUntilChanged` to the pair and calls `updater.refreshOrSkip()` for each value. It never calls `start` or `refresh` on the repository, so a render cannot loop back into it (Pitfall 8).
- `AppContainer(..., widgetUpdater: WidgetUpdater = WidgetUpdater {})`. Every existing test compiles unchanged. In `create()`, the updater is `TasksWidget().updateAll(app)` and the refresher runs in the container scope (`SupervisorJob + Dispatchers.IO`).
- `AppViewModel.refreshWidget()` launches `container.widgetUpdater.refreshOrSkip()` in `viewModelScope`. AppRoot's `ON_RESUME` effect calls it after `refreshPermission()`. This is the widget half of spec 04 §3.7 "Al abrir o volver a la app". The re-read half already ran through the repository lifecycle.
- `ArchitectureGuardTest`:
  - The no-logging check now covers `dev/tonatiuham/dotmark/widget/` and asserts that widget sources were found (T-06-14, V7).
  - The new `widgetUsesNoComposeUiComponents` check covers Pitfall 1.
  - No existing table or allowance changed.

## Task Commits

1. **Task 1: Writes, external changes, file switches and settings push one widget update each** (TDD)
   - `9bd65be` test (RED: 10 cases, signature-only `WidgetRefresher` stub)
   - `1edc4f0` feat (GREEN: refresher and container wiring)
2. **Task 2: Opening or returning to the app refreshes the widget, and widget/ keeps the guard rules** (TDD)
   - `ad88dfe` test (RED: the resume case, the class under Robolectric, the two guard changes, signature-only `refreshWidget` stub)
   - `fdd9127` feat (GREEN: `refreshWidget`, the ON_RESUME call, `refreshOrSkip`)

**Plan metadata:** see the docs commit after this SUMMARY.

## TDD / RED evidence
- **Task 1 RED** (run start 2026-12-14T05:11Z, `--tests WidgetRefresherTest`): 10 tests ran and 8 failed, all on assertions. The two "pushes nothing" cases passed against the stub, as expected. `gsd-tools check tdd-red-evidence` (JUnit XML) gave `RED_EVIDENCE_OK` / `target_test_failed` for:
  - `tickingAFirstLevelTaskPushesOneUpdate` ("expected:<1> but was:<0>");
  - `anExternalChangeTheOpenAppPicksUpPushesOneUpdate` ("expected:<1> but was:<0>");
  - `theThemeTheAccentAndShowNotesPushOneUpdateEach` ("theme expected:<1> but was:<0>").

  The other failures were the start, file-switch, access, failing-update and cancel cases, each on its planned assertion.

  Semantic check: each target ran and failed because the stub's collector does nothing. None failed on setup.
- **Task 2 RED** (`--tests WidgetRefresherTest --tests ArchitectureGuardTest`): 23 tests ran and 1 failed. The target `theAppOpenedRefreshesTheWidgetAndEachRefreshWidgetRefreshesItAgain` failed with "the activity resumed expected:<1> but was:<0>" (`RED_EVIDENCE_OK`). Task 1's 10 cases passed under the Robolectric runner, and the guards passed, as they should on clean sources.
- **Guard mutation check** (not committed): with an `import androidx.compose.foundation.layout.Box` and a `println(` planted in `widget/WidgetSizes.kt`:
  - `widgetUsesNoComposeUiComponents` failed on the import;
  - `noLoggingInUiOrDomain` failed on `println(`.

  The file was then restored with `git checkout -- <file>`.
- **GREEN:** every target passes. There is no refactor commit.

## Test count (the gate)
- `bash gate.sh 06-06`: `GRADLE_EXIT=1`, **tests 2515, failures 1, errors 0**. That is the baseline 2503 plus 12 new: 11 in WidgetRefresherTest and 1 in ArchitectureGuardTest.
- The only failure was `MorphMatrixTest#recreatedAsItOpensItIsOpen[12 the time of a notification, two panes]` ("it is always there"). This is the known flaky paused-clock morph case in deferred-items.md. `MorphMatrixTest` alone, rerun once with no change, gave **340 tests, 0 failures**. The recurrence is noted in deferred-items.md.
- Drift checks: verify-schema-drift, verify-codebase-drift and ui-safety-gate are all `"block": false`.

## Acceptance criteria
| Criterion | Result |
|---|---|
| `grep -c 'fun interface WidgetUpdater' WidgetRefresher.kt` == 1 | PASS (1) |
| `grep -c 'WidgetRefresher(' AppContainer.kt` == 1 | PASS (1) |
| Task 1 verify (WidgetRefresherTest, MainActivitySmokeTest, TracerEndToEndTest, ArchitectureGuardTest) exits 0 | PASS (10 + 1 + 1 + 11) |
| `grep -c 'refreshWidget()' AppRoot.kt` >= 1 | PASS (1) |
| `grep -c 'fun refreshWidget' AppViewModel.kt` == 1 | PASS (1) |
| `grep -c 'dotmark/widget/' ArchitectureGuardTest.kt` >= 1 | PASS (1) |
| Task 2 verify (WidgetRefresherTest, ArchitectureGuardTest, MainActivitySmokeTest, ProcessDeathTest) exits 0 | PASS (11 + 12 + 1 + 10) |

## Files Created/Modified
- `widget/WidgetRefresher.kt`: `WidgetUpdater`, `refreshOrSkip`, `WidgetRefresher`.
- `di/AppContainer.kt`: the `widgetUpdater` parameter, and the refresher started in `create()`.
- `ui/AppViewModel.kt`: `refreshWidget()`.
- `ui/AppRoot.kt`: the ON_RESUME call and its KDoc line.
- `test/.../widget/WidgetRefresherTest.kt`: 11 cases. Task 1 uses a real `FileRepository` over a temp journal; Task 2 uses Robolectric with `AppRoot`.
- `test/.../data/ArchitectureGuardTest.kt`: widget/ in the no-logging check, and the import check.

## Decisions Made
- **ADR-062 reading (A14), for the closeout ADR in 06-09.** The refresher is a reaction inside the running process to state changes that already happen, so it counts as "se actualiza tras cualquier escritura … y ante cambios externos detectados con la app abierta". It is not a background watcher: no service, no alarm, no `updatePeriodMillis`, no WorkManager periodic work, and nothing once the process ends.
- **What counts as a change the widget shows:** the `WidgetSnapshot` value (rows with keys, text, tags, counters and tap references, the overflow, or the message kind), plus theme, accent and showNotes. A change of the row's `WidgetTaskRef` (for example its line index after an insertion above) does push, so the widget's tap references stay current.
- **The initial push:** a refresher started on a loaded repository pushes once, which the plan's behaviour asks for. On a cold widget process, `Loading` then `Loaded` push twice. That is bounded by `distinctUntilChanged` (research cold-start note).
- **Failures are dropped** by `refreshOrSkip`, which is shared by the refresher and the resume path. A throw in the refresher would end the collector for the life of the process. A throw in `viewModelScope` would crash the app on every resume. CancellationException still propagates.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 2 - Missing error handling] A failing widget update on resume could crash the app**
- **Found during:** Task 2.
- **Issue:** The plan has `refreshWidget` launch `container.widgetUpdater.refresh()` in `viewModelScope`. An exception from `updateAll` there would be uncaught on the main thread on every resume. The plan already asks the refresher to survive one failed refresh.
- **Fix:** The refresher's try/catch became `WidgetUpdater.refreshOrSkip()`, which both the refresher and `refreshWidget` call. Exceptions are dropped and cancellation is rethrown.
- **Files modified:** `widget/WidgetRefresher.kt`, `ui/AppViewModel.kt`
- **Verification:** `anUpdateThatFailsDoesNotStopTheNextOnes`, and the resume test.
- **Committed in:** `fdd9127`

### Test-side choices
- The plan puts the resume case in `WidgetRefresherTest`, so the whole class now runs under Robolectric, with a compose rule and the same `@Config` as `WidgetRequestUiTest`. The Task 1 cases do not use the rule, and they pass unchanged under it.

---

**Total deviations:** 1 auto-fixed (missing error handling).
**Impact on plan:** No behaviour beyond the plan, and no scope creep.

## Known Stubs
None.

## Issues Encountered
- The flaky morph case in the full gate, described above. It passed on its rerun and has no link to this plan's code.

## Threat model
- **T-06-14:** the no-logging guard covers widget/, asserts that widget sources were found, and was proven to catch a planted `println(`.
- **T-06-15:** `distinctUntilChanged` on the pure widget content and the display settings. The refresher never starts or refreshes the repository. The tests count zero pushes for a note edit and for left-handed and recent-done changes.
- **T-06-SC:** no dependency added.

## User Setup Required
None - no external service configuration required.

## Next Phase Readiness
- **Plan 06-07** (the tick from the widget): its write goes through `repository.state`, so the refresher pushes the update with no extra call.
- **Plan 06-08** (device): check on the Fold that the widget follows writes, external changes with the app open, file switches, theme changes and returns to the app, and that it shows the last state with the app closed.
- **Plan 06-09** (closeout): record the A14 reading of ADR-062, flip WID-03, and tick spec 04 §7 "Al abrir o volver a la app, se recarga y se actualiza el widget" and spec testing §4.6 if the device check passes.

---
*Phase: 06-widget*
*Completed: 2026-12-14*

## Self-Check: PASSED
- Both created files exist on disk; commits 9bd65be, 1edc4f0, ad88dfe and fdd9127 are ancestors of HEAD; `git rev-list --count 9e5d197..HEAD` = 4 before this SUMMARY.
