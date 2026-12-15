---
status: resolved
trigger: "Widget tick with an open Glance session: write happens, but no AppWidgetHost update follows; widget shows the stale ticked task until the launcher redraws it"
created: 2026-12-15T02:06:01Z
updated: 2026-12-15T03:15:00Z
---

## Current Focus

bug_class: Mandelbug for RC1 (the trigger, a system stop of the session job, is environmental and not reproducible off-device); Bohrbug for RC2 (deterministic ordering). Fix verified by deterministic tests of the contract, not by reproducing the stop.

reasoning_checkpoint:
  hypothesis: "Two causes. RC1: updateAll only draws through a live Glance session; Glance 1.2.0 counts a session as running when it is open in its map AND its WorkManager work is RUNNING or ENQUEUED. When the system stops the SessionWorker, WorkManager 2.11.2 puts the work back to ENQUEUED and Glance's doWork does not close the session (only on error), so every update/updateAll until WorkManager re-runs the job only queues an UpdateGlanceState event and nothing is composed or pushed (tick A: 28 s; debug: 7 s). RC2: updateAll is asynchronous even with no session (it returns once a session is enqueued or an event queued); WidgetTick writes as soon as render() returns, so the first composition already sees the task done (tick B log: WRITTEN, then compose ticking=1), and the WidgetRefresher also pushes on the write; the done glyph never reaches the screen and P-7's 250 ms is not on screen."
  confirming_evidence:
    - "GlanceAppWidget$getOrCreateAppWidgetSession$2/$update$4: isSessionRunning true -> session.updateGlance() = channel send only"
    - "SessionManagerImpl.isSessionRunning: hasOpenSession && workerIsRunningOrEnqueued; WorkManagerProxy: state in {RUNNING, ENQUEUED}"
    - "SessionWorker.doWork finally (exception table -> 604): closeSession only if hasError"
    - "WorkManager 2.11.2 WorkerWrapper.resetWorkerStatus: interrupted worker -> setState(ENQUEUED), 'rescheduling for later execution'"
    - "Tick A: renders instant, no SessionWorker started (so isSessionRunning was true), yet no composition reacted to widgetTicks/state changes (so none was live); 19:57:07 WorkManager re-ran the job by itself (no call from us), composed, and the session closed at 19:57:52 = 45 s later (normal timeout after uiReady)"
    - "Tick B: SessionWorker started at once; the log order is provideGlance, WRITTEN, compose ticking=1: the first frame came after the write"
    - "runSession: events are only read after uiReady; recreateOrClose log prints wasOpen=!isOpen (so wasOpen=false = was open)"
  falsification_test: "If, with the new synchronous draw, a test shows the placed widget's views (Robolectric ShadowAppWidgetManager) without the done glyph after the tick's first render, or still showing the task after the final render, RC2 is not the cause of the missing glyph. RC1 would be falsified on the device if, with the fix, a tick right after opening the app still shows nothing until a SessionWorker runs."
  fix_rationale: "Draw without a Glance session: for every placed TasksWidget, GlanceAppWidget.compose(context, realGlanceId) (public, stable; one-shot composition of the same provideGlance with the widget's real id and Responsive sizes, no WorkManager) then AppWidgetManager.updateAppWidget, serialized by a mutex, and returning only once the launcher has the views. This removes the dependency on session state (RC1) and makes render() synchronous (RC2). The refresher leaves changes during a tick to the tick's final render, so the glyph is not removed by the tick's own write. The 250 ms is counted from when the first render has drawn."
  blind_spots: "The exact system stop (JobScheduler onStopJob, Samsung Freecess) is inferred, not logged; the fix does not depend on it. A Glance session started by the launcher (resize, fold/unfold, APPWIDGET_UPDATE) is still reactive and may redraw the task gone one frame (about 200 ms at 5 Hz) after the write. Robolectric cannot reproduce a stopped SessionWorker. Freecess delaying the tap broadcast itself is outside the app."
  candidate_causes:
    - "code: TasksWidget/WidgetTick rely on updateAll being a synchronous, reliable draw (it is neither)"
    - "environment: system stops the SessionWorker job (JobScheduler/Samsung freezer) and WorkManager re-enqueues it"
    - "library (config of Glance): isSessionRunning counts ENQUEUED as running; a cancelled worker leaves the session open"
    - "code (eliminated): provideGlance suspending in ensureStarted/settings().first() -- every run reached uiReady"
  and_gate: "yes: the missing drop needs RC1 (a stopped, still-'running' session); the missing glyph needs RC2 (async render + refresher). Both are fixed by the same change of the draw path plus the refresher rule."

hypothesis: RC1 + RC2 above, confirmed (RED 9d21f25, GREEN 5f9f418)
test: GREEN: WidgetDraw (compose + updateAppWidget, serialized) as the container's widgetUpdater; TickCallback renders through it; refresher skips while ticking; WidgetTick counts 250 ms from after the first render
expecting: done in JVM: 5 targets green, gate 2542/0, R8 release assembles; device check pending
next_action: none; resolved. Confirmed by the user on the Z Fold on 2026-12-14 (release-widget4: WidgetDraw 5f9f418 plus the floating "+" 424183f), see Resolution.human_verification

## Symptoms

expected: after a circle tap, the widget shows the done glyph, then drops the task within about a second, whether or not a Glance session is already open; any redraw after a file/settings change reaches the screen
actual: |
  Tick A (session open from resume refresh + refresher, started 19:56:26/32): onAction runs, both renders (updateAll) return instantly,
  outcome WRITTEN, but no compose and no AppWidgetHost update follow. At 19:57:07 a new SessionWorker starts, provideGlance runs,
  composes ticking=0, but no AppWidgetHost update follows. At 19:57:52 "GlanceSessionManager: Closing session appWidget-34
  wasOpen=false hasError=false events=[]". Earlier sessions also close exactly 45 s after start with wasOpen=false, events=[].
  Stale widget until launcher redraw at 20:04:19.
  Tick B (no session open): onAction, render -> SessionWorker starts at once, compose ticking=1, host update, compose ticking=0, host update, ~280 ms total. Works.
  Debug build: write within 1 s, redraw only after a SessionWorker scheduled ~7 s later; tasks disappeared ~1 min later; done glyph never seen.
errors: none (no exceptions logged)
reproduction: open the app (resume refresh opens a session), then within 45 s tap a widget circle
started: first device check of plan 06-07 (widget tick), Galaxy Z Fold, Android 17, One UI launcher, release build full R8
environment: Samsung FreecessController freezes the process in background

## Eliminated

- hypothesis: provideGlance (ensureStarted, settings().first()) suspends so the composition never becomes ready
  evidence: tick B completed in about 280 ms from the tap, including provideGlance and two pushes; the 19:57:07 run closed at exactly 45 s, which only starts after the first push (uiReady); FileRepository.start is one bounded read
  timestamp: 2026-12-15T02:50Z

- hypothesis: "wasOpen=false" means the session was never opened (a broken session)
  evidence: SessionManagerImpl.recreateOrClose logs "wasOpen=" + !session.isOpen: the flag is inverted; false means the session was open, and with events=[] it is the normal timeout close
  timestamp: 2026-12-15T02:25Z

## Evidence

- timestamp: 2026-12-15T02:20Z
  checked: knowledge base (.planning/debug/knowledge-base.md)
  found: none exists; no prior sessions
  implication: no known-pattern candidate

- timestamp: 2026-12-15T02:25Z
  checked: glance 1.2.0 SessionManagerImpl.recreateOrClose (decompiled)
  found: log is `"wasOpen=" + !session.isOpen` (inverted). Closes when !isOpen || hasError || pendingEvents.isEmpty()
  implication: "wasOpen=false hasError=false events=[]" = session WAS open, no error, no pending events = the normal 45 s timeout close, not a failure

- timestamp: 2026-12-15T02:30Z
  checked: glance 1.2.0 TimeoutOptions defaults, SessionWorkerKt.runSession
  found: initialTimeout 45 s, additionalTime 5 s, idleTimeout 5 s. runSession composes, and on Recomposer Idle calls processEmittableTree (updateAppWidget); when uiReady first flips true it startTimer(45 s); events are only read (receiveEvents) after uiReady; finally disposes the composition and cancels the recomposer
  implication: the 45 s close at 19:57:52 = 45 s after the 19:57:07 run reached uiReady, i.e. that run DID call updateAppWidget at 19:57:07

- timestamp: 2026-12-15T02:35Z
  checked: GlanceAppWidget$getOrCreateAppWidgetSession$2 + GlanceAppWidget$update$4 (update/updateAll path)
  found: under the manager mutex, isSessionRunning(key) -> if true: session.updateGlance() = sendEvent(UpdateGlanceState) into an UNLIMITED channel and return; if false: startSession (new AppWidgetSession, enqueueUniqueWork REPLACE)
  implication: updateAll never draws by itself when a session is "running"; it relies on that session's live composition

- timestamp: 2026-12-15T02:36Z
  checked: SessionManagerImpl.isSessionRunning + WorkManagerProxy.workerIsRunningOrEnqueued
  found: running = (session in in-memory map AND session.isOpen) AND (unique work "appWidget-<id>" state is RUNNING **or ENQUEUED**)
  implication: an ENQUEUED (not executing) session worker counts as running

- timestamp: 2026-12-15T02:40Z
  checked: SessionWorker.doWork bytecode (exception table 263-606 -> 604, finally) and SessionWorker$doWork$3
  found: the finally closes the session (closeSession) ONLY if session.hasError; a cancelled worker rethrows without closing
  implication: when WorkManager stops the worker, the Session object stays open in GlanceSessionManager's map

- timestamp: 2026-12-15T02:45Z
  checked: WorkManager 2.11.2 WorkerWrapper.interrupt/resetWorkerStatus (decompiled)
  found: interrupt(stopReason) cancels the worker job with WorkerStoppedException; resetWorkerStatus sets state ENQUEUED, stores the stop reason, markWorkSpecScheduled(-1) ("not doing any work and rescheduling for later execution")
  implication: after a system stop (JobScheduler onStopJob / Samsung freezer), the session work is ENQUEUED with no composition; Glance's update() then only queues events until WorkManager re-runs the job (7 s on debug, 35 s in tick A, open-ended)

- timestamp: 2026-12-15T03:00Z
  checked: AppWidgetComposerKt.compose / runComposition (decompiled), ApplyActionKt
  found: GlanceAppWidget.compose(context, id, options, size, state) is public with no opt-in; with a real id it runs an AppWidgetSession with shouldPublish=false and the widget's own sizeMode (Responsive), through runSession(noopTimer), and returns the first RemoteViews; no WorkManager. RunCallbackAction always targets ActionCallbackBroadcastReceiver (the lambdaReceiver only matters for LambdaAction; the widget has none)
  implication: the app can draw the widget itself, synchronously, with the same views and tap intents a session makes

- timestamp: 2026-12-15T03:05Z
  checked: probe test in Robolectric (deleted): app container, bound widget 7, compose + updateAppWidget, ShadowAppWidgetManager.getViewFor
  found: texts [alfa, beta], descriptions [Agregar, Marcar como hecha, "alfa, Pendiente", ...]; compose about 0.7 s cold in Robolectric
  implication: a test can read what a draw put on the widget the moment it returns

- timestamp: 2026-12-15T03:15Z
  checked: RED run (WidgetDrawTest x3, WidgetTickTest new case, WidgetRefresherTest new case) against the current code
  found: "nothing is drawn on the widget" (draw returns; also after a TickCallback tap whose write DID land), "the first render drew nothing", refresher "expected:<0> but was:<1>", "the glyph was on the screen 1 ms"
  implication: the current updater returns without drawing; the refresher removes the glyph on the tick's own write; the 250 ms is not on screen when the first render is slow
- timestamp: 2026-12-15T04:05Z
  checked: GREEN targets plus widget.*, ArchitectureGuardTest, MainActivitySmokeTest, TracerEndToEndTest, ProcessDeathTest
  found: 99/99 pass after WidgetDrawTest applies each update to fresh views; before that, the 3 draw cases showed the old rows. Probe: Robolectric's in-place reapply keeps the same RemoteCollectionItemsAdapter with the old count, even after requestLayout
  implication: harness artifact of ShadowAppWidgetManager (reapply), not of WidgetDraw; compose() returned the new content
- timestamp: 2026-12-15T04:15Z
  checked: revert-and-reconfirm (main sources restored to 9d21f25, final tests) and a TickCallback-only mutant (render = updateAll) x3
  found: pre-fix 5/35 fail on the same assertions as RED; mutant fails the tap case 3/3 (WorkManager not initialized: updateAll goes through WorkManager); fix restored byte-identical (cmp)
  implication: these changes are what fix the targets; each production site is pinned by a test
- timestamp: 2026-12-15T04:30Z
  checked: gate.sh debug-redraw; assembleRelease (R8) and its dex
  found: tests 2542 failures 0 errors 0, drift and ui-safety gates not blocking; release builds, dex has WidgetDraw and TickCallback.<init>
  implication: no regressions; the release keep rule still covers the callback
- timestamp: 2026-12-15T04:35Z
  checked: .spec/ and 06-UI-SPEC for the draw mechanism
  found: .spec/ never names updateAll or a Glance session; 06-UI-SPEC.md line 50 lists updateAll in the component inventory ("refresh")
  implication: no specified behavior changes; the UI-SPEC inventory row is now stale wording (not edited: no spec changes in this task)

## Resolution

root_cause: "RC1: Glance 1.2.0 update/updateAll draw only through a live session, and count a session as running while its WorkManager job is ENQUEUED; when the system stops the SessionWorker, WorkManager 2.11.2 re-enqueues it and Glance leaves the session open, so every update only queues an event until WorkManager re-runs the job (tick A: 28 s). RC2: update/updateAll return before anything is drawn, so WidgetTick wrote before the glyph was composed, and the WidgetRefresher pushed the tick's own write at once; the done glyph never reached the screen."
fix: "widget/WidgetDraw: for every placed TasksWidget, GlanceAppWidget.compose(context, realId) then AppWidgetManager.updateAppWidget, one at a time, returning once the launcher has the views; it is the container's widgetUpdater (refresher, resume) and TickCallback's render. WidgetRefresher leaves changes made while a row is ticking to the tick's final render. WidgetTick counts the 250 ms from when the first render has drawn the glyph."
verification:
  target_test: { result: pass, tests: "WidgetDrawTest x3, WidgetRefresherTest#aWriteWhileAWidgetRowIsTickingIsLeftToTheTicksFinalRender, WidgetTickTest#theDoneGlyphStaysItsMinimumTimeFromWhenTheFirstRenderHasDrawnIt" }
  mutation_check: { result: pass, reason_if_skipped: "no Stryker for Kotlin/Android; manual single-site mutants instead", mutant_killed: "by test isolation from the full revert (each test reaches only one site): refresher skip removed -> refresher case fails; mark before render -> timing case fails; container updater = updateAll -> draw cases fail; run alone: TickCallback render = updateAll -> tap case fails 3/3 runs. Not covered by a test: the mutex's ordering (a concurrency property)" }
  no_op_deletion: { result: flagged, deletion_justified_by_rca: true, note: "the refresher's skip while ticking is a short-circuit; justified by UI-SPEC P-7 (the tick's final render always runs and draws the change)" }
  adjacent_tests: { result: pass, suites_run: ["widget.* (99 with guard)", "ArchitectureGuardTest", "MainActivitySmokeTest", "TracerEndToEndTest", "ProcessDeathTest"] }
  revert_and_reconfirm: { result: pass, bug_returned_on_revert: true, fixed_on_reapply: true }
  harness_note: "WidgetDrawTest applies every update to fresh views (setAlwaysRecreateViewsDuringUpdate): Robolectric's in-place RemoteViews.reapply keeps the list's old adapter items (probe: same adapter, old count); compose() itself returned the right content"
  guardrail_verdict: accepted
  human_verification:
    date: 2026-12-14
    build: "release-widget4 (full R8 with the out-of-repo init script; WidgetDraw 5f9f418 and the floating \"+\" 424183f), Galaxy Z Fold, journal copy active"
    user_verbatim: "«Ahora si todo funciono bastante mejor, nada se retraso, se muestra la tarea unos segundos marcada y luego desparece. El redimensionamiento, fold unfold nada causo problemas. Solo que me gustaria que si no tiene ninguna tarea la app al presionar sobre el widget que no tieen ninguna tarea se abra la app en Pendientes»"
    reading: "both causes fixed on the device: the tick drew the done glyph, then dropped the task, with no delay; resize and fold/unfold redrew. The last sentence is a new request (the empty widget opens Pendientes), handled as ADR-260 in plan 06-08, not part of this bug"
    file_integrity: "diff of the copy before and after: 2 in-place [ ] -> [x] ticks, plus today's heading with the 2 tasks the user created through the widget \"+\" and then ticked; 0 crashes"
files_changed:
  - app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetDraw.kt
  - app/src/main/java/dev/tonatiuham/dotmark/widget/TickCallback.kt
  - app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetRefresher.kt
  - app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetTick.kt
  - app/src/main/java/dev/tonatiuham/dotmark/widget/TasksWidget.kt (KDoc)
  - app/src/main/java/dev/tonatiuham/dotmark/di/AppContainer.kt
  - app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetDrawTest.kt (new), WidgetTickTest.kt, WidgetRefresherTest.kt

## Prevention

### Blameless 5-Whys (branching from candidate_causes)
- **Code branch (RC2, ordering):** the done glyph never showed. Why? The tick wrote as soon as its first render returned. Why? `updateAll` was taken to be a synchronous draw. Why? Glance's docs describe it as "update"; nothing in the JVM tests could see that it returns before anything is composed, because the tests used a counting `WidgetUpdater` fake. Actionable condition: a draw path whose return means "the launcher has the views", and tests that read the placed widget's views.
- **Library/config branch (RC1, session state):** the task stayed after a written tick. Why? `updateAll` only queued an event for a session Glance believed was running. Why? Glance 1.2.0 counts an ENQUEUED session job as running and does not close a session whose worker was stopped. Why was that reachable? The app depended on Glance's session lifecycle for every redraw. Actionable condition: the app no longer depends on the session for its own redraws (`WidgetDraw`: `compose` plus `updateAppWidget`).
- **Environment branch:** the system (JobScheduler, Samsung's freezer) stops the session job; this is outside the app and is not reproducible off-device. The fix does not depend on it.

### Why wasn't this caught?
No gate existed for this class: the widget tests checked what was composed (Glance unit tests) and how often the updater was called (a counting fake), never what a launcher had once an update call returned. Robolectric cannot stop a SessionWorker, so the device review of plan 06-08 was the first gate that could see it, and it did.

### Recurrence guard
- Regression tests (exist and pass in the phase gate): `app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetDrawTest.kt` (`whenADrawReturnsThePlacedWidgetShowsTheFileAsItIsThen`, `aTickHasDrawnTheDoneGlyphBeforeItWritesAndTheWidgetWithoutTheTaskWhenItEnds`, `aTapOnTheCircleTicksTheTaskAndTheWidgetNoLongerShowsItWhenTheTapEnds`), `WidgetTickTest#theDoneGlyphStaysItsMinimumTimeFromWhenTheFirstRenderHasDrawnIt`, `WidgetRefresherTest#aWriteWhileAWidgetRowIsTickingIsLeftToTheTicksFinalRender`.
- Knowledge-base entry `widget-redraw-after-tick` in `.planning/debug/knowledge-base.md`.
