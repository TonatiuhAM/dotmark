package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.doc
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** An entry's original date is the nearest valid DayHeading above (spec 03 sections 3.3 and 3.7, ADR-034). */
class OriginalDateTest {

    private val nov30 = LocalDate.of(2026, 11, 30)

    @Test
    fun malformedHeadingKeepsTheLastValidDate() {
        val m = JournalParser.parse(fixtureDoc("malformed-headings.md"))
        assertTrue(m.kindAt(3) is LineKind.Task)
        assertEquals(nov30, m.dateOf(3))
        assertTrue(m.kindAt(4) is LineKind.MalformedDayHeading)
        assertTrue(m.kindAt(5) is LineKind.Task)
        assertEquals(nov30, m.dateOf(5))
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
    fun entryWithNoDayHeadingAboveHasNoDate() {
        val m = JournalParser.parse(doc("# 2026\n- [ ] sin dia\n## 30.Nov.Lun\n"))
        assertTrue(m.kindAt(1) is LineKind.Task)
        assertNull(m.dateOf(1))
        assertEquals(2026, m.yearOf(1))
    }

    @Test
    fun entriesBeforeTheFirstYearHaveNoDateAndNoYear() {
        val m = JournalParser.parse(fixtureDoc("before-first-year.md"))
        assertNull(m.dateOf(1))
        assertNull(m.yearOf(1))
        assertEquals(LineKind.OpaqueLine, m.kindAt(2))
        assertEquals(2026, m.yearOf(4))
        assertEquals(LocalDate.of(2026, 11, 30), m.dateOf(7))
    }

    @Test
    fun yearHeadingDoesNotResetTheOriginalDate() {
        // Flagged assumption (literal 03 section 3.3): the entry after `# 2026` and before 2026's first valid
        // day heading takes the nearest valid DayHeading above, which is the one under 2027.
        val m = JournalParser.parse(fixtureDoc("two-years.md"))
        assertEquals(LineKind.DayHeading(LocalDate.of(2027, 1, 1)), m.kindAt(2))
        assertEquals(LineKind.DayHeading(LocalDate.of(2026, 12, 31)), m.kindAt(8))
        assertTrue(m.kindAt(6) is LineKind.Task)
        assertEquals(LocalDate.of(2027, 1, 1), m.dateOf(6))
        assertEquals(LocalDate.of(2026, 12, 31), m.dateOf(9))
        assertEquals(2027, m.yearOf(3))
        assertEquals(2026, m.yearOf(6))
    }

    @Test
    fun dayHeadingsUseTheirOwnYear() {
        val m = JournalParser.parse(doc("# 2024\n## 29.Feb.Jue\n- [ ] a\n# 2026\n## 29.Feb.Dom\n- [ ] b\n"))
        assertEquals(LineKind.DayHeading(LocalDate.of(2024, 2, 29)), m.kindAt(1))
        assertTrue(m.kindAt(4) is LineKind.MalformedDayHeading)
        assertEquals(LocalDate.of(2024, 2, 29), m.dateOf(2))
        assertEquals(LocalDate.of(2024, 2, 29), m.dateOf(5))
    }

    @Test
    fun malformedEntryIsDatedToo() {
        val m = JournalParser.parse(doc("# 2026\n## 30.Nov.Lun\n - [ ] mal\n"))
        assertTrue(m.kindAt(2) is LineKind.MalformedEntry)
        assertEquals(nov30, m.dateOf(2))
    }

    @Test
    fun nonEntryLinesCarryNoDate() {
        val m = JournalParser.parse(doc("# 2026\n## 30.Nov.Lun\n==SECCION==\n\n## Notas\n"))
        for (i in 0 until m.size) assertNull("dateOf $i", m.dateOf(i))
    }
}
