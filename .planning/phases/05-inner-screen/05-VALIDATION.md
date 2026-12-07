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

Filled in by the planner and executor. Expected test files per requirement:

| Requirement | Behavior | Test Type | Automated Command | File Exists | Status |
|-------------|----------|-----------|-------------------|-------------|--------|
| LAY-04 | Pane classifier (threshold per D-15 resolution) | unit | `--tests '*PaneLayoutTest'` | ❌ W0 | ⬜ pending |
| LAY-04 | 1/3 – 2/3 panes, content pane hosts entries/settings/ritual | Robolectric UI | `--tests '*TwoPaneLayoutTest'` | ❌ W0 | ⬜ pending |
| LAY-04 | Left panel sections and taps | Robolectric UI | `--tests '*NavPaneTest'` | ❌ W0 | ⬜ pending |
| LAY-04 | `Projections.day` | unit | `--tests '*DayProjectionTest'` | ❌ W0 | ⬜ pending |
| LAY-04 | Days index by month | unit | `--tests '*DaysIndexTest'` | ❌ W0 | ⬜ pending |
| LAY-04 | Tag/day selection rules, vanish → Pendientes | unit (ViewModel) | `--tests '*LeftPanelSelectionTest'` | ❌ W0 | ⬜ pending |
| LAY-05 | State survives one-pane/two-pane flip with recreation | Robolectric UI (StateRestorationTester) | `--tests '*ContinuityTest'` | ❌ W0 | ⬜ pending |
| LAY-05 | Swipe in progress cancelled without writing | Robolectric UI | `--tests '*SwipeRowTest' --tests '*ContinuityTest'` | partly | ⬜ pending |
| LAY-06 | Left-handed mirroring (+, rail, menu side, ritual buttons) | Robolectric UI | `--tests '*LeftHandedTest' --tests '*RitualScreenTest'` | ❌ W0 | ⬜ pending |
| SC-06 | Fold/unfold continuity on device | instrumented + manual | `InnerScreenInstrumentedTest` + `05-UAT.md` | ❌ W0 | ⬜ pending |
| SC-07 | Thumb reach with both thumbs | manual | `05-UAT.md` | — | ⬜ pending |
| (guard) | No androidx in domain, no new write path, no separate windows | unit | `--tests '*ArchitectureGuardTest'` | ✅ | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- [ ] `ContinuityTest.kt` StateRestorationTester spike (proves the fixed-slot pattern first)
- [ ] `PaneLayoutTest.kt` (after the D-15 threshold is decided)
- [ ] `DayProjectionTest.kt`, `DaysIndexTest.kt`
- [ ] `LeftPanelSelectionTest.kt`, `NavPaneTest.kt`, `TwoPaneLayoutTest.kt`, `LeftHandedTest.kt`
- [ ] `InnerScreenInstrumentedTest.kt` (own `dotmark-instrumented-<UUID>` directory, never the live journal)
- [ ] Catalog entry + `implementation(libs.androidx.window)`
- [ ] Tests never read or write `~/documents/notas/bullet-journal.md` or `fixtures/private/`

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Fold/unfold keeps screen, scroll, selection, filter, open sheet | SC-06 | Needs the physical hinge | Fold/unfold mid-list, with filter, day view, open sheet and ritual mid-queue; record in `05-UAT.md` |
| Thumb reach right and left handed | SC-07 | Ergonomic judgement | Use both thumbs on outer and inner screens; record in `05-UAT.md` |
| Two-pane glass frame budget | LAY-04 | Needs device framestats | `.spec/research/glass-motion.md` §6.2 procedure vs one-pane inner baseline |

---

## Validation Sign-Off

- [ ] All tasks have `<automated>` verify or Wave 0 dependencies
- [ ] Sampling continuity: no 3 consecutive tasks without automated verify
- [ ] Wave 0 covers all MISSING references
- [ ] No watch-mode flags
- [ ] Feedback latency < 60s
- [ ] `nyquist_compliant: true` set in frontmatter

**Approval:** pending
