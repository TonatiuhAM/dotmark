package dev.tonatiuham.dotmark.domain.projection

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.TaskState
import java.time.LocalDate

sealed interface RowKind {
    data class Task(val state: TaskState) : RowKind

    data object Note : RowKind

    data object Malformed : RowKind
}

/**
 * One projected entry. [index] is a line index into [ProjectedList.model]; [key] is stable across writes (date,
 * depth, raw text and an occurrence counter), never the bare line index, which shifts after any edit.
 */
data class EntryRow(
    val key: String,
    val index: Int,
    val depth: Int,
    val kind: RowKind,
    val text: String,
    val tags: List<String>,
    val date: LocalDate,
    val isContext: Boolean,
    val firstLevel: Boolean,
)

/** A projection together with the model it was built from; every row index refers to [model]. */
data class ProjectedList(val model: JournalModel, val rows: List<EntryRow>)

/** Options that change which rows a list projection includes. */
data class ListOptions(val showNotes: Boolean = true, val today: LocalDate)

/** The five entry screens (VIEW-01..03, NOTE-01). */
enum class ListScreen { PENDIENTES, TERMINADAS, MIGRADAS, CANCELADAS, NOTAS }
