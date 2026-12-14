package dev.tonatiuham.dotmark.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

/**
 * The receiver the launcher stores for every placed widget (manifest `.widget.TasksWidgetReceiver`, not exported). Its
 * class name must not change: renaming it removes the widget from every home screen.
 */
class TasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TasksWidget()
}
