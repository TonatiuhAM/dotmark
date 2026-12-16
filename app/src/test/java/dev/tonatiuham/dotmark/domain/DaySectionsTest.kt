package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.domain.projection.Projections
import dev.tonatiuham.dotmark.domain.projection.daySections
import dev.tonatiuham.dotmark.domain.projection.dayHeadingLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * The sections by day of a projected list and the text of their headings (ADR-264 D-03, D-12, R-1, R-4, R-5). Pure JVM
 * over synthetic journals, with the four lists that are read by day and no options.
 */
class DaySectionsTest {
    private val today = LocalDate.of(2026, 12, 15)

    private fun d(day: Int): String = dayHeading(LocalDate.of(2026, 12, day))

    private fun journal(vararg lines: String): JournalModel = modelOf((listOf("# 2026", "") + lines).joinToString("\n") + "\n")

    @Test
    fun theHeadingOfTodayYesterdayAndAnotherDay() {
        assertEquals("Hoy · 15.Dic.Mar", dayHeadingLabel(LocalDate.of(2026, 12, 15), today))
        assertEquals("Ayer · 14.Dic.Lun", dayHeadingLabel(LocalDate.of(2026, 12, 14), today))
        assertEquals("13.Dic.Dom", dayHeadingLabel(LocalDate.of(2026, 12, 13), today))
    }

    @Test
    fun anotherYearAddsItAfterTheDate() {
        assertEquals("13.Dic.Sab · 2025", dayHeadingLabel(LocalDate.of(2025, 12, 13), today))
        assertEquals("Ayer · 31.Dic.Jue · 2026", dayHeadingLabel(LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 1)))
        assertEquals("Hoy · 01.Ene.Vie", dayHeadingLabel(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 1)))
    }

    @Test
    fun rowsOfThreeDaysGiveThreeSectionsInTheOrderOfTheRowsWithEveryRowInOne() {
        val list = Projections.terminadas(
            journal(d(13), "- [x] c", d(15), "- [x] a", "\t- [x] a hijo", d(14), "- [x] b"),
        )

        val sections = daySections(list)

        assertEquals(listOf(15, 14, 13), sections.map { it.date.dayOfMonth })
        assertEquals(listOf(listOf("a", "a hijo"), listOf("b"), listOf("c")), sections.map { s -> s.rows.map { it.text } })
        assertEquals(list.rows, sections.flatMap { it.rows })
    }

    @Test
    fun noRowsGiveNoSections() {
        assertTrue(daySections(Projections.terminadas(journal(d(15), "- [ ] pendiente"))).isEmpty())
        assertTrue(daySections(Projections.notas(journal(d(15), "- [ ] pendiente"))).isEmpty())
    }

    @Test
    fun aDayWithNothingInTheListHasNoSection() {
        val list = Projections.canceladas(journal(d(15), "- [ ] a", d(14), "- [-] b", d(13), "- [x] c", d(12), "- [/] d"))

        assertEquals(listOf(14, 12), daySections(list).map { it.date.dayOfMonth })
    }

    @Test
    fun twoHeadingsOfOneDateInDifferentPlacesOfTheFileMakeOneSectionNewestDayFirst() {
        val list = Projections.terminadas(
            journal(d(15), "- [x] primera", d(14), "- [x] de ayer", d(15), "- [x] segunda"),
        )

        val sections = daySections(list)

        assertEquals(listOf(15, 14), sections.map { it.date.dayOfMonth })
        assertEquals(listOf("primera", "segunda"), sections[0].rows.map { it.text })
    }

    @Test
    fun inMigradasTheSectionIsTheDayOfTheMigratedOriginal() {
        val list = Projections.migradas(
            journal(d(15), "- [ ] tarea", d(13), "- [>] tarea"),
        )

        val sections = daySections(list)

        assertEquals(listOf(13), sections.map { it.date.dayOfMonth })
        assertEquals(listOf("tarea"), sections.single().rows.map { it.text })
    }

    @Test
    fun aContextParentIsInTheSectionOfItsChild() {
        val list = Projections.terminadas(
            journal(d(14), "- [ ] padre", "\t- [x] hijo hecho", d(13), "- [x] otra"),
        )

        val sections = daySections(list)

        assertEquals(listOf(14, 13), sections.map { it.date.dayOfMonth })
        assertEquals(listOf("padre", "hijo hecho"), sections[0].rows.map { it.text })
        assertTrue(sections[0].rows.first().isContext)
    }

    @Test
    fun aNoteOfNotasIsInTheSectionOfItsDay() {
        val list = Projections.notas(journal(d(14), "- nota de ayer", d(15), "- nota de hoy", "\t- hija"))

        assertEquals(listOf(listOf("nota de hoy", "hija"), listOf("nota de ayer")), daySections(list).map { s -> s.rows.map { it.text } })
    }
}
