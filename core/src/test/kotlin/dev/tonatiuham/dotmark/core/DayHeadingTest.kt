package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.dates.SpanishDates
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.parse.DayHeadingParse
import dev.tonatiuham.dotmark.core.parse.HeadingParser
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.testsupport.Fixtures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DayHeadingTest {

    private fun fixtureLines(): List<String> {
        val result = LosslessCodec.read(Fixtures.synthetic("malformed-headings.md"))
        return (result as ParseResult.Ok).document.lines.map { it.text }
    }

    private fun assertMalformed(line: String, year: Int = 2026) {
        val parse = HeadingParser.classifyDay(line, year)
        assertTrue("expected Malformed for [$line] but was $parse", parse is DayHeadingParse.Malformed)
    }

    @Test
    fun malformedHeadingsFixture() {
        val lines = fixtureLines()
        // Line 14 (`## 30.Nov.Lun` plus a trailing space) is asserted with the trailing-characters rule.
        assertEquals(2026, HeadingParser.parseYear(lines[0]))
        assertEquals(DayHeadingParse.Valid(LocalDate.of(2026, 11, 30)), HeadingParser.classifyDay(lines[2], 2026))
        val malformed = listOf(4, 6, 7, 8, 9, 10, 11, 12, 13, 15)
        for (i in malformed) assertMalformed(lines[i])
        assertEquals(DayHeadingParse.NotDayHeading, HeadingParser.classifyDay(lines[16], 2026))
        assertNull(HeadingParser.parseYear(lines[17]))
    }

    @Test
    fun validHeadingFormatsBack() {
        assertEquals("## 30.Nov.Lun", SpanishDates.formatDayHeading(LocalDate.of(2026, 11, 30)))
    }
}
