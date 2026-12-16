package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.ListOptions
import dev.tonatiuham.dotmark.domain.projection.Projections
import dev.tonatiuham.dotmark.domain.projection.homeBlocks
import dev.tonatiuham.dotmark.domain.projection.topLevelCount
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.domain.tags.applyFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * The blocks of the home (spec 05 section 3.1.1, ADR-248): the first-level notes of Pendientes, with their children, go to
 * the Notas block in the order they had; everything else stays in Pendientes in its order. The same notes as before, by the
 * same rule (ADR-053, ADR-155), and a note child of a task stays under it. The counts are the visible first-level entries.
 */
class HomeBlocksTest {
    private fun d(day: Int): String = dayHeading(LocalDate.of(2026, 12, day))

    private fun journal(vararg lines: String): JournalModel = modelOf((listOf("# 2026", "") + lines).joinToString("\n") + "\n")

    private fun pend(model: JournalModel, showNotes: Boolean = true, today: LocalDate = LocalDate.of(2026, 12, 2)) =
        Projections.pendientes(model, ListOptions(showNotes, today))

    private fun texts(rows: List<EntryRow>) = rows.map { it.text }

    private val day = arrayOf(
        d(2), "- [ ] a", "\t- subnota de a", "- nota del día", "\t- hija de la nota", "- [ ] b",
        d(1), "- [ ] c", "- nota vieja",
        d(3), "- nota sin tareas",
    )

    @Test
    fun theFirstLevelNotesGoToTheNotesBlockWithTheirChildrenAndTheRestStaysInPendientes() {
        val blocks = homeBlocks(pend(journal(*day)))

        assertEquals(listOf("a", "subnota de a", "b", "c"), texts(blocks.pending.rows))
        // The notes block holds only the notes of today (D-01): "nota vieja" (day 1) and "nota sin tareas" (day 3) are not shown.
        assertEquals(listOf("nota del día", "hija de la nota"), texts(blocks.notes.rows))
    }

    @Test
    fun aNoteOfAnotherDayWithAPendingOrUnknownTaskUnderItGoesToThePendingBlock() {
        val model = journal(
            d(1), "- nota con pendiente", "\t- [ ] tarea", "- nota con dudosa", "\t- [?] rara", "- nota de ayer sola",
            d(2), "- nota de hoy",
        )

        val blocks = homeBlocks(pend(model))

        assertEquals(listOf("nota con pendiente", "tarea", "nota con dudosa", "rara"), texts(blocks.pending.rows))
        assertEquals(listOf("nota de hoy"), texts(blocks.notes.rows))
        assertEquals(2, blocks.pendingCount)
        assertEquals(1, blocks.notesCount)
    }

    @Test
    fun theBlocksSplitThePendientesRowsWithoutLosingOrAddingAny() {
        val list = pend(journal(*day))
        val blocks = homeBlocks(list)

        assertEquals(list.rows.size, blocks.pending.rows.size + blocks.notes.rows.size)
        assertEquals(list.rows.toSet(), (blocks.pending.rows + blocks.notes.rows).toSet())
        assertTrue("the blocks keep the model", blocks.pending.model === list.model && blocks.notes.model === list.model)
    }

    @Test
    fun theCountsAreTheVisibleFirstLevelEntries() {
        val blocks = homeBlocks(pend(journal(*day)))

        assertEquals(3, blocks.pendingCount)
        assertEquals(1, blocks.notesCount)
    }

    @Test
    fun withTheDayNotesOffTheNotesBlockIsEmptyAndANoteChildOfATaskStaysUnderIt() {
        val blocks = homeBlocks(pend(journal(*day), showNotes = false))

        assertEquals(listOf("a", "subnota de a", "b", "c"), texts(blocks.pending.rows))
        assertTrue(blocks.notes.rows.isEmpty())
        assertEquals(0, blocks.notesCount)
    }

    @Test
    fun aFilterChangesTheCounts() {
        val model = journal(d(2), "- [ ] \$CASA: a", "- [ ] b", "- \$CASA: nota casa", "- otra nota", "- [ ] \$CASA: c")
        val filtered = applyFilter(pend(model), TagFilter(included = setOf("CASA")))

        val blocks = homeBlocks(filtered)

        assertEquals(listOf("a", "c"), texts(blocks.pending.rows))
        assertEquals(listOf("nota casa"), texts(blocks.notes.rows))
        assertEquals(2, blocks.pendingCount)
        assertEquals(1, blocks.notesCount)
        assertEquals(3, homeBlocks(pend(model)).pendingCount)
        assertEquals(2, homeBlocks(pend(model)).notesCount)
    }

    @Test
    fun aFirstLevelNoteWithAPendingTaskUnderItStaysInPendientesWithAllItHasUnderIt() {
        val model = journal(
            d(2), "- [ ] a", "- nota con tarea", "\t- subnota", "\t- [ ] tarea de la nota", "- nota con nieta",
            "\t- subnota con tarea", "\t\t- [ ] nieta", "- nota con hecha", "\t- [x] hecha bajo nota", "- nota sola",
        )

        val blocks = homeBlocks(pend(model))

        assertEquals(
            listOf("a", "nota con tarea", "subnota", "tarea de la nota", "nota con nieta", "subnota con tarea", "nieta"),
            texts(blocks.pending.rows),
        )
        assertEquals(listOf("nota con hecha", "nota sola"), texts(blocks.notes.rows))
        assertEquals(3, blocks.pendingCount)
        assertEquals(2, blocks.notesCount)
    }

    @Test
    fun withTheDayNotesOffANoteOverAPendingTaskStaysInPendientes() {
        val blocks = homeBlocks(pend(journal(d(2), "- nota", "\t- [ ] tarea de la nota"), showNotes = false))

        assertEquals(listOf("nota", "tarea de la nota"), texts(blocks.pending.rows))
        assertTrue(blocks.notes.rows.isEmpty())
    }

    @Test
    fun theRecentDoneCountIsItsFirstLevelTasks() {
        val model = journal(d(2), "- [x] h1", "\t- [x] h1a", "- [x] h2", "- [ ] p")

        assertEquals(2, Projections.recentDone(model, 5).rows.topLevelCount())
        assertEquals(1, Projections.recentDone(model, 1).rows.topLevelCount())
    }
}
