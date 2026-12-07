package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.domain.projection.MonthGroup
import dev.tonatiuham.dotmark.domain.projection.daysWithEntries
import dev.tonatiuham.dotmark.domain.projection.monthLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** daysWithEntries (D-03) and the month header label (UI-SPEC Copywriting). */
class DaysIndexTest {
    private fun d(day: Int, month: Int, year: Int): String = dayHeading(LocalDate.of(year, month, day))

    private fun model(vararg lines: String): JournalModel = modelOf(lines.joinToString("\n") + "\n")

    @Test
    fun monthsAndDaysAreNewestFirstIncludingFutureDays() {
        val model = model(
            "# 2026", "",
            d(5, 11, 2026), "- [ ] a",
            d(20, 11, 2026), "- nota",
            d(1, 12, 2026), "- [x] b",
            d(24, 12, 2026), "- [ ] c",
            "# 2027", "",
            d(3, 1, 2027), "- [>] futura",
        )

        val groups = daysWithEntries(model)

        assertEquals(
            listOf(
                MonthGroup(YearMonth.of(2027, 1), listOf(LocalDate.of(2027, 1, 3))),
                MonthGroup(YearMonth.of(2026, 12), listOf(LocalDate.of(2026, 12, 24), LocalDate.of(2026, 12, 1))),
                MonthGroup(YearMonth.of(2026, 11), listOf(LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 5))),
            ),
            groups,
        )
    }

    @Test
    fun daysWithoutValidEntriesAreNotListed() {
        val model = model(
            "# 2026", "",
            "- [ ] sin fecha",
            d(1, 12, 2026),
            d(2, 12, 2026), "  - [ ] mal sangrada",
            d(3, 12, 2026), "prosa suelta", "- [ ] real",
        )

        val groups = daysWithEntries(model)

        assertEquals(listOf(MonthGroup(YearMonth.of(2026, 12), listOf(LocalDate.of(2026, 12, 3)))), groups)
    }

    @Test
    fun twoHeadingsOfTheSameDateListThatDayOnce() {
        val model = model(
            "# 2026", "",
            d(4, 12, 2026), "- [ ] a",
            d(5, 12, 2026), "- [ ] b",
            d(4, 12, 2026), "- [ ] c",
        )

        val groups = daysWithEntries(model)

        assertEquals(listOf(LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 4)), groups.single().days)
    }

    @Test
    fun anEmptyModelHasNoDays() {
        assertTrue(daysWithEntries(model()).isEmpty())
        assertTrue(daysWithEntries(model("# 2026", "")).isEmpty())
    }

    @Test
    fun monthLabelIsTheFullSpanishNameAndTheYear() {
        assertEquals("Diciembre 2026", monthLabel(YearMonth.of(2026, 12)))
        assertEquals("Septiembre 2027", monthLabel(YearMonth.of(2027, 9)))
        val names = (1..12).map { monthLabel(YearMonth.of(2026, it)).substringBefore(' ') }
        assertEquals(
            listOf(
                "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
                "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre",
            ),
            names,
        )
    }
}
