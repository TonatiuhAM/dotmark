package dev.tonatiuham.dotmark.domain.projection

import dev.tonatiuham.dotmark.data.RepositoryState

/** What the home-screen widget shows (spec 12, ADR-258). Stub: signatures only. */
sealed interface WidgetSnapshot {
    data object Loading : WidgetSnapshot

    data class Message(val kind: WidgetMessage) : WidgetSnapshot

    data class Tasks(val rows: List<WidgetRow>, val overflow: Int) : WidgetSnapshot
}

enum class WidgetMessage { NO_FILE, NO_PERMISSION, NOT_FOUND, READ_FAILED, READ_ONLY }

data class WidgetRow(val key: String, val text: String)

object WidgetTasks {
    const val MAX_ROWS = 5

    fun contentOf(state: RepositoryState, showNotes: Boolean): WidgetSnapshot = WidgetSnapshot.Loading
}
