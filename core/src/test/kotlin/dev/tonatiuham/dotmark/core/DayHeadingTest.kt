package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.dates.SpanishDates
import dev.tonatiuham.dotmark.core.parse.DayHeadingParse
import dev.tonatiuham.dotmark.core.parse.HeadingParser
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DayHeadingTest {

    private fun valid(text: String, year: Int): LocalDate? =
        (HeadingParser.classifyDay(text, year) as? DayHeadingParse.Valid)?.date

    private fun assertMalformed(text: String, year: Int = 2026) {
        val r = HeadingParser.classifyDay(text, year)
        assertTrue("expected Malformed for '$text' but was $r", r is DayHeadingParse.Malformed)
    }

    private fun assertNotHeading(text: String, year: Int = 2026) {
        val r = HeadingParser.classifyDay(text, year)
        assertEquals("expected NotDayHeading for '$text'", DayHeadingParse.NotDayHeading, r)
    }

    @Test
    fun malformedHeadingsFixture() {
        val lines = fixtureDoc("malformed-headings.md").lines.map { it.text }
        // Line 14 (valid date plus a trailing space) is asserted by trailingCharactersFollowUserDecision.
        for ((i, text) in lines.withIndex()) {
            if (!text.startsWith("#") || i == 14) continue
            when (i) {
                0 -> assertEquals(2026, HeadingParser.parseYear(text))
                2 -> assertEquals(LocalDate.of(2026, 11, 30), valid(text, 2026))
                4, 6, 7, 8, 9, 10, 11, 12, 13, 15 -> assertMalformed(text)
                16 -> assertNotHeading(text)
                17 -> assertNull(HeadingParser.parseYear(text))
                else -> throw AssertionError("unexpected heading line $i: '$text'")
            }
        }
    }

    @Test
    fun validHeadingFormatsBack() {
        assertEquals("## 30.Nov.Lun", SpanishDates.formatDayHeading(LocalDate.of(2026, 11, 30)))
    }
}
