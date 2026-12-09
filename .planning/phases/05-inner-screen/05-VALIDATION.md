---
phase: "05"
slug: "inner-screen"
# status lifecycle: draft (seeded by plan-phase) → validated (set by validate-phase §6)
# audit-milestone §5.5 distinguishes NOT-VALIDATED (draft) from PARTIAL (validated + nyquist_compliant: false) (#2117)
status: draft
nyquist_compliant: false
wave_0_complete: false
created: "2026-12-06"
---

# Phase 05 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution. Seeded from `05-RESEARCH.md` § Validation Architecture.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4.13.2, Robolectric 4.18.1 (sdk=36), Compose ui-test-junit4 1.10.4, kotlinx-coroutines-test 1.11.0 |
| **Config file** | `app/build.gradle.kts`, `app/src/test/resources/robolectric.properties` |
| **Quick run command** | `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :app:testDebugUnitTest --tests '<pattern>'` |
| **Full suite command** | `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :core:test :app:testDebugUnitTest` |
| **Device command** | `./gradlew :app:connectedDebugAndroidTest` (success = `OK (N tests)`, N > 0) |
| **Estimated runtime** | ~30 seconds per narrow pattern |

---

## Sampling Rate

- **After every task commit:** Run the quick command with the touched area's `--tests` pattern
- **After every plan wave:** Run the full suite command
- **Before `/gsd-verify-work`:** Full suite green, Z Fold instrumented run `OK (N tests)`, human UAT of fold/unfold, left-handed and frame budget
- **Max feedback latency:** 60 seconds

---

## Per-Task Verification Map

Filled in by plan 05-10 from the SUMMARY files of plans 05-01 to 05-09 and 05-11 to 05-17. Commands run with the prefix `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew`; the full suite (`:core:test :app:testDebugUnitTest :app:assembleDebug`) ended green with 1166 tests, 0 failures in plan 05-17, and again at the end of plan 05-10.

| Requirement | Behavior | Test Type | Automated Command | File Exists | Status |
|-------------|----------|-----------|-------------------|-------------|--------|
| LAY-04 | Pane classifier: two panes at width and height both >= 600 dp (ADR-195) | unit | `:app:testDebugUnitTest --tests '*PaneLayoutTest'` | ✅ | ✅ green |
| LAY-04 | 1/3 - 2/3 panes, content pane hosts entries/settings/ritual, panel only with a file, menu and filter sheet origin with the rail in the panel | Robolectric UI | `:app:testDebugUnitTest --tests '*TwoPaneLayoutTest'` | ✅ | ✅ green |
| LAY-04 | Left panel sections (Pantallas, Tags, Fechas calendar, Archivos recientes), rail in the panel and its hide on scroll, inert panel, 234 dp | Robolectric UI | `:app:testDebugUnitTest --tests '*NavPaneTest'` | ✅ | ✅ green |
| LAY-04 | `Projections.day` | unit | `:app:testDebugUnitTest --tests '*DayProjectionTest'` | ✅ | ✅ green |
| LAY-04 | Days index by month | unit | `:app:testDebugUnitTest --tests '*DaysIndexTest'` | ✅ | ✅ green |
| LAY-04 | Tag/day selection rules, panel recents, vanish -> Pendientes | unit (ViewModel) | `:app:testDebugUnitTest --tests '*LeftPanelSelectionTest'` | ✅ | ✅ green |
| LAY-04 | Day view in the content pane, selected day in the panel | Robolectric UI | `:app:testDebugUnitTest --tests '*DayViewTest'` | ✅ | ✅ green |
| LAY-04 | C-01 month calendar rules (Monday-first weeks, months with entries, opening month) and its cells | unit + Robolectric UI | `:app:testDebugUnitTest --tests '*MonthCalendarTest' --tests '*NavPaneTest' --tests '*DayViewTest'` | ✅ | ✅ green |
| LAY-04 | C-02 recents by file name in the panel | unit + Robolectric UI | `:app:testDebugUnitTest --tests '*RecentNamesTest' --tests '*NavPaneTest' --tests '*TwoPaneLayoutTest'` | ✅ | ✅ green |
| LAY-04 | C-04 rail in the panel at the outer bottom corner, "+" alone in the content pane | Robolectric UI | `:app:testDebugUnitTest --tests '*TwoPaneLayoutTest' --tests '*NavPaneTest' --tests '*LeftHandedTest'` | ✅ | ✅ green |
| LAY-04 | Two-pane glass frame budget on the final left panel and content list (12 release runs, p90 8.9 to 10.9 ms vs ADR-103 8.8 ms) | device framestats | `bash .planning/phases/05-inner-screen/measure-frames.sh` (plan 05-09) | ✅ | ✅ accepted by the user as measured on 2026-12-08 (ADR-220, A5); no Perfetto pass, glass unchanged |
| LAY-05 | State survives one-pane/two-pane flip with recreation (every row of the UI-SPEC continuity table, rail and menu in the panel included) | Robolectric UI (StateRestorationTester) | `:app:testDebugUnitTest --tests '*ContinuityTest'` | ✅ | ✅ green |
| LAY-05 | Swipe in progress cancelled without writing | Robolectric UI | `:app:testDebugUnitTest --tests '*SwipeRowTest' --tests '*ContinuityTest'` | ✅ | ✅ green |
| LAY-06 | Left-handed mirroring (+, rail, menu side, undo notice, ritual buttons, panes, rail with the panel) | Robolectric UI | `:app:testDebugUnitTest --tests '*LeftHandedTest' --tests '*RitualScreenTest'` | ✅ | ✅ green |
| SC-06 | Inner screen on the Z Fold: two panes, panel tap, calendar day and circle tap, tag filter, mirrored layout (5 tests, final build, portrait) | instrumented | `:app:connectedDebugAndroidTest` with `-e class dev.tonatiuham.dotmark.ui.InnerScreenInstrumentedTest` (`OK (5 tests)`) | ✅ | ⚠️ 4 of 5 pass on the post-review build: `aDayFromFechasAndTheCircleOfItsFirstTaskCompleteOnlyThatLine` fails 3/3 (G-05-1, panel rail over the calendar), carried to phase 5.1 by user decision |
| SC-06 | Fold/unfold continuity with the physical hinge (HC-1 of 05-09) | manual | `05-UAT.md` | — | ✅ pass (user, 2026-12-08, `05-UAT.md` test 1) |
| SC-07 | Thumb reach with both thumbs (HC-2 of 05-09) | manual | `05-UAT.md` | — | ✅ pass (user, 2026-12-08, `05-UAT.md` test 2) |
| EDIT-04 (amended) | "Corregir todo": batch of fixable corrections, byte integrity, all-or-nothing batch action, one verified write, confirmation sheet | unit (core) + use case + Robolectric UI | `:core:test --tests '*FixAllTest' --tests '*FixAllActionTest'` and `:app:testDebugUnitTest --tests '*EntryUseCasesTest' --tests '*FormatFixAllTest'` | ✅ | ✅ green |
| SET-02 (amended) | Recents show the file name (folder only for repeated names), full path for TalkBack, "Quitar" and the active path line | unit + Robolectric UI | `:app:testDebugUnitTest --tests '*RecentNamesTest' --tests '*SettingsScreenTest'` | ✅ | ✅ green |
| (guard) | No androidx in domain, no new write path, no separate windows | unit | `:app:testDebugUnitTest --tests '*ArchitectureGuardTest'` | ✅ | ✅ green |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- [x] `ContinuityTest.kt` StateRestorationTester spike (proves the fixed-slot pattern first) (05-01, 21 tests today)
- [x] `PaneLayoutTest.kt` (after the D-15 threshold is decided; ADR-195 fixed 600 x 600 dp) (05-01)
- [x] `DayProjectionTest.kt`, `DaysIndexTest.kt` (05-03)
- [x] `LeftPanelSelectionTest.kt`, `NavPaneTest.kt`, `TwoPaneLayoutTest.kt`, `LeftHandedTest.kt` (05-01, 05-04 to 05-07, 05-17)
- [x] `InnerScreenInstrumentedTest.kt` (own `dotmark-instrumented-<UUID>` directory, never the live journal) (05-09, `OK (5 tests)`)
- [x] Catalog entry + `implementation(libs.androidx.window)` (05-01)
- [x] Tests never read or write `~/documents/notas/bullet-journal.md` or `fixtures/private/` (grep over the Phase 5 test files finds only the string literal of a fake `RecentFile` path in `NavPaneTest`, never opened)

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Fold/unfold keeps screen, scroll, selection, filter, open sheet | SC-06 | Needs the physical hinge | Fold/unfold mid-list, with filter, day view, open sheet and ritual mid-queue; record in `05-UAT.md` |
| Thumb reach right and left handed | SC-07 | Ergonomic judgement | Use both thumbs on outer and inner screens; record in `05-UAT.md` |
| Two-pane glass frame budget | LAY-04 | Needs device framestats | `.spec/research/glass-motion.md` §6.2 procedure vs one-pane inner baseline. Measured in plan 05-09 (12 runs, p90 8.9 to 10.9 ms vs 8.8 ms); accepting it, a Perfetto pass or a glass change is the user's decision (A5), not yet taken |

---

## Validation Sign-Off

- [ ] All tasks have `<automated>` verify or Wave 0 dependencies
- [ ] Sampling continuity: no 3 consecutive tasks without automated verify
- [ ] Wave 0 covers all MISSING references
- [ ] No watch-mode flags
- [ ] Feedback latency < 60s
- [ ] `nyquist_compliant: true` set in frontmatter

**Approval:** pending
