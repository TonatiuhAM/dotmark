package dev.tonatiuham.dotmark.widget

import android.content.Context
import android.content.Intent

/** What a tap on the widget asks the app to show (spec 12 §3, §4 and §6). It only navigates: none of them writes. */
sealed interface WidgetRequest {
    /** The "+": the "Crear" panel in Tarea mode with the keyboard (D-09). */
    data object Create : WidgetRequest

    /** A task row: Pendientes, with the row of [key] as the target (D-10). */
    data class Task(val key: String) : WidgetRequest

    /** "+N más": Pendientes (D-06). */
    data object Pending : WidgetRequest

    /** A message: the app on its own state screen (spec 12 §6). */
    data object Open : WidgetRequest
}

/** The one action of every widget intent. */
const val WIDGET_REQUEST_ACTION = "dev.tonatiuham.dotmark.action.WIDGET_REQUEST"

/** The extra with the kind of request, and the one with the row key of a [WidgetRequest.Task]. */
internal const val EXTRA_REQUEST_KIND = "dev.tonatiuham.dotmark.extra.REQUEST_KIND"
internal const val EXTRA_ROW_KEY = "dev.tonatiuham.dotmark.extra.ROW_KEY"

fun WidgetRequest.toIntent(context: Context): Intent = Intent()

fun Intent.toWidgetRequest(): WidgetRequest? = null

fun Intent.withoutWidgetRequest(): Intent = Intent(this)
