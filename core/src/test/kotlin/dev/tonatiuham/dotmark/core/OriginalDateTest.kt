package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.doc
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class OriginalDateTest {

    private val nov30 = LocalDate.of(2026, 11, 30)

    @Test
    fun entriesUnderMalformedHeadingKeepTheLastValidDate() {
        val m = JournalParser.parse(fixtureDoc("malformed-headings.md"))
        assertEquals(nov30, m.dateOf(3))
        assertTrue(m.kindAt(4) is LineKind.MalformedDayHeading)
        assertEquals(nov30, m.dateOf(5))
        assertNull(m.dateOf(4))
    }

    @Test
    fun duplicateValidHeadingsBothDateTheirEntries() {
        val m = JournalParser.parse(doc("# 2026\n\n## 30.Nov.Lun\n- [ ] a\n## 30.Nov.Lun\n- [ ] b\n"))
        assertEquals(LineKind.DayHeading(nov30), m.kindAt(2))
        assertEquals(LineKind.DayHeading(nov30), m.kindAt(4))
        assertEquals(nov30, m.dateOf(3))
        assertEquals(nov30, m.dateOf(5))
    }

    @Test
    fun entryWithoutADayHeadingAboveHasNoDate() {
        val m = JournalParser.parse(doc("# 2026\n- [ ] sin dia\n## 30.Nov.Lun\n"))
        assertTrue(m.kindAt(1) is LineKind.Task)
        assertNull(m.dateOf(1))
        assertNull(m.dateOf(2))
    }

    @Test
    fun yearHeadingDoesNotResetTheOriginalDate() {
        // Flagged assumption (literal 03 3.3): an entry after a year heading and before that year's first
        // valid day heading takes the nearest valid DayHeading above, from the previous year.
        val m = JournalParser.parse(fixtureDoc("two-years.md"))
        assertEquals(LineKind.DayHeading(LocalDate.of(2027, 1, 1)), m.kindAt(2))
        assertEquals(LineKind.DayHeading(LocalDate.of(2026, 12, 31)), m.kindAt(8))
        assertEquals(LocalDate.of(2027, 1, 1), m.dateOf(6))
        assertEquals(LocalDate.of(2026, 12, 31), m.dateOf(9))
        assertEquals(2027, m.yearOf(3))
        assertEquals(2026, m.yearOf(6))
    }

    @Test
    fun dayHeadingIsResolvedAgainstItsOwnYear() {
        val m = JournalParser.parse(doc("# 2027\n## 01.Ene.Vie\n# 2026\n## 01.Ene.Vie\n"))
        assertTrue(m.kindAt(1) is LineKind.DayHeading)
        assertTrue("2026-01-01 is a Thursday", m.kindAt(3) is LineKind.MalformedDayHeading)
    }

    @Test
    fun linesBeforeTheFirstYearHaveNoYearAndNoDate() {
        val m: JournalModel = JournalParser.parse(fixtureDoc("before-first-year.md"))
        for (i in 0..3) {
            assertNull("year of line $i", m.yearOf(i))
            assertNull("date of line $i", m.dateOf(i))
        }
        assertEquals(2026, m.yearOf(4))
        assertEquals(nov30, m.dateOf(7))
    }

    @Test
    fun emptyDocumentGivesAnEmptyModel() {
        assertEquals(0, JournalParser.parse(fixtureDoc("empty.md")).size)
    }
}
