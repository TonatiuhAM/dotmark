package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.dates.SpanishDates
import dev.tonatiuham.dotmark.core.edit.ApplyResult
import dev.tonatiuham.dotmark.core.edit.EditApplier
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.insertion.Insertions
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.modelOf
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The heading written for every date has the fixed format of spec 03 section 3.3 and reads back as that date. */
class InsertionHeadingFormatTest {

    /** Creates an entry on an empty document and returns the created heading line, checking it re-parses. */
    private fun createdHeading(date: LocalDate): String {
        val m = modelOf("")
        val outcome = Insertions.createEntry(m, date, NewEntryKind.TASK, "x", emptyList())
        assertTrue("expected Ready for $date but was $outcome", outcome is EditOutcome.Ready)
        val applied = EditApplier.apply(m.document, (outcome as EditOutcome.Ready).edit) as ApplyResult.Applied
        val after = JournalParser.parse(applied.document)
        assertEquals(LineKind.DayHeading(date), after.kindAt(2))
        return applied.document.lines[2].text
    }

    @Test
    fun everyDateOf2026AndLeapDay() {
        val months = LinkedHashSet<String>()
        val weekdays = LinkedHashSet<String>()
        val dates = generateSequence(LocalDate.of(2026, 1, 1)) { it.plusDays(1) }
            .takeWhile { it.year == 2026 }.toList() + LocalDate.of(2028, 2, 29)
        for (date in dates) {
            val line = createdHeading(date)
            assertEquals(SpanishDates.formatDayHeading(date), line)
            val tokens = line.removePrefix("## ").split('.')
            months.add(tokens[1])
            weekdays.add(tokens[2])
        }
        assertEquals(setOf("Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"), months)
        assertEquals(setOf("Lun", "Mar", "Mie", "Jue", "Vie", "Sab", "Dom"), weekdays)
    }

    @Test
    fun literalExamples() {
        assertEquals("## 01.Dic.Mar", createdHeading(LocalDate.of(2026, 12, 1)))
        assertEquals("## 02.Dic.Mie", createdHeading(LocalDate.of(2026, 12, 2)))
        assertEquals("## 01.Ene.Vie", createdHeading(LocalDate.of(2027, 1, 1)))
    }
}
