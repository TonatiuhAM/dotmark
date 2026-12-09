---
phase: 05-inner-screen
verified: 2026-12-08T16:50:17Z
status: passed
score: 3/3 roadmap success criteria verified in code and tests (artifacts 42/42, key links 30/30; 1 non-inferable frame-budget truth abstained)
covered_files:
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
covered_digest: "v4:sha256:471d9818889bd18dba799e2b4a970c64d67c5413cfa6a18b72044ab4f523e325"
behavior_unverified: 0
overrides_applied: 0
decision_coverage:
  honored: 16
  total: 16
  not_honored: []
human_verification:
  - test: "HC-1 fold/unfold continuity on the physical hinge (SC-06). On a copy of the journal outside Syncthing: unfolded, scroll Pendientes to the middle, filter by a tag from the panel, fold, check, unfold; repeat with a day opened from the calendar, with the composer open and text typed, with the ritual mid-queue, and with a swipe held while folding."
    expected: "Same screen, scroll position, panel selection, filter and open sheet (with its text) after each fold and unfold; folded, the day view and the sheet fill the width; the ritual shows the same card; the held swipe is cancelled and the copy is byte-unchanged."
    why_human: "The physical hinge and its Activity recreation cannot be driven from the JVM; ContinuityTest (21 tests) proves the configuration-change and recreation contract only."
  - test: "HC-2 thumb reach (SC-07). Right hand with Modo zurdo off, then left hand with Modo zurdo on, on the outer and the unfolded inner screen: tap +, the three rail buttons, open the screens menu, and in the ritual tap Migrar and Cancelar with the holding thumb only."
    expected: "Every control reachable without changing grip; inner screen mirrored in left-handed mode (content left, panel and rail right, + bottom-left of the content)."
    why_human: "Ergonomic judgment; LeftHandedTest proves positions and 48 dp targets, not reach."
  - test: "HC-3 frame-budget decision (assumption A5, ADR-218). Read the 12-run table in 05-09-SUMMARY (p90 8.9 to 10.9 ms vs the ADR-103 inner baseline of 8.8 ms and the 8.33 ms budget at 120 Hz)."
    expected: "The user accepts the cost, asks for a Perfetto pass, or decides a change to the glass or the content list; the glass stays unchanged until then."
    why_human: "Non-inferable (backstop) truth: whether a measured cost above the baseline is acceptable is the user's decision."
  - test: "Re-run the Z Fold device suite on the current build: adb shell am instrument -w -e class dev.tonatiuham.dotmark.ui.InnerScreenInstrumentedTest (unfolded, portrait)."
    expected: "OK (5 tests)."
    why_human: "The last device pass (05-09) predates the review fixes, which changed FileRepository.write (CR-01) and AppViewModel; the androidTest APK was compiled after the fixes but not run on a device, and a device run needs the phone over adb."
  - test: "Confirm or amend the pending planning readings and executor decisions: ADR-207 (a)-(e), ADR-212 (R1-R8 and the uncovered parts of readings d, e, f), ADR-215 (tapping the only included tag clears the filter; panel tag remembered one at a time), ADR-216 (with the screens menu open a panel tap only closes the menu), ADR-219 (WR-04 sentence «Las líneas siguen igual, pero lo que las rodea cambió, así que la corrección ya no sería la misma.»)."
    expected: "Each reading confirmed or changed by the user; the 'Pendiente(s) de confirmación del usuario' marks removed or the specs amended accordingly."
    why_human: "CLAUDE.md rules 3, 4 and 6: readings the user has not approved are not decisions."
  - test: "Answer the open question in spec 14 §8: when «Corregir todo» (or a heading fix) is discarded, should the «Problemas de formato» list close so the notice with «Ver qué pasó» is visible, or stay open as today?"
    expected: "A user decision recorded as an ADR and in spec 14/03, or the question kept open for a later phase."
    why_human: "Open UX question; CLAUDE.md rule 4 forbids deciding it in code."
---

# Phase 5: Inner Screen Verification Report

**Phase Goal:** On the unfolded Z Fold the app uses the width with two panels, and folding or unfolding the phone keeps the user exactly where they were; left-handed users get the mirrored layout.
**Verified:** 2026-12-08T16:50:17Z
**Status:** passed (user UAT 2026-12-08; gap G-05-1 carried to phase 5.1 by user decision)
**Re-verification:** No, initial verification

Evidence was gathered from the code in this worktree (branch `gsd/phase-03-context`, HEAD `fd605b2`) and from a fresh forced test run (`./gradlew :core:test --rerun :app:testDebugUnitTest --rerun`, exit 0): **1191 tests, 0 failures, 0 errors, 0 skipped** (core 338, app 853). That matches the 05-REVIEW-FIX claim. SUMMARY claims were not used as evidence.

## Goal Achievement

### Observable Truths (ROADMAP success criteria)

| # | Truth | Status | Evidence |
|---|-------|--------|----------|
| 1 | Unfolded, the app shows two panels with a fixed 1/3 to 2/3 proportion. The left panel holds Screens (ritual with "✓ hecho hoy"), Tags (a tap applies the filter), Dates (a dimmed month calendar with glowing circles, arrows only between months with entries, a tap opens that day) and Recent files (by name, with the folder when names repeat; a tap switches the file). The right panel shows the selection, and settings open there. The rail is in the left panel and "+" is in the right panel (ADR-211). | ✓ VERIFIED | `PaneLayout.paneLayoutFor` uses WindowMetricsCalculator with a 600 x 600 dp threshold, and `MainActivity` calls `AppRoot(viewModel)` with the default `rememberPaneLayout()`. `AdaptiveRoot` uses `NAV_FRACTION = 1/3` and `CONTENT_FRACTION = 2/3`. `NavPaneHost` wires the sections: `screensSection` to `navigate`/`openRitual`, `tagsSection` to `onTagTap`, `datesSection` to `DatesCalendar` to `onDay`, and `recentsSection` to `recentLabels` and `onPanelRecent`. `ContentHost` renders `SettingsHost`, `RitualHost` and `EntriesScreen` (including `Screen.Day`) inside the content slot. `railInPanel = showNav` puts `ActionRail` in NavPane and sets `showRail = !railInPanel` in the content shells. Tests (all green): TwoPaneLayoutTest (12, bounds at 1/3 and 2/3, rail in the panel, + in the content pane, bytes unchanged after a panel tap), NavPaneTest (47), DayViewTest (12), MonthCalendarTest (12), RecentNamesTest (12), LeftPanelSelectionTest (37, including the vanish rule to Pendientes without a filter), PaneLayoutTest (5). |
| 2 | Folding or unfolding keeps the current screen, scroll position, selection, active filter and any open sheet. Closing returns to one panel with what was in the right panel. A swipe in progress is cancelled without writing. If the left-panel selection disappears, the app returns to Pendientes without a filter. | ✓ VERIFIED (JVM contract); physical hinge to human | `AdaptiveRoot` has a single `key("content")` call site (grep: one occurrence in main) and composes in a fixed order independent of `thumbSide`. ContinuityTest (21 tests) flips `paneLayout` across `StateRestorationTester.emulateSavedInstanceStateRestore()`. It covers scroll, composer text, the edit, filter and time sheets, "Ver qué pasó", the menu, the day view and its selection when unfolded, the calendar month, the filter and group mode per screen, left-handed mode, the ritual card, the undo stack, and a held swipe that writes nothing (byte compare plus an empty undo stack). The vanish rule is covered by `LeftPanelSelectionTest#aDayThatVanishesFromTheFileReturnsToPendientesWithoutAFilterAndWritesNothing` and `#aTagSetByAPanelTapThatVanishesReturnsToPendientesWithoutAFilter`. The physical hinge (SC-06) is a human item. |
| 3 | Left-handed mode moves "+", the rail, the menu side and the ritual buttons to the left on the outer screen. On the inner screen the panels mirror, the rail goes with the panel to the right, and "+" sits at the bottom left of the content pane (ADR-211). | ✓ VERIFIED (positions); thumb reach to human | `thumbSideOf(settings.leftHanded)` is read in `AppRoot` and passed explicitly (no CompositionLocal and no LayoutDirection; grep is clean). `AdaptiveRoot` aligns the nav pane to `CenterEnd` for `ThumbSide.Start`, and the panel rail uses `thumbSide.opposite()`. LeftHandedTest (20 tests) asserts bounds for each case: outer-screen + and rail at the bottom start with 48 dp targets, the menu from the start edge, the ritual order Migrar/Cancelar/Hecha with Salir at the top end, inner-screen panes mirrored at 2/3 and 1/3, the rail in the end half of the panel, + in the start half of the content pane, unchanged swipe directions, and an immediate toggle without restart. Thumb reach (SC-07) is a human item. |

**Score:** 3/3 roadmap success criteria verified in code and tests. No truth is in PRESENT_BEHAVIOR_UNVERIFIED (every behavior-dependent claim has a passing named test). One non-inferable plan truth abstained as `insufficient_spec`: the 05-09 frame budget on the real file, `verification: backstop`. It is routed to human verification.

All plan-level must_haves from 05-01..05-17 were also checked with `verify.artifacts` and `verify.key-links`: **artifacts 42/42, key links 30/30**. The change requests C-01..C-04 are implemented:
- C-01 calendar: `MonthCalendar.kt`, `DatesCalendar.kt`
- C-02 names: `RecentNames.recentLabels`, used in both SettingsScreen and NavPane
- C-03 «Corregir todo»: `FixEdits.fixAll`, `BatchAction`/`FIX_ALL` with an `is BatchAction` branch in ConflictResolver, `FixAllConfirm`, and `AppViewModel.onConfirmFixAll` calling `entryUseCases.fixAll`
- C-04 rail in the panel: `railInPanel`, `Shell.showRail`, `ThumbSide.opposite`

### Required Artifacts

| Artifact | Expected | Status | Details |
|----------|----------|--------|---------|
| `ui/layout/PaneLayout.kt` | pure pane classifier + WindowManager read | ✓ VERIFIED | `paneLayoutFor`, `rememberPaneLayout` via `WindowMetricsCalculator`; used by AppRoot default param |
| `ui/layout/AdaptiveRoot.kt` | two-pane host, fixed content slot, mirror | ✓ VERIFIED | single `key("content")`, 1/3 and 2/3, alignment by ThumbSide |
| `ui/layout/NavPane.kt` | glass left panel with 4 sections and the rail | ✓ VERIFIED | 439 lines; sections and rail wired to AppViewModel; inert under overlays, including `contentOverlayOpen` (WR-03) |
| `ui/layout/DatesCalendar.kt`, `domain/projection/MonthCalendar.kt` | C-01 calendar | ✓ VERIFIED | `DatesCalendar(` called from `datesSection`; `initialMonth`/`monthWeeks` used |
| `ui/layout/ThumbSide.kt` | handedness, opposite side, origins | ✓ VERIFIED | used by AppRoot, AdaptiveRoot, Shell, ScreensMenu, RitualScreen, Sheets |
| `domain/projection/Projections.kt` `day()`, `DaysIndex.kt`, `DateLabel.kt` | day view and days index | ✓ VERIFIED | AppViewModel uses `Projections.day(`; `daysIndex` emits `DatesIndex(path, months)` |
| `domain/RecentNames.kt` | C-02 labels | ✓ VERIFIED | used by SettingsScreen and NavPane |
| `core/.../writer/FixEdits.kt`, `action/Action.kt`, `Actions.kt`, `ConflictResolver.kt` | C-03 batch | ✓ VERIFIED | FixAllTest 12, FixAllActionTest 9 green |
| `ui/sheets/FormatFixes.kt` | "Corregir todo" + FixAllConfirm | ✓ VERIFIED | FormatFixAllTest 10 green |
| `androidTest/.../InnerScreenInstrumentedTest.kt` | device E2E | ✓ VERIFIED (exists, compiled) | `OK (5 tests)` recorded in 05-09 before the review fixes; see the human item about the re-run |
| `.spec/decisions.md` ADR-181..219 | decisions recorded | ✓ VERIFIED | 39 ADR headings in range 181..219 |
| `.spec/14-foldable-layout.md` | Estado Implementado, criteria ticked | ✓ VERIFIED | Estado Implementado 2026-12-08; all 8 §7 criteria `[x]` |

### Key Link Verification

All 30 plan key links are WIRED (`verify.key-links`, exit 0 per plan). I also traced these by hand:

| From | To | Via | Status |
|------|----|-----|--------|
| MainActivity | AppRoot | `AppRoot(viewModel)` with default `rememberPaneLayout()` | WIRED |
| AppRoot | AdaptiveRoot / NavPaneHost | `showNav = paneLayout == TWO && hasFile`, `railInPanel = showNav`, `railSide = thumbSide.opposite()` | WIRED |
| NavPaneHost | AppViewModel | `navigate`, `openRitual`, `onTagTap`, `onDay`, `onPanelRecent`, `removeRecent`, `openMenu`, `openFilter`, `openSettings` | WIRED |
| AppViewModel | FileRepository | writes carry `plannedOn` (CR-01); `ActiveFileGuardTest` and `FileSwitchRaceTest` green | WIRED |

### Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
|----------|---------------|--------|--------------------|--------|
| NavPane Tags | `panelTags` | `repository.state` mapped to the file's available tags | Yes (`panelTagsListsTheAvailableTagsAlphabeticallyAndFollowsAnExternalEdit`) | ✓ FLOWING |
| NavPane Fechas | `daysIndex` | `daysWithEntries(model)` in the same transform as `Loaded.path` | Yes (`theDaysIndexIsTheDaysWithEntriesOfTheLoadedFileAndFollowsAnExternalEdit`) | ✓ FLOWING |
| NavPane Recents | `recentFiles`, `activePath` | repository recents and `activePathOf(state)` | Yes (`theActivePathOfTheAppAndTheSettingsViewModelsAgree...`) | ✓ FLOWING |
| Day view | `content` for `Screen.Day` | `Projections.day(model, date)` | Yes (`navigatingToADayShowsTheRowsOfTheDayProjectionInFileOrder`) | ✓ FLOWING |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
|----------|---------|--------|--------|
| Full JVM suite (run once, forced) | `./gradlew :core:test --rerun :app:testDebugUnitTest --rerun` | BUILD SUCCESSFUL; XML totals 338 + 853 = 1191, 0 failures, 0 errors, 0 skipped | ✓ PASS |
| Phase test classes | JUnit XML of the same run | ContinuityTest 21, TwoPaneLayoutTest 12, NavPaneTest 47, LeftHandedTest 20, LeftPanelSelectionTest 37, DayViewTest 12, PaneLayoutTest 5, MonthCalendarTest 12, RecentNamesTest 12, FormatFixAllTest 10, FileSwitchRaceTest 3, SettingsScreenTest 23, FixAllTest 12, FixAllActionTest 9, ArchitectureGuardTest 9, all 0 failures | ✓ PASS |
| Device suite on the Z Fold | `am instrument ... InnerScreenInstrumentedTest` | Not run here (needs the phone over adb) | ? SKIP, routed to human |

### Probe Execution

No `scripts/*/tests/probe-*.sh` is declared or present for this phase. `measure-frames.sh` is a device measurement procedure, not a pass/fail probe, and it needs adb, so its result is the human A5 decision.

### Requirements Coverage

| Requirement | Source Plans | Description | Status | Evidence |
|-------------|--------------|-------------|--------|----------|
| LAY-04 | 01,02,03,04,05,07,09,10,11,12,13,15,17 | Two panels at 1/3 and 2/3, left-panel sections, rail in the panel, vanish rule | ✓ SATISFIED | Truth 1; REQUIREMENTS `[x]` |
| LAY-05 | 01,02,08,09,10,11 | Continuity across open and close, swipe cancelled, state survives config changes | ✓ SATISFIED (JVM) | Truth 2; ContinuityTest |
| LAY-06 | 02,06,09,10,11,12 | Left-handed mirror on both screens (ADR-211) | ✓ SATISFIED | Truth 3; LeftHandedTest, RitualScreenTest |
| SC-06 | 01,08,09,10 | Open and close keep screen, scroll, selection | ? NEEDS HUMAN | JVM contract proven; physical hinge pending (REQUIREMENTS stays Pending, overview criterion unticked, which is correct) |
| SC-07 | 06,09,10,11 | Main actions within thumb reach for both thumbs | ? NEEDS HUMAN | Positions and 48 dp proven; reach is ergonomic (stays Pending, which is correct) |
| EDIT-04 (amended) | 10,11,12,14,16 | «Corregir todo»: one confirmed, verified write, only fixed lines change (ADR-210) | ✓ SATISFIED | FixAllTest, FixAllActionTest, EntryUseCasesTest, FormatFixAllTest; spec 03 §7 and testing.md §4.3 ticked |
| SET-02 (amended) | 10,11,12,13 | Recents show the file name, with the folder on collisions (ADR-209) | ✓ SATISFIED | RecentNamesTest, SettingsScreenTest, NavPaneTest; spec 15 §7 ticked |

All 7 IDs appear in plan frontmatter and in REQUIREMENTS.md. No orphaned requirement: REQUIREMENTS maps only LAY-04/05/06 and SC-06/07 to Phase 5, and EDIT-04 and SET-02 are Phase 2 and Phase 4 requirements amended here.

### Decision Coverage

`check.decision-coverage-verify`: **16/16** CONTEXT.md decisions honored by shipped artifacts. The change requests C-01..C-04 are traced above.

### Test Quality Audit

| Test File | Linked Req | Active | Skipped | Circular | Assertion Level | Verdict |
|-----------|-----------|--------|---------|----------|-----------------|---------|
| ContinuityTest | LAY-05, SC-06 | 21 | 0 | No | Behavioral (save/restore flip, byte compare) | OK |
| TwoPaneLayoutTest | LAY-04 | 12 | 0 | No | Value (bounds) + byte compare | OK |
| LeftHandedTest | LAY-06, SC-07 | 20 | 0 | No | Value (bounds, 48 dp) + behavioral (writes) | OK |
| NavPaneTest / LeftPanelSelectionTest / DayViewTest | LAY-04 | 47 / 37 / 12 | 0 | No | Behavioral | OK |
| FixAllTest / FixAllActionTest / FormatFixAllTest | EDIT-04 | 12 / 9 / 10 | 0 | No (expected bytes are hand-written fixtures and one-by-one equivalence) | Value (bytes) | OK |
| RecentNamesTest / SettingsScreenTest | SET-02 | 12 / 23 | 0 | No | Value | OK |

- **Disabled tests on requirements:** 0. The only `assume*` calls are in Phase 4 androidTest files that this phase touched for a signature change.
- **Circular patterns:** 0.
- **Insufficient assertions:** 0.

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
|------|------|---------|----------|--------|
| (all phase main files) | - | TBD/FIXME/XXX/TODO/HACK/placeholder | none found | - |
| `app/src/test/.../ui/NavPaneTest.kt` | 386 | literal `/storage/emulated/0/notas/bullet-journal.md` | ℹ️ Info | A fake `RecentFile` path string used for label computation. It is never opened, so it does not touch the live journal. |
| Device suite | - | last device pass predates the review-fix commits (CR-01 changed `FileRepository.write`) | ⚠️ Warning | Covered by the JVM suite (1191 green, plus ActiveFileGuardTest and FileSwitchRaceTest); re-run on the device is listed under human verification |

### Human Verification Required

#### 1. Fold/unfold continuity on the physical hinge (SC-06, HC-1)
**Test:** Use a journal copy outside Syncthing. Unfolded, do each of these, then fold, check, and unfold: scroll Pendientes and filter by a panel tag; open a day from the calendar; open the composer and type; start the ritual; hold a swipe while folding.
**Expected:** The same screen, scroll, panel selection, filter and open sheet with its text after each change. Folded, the day view and the sheet fill the width. The ritual shows the same card. The held swipe is cancelled and the copy is byte-unchanged.
**Why human:** The physical hinge and Activity recreation cannot be driven from the JVM.

#### 2. Thumb reach (SC-07, HC-2)
**Test:** Right hand with Modo zurdo off, then left hand with Modo zurdo on, on both screens. Tap +, the 3 rail buttons, the screens menu, and Migrar and Cancelar in the ritual, using only the thumb.
**Expected:** Everything is reachable without changing grip, and the mirrored inner layout matches ADR-211.
**Why human:** This is an ergonomic judgment.

#### 3. Frame-budget decision (A5, ADR-218, HC-3)
**Test:** Read the 12-run table in 05-09-SUMMARY: p90 8.9 to 10.9 ms against the ADR-103 baseline of 8.8 ms.
**Expected:** The user accepts the cost, asks for Perfetto, or decides a change. The glass stays unchanged meanwhile.
**Why human:** This is a non-inferable (backstop) truth and the user's decision.

#### 4. Device suite re-run on the post-review build
**Test:** `adb shell am instrument -w -e class dev.tonatiuham.dotmark.ui.InnerScreenInstrumentedTest` on the unfolded Z Fold.
**Expected:** `OK (5 tests)`.
**Why human:** The last device pass came before the review fixes, and a device run needs the phone.

#### 5. Pending user confirmations
**Test:** Confirm or amend:
- ADR-207 (a)-(e)
- ADR-212 (R1-R8 and the uncovered parts of d/e/f)
- ADR-215
- ADR-216
- ADR-219, the WR-04 sentence

**Expected:** Each one is confirmed or changed, and its pending mark is updated.
**Why human:** CLAUDE.md rules 3, 4 and 6.

#### 6. Open UX question, spec 14 §8
**Test:** Decide whether the «Problemas de formato» list should close when «Corregir todo» or a heading fix is discarded, so the «Ver qué pasó» notice is visible.
**Expected:** A recorded decision (ADR), or the question kept open.
**Why human:** CLAUDE.md rule 4.

### Gaps Summary

No gaps. Every roadmap success criterion is implemented, wired, and proven by passing behavioral tests in a fresh forced run: 1191 tests, 0 failures. Every plan artifact and key link checks out (42/42 and 30/30). All seven requirement IDs are accounted for. Spec 14 is "Implementado" with all §7 criteria ticked, and ADR-181..219 are present. SC-06 and SC-07 correctly stay Pending in REQUIREMENTS and unticked in 00-overview until the UAT.

The status is `human_needed` because the physical hinge, thumb reach, the A5 frame-budget decision, a device re-run on the post-review build, the pending ADR confirmations and the spec 14 §8 question all need a person.

The phase 5.1 redesign of the rail placement (`.planning/phase-5.1-request.md`) is out of scope for this verification.

---

_Verified: 2026-12-08T16:50:17Z_
_Verifier: Claude (gsd-verifier)_

## Device re-run after the review fixes (2026-12-08, Z Fold SM-F971B, unfolded portrait)

- `InnerScreenInstrumentedTest` on the current build: **4/5 pass**. Folded first (window 475 dp): 5/5 failed on the 600 dp precondition, as expected; not a defect.
- **Fails 3/3:** `aDayFromFechasAndTheCircleOfItsFirstTaskCompleteOnlyThatLine`. Diagnostic (temporary, not committed): after the tap on the day-1 cell the screen is `Settings`. The panel rail (05-17, C-04, ADR-211 Q3) sits over the "Fechas" calendar, and the tap at the cell's centre lands on "Configuración". It is not a regression of the review fixes; it depends on the rail having reappeared after the panel scroll (ADR-166), which is why 05-09 passed. It matches the user's own report for phase 5.1 ("la cápsula tapa el calendario, los días 1 y 7 quedan ocultos").
- **Gap:** the panel rail overlaps calendar cells (C-04 placement). Fix pending the user's choice: now in Phase 5, or in phase 5.1, which removes the rail from the panel (request D6/D7, "nada debe quedar encima de ella").

## UAT closure (2026-12-08)

The user closed every human item with «Confirmo todo, ya puedes empezar con 5.1» (reading of the orchestrator; see `05-UAT.md` and ADR-220, ADR-221):

- HC-1 / SC-06 and HC-2 / SC-07: pass. HC-3 (A5 frame budget): accepted as measured. Pending readings of ADR-207, ADR-212, ADR-215, ADR-216, ADR-219: confirmed without changes. Spec 14 §8 open question: answered yes (ADR-221), not implemented, carried to 5.1.
- Device re-run: 4 of 5 pass. **G-05-1 (the panel rail overlaps the Fechas calendar; `aDayFromFechasAndTheCircleOfItsFirstTaskCompleteOnlyThatLine` fails 3/3) is NOT fixed.** By user decision it is carried to phase 5.1, which must make that device test pass again. The status `passed` above therefore means «accepted by the user with this known gap», not «no gaps».
- Still open and not covered by the confirmation: the spec 02 R8 `packageScope` item and the spec 01 touch-target criterion.
