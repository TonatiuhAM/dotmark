package dev.tonatiuham.dotmark.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.compose
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Draws the widget on every placed instance now, and returns once the launcher has the new views (WID-02, WID-03, spec 12
 * §3 "Actualización", UI-SPEC P-7). Each widget is composed once with Glance's [compose], with its real id and sizes, which
 * runs [TasksWidget]'s own content, and the views go to [AppWidgetManager.updateAppWidget] from here.
 *
 * Glance's `update` and `updateAll` are not used for this: they draw only through a Glance session, which runs as a
 * WorkManager job. They return before the session has drawn anything, and while that job, stopped by the system, waits
 * in WorkManager to run again, Glance still counts the session as running and only queues the update for it, so nothing
 * is drawn for seconds or minutes (plan 06-08 device check). Here every draw shows the file and the settings as they are
 * when it runs, whatever state a Glance session is in.
 *
 * One draw at a time, in the order they were asked for, so an earlier draw never lands after a later one.
 */
class WidgetDraw(private val context: Context) : WidgetUpdater {
    private val oneAtATime = Mutex()

    override suspend fun refresh() {
        oneAtATime.withLock {
            val launcher = AppWidgetManager.getInstance(context)
            val glance = GlanceAppWidgetManager(context)
            for (id in launcher.getAppWidgetIds(ComponentName(context, TasksWidgetReceiver::class.java))) {
                launcher.updateAppWidget(id, TasksWidget().compose(context, glance.getGlanceIdBy(id)))
            }
        }
    }
}
