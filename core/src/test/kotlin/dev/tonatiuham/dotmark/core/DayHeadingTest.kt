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
        // Line 14 (`## 30.Nov.Lun` plus a trailing space) is Malformed per the user's rule (Option A).
        assertEquals(2026, HeadingParser.parseYear(lines[0]))
        assertEquals(DayHeadingParse.Valid(LocalDate.of(2026, 11, 30)), HeadingParser.classifyDay(lines[2], 2026))
        val malformed = listOf(4, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15)
        for (i in malformed) assertMalformed(lines[i])
        assertEquals(DayHeadingParse.NotDayHeading, HeadingParser.classifyDay(lines[16], 2026))
        assertNull(HeadingParser.parseYear(lines[17]))
    }

    @Test
    fun validHeadingFormatsBack() {
        assertEquals("## 30.Nov.Lun", SpanishDates.formatDayHeading(LocalDate.of(2026, 11, 30)))
    }

    @Test
    fun trailingWhitespaceIsMalformedAndOtherTrailingTextIsOpaque() {
        val lines = fixtureLines()
        val parse = HeadingParser.classifyDay(lines[14], 2026)
        assertTrue(parse is DayHeadingParse.Malformed)
        assertEquals(" ", (parse as DayHeadingParse.Malformed).shape.trailing)
        val tab = HeadingParser.classifyDay("## 30.Nov.Lun\t", 2026)
        assertTrue(tab is DayHeadingParse.Malformed)
        assertEquals("\t", (tab as DayHeadingParse.Malformed).shape.trailing)
        assertEquals(DayHeadingParse.NotDayHeading, HeadingParser.classifyDay("## 30.Nov.Lun extra", 2026))
        assertEquals(DayHeadingParse.NotDayHeading, HeadingParser.classifyDay("## 30.Nov.Lun nota", 2026))
    }

    @Test
    fun everyDayOf2026FormatsBackAsValid() {
        var date = LocalDate.of(2026, 1, 1)
        val months = mutableSetOf<Int>()
        val weekdays = mutableSetOf<Int>()
        while (date.year == 2026) {
            assertEquals(
                "date $date",
                DayHeadingParse.Valid(date),
                HeadingParser.classifyDay(SpanishDates.formatDayHeading(date), 2026),
            )
            months += date.monthValue
            weekdays += date.dayOfWeek.value
            date = date.plusDays(1)
        }
        assertEquals(12, months.size)
        assertEquals(7, weekdays.size)
    }

    @Test
    fun calendarBoundaries() {
        assertEquals(DayHeadingParse.Valid(LocalDate.of(2024, 2, 29)), HeadingParser.classifyDay("## 29.Feb.Jue", 2024))
        assertMalformed("## 29.Feb.Dom", 2026)
        assertMalformed("## 00.Nov.Lun")
        assertMalformed("## 32.Dic.Lun")
        assertEquals(
            DayHeadingParse.Valid(LocalDate.of(2026, 12, 31)),
            HeadingParser.classifyDay("## 31.Dic.Jue", 2026),
        )
        assertEquals(
            DayHeadingParse.Valid(LocalDate.of(2027, 1, 1)),
            HeadingParser.classifyDay("## 01.Ene.Vie", 2027),
        )
    }

    @Test
    fun accentsCaseAndShapeOfTokens() {
        assertMalformed("## 02.Dic.Mi\u00e9")
        assertMalformed("## 05.Dic.sab")
        assertMalformed("## 30.NOV.Lun")
        // Non-ASCII digits in the day never match the date shape.
        assertEquals(DayHeadingParse.NotDayHeading, HeadingParser.classifyDay("## \u0663\u0660.Nov.Lun", 2026))
        assertEquals(DayHeadingParse.NotDayHeading, HeadingParser.classifyDay("## \uff13\uff10.Nov.Lun", 2026))
        assertEquals(DayHeadingParse.NotDayHeading, HeadingParser.classifyDay("##30.Nov.Lun", 2026))
        assertEquals(DayHeadingParse.NotDayHeading, HeadingParser.classifyDay("### 30.Nov.Lun", 2026))
        assertEquals(DayHeadingParse.NotDayHeading, HeadingParser.classifyDay("## 30.Nov", 2026))
    }

    @Test
    fun parseYearEdgeCases() {
        assertEquals(2026, HeadingParser.parseYear("# 2026"))
        assertNull(HeadingParser.parseYear("# 26"))
        assertNull(HeadingParser.parseYear("# 20266"))
        assertNull(HeadingParser.parseYear("#2026"))
        assertNull(HeadingParser.parseYear("# 2026 "))
        assertNull(HeadingParser.parseYear("# \uff12\uff10\uff12\uff16"))
    }

    @Test
    fun monthFromTokenReadsNamesAndNumbers() {
        assertEquals(11, SpanishDates.monthFromToken("Nov"))
        assertEquals(11, SpanishDates.monthFromToken("nov"))
        assertEquals(11, SpanishDates.monthFromToken("NOV"))
        assertEquals(9, SpanishDates.monthFromToken("09"))
        assertEquals(9, SpanishDates.monthFromToken("9"))
        assertEquals(12, SpanishDates.monthFromToken("12"))
        assertNull(SpanishDates.monthFromToken("00"))
        assertNull(SpanishDates.monthFromToken("13"))
        assertNull(SpanishDates.monthFromToken("Oc"))
        assertNull(SpanishDates.monthFromToken("Sept"))
        assertNull(SpanishDates.monthFromToken(""))
    }

    @Test(timeout = 5000)
    fun veryLongHeadingLineIsClassifiedQuickly() {
        val long = "## " + "a".repeat(200_000)
        assertEquals(DayHeadingParse.NotDayHeading, HeadingParser.classifyDay(long, 2026))
        val longDate = "## 12." + "a".repeat(100_000) + "." + "b".repeat(100_000) + " x"
        assertEquals(DayHeadingParse.NotDayHeading, HeadingParser.classifyDay(longDate, 2026))
        val longMalformed = "## 12." + "a".repeat(100_000) + "." + "b".repeat(100_000)
        assertTrue(HeadingParser.classifyDay(longMalformed, 2026) is DayHeadingParse.Malformed)
    }
}
