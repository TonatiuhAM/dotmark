package dev.tonatiuham.dotmark.core.parse

import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import java.time.LocalDate

/**
 * One top-to-bottom classification pass (03 3.2, 3.3, 6). Read-only: the [Document] is never changed (03 3.1).
 *
 * Order per line: YearHeading, DayHeading, MalformedDayHeading, Task, Note, MalformedEntry, OpaqueLine.
 * Every line before the first `# AAAA` is OpaqueLine.
 */
object JournalParser {
    fun parse(document: Document): JournalModel {
        val n = document.lines.size
        val kinds = ArrayList<LineKind>(n)
        val dates = ArrayList<LocalDate?>(n)
        val years = ArrayList<Int?>(n)
        var currentYear: Int? = null
        var lastValidDay: LocalDate? = null
        for (line in document.lines) {
            val text = line.text
            var kind: LineKind
            if (currentYear == null && HeadingParser.parseYear(text) == null) {
                kind = LineKind.OpaqueLine
            } else {
                val year = HeadingParser.parseYear(text)
                if (year != null) {
                    // A year heading does not reset lastValidDay (flagged assumption, literal 03 3.3).
                    currentYear = year
                    kind = LineKind.YearHeading(year)
                } else {
                    kind = when (val day = HeadingParser.classifyDay(text, currentYear!!)) {
                        is DayHeadingParse.Valid -> {
                            lastValidDay = day.date
                            LineKind.DayHeading(day.date)
                        }
                        is DayHeadingParse.Malformed -> LineKind.MalformedDayHeading(day.shape)
                        DayHeadingParse.NotDayHeading -> EntryScanner.scan(text) ?: LineKind.OpaqueLine
                    }
                }
            }
            val isEntry = kind is LineKind.Entry || kind is LineKind.MalformedEntry
            kinds.add(kind)
            dates.add(if (isEntry) lastValidDay else null)
            years.add(currentYear)
        }
        return JournalModel(document, kinds, dates, years, Hierarchy.parents(kinds))
    }
}
