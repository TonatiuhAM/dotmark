package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.projection.DayPick
import dev.tonatiuham.dotmark.domain.projection.pickDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/** The tap rules of the range calendar of the day filter (ADR-264 D-15, UI-SPEC "How the calendar and the shortcuts relate"). */
class DayRangePickTest {
    private fun d(day: Int, month: Int = 12, year: Int = 2026) = LocalDate.of(year, month, day)

    private fun range(from: LocalDate, to: LocalDate) = DayFilter.Range(from, to)

    @Test
    fun theFirstTapChoosesThatDayAndLeavesItPending() {
        val pick = pickDay(d(10), null, null)

        assertEquals(DayPick(range(d(10), d(10)), d(10)), pick)
    }

    @Test
    fun aSecondTapOnAnotherDayCompletesTheRangeAndNothingIsPending() {
        val first = pickDay(d(10), null, null)

        val second = pickDay(d(12), first.days, first.pending)

        assertEquals(DayPick(range(d(10), d(12)), null), second)
    }

    @Test
    fun aThirdTapStartsAgain() {
        val first = pickDay(d(10), null, null)
        val second = pickDay(d(12), first.days, first.pending)

        val third = pickDay(d(20), second.days, second.pending)

        assertEquals(DayPick(range(d(20), d(20)), d(20)), third)
    }

    @Test
    fun anEarlierSecondDayTurnsTheRangeRoundSoItNeverEndsBeforeItStarts() {
        val first = pickDay(d(10), null, null)

        val second = pickDay(d(8), first.days, first.pending)

        assertEquals(DayPick(range(d(8), d(10)), null), second)
    }

    @Test
    fun theSameDayTwiceLeavesThatOneDayAndTheNextTapStartsAgain() {
        val first = pickDay(d(10), null, null)

        val second = pickDay(d(10), first.days, first.pending)
        assertEquals(DayPick(range(d(10), d(10)), null), second)

        val third = pickDay(d(14), second.days, second.pending)
        assertEquals(DayPick(range(d(14), d(14)), d(14)), third)
    }

    @Test
    fun aPendingDayCountsOnlyWhileTheFilterIsExactlyThatOneDay() {
        // After a shortcut, a removed day or another range, a stale pending day must never complete a range.
        val stale = d(10)

        assertEquals(DayPick(range(d(12), d(12)), d(12)), pickDay(d(12), DayFilter.Today, stale))
        assertEquals(DayPick(range(d(12), d(12)), d(12)), pickDay(d(12), DayFilter.Yesterday, stale))
        assertEquals(DayPick(range(d(12), d(12)), d(12)), pickDay(d(12), DayFilter.LastSevenDays, stale))
        assertEquals(DayPick(range(d(12), d(12)), d(12)), pickDay(d(12), null, stale))
        assertEquals(DayPick(range(d(12), d(12)), d(12)), pickDay(d(12), range(d(3), d(7)), stale))
        // One other day, not the pending one.
        assertEquals(DayPick(range(d(12), d(12)), d(12)), pickDay(d(12), range(d(11), d(11)), stale))
    }

    @Test
    fun aFilterThatIsAOneDayRangeWithNothingPendingIsAFirstTap() {
        // Reopening the filter with a one-day filter applied: no tap is pending, the next one starts a new pick (D-15).
        val pick = pickDay(d(20), range(d(10), d(10)), null)

        assertEquals(DayPick(range(d(20), d(20)), d(20)), pick)
    }

    @Test
    fun futureDaysCanBePartOfARange() {
        val first = pickDay(d(20), null, null)

        val second = pickDay(d(31), first.days, first.pending)

        assertEquals(range(d(20), d(31)), second.days)
        assertNull(second.pending)
    }

    @Test
    fun aRangeAcrossAYearWorks() {
        val first = pickDay(d(28, 12, 2026), null, null)

        val second = pickDay(d(3, 1, 2027), first.days, first.pending)

        assertEquals(DayPick(range(d(28, 12, 2026), d(3, 1, 2027)), null), second)
    }

    @Test
    fun aRangeAcrossAYearWorksInTheOtherOrderToo() {
        val first = pickDay(d(3, 1, 2027), null, null)

        val second = pickDay(d(28, 12, 2026), first.days, first.pending)

        assertEquals(DayPick(range(d(28, 12, 2026), d(3, 1, 2027)), null), second)
    }
}
