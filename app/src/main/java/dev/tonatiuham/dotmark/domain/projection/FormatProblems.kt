package dev.tonatiuham.dotmark.domain.projection

import dev.tonatiuham.dotmark.core.model.JournalModel

enum class ProblemKind { ENTRY, HEADING }

data class FormatProblem(val index: Int, val kind: ProblemKind, val text: String)

data class FormatProblemList(val model: JournalModel, val items: List<FormatProblem>) {
    val count: Int get() = items.size
}

/** RED skeleton; replaced by the real scan in the GREEN commit. */
object FormatProblems {
    fun of(model: JournalModel): FormatProblemList = FormatProblemList(model, emptyList())
}
