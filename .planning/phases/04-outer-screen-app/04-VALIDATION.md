---
phase: "04"
slug: "outer-screen-app"
# status lifecycle: draft (seeded by plan-phase) → validated (set by validate-phase §6)
# audit-milestone §5.5 distinguishes NOT-VALIDATED (draft) from PARTIAL (validated + nyquist_compliant: false) (#2117)
status: draft
nyquist_compliant: false
wave_0_complete: false
created: "2026-12-04"
---

# Phase 04 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit4 + Kotlin test (`:core`, `:app`); Robolectric 4.18.1 + Compose `ui-test-junit4` for UI, pinned `sdk=36` |
| **Config file** | `app/build.gradle.kts`; `app/src/test/resources/robolectric.properties` (Wave 0 installs) |
| **Quick run command** | `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :app:testDebugUnitTest --tests '<pattern>'` |
| **Full suite command** | `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :core:test :app:testDebugUnitTest` |
| **Estimated runtime** | ~30 s per narrow pattern; full suite a few minutes |

Do not pipe Gradle through `tail` (it hides the exit status). Device runs: `am instrument` exits 0 even on failure — success is a final `OK (N tests)` with N > 0.

---

## Sampling Rate

- **After every task commit:** Run the narrow `--tests` pattern for the touched area
- **After every plan wave:** Run the full suite command
- **Before `/gsd-verify-work`:** Full suite must be green, plus the Z Fold device checkpoints
- **Max feedback latency:** 60 seconds

---

## Per-Task Verification Map

Filled at plan 04-21 from the SUMMARY files of plans 04-01..04-20 and 04-22 and the final-tree run (`:core:cleanTest :core:test :app:testDebugUnitTest`: core 317, app 606 tests, 0 failures, 0 errors) plus the Z Fold device run of plan 04-19 (`OuterScreenInstrumentedTest` OK (5 tests), `PickerPathInstrumentedTest` OK (3 tests), device SM-F971B, Android 17). The commands run in `app/src/test` unless the class is marked device (`app/src/androidTest`) or core (`core/src/test`).

| Requirement | Behavior | Test Type | Automated Command | File Exists | Status |
|-------------|----------|-----------|-------------------|-------------|--------|
| ARCH-02 | AppContainer wiring; domain free of `android.*`; one repository construction site; UndoStack cap 20 | unit + guard | `--tests '*ArchitectureGuardTest' --tests '*UndoStackTest' --tests '*TracerEndToEndTest'` | ✅ | ✅ green |
| VIEW-01/02/03 | Projections per list, ordering, edge cases, recent-done block, date labels | unit + UI | `--tests '*ProjectionTest' --tests '*ListScreensTest' --tests '*RowsTest'` | ✅ | ✅ green |
| ACT-01..05 | complete, migrate/unmigrate, cancel/uncancel, edit, delete, undo and its chain, undo notice, swipe | unit + UI + device | `--tests '*TaskUseCasesTest' --tests '*UndoChainTest' --tests '*SwipeRowTest' --tests '*ActionsUiTest' --tests '*UndoSnackbarTest' --tests '*EditSheetTest' --tests '*SheetsFlowTest'`; device `OuterScreenInstrumentedTest` | ✅ | ✅ green |
| CRE-01..03 | composer text rules, tags, child creation, entry use cases | unit + UI | `--tests '*CreateEntryTest' --tests '*EntryUseCasesTest' --tests '*ComposerTest' --tests '*SheetsFlowTest'` | ✅ | ✅ green |
| NOTE-01..03 | Notas projection, edit sheet, no swipe or checkbox on notes | unit + UI | `--tests '*NotesTest' --tests '*EditSheetTest' --tests '*SwipeRowTest' --tests '*RowsTest'` | ✅ | ✅ green |
| TAG-01..03 | filter AND/OR/NOT, group-by-tag, chip colors, filter sheet and chip row | unit + UI | `--tests '*TagFilterTest' --tests '*TagFilterSheetTest' --tests '*FilterUiTest'` | ✅ | ✅ green |
| RIT-01/02 | ritual queue, exit midway, "✓ hecho hoy", decisions, completion | unit + UI | `--tests '*RitualTest' --tests '*RitualViewModelTest' --tests '*RitualScreenTest'` | ✅ | ✅ green |
| LAY-01..03 | outer-screen layout, rail, "+", menu, hide-on-scroll, rubber band, motion and glass tokens | UI + unit + device | `--tests '*ShellLayoutTest' --tests '*HideOnScrollTest' --tests '*RubberBandOverscrollTest' --tests '*MotionTokensTest' --tests '*ThemeTokensTest' --tests '*GlassBackendTest'`; device `OuterScreenInstrumentedTest` | ✅ | ✅ green |
| SET-01/02 | settings defaults and persistence, picker resolver, switch file, time picker roles | unit + UI + device | `--tests '*PreferencesStoreTest' --tests '*FilePathResolverTest' --tests '*SettingsViewModelTest' --tests '*SettingsScreenTest' --tests '*TimePickerRolesTest'`; device `PickerPathInstrumentedTest` | ✅ | ✅ green |
| STATE-01 | each §9 state rendered, read-only shell, first use | UI | `--tests '*StatesTest' --tests '*ListScreensTest'` | ✅ | ✅ green |
| SC-03 | external change reload with lifecycle | unit + device | `--tests '*LifecycleObserveTest'`; device `OuterScreenInstrumentedTest` (aWriteByAnotherWriterAppearsWithoutRestartingTheApp) | ✅ | ✅ green |
| SC-04 | `.sync-conflict` banner (the week-of-use observation is manual, see below) | UI | `--tests '*ConflictBannerTest'` | ✅ | ✅ green (banner) |

*Status: ✅ green · ❌ red · ⚠️ flaky · ⬜ not run (manual only, see below)*

---

## Wave 0 Requirements

- [x] Robolectric + Compose UI test dependencies and `app/src/test/resources/robolectric.properties` (`sdk=36`), with one smoke test proving the setup (`MainActivitySmokeTest`)
- [x] Reuse `TestRepository.kt`, `InMemoryPreferencesStore.kt`, `FakeFileWatcher.kt` in `app/src/test`
- [x] Never use the private fixture or the live file in any test (no test under `app/src/test` or `app/src/androidTest` names `fixtures/private`; device tests write only inside their own `dotmark-instrumented-UUID` directory)

---

## Manual-Only Verifications

Not done yet: they are the end-of-phase UAT items carried as `human_verification` in the 04-19 and 04-21 SUMMARY files. Nothing below is marked verified.

| Behavior | Requirement | Why Manual | Test Instructions | Status |
|----------|-------------|------------|-------------------|--------|
| Glass appearance, motion feel, haptics (D-01..D-03), scroll feel on a ~1,000-line copy | LAY-01..03, ACT-01..03 | Blur and feel cannot be judged on the JVM | Z Fold closed-screen device run on a copy of the journal | ⬜ not run |
| Themes (light, dark, automatic), no-blur fallback and 200% font | LAY-01..03, SET-01 | Legibility and target sizes are visual | Settings, then the system developer option and font size | ⬜ not run |
| Samsung "Remove animations" | LAY-01..03 | The Samsung setting may not change the animator scale | Repeat a menu open, a swipe and a sheet open | ⬜ not run |
| Real picker returns a resolvable path; first-use permission flow after uninstall | SET-02, STATE-01 | System picker and permission screen are outside the app | Z Fold device run | ⬜ not run |
| nvim edit synced by Syncthing appears on open / while open; `.sync-conflict` names | SC-03, SC-04 | Real Syncthing sync | Edit on desktop, observe on device | ⬜ not run |
| A week of normal use leaves no `.sync-conflict` attributable to dotmark | SC-04 | Needs a week of real use | Observe at the end of the phase | ⬜ not run |

---

## Validation Sign-Off

- [ ] All tasks have `<automated>` verify or Wave 0 dependencies
- [ ] Sampling continuity: no 3 consecutive tasks without automated verify
- [ ] Wave 0 covers all MISSING references
- [ ] No watch-mode flags
- [ ] Feedback latency < 60s
- [ ] `nyquist_compliant: true` set in frontmatter

**Approval:** pending
