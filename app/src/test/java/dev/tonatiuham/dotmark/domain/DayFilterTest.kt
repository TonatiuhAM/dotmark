package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.projection.Projections
import dev.tonatiuham.dotmark.domain.projection.applyDayFilter
import dev.tonatiuham.dotmark.domain.projection.dayFilterFromText
import dev.tonatiuham.dotmark.domain.projection.dayFilterLabel
import dev.tonatiuham.dotmark.domain.projection.dayFilterSpokenLabel
import dev.tonatiuham.dotmark.domain.projection.dayFilterToText
import dev.tonatiuham.dotmark.domain.projection.resolve
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * The day part of the filter (ADR-264 D-04, D-05, R-1, R-2, spec 09 "Filtro por día"): what each shortcut covers for a
 * given today, how a list is narrowed by it, and its text. Pure JVM over synthetic journals.
 */
class DayFilterTest {
    private val today = LocalDate.of(2026, 12, 15)

    private fun d(day: Int): String = dayHeading(LocalDate.of(2026, 12, day))

    private fun journal(vararg lines: String): JournalModel = modelOf((listOf("# 2026", "") + lines).joinToString("\n") + "\n")

    private fun day(n: Int) = LocalDate.of(2026, 12, n)

    @Test
    fun todayYesterdayAndTheLastSevenDaysResolveAgainstTheGivenToday() {
        assertEquals(day(15)..day(15), DayFilter.Today.resolve(today))
        assertEquals(day(14)..day(14), DayFilter.Yesterday.resolve(today))
        val seven = DayFilter.LastSevenDays.resolve(today)
        assertEquals(day(9)..day(15), seven)
        assertTrue(day(9) in seven)
        assertTrue(day(15) in seven)
        assertFalse("the eighth day back is out", day(8) in seven)
        assertFalse("the days after today are out (R-2)", day(16) in seven)
    }

    @Test
    fun theShortcutsMoveWithToday() {
        val next = LocalDate.of(2027, 1, 1)

        assertEquals(next..next, DayFilter.Today.resolve(next))
        assertEquals(LocalDate.of(2026, 12, 31)..LocalDate.of(2026, 12, 31), DayFilter.Yesterday.resolve(next))
        assertEquals(LocalDate.of(2026, 12, 26)..next, DayFilter.LastSevenDays.resolve(next))
    }

    @Test
    fun narrowingAListKeepsTheRowsOfTheRangeChildrenIncludedWithTheSameOrderAndKeys() {
        val list = Projections.terminadas(
            journal(
                d(15), "- [x] hoy", "\t- [x] hijo de hoy",
                d(14), "- [x] ayer uno", "\t- [x] hijo de ayer", "- [x] ayer dos",
                d(13), "- [x] antes",
            ),
        )

        val narrowed = applyDayFilter(list, DayFilter.Yesterday, today)

        assertEquals(listOf("ayer uno", "hijo de ayer", "ayer dos"), narrowed.rows.map { it.text })
        assertEquals(list.rows.filter { it.date == day(14) }, narrowed.rows)
        assertSame(list.model, narrowed.model)
    }

    @Test
    fun theLastSevenDaysKeepsSevenDaysAndNoFutureOne() {
        val list = Projections.terminadas(
            journal(d(16), "- [x] mañana", d(15), "- [x] hoy", d(9), "- [x] nueve", d(8), "- [x] ocho"),
        )

        val narrowed = applyDayFilter(list, DayFilter.LastSevenDays, today)

        assertEquals(listOf("hoy", "nueve"), narrowed.rows.map { it.text })
    }

    @Test
    fun aNullDayReturnsTheSameList() {
        val list = Projections.terminadas(journal(d(15), "- [x] hoy"))

        assertSame(list, applyDayFilter(list, null, today))
    }

    @Test
    fun theLabelsOfTheShortcutsAreTheOnesOfTheChips() {
        assertEquals("Hoy", dayFilterLabel(DayFilter.Today, today))
        assertEquals("Ayer", dayFilterLabel(DayFilter.Yesterday, today))
        assertEquals("Últimos 7 días", dayFilterLabel(DayFilter.LastSevenDays, today))
    }

    @Test
    fun aRangeResolvesToItsOwnDaysWhateverTodayIs() {
        val range = DayFilter.Range(day(8), day(12))

        assertEquals(day(8)..day(12), range.resolve(today))
        assertEquals(day(8)..day(12), range.resolve(LocalDate.of(2030, 1, 1)))
        assertEquals(day(8)..day(8), DayFilter.Range(day(8), day(8)).resolve(today))
    }

    @Test
    fun aRangeWithItsEndsTheWrongWayRoundCannotBeBuilt() {
        val built = runCatching { DayFilter.Range(day(12), day(8)) }

        assertTrue("the range is refused", built.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun narrowingByARangeKeepsTheDaysOfTheRange() {
        val list = Projections.terminadas(journal(d(15), "- [x] a", d(12), "- [x] b", d(9), "- [x] c", d(7), "- [x] d"))

        val narrowed = applyDayFilter(list, DayFilter.Range(day(8), day(12)), today)

        assertEquals(listOf("b", "c"), narrowed.rows.map { it.text })
    }

    @Test
    fun everyValueGoesToItsSavedTextAndBack() {
        val values = listOf(
            DayFilter.Today to "today",
            DayFilter.Yesterday to "yesterday",
            DayFilter.LastSevenDays to "last7",
            DayFilter.Range(day(8), day(12)) to "range:2026-12-08:2026-12-12",
            DayFilter.Range(day(13), day(13)) to "range:2026-12-13:2026-12-13",
        )

        values.forEach { (value, text) ->
            assertEquals(text, dayFilterToText(value))
            assertEquals(value, dayFilterFromText(text))
        }
    }

    @Test
    fun anUnknownWordABrokenDateAWrongWayRoundRangeAndAnEmptyTextAreNoDayAndThrowNothing() {
        val bad = listOf(
            "", "hoy", "Today", "last8", "range", "range:", "range:2026-12-08", "range:2026-12-08:", "range::2026-12-12",
            "range:2026-13-08:2026-12-12", "range:2026-12-08:2026-12-32", "range:ayer:hoy", "range:2026-12-12:2026-12-08",
            "range:2026-12-08:2026-12-12:2026-12-13", "range:2026-12-08:2026-12-12 ", " today", "\u0000",
        )

        bad.forEach { text -> assertNull("\"$text\" is no day", dayFilterFromText(text)) }
    }

    @Test
    fun theLabelsOfACalendarPickAreItsDatesAndAPickOfTodayStaysAbsolute() {
        val nb = "\u00A0"

        assertEquals("13.Dic.Dom", dayFilterLabel(DayFilter.Range(day(13), day(13)), today))
        assertEquals("13.Dic.Sab · 2025", dayFilterLabel(DayFilter.Range(LocalDate.of(2025, 12, 13), LocalDate.of(2025, 12, 13)), today))
        assertEquals("15.Dic.Mar", dayFilterLabel(DayFilter.Range(today, today), today))
        assertEquals("08.Dic.Mar$nb– 12.Dic.Sab", dayFilterLabel(DayFilter.Range(day(8), day(12)), today))
        // Another year goes after the date of the side that has it, and the break is only after the dash.
        assertEquals(
            "08.Dic.Lun${nb}·${nb}2025$nb– 12.Ene.Lun",
            dayFilterLabel(DayFilter.Range(LocalDate.of(2025, 12, 8), LocalDate.of(2026, 1, 12)), today),
        )
    }

    @Test
    fun theSpokenLabelsNameTheDayOrTheRange() {
        assertEquals("Filtro por día: Hoy", dayFilterSpokenLabel(DayFilter.Today, today))
        assertEquals("Filtro por día: Ayer", dayFilterSpokenLabel(DayFilter.Yesterday, today))
        assertEquals("Filtro por día: Últimos 7 días", dayFilterSpokenLabel(DayFilter.LastSevenDays, today))
        assertEquals("Filtro por día: 13.Dic.Dom", dayFilterSpokenLabel(DayFilter.Range(day(13), day(13)), today))
        assertEquals(
            "Filtro por días: de 08.Dic.Mar a 12.Dic.Sab",
            dayFilterSpokenLabel(DayFilter.Range(day(8), day(12)), today),
        )
    }
}
