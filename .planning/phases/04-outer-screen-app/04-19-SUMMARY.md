---
phase: 04-outer-screen-app
plan: 19
subsystem: testing
tags: [instrumented-tests, compose-ui-test, espresso, device, z-fold, shared-storage, file-path-resolver]

requires:
  - phase: 04-outer-screen-app
    provides: "AppContainer/AppViewModel/AppRoot (04-01..04-18), FilePathResolver (04-07), FileRepository atomic rename and observer (Phase 3), actions and undo (04-13, 04-14), conflict banner (04-12), first-use and state screens (04-18)"
provides:
  - "OuterScreenInstrumentedTest: 5 device tests of the real app over shared storage (render, circle tap, swipe migrate, Deshacer, external write reload)"
  - "PickerPathInstrumentedTest: 3 device tests proving the external-storage document id resolves to a path FileRepository renames in (assumption A5)"
  - "InstrumentedFiles.preferences(scope) and repository(..., prefs) so a test shares one PreferencesStore between FileRepository and AppContainer"
  - "espresso-core 3.7.0 (test-only) so Compose UI device tests initialize on Android 17"
affects: [04-21, 04-22, end-of-phase UAT, phase 8 verification]

actuals:
  tokens: 4200
  tasks: 2
  commits: 3
plan_head_before: 3dd9a7a5f1976ea7ec4620869f02beecdb6eb92b
plan_head_after: 0c048631f757b3d40ff9de1c1f6e8e85913ede3f

tech-stack:
  added: []
  patterns:
    - "Device tests run in a fresh dotmark-instrumented-UUID directory (InstrumentedFiles.newDir) and delete it in @After (T-03-26 rule)"
    - "am instrument exits 0 on failure, so the pass gate is the final OK (N tests) line, grepped from captured output"

key-files:
  created:
    - app/src/androidTest/java/dev/tonatiuham/dotmark/ui/OuterScreenInstrumentedTest.kt
    - app/src/androidTest/java/dev/tonatiuham/dotmark/ui/PickerPathInstrumentedTest.kt
  modified:
    - app/src/androidTest/java/dev/tonatiuham/dotmark/data/InstrumentedFiles.kt
    - gradle/libs.versions.toml

key-decisions:
  - "Bumped espresso-core 3.5.1 to 3.7.0 (same artifact, test-only) because 3.5.1 cannot initialize on the Z Fold's Android 17 (API 37)"

patterns-established:
  - "Compose device tests need espresso-core 3.6+ on API 34+ devices; 3.5.x fails in InputManagerEventInjectionStrategy before any app code runs"

requirements-completed: [LAY-02, LAY-03, ACT-02, ACT-05, SC-03, SET-02]

coverage:
  - id: D1
    description: "On the Z Fold the app renders Pendientes from a file in shared storage and a circle tap writes [x] through the atomic rename leaving no temp file"
    requirement: ACT-01
    verification:
      - kind: automated_ui
        ref: "OuterScreenInstrumentedTest#theThreeTasksRenderOnPendientes, #circleTapCompletesOnlyThatLineThroughTheAtomicRename (OK (5 tests), device SM-F971B)"
        status: pass
    human_judgment: false
  - id: D2
    description: "A right swipe past half migrates the task and writes the copy under tomorrow; Deshacer restores the exact bytes from before"
    requirement: ACT-02
    verification:
      - kind: automated_ui
        ref: "OuterScreenInstrumentedTest#rightSwipePastHalfMigratesTheSecondTaskUnderTomorrow, #deshacerRestoresTheBytesFromBeforeTheMigration"
        status: pass
    human_judgment: false
  - id: D3
    description: "A write to the open file by another writer appears in the list within 5 seconds without restarting the app"
    requirement: SC-03
    verification:
      - kind: automated_ui
        ref: "OuterScreenInstrumentedTest#aWriteByAnotherWriterAppearsWithoutRestartingTheApp"
        status: pass
    human_judgment: false
  - id: D4
    description: "An external-storage provider document id for a file in shared storage resolves through FilePathResolver to a path FileRepository opens and renames in; .txt gives NotMarkdown and a Drive authority gives NotLocal"
    requirement: SET-02
    verification:
      - kind: integration
        ref: "PickerPathInstrumentedTest (OK (3 tests), device SM-F971B)"
        status: pass
    human_judgment: false
  - id: D5
    description: "Full JVM suite (core and app) and assembleDebug pass on the final phase tree"
    verification:
      - kind: unit
        ref: "./gradlew :core:cleanTest :core:test :app:testDebugUnitTest :app:assembleDebug (app 602 tests, 0 failures, 0 errors)"
        status: pass
    human_judgment: false
  - id: D6
    description: "Scroll smoothness and stable row keys on the real ~1,000-line file; glass legibility in light, dark and no-blur; conflict banner wrapping; 200% font target sizes; blur, spring and haptic feel; Samsung remove-animations; first-use and picker flows; Syncthing and .sync-conflict behavior"
    verification: []
    human_judgment: true
    rationale: "Blur, motion feel, haptics, the system picker, the all-files access screen, Syncthing sync and a week of real use cannot be judged on the JVM or by an instrumented test; they are the phase's manual-only verifications and UI-SPEC backstops"

duration: 35min
completed: 2026-12-05
status: complete
---

# Phase 4 Plan 19: Device Proof on the Z Fold Summary

**Eight instrumented tests pass on the Samsung Galaxy Z Fold (Android 17): the real outer-screen app renders, completes, migrates, undoes and live-reloads a shared-storage file byte-exactly, and the picker document id resolves to a path the atomic rename works in; Espresso was bumped to 3.7.0 to make Compose device tests run on API 37.**

## Performance

- **Duration:** about 35 min across the two agents (device run, diagnosis and summary in this continuation)
- **Started:** 2026-12-05
- **Completed:** 2026-12-05T21:50Z
- **Tasks:** 2 (both device-verified)
- **Files modified:** 4

## Accomplishments

- `OuterScreenInstrumentedTest` (5 tests) drives AppRoot over a real file in shared storage: three tasks render on Pendientes, a circle tap changes only that line to `[x]` with no temp file left, a swipe right past 50% writes `[>]` plus the copy under tomorrow, "Deshacer" restores the pre-migration bytes, and a write from another writer appears in the list within 5 seconds while the observer runs. Result on device: `OK (5 tests)`, confirmed twice.
- `PickerPathInstrumentedTest` (3 tests) proves assumption A5 on the device: `primary:<relative path>` under the `com.android.externalstorage.documents` authority resolves through FilePathResolver to exactly the file's absolute path, a repository over it writes one action changing only that line, a `.txt` id gives NotMarkdown and a Google Drive authority gives NotLocal. Result on device: `OK (3 tests)`.
- The JVM suite is green on the final tree: `:core:cleanTest :core:test` and `:app:testDebugUnitTest --rerun` pass (app: 602 tests, 0 failures, 0 errors) and `assembleDebug` succeeds.
- `InstrumentedFiles` gained `preferences(scope)` and a `prefs` parameter on `repository()` so one store is shared by the repository and AppContainer.

## Task Commits

1. **Task 1: Device end-to-end test of the outer-screen app** - `89ee112` (test)
2. **Task 2: Picker path on the device** - `2ee1b46` (test)
3. **Deviation fix: Espresso 3.7.0 for Android 17** - `0c04863` (fix)

**Plan metadata:** recorded in the docs(04-19) commit that follows this file.

## Files Created/Modified

- `app/src/androidTest/java/dev/tonatiuham/dotmark/ui/OuterScreenInstrumentedTest.kt` - 5 device tests of the app end to end
- `app/src/androidTest/java/dev/tonatiuham/dotmark/ui/PickerPathInstrumentedTest.kt` - 3 device tests of document id to path resolution
- `app/src/androidTest/java/dev/tonatiuham/dotmark/data/InstrumentedFiles.kt` - preferences hook for sharing the store
- `gradle/libs.versions.toml` - espressoCore 3.5.1 to 3.7.0

## Decisions Made

- Espresso 3.7.0 stable (published on Google Maven, verified from `dl.google.com` maven-metadata) rather than a pre-release or a different test stack: it is the same artifact already in the build, so no new package enters the project.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] espresso-core 3.5.1 cannot initialize on Android 17**
- **Found during:** Task 1 (first device run)
- **Issue:** All 5 tests errored identically inside Espresso (`NoSuchMethodException: android.hardware.input.InputManager.getInstance` from `InputManagerEventInjectionStrategy.initialize`, reached through Compose's `EspressoLink.runUntilIdle`). The Z Fold runs Android 17 (API 37). This is not test geometry and not an app bug: the failure happens before any app code is exercised.
- **Fix:** Raised `espressoCore` from 3.5.1 to 3.7.0 in `gradle/libs.versions.toml`. The artifact is the same and test-only (androidTestImplementation); no dependency was added, so T-04-SC (no dependency added) still holds in spirit. The package-install exclusion of Rule 3 does not apply: this is a version bump of an existing, well-known artifact confirmed on Google Maven, not a failed or unknown package.
- **Files modified:** gradle/libs.versions.toml
- **Verification:** after the bump, `OuterScreenInstrumentedTest` gave `OK (5 tests)` (twice), `PickerPathInstrumentedTest` gave `OK (3 tests)`, and the JVM suite and assembleDebug stay green.
- **Committed in:** 0c04863

---

**Total deviations:** 1 auto-fixed (1 blocking)
**Impact on plan:** Necessary to run any Compose UI test on the target device; no scope creep and no app code changed.

## Issues Encountered

- `am instrument` exits 0 on failure, so the first run looked "successful" until the output was inspected; the `OK (N tests)` grep is the real gate and was applied to both classes (`GATE_PASS` for each).
- Plan text uses `/tmp/outer.txt` and `/tmp/picker.txt`; this run wrote the same captures under the job's tmp directory instead. The captures hold only instrumentation status (T-04-36).
- The swipe test (20% to 80% of list width) was not flaky in either run.

## Human Verification (queued for the end-of-phase UAT)

The following were NOT run by the executor. They need a person with the phone, were harvested from the plan's `<human-check>` blocks, and are recorded here as `human_verification` items. Per the plan, use a COPY or a dedicated test .md, never the synced live journal.

1. **Feel and scroll on a real-size file** (Task 1, backstop `On the real file (~1,000 lines, ~117 format problems)`). Install the debug build on the Z Fold (closed screen), copy the journal to a folder outside Syncthing and open the copy. Scroll Pendientes top to bottom; open and close the screens menu, edit sheet, composer and filter sheet; complete, migrate and cancel a task; then undo. Expected: glass surfaces blur the list behind them (rail, "+", menu, sheets, notice); springs feel bouncy on the menu, rail and rows; check, swipe-threshold and migrate haptics fire once each; scrolling is smooth on the ~1,000-line copy; rows do not jump after a write; over-scroll stretches with resistance.
2. **Themes, no-blur fallback, 200% font** (Task 1, backstops on glass legibility and large font). In Configuracion switch Tema to Claro, Oscuro, Automatico; repeat with the no-blur fallback (developer option "Disable window blurs" or battery saver) and system font at 200%. Expected: readable text on every glass surface in light, dark and no-blur; at 200% the rail, "+" and undo notice keep 48 dp targets, icons do not grow with the font, nothing overlaps the row circle, the settings path stays one line ellipsized in the middle.
3. **Samsung remove animations** (Task 1). Turn on "Remove animations" (Accessibility, Visibility enhancements, Reduce animations) and repeat a menu open, a swipe and a sheet open. Expected: short fades with no bounce; if the Samsung setting does not change the animator scale, report it (research open question on Samsung reduce motion).
4. **First use and picker after uninstall** (Task 2). Uninstall dotmark, install the debug build, open it. Follow first use: "Conceder acceso", grant in the system screen, return, then "Elegir archivo .md" and pick a test .md (not the live journal) in the Syncthing folder. Then in Configuracion use "Elegir otro" for a .txt, then a Google Drive file, then cancel. Expected: step 2 enabled only after the grant; picked .md opens on Pendientes; .txt shows "Elige un archivo .md."; Drive shows "No se pudo usar ese archivo. Elige uno del almacenamiento del teléfono."; cancel keeps the current file; revoking access in system settings and returning shows "Falta el acceso a los archivos". The executor did not uninstall the app.
5. **Syncthing and conflict names** (Task 2, backstop on conflict banner wrapping; SC-03 in real use; SC-04). With the test .md open, edit it in nvim on the desktop and let Syncthing sync; then close dotmark, edit again, reopen. Finally create two copies named `test.sync-conflict-20261204-120000-ABCDEFG.md` and `test.sync-conflict-20261204-130000-HIJKLMN.md` next to it on the phone. Expected: the open app shows the desktop edit without a restart and keeps the screen; reopening shows the second edit; the conflict banner lists both long names wrapped on several lines without covering the first row; no `.sync-conflict` file attributable to dotmark after a week of normal use (SC-04, observed at the end of the phase).

SC-04 is therefore NOT marked complete here: its week-of-use observation is still open.

## Known Stubs

None.

## Threat Flags

None. Tests write only inside their own `dotmark-instrumented-UUID` directory and delete it (T-04-35); the live journal and the private fixture were never opened. Output files contain only instrumentation status (T-04-36).

## User Setup Required

None - no external service configuration required. The runs used `adb shell appops set --uid dev.tonatiuham.dotmark MANAGE_EXTERNAL_STORAGE allow` on the attached device.

## Next Phase Readiness

- The device layer is proven for gestures, undo, live reload and the picker path; remaining Phase 4 work is 04-21 (and the end-of-phase UAT with the five human items above).
- Requirements ACT-01, LAY-01 and STATE-01 stay open pending 04-21; SC-04 stays open pending the week-of-use observation.

## Self-Check: PASSED

- FOUND: app/src/androidTest/java/dev/tonatiuham/dotmark/ui/OuterScreenInstrumentedTest.kt
- FOUND: app/src/androidTest/java/dev/tonatiuham/dotmark/ui/PickerPathInstrumentedTest.kt
- FOUND: commits 89ee112, 2ee1b46, 0c04863 (ancestors of HEAD)

---
*Phase: 04-outer-screen-app*
*Completed: 2026-12-05*
