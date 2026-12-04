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

    @Test
    fun trailingCharactersFollowUserDecision() {
        // User decision at the plan 02-03 checkpoint, option A: whitespace-only trailing = Malformed, other text = opaque.
        val lines = fixtureDoc("malformed-headings.md").lines.map { it.text }
        val line14 = HeadingParser.classifyDay(lines[14], 2026)
        assertTrue("line 14 should be Malformed but was $line14", line14 is DayHeadingParse.Malformed)
        assertEquals(" ", (line14 as DayHeadingParse.Malformed).shape.trailing)
        val tab = HeadingParser.classifyDay("## 30.Nov.Lun\t", 2026)
        assertTrue(tab is DayHeadingParse.Malformed)
        assertEquals("\t", (tab as DayHeadingParse.Malformed).shape.trailing)
        assertNotHeading("## 30.Nov.Lun extra")
        assertNotHeading("## 30.Nov.Lun nota")
    }

    @Test
    fun everyDayOf2026FormatsAndParsesBack() {
        var d = LocalDate.of(2026, 1, 1)
        while (d.year == 2026) {
            assertEquals("for $d", d, valid(SpanishDates.formatDayHeading(d), 2026))
            d = d.plusDays(1)
        }
    }

    @Test
    fun calendarBoundaries() {
        assertEquals(LocalDate.of(2024, 2, 29), valid("## 29.Feb.Jue", 2024))
        assertMalformed("## 29.Feb.Dom", 2026)
        assertMalformed("## 00.Nov.Lun")
        assertMalformed("## 32.Dic.Lun")
    }

    @Test
    fun caseAndAccentAreMalformed() {
        assertMalformed("## 02.Dic.Mi\u00e9")
        assertMalformed("## 05.Dic.sab")
        assertMalformed("## 30.NOV.Lun")
    }

    @Test
    fun nonAsciiDigitsAreNotDayHeadings() {
        assertNotHeading("## \u0663\u0660.Nov.Lun")
        assertNotHeading("## \uff13\uff10.Nov.Lun")
    }

    @Test
    fun nonDateShapedLines() {
        assertNotHeading("##30.Nov.Lun")
        assertNotHeading("### 30.Nov.Lun")
        assertNotHeading("## 30.Nov")
    }

    @Test
    fun parseYearIsStrict() {
        assertEquals(2026, HeadingParser.parseYear("# 2026"))
        assertNull(HeadingParser.parseYear("# 26"))
        assertNull(HeadingParser.parseYear("# 20266"))
        assertNull(HeadingParser.parseYear("#2026"))
        assertNull(HeadingParser.parseYear("# 2026 "))
        assertNull(HeadingParser.parseYear("# \uff12\uff10\uff12\uff16"))
    }

    @Test
    fun monthFromTokenReadsAbbreviationsAndNumbers() {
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
        assertNotHeading("## " + "9".repeat(200_000))
        assertNotHeading("## 12." + "a".repeat(200_000))
        assertMalformed("## 12.Nov." + "a".repeat(200_000))
        assertNotHeading("## 12.Nov.Lun" + " ".repeat(100_000) + "x")
        assertMalformed("## 12.Nov.Lun" + " ".repeat(200_000))
    }
}
