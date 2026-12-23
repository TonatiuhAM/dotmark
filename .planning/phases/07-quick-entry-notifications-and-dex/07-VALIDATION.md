---
phase: "7"
slug: "quick-entry-notifications-and-dex"
# status lifecycle: draft (seeded by plan-phase) → validated (set by validate-phase §6)
# audit-milestone §5.5 distinguishes NOT-VALIDATED (draft) from PARTIAL (validated + nyquist_compliant: false) (#2117)
status: draft
nyquist_compliant: false
wave_0_complete: false
created: "2026-12-22"
---

# Phase 7 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4.13.2 + Robolectric 4.18.1 (`@Config(sdk = [36])`) + `compose-ui-test-junit4` (BOM 2026.02.01) + `kotlinx-coroutines-test`; `core` is plain JUnit |
| **Config file** | `app/build.gradle.kts` (`unitTests.isIncludeAndroidResources = true`) |
| **Quick run command** | `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :app:testDebugUnitTest --tests 'dev.tonatiuham.dotmark.<package>.<Class>'` |
| **Full suite command** | `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :core:test :app:testDebugUnitTest` |
| **Estimated runtime** | ~60 s quick (one class), several minutes full |

---

## Sampling Rate

- **After every task commit:** the touched area's test class (`--tests`), plus `*ArchitectureGuardTest` whenever manifest, `ui/` or `notify/` files change
- **After every plan wave:** `:app:testDebugUnitTest` for the touched packages; full suite at the end of each track
- **Before `/gsd-verify-work`:** Full suite must be green, then device checkpoints DX-1..DX-8
- **Max feedback latency:** ~120 seconds

---

## Per-Task Verification Map

Seeded from RESEARCH.md § Validation Architecture; the planner assigns task IDs.

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| TBD | TBD | TBD | QE-01 | — | Shared text parsed totally, capped, never logged | unit | `--tests '*WidgetRequestTest' --tests '*ShareRequestTest'` | ✅ extend / ❌ W0 | ⬜ pending |
| TBD | TBD | TBD | QE-01 | — | N/A | Robolectric UI | `--tests '*QuickEntryUiTest'` | ❌ W0 | ⬜ pending |
| TBD | TBD | TBD | QE-01 | — | Only the trampoline exports a SEND filter | unit (XML) | `--tests '*QuickEntryManifestTest'` | ❌ W0 | ⬜ pending |
| TBD | TBD | TBD | QE-02 | — | No write without a configured file | Robolectric UI | `--tests '*QuickEntryNoFileTest'` | ❌ W0 | ⬜ pending |
| TBD | TBD | TBD | SC-05 | — | Byte diff only on the new lines | Robolectric + ByteDiff | `--tests '*QuickEntryUiTest'` | ❌ W0 | ⬜ pending |
| TBD | TBD | TBD | NOT-01 | — | N/A | Robolectric | `--tests '*NotifierTest'` | ❌ W0 | ⬜ pending |
| TBD | TBD | TBD | NOT-02 | — | No exact-alarm API/permission | unit / Robolectric / scan | `--tests '*NextTriggerTest' --tests '*NotificationSchedulerTest' --tests '*NotificationReceiversTest' --tests '*ArchitectureGuardTest'` | ❌ W0 / ✅ extend | ⬜ pending |
| TBD | TBD | TBD | DEX-01 | — | N/A | Robolectric | `--tests '*RowContextMenuTest' --tests '*MouseSwipeTest' --tests '*HoverTest'` | ❌ W0 | ⬜ pending |
| TBD | TBD | TBD | DEX-02 | — | Single letters never fire in text fields | unit / Robolectric | `--tests '*ShortcutResolverTest' --tests '*KeyboardListTest' --tests '*KeyboardOrderTest' --tests '*ShortcutHelpTest' --tests '*KeyboardNavigationTest'` | ❌ W0 | ⬜ pending |
| TBD | TBD | TBD | DEX-03 | — | N/A | unit / Robolectric | `--tests '*ExternalChangeReloadTest' --tests '*TwoWindowsTest' --tests '*ContinuityTest'` | ✅ extend / ❌ W0 | ⬜ pending |
| TBD | TBD | TBD | All | — | File integrity | ByteDiff | `--tests '*NavIntegrityTest'` | ✅ extend | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

- [ ] Spec amendments (11, 13, 16, 18, 01 as needed) and ADR-268+ drafted and approved by the user before code
- [ ] Test seams: fake `AlarmManager` wrapper (or confirmed `ShadowAlarmManager.setWindow`), recording `NotificationScheduler`, `TwoWindows` fixture (two `AppViewModel`s over one `AppContainer`), keyboard/mouse input helper over `performKeyInput`/`performMouseInput`
- [ ] `ArchitectureGuardTest` extensions: no exact-alarm APIs/permissions; `notify/` and `entry/` in the no-logging scan
- [ ] Theme `focus` role in `ui/theme/Color.kt` + `ThemeTokensTest`

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Quick Settings tile opens composer | QE-01 | System UI panel | DX-1 |
| Notifications at 9/14/19, retime, after reboot and update | NOT-02 | Real alarms, reboot | DX-2 |
| Right-click only on rows, no Back, no swipe | DEX-01 | Samsung mouse mapping | DX-3 |
| Share from Chrome routes to existing window | QE-01 | Task/window routing | DX-4 |
| Second DeX window shares file | DEX-03 | DeX only | DX-5 |
| Resize, wheel, mouse-drag swipe | DEX-01 | DeX only | DX-6 |
| Shortcut table on the physical Spanish keyboard | DEX-02 | Hardware layout | DX-7 |
| Focus ring everywhere, both themes | DEX-02 | Visual | DX-8 |

---

## Validation Sign-Off

- [ ] All tasks have `<automated>` verify or Wave 0 dependencies
- [ ] Sampling continuity: no 3 consecutive tasks without automated verify
- [ ] Wave 0 covers all MISSING references
- [ ] No watch-mode flags
- [ ] Feedback latency < 120s
- [ ] `nyquist_compliant: true` set in frontmatter

**Approval:** pending
