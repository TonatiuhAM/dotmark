package dev.tonatiuham.dotmark.domain.projection

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind

/** [ENTRY] is a [LineKind.MalformedEntry]; [HEADING] is a [LineKind.MalformedDayHeading]. */
enum class ProblemKind { ENTRY, HEADING }

/** One line with a format problem: its line [index] in the model, the [kind] of problem and the line [text]. */
data class FormatProblem(val index: Int, val kind: ProblemKind, val text: String)

/** Every format problem of [model] in file order; [count] feeds the "Hay N problemas de formato" banner. */
data class FormatProblemList(val model: JournalModel, val items: List<FormatProblem>) {
    val count: Int get() = items.size
}

/** Format-problem scan behind the banner and its fix list (spec 03 section 3.9). */
object FormatProblems {
    fun of(model: JournalModel): FormatProblemList {
        val items = ArrayList<FormatProblem>()
        for (i in 0 until model.size) {
            val kind = when (model.kindAt(i)) {
                is LineKind.MalformedEntry -> ProblemKind.ENTRY
                is LineKind.MalformedDayHeading -> ProblemKind.HEADING
                else -> continue
            }
            items += FormatProblem(i, kind, model.document.lines[i].text)
        }
        return FormatProblemList(model, items)
    }
}
