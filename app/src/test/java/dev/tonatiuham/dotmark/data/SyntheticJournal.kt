package dev.tonatiuham.dotmark.data

import dev.tonatiuham.dotmark.core.dates.SpanishDates
import java.time.LocalDate

/**
 * Deterministic synthetic journal for size tests, generated only from code (never from the private fixture):
 * `# 2026`, then days going back from 2026-12-31, each with a pending task, a done task, a tab-indented pending
 * subtask, a note and a blank line; a new `# YYYY` heading when the year changes.
 */
object SyntheticJournal {
    /** Exactly [lines] lines, LF separators, final newline. */
    fun text(lines: Int): String {
        val out = ArrayList<String>(lines + 8)
        var year = 2026
        var date = LocalDate.of(year, 12, 31)
        out += "# $year"
        out += ""
        var n = 0
        while (out.size < lines) {
            if (date.year != year) {
                year = date.year
                out += "# $year"
                out += ""
            }
            n++
            out += SpanishDates.formatDayHeading(date)
            out += "- [ ] Tarea pendiente $n"
            out += "- [x] Tarea hecha $n"
            out += "\t- [ ] Subtarea pendiente $n"
            out += "- Nota $n"
            out += ""
            date = date.minusDays(1)
        }
        val sb = StringBuilder()
        for (i in 0 until lines) sb.append(out[i]).append('\n')
        return sb.toString()
    }
}
