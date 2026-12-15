package dev.tonatiuham.dotmark.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import dev.tonatiuham.dotmark.DotmarkApp
import dev.tonatiuham.dotmark.domain.projection.WidgetTaskRef

/**
 * The tap on a widget row's circle (WID-02, D-08, research Pattern 2). Glance runs it in the app's process, created on
 * demand when the app is closed, from its own receiver, which is not exported. The parameters are the ones the widget was
 * drawn with, possibly long ago, so they are untrusted text (T-06-09): a reference that does not decode does nothing, and
 * one that does still has to match the file as it is now ([WidgetTick]). Every placed widget shows the done glyph, then
 * the result: each render is the container's [dev.tonatiuham.dotmark.di.AppContainer.widgetUpdater] ([WidgetDraw]), which
 * returns once the launcher has the views.
 */
class TickCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val ref = parameters[RefKey]?.let { WidgetTaskRef.decode(it) } ?: return
        val container = (context.applicationContext as DotmarkApp).container
        WidgetTick.run(container, ref, render = { container.widgetUpdater.refresh() })
    }

    companion object {
        /** The row's [WidgetTaskRef.encode] (research Pattern 3: one string). */
        val RefKey = ActionParameters.Key<String>("dotmark.widget.taskRef")
    }
}
