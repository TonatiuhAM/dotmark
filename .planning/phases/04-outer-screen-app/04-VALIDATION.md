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

Filled by the planner/executor from the PLAN files. Requirement → test mapping from 04-RESEARCH.md:

| Requirement | Behavior | Test Type | Automated Command | File Exists | Status |
|-------------|----------|-----------|-------------------|-------------|--------|
| ARCH-02 | AppContainer wiring; domain free of `android.*`; UndoStack cap 20 | unit + guard | `--tests '*ArchitectureGuardTest' --tests '*UndoStackTest'` | extend / ❌ W0 | ⬜ pending |
| VIEW-01/02/03 | Projections per list, ordering, edge cases | unit | `--tests '*ProjectionTest'` | ❌ W0 | ⬜ pending |
| ACT-01..05 | complete, migrate/unmigrate, cancel/uncancel, edit, delete, undo | unit + UI | `--tests '*TaskUseCasesTest' --tests '*SwipeRowTest' --tests '*UndoChainTest'` | ❌ W0 | ⬜ pending |
| CRE-01..03 | composer text rules, child creation | unit + UI | `--tests '*CreateEntryTest'` | ❌ W0 | ⬜ pending |
| NOTE-01..03 | Notas projection, edit sheet, no swipe | unit + UI | `--tests '*NotesTest'` | ❌ W0 | ⬜ pending |
| TAG-01..03 | filter AND/OR/NOT, group-by-tag, colors | unit | `--tests '*TagFilterTest'` | ❌ W0 | ⬜ pending |
| RIT-01/02 | ritual queue, exit midway, "✓ hecho hoy" | unit | `--tests '*RitualTest'` | ❌ W0 | ⬜ pending |
| LAY-01..03 | rail, "+", menu, hide-on-scroll | UI | `--tests '*ShellLayoutTest'` | ❌ W0 | ⬜ pending |
| SET-01/02 | settings defaults, picker resolver, switch file | unit + UI | `--tests '*FilePickerResolverTest' --tests '*SettingsTest'` | ❌ W0 | ⬜ pending |
| STATE-01 | each §9 state rendered | UI | `--tests '*StatesTest'` | ❌ W0 | ⬜ pending |
| SC-03 | external change reload with lifecycle | unit | `--tests '*LifecycleObserveTest'` | ❌ W0 | ⬜ pending |
| SC-04 | `.sync-conflict` banner | UI | `--tests '*ConflictBannerTest'` | ❌ W0 | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- [ ] Robolectric + Compose UI test dependencies and `app/src/test/resources/robolectric.properties` (`sdk=36`), with one smoke test proving the setup
- [ ] Reuse `TestRepository.kt`, `InMemoryPreferencesStore.kt`, `FakeFileWatcher.kt` in `app/src/test`
- [ ] Never use the private fixture or the live file in any test

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Glass appearance, motion feel, haptics (D-01..D-03) | LAY-01..03, ACT-01..03 | Blur and feel cannot be judged on the JVM | Z Fold closed-screen device run |
| Real picker returns a resolvable path; first-use permission flow | SET-02, STATE-01 | System picker and permission screen are outside the app | Z Fold device run |
| nvim edit synced by Syncthing appears on open / while open | SC-03 | Real Syncthing sync | Edit on desktop, observe on device |

---

## Validation Sign-Off

- [ ] All tasks have `<automated>` verify or Wave 0 dependencies
- [ ] Sampling continuity: no 3 consecutive tasks without automated verify
- [ ] Wave 0 covers all MISSING references
- [ ] No watch-mode flags
- [ ] Feedback latency < 60s
- [ ] `nyquist_compliant: true` set in frontmatter

**Approval:** pending
