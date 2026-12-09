---
phase: 05-inner-screen
verified: 2026-12-09T01:27:14Z
status: passed
score: 3/3 roadmap success criteria verified (1 via user-accepted override for device gap G-05-1); artifacts 42/42, key links 30/30; 1191 unit tests green
covered_files:
  - ".planning/REQUIREMENTS.md"
  - ".planning/phase-5.1-request.md"
  - ".planning/phases/05-inner-screen/05-01-PLAN.md"
  - ".planning/phases/05-inner-screen/05-01-SUMMARY.md"
  - ".planning/phases/05-inner-screen/05-02-PLAN.md"
  - ".planning/phases/05-inner-screen/05-02-SUMMARY.md"
  - ".planning/phases/05-inner-screen/05-03-PLAN.md"
  - ".planning/phases/05-inner-screen/05-03-SUMMARY.md"
  - ".planning/phases/05-inner-screen/05-04-PLAN.md"
  - ".planning/phases/05-inner-screen/05-04-SUMMARY.md"
  - ".planning/phases/05-inner-screen/05-05-PLAN.md"
  - ".planning/phases/05-inner-screen/05-05-SUMMARY.md"
  - ".planning/phases/05-inner-screen/05-06-PLAN.md"
  - ".planning/phases/05-inner-screen/05-06-SUMMARY.md"
  - ".planning/phases/05-inner-screen/05-07-PLAN.md"
  - ".planning/phases/05-inner-screen/05-07-SUMMARY.md"
  - ".planning/phases/05-inner-screen/05-08-PLAN.md"
  - ".planning/phases/05-inner-screen/05-08-SUMMARY.md"
  - ".planning/phases/05-inner-screen/05-09-PLAN.md"
  - ".planning/phases/05-inner-screen/05-09-SUMMARY.md"
  - ".planning/phases/05-inner-screen/05-10-PLAN.md"
  - ".planning/phases/05-inner-screen/05-10-SUMMARY.md"
  - ".planning/phases/05-inner-screen/05-11-PLAN.md"
  - ".planning/phases/05-inner-screen/05-11-SUMMARY.md"
  - ".planning/phases/05-inner-screen/05-12-PLAN.md"
  - ".planning/phases/05-inner-screen/05-12-SUMMARY.md"
  - ".planning/phases/05-inner-screen/05-13-PLAN.md"
  - ".planning/phases/05-inner-screen/05-13-SUMMARY.md"
  - ".planning/phases/05-inner-screen/05-14-PLAN.md"
  - ".planning/phases/05-inner-screen/05-14-SUMMARY.md"
  - ".planning/phases/05-inner-screen/05-15-PLAN.md"
  - ".planning/phases/05-inner-screen/05-15-SUMMARY.md"
  - ".planning/phases/05-inner-screen/05-16-PLAN.md"
  - ".planning/phases/05-inner-screen/05-16-SUMMARY.md"
  - ".planning/phases/05-inner-screen/05-17-PLAN.md"
  - ".planning/phases/05-inner-screen/05-17-SUMMARY.md"
  - ".planning/phases/05-inner-screen/05-UAT.md"
  - ".planning/phases/05-inner-screen/05-VALIDATION.md"
  - ".spec/00-overview.md"
  - ".spec/01-design.md"
  - ".spec/03-markdown-format.md"
  - ".spec/04-file-sync.md"
  - ".spec/09-tags.md"
  - ".spec/10-migration-ritual.md"
  - ".spec/14-foldable-layout.md"
  - ".spec/15-settings.md"
  - ".spec/decisions.md"
  - ".spec/glossary.md"
  - ".spec/testing.md"
  - "app/build.gradle.kts"
  - "app/src/androidTest/java/dev/tonatiuham/dotmark/data/FileObserverInstrumentedTest.kt"
  - "app/src/androidTest/java/dev/tonatiuham/dotmark/data/SharedStorageRenameInstrumentedTest.kt"
  - "app/src/androidTest/java/dev/tonatiuham/dotmark/data/StoragePermissionInstrumentedTest.kt"
  - "app/src/androidTest/java/dev/tonatiuham/dotmark/data/SyncthingRoundTripInstrumentedTest.kt"
  - "app/src/androidTest/java/dev/tonatiuham/dotmark/ui/InnerScreenInstrumentedTest.kt"
  - "app/src/androidTest/java/dev/tonatiuham/dotmark/ui/PickerPathInstrumentedTest.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/data/FileRepository.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/domain/EntryUseCases.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/domain/RecentNames.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/domain/TaskUseCases.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/domain/projection/DateLabel.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/domain/projection/DaysIndex.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/domain/projection/FormatProblems.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/domain/projection/MonthCalendar.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/domain/projection/Projections.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/RowOverrides.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/Screen.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/components/DiscardPanel.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/components/TagChip.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/filter/TagFilterSheet.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/layout/AdaptiveRoot.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/layout/DatesCalendar.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/layout/NavPane.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/layout/PaneLayout.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/layout/ScreensMenu.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/layout/Shell.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/layout/ThumbSide.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/ritual/RitualScreen.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/settings/RecentFileRow.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/settings/SettingsScreen.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/settings/SettingsViewModel.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/sheets/FormatFixes.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/data/ActiveFileGuardTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/data/ConflictPolicyRepositoryTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/data/ExternalChangeReloadTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/data/FileRepositoryReadTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/data/GatedReadFileOps.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/data/PermissionStateTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/data/RepositoryDiffTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/data/WriteSerializationTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/domain/CreateEntryTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/domain/DayProjectionTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/domain/DaysIndexTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/domain/EntryUseCasesTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/domain/MonthCalendarTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/domain/RecentNamesTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/domain/UseCaseFixture.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/ui/ContinuityTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/ui/DayViewTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/ui/DiscardPanelTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/ui/FileSwitchRaceTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/ui/FilterUiTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/ui/FormatFixAllTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftHandedTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/ui/LeftPanelSelectionTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/ui/NavPaneTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/ui/PaneLayoutTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/ui/SettingsScreenTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/ui/TwoPaneLayoutTest.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/Action.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/Actions.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/action/ConflictResolver.kt"
  - "core/src/main/kotlin/dev/tonatiuham/dotmark/core/writer/FixEdits.kt"
  - "core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixAllActionTest.kt"
  - "core/src/test/kotlin/dev/tonatiuham/dotmark/core/FixAllTest.kt"
  - "gradle/libs.versions.toml"
covered_digest: "v4:sha256:2424eedae4b04ad1d6b01600f762d46e5747c2d04b8950bc5fbe290ceac31265"
behavior_unverified: 0
overrides_applied: 1
overrides:
  - must_have: "Unfolded, the app shows two panels with a fixed 1/3 to 2/3 proportion. The left panel holds Screens, Tags, Dates (a dimmed month calendar, a tap opens that day) and Recent files; the right panel shows the selection; the rail is in the left panel and + is in the right panel (ADR-211)."
    reason: "Gap G-05-1: on the physical Z Fold the panel rail (C-04) overlaps the Fechas calendar, so a tap on some day cells lands on Configuración; InnerScreenInstrumentedTest.aDayFromFechasAndTheCircleOfItsFirstTaskCompleteOnlyThatLine fails 3/3 (4 of 5 device tests pass). Not fixed in Phase 5. The user chose to carry it to phase 5.1, which removes the rail from the panel and must make that device test pass again. Recorded in ADR-220, 05-UAT.md test 4 (disposition: carried) and .planning/phase-5.1-request.md «Carried from Phase 5». Everything else in the truth is proven by the JVM suite."
    accepted_by: "user (Phase 5 UAT, ADR-220)"
    accepted_at: "2026-12-08T00:00:00Z"
re_verification:
  previous_status: passed
  previous_score: "3/3 roadmap success criteria verified in code and tests (artifacts 42/42, key links 30/30; 1 non-inferable frame-budget truth abstained)"
  reason: "Stale fingerprint: the UAT closure commit dbf510f changed covered spec files (.spec/03, 04, 14, decisions) and added 05-UAT.md. No app/ or core/ file changed since 88125e4."
  gaps_closed:
    - "HC-1 / SC-06 physical hinge continuity: pass (05-UAT.md test 1)"
    - "HC-2 / SC-07 thumb reach: pass (05-UAT.md test 2)"
    - "HC-3 / A5 frame budget: accepted as measured (ADR-220; ADR-218 marked modified)"
    - "Pending readings ADR-207, ADR-212, ADR-215, ADR-216, ADR-219: confirmed without changes (ADR-220)"
    - "Spec 14 §8 open question: resolved yes (ADR-221), moved to §8 Resueltas"
  gaps_remaining: []
  regressions: []
deferred:
  - truth: "G-05-1: InnerScreenInstrumentedTest passes 5 of 5 on the device (a day tapped in the Fechas calendar opens that day; nothing floats over the panel)"
    addressed_in: "Phase 5.1 (Liquid Glass navigation redesign; not yet inserted in ROADMAP.md)"
    evidence: ".planning/phase-5.1-request.md «Carried from Phase 5»: «Gap G-05-1 (must be fixed in 5.1) ... Phase 5.1 must make this device test pass again (nothing may float over the sidebar).» User decision recorded in ADR-220 and 05-UAT.md test 4."
  - truth: "ADR-221: the «Problemas de formato» list closes when «Corregir todo» or a heading fix is discarded, so the «Ver qué pasó» notice is visible"
    addressed_in: "Phase 5.1 (not yet inserted in ROADMAP.md)"
    evidence: ".planning/phase-5.1-request.md «Carried from Phase 5»: «Implement it in 5.1 with a test»; spec 14 §6 and spec 03 §3.9 both say «Aún no implementado ... fase 5.1»; ADR-221 «No está implementado en la fase 5»."
---

# Phase 5: Inner Screen Verification Report

**Phase Goal:** On the unfolded Z Fold the app uses the width with two panels, and folding or unfolding the phone keeps the user exactly where they were; left-handed users get the mirrored layout.
**Verified:** 2026-12-09T01:27:14Z
**Status:** passed. The user accepted the phase with one known device gap, G-05-1, which is carried to phase 5.1 by user decision (override and deferral below).
**Re-verification:** Yes. The previous report (commit 88125e4, plus its "Device re-run" and "UAT closure" addenda) became stale after the UAT closure commit dbf510f.

## What changed since the previous verification

Command: `git diff 88125e4..HEAD --stat`. HEAD is `dbf510f`. Ten files changed, all documentation. **No file under `app/`, `core/` or `gradle/` changed** (`git diff 88125e4..HEAD --name-only -- app core gradle` is empty), so the code evidence from the previous run still applies. It was re-checked anyway (see Regression checks).

| File | Change | Consistent with ADR-220/221 and the user's answer? |
|------|--------|-----------------------------------------------------|
| `.planning/REQUIREMENTS.md` | SC-06 and SC-07 changed from `[ ]`/Pending to `[x]`/Complete | Yes. 05-UAT.md tests 1 and 2 pass |
| `.spec/00-overview.md` | §5 hinge and thumb-reach criteria ticked "(UAT de la fase 5, 2026-12-08)"; date updated | Yes |
| `.spec/decisions.md` | ADR-207, 212, 215, 216 and 219: the "Pendiente de confirmación" marks were replaced by "Confirmada(s) por el usuario el 2026-12-08 ... (ADR-220), sin cambios". ADR-218 now says "Modificada por ADR-220". New ADR-220 (UAT closure) and ADR-221 (the list closes on a discarded fix) | Yes. ADR-220 states plainly that it is the orchestrator's reading of «Confirmo todo, ya puedes empezar con 5.1», not an item-by-item answer from the user. It keeps G-05-1 explicitly "no se da por corregido" and leaves spec 02 `packageScope` and the spec 01 touch-target criterion uncovered |
| `.spec/14-foldable-layout.md` | §6 has a new row for ADR-221 marked **«Aún no implementado» ... fase 5.1**. The §8 question moved to "Resueltas"; §8 now reads "Ninguna por ahora" | Yes (CLAUDE.md rule 5: the resolved question moved to its section) |
| `.spec/03-markdown-format.md` | §3.9 has a new bullet for ADR-221 marked "Aún no implementado: se hace en la fase 5.1" | Yes |
| `.spec/04-file-sync.md` | ADR-219 changed from "pendiente de confirmación" to "confirmado por el usuario el 2026-12-08" | Yes |
| `.planning/phases/05-inner-screen/05-UAT.md` | New file: 6 tests, 5 pass and 1 issue (test 4 = G-05-1, disposition "carried to phase 5.1"). It records the verbatim user sentence and that the per-item results are the orchestrator's reading | Yes |
| `05-VALIDATION.md` | A5 accepted; the device row shows ⚠️ 4/5 (G-05-1, carried); HC-1 and HC-2 pass | Yes |
| `.planning/phase-5.1-request.md` | New section "Carried from Phase 5": G-05-1 (must be fixed in 5.1, with the device test passing again) and ADR-221 (implement it with a test; update spec 14 §6 and 03 §3.9) | Yes |

A grep finds no remaining "pendiente(s) de confirmación" mark for ADR-207/212/215/216/219 in `.spec/`. Two hits remain in decisions.md, at lines 925 and 963. Both are historical narrative ("quedaron pendientes ... y el usuario las confirmó"), not open marks.

## Goal Achievement

### Observable Truths (ROADMAP success criteria)

| # | Truth | Status | Evidence |
|---|-------|--------|----------|
| 1 | Unfolded, two panels at a fixed 1/3 to 2/3. The left panel holds Screens (ritual with "✓ hecho hoy"), Tags (a tap filters), Dates (a dimmed month calendar where a tap opens that day) and Recent files (by name; a tap switches the file). The right panel shows the selection, and settings open there. The rail is in the left panel and "+" is in the right panel (ADR-211). | ✓ PASSED (override) | **Code and JVM:** unchanged since 88125e4 and all green in this run. TwoPaneLayoutTest 12, NavPaneTest 47, DayViewTest 12, MonthCalendarTest 12, RecentNamesTest 12, LeftPanelSelectionTest 37, PaneLayoutTest 5. `AppRoot.kt:146-162` still wires `railInPanel = showNav` and `NavPaneHost(..., showRail = railInPanel, railSide = thumbSide.opposite())`. **Device:** G-05-1. The panel rail overlaps the Fechas calendar, and `InnerScreenInstrumentedTest.aDayFromFechasAndTheCircleOfItsFirstTaskCompleteOnlyThatLine` (still present at line 181, unchanged) failed 3/3 on the Z Fold. Without the user's decision this truth would be FAILED on the device. Override: carried to phase 5.1 by user decision (ADR-220, 05-UAT.md test 4, phase-5.1-request.md). |
| 2 | Folding or unfolding keeps the current screen, scroll position, selection, active filter and any open sheet. Closing returns to one panel with what was in the right panel. A swipe in progress is cancelled without writing. If the left-panel selection disappears, the app returns to Pendientes without a filter. | ✓ VERIFIED | ContinuityTest 21/21 green in this run. Single `key("content")` site in `AdaptiveRoot`; the vanish rule is covered by LeftPanelSelectionTest. **Physical hinge (SC-06): pass in the user's UAT** (05-UAT.md test 1, ADR-220). |
| 3 | Left-handed mode moves "+", the rail, the menu side and the ritual buttons to the left on the outer screen. On the inner screen the panels mirror, the rail goes with the panel to the right, and "+" sits at the bottom left of the content pane (ADR-211). | ✓ VERIFIED | LeftHandedTest 20/20 and RitualScreenTest 13/13 green in this run; the positions and 48 dp targets are unchanged. **Thumb reach (SC-07): pass in the user's UAT** (05-UAT.md test 2, ADR-220). |

**Score:** 3/3 truths (2 verified, 1 passed by override). No truth is PRESENT_BEHAVIOR_UNVERIFIED. The non-inferable 05-09 frame-budget truth (`verification: backstop`) was abstained before. It is now resolved by explicit human evidence: the user accepted the measured cost (ADR-220, 05-UAT.md test 3).

### Deferred Items

| # | Item | Addressed In | Evidence |
|---|------|-------------|----------|
| 1 | G-05-1: panel rail over the Fechas calendar; device test 5/5 | Phase 5.1 | phase-5.1-request.md «Carried from Phase 5»; ADR-220; 05-UAT.md test 4 |
| 2 | ADR-221: the format list closes on a discarded fix (decided, not implemented) | Phase 5.1 | phase-5.1-request.md; spec 14 §6 and spec 03 §3.9 marked «Aún no implementado» |

Both items were carried by explicit user decision. **Phase 5.1 does not yet exist in `.planning/ROADMAP.md`**; it lives only in `.planning/phase-5.1-request.md`. The deferral is documented, but it is not tracked by the roadmap until phase 5.1 is inserted. The orchestrator should insert phase 5.1 (for example with `/gsd-phase`) and carry these two items into its success criteria. This is a ⚠️ warning, not a blocker.

### Regression checks (re-verification)

| Check | Command | Result | Status |
|-------|---------|--------|--------|
| Plan artifacts | `gsd-tools query verify.artifacts` on 05-01..05-17 | 42/42, every plan exit 0 | ✓ PASS |
| Plan key links | `gsd-tools query verify.key-links` on 05-01..05-17 | 30/30, every plan exit 0 | ✓ PASS |
| Full JVM suite (run once, forced) | `./gradlew :core:test --rerun :app:testDebugUnitTest --rerun` | BUILD SUCCESSFUL, exit 0. Fresh JUnit XML (written 2026-12-09T01:26Z): core 338 + app 853 = **1191 tests, 0 failures, 0 errors, 0 skipped** | ✓ PASS |
| Phase test classes | same run, JUnit XML | ContinuityTest 21, TwoPaneLayoutTest 12, NavPaneTest 47, LeftHandedTest 20, LeftPanelSelectionTest 37, DayViewTest 12, PaneLayoutTest 5, MonthCalendarTest 12, RecentNamesTest 12, FormatFixAllTest 10, FileSwitchRaceTest 3, SettingsScreenTest 23, ArchitectureGuardTest 9, ActiveFileGuardTest 6, RitualScreenTest 13, FixAllTest 12, FixAllActionTest 9; all 0 failures | ✓ PASS |
| Device suite | `am instrument ... InnerScreenInstrumentedTest` | Not re-run here (no phone over adb, and no code changed). The last device result is 4/5 (G-05-1), from the device re-run below | Carried (override) |

### Required Artifacts

Unchanged since the previous run, and re-confirmed by `verify.artifacts` (42/42): PaneLayout, AdaptiveRoot, NavPane, DatesCalendar/MonthCalendar, ThumbSide, Projections `day()`/DaysIndex/DateLabel, RecentNames, FixEdits/Action/Actions/ConflictResolver, FormatFixes, InnerScreenInstrumentedTest. Spec 14 is "Implementado" (2026-12-08), all its §7 criteria are ticked, and §8 now has no open questions. decisions.md contains ADR-181..221.

### Key Link Verification

All 30 plan key links are WIRED (`verify.key-links`, exit 0 for every plan). The hand-traced links from the previous run still hold, because no code changed: MainActivity → AppRoot → AdaptiveRoot/NavPaneHost → AppViewModel → FileRepository.

### Data-Flow Trace (Level 4)

Unchanged from the previous run: panelTags, daysIndex, recentFiles/activePath and the `Screen.Day` content all flow from `repository.state`. The tests that prove it are green in this run.

### Probe Execution

No `scripts/*/tests/probe-*.sh` is declared or present for this phase.

### Requirements Coverage

| Requirement | Description | Status | Evidence |
|-------------|-------------|--------|----------|
| LAY-04 | Two panels at 1/3 and 2/3, left-panel sections, rail in the panel, vanish rule | ✓ SATISFIED (with G-05-1 carried) | Truth 1; REQUIREMENTS `[x]`. The device calendar tap gap is deferred to 5.1 |
| LAY-05 | Continuity across open and close, swipe cancelled | ✓ SATISFIED | Truth 2; ContinuityTest; UAT test 1 |
| LAY-06 | Left-handed mirror on both screens (ADR-211) | ✓ SATISFIED | Truth 3; LeftHandedTest, RitualScreenTest |
| SC-06 | Open and close keep screen, scroll, selection | ✓ SATISFIED | 05-UAT.md test 1 pass. REQUIREMENTS `[x]`/Complete and 00-overview §5 `[x]`, consistent |
| SC-07 | Main actions within thumb reach for both thumbs | ✓ SATISFIED | 05-UAT.md test 2 pass. REQUIREMENTS `[x]`/Complete and 00-overview §5 `[x]`, consistent |
| EDIT-04 (amended) | «Corregir todo»: one confirmed, verified, all-or-nothing write (ADR-210) | ✓ SATISFIED | FixAllTest, FixAllActionTest, FormatFixAllTest green. ADR-221 (closing the list on a discard) is a later decision, deferred to 5.1 |
| SET-02 (amended) | Recents by file name, with the folder on collisions (ADR-209) | ✓ SATISFIED | RecentNamesTest, SettingsScreenTest, NavPaneTest green |

There are no orphaned requirements. REQUIREMENTS maps only LAY-04/05/06 and SC-06/07 to Phase 5.

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
|------|------|---------|----------|--------|
| Spec diffs 88125e4..HEAD | - | TBD/FIXME/XXX/TODO | none found | - |
| `.planning/ROADMAP.md` | - | Deferral target "Phase 5.1" not inserted yet | ⚠️ Warning | The G-05-1 and ADR-221 deferrals are documented only in phase-5.1-request.md until the phase is inserted |
| 05-UAT.md / ADR-220 | - | The per-item UAT results are the orchestrator's reading of one sentence | ℹ️ Info | This is disclosed openly in both files. No action unless the user disputes a reading |
| `.spec/01-design.md:281`, `.spec/02-architecture.md:117` | - | Touch-target and `packageScope` criteria are still unticked | ℹ️ Info | These are cross-phase criteria, not Phase 5 requirements, and ADR-220 explicitly leaves them as they were |

### Human Verification Required

None open. The six items from the previous run were closed in 05-UAT.md:
- Items 1–3 and 5–6 pass.
- Item 4 (device re-run) is an issue that is carried to 5.1.

### Gaps Summary

No unaccounted gaps. The one known defect is G-05-1: the panel rail overlaps the Fechas calendar on the device, and 1 of 5 device tests fails. It is not fixed. It is carried to phase 5.1 by explicit user decision, recorded as an override with deferral evidence. ADR-221 is decided but not implemented, and it is also carried to 5.1. The specs mark it «Aún no implementado» in both places.

`passed` here means «accepted by the user with this known, documented device gap», not «no defects». The one warning is that phase 5.1 still has to be inserted into ROADMAP.md so the deferral is tracked.

---

_Verified: 2026-12-09T01:27:14Z_
_Verifier: Claude (gsd-verifier)_

## History: device re-run after the review fixes (2026-12-08, Z Fold SM-F971B, unfolded portrait)

- `InnerScreenInstrumentedTest` on the current build: **4/5 pass**. When run folded first (window 475 dp), 5/5 failed on the 600 dp precondition, as expected; that is not a defect.
- **Fails 3/3:** `aDayFromFechasAndTheCircleOfItsFirstTaskCompleteOnlyThatLine`. A temporary diagnostic (not committed) showed that after the tap on the day-1 cell the screen is `Settings`. The panel rail (05-17, C-04, ADR-211 Q3) sits over the "Fechas" calendar, so the tap at the cell's centre lands on "Configuración". This is not a regression of the review fixes. It depends on the rail having reappeared after the panel scroll (ADR-166), which is why 05-09 passed. It matches the user's own report for phase 5.1 ("la cápsula tapa el calendario, los días 1 y 7 quedan ocultos").
- **Gap:** the panel rail overlaps calendar cells (C-04 placement). The user chose phase 5.1, which removes the rail from the panel (request D6/D7, "nada debe quedar encima de ella").

## History: UAT closure (2026-12-08)

The user closed every human item with «Confirmo todo, ya puedes empezar con 5.1». The per-item results are the orchestrator's reading; see `05-UAT.md`, ADR-220 and ADR-221.

- HC-1 / SC-06 and HC-2 / SC-07: pass.
- HC-3 (A5 frame budget): accepted as measured.
- Pending readings of ADR-207, ADR-212, ADR-215, ADR-216 and ADR-219: confirmed without changes.
- Spec 14 §8 open question: answered yes (ADR-221), not implemented, carried to 5.1.
- Device re-run: 4 of 5 pass. **G-05-1 is NOT fixed.** By user decision it is carried to phase 5.1, which must make that device test pass again.
- Still open and not covered by the confirmation: the spec 02 R8 `packageScope` item and the spec 01 touch-target criterion.

## History: initial verification (2026-12-08T16:50:17Z, commit 88125e4)

Status `human_needed` → `passed` after the UAT. 3/3 roadmap criteria were verified in code and tests, with artifacts 42/42, key links 30/30, 1191 tests green and 16/16 CONTEXT decisions honored. Six human items were raised: HC-1 hinge, HC-2 thumb reach, HC-3 A5 frame budget, the device re-run, the pending ADR readings, and the spec 14 §8 question. All six are now closed as described above.
