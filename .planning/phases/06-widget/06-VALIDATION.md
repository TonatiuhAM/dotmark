---
phase: "6"
slug: "widget"
# status lifecycle: draft (seeded by plan-phase) → validated (set by validate-phase §6)
# audit-milestone §5.5 distinguishes NOT-VALIDATED (draft) from PARTIAL (validated + nyquist_compliant: false) (#2117)
status: draft
nyquist_compliant: false
wave_0_complete: true
created: "2026-12-13"
---

# Phase 6 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.
> Source: `06-RESEARCH.md` "## Validation Architecture" and "## Security Domain"; `06-UI-SPEC.md` "## UI Considerations"; requirements WID-01, WID-02 and WID-03 (`.planning/REQUIREMENTS.md`, `.spec/12-widget.md` §7, ADR-258).
> Plans: 06-01 and 06-03 (wave 1), 06-02 and 06-04 (wave 2), 06-05 and 06-06 (wave 3), 06-07 (wave 4), 06-08 on the Z Fold (wave 5), 06-09 spec close-out (wave 6). No WID requirement is complete before 06-09, after the device review of 06-08.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4.13.2 + Robolectric 4.18.1 (`@Config(sdk = [36])`) + `androidx.compose.ui:ui-test-junit4` (BOM 2026.02.01) + `kotlinx-coroutines-test` 1.11.0; new in 06-01: `androidx.glance:glance-testing` and `glance-appwidget-testing` 1.2.0 (`runGlanceAppWidgetUnitTest`, `provideComposable`, `setAppWidgetSize`, click-action matchers) |
| **Config file** | none beyond `app/build.gradle.kts` (`unitTests.isIncludeAndroidResources = true`); per-class `@Config(sdk = [36])`; Glance tests set the application context and the widget size |
| **Quick run command** | `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew :app:testDebugUnitTest --tests 'dev.tonatiuham.dotmark.widget.*' --tests 'dev.tonatiuham.dotmark.domain.Widget*'` plus the class a task names |
| **Full suite command** | `bash /home/tona/.config/claude/jobs/89ef0cbb/tmp/gate.sh <label>` (runs `./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug`, prints `GRADLE_EXIT` and the test counts; baseline 2408 tests, 0 failures) |
| **Release build (device plans)** | `JAVA_HOME=/usr/local/android-studio/jbr ANDROID_HOME=/home/tona/Android/Sdk ./gradlew -I /home/tona/.config/claude/jobs/89ef0cbb/tmp/no-package-scope.init.gradle :app:assembleRelease` with the debug-keystore injected signing properties (the 05-09 command) |
| **Estimated runtime** | quick: about 60 s per run of a few classes (Gradle start included); full gate: several minutes |

---

## Sampling Rate

- **After every task commit:** the task's own `<automated>` command (the touched test classes, plus ArchitectureGuardTest where ui/, domain/ or widget/ change).
- **After every plan wave:** the full gate (`gate.sh`), green with no failures and more tests than before.
- **Before `/gsd-verify-work`:** the full gate green, and every human check of 06-01 and 06-08 answered in their SUMMARYs.
- **Max feedback latency:** about 60 s for a task's command (Gradle-bound).

---

## Per-Task Verification Map

Commands are `--tests` filters for the quick run command unless shown in full. "W0" = file created by the task itself, test first (TDD: RED committed, then GREEN).

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 06-01-T1 | 06-01 | 1 | WID-01 | T-06-01, T-06-02 | Receiver not exported; the widget reads only through AppContainer's repository | Glance unit + Robolectric + pure unit + source scan | `--tests 'dev.tonatiuham.dotmark.widget.*' --tests '*WidgetTasksTest' --tests '*ArchitectureGuardTest' --tests '*MainActivitySmokeTest' :app:assembleDebug` (rows = home's first-level `[ ]` tasks in order, at most 5; ensureStarted once; manifest and provider XML) | ❌ W0 | ✅ green (gate 2546/0) |
| 06-01-T2 | 06-01 | 1 | WID-01 | T-06-03, T-06-04 | Nothing runs on the device unless the copy is active; release APK with R8 | release build + device | the 05-09 release command; the read-only active-file check | n/a | ✅ device 2026-12-14: copy active (read-only check); release built (init script) and run after the WorkManager pin; answers in 06-01-SUMMARY |
| 06-02-T1 | 06-02 | 2 | WID-01 | — | N/A | pure unit | `--tests '*WidgetTasksTest' --tests '*HomeBlocksTest' --tests '*ArchitectureGuardTest'` (overflow, tags, pending subtasks, key parity with showNotes on and off) | ❌ W0 | ✅ green |
| 06-02-T2 | 06-02 | 2 | WID-02 | T-06-05, T-06-20 | A stale reference matches nothing changed; decode never throws | pure unit | `:core:test --tests '*WidgetTaskRefTest' --tests '*WidgetTasksTest'` (round trip with hostile text; shifted, edited, deleted, duplicated, moved, child-changed) | ❌ W0 | ✅ green |
| 06-03-T1 | 06-03 | 1 | WID-02 | T-06-11, T-06-12 | Requests only navigate; only the key travels, in extras | Robolectric + Compose | `--tests '*WidgetRequestTest' --tests '*WidgetRequestUiTest' --tests '*MainActivitySmokeTest' --tests '*TracerEndToEndTest'` ("+" opens the composer after Loaded, cold too; dropped on NoFile; bytes equal) | ❌ W0 | ✅ green |
| 06-03-T2 | 06-03 | 1 | WID-02 | T-06-11, T-06-13 | Handled once; never writes | Robolectric + Compose | `--tests '*WidgetRequestUiTest' --tests '*WidgetRequestTest' --tests '*MainActivitySmokeTest' --tests '*ProcessDeathTest' --tests '*InlineFilterTest'` (task, "+N más", message; hiding filter cleared, grouping kept; recreate; onNewIntent) | ❌ W0 | ✅ green |
| 06-04-T1 | 06-04 | 2 | WID-02 | T-06-17 | A stale key scrolls and flashes nothing | Robolectric + Compose (`mainClock.autoAdvance = false`) | `--tests '*WidgetHighlightTest' --tests '*WidgetRequestUiTest' --tests '*ArchitectureGuardTest' --tests '*HomeBlocksUiTest'` (in view, 180 + 600 + 180 ms, 150 with reduce motion, motion table) | ❌ W0 | ✅ green |
| 06-04-T2 | 06-04 | 2 | WID-02 | T-06-17 | N/A | Robolectric + Compose | `--tests '*WidgetHighlightTest' --tests '*WidgetRequestUiTest' --tests '*InlineFilterTest' --tests '*ArchitectureGuardTest'` (grouped mode first item, cleared filter, once only) | ✅ (T1) | ✅ green |
| 06-05-T1 | 06-05 | 3 | WID-01, WID-02 | T-06-25 | Every start intent goes through WidgetRequest | Glance unit | `--tests 'dev.tonatiuham.dotmark.widget.*' --tests '*ArchitectureGuardTest' :app:assembleDebug` (Compact and Regular, pills, counter, "+N más", taps, TalkBack) | ✅ (06-01) | ✅ green |
| 06-05-T2 | 06-05 | 3 | WID-01, WID-02 | T-06-16 | Task text on the home screen by design | Glance unit + Robolectric | same command (Loading, empty, five messages with Open; palette LIGHT, DARK, AUTOMATIC day/night) | ❌ W0 (`WidgetPaletteTest`) | ✅ green |
| 06-06-T1 | 06-06 | 3 | WID-03 | T-06-15 | No update loop; no background work | unit with a counting WidgetUpdater | `--tests '*WidgetRefresherTest' --tests '*MainActivitySmokeTest' --tests '*TracerEndToEndTest' --tests '*ArchitectureGuardTest'` (own write, external change, file switch, permission, settings; none for invisible changes) | ❌ W0 | ✅ green |
| 06-06-T2 | 06-06 | 3 | WID-03 | T-06-14 | No logging from widget/ | Robolectric + source scan | `--tests '*WidgetRefresherTest' --tests '*ArchitectureGuardTest' --tests '*MainActivitySmokeTest' --tests '*ProcessDeathTest'` (resume refreshes; widget/ scanned) | ✅ (T1) | ✅ green |
| 06-07-T1 | 06-07 | 4 | WID-02 | T-06-07, T-06-08, T-06-10 | Same bytes as the app's tap; own undo stack; nothing written without a file or access | unit with real temp files + ByteDiff | `--tests '*WidgetTickTest' --tests '*TaskUseCasesTest' --tests '*UndoChainTest'` (one line, CRLF, BOM, ADR-089 parity, cold container) | ❌ W0 | ✅ green |
| 06-07-T2 | 06-07 | 4 | WID-02 | T-06-24, T-06-06, T-06-08 | A stale widget writes nothing; the race keeps both writes | unit with real temp files + ByteDiff | `--tests '*WidgetTickTest' --tests '*WidgetTaskRefTest' --tests '*RepositoryDiffTest'` (stale cases, ticking set, 250 ms glyph, concurrent app write) | ✅ (T1) | ✅ green |
| 06-07-T3 | 06-07 | 4 | WID-02 | T-06-09 | A corrupted parameter ticks nothing | Glance unit + full suite | `./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug` (callback per ring; done glyph; no click while ticking) | ✅ (06-01) | ✅ green |
| 06-08-T1 | 06-08 | 5 | WID-01, WID-03 | T-06-21 | Copy only; nothing reproduced that would switch the active file | device + human | the read-only active-file check | n/a | ✅ device 2026-12-14 and 2026-12-15: copy active; themes, Automático with the app closed, accent, counter and «+2» answered; tags accepted on the JVM tests (ADR-262); launcher sizes not recorded (06-08-SUMMARY) |
| 06-08-T2 | 06-08 | 5 | WID-02 | T-06-21, T-06-22, T-06-23 | Hash of the copy unchanged on a stale tick; no task text in the log | device + human | the read-only active-file check | n/a | ⚠️ partial: tick (also a parent with its subtask, and a double tap), "+" (also cold), task taps, highlight, one Recents entry and the readings answered (2026-12-14 and 2026-12-15); the stale tick (hash before and after) and the log count of task text were not run |
| 06-08-T3 | 06-08 | 5 | WID-01, WID-02, WID-03 | — | N/A | full suite | `./gradlew :core:test :app:testDebugUnitTest :app:assembleDebug` (the values the user changed) | ✅ | ✅ green (gate 2546/0; ADR-259, ADR-260 and the three device fixes, each test-first) |
| 06-09-T1 | 06-09 | 6 | WID-01, WID-02, WID-03 | T-06-19 | Only proven criteria are ticked | grep | `test`/`grep` over specs 12, 05, 04 and testing.md | ✅ | ✅ (9 of 9 spec 12 criteria ticked: the plan ticked 8, and the row-content one was ticked in b81c36a on the user's «Darlo por bueno», ADR-262; spec 12 Implementado) |
| 06-09-T2 | 06-09 | 6 | WID-01, WID-02, WID-03 | T-06-19 | No code changes in the close-out | grep + git | `grep` over decisions.md, REQUIREMENTS.md, ROADMAP.md, PROJECT.md; `git diff --quiet HEAD -- app core gradle` | ✅ | ✅ (ADR-261, ADR-262; WID-01, WID-02 and WID-03 complete, WID-01 in b81c36a; no file under app/ or core/ changed; under gradle/, only a comment, in 02ad8a4) |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

---

## Wave 0 Requirements

Each test file is written RED by the task that names it, before its code (no separate Wave-0 plan; 06-01 is the Glance spike research asks for).

- [x] Glance 1.2.0 in `gradle/libs.versions.toml` and `app/build.gradle.kts`, the testing artifacts as `testImplementation` (06-01-T1; A1)
- [x] `widget/WidgetManifestTest.kt`, `widget/WidgetStartTest.kt`, `widget/TasksWidgetContentTest.kt`, `domain/WidgetTasksTest.kt` (06-01-T1)
- [x] `domain/WidgetTaskRefTest.kt` (06-02-T2)
- [x] `widget/WidgetRequestTest.kt`, `ui/WidgetRequestUiTest.kt`, test shadow `ui/AllFilesAccessEnvironment.kt` (06-03)
- [x] `ui/WidgetHighlightTest.kt`; the `"lists/RowHighlight.kt"` entry in `ArchitectureGuardTest.motions` (06-04-T1)
- [x] `widget/WidgetPaletteTest.kt` (06-05-T2)
- [x] `widget/WidgetRefresherTest.kt`; widget/ in ArchitectureGuardTest's no-logging check (06-06)
- [x] `widget/WidgetTickTest.kt` (06-07-T1)
- [x] `AppContainer`'s constructor keeps compiling for every existing test (new members and a defaulted parameter only)

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions | Result |
|----------|-------------|------------|-------------------|--------|
| Glance builds and runs on the device; the picker lists «Pendientes»; 2x2 minimum, resizable; cold process shows the tasks; release APK too | WID-01 | Launcher and Glance session worker exist only on the device (A1, A2, A6) | 06-01-T2 human checks |  ✅ 2026-12-14, debug and release: «La verdad es que se ve bastante bien, […] en cuanto a la redimenación y todo lo demás funciona de maravilla […]»; release after the WorkManager pin: «Abre bien y lso widgets funcionan de maravilla como te mencione». dumpsys lines not recorded |
| Compact/Regular per size on both displays; pills cut on the narrow outer display (backstop) | WID-01 | Launcher sizes per display (A5, A16); the thresholds are set here (unresolved UI consideration) | 06-08-T1, first check; `dumpsys appwidget` provider lines |  ✅ partial: sizes approved as they are, 2x2 changed to a floating "+" (ADR-259); pills on the narrow outer display not seen, accepted on the JVM tests (ADR-262); launcher sizes not recorded |
| AUTOMATIC theme with the app closed: text and tints follow the system (backstop) | WID-01 | Day/night resolved by the launcher (A10) | 06-08-T1, second check |  ✅ 2026-12-15: «Si se cambia, tarda un poco pero se cambia»; Claro and Oscuro from the app, 2026-12-14: «Al cambiar el tema se cambia tambien en el widget» |
| Accent, permission revoked and restored, refresh on return | WID-01, WID-02, WID-03 | System settings and the launcher | 06-08-T1, third check |  ✅ the widget followed the app's changes (a theme change; the user's unticks in the app, whose tasks the user then ticked in the widget); accent, 2026-12-15: «Si cambia el color cuando cambio el color de la app»; the rest closed by the user's override (06-08-SUMMARY, Session 2) |
| Proposed values P-1 to P-16 | WID-01, WID-02 | The agent's discretion, confirmed by eye (UI-SPEC) | 06-08-T1 fourth check and 06-08-T2 |  ✅ partial: P-1 to P-7, P-9 to P-11 and P-14 to P-16 seen (P-3 changed at 2x2, ADR-259; P-9, P-15 and P-16 on 2026-12-15); P-8, P-12 and P-13 not seen (ADR-262) |
| Done glyph visible before the task goes; no trampoline flash, no extra Recents entry (backstops) | WID-02 | A8, A15, P-7: perceptual and launcher-side | 06-08-T2, first check, release and debug |  ✅ glyph (release, after WidgetDraw): «Ahora si todo funciono bastante mejor, nada se retraso, se muestra la tarea unos segundos marcada y luego desparece […]»; Recents, 2026-12-15: «Solo hay un dotmark»; flash, 2026-12-15: «Si se nota un pequeño flah blanco que dura menos de 1s, apenas y se ve, pero si sale», which the device log attributes to Android's splash screen when MainActivity starts, not to the tick (ADR-263; the fix not yet seen on the device); debug not rerun after the fix |
| Stale tick with the app closed writes nothing | WID-02 | End to end on a cold process after an outside edit | 06-08-T2, second check; on-device hash before and after |  ⚠️ not run (WidgetTickTest stale cases cover it) |
| "+" cold and warm; task taps scroll and flash, each its own row; one instance in Recents | WID-02 | A7, A12, P-10, P-11 | 06-08-T2, third check |  ✅ partial: «Toca el mas si abre el creador de tarea diectamente lo cual es excelemte y al presionar saobre una tarea se abre la app y me resalta durante unos segundos la misma»; highlight at the top on both displays; 2026-12-15: the "+" with the app closed «Se abre con el teclado», the second task «Si abre y me muestra esa task», «Solo hay un dotmark»; a tap on «+N más» not asked |
| Readings: direct pending subtasks; grouped mode's first item; hiding filter cleared, grouping kept | WID-01, WID-02 | Spec readings decided by the user (CLAUDE.md rule 3) | 06-08-T2, fourth check |  ✅ partial: counter «Sí, solo directas (Recomendado)»; grouped mode «me parece bien que solo la primer task salga remarcada […]»; R-4, 2026-12-15: «Si se limpia el filtro cuando entro desde el widget» (grouping not named) |

States not reproduced on the device (only the copy may be active): NoFile, NotFound, ReadFailed, ReadOnly and a file switch. They are covered by 06-05 (Glance unit tests) and 06-06 (WidgetRefresherTest).

---

## Validation Sign-Off

- [x] All tasks have `<automated>` verify or Wave 0 dependencies (the device tasks carry the read-only active-file check and their human checks)
- [x] Sampling continuity: no 3 consecutive tasks without automated verify
- [x] Wave 0 covers all MISSING references (each is created RED by its task; ticked as they land)
- [x] No watch-mode flags
- [ ] Feedback latency < 60s (Gradle-bound; a task's command is about a minute)
- [ ] `nyquist_compliant: true` set in frontmatter (by 06-09 once every row is green): **not set**, because row 06-08-T2 is still partial after the session of 2026-12-15 (the stale tick and the log count were not run on the device)

**Approval:** pending
