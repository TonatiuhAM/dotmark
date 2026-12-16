package dev.tonatiuham.dotmark.domain.projection

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.data.RepositoryState
import java.time.LocalDate

/** What the home-screen widget shows (spec 12 §2 and §6, ADR-258): nothing yet, a message, or its task rows. */
sealed interface WidgetSnapshot {
    /** The repository has not read the file yet (a cold process starting). */
    data object Loading : WidgetSnapshot

    /** There is no model to show: the message of [kind] (spec 12 §6). */
    data class Message(val kind: WidgetMessage) : WidgetSnapshot

    /** The widget's [rows], in order; [overflow] is how many open first-level tasks did not fit. */
    data class Tasks(val rows: List<WidgetRow>, val overflow: Int) : WidgetSnapshot
}

/** One message per repository state without a model (spec 12 §6, ADR-258). */
enum class WidgetMessage { NO_FILE, NO_PERMISSION, NOT_FOUND, READ_FAILED, READ_ONLY }

/**
 * One task of the widget: the row key of the home's projection (D-10 needs it to find the row), its text, its tags as the
 * projection has them, how many of its subtasks are open (D-04), and the reference a tap on it carries ([WidgetTaskRef]).
 */
data class WidgetRow(
    val key: String,
    val text: String,
    val tags: List<String>,
    val pendingSubtasks: Int,
    val ref: WidgetTaskRef,
)

/**
 * The widget's projection (D-05, ADR-258): the rows of the home's own Pendientes block, never a second sort or filter, so
 * a later change of the home order carries over. Only open `[ ]` first-level tasks count: a done task with pending subtasks,
 * a `[?]` task, a `[>]` original and a note are not rows, and subtasks never are. The first [MAX_ROWS], future days included;
 * the overflow is how many more there are (D-06). Uppercasing the tags is the widget's drawing, not this function's.
 * The projection uses the stored "Mostrar las notas de hoy en Pendientes" setting and [today], as the app does, because the
 * row keys count the notes of today too (research Pitfall 6, ADR-264 R-6): the rows are the ones the app shows for the same
 * day. The app's day filter never reaches the widget. Pure Kotlin (domainIsPure).
 */
object WidgetTasks {
    const val MAX_ROWS = 5

    fun contentOf(state: RepositoryState, showNotes: Boolean, today: LocalDate): WidgetSnapshot = when (state) {
        RepositoryState.Loading -> WidgetSnapshot.Loading
        RepositoryState.NoFile -> WidgetSnapshot.Message(WidgetMessage.NO_FILE)
        RepositoryState.NoPermission -> WidgetSnapshot.Message(WidgetMessage.NO_PERMISSION)
        is RepositoryState.NotFound -> WidgetSnapshot.Message(WidgetMessage.NOT_FOUND)
        is RepositoryState.ReadFailed -> WidgetSnapshot.Message(WidgetMessage.READ_FAILED)
        is RepositoryState.ReadOnly -> WidgetSnapshot.Message(WidgetMessage.READ_ONLY)
        is RepositoryState.Loaded -> {
            val model = state.model
            val pending = homeBlocks(Projections.pendientes(model, ListOptions(showNotes = showNotes, today = today))).pending
            val open = pending.rows.filter { it.depth == 0 && it.kind == RowKind.Task(TaskState.PENDING) && !it.isContext }
            val rows = open.take(MAX_ROWS).map {
                WidgetRow(
                    it.key,
                    it.text,
                    tags = it.tags,
                    pendingSubtasks = pendingSubtasksOf(model, it.index),
                    ref = WidgetTaskRef.of(model, it),
                )
            }
            WidgetSnapshot.Tasks(rows, overflow = (open.size - MAX_ROWS).coerceAtLeast(0))
        }
    }

    /**
     * The open `[ ]` subtasks of the task at [index]: its direct children only, because subtasks are one level deep from
     * the app (ADR-037). Notes, other states and malformed children are not counted (D-04).
     */
    private fun pendingSubtasksOf(model: JournalModel, index: Int): Int =
        model.childrenOf(index).count { (model.kindAt(it) as? LineKind.Task)?.state == TaskState.PENDING }
}
