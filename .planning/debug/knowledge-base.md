# GSD Debug Knowledge Base

Resolved debug sessions. Used by `gsd-debugger` to surface known-pattern hypotheses at the start of new investigations.

---

## widget-redraw-after-tick — a widget tick writes, but the widget keeps the task and never shows the check
- **Date:** 2026-12-14
- **Error patterns:** widget not redrawn, stale widget, updateAll, Glance session, SessionWorker, WorkManager ENQUEUED, wasOpen=false, done glyph never seen, redraw 7 s, redraw 28 s, no AppWidgetHost update
- **Root cause(s):** RC1: Glance 1.2.0 `update`/`updateAll` draw only through a live session and count a session as running while its WorkManager job is ENQUEUED; when the system stops the SessionWorker, WorkManager 2.11.2 re-enqueues it and Glance leaves the session open, so every update only queues an event until WorkManager re-runs the job; RC2: `update`/`updateAll` return before anything is drawn, so the tick wrote before the done glyph was composed, and the refresher pushed the tick's own write at once
- **Fix:** `widget/WidgetDraw`: for every placed TasksWidget, `GlanceAppWidget.compose(context, realId)` then `AppWidgetManager.updateAppWidget`, one at a time, returning once the launcher has the views; it is the container's widgetUpdater and TickCallback's render. WidgetRefresher leaves changes made while a row is ticking to the tick's final render; WidgetTick counts the 250 ms from when the first render has drawn the glyph
- **Files changed:** app/src/main/java/dev/tonatiuham/dotmark/widget/WidgetDraw.kt, widget/TickCallback.kt, widget/WidgetRefresher.kt, widget/WidgetTick.kt, widget/TasksWidget.kt, di/AppContainer.kt, app/src/test/java/dev/tonatiuham/dotmark/widget/WidgetDrawTest.kt, WidgetTickTest.kt, WidgetRefresherTest.kt
- **Why not caught:** no gate existed for this class: the widget tests checked what was composed and how often a counting updater fake was called, never what a launcher had once an update returned; Robolectric cannot stop a SessionWorker
- **Recurrence guard:** `WidgetDrawTest` (3 tests: a draw has reached the placed widget when it returns; the glyph is drawn before the write; a tap leaves the widget without the task), `WidgetTickTest#theDoneGlyphStaysItsMinimumTimeFromWhenTheFirstRenderHasDrawnIt`, `WidgetRefresherTest#aWriteWhileAWidgetRowIsTickingIsLeftToTheTicksFinalRender`. Confirmed on the Z Fold by the user on 2026-12-14
---

