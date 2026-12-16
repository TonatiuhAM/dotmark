package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.projection.Projections
import dev.tonatiuham.dotmark.domain.projection.applyDayFilter
import dev.tonatiuham.dotmark.domain.projection.dayFilterLabel
import dev.tonatiuham.dotmark.domain.projection.resolve
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
