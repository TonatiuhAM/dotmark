package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.domain.projection.MonthGroup
import dev.tonatiuham.dotmark.domain.projection.daysIn
import dev.tonatiuham.dotmark.domain.projection.initialMonth
import dev.tonatiuham.dotmark.domain.projection.monthWeeks
import dev.tonatiuham.dotmark.domain.projection.nextMonthWithEntries
import dev.tonatiuham.dotmark.domain.projection.previousMonthWithEntries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** The month calendar of Fechas (C-01, ADR-208): grid, arrows between months with entries and opening month. */
class MonthCalendarTest {
    private fun group(year: Int, month: Int, vararg days: Int) =
        MonthGroup(YearMonth.of(year, month), days.map { LocalDate.of(year, month, it) }.sortedDescending())

    /** Newest month first, like daysWithEntries. */
    private val octoberAndDecember = listOf(group(2026, 12, 4, 1), group(2026, 10, 9))

    @Test
    fun weeksStartOnMondayAndTheFirstOfDecember2026IsATuesday() {
        val weeks = monthWeeks(YearMonth.of(2026, 12))

        assertEquals(
            listOf(null, 1, 2, 3, 4, 5, 6),
            weeks.first().map { it?.dayOfMonth },
        )
        assertTrue(weeks.all { it.size == 7 })
    }

    @Test
    fun everyDayOfTheMonthAppearsOnceInOrderAndTheRestIsBlank() {
        val weeks = monthWeeks(YearMonth.of(2026, 12))

        val days = weeks.flatten().filterNotNull()

        assertEquals((1..31).map { LocalDate.of(2026, 12, it) }, days)
        // 31 December 2026 is a Thursday: the cells after the 31st are blank.
        assertEquals(listOf(28, 29, 30, 31, null, null, null), weeks.last().map { it?.dayOfMonth })
    }

    @Test
    fun theNumberOfWeeksFollowsTheMondayFirstGrid() {
        // 1 February 2027 is a Monday and the month has 28 days: exactly four weeks.
        assertEquals(4, monthWeeks(YearMonth.of(2027, 2)).size)
        // 1 February 2026 is a Sunday: six leading blanks push the 28 days into five weeks.
        assertEquals(5, monthWeeks(YearMonth.of(2026, 2)).size)
        // 1 March 2026 is a Sunday: six leading blanks and 31 days make six weeks.
        assertEquals(6, monthWeeks(YearMonth.of(2026, 3)).size)
    }

    @Test
    fun aLeapFebruaryHasThe29th() {
        val days = monthWeeks(YearMonth.of(2024, 2)).flatten().filterNotNull()

        assertTrue(LocalDate.of(2024, 2, 29) in days)
        assertEquals(29, days.size)
    }

    @Test
    fun theArrowsSkipEmptyMonths() {
        val index = octoberAndDecember

        assertEquals(YearMonth.of(2026, 10), previousMonthWithEntries(index, YearMonth.of(2026, 12)))
        assertEquals(YearMonth.of(2026, 12), nextMonthWithEntries(index, YearMonth.of(2026, 10)))
    }

    @Test
    fun theArrowsStopAtTheFirstAndTheLastMonthWithEntries() {
        val index = octoberAndDecember

        assertNull(previousMonthWithEntries(index, YearMonth.of(2026, 10)))
        assertNull(nextMonthWithEntries(index, YearMonth.of(2026, 12)))
    }

    @Test
    fun fromAMonthThatIsNotInTheIndexTheArrowsFindTheNearestMonthWithEntries() {
        val index = octoberAndDecember

        assertEquals(YearMonth.of(2026, 10), previousMonthWithEntries(index, YearMonth.of(2026, 11)))
        assertEquals(YearMonth.of(2026, 12), nextMonthWithEntries(index, YearMonth.of(2026, 11)))
    }

    @Test
    fun theCalendarOpensOnTheShownDaysMonth() {
        val index = listOf(group(2026, 12, 1), group(2026, 11, 28))

        assertEquals(YearMonth.of(2026, 11), initialMonth(LocalDate.of(2026, 11, 28), index))
    }

    @Test
    fun withNoShownDayItOpensOnTheNewestMonthEvenWhenItIsInTheFuture() {
        val index = listOf(group(2027, 1, 1), group(2026, 12, 1))

        assertEquals(YearMonth.of(2027, 1), initialMonth(null, index))
    }

    @Test
    fun anEmptyIndexHasNoOpeningMonth() {
        assertNull(initialMonth(null, emptyList()))
        assertNull(initialMonth(LocalDate.of(2026, 12, 1), emptyList()))
    }

    @Test
    fun aShownDayWhoseMonthHasNoEntriesOpensOnTheNewestMonth() {
        val index = octoberAndDecember

        assertEquals(YearMonth.of(2026, 12), initialMonth(LocalDate.of(2026, 11, 15), index))
    }

    @Test
    fun daysInIsTheSetOfDaysWithEntriesOfThatMonth() {
        val index = octoberAndDecember

        assertEquals(
            setOf(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 4)),
            daysIn(index, YearMonth.of(2026, 12)),
        )
        assertTrue(daysIn(index, YearMonth.of(2026, 11)).isEmpty())
    }
}
