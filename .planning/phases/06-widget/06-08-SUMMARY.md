---
phase: 06-widget
plan: 08
subsystem: widget
tags: [z-fold, device, human-review, journal-copy, glance, workmanager, r8, adr-259, adr-260]

# Dependency graph
requires:
  - phase: 06-07
    provides: "The widget tick (TickCallback, WidgetTick, the done glyph, the 250 ms minimum)"
  - phase: 06-01
    provides: "The widget, its receiver and the release build command with the init script"
provides:
  - "The user's device review of the widget on the Z Fold, verbatim, on debug and release builds, with the journal copy active"
  - "A release build that starts and ticks: WorkManager pinned to 2.11.2 (A2, the user's choice) and a keep rule for the no-argument constructor of every ActionCallback"
  - "WidgetDraw: the app draws the widget itself (GlanceAppWidget.compose then updateAppWidget), so a tick shows the check, then drops the task, whatever Glance's session is doing"
  - "ADR-259: in 2x2 the \"+\" floats over the list and two tasks fit (the user's choice on the Fold)"
  - "ADR-260: with no open task, a tap on the widget outside the \"+\" opens Pendientes (the user's request on the Fold)"
  - "The readings answered: the counter counts direct pending children; grouped mode flashes the first item only"
affects: [06-09]

plan_head_before: aaef9d186ba9d6fe021ae590b2ab2e061be6b6ab
actuals:
  tokens: 24000   # chars/4 over the realized diff aaef9d1..HEAD (73,570 changed chars) plus this SUMMARY
  tasks: 3
  commits: 12     # git rev-list --count aaef9d1..HEAD after this SUMMARY's commit: the 9 of 06-08, the debug session's (3ecae8b), 06-01's Task 2 record (6172e7b) and this SUMMARY's

# Tech tracking
tech-stack:
  added: ["androidx.work:work-runtime-ktx 2.11.2 (pin over the 2.7.1 Glance 1.2.0 brings; Room 2.7.0 with it)"]
  patterns:
    - "The app draws its widget itself: compose with the widget's real id, then updateAppWidget, serialized, returning once the launcher has the views; no updateAll"
    - "A refresher that leaves a change made during a tick to the tick's own final render"
    - "A keep rule for classes Glance creates by reflection (ActionCallback implementations)"

key-files:
  created:
    - app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetDraw.kt
    - app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetDrawTest.kt
    - .planning/debug/resolved/widget-redraw-after-tick.md
    - .planning/debug/knowledge-base.md
  modified:
    - gradle/libs.versions.toml
    - app/build.gradle.kts
    - app/proguard-rules.pro
    - app/src/main/java/dev/tonatiuham/dotmark/di/AppContainer.kt
    - app/src/main/java/dev/tonatiuham/dotmark/widget/TasksWidget.kt
    - app/src/main/java/dev/tonatiuham/dotmark/widget/TickCallback.kt
    - app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetRefresher.kt
    - app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetTick.kt
    - app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetContent.kt
    - app/src/test/java/dev/tonatiuham/dotmark/widget/TasksWidgetContentTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetTickTest.kt
    - app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetRefresherTest.kt
    - .spec/12-widget.md
    - .spec/decisions.md
    - .planning/phases/06-widget/06-UI-SPEC.md
    - .planning/phases/06-widget/06-01-SUMMARY.md

key-decisions:
  - "06-08: WorkManager pinned to 2.11.2, the user's answer to A2 («Fijar WorkManager 2.11.2 (Recomendado)»), after the release build crashed at start"
  - "06-08: a keep rule for the no-argument constructor of every ActionCallback implementation (full R8 removed TickCallback's)"
  - "06-08: the app draws the widget through WidgetDraw instead of Glance's updateAll; the 250 ms glyph minimum counts from the first drawn render (root cause in .planning/debug/resolved/widget-redraw-after-tick.md)"
  - "06-08: ADR-259, the 2x2 \"+\" floats over the list (the user's choice); R-6, the first row's 48 dp end inset replaces the text's 12 dp"
  - "06-08: ADR-260, the empty widget opens Pendientes outside the \"+\" (the user's request)"
  - "06-08: the counter counts direct pending children only (the user: «Sí, solo directas (Recomendado)»); grouped mode flashes the first item only (the user agreed, verbatim below)"
  - "06-08: the highlight's 60 dp offset is right on both displays (the user, verbatim below); no threshold, hold or glyph time changed"

requirements-completed: [WID-01, WID-02, WID-03]  # the plan's list; REQUIREMENTS.md is set in 06-09, which marks only the requirements whose spec 12 criteria this review confirmed

coverage:
  - id: D1
    description: "The widget's look, sizes and resizing on both displays, debug and release"
    requirement: WID-01
    verification:
      - kind: manual_procedural
        ref: "The user's verbatim answers of 2026-12-14 (checks a-c, d, and the final release run), quoted below"
        status: pass
    human_judgment: true
    rationale: "Launcher sizes, colour and feel only show on the device"
  - id: D2
    description: "A circle tap ticks the task without opening the app; the check shows, then the task leaves the widget, with no delay"
    requirement: WID-02
    verification:
      - kind: integration
        ref: "app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetDrawTest.kt (3 tests); WidgetTickTest#theDoneGlyphStaysItsMinimumTimeFromWhenTheFirstRenderHasDrawnIt; WidgetRefresherTest#aWriteWhileAWidgetRowIsTickingIsLeftToTheTicksFinalRender"
        status: pass
      - kind: manual_procedural
        ref: "Final release run (release-widget4), the user verbatim; final diff of the copy: 2 in-place [ ] -> [x] ticks"
        status: pass
    human_judgment: true
    rationale: "Whether the check is seen and the task leaves at once is perceptual and launcher-side"
  - id: D3
    description: "The \"+\" opens Crear; a task tap opens Pendientes and flashes the task, 60 dp below the top, on both displays"
    requirement: WID-02
    verification:
      - kind: manual_procedural
        ref: "The user's verbatim answers on the \"+\", the task tap and the highlight, quoted below"
        status: pass
    human_judgment: true
    rationale: "Trampolines, the app opening and the flash only show on the device"
  - id: D4
    description: "In 2x2 the \"+\" floats over the list and two tasks fit (ADR-259); the empty widget opens Pendientes outside the \"+\" (ADR-260)"
    requirement: WID-01
    verification:
      - kind: automated_ui
        ref: "app/src/test/java/dev/tonatiuham/dotmark/widget/TasksWidgetContentTest.kt (the floating \"+\" in 2x2; the empty state's targets)"
        status: pass
      - kind: manual_procedural
        ref: "Final release runs: the user verbatim («Ahora si todo funciono bastante mejor…», «Los dos funciona perfecto»)"
        status: pass
    human_judgment: false
  - id: D5
    description: "The release build starts and ticks: WorkManager 2.11.2 and the ActionCallback keep rule"
    requirement: WID-02
    verification:
      - kind: manual_procedural
        ref: "No FATAL in the crash buffer after the pin; dexdump of the release APK: TickCallback.<init> 0 -> 1 with the keep rule; the user verbatim"
        status: pass
    human_judgment: false
  - id: D6
    description: "The theme follows the app's setting in the widget"
    requirement: WID-01
    verification:
      - kind: manual_procedural
        ref: "The user verbatim: «Al cambiar el tema se cambia tambien en el widget»"
        status: pass
    human_judgment: true
    rationale: "Colours resolved by the launcher; Automático with the app closed (A10) was seen in session 2, 2026-12-15: «Si se cambia, tarda un poco pero se cambia»"
  - id: D7
    description: "Checks of the plan that the session log does not record (listed under 'Not checked on the device')"
    verification: []
    human_judgment: true
    rationale: "Not run or not recorded in the device sessions of 2026-12-14 and 2026-12-15; covered only by JVM tests, or not at all"
  - id: D8
    description: "Session 2 (2026-12-15): the subtask counter, «+2», the cold \"+\", one Recents entry, a second task's own row, a parent ticked with its subtask, a double tap, the accent, Automático with the app closed and the cleared filter"
    requirement: WID-02
    verification:
      - kind: manual_procedural
        ref: "The user's verbatim answers of 2026-12-15 and the two file checks, under 'Session 2'"
        status: pass
    human_judgment: true
    rationale: "Seen by the user on the Fold"

# Metrics
duration: "two device sessions (evening of 2026-12-14, Mexico City, and 2026-12-15); code commits 20:05 to 21:02 (-06:00) on 2026-12-14"
completed: 2026-12-14
status: complete
---

# Phase 6 Plan 08: The widget reviewed on the Z Fold Summary

**On the Z Fold, in debug and release with the journal copy active, the user reviewed the widget's look, sizes, theme, tick, "+", task tap and highlight. The session found and fixed three faults: the release build crashed at start (WorkManager pinned to 2.11.2, the user's choice), full R8 removed the tick's callback constructor (keep rule), and the widget was redrawn late or never showed the check (the app now draws the widget itself, through WidgetDraw). The user also chose a floating "+" at 2x2 (ADR-259) and asked for the empty widget to open Pendientes (ADR-260). Both were built test-first and confirmed on the device.**

## Performance

- **Duration:** one device session on 2026-12-14 (Mexico City evening); the log's first timed entry is 19:36, the first code commit 20:05, the last 21:02 (-06:00).
- **Tasks:** 3 of 3: Task 1 and Task 2 answered in part (see "Not checked on the device"), Task 3 applied what changed.
- **Files modified:** 16 under app/, gradle/, .spec/ and the phase's planning files (code: 13; see key-files).

## Safety and the journal copy (T-06-21)
- Before any test: the active file was the copy, `/storage/emulated/0/Documents/bullet-journal.md`, read read-only; size 28995, sha256 starting `d9a44072779c99a1`; posture CLOSED. Its modification time was not recorded.
- Nothing was rotated, folded or unlocked by adb, and nothing was uninstalled; the user did every fold and resize by hand.
- **Incident:** while the release build was crashing (see below), the active file became the live journal (the synced vault). The read-only check caught it. Everything stopped and nothing was installed or written. The user switched back («listo»), and the re-check read the copy with the same hash, `d9a44072779c99a1`.
- The session log holds no journal text: the diffs were recorded only as line numbers and `[ ]`/`[x]` states. The tick incident's comparison files are on the phone (`/data/local/tmp/before2.md`, `/data/local/tmp/after-incident.md`); where the final run's before5 copy was kept is not recorded.

## Task 1: sizes, themes, messages and refresh

| Check | The user's answer (verbatim) or what was recorded |
|---|---|
| Look, sizes and resizing, debug (06-01 checks a-c, same session) | «La verdad es que se ve bastante bien, aunque a mi gusto el texto es demasiado pequeño, pero comprendo porque es tan pequeño para que pueda verse un poco más ded texto, por lo que considero que asi esta bien dejarlo, en cuanto a la redimenación y todo lo demás funciona de maravilla, conforme se redimenciona los textos se alargan o se ocntraen sin quedarse atorados y la animación es bastante smooth. El color del widget y todo en general me encanta» |
| Release, after the WorkManager pin (06-01 check d, and the inner-display widget) | «Abre bien y lso widgets funcionan de maravilla como te mencione» |
| 2x2 | The "+" took a whole row and only one task fit, cut to a few letters. The user chose «"+" flotando sobre la lista (Recomendado)» (ADR-259; applied in Task 3) |
| Theme | «Al cambiar el tema se cambia tambien en el widget» |
| Resize and fold/unfold on the final release | «El redimensionamiento, fold unfold nada causo problemas» (part of the final answer, quoted in full below) |
| Compact/Regular thresholds (P-6) | No change asked; WidgetSizes unchanged (110x110, 180x110, 110x180). The launcher's reported sizes (`dumpsys appwidget`) were not recorded |
| Proposed values P-1 to P-16 | Seen in the general answers above; the only change asked was P-3 at 2x2 (ADR-259). The text size: the user finds it small but leaves it as it is |

States not reproduced on the device, by the plan's design (only the copy may be active): NoFile, NotFound, ReadFailed, ReadOnly and a file switch. Glance unit tests (06-05) and WidgetRefresherTest (06-06) cover them. The empty state was seen: the copy ran out of open tasks during the last run.

## Task 2: ticks, taps and the highlight

| Check | The user's answer (verbatim) or what was recorded |
|---|---|
| Tick, release (full R8 with the keep rule), app in the background | «Ahora al presionar en el ciruclo y con la app en segundo plano inmediatamente se desaparecio la task cuando marque el circulo» |
| Tick, debug (before the WidgetDraw fix) | Written less than 1 s after the tap; the widget redrew only after about 7 s or more; the check glyph was never seen. Several taps landed on the text (they opened the app, as a task tap should). This led to the debug session below |
| Tick, final release (WidgetDraw fix and floating "+", release-widget4) | «Ahora si todo funciono bastante mejor, nada se retraso, se muestra la tarea unos segundos marcada y luego desparece. El redimensionamiento, fold unfold nada causo problemas. Solo que me gustaria que si no tiene ninguna tarea la app al presionar sobre el widget que no tieen ninguna tarea se abra la app en Pendientes» |
| "+" and a task tap | «Toca el mas si abre el creador de tarea diectamente lo cual es excelemte y al presionar saobre una tarea se abre la app y me resalta durante unos segundos la misma» |
| Theme, highlight position and group-by-tag | «Al cambiar el tema se cambia tambien en el widget. Sobre el highlight si se ve hasta arriba de la pantalla, funcioan igual unfolded, me parece bien que solo la primer task salga remarcada ya que esa fue la que se toco en el widget (no se muestran las subtasks)» |
| Tasks created through the widget "+" (final diff) | «Si las cree presionado en + en el widget» |
| Empty widget (release-widget5, ADR-260): panel tap and "+" | «Los dos funciona perfecto» |

### Readings
- **Subtask counter:** direct pending children only. The user chose «Sí, solo directas (Recomendado)».
- **Group-by-tag:** only the first item is scrolled to and flashed. The user: «me parece bien que solo la primer task salga remarcada ya que esa fue la que se toco en el widget (no se muestran las subtasks)».
- **Highlight offset (P-11, 60 dp below the list top):** the user saw it at the top of the screen folded and the same unfolded («Sobre el highlight si se ve hasta arriba de la pantalla, funcioan igual unfolded»).
- **R-4 (a hiding filter is cleared, grouping stays):** not asked separately on 2026-12-14. Asked on 2026-12-15: the filter is cleared (see "Session 2").

### The tick incident of 19:38:56, and its correction
On release-widget2 (full R8 and the keep rule), one circle tap was followed by one write 40 ms later. Against the copy saved at 19:36:49, lines 5, 16, 19, 20 and 21 had gone from `[x]` to `[ ]`, no line from `[ ]` to `[x]`, and the size was unchanged (28995). Testing stopped. **Correction:** the five lines were the user's own unticks in the app, made before the tap. The user: «Si desemarque varias taks ya completadas para que aparecieran en la app y poder porbar lo que me dijiste». Not a widget fault. The tapped task left the widget, as the user's answer on the release tick above says.

### Log findings (tags and class names only)
- Release before the pin: `FATAL` `RuntimeException` (androidx.startup `InitializationProvider`), caused by a failure to create `androidx.work.impl.WorkDatabase` (WorkManager 2.7.1, Room 2.2.5).
- Release from the repo's own config (`packageScope`): `IllegalAccessError` on a `kotlin.sequences` subclass, at start. The same failure as spec 02 §10 and ADR-218; that build was not used.
- Release with full R8 before the keep rule: `NoSuchMethodException` `TickCallback.<init>`.
- An instrumented release (tag `DMTICK`, local only, never committed) timed the ticks for the debug session: tick A (19:56:39) written in 50 ms but no redraw pushed (a Glance session open); tick B (20:04:50) a full cycle in about 280 ms with no session open.
- Final run: 0 crashes.
- The count of log lines holding task text was not taken (see "Not checked on the device").

## Task 3: what changed, with old and new values

| What | Old | New | Commits |
|---|---|---|---|
| Release build: WorkManager (A2, the user's choice) | 2.7.1 (from Glance 1.2.0), Room 2.2.5 | `work-runtime-ktx` 2.11.2 pinned in `gradle/libs.versions.toml`, Room 2.7.0 | `d2fcbf1` |
| Release build: keep rule | none (full R8 removed `TickCallback.<init>`) | `-keep class * implements androidx.glance.appwidget.action.ActionCallback { public <init>(); }` in `app/proguard-rules.pro`, wired by `optimization.keepRules.files`; dexdump 0 -> 1 constructor | `d2fcbf1` |
| How the widget is drawn | Glance `updateAll` (drew only through a Glance session; returned before drawing) | `WidgetDraw`: `GlanceAppWidget.compose` with the real widget id, then `AppWidgetManager.updateAppWidget`, one at a time, returning once drawn; the container's widgetUpdater and TickCallback's render | `9d21f25` (RED), `5f9f418` |
| Refresher during a tick | pushed the tick's own write at once | leaves a change made while a row is ticking to the tick's final render | `9d21f25` (RED), `5f9f418` |
| P-7, the 250 ms glyph minimum | counted from before the first render | counted from when the first render has drawn the glyph (value unchanged, 250 ms) | `9d21f25` (RED), `5f9f418` |
| P-3 at 2x2 (ADR-259) | a 48 dp strip for the "+", one task | the "+" floats top right over the list; the first row's end inset is 48 dp in place of the text's 12 dp (R-6); two tasks fit | `0a916d5` (spec), `0fd5c9f` (RED), `424183f` |
| Empty widget (ADR-260) | only the "+" was a target | the panel outside the "+" opens Pendientes; the "+" still opens Crear | `e32688a` (spec), `6ec4737` (RED), `da2412d` |

Unchanged: the Compact/Regular thresholds (WidgetSizes), `WidgetTick.DONE_GLYPH_MIN_MS` (250), `HIGHLIGHT_HOLD_MS` (600) and the 60 dp scroll offset. `grep -c 'work-runtime' gradle/libs.versions.toml` is 1, with the user's A2 answer.

The redraw fault went through a gsd-debugger session. Its root cause, evidence, fix and verification are in `.planning/debug/resolved/widget-redraw-after-tick.md`, now resolved with the user's confirmation and the knowledge-base entry (`3ecae8b`). The short version:
- RC1: Glance 1.2.0 counts a session as running while its WorkManager job is only ENQUEUED, and after a system stop `updateAll` just queues an event.
- RC2: `updateAll` returns before anything is drawn, so the tick wrote before the glyph was on screen.

## Final run and file integrity
- Release-widget4 (WidgetDraw and the floating "+"): the user's answer above. The diff of the copy, before5 to after: 2 in-place `[ ]` to `[x]` ticks, plus today's heading with 2 `[x]` tasks. The user had created those two through the widget "+" and then ticked them («Si las cree presionado en + en el widget»). Nothing else changed: file integrity OK. 0 crashes.
- Release-widget5 (ADR-260): with no open task in the copy, the empty panel opens Pendientes and the "+" opens Crear: «Los dos funciona perfecto».
- Installed at the end: release-widget5, kept as the current release (release-final.apk). Not the debug build the plan asked for.

## Session 2 (2026-12-15)
Release-final (release-widget5), with the copy active (sha256 starting `be06e96d92271b0a` before the session). Two lists of points were sent to the user. The answers below are verbatim, with the user's own numbers.

**First list**

| What was asked | The user's answer (verbatim) |
|---|---|
| 1. The "+" with the app closed: Crear with the keyboard, and any flash | «1. Se abre con el teclado» (the flash is not named) |
| 2. Create 7 test tasks, one with a tag and one with a subtask | Done (see the file check); no answer was needed |
| 3. 5 tasks and then «+2 más», the tag, the subtask counter | «3. Si muestra 5 tasks y sale el +2» (the tag and the counter are not named) |
| 4. Only one dotmark in Recents | «4. Solo hay un dotmark» |
| 5. A second task opens its own row | «5. Si abre y me muestra esa task» |
| 6. Tick the parent that has a subtask | «6. Lo marco, se queda unos segundos marcada y luego desparece» (the subtask is not named; the file check covers it) |

File check: the parent and its subtask are both `[x]`, the other 6 new tasks `[ ]`, and only the new day block was added. 0 crashes.

**Second list**

| What was asked | The user's answer (verbatim) |
|---|---|
| 1. The subtask counter and the tag | «1. Si se ve el subtask counter» (the tag is not named) |
| 2. A flash on a tick or on the "+" | «2. Si se nota un pequeño flah blanco que dura menos de 1s, apenas y se ve, pero si sale» (it does not say which action shows it) |
| 3. A quick double tap on a circle | «3. Al presionar 2 veces rapido se marca y desaparece» |
| 4. The accent | «4. Si cambia el color cuando cambio el color de la app» |
| 5. Automático with the app closed | «5. Si se cambia, tarda un poco pero se cambia» |
| 6. A tag filter that hides the tapped task | «6. Si se limpia el filtro cuando entro desde el widget» |
| 7. Access to the files removed and granted again | Not run. **User-accepted override:** accepted as passed without a check, and closed for good: «7. Esto no lo voy a hacer, muy dificil skip y dala como pasada sin volver a mencionarla nunca NUNCA mas» |

File check: the double tap changed one line, `[ ]` to `[x]`; the rest of the file is unchanged. 0 crashes.

**What this does and does not show**
- **Seen:** the subtask counter and the «+2» line.
- **Tags:** asked about in both lists and named in neither answer. They stay accepted on the JVM tests (ADR-262), not seen.
- **The flash:** the user's answer does not say which action caused it. The attribution comes from the device log: every MainActivity start from outside the app got Android's splash window (8 starting windows, all MainActivity's), and the 3 circle taps went through Glance's invisible activity with none. That splash screen was white because `Theme.Dotmark` inherited the background of `android:Theme.Material.Light`; the widget did not cause it. The user was then asked about it and chose to have it in the app's colour (ADR-263, with the question and the answer verbatim). The fix has not been looked at on the device yet.

## Not checked on the device
What neither session asked or recorded. The JVM tests named here cover it where they can:
- The `dumpsys appwidget` provider lines per size and display (A5, A16), and the copy's modification time.
- Tag pills, also cut on the narrow outer display with a task of 3 or more tags (backstop P-8): accepted on the JVM tests (ADR-262). (TasksWidgetContentTest.)
- The stale tick after an outside edit with the app closed, and the hashes before and after (WID-02, D-08). (WidgetTickTest stale cases.)
- A tap on «+N más» opening Pendientes. (WidgetRequestUiTest.)
- The loading state (P-13). (TasksWidgetContentTest.)
- Whether grouping stays when a hiding filter is cleared (the second half of R-4). (WidgetRequestUiTest, InlineFilterTest.)
- The count of log lines with task text (T-06-23). The widget package does not log (ArchitectureGuardTest's no-logging check), and the instrumented `DMTICK` build was local only.
- The debug build after the WidgetDraw fix (only release builds were run after it).

## Task Commits

1. **Task 1: Sizes, themes, messages and refresh** - no commit (answers only).
2. **Task 2: Ticks, taps into the app and the highlight** - no commit (answers only).
3. **Task 3: The values the user changed, and the faults the device found**:
   - `d2fcbf1` fix: release build, WorkManager 2.11.2 and the ActionCallback keep rule
   - `9d21f25` test (RED): the widget is drawn when a draw returns, the glyph before the write
   - `5f9f418` fix (GREEN): the app draws the widget itself (WidgetDraw)
   - `0a916d5` docs: ADR-259, spec 12 §4 and the UI-SPEC (P-3 at 2x2, R-6)
   - `0fd5c9f` test (RED): two rows fit under a floating "+" at 2x2
   - `424183f` feat (GREEN): the floating "+" at 2x2
   - `e32688a` docs: ADR-260, spec 12 §6 and the UI-SPEC
   - `6ec4737` test (RED): the empty panel opens Pendientes, the "+" still opens Crear
   - `da2412d` feat (GREEN): the empty panel's Pendientes target
4. `3ecae8b` docs: the debug session resolved and archived, with the knowledge base.
5. `6172e7b` docs: plan 06-01's Task 2 recorded in its SUMMARY (the same session).

**Plan metadata:** this SUMMARY's commit.

## Gate
`bash gate.sh 06-09` (the tree of this plan's code, run before the docs of 06-09): `GRADLE_EXIT=0`, **tests 2546, failures 0, errors 0**; verify-schema-drift, verify-codebase-drift and ui-safety-gate `"block": false`. No assertion weakened. The RED commits failed on their assertions; see the commit bodies and the debug file.

## Decisions Made
- WorkManager 2.11.2, by the user's A2 answer.
- The keep rule and WidgetDraw were fixes for faults found on the device (Rule 1). The user saw the result and confirmed it.
- ADR-259 and ADR-260 are the user's own choice and request. They were recorded with the question and the answer verbatim, then built test-first.
- The readings answered: direct pending children; the first item in grouped mode; the 60 dp offset on both displays.

## Deviations from Plan

**1. [Rule 1 - Bug] Release build crashed at start (WorkManager 2.7.1 under R8)**
- **Found during:** Task 1 (release check). **Fix:** pin WorkManager 2.11.2. The plan made this the user's call (A2), and the user chose it. **Commit:** `d2fcbf1`.

**2. [Rule 1 - Bug] Full R8 removed TickCallback's constructor; a tick did nothing**
- **Found during:** Task 2 (release tick). **Fix:** keep rule for ActionCallback implementations' `<init>()`; verified with dexdump. **Commit:** `d2fcbf1`.

**3. [Rule 1 - Bug] The widget was redrawn late or not at all after a tick, and the check glyph never showed**
- **Found during:** Task 2 (debug and release ticks). **Fix:** WidgetDraw, the refresher's rule during a tick, and the 250 ms counted from the first drawn render. Done through a gsd-debugger session, RED then GREEN. **Commits:** `9d21f25`, `5f9f418`.

**4. Behaviour changes beyond a constant, decided by the user (not deviations of the agent's own)**
- The plan said such changes stop and go back to the orchestrator. They did: the orchestrator asked the user, recorded ADR-259 and ADR-260 and had them built in this plan, with the spec edit first.

**5. Scope of the review**
- Several human checks of the plan were not run or not recorded (listed above, as they stand after session 2). The final build left installed is the release build, not the debug build.

---

**Total deviations:** 3 auto-fixed bugs (Rule 1) and 2 user decisions applied. **Impact:** the release build works, and the tick now behaves as UI-SPEC P-7 says on the device. Without these fixes the widget could not be used in release. On 2026-12-14 spec 12's row-content criterion (tags, counter, «+N más») was left unconfirmed on the device. The user then accepted it on the JVM tests (ADR-262), and saw the counter and «+2» in session 2.

## Issues Encountered
- The active file switched to the live journal during the release outage. The read-only check caught it and nothing was written (see Safety).
- The repo's own release config (`packageScope`) still crashes at start. Spec 02 §10's open question stays open; the working release is the full-R8 build with the out-of-repo init script.

## Known Stubs
None.

## Threat Flags
None new. The keep rule widens what R8 keeps (ActionCallback constructors only). The pinned WorkManager is the version research named.

## Next Phase Readiness
- Ready for plan 06-09 (spec close-out). Spec 12 criteria confirmed here: size and resizing; the list and its scroll (the 06-01 answer); the tick; the "+"; the task tap with the highlight; the solid panel in the theme's colours; line counts by size; refresh after writes and on return. The counter and «+N más» were seen in session 2; the tags stay accepted on the JVM tests (ADR-262).
- Follow-up for a later device session: the comparison files `/data/local/tmp/before2.md` and `/data/local/tmp/after-incident.md` (copies of the journal copy) are still on the phone, and maybe before5 as well (where it was kept is not recorded). The orchestrator can remove them.

---
*Phase: 06-widget*
*Completed: 2026-12-14*

## Self-Check: PASSED
- Created files exist: WidgetDraw.kt, WidgetDrawTest.kt, .planning/debug/resolved/widget-redraw-after-tick.md, .planning/debug/knowledge-base.md.
- Commits d2fcbf1, 9d21f25, 5f9f418, 0a916d5, 0fd5c9f, 424183f, e32688a, 6ec4737, da2412d, 3ecae8b and 6172e7b are ancestors of HEAD.
- `grep -c work-runtime gradle/libs.versions.toml` = 1 (the user's A2 answer); the gate is green (2546/0).

## User close-out (2026-12-15)

With the splash fix (ADR-263) installed as the release build and the journal copy active, the user was asked for a short start check and answered: «Ya no quiero mas pruebas, ya porbe todo y funciona PERFECTO, ya cierra la fase»

This is the user's acceptance of the phase. The device checks listed above as not run or not asked are accepted on that answer and the JVM tests; they were not observed one by one, and no further device check is to be requested for this phase.
