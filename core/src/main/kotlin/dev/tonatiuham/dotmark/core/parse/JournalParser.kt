package dev.tonatiuham.dotmark.core.parse

import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import java.time.LocalDate

/**
 * Single top-to-bottom classification pass (spec 03 sections 3.2, 3.3 and 6). Read-only: the [Document] is never
 * changed.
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
            val year = HeadingParser.parseYear(text)
            val kind: LineKind
            if (currentYear == null && year == null) {
                // Everything before the first `# AAAA` is opaque (03 section 6).
                kind = LineKind.OpaqueLine
            } else if (year != null) {
                // A year heading does not reset lastValidDay (flagged assumption, literal 03 section 3.3).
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
            kinds.add(kind)
            dates.add(if (kind is LineKind.Entry || kind is LineKind.MalformedEntry) lastValidDay else null)
            years.add(currentYear)
        }
        return JournalModel(document, kinds, dates, years, Hierarchy.parents(kinds))
    }
}
