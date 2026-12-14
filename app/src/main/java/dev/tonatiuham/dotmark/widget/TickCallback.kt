package dev.tonatiuham.dotmark.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback

/** RED stub: the signature only. */
class TickCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) = Unit

    companion object {
        val RefKey = ActionParameters.Key<String>("dotmark.widget.taskRef")
    }
}
