---
phase: 06-widget
verified: 2026-12-15T17:03:53Z
status: passed
score: 61/61 must-haves verified
covered_files:
  - ".planning/phases/06-widget/06-01-PLAN.md"
  - ".planning/phases/06-widget/06-01-SUMMARY.md"
  - ".planning/phases/06-widget/06-02-PLAN.md"
  - ".planning/phases/06-widget/06-02-SUMMARY.md"
  - ".planning/phases/06-widget/06-03-PLAN.md"
  - ".planning/phases/06-widget/06-03-SUMMARY.md"
  - ".planning/phases/06-widget/06-04-PLAN.md"
  - ".planning/phases/06-widget/06-04-SUMMARY.md"
  - ".planning/phases/06-widget/06-05-PLAN.md"
  - ".planning/phases/06-widget/06-05-SUMMARY.md"
  - ".planning/phases/06-widget/06-06-PLAN.md"
  - ".planning/phases/06-widget/06-06-SUMMARY.md"
  - ".planning/phases/06-widget/06-07-PLAN.md"
  - ".planning/phases/06-widget/06-07-SUMMARY.md"
  - ".planning/phases/06-widget/06-08-PLAN.md"
  - ".planning/phases/06-widget/06-08-SUMMARY.md"
  - ".planning/phases/06-widget/06-09-PLAN.md"
  - ".planning/phases/06-widget/06-09-SUMMARY.md"
  - ".spec/01-design.md"
  - ".spec/12-widget.md"
  - ".spec/decisions.md"
  - "app/build.gradle.kts"
  - "app/proguard-rules.pro"
  - "app/src/main/AndroidManifest.xml"
  - "app/src/main/java/dev/tonatiuham/dotmark/MainActivity.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/di/AppContainer.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/domain/projection/WidgetTaskRef.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/domain/projection/WidgetTasks.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/AppRoot.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/AppViewModel.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/layout/Shell.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/lists/EntryList.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/lists/HomeBlocks.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/lists/RowHighlight.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/ui/theme/SplashTheme.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/widget/TasksWidget.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/widget/TasksWidgetReceiver.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/widget/TickCallback.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetContent.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetDraw.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetPalette.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetRefresher.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetRequest.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetSizes.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetTick.kt"
  - "app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetTicks.kt"
  - "app/src/main/res/drawable/widget_circle_done.xml"
  - "app/src/main/res/drawable/widget_circle_outline.xml"
  - "app/src/main/res/drawable/widget_plus.xml"
  - "app/src/main/res/values-night/colors.xml"
  - "app/src/main/res/values/colors.xml"
  - "app/src/main/res/values/strings.xml"
  - "app/src/main/res/values/themes.xml"
  - "app/src/main/res/xml/tasks_widget_info.xml"
  - "app/src/test/java/dev/tonatiuham/dotmark/data/ArchitectureGuardTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/domain/WidgetTaskRefTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/domain/WidgetTasksTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/ui/AllFilesAccessEnvironment.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/ui/SplashScreenThemeTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/ui/WidgetHighlightTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/ui/WidgetRequestUiTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/widget/TasksWidgetContentTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetDrawTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetManifestTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetPaletteTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetRefresherTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetRequestTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetStartTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetTickTest.kt"
  - "gradle/libs.versions.toml"
covered_digest: "v4:sha256:16f73b952ada2f048d10ab52ad3c19a2b301be4535f5618b1524cc5109297131"
behavior_unverified: 0
overrides_applied: 5
overrides:
  - must_have: "Tag pills cut mid-pill on the Fold's narrow outer display: visual check on the Fold at 2x3/3x2 with a task carrying 3+ tags"
    reason: "Not seen. The user accepted spec 12's row-content criterion on the JVM tests (TasksWidgetContentTest, WidgetTasksTest). Asked «Solo falta ver en el Fold las tags, el contador de subtareas y el «+N más» del widget (las pruebas automáticas ya los cubren). Tu copia ya no tiene pendientes. ¿Qué hago?», the user answered «Darlo por bueno» (ADR-262, commit b81c36a). Session 2 asked about the tag twice and neither answer names it."
    accepted_by: "user (ADR-262, «Darlo por bueno»)"
    accepted_at: "2026-12-14T21:23:52-06:00"
  - must_have: "On the Z Fold, debug and release, the widget shows, ticks, opens and refreshes as spec 12 says, and the user has answered every check of this plan"
    reason: "Accepted, not observed one by one. The user closed the review with «Ya no quiero mas pruebas, ya porbe todo y funciona PERFECTO, ya cierra la fase». Never observed on the device: the stale tick after an outside edit, a tap on «+N más», whether grouping stays when the hiding filter is cleared, the picker's wording, the launcher's reported sizes, and the debug build after the WidgetDraw fix. One more check was accepted earlier as passed without being run (recorded in 06-08-SUMMARY, Session 2). JVM tests cover the product behaviour in this list, except the launcher's sizes."
    accepted_by: "user (close-out, 06-08-SUMMARY, commit d3f45b5)"
    accepted_at: "2026-12-15T11:00:37-06:00"
  - must_have: "No device check runs unless the active file is the journal copy; the copy changes only where a check ticks a task, and the synced journal is never touched"
    reason: "Attested, not observed by the verifier. 06-08-SUMMARY records that the synced journal was found active during the release outage, that testing stopped with nothing installed or written until the user switched back, and that the copy's hash was the same afterwards; the orchestrator confirms that no test wrote to it. The copy also gained the tasks the user created during the review. The user closed the phase with «Ya no quiero mas pruebas, ya porbe todo y funciona PERFECTO, ya cierra la fase», which does not name this record. Also covers the device-conduct prohibitions of 06-01 and 06-08."
    accepted_by: "user (close-out, 06-08-SUMMARY, commit d3f45b5)"
    accepted_at: "2026-12-15T11:00:37-06:00"
  - must_have: "Every proposed value P-1 to P-16 and the Compact/Regular thresholds are confirmed by the user or changed to the value the user names, with the tests following the change"
    reason: "P-8 (tag pills), P-12 (messages) and P-13 (loading) were never seen; they stay as proposed, built and JVM-tested. Every other value was seen on 2026-12-14 or 2026-12-15 (ADR-262). P-8 was accepted in ADR-262; P-12 and P-13 are accepted on the close-out, not observed: «Ya no quiero mas pruebas, ya porbe todo y funciona PERFECTO, ya cierra la fase»."
    accepted_by: "user (close-out, 06-08-SUMMARY, commit d3f45b5)"
    accepted_at: "2026-12-15T11:00:37-06:00"
  - must_have: "Trampoline activity flash on tick or tap: tick and tap on the Fold; nothing flashes and no extra Recents entry (research Pitfall 5, A15)"
    reason: "Half seen, half changed. Recents: seen, «Solo hay un dotmark». Flash: the user did see one, «Si se nota un pequeño flah blanco que dura menos de 1s, apenas y se ve, pero si sale». The device log ties it to Android's splash screen when MainActivity starts, not to a tick. The user chose «Del color de la app (Recomendado)», whose text says «Android la sigue mostrando, pero sin el golpe blanco» (ADR-263), so a splash screen in the app's colour is the accepted behaviour. With that fix installed the user answered «Ya no quiero mas pruebas, ya porbe todo y funciona PERFECTO, ya cierra la fase»; the new splash is not described case by case."
    accepted_by: "user (ADR-263 and close-out, 06-08-SUMMARY, commit d3f45b5)"
    accepted_at: "2026-12-15T11:00:37-06:00"
re_verification:
  previous_status: human_needed
  previous_score: 56/61
  gaps_closed:
    - "AUTOMATIC colours with the app closed (A10): seen by the user on the Fold on 2026-12-15, «Si se cambia, tarda un poco pero se cambia»"
    - "The other four open truths: closed by overrides on the user's words (accepted, not observed one by one)"
    - "Warnings W1 and W2 of the previous report: fixed in 7ca5541"
  gaps_remaining: []
  regressions: []
---

# Phase 6: Widget Verification Report

**Phase goal:** The user can see and tick off their next pending tasks from the home screen and jump into quick entry without opening the app.
**Verified:** 2026-12-15T17:03:53Z, at HEAD d3f45b5
**Status:** passed
**Re-verification:** Yes. The previous report (073388f) was human_needed, 56/61, with no gaps.

## Verdict in short

The code delivers the goal, and nothing is left for a person to check. The four roadmap success criteria are VERIFIED and WID-01 to WID-03 are satisfied. No gap was found in the code, including the splash screen change made since the last report.

The five truths that were open are closed in two different ways:
- **Seen by the user** in the second Fold session: Automático with the app closed (A10).
- **Accepted by the user, not observed one by one:** the other four. They are `overrides:` entries. The acceptance is the close-out, with the final release installed: «Ya no quiero mas pruebas, ya porbe todo y funciona PERFECTO, ya cierra la fase».

The close-out is an acceptance of the review. It is not evidence that any single unlisted check was run, and this report does not use it for any code claim.

## What changed since 073388f

Code: only the splash screen (ADR-263). Nothing under `widget/`, `domain/`, `di/`, `core/`, `gradle/`, the manifest, the build file or the keep rules changed. The other commits are documentation.

### The splash screen (ADR-263), checked in the code

ADR-263 came after the plans, so it is reported here and not counted in the 61.

| Check | Status | Evidence |
|---|---|---|
| Automático follows the system | ✓ VERIFIED | `Theme.Dotmark` sets `windowBackground` and `windowSplashScreenBackground` to `@color/app_background`: Latte `#EFF1F5` in `values`, Mocha `#1E1E2E` in `values-night`. These equal `LatteBase` and `MochaBase` in `Color.kt`, and the test compares them with the app's own tokens, so a drift fails. SplashScreenThemeTest#theThemeOfTheManifestHasTheBackgroundOfTheModeOfTheSystem |
| Claro and Oscuro are fixed in both system modes | ✓ VERIFIED | `Theme.Dotmark.Light` and `Theme.Dotmark.Dark` use the fixed colours. #theLightAndDarkThemesKeepTheirBackgroundInBothModesOfTheSystem |
| The app gives Android the chosen theme | ✓ VERIFIED | `SplashTheme.kt` calls `splashScreen.setSplashScreenTheme` (`ID_NULL` for Automático) and sets the window background. #inALightSystemEachChosenThemeGoesToAndroidAsItChanges, #inADarkSystem…, #theStoredThemeGoesToAndroidAgainOnEachStart |
| It runs from the start of the activity, not in `onCreate` | ✓ VERIFIED | `repeatOnLifecycle(STARTED)` in `MainActivity.keepSplashTheme` |
| The release build keeps the theme names Android stores | ✓ VERIFIED | `aapt2 dump resources` of the local release APK, built after a2f9a87: `style/Theme.Dotmark.Light` and `.Dark` present by name, with the right colours |
| The phase's links still hold | ✓ VERIFIED | `handOver` (fresh launch only) and `onNewIntent` are unchanged in MainActivity. In the release manifest, Glance's two trampoline activities have their own themes, so `Theme.Dotmark` does not reach them. WidgetRequestUiTest 15/15 |

Android's own limits, listed in ADR-263, remain and are accepted there: with Claro or Oscuro against the system's mode, the first start after the update can still follow the system. They were read in AOSP by the author and not checked here.

## Goal Achievement

The evidence below is carried forward from 073388f. The app code behind it did not change, except MainActivity.kt, and the tests ran again on this HEAD.

### Roadmap success criteria (the contract)

| # | Success criterion | Status | Evidence |
|---|---|---|---|
| SC1 | Glance widget ≥ 2x2, resizable; at most 5 first-level pending tasks, most recent first, scroll; solid panel colour following the app's light or dark theme (ADR-258) | ✓ VERIFIED | `tasks_widget_info.xml`: min/minResize 110dp, `resizeMode="horizontal\|vertical"`, `updatePeriodMillis="0"` (WidgetManifestTest 4/4). `WidgetTasks.contentOf` takes `homeBlocks(Projections.pendientes(..)).pending`, filters to depth 0, `[ ]` and non-context, then `take(5)` (WidgetTasksTest 15/15, which includes order and keys equal to the projection's). `WidgetContent` uses a `LazyColumn` on `palette.panel` = `glassUnderlay`, with the system widget corner radius. WidgetPaletteTest 5/5. The user on the Fold, debug and release: «…se ve bastante bien… redimenación… funciona de maravilla… El color del widget… me encanta»; «Al cambiar el tema se cambia tambien en el widget». |
| SC2 | Ticking the checkbox marks it done without opening the app and the task disappears immediately; a discarded write makes it reappear | ✓ VERIFIED | `Circle` runs `actionRunCallback<TickCallback>` with the encoded `WidgetTaskRef`. `WidgetTick.run` re-finds the anchor on a fresh read, then calls `widgetTaskUseCases.toggleDone`, with a `finally` that removes the key and renders again. WidgetDrawTest#aTapOnTheCircleTicksTheTaskAndTheWidgetNoLongerShowsItWhenTheTapEnds: the file holds `- [x] beta`, and the drawn texts are `[alfa]`. WidgetDrawTest#aTickHasDrawnTheDoneGlyphBeforeItWrites…: the glyph is drawn before the write, and the task is gone at the end. The WidgetTickTest stale cases cover edited, deleted, duplicated, subtask-changed and already-ticked tasks: in each, MISSING is returned, the bytes are unchanged and the renders run `[{key}, {}]`. #whenTheUseCaseThrowsTheTaskStillComesBack holds too. On the device, release: «se muestra la tarea unos segundos marcada y luego desparece». |
| SC3 | "+" opens the composer; task tap opens Pendientes scrolled to the task with a highlight; no permission/file → message and setup; no pending → empty state with "+" | ✓ VERIFIED | `WidgetRequest.Create/Task/Pending/Open` intents go to `MainActivity.handOver`, then `AppViewModel.onWidgetRequest`, which waits for Loaded. `showTask` sets `scrollTarget`, and `AppRoot.rememberWidgetScrollRequest` passes it to `RowHighlight` (180/600/180 ms). The message panel sends `WidgetRequest.Open`, and AppRoot routes NoFile/NoPermission to its setup and access screens (lines 319, 403–407). WidgetRequestUiTest 15/15, WidgetHighlightTest 12/12, and TasksWidgetContentTest 20/20 cover the empty, message and loading states and every target. The user on the device: «Toca el mas si abre el creador… me resalta durante unos segundos la misma»; the empty state (ADR-260): «Los dos funciona perfecto». |
| SC4 | Refresh after any write, on open/return, on file switch, on external change while open; app closed → last known state | ✓ VERIFIED | `AppContainer.create` starts `WidgetRefresher(repository.state, settings, WidgetDraw, ticks)` in the process scope. `AppRoot`'s `ON_RESUME` calls `viewModel.refreshWidget()`. There is no service, alarm, periodic work or `updatePeriodMillis`: grep is empty and the manifest test asserts 0. WidgetRefresherTest 12/12 covers the own write, an external change, a file switch, lost access, theme, accent and showNotes, no push for an invisible change, resume, and a write during a tick. |

### Plan must-have truths

| Plan | Truth (short) | Status | Evidence |
|---|---|---|---|
| 06-01 | Glance 1.2.0 builds with AGP 9.5.3 / Kotlin 2.2.10 / BOM 2026.02.01; debug and release build; runs on the Fold | ✓ VERIFIED | `glance = "1.2.0"`, `work = "2.11.2"`; the gate's `:app:assembleDebug` is green (2551/0 on a2f9a87). On the device, debug and release worked (user verbatim). The release was built with the out-of-repo init script; see Warning W3. |
| 06-01 | Picker «Pendientes» with its description; 2x2, resizes both ways, never below 2x2 | ✓ VERIFIED | WidgetManifestTest#thePickerCopyIsTheApprovedOne and #theProviderIsTwoByTwoResizableBothWays…; resize confirmed by the user. |
| 06-01 | App closed: a placed widget shows first-level `[ ]` tasks in Pendientes order, ≤ 5, scrolls | ✓ VERIFIED | WidgetStartTest 5/5 (cold `ensureStarted`), WidgetTasksTest; user answer to checks a–c. |
| 06-01 | Reads through AppContainer's one repository; `ensureStarted` once; app start unchanged | ✓ VERIFIED | `TasksWidget.provideGlance` calls `container.ensureStarted()`, which runs under a Mutex and only while Loading. ArchitectureGuardTest#repositoryBuiltOnlyInContainer passes. |
| 06-02 | > 5 tasks → 5 rows + overflow N; ≤ 5 → none | ✓ VERIFIED | WidgetTasksTest#withMoreThanFiveOpenFirstLevelTasksTheOverflowIsTheRest, #withExactlyFiveOrNoOpenTasks… |
| 06-02 | Rows carry tags, pending-subtask count, tap ref; 0 → no counter | ✓ VERIFIED | WidgetTasksTest#eachRowCountsItsOpenSubtasksOnly, #aRowsTagsAre…, #everyRowCarriesTheReference… |
| 06-02 | Row key equals the app's Pendientes key, showNotes on or off | ✓ VERIFIED | WidgetTasksTest#eachRowKeyIsTheKeyOfTheSameLineInPendientesForEitherValueOfShowNotes |
| 06-02 | Ref finds a shifted line; finds nothing after an edit, duplicate or subtask change | ✓ VERIFIED | WidgetTaskRefTest 16/16 (linesAddedAbove…, anEdited…, aThirdIdentical…, aSubtaskAdded…, aTaskMoved…) |
| 06-02 | Decode gives the encoded ref or nothing; hostile text round-trips | ✓ VERIFIED | WidgetTaskRefTest#anyTextDecodesToNothingOrToTheReferenceThatEncodesToIt, #everyTruncation…, #emptyTextAndGarbage… |
| 06-03 | Intent: kind + row key in extras, explicit MainActivity, no data URI | ✓ VERIFIED | WidgetRequestTest 10/10 (#theIntentNamesMainActivityWithTheFixedActionTheFlagsAndNoData, #onlyTheKeyTravels…) |
| 06-03 | "+" opens Crear on Tarea, focused, once loaded, cold too | ✓ VERIFIED | WidgetRequestUiTest#createOverALoadedJournal…, #createOnAColdStartOpensTheComposerOnceTheJournalIsLoaded |
| 06-03 | Task request: Pendientes; a hiding filter is cleared, grouping stays; not in Pendientes → nothing else | ✓ VERIFIED | WidgetRequestUiTest#aTaskHiddenByThePendientesFilterClearsOnlyThatFilterAndTheGroupingStays, #aTaskTheFilterDoesNotHide…, #aTaskThatIsNotInPendientes… |
| 06-03 | "+N más" → Pendientes; message → only opens the app | ✓ VERIFIED | #pendingShowsPendientesWithNothingOpenOverIt, #openKeepsTheScreen |
| 06-03 | Handled once; recreation does not rerun it; onNewIntent while open | ✓ VERIFIED | #mainActivityLaunchedWithCreateOpensTheComposerOnlyOnce, #mainActivityHandlesAPendingRequestThatArrivesWhileItIsOpen |
| 06-03 | No request writes to the journal | ✓ VERIFIED | `assertNothingWritten` (byte equality) in WidgetRequestUiTest |
| 06-04 | Scrolls so the task is fully visible; no scroll if already visible | ✓ VERIFIED | WidgetHighlightTest#aTaskFarDownIsScrolledIntoView…, #aTaskAlreadyWhollyInViewIsNotScrolledTo… |
| 06-04 | Highlight fades 180 ms (150 with reduce motion), holds 600 ms, once | ✓ VERIFIED | #withReduceMotionTheFlashIsOverBy930Milliseconds, #withoutReduceMotionTheFlashStillRunsAt930Milliseconds |
| 06-04 | Stale key: Pendientes opens, no scroll, no highlight | ✓ VERIFIED | #aStaleKeyScrollsNothingAndFlashesNothing, #aTaskWhoseRowIsGone… |
| 06-04 | Runs once; recreation or return does not rerun | ✓ VERIFIED | #afterTheFlashARecreationNeither…, #afterTheFlashAReturnToPendientesNeither… |
| 06-04 | Group-by-tag: the first item scrolls and flashes | ✓ VERIFIED | #inGroupByTagTheFirstItemOfTheTaskIsReachedAndOnlyItFlashes; the user confirmed it on the Fold |
| 06-05 | Empty state: "+" with the empty heading and body | ✓ VERIFIED | TasksWidgetContentTest#withNoOpenTaskThePlusAndTheEmptyStateShow |
| 06-05 | Loading: panel and "+" only | ✓ VERIFIED | #loadingShowsThePlusAndNoText |
| 06-05 | Errors: message and «Abrir dotmark», no "+", the tap opens the app | ✓ VERIFIED | #eachMessageShowsItsTextAndAbrirDotmarkWithNoPlusAndTheWholeWidgetOpensTheApp |
| 06-05 | Populated: 1–5 rows in order; circle, text and, in Regular, pills and counter | ✓ VERIFIED | #inRegularARowShowsItsTextItsTagsAndItsOpenSubtaskCounter, #theContentOfALoadedModel… |
| 06-05 | Overflow: first 5 + «+N más» | ✓ VERIFIED | #withEightTasksFiveRowsShowAndThenPlusThreeMore, #withSixTasks…PlusOneMore, #withFiveTasksThereIsNoMoreLine |
| 06-05 | Counter 0/1/N | ✓ VERIFIED | content descriptions "…, 1 subtarea" and "…, 2 subtareas"; no counter for "sola" |
| 06-05 | «+N más» only when N ≥ 1; TalkBack «Ver 1 pendiente más» / «Ver N pendientes más» | ✓ VERIFIED | value-level assertions at lines 187 and 194 of the content test |
| 06-05 | Long text: Compact 1 line, Regular 2 lines | ✓ VERIFIED | `maxLines = 1` / `2` in `TaskRow`; #inCompactARowShowsItsTextOnly; the user saw lines grow and shrink on resize |
| 06-05 | Tag pills one row, cut; hidden in Compact | ✓ VERIFIED | `Pills` in a `Row`, `maxLines = 1`; Compact draws no pills (#inCompactARowShowsItsTextOnly) |
| 06-05 | Resize: 2x2 → Compact; larger → Regular | ✓ VERIFIED | #compactIsTwoByTwoAndAnyLargerSizeIsRegular, #aTallWidgetHasTheRegularLayout |
| 06-05 | Theme: LIGHT and DARK fixed; AUTOMATIC as day/night pairs | ✓ VERIFIED | WidgetPaletteTest#lightGives…, #darkGives…, #automaticFollowsTheNightConfiguration. The launcher-side half with the app closed (A10) was seen on the Fold on 2026-12-15. |
| 06-05 | "+" → composer, row → its task, «+N más» → Pendientes, message → app | ✓ VERIFIED | #thePlusOpensCreateEachRowOpensItsTaskAndTheRingOpensNothing; `opening(WidgetRequest.*)` matchers |
| 06-05 | TalkBack: «Agregar», «Marcar como hecha», «{texto}, Pendiente» + tags/counter, message + «Abrir dotmark» | ✓ VERIFIED | `hasContentDescriptionEqualTo` assertions (lines 159–220) |
| 06-06 | Refresh after app write, external change, file switch, theme/accent/showNotes | ✓ VERIFIED | WidgetRefresherTest (each with a counted updater) |
| 06-06 | An invisible write or another setting pushes nothing | ✓ VERIFIED | #editingANoteOfAPastDayPushesNothing, #leftHandedAndTheRecentDoneCountPushNothing |
| 06-06 | Opening or returning refreshes | ✓ VERIFIED | #theAppOpenedRefreshesTheWidgetAndEachRefreshWidgetRefreshesItAgain |
| 06-06 | App closed: no service, alarm or periodic update | ✓ VERIFIED | manifest has no `<service>`; `updatePeriodMillis="0"`; no AlarmManager/WorkManager use in app code (the WorkManager pin is Glance's transitive dependency only) |
| 06-06 | widget/ never logs; no androidx.compose UI components | ✓ VERIFIED | ArchitectureGuardTest#noLoggingInUiOrDomain (asserts widget/ scanned), #widgetUsesNoComposeUiComponents |
| 06-07 | Tick through the app's use case; same bytes as the app's tap; only that line (+ ADR-089 children) | ✓ VERIFIED | WidgetTickTest#aWidgetTickChangesOnlyItsLineFromPendingToDone, #inACrlfFile…, #inAFileWithABom…, #aParentWithPendingSubtasksIsWrittenAsTheAppsTapWritesIt |
| 06-07 | Done glyph from the first render, ≥ 250 ms, then gone | ✓ VERIFIED | #theDoneGlyphShowsAtLeastItsMinimumTime, #theDoneGlyphStaysItsMinimumTimeFromWhenTheFirstRenderHasDrawnIt, WidgetDrawTest |
| 06-07 | A discarded, failed or stale tick writes nothing; the task reappears | ✓ VERIFIED | stale cases, #whenTheUseCaseThrows…, #withNoActiveFile…, #withTheAccessRevoked… (see Info I1 on NOT_WRITTEN) |
| 06-07 | Stale widget never writes another line | ✓ VERIFIED | `assertLeftAsItIs` cases; #withLinesAddedAboveTheDrawnTaskIsStillTheOneTicked |
| 06-07 | Cold-process tick works; no file or access → nothing written | ✓ VERIFIED | #fromAColdProcessTheTickWritesTheSameBytes, NOT_LOADED cases |
| 06-07 | A widget tick never touches the app's undo stack | ✓ VERIFIED | #aWidgetTickPushesNothingOnTheAppsUndoStack, #afterAWidgetTickDeshacerStillUndoesTheAppsOwnLastAction |
| 06-07 | While ticking, the same circle cannot be tapped again | ✓ VERIFIED | TasksWidgetContentTest#aRowBeingTickedShowsTheDoneGlyphAndItsCircleTakesNoTap |
| 06-08 | On the Fold, debug and release, the widget shows, ticks, opens and refreshes per spec 12, **and the user has answered every check of this plan** | PASSED (override) | Seen over two sessions: look, sizes, resize, ticks, "+", task taps, highlight, refresh, themes, accent, counter, «+2» (user verbatim, 06-08-SUMMARY). The checks without an answer, and the debug build after WidgetDraw, are accepted on the close-out, not observed. |
| 06-08 | No device check runs unless the copy is active; the synced journal is never touched | PASSED (override) | Rests on the session record and the orchestrator's statement; the verifier cannot observe the device. |
| 06-08 | Every P-1..P-16 and the thresholds confirmed or changed by the user | PASSED (override) | P-8, P-12 and P-13 never seen; accepted, not observed. All the others seen (ADR-262, updated 2026-12-15). |
| 06-08 | backstop: tag pills cut mid-pill on the narrow outer display | PASSED (override) | Override: the user accepted the tags/counter/«+N más» criterion on JVM tests, «Darlo por bueno» (ADR-262), 2026-12-14 |
| 06-08 | backstop: AUTOMATIC colours with the app closed (A10) | ✓ VERIFIED (by the user) | Directly observed on the Fold, 2026-12-15: «Si se cambia, tarda un poco pero se cambia». WidgetPaletteTest#automaticFollowsTheNightConfiguration covers the palette side. |
| 06-08 | backstop: done glyph visible before the task goes (A8, P-7) | ✓ VERIFIED | Observed directly by the user on the release build: «se muestra la tarea unos segundos marcada y luego desparece»; WidgetDrawTest asserts the glyph is drawn before the write |
| 06-08 | backstop: no trampoline flash, no extra Recents entry (A15) | PASSED (override) | One Recents entry seen: «Solo hay un dotmark». A white flash was seen; it was Android's splash screen on MainActivity starts, and it now has the app's colour by the user's choice (ADR-263). |
| 06-09 | Spec 12 Implementado, 9 criteria ticked, copy and readings, closeout date | ✓ VERIFIED | `grep -c '^- \[x\]'` = 9, `'^- \[ \]'` = 0; §9 Estado "Implementado", updated 2026-12-15 |
| 06-09 | Spec 05 §7, spec 04 §7, testing.md §4.6 widget items ticked; spec 05 Estado with no open criterion | ✓ VERIFIED | spec 05:112, spec 04:130, testing:86 are `[x]`; the spec 05 Estado is Implementado |
| 06-09 | Decisions recorded as ADRs; spec 01 §8 states the hold | ✓ VERIFIED | ADR-259 to ADR-262 present; "600 ms" ×2 in spec 01. The stale sentence in ADR-261 (h) is fixed (7ca5541) |
| 06-09 | WID-01..03 complete; no planning doc says the widget is translucent | ✓ VERIFIED | REQUIREMENTS 210–212 `[x]`. DSGN-01 still mentions it, but marked "replaced by a solid background in ADR-258". |
| 06-09 | Only documentation changes; nothing under app/, core/, gradle/ | ✓ VERIFIED | The 06-09 commits change docs only. Commit 02ad8a4 (docs(06-09)) edited one comment line in `gradle/libs.versions.toml`: a documentation edit with no build effect. The literal `git diff -- gradle` guard trips on it; see W4. |

**Score:** 61/61. 56 are VERIFIED (55 carried forward and regression-checked, plus A10, seen by the user) and 5 are PASSED (override): one from ADR-262, carried forward, and four from this round. Behavior-unverified: 0.

Five overrides are more than the two or three the GSD guidance suggests. All five belong to the device-review plan 06-08, and none of them covers a code defect or a roadmap success criterion.

### Prohibitions (must-NOT)

| Plan | Prohibition | Tier | Disposition | Evidence |
|---|---|---|---|---|
| 06-01 | No second FileRepository; no file access from widget/ | judgment | held, enforced | ArchitectureGuardTest#repositoryBuiltOnlyInContainer; widget/ writes only through `widgetTaskUseCases` |
| 06-01 | No periodic update, alarm or service | judgment | held, enforced | WidgetManifestTest asserts `updatePeriodMillis` 0; grep finds no `<service>` and no AlarmManager or WorkManager in app code |
| 06-01 | Nothing on the device unless the copy is active | judgment | accepted (override) | session record and the orchestrator's statement; not observed by the verifier |
| 06-02 | No sorting or filtering of its own | judgment | held, enforced | WidgetTasksTest compares the rows with `homeBlocks(Projections.pendientes)`; the only filter is spec 12's first-level `[ ]` rule |
| 06-03 | No write and no writing use case from an intent | judgment | held, enforced | `onWidgetRequest` only navigates; byte-equality asserts in WidgetRequestUiTest |
| 06-03 | No task text in the intent action or data | judgment | held, enforced | WidgetRequestTest#theIntentNames…NoData |
| 06-04 | No haptic on the highlight | judgment | held, enforced | grep: RowHighlight.kt only mentions haptic in a comment saying there is none |
| 06-05 | Accent only on the "+" disc | judgment | held, enforced | `palette.accent` is used once (WidgetContent.kt:252); WidgetPaletteTest#anotherAccentChangesOnlyTheAccentColour |
| 06-05 | No Glance CheckBox, RadioButton, Switch or GlanceTheme, and no Compose UI in widget/ | judgment | held, enforced | grep is empty; ArchitectureGuardTest#widgetUsesNoComposeUiComponents |
| 06-06 | No updatePeriodMillis, periodic WorkManager, alarm or service | judgment | held, enforced | as for 06-01 |
| 06-06 | No logging of task text from widget/ | judgment | held, enforced | ArchitectureGuardTest#noLoggingInUiOrDomain (widget/ scanned) |
| 06-07 | No tick by index or key alone | judgment | held, enforced | `WidgetTick.tick` → `Anchors.find` on a fresh read; stale cases |
| 06-07 | No byte changed outside the app's own tap lines | judgment | held, enforced | WidgetTickTest `assertOnlyLineChanged`, CRLF and BOM cases |
| 06-08 | No rotating, folding or unlocking by adb; no uninstall; synced journal never active; no journal text on the computer | judgment | accepted (override) | Held per the record. The synced journal did *become* active during the outage; it was caught, testing stopped, and no test wrote to it. |
| 06-09 | Tick no criterion not proven; record no value the user did not confirm | judgment | resolved | The row-content criterion is ticked on the user's «Darlo por bueno» (ADR-262), recorded verbatim. ADR-262 lists P-8, P-12 and P-13 as not seen, and the specs say the tags were not seen. |
| 06-09 | Do not tick spec 02 §9 or spec 00 §5 (Phase 7) | judgment | held, enforced | spec 02:112 and spec 00:59 are still `[ ]` |

No prohibition is left flagged. The two on device conduct rest on the session record and the third override, not on anything the verifier observed.

### Required Artifacts

| Artifact | Expected | Status | Details |
|---|---|---|---|
| `widget/TasksWidget.kt` | GlanceAppWidget, cold start, state read inside the composition | ✓ VERIFIED | `ensureStarted()`, then `collectAsState` on the repository state, settings and ticks |
| `domain/projection/WidgetTasks.kt` | pure projection over the home blocks | ✓ VERIFIED | `homeBlocks(`, `pendingSubtasks`, `MAX_ROWS = 5` |
| `domain/projection/WidgetTaskRef.kt` | render-time anchor and codec | ✓ VERIFIED | `Anchors.anchor(…, withDescendants = true)`, `toLineAnchor`, length-prefixed codec |
| `res/xml/tasks_widget_info.xml` | 2x2, resizable, no periodic update | ✓ VERIFIED | `updatePeriodMillis="0"`, `home_screen` |
| `widget/WidgetRequest.kt` | intent contract | ✓ VERIFIED | `toIntent`, `toWidgetRequest`, `withoutWidgetRequest` |
| `ui/AppViewModel.kt` | `onWidgetRequest` and `scrollTarget` | ✓ VERIFIED | waits for non-Loading and acts on Loaded only |
| `ui/lists/RowHighlight.kt` | highlight flash | ✓ VERIFIED | `FADE_REDUCED_MS`, registered in the ArchitectureGuardTest motion table |
| `widget/WidgetPalette.kt` / `WidgetSizes.kt` / `WidgetContent.kt` | palette, buckets, every state | ✓ VERIFIED | `ThemeMode.AUTOMATIC`, `SizeMode.Responsive`, `actionStartActivity` |
| `widget/WidgetRefresher.kt` | in-process collector | ✓ VERIFIED | `distinctUntilChanged`; defers to the tick's final render while ticking |
| `widget/WidgetTick.kt` / `TickCallback.kt` / `WidgetTicks.kt` | tick core, callback, ticking set | ✓ VERIFIED | `Anchors.find`, `ActionCallback`, `widgetTaskUseCases` |
| `widget/WidgetDraw.kt` (added in 06-08) | the app draws its widget | ✓ VERIFIED | `compose` then `updateAppWidget` under a Mutex; wired as the container's `widgetUpdater` |
| `app/proguard-rules.pro` keep rule; `work = "2.11.2"` | release fixes | ✓ VERIFIED | `-keep class * implements …ActionCallback { public <init>(); }`, wired by `keepRules` |
| `.spec/12-widget.md`, `.spec/decisions.md` | spec Implementado; ADR-259..262 | ✓ VERIFIED | grep as above |

`gsd-tools verify artifacts` exited 0 for all 9 plans: 19/19 artifacts passed.

### Key Link Verification

`gsd-tools verify key-links` exited 0 for all 9 plans: 16/16 links verified. A manual trace confirms the links that matter:

| From | To | Via | Status |
|---|---|---|---|
| TasksWidget | AppContainer | `container.ensureStarted()` before `provideContent` | ✓ WIRED |
| TasksWidget | WidgetTasks | `WidgetTasks.contentOf(state, settings.showNotes)` | ✓ WIRED |
| Manifest | tasks_widget_info | receiver meta-data `android.appwidget.provider` | ✓ WIRED |
| WidgetContent | TickCallback | `actionRunCallback<TickCallback>(RefKey to row.ref.encode())` | ✓ WIRED |
| TickCallback | WidgetTick | `WidgetTick.run(container, ref, render = widgetUpdater.refresh)` | ✓ WIRED |
| WidgetTick | TaskUseCases | `container.widgetTaskUseCases.toggleDone(model, index)` | ✓ WIRED |
| WidgetContent | MainActivity | `WidgetRequest.*.toIntent` (explicit component) | ✓ WIRED |
| MainActivity | AppViewModel | `handOver` in onCreate (fresh launch only) and onNewIntent → `onWidgetRequest` | ✓ WIRED |
| AppRoot | AppViewModel | `scrollTarget` → `rememberWidgetScrollRequest` → `scrollTargetHandled` | ✓ WIRED |
| EntryList / HomeBlocks | RowHighlight | `fill =` from the highlight | ✓ WIRED |
| AppContainer.create | WidgetRefresher / WidgetDraw | `AppContainer(…, WidgetDraw(app))`, then `WidgetRefresher(…).start(scope)` | ✓ WIRED |
| AppRoot | AppViewModel | `LifecycleEventEffect(ON_RESUME) { viewModel.refreshWidget() }` | ✓ WIRED |
| MainActivity | `applySplashTheme` | `keepSplashTheme()`: `preferences.settings()` → `themeMode` → `setSplashScreenTheme` | ✓ WIRED (new, ADR-263) |

### Data-Flow Trace (Level 4)

| Artifact | Data | Source | Real data | Status |
|---|---|---|---|---|
| WidgetContent (rows) | `WidgetSnapshot.Tasks.rows` | `FileRepository.state` (Loaded model of the active file) → `WidgetTasks.contentOf` | yes (WidgetDrawTest reads real temp files) | ✓ FLOWING |
| WidgetContent (colours) | `WidgetPalette` | `preferences.settings()` (DataStore) → `WidgetPalette.of` | yes | ✓ FLOWING |
| Circle glyph | `ticking` | `container.widgetTicks.keys` set by `WidgetTick.run` | yes | ✓ FLOWING |
| Pendientes highlight | `scrollTarget` | `onWidgetRequest` → `showTask` (key found in the unfiltered projection) | yes | ✓ FLOWING |
| Splash screen and window background | `themeMode` | `preferences.settings()` (DataStore), read directly and not from the view model's defaults | yes | ✓ FLOWING |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
|---|---|---|---|
| The splash, widget, projection, request, highlight and architecture tests pass on HEAD d3f45b5 | `./gradlew :app:testDebugUnitTest --rerun` with `--tests` filters for `widget.*`, SplashScreenThemeTest, ArchitectureGuardTest, WidgetRequestUiTest, WidgetHighlightTest, WidgetTasksTest and WidgetTaskRefTest | BUILD SUCCESSFUL; 14 classes, **154 tests, 0 failures, 0 errors, 0 skipped** (XML timestamps 2026-12-15T17:01Z) | ✓ PASS |
| The last full gate | Not rerun. Its JUnit XML was read before the targeted run: app 2194 + core 357 | **2551 tests, 0 failures, 0 errors**, at 2026-12-15T16:53Z; only docs changed after a2f9a87 | ✓ PASS |
| Artifacts and key links of the 9 plans | `gsd-tools query verify.artifacts` / `verify.key-links` | exit 0 for all; 19/19 and 16/16 | ✓ PASS |
| The splash commits exist | `gsd-tools query verify.commits 1e94b27 61976d6 a2f9a87` | all_valid: true | ✓ PASS |

### Probe Execution

None. No `scripts/*/tests/probe-*.sh` exists, and no plan declares a probe.

### Requirements Coverage

| Requirement | Source plans | Description (short) | Status | Evidence |
|---|---|---|---|---|
| WID-01 | 06-01, 06-02, 06-05, 06-08, 06-09 | Glance widget ≥ 2x2, resizable, ≤ 5 first-level pending, most recent first, scroll, solid panel colour, theme | ✓ SATISFIED | SC1; row content accepted on the JVM tests by the user (ADR-262) |
| WID-02 | 06-02, 06-03, 06-04, 06-05, 06-07, 06-08, 06-09 | Tick without opening; disappears; reappears on discard; "+" → composer; task → Pendientes + highlight; message → setup; empty state | ✓ SATISFIED | SC2, SC3 |
| WID-03 | 06-06, 06-08, 06-09 | Refresh after writes, open/return, file switch, external change while open; app closed → last state | ✓ SATISFIED | SC4 |

There are no orphaned requirements: REQUIREMENTS.md maps only WID-01..03 to Phase 6, and every plan claims at least one of them.

### Decision Coverage

All trackable CONTEXT.md decisions are honored by shipped artifacts (`check.decision-coverage-verify`: honored 10 of 10, not_honored []).

### Test Quality Audit

| Test file | Linked req | Active | Skipped | Circular | Assertion level | Verdict |
|---|---|---|---|---|---|---|
| WidgetTasksTest | WID-01 | 15 | 0 | no | value (rows equal the projection's keys and texts) | ✓ |
| WidgetTaskRefTest | WID-02 | 16 | 0 | no | value and property (any-text round trip) | ✓ |
| TasksWidgetContentTest | WID-01, WID-02 | 20 | 0 | no | value (exact copy, descriptions, targets, laid-out bounds) | ✓ |
| WidgetTickTest | WID-02 | 20 | 0 | no | value (bytes before and after, CRLF and BOM, render sequence) | ✓ |
| WidgetDrawTest | WID-02, WID-03 | 3 | 0 | no | behavioral (drawn texts and the file at each render) | ✓ |
| WidgetRefresherTest | WID-03 | 12 | 0 | no | value (update counts per trigger) | ✓ |
| WidgetRequestTest / WidgetRequestUiTest | WID-02 | 10 / 15 | 0 | no | behavioral (UI state and byte equality) | ✓ |
| WidgetHighlightTest | WID-02 | 12 | 0 | no | behavioral (paused clock, frame timing, bounds) | ✓ |
| WidgetManifestTest / WidgetStartTest / WidgetPaletteTest | WID-01 | 4 / 5 / 5 | 0 | no | value | ✓ |
| SplashScreenThemeTest | ADR-263 | 5 | 0 | no | value (colours compared with the app's own `background` tokens; theme given to Android, by name) | ✓ |

- Disabled tests on requirements: 0.
- Circular patterns: 0. Expected values are literal strings and bytes the tests build themselves.
- Insufficient assertions: 0.

### Anti-Patterns Found

None. The five app/ files changed or added since 073388f, and the splash test, hold no TBD, FIXME, XXX, TODO, HACK or placeholder. The scan of the phase's other files stands from the previous report.

### Advisory (New Scope, Unevidenced)

None.

## Human checks: how each one was closed

The 12 `<human-check>` blocks of 06-01 and 06-08 (full text in the plans) and the 2 items the verifier added. "Seen" means the user's own answer in 06-08-SUMMARY. "Accepted" means covered by an override and **not observed**.

| # | Check | Seen by the user | Accepted, not observed |
|---|---|---|---|
| 1 | Picker entry | The widget was placed from it | Its name and description (WidgetManifestTest) |
| 2 | Placed widgets, cold process | 2026-12-14, debug and release | — |
| 3 | Resize | 2026-12-14 | The launcher's size figures |
| 4 | Release build | 2026-12-14 | — |
| 5 | Layout per size | Sizes 2026-12-14; counter «Si se ve el subtask counter», «Si muestra 5 tasks y sale el +2» | Tag pills (ADR-262) |
| 6 | Claro, Oscuro, Automático | Claro and Oscuro 2026-12-14; Automático, app closed: «Si se cambia, tarda un poco pero se cambia» | — |
| 7 | Accent and the rest of that block | «Si cambia el color cuando cambio el color de la app» | The rest, accepted earlier by the user (06-08-SUMMARY, Session 2) |
| 8 | Proposed values | All but P-8, P-12 and P-13 | P-8, P-12, P-13 |
| 9 | Tick, parent with a subtask, flash, Recents | Release tick; the parent, «Lo marco, se queda unos segundos marcada y luego desparece», with both lines `[x]` in the file check; double tap; «Solo hay un dotmark»; a white flash, since changed (ADR-263) | The debug build after WidgetDraw; the new splash, case by case |
| 10 | Stale tick after an outside edit | — | All of it (WidgetTickTest stale cases) |
| 11 | "+" and task taps | "+" with the app closed, «Se abre con el teclado»; a second task, «Si abre y me muestra esa task» | A tap on «+N más» (WidgetRequestUiTest) |
| 12 | Readings | Direct subtasks; first item in grouped mode; «Si se limpia el filtro cuando entro desde el widget» | Grouping stays when the filter is cleared (WidgetRequestUiTest) |
| 13 | Device-safety record | — | Not a product check. When the synced journal was found active, testing stopped until the user switched back; no test wrote to it (session record and orchestrator) |
| 14 | Journal copies in `/data/local/tmp` | — | Not a product check, and done: the orchestrator listed the folder after the first session and found none, and removed `before6.md` after the second. Attested by the orchestrator, not observed by the verifier |

No human verification is open.

## Warnings and Info (non-blocking)

- **W1 and W2 of the previous report: fixed** in 7ca5541. ADR-261 (h) no longer names the wrong ADR, and the two 06-09 rows of 06-VALIDATION.md match the final state.
- **W3 (release build, pre-existing, still true):** the release APK built from the repository's own config (`packageScope`) crashes at start (spec 02 §10, open question, ADR-218). The working release needs an init script that is not in the repository, so a clean checkout cannot produce it.
- **W4 (record only):** commit 02ad8a4, a docs commit, changed one comment in `gradle/libs.versions.toml`. No build effect; 06-VALIDATION.md now says so.
- **W5 (doc drift, new):** 06-08-SUMMARY still says, in "Safety and the journal copy" and "Next Phase Readiness", that comparison files are on the phone. They are gone (item 14). Its Session 2 text and STATE.md also say the splash fix has not been seen on the device; the close-out came later.
- **W6 (not validated):** 06-VALIDATION.md is still `status: draft` with `nyquist_compliant: false`, on purpose: the stale tick and the log count were not run on the device. A milestone audit will report it.
- **I1:** no test drives the NOT_WRITTEN outcome (an anchor found, then the write discarded under the lock). `WidgetTick.run`'s `finally` brings the task back whatever the outcome, and that path is tested for MISSING, NOT_LOADED and a throwing write.
- **I2:** two items in deferred-items.md stay open and are not Phase 6 code: the paused-clock Morph test flake, and a section keeping its scroll position on return.

## Gaps Summary

There are no gaps. Nothing is missing, stubbed or unwired, and the splash change broke none of the phase's links.

---

_Verified: 2026-12-15T17:03:53Z_
_Verifier: Claude (gsd-verifier)_
