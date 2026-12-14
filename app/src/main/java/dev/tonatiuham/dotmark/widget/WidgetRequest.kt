package dev.tonatiuham.dotmark.widget

import android.content.Context
import android.content.Intent
import dev.tonatiuham.dotmark.MainActivity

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

private const val KIND_CREATE = "CREATE"
private const val KIND_TASK = "TASK"
private const val KIND_PENDING = "PENDING"
private const val KIND_OPEN = "OPEN"

/**
 * The intent that opens [MainActivity] for this request (research Pattern 3): an explicit component, the fixed action, and
 * the kind and, for a task, its row key as extras only. No task text and no data URI: the action and the data can show in
 * system logs (T-06-12). The launcher starts it from outside the app (NEW_TASK); CLEAR_TOP removes Glance's trampoline and,
 * with SINGLE_TOP, reaches the instance that is already open through its `onNewIntent` (Pitfall 7).
 */
fun WidgetRequest.toIntent(context: Context): Intent {
    val intent = Intent(WIDGET_REQUEST_ACTION)
        .setClass(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    return when (this) {
        WidgetRequest.Create -> intent.putExtra(EXTRA_REQUEST_KIND, KIND_CREATE)
        is WidgetRequest.Task -> intent.putExtra(EXTRA_REQUEST_KIND, KIND_TASK).putExtra(EXTRA_ROW_KEY, key)
        WidgetRequest.Pending -> intent.putExtra(EXTRA_REQUEST_KIND, KIND_PENDING)
        WidgetRequest.Open -> intent.putExtra(EXTRA_REQUEST_KIND, KIND_OPEN)
    }
}

/**
 * The request this intent carries, or null. [MainActivity] is exported for the launcher, so any app can send it anything:
 * another action, an unknown kind, a task without a key or extras that do not unparcel are all null, never an exception
 * (T-06-11). A request can only navigate.
 */
fun Intent.toWidgetRequest(): WidgetRequest? {
    if (action != WIDGET_REQUEST_ACTION) return null
    return try {
        when (getStringExtra(EXTRA_REQUEST_KIND)) {
            KIND_CREATE -> WidgetRequest.Create
            KIND_TASK -> getStringExtra(EXTRA_ROW_KEY)?.takeIf { it.isNotEmpty() }?.let { WidgetRequest.Task(it) }
            KIND_PENDING -> WidgetRequest.Pending
            KIND_OPEN -> WidgetRequest.Open
            else -> null
        }
    } catch (_: RuntimeException) {
        // A malformed parcel from another app (BadParcelableException and the like) is no request.
        null
    }
}

/** A copy of this intent without the request: what the activity keeps once it handed the request over (T-06-13). */
fun Intent.withoutWidgetRequest(): Intent = Intent(this).apply {
    removeExtra(EXTRA_REQUEST_KIND)
    removeExtra(EXTRA_ROW_KEY)
}
