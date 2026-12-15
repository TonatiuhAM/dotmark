---
phase: 06-widget
verified: 2026-12-15T03:28:36Z
status: human_needed
score: 56/61 must-haves verified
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
  - "app/src/main/res/values/strings.xml"
  - "app/src/main/res/xml/tasks_widget_info.xml"
  - "app/src/test/java/dev/tonatiuham/dotmark/data/ArchitectureGuardTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/domain/WidgetTaskRefTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/domain/WidgetTasksTest.kt"
  - "app/src/test/java/dev/tonatiuham/dotmark/ui/AllFilesAccessEnvironment.kt"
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
covered_digest: "v4:sha256:32b5864b3658fe93bbba0d16b3a4c4b0f5986e1dee27be72c1d45ae00cc82ae4"
behavior_unverified: 0
overrides_applied: 1
overrides:
  - must_have: "Tag pills cut mid-pill on the Fold's narrow outer display: visual check on the Fold at 2x3/3x2 with a task carrying 3+ tags"
    reason: "The user declined the device look at the tags, the subtask counter and «+N más» and accepted spec 12's row-content criterion on the JVM tests (TasksWidgetContentTest, WidgetTasksTest). Asked «Solo falta ver en el Fold las tags, el contador de subtareas y el «+N más» del widget (las pruebas automáticas ya los cubren). Tu copia ya no tiene pendientes. ¿Qué hago?», the user answered «Darlo por bueno». Recorded in ADR-262 (commit b81c36a)."
    accepted_by: "user (ADR-262, «Darlo por bueno»)"
    accepted_at: "2026-12-14T21:23:52-06:00"
human_verification:
  - test: "On the outer display, long-press the home screen, open Widgets and find dotmark."
    expected: "dotmark offers one widget, «Pendientes», with the description «Marca tus pendientes y crea tareas desde la pantalla de inicio.»."
    why_human: "The launcher picker cannot be read from the JVM tests (A6: exported=\"false\" is enough for the picker)"
    source: "06-01-PLAN human-check 1"
    recorded: "Covered by the user's single answer to checks a-c (06-01-SUMMARY), which does not name the picker; WidgetManifestTest checks the copy."
  - test: "Place it at its default size on the outer display; unfold and place a second one on the inner display. Swipe dotmark away from Recents first, so the widget starts its own process."
    expected: "A panel with rounded corners in the app's panel colour, showing the text of the copy's first-level open tasks in the order of the app's Pendientes block, at most 5; it scrolls when they do not fit; no crash dialog, no blank widget."
    why_human: "A1 and A2: Glance's session worker and the cold process run only on the device"
    source: "06-01-PLAN human-check 2"
    recorded: "Answered 2026-12-14 (debug and release): «La verdad es que se ve bastante bien, […] El color del widget y todo en general me encanta»; «Abre bien y lso widgets funcionan de maravilla como te mencione»."
  - test: "Resize each widget: larger in width, larger in height, 3x3, and try to make it smaller than 2x2."
    expected: "It resizes both ways and never goes below 2x2; the content stays readable (the layout per size comes in plan 06-05)."
    why_human: "Resize handles and cell sizes belong to the launcher (A5, A16)"
    source: "06-01-PLAN human-check 3"
    recorded: "Answered: «en cuanto a la redimenación y todo lo demás funciona de maravilla»; «El redimensionamiento, fold unfold nada causo problemas». dumpsys sizes not recorded."
  - test: "After the release APK is installed with adb install -r, look at both widgets and resize one."
    expected: "Same as with the debug APK, with no crash."
    why_human: "R8 over the release APK (Pitfall 9) only shows at run time"
    source: "06-01-PLAN human-check 4"
    recorded: "Answered for the release built with the out-of-repo init script (after WorkManager 2.11.2 and the keep rule). The repo's own release config (packageScope) still crashes at start (spec 02 §10, open)."
  - test: "On the outer display, set the widget to 2x2, then 2x3, 3x2 and 3x3; do the same on the inner display. Use a copy that has a task with 3 or more tags and one with pending subtasks."
    expected: "2x2: one line per task cut with «…», no pills, no counter. Any larger size: up to two lines, the pills in one row cut at the end, «N subtareas» under the text. The \"+\" sits top right in a 48 dp strip. If a size shows the wrong layout, name the size and the layout you want (the thresholds are set here, UI-SPEC P-6)."
    why_human: "The launcher's real sizes per display (A5, A16) and the cut pills on the narrow outer display are backstop checks of UI-SPEC"
    source: "06-08-PLAN human-check 1"
    recorded: "Partial: sizes approved, 2x2 changed to a floating \"+\" (ADR-259). Pills, counter and «+N más» not looked at; accepted on the JVM tests by the user (ADR-262, override above). Launcher sizes not recorded."
  - test: "In dotmark's Configuración choose Claro, then Oscuro, then Automático, each time going back to the home screen. With Automático, swipe dotmark away from Recents and switch the system's dark mode on and off from the quick settings."
    expected: "Claro and Oscuro: the panel, text, ring and \"+\" in the app's light or dark colours. Automático: the whole widget, text and ring included, follows the system's mode with the app closed."
    why_human: "Day/night colours for text and tints are resolved by the launcher (A10), a backstop check"
    source: "06-08-PLAN human-check 2"
    recorded: "OPEN. Only «Al cambiar el tema se cambia tambien en el widget» (Claro/Oscuro from the app). Automático with the app closed was not run and was not accepted by the user."
  - test: "Change dotmark's accent in Configuración and go back to the home screen. Then, in the system's settings, remove dotmark's access to all files; look at the widget and tap it; grant the access again from the app."
    expected: "The \"+\" disc takes the new accent and nothing else changes colour. Without access the widget shows «Falta el acceso a los archivos» and «Abrir dotmark», with no \"+\"; the tap opens dotmark on its access screen; once granted and back in the app, the widget shows the tasks again."
    why_human: "Permission changes and the refresh on return run through the system settings and the launcher"
    source: "06-08-PLAN human-check 3"
    recorded: "OPEN on the device. JVM: WidgetPaletteTest#anotherAccentChangesOnlyTheAccentColour, TasksWidgetContentTest#eachMessageShowsItsTextAndAbrirDotmark…, WidgetRefresherTest#losingTheAccessPushesOneUpdate."
  - test: "Look at the panel colour, corners, padding, the \"+\" disc, the rows with no cards or dividers, and «+N más» (P-1 to P-6, P-8, P-9, P-12 to P-14, P-16)."
    expected: "Each value looks right, or you name what to change."
    why_human: "UI-SPEC's proposed values are the agent's discretion and are confirmed on the device"
    source: "06-08-PLAN human-check 4"
    recorded: "Partial: P-1 to P-7, P-10, P-11, P-14 seen (ADR-262). P-8, P-9, P-16 accepted on JVM tests (ADR-262). P-12 (messages), P-13 (loading) and P-15 (no second tap while ticking) not seen and not covered by the user's «Darlo por bueno»."
  - test: "Tick a task in the widget, release APK, then the debug APK. Also tick a task that shows «N subtareas»."
    expected: "The check shows in the circle for a moment, then the task leaves the widget; nothing flashes on screen and no extra entry appears in Recents; in dotmark the task is done, and for the parent its pending subtasks too (ADR-089). Say whether the moment the check shows is long enough."
    why_human: "A8 and P-7 (the glyph before the task goes) and A15 (trampoline flash) are backstop checks of UI-SPEC"
    source: "06-08-PLAN human-check 5"
    recorded: "Partial: release tick seen (glyph then gone): «se muestra la tarea unos segundos marcada y luego desparece». OPEN: no flash / single Recents entry (A15), the parent with «N subtareas» (JVM: WidgetTickTest#aParentWithPendingSubtasksIsWrittenAsTheAppsTapWritesIt), and the debug build after the WidgetDraw fix."
  - test: "Swipe dotmark away from Recents. With an editor on the phone (or from the computer), change the text of one task the widget shows in the copy, and save. Without opening dotmark, tick that task in the widget."
    expected: "Nothing is written: the task comes back in the widget (with its new text after the refresh) and the agent's hash of the copy is unchanged."
    why_human: "A stale widget on a cold process, end to end on the device (WID-02, D-08)"
    source: "06-08-PLAN human-check 6"
    recorded: "OPEN on the device. JVM: WidgetTickTest stale cases (edited, deleted, duplicated, re-parented, already ticked) and fromAColdProcessTheTickWritesTheSameBytes."
  - test: "With dotmark swiped away, tap the \"+\"; close the panel; tap the \"+\" again with dotmark open. Then, with dotmark swiped away, tap a task far down the widget's list; go back home and tap another task with dotmark open; tap «+N más»."
    expected: "The \"+\" opens \"Crear\" on Tarea with the keyboard, cold and warm. A task opens Pendientes with that task in view, 60 dp below the top, and its row flashes once (fade, about 0.6 s, fade); the second task opens its own row, not the first one. «+N más» opens Pendientes with no flash. Recents shows one dotmark only."
    why_human: "A7 and A12 (one instance; each row its own intent), P-10 and P-11 (hold and scroll position) are device checks"
    source: "06-08-PLAN human-check 7"
    recorded: "Partial: «Toca el mas si abre el creador de tarea diectamente […] me resalta durante unos segundos la misma»; 60 dp on both displays. OPEN: cold against warm, the second task's own row, «+N más», one Recents entry (JVM: WidgetRequestUiTest, WidgetHighlightTest)."
  - test: "Confirm the readings: the counter counts a task's direct pending subtasks (subtasks are one level deep, ADR-037); with \"Agrupar por tag\" on, a task with two tags is scrolled to and flashed in its first section only; and a filter on Pendientes that hides the task is cleared while grouping stays (R-4)."
    expected: "Yes to each, or the behaviour you want instead."
    why_human: "Readings the spec leaves open are decided by the user (CLAUDE.md rule 3)"
    source: "06-08-PLAN human-check 8"
    recorded: "Partial: counter «Sí, solo directas (Recomendado)»; grouped mode «me parece bien que solo la primer task salga remarcada […]». OPEN: R-4 not asked separately (JVM: WidgetRequestUiTest#aTaskHiddenByThePendientesFilterClearsOnlyThatFilterAndTheGroupingStays)."
  - test: "Confirm the device-safety record of 2026-12-14: while the live (synced) journal was the active file during the release outage, nothing was installed, ticked or written, and the copy's hash before and after the session matched (d9a44072779c99a1)."
    expected: "The user confirms the record (06-08-SUMMARY 'Safety and the journal copy'), or names what differs."
    why_human: "Judgment-tier prohibitions of 06-01 and 06-08 (only the copy active; synced journal never touched; nothing rotated/folded/unlocked by adb; no journal text copied to the computer). Only the session record attests them; the verifier cannot observe the device."
    source: "verifier (06-01 / 06-08 prohibitions, 06-08 truth 2)"
  - test: "Remove the journal-copy comparison files left on the phone (/data/local/tmp/before2.md, /data/local/tmp/after-incident.md, and before5 wherever it was kept), or confirm they may stay."
    expected: "No copy of journal content remains in /data/local/tmp, or the user accepts it."
    why_human: "Device cleanup; the verifier does no device work"
    source: "verifier (06-08-SUMMARY follow-up)"
---

# Phase 6: Widget Verification Report

**Phase goal:** The user can see and tick off their next pending tasks from the home screen and jump into quick entry without opening the app.
**Verified:** 2026-12-15T03:28:36Z (2026-12-14 21:28 in Mexico City), at HEAD b81c36a
**Status:** human_needed
**Re-verification:** No. This is the first verification; no earlier 06-VERIFICATION.md existed.

## Verdict in short

The code delivers the goal. All four roadmap success criteria are VERIFIED, through code that is present and wired, behavioral JVM tests that pass, and the user's verbatim answers from the Fold review. The three requirements, WID-01 to WID-03, are satisfied. There are no gaps: no artifact is missing or a stub, no link is broken, and no debt marker is left.

The status is `human_needed`, not `passed`. Five plan-level truths of the 06-08 device plan rest only on device checks, and these checks were neither run nor accepted by the user:
- Automático with the app closed (A10, a backstop).
- The trampoline flash and a single Recents entry (A15, a backstop).
- Several 06-08 checks the session did not run.
- P-12, P-13 and P-15, which were never looked at.
- The device-safety record, which only the session log attests.

The user's «Darlo por bueno» (ADR-262) covers only the row-content criterion: tags, the counter and «+N más». It is applied as an override to the tag-pill backstop, and to nothing else.

## Goal Achievement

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
| 06-01 | Glance 1.2.0 builds with AGP 9.5.3 / Kotlin 2.2.10 / BOM 2026.02.01; debug and release build; runs on the Fold | ✓ VERIFIED | `glance = "1.2.0"`, `work = "2.11.2"`; the gate's `:app:assembleDebug` is green (2546/0). On the device, debug and release worked (user verbatim). The release was built with the out-of-repo init script; see Warning W3. |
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
| 06-05 | Theme: LIGHT and DARK fixed; AUTOMATIC as day/night pairs | ✓ VERIFIED | WidgetPaletteTest#lightGives…, #darkGives…, #automaticFollowsTheNightConfiguration. The launcher-side half with the app closed is the A10 backstop, still open. |
| 06-05 | "+" → composer, row → its task, «+N más» → Pendientes, message → app | ✓ VERIFIED | #thePlusOpensCreateEachRowOpensItsTaskAndTheRingOpensNothing; `opening(WidgetRequest.*)` matchers |
| 06-05 | TalkBack: «Agregar», «Marcar como hecha», «{texto}, Pendiente» + tags/counter, message + «Abrir dotmark» | ✓ VERIFIED | `hasContentDescriptionEqualTo` assertions (lines 159–220) |
| 06-06 | Refresh after app write, external change, file switch, theme/accent/showNotes | ✓ VERIFIED | WidgetRefresherTest (each with a counted updater) |
| 06-06 | An invisible write or another setting pushes nothing | ✓ VERIFIED | #editingANoteOfAPastDayPushesNothing, #leftHandedAndTheRecentDoneCountPushNothing |
| 06-06 | Opening or returning refreshes | ✓ VERIFIED | #theAppOpenedRefreshesTheWidgetAndEachRefreshWidgetRefreshesItAgain |
| 06-06 | App closed: no service, alarm or periodic update | ✓ VERIFIED | manifest has no `<service>`; `updatePeriodMillis="0"`; no AlarmManager/WorkManager use in app code (the WorkManager pin is Glance's transitive dependency only) |
| 06-06 | widget/ never logs; no androidx.compose UI components | ✓ VERIFIED | ArchitectureGuardTest#noLoggingInUiOrDomain (asserts widget/ scanned), #widgetUsesNoComposeUiComponents |
| 06-07 | Tick through the app's use case; same bytes as the app's tap; only that line (+ ADR-089 children) | ✓ VERIFIED | WidgetTickTest#aWidgetTickChangesOnlyItsLineFromPendingToDone, #inACrlfFile…, #inAFileWithABom…, #aParentWithPendingSubtasksIsWrittenAsTheAppsTapWritesIt |
| 06-07 | Done glyph from the first render, ≥ 250 ms, then gone | ✓ VERIFIED | #theDoneGlyphShowsAtLeastItsMinimumTime, #theDoneGlyphStaysItsMinimumTimeFromWhenTheFirstRenderHasDrawnIt, WidgetDrawTest |
| 06-07 | A discarded, failed or stale tick writes nothing; the task reappears | ✓ VERIFIED | stale cases, #whenTheUseCaseThrows…, #withNoActiveFile…, #withTheAccessRevoked… (see Info I2 on NOT_WRITTEN) |
| 06-07 | Stale widget never writes another line | ✓ VERIFIED | `assertLeftAsItIs` cases; #withLinesAddedAboveTheDrawnTaskIsStillTheOneTicked |
| 06-07 | Cold-process tick works; no file or access → nothing written | ✓ VERIFIED | #fromAColdProcessTheTickWritesTheSameBytes, NOT_LOADED cases |
| 06-07 | A widget tick never touches the app's undo stack | ✓ VERIFIED | #aWidgetTickPushesNothingOnTheAppsUndoStack, #afterAWidgetTickDeshacerStillUndoesTheAppsOwnLastAction |
| 06-07 | While ticking, the same circle cannot be tapped again | ✓ VERIFIED | TasksWidgetContentTest#aRowBeingTickedShowsTheDoneGlyphAndItsCircleTakesNoTap |
| 06-08 | On the Fold, debug and release, the widget shows, ticks, opens and refreshes per spec 12, **and the user has answered every check of this plan** | ? UNCERTAIN | The first half holds (user verbatim). The second does not: 06-08-SUMMARY "Not checked on the device" lists checks with no answer, and the debug build was not rerun after WidgetDraw. Routed to human verification. |
| 06-08 | No device check runs unless the copy is active; the synced journal is never touched | ? UNCERTAIN | Attested only by the session record (the incident was caught, nothing was written, and the hash was the same before and after). The verifier cannot observe the device. Routed to human verification. |
| 06-08 | Every P-1..P-16 and the thresholds confirmed or changed by the user | ? UNCERTAIN | P-8, P-9 and P-16 were accepted on the JVM tests (ADR-262). P-12, P-13 and P-15 were never seen and are not covered by «Darlo por bueno». |
| 06-08 | backstop: tag pills cut mid-pill on the narrow outer display | PASSED (override) | Override: the user accepted the tags/counter/«+N más» criterion on JVM tests, «Darlo por bueno» (ADR-262), 2026-12-14 |
| 06-08 | backstop: AUTOMATIC colours with the app closed (A10) | ⚠️ insufficient_spec | No device observation, and no held-out test. WidgetPaletteTest resolves the providers under Robolectric only. → human |
| 06-08 | backstop: done glyph visible before the task goes (A8, P-7) | ✓ VERIFIED | Observed directly by the user on the release build: «se muestra la tarea unos segundos marcada y luego desparece»; WidgetDrawTest asserts the glyph is drawn before the write |
| 06-08 | backstop: no trampoline flash, no extra Recents entry (A15) | ⚠️ insufficient_spec | Not recorded on the device. → human |
| 06-09 | Spec 12 Implementado, 9 criteria ticked, copy and readings, closeout date | ✓ VERIFIED | `grep -c '^- \[x\]'` = 9, `'^- \[ \]'` = 0; §9 Estado "Implementado", 2026-12-14 |
| 06-09 | Spec 05 §7, spec 04 §7, testing.md §4.6 widget items ticked; spec 05 Estado with no open criterion | ✓ VERIFIED | spec 05:112, spec 04:130, testing:86 are `[x]`; the spec 05 Estado is Implementado |
| 06-09 | Decisions recorded as ADRs; spec 01 §8 states the hold | ✓ VERIFIED | ADR-259 to ADR-262 present; "600 ms" ×2 in spec 01. Doc drift in ADR-261 (h): see W1 |
| 06-09 | WID-01..03 complete; no planning doc says the widget is translucent | ✓ VERIFIED | REQUIREMENTS 210–212 `[x]`. DSGN-01 still mentions it, but marked "replaced by a solid background in ADR-258". |
| 06-09 | Only documentation changes; nothing under app/, core/, gradle/ | ✓ VERIFIED | The 06-09 commits change docs only. Commit 02ad8a4 (docs(06-09)) edited one comment line in `gradle/libs.versions.toml`: a documentation edit with no build effect. The literal `git diff -- gradle` guard trips on it; see W4. |

**Score:** 56/61 truths verified, including one PASSED (override). The other five are 3 UNCERTAIN and 2 backstops abstained as `insufficient_spec`, all routed to human verification. Behavior-unverified (present but not exercised): 0. Every behavior-dependent truth here (the tick transition, the reappearing task, refresh triggers, handled-once, the highlight's timing) is exercised by a named test that passed in this run.

### Prohibitions (must-NOT)

| Plan | Prohibition | Tier | Disposition | Evidence |
|---|---|---|---|---|
| 06-01 | No second FileRepository; no file access from widget/ | judgment | held, enforced | ArchitectureGuardTest#repositoryBuiltOnlyInContainer; widget/ writes only through `widgetTaskUseCases` |
| 06-01 | No periodic update, alarm or service | judgment | held, enforced | WidgetManifestTest asserts `updatePeriodMillis` 0; grep finds no `<service>` and no AlarmManager or WorkManager in app code |
| 06-01 | Nothing on the device unless the copy is active | judgment | **flagged**: LLM-judge (non-authoritative) says held per the session record | human review item 13 |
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
| 06-08 | No rotating, folding or unlocking by adb; no uninstall; synced journal never active; no journal text on the computer | judgment | **flagged**: LLM-judge (non-authoritative) says held per the record. The synced journal did *become* active during the outage; it was caught and nothing was written. | human review item 13 |
| 06-09 | Tick no criterion not proven; record no value the user did not confirm | judgment | **flagged**: LLM-judge (non-authoritative) says held. The row-content criterion is ticked on the user's «Darlo por bueno» (ADR-262). | the user's answer is recorded verbatim |
| 06-09 | Do not tick spec 02 §9 or spec 00 §5 (Phase 7) | judgment | held, enforced | spec 02:112 and spec 00:59 are still `[ ]` |

There are 3 flagged prohibitions. Each one counts as a human-verification item; none is silently passed.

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

### Data-Flow Trace (Level 4)

| Artifact | Data | Source | Real data | Status |
|---|---|---|---|---|
| WidgetContent (rows) | `WidgetSnapshot.Tasks.rows` | `FileRepository.state` (Loaded model of the active file) → `WidgetTasks.contentOf` | yes (WidgetDrawTest reads real temp files) | ✓ FLOWING |
| WidgetContent (colours) | `WidgetPalette` | `preferences.settings()` (DataStore) → `WidgetPalette.of` | yes | ✓ FLOWING |
| Circle glyph | `ticking` | `container.widgetTicks.keys` set by `WidgetTick.run` | yes | ✓ FLOWING |
| Pendientes highlight | `scrollTarget` | `onWidgetRequest` → `showTask` (key found in the unfiltered projection) | yes | ✓ FLOWING |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
|---|---|---|---|
| The widget-related JVM tests pass on HEAD b81c36a | `./gradlew :app:testDebugUnitTest --tests 'dev.tonatiuham.dotmark.widget.*' --tests '…WidgetTasksTest' --tests '…WidgetTaskRefTest' --tests '…WidgetRequestUiTest' --tests '…WidgetHighlightTest' --tests '…ArchitectureGuardTest'` (targeted; the full suite was not rerun, as instructed; the last gate was 2546/0) | BUILD SUCCESSFUL; 13 classes, **149 tests, 0 failures, 0 errors, 0 skipped**, run fresh (JUnit XML timestamps 2026-12-15T03:25Z) | ✓ PASS |
| The commits the SUMMARYs cite exist | `gsd-tools verify commits` (17 hashes) | all_valid: true | ✓ PASS |
| Device behaviour | n/a (no device work, no adb) | user verbatim answers in 06-08-SUMMARY and ADR-262 | ? human |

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

- Disabled tests on requirements: 0.
- Circular patterns: 0. Expected values are literal strings and bytes the tests build themselves.
- Insufficient assertions: 0.

### Anti-Patterns Found

The scan covered the 44 app/ and gradle/ files the phase changed (`git diff 1358b79..HEAD`).

| File | Line | Pattern | Severity | Impact |
|---|---|---|---|---|
| (none) | | TBD/FIXME/XXX/TODO/HACK/placeholder | | No debt markers |
| WidgetContent.kt | — | `= emptySet()` default for `ticking` | ℹ️ Info | Default parameter only; TasksWidget passes the live set |

### Warnings and Info (non-blocking)

- **W1 (doc drift):** ADR-261 (h) still says the `gradle/libs.versions.toml` comment cites the WorkManager pin "como ADR-259". Commit 02ad8a4 changed that comment to ADR-261, so the ADR's sentence is now false. A one-line fix in `.spec/decisions.md` is needed.
- **W2 (doc drift):** 06-VALIDATION.md predates b81c36a:
  - row 06-09-T1 says "8 of 9 spec 12 criteria ticked; the row-content criterion left open";
  - row 06-09-T2 says "WID-01 Pending";
  - the file is still `status: draft`, with `nyquist_compliant: false` because row 06-08-T2 is partial.

  The 06-09-SUMMARY body also still says "WID-01 stays Pending", corrected only by its appended update.
- **W3 (release build, pre-existing):** the release APK built from the repository's own config (`packageScope`) still crashes at start with `IllegalAccessError` (spec 02 §10 open question, ADR-218, since Phase 5). The release that works on the Fold is a full-R8 build made with an out-of-repo init script (`no-package-scope.init.gradle` in the session's job tmp dir). The widget's release fixes (WorkManager 2.11.2 and the ActionCallback keep rule) are in the repo. A clean checkout cannot produce a working release without that script.
- **W4 (literal guard):** commit 02ad8a4, labelled docs(06-09), touched `gradle/libs.versions.toml`: one comment line, with no build effect. 06-09-SUMMARY says the comment would not be changed. The intent, documentation only, holds; the literal "no file under gradle/" guard does not.
- **I1:** copies of the journal copy remain on the phone in `/data/local/tmp/` (before2.md, after-incident.md, and maybe before5). See human item 14.
- **I2:** no test drives the NOT_WRITTEN outcome: a found anchor whose write the pipeline then discards under its lock. The reappearance does not depend on the outcome: `WidgetTick.run`'s `finally` always removes the key and renders. That path is tested for MISSING, NOT_LOADED and a throwing write.
- **I3:** the debug build was not run on the device after the WidgetDraw fix; only release builds were.
- **I4:** two items in deferred-items.md stay open and are not Phase 6 code: the paused-clock Morph test flake, and a section keeping its scroll position on return.

## Human Verification Required

These are the 12 `<human-check>` blocks of 06-01 and 06-08, harvested unmodified into the frontmatter, plus 2 items from the verifier. The `recorded:` field of each says what the 2026-12-14 session already answered. What is still open and not accepted by the user:

1. **Automático with the app closed (A10, backstop).** Choose Automático, swipe dotmark away, and flip the system's dark mode. *Expected:* the whole widget, text and ring included, follows the system. *Why human:* the launcher resolves day/night; no device observation exists.
2. **No trampoline flash and one Recents entry (A15, backstop),** on a tick and on a tap. *Why human:* perceptual and launcher-side.
3. **The 06-08 checks not run** (from its "Not checked on the device" list):
   - an accent change;
   - access revoked and granted again;
   - the stale tick on a cold process with the hash before and after;
   - cold against warm "+";
   - a second task opening its own row;
   - «+N más» opening Pendientes;
   - a parent with «N subtareas» ticked;
   - R-4;
   - the debug build after WidgetDraw.

   For each, run it, or accept it on the named JVM tests, as was done for row content.
4. **P-12, P-13 and P-15** (messages, loading, no second tap while ticking): look at each, or accept it on TasksWidgetContentTest.
5. **The device-safety record** (copy only; the synced-journal incident; adb conduct): confirm it. This resolves the 3 flagged judgment prohibitions.
6. **The journal-copy files in `/data/local/tmp`:** remove them or accept them.

If the user accepts items 1–4 on the existing JVM tests, the way they accepted the row content, record each acceptance as an `overrides:` entry; items 5 and 6 still need their own answer. The phase then has no open must-have.

## Gaps Summary

There are no gaps. Nothing is missing, stubbed or unwired. The code achieves the phase goal: a home-screen widget that lists the next pending tasks, ticks them in place through the app's own verified pipeline, opens the composer and the task, and refreshes while the app lives. The `human_needed` status comes from device checks of plan 06-08 that were neither run nor accepted (two backstops, A10 and A15, among them), and from three judgment-tier prohibitions that only the session record attests. Warnings W1–W4 are documentation and build-config hygiene, and do not block the goal.

---

_Verified: 2026-12-15T03:28:36Z_
_Verifier: Claude (gsd-verifier)_
