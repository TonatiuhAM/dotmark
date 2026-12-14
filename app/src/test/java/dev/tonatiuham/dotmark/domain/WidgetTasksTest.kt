package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.domain.projection.ListOptions
import dev.tonatiuham.dotmark.domain.projection.Projections
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.domain.projection.WidgetMessage
import dev.tonatiuham.dotmark.domain.projection.WidgetRow
import dev.tonatiuham.dotmark.domain.projection.WidgetSnapshot
import dev.tonatiuham.dotmark.domain.projection.WidgetTasks
import dev.tonatiuham.dotmark.domain.projection.homeBlocks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * The widget's rows (spec 12 §2 and §4, ADR-258, D-05): only the open `[ ]` first-level tasks of the home's Pendientes
 * block, in its order (future days included), the first [WidgetTasks.MAX_ROWS]; each with the projection's own row key and
 * its text. Every other state of the repository gives the widget's loading snapshot or its message kind.
 */
class WidgetTasksTest {
    private fun d(day: Int): String = dayHeading(LocalDate.of(2026, 12, day))

    private fun journal(vararg lines: String): JournalModel = modelOf((listOf("# 2026", "") + lines).joinToString("\n") + "\n")

    private fun loaded(model: JournalModel) = RepositoryState.Loaded("/tmp/bujo.md", "fingerprint", model)

    private fun tasks(snapshot: WidgetSnapshot): WidgetSnapshot.Tasks {
        assertTrue("expected the task rows, got $snapshot", snapshot is WidgetSnapshot.Tasks)
        return snapshot as WidgetSnapshot.Tasks
    }

    /** Two past days and one future day, with every kind of row Pendientes shows that the widget must not. */
    private val mixed = arrayOf(
        d(1),
        "- [ ] uno",
        "- [x] hecha",
        "\t- [ ] sub de la hecha",
        "- [?] dudosa",
        "- [>] migrada",
        d(2),
        "- [ ] dos",
        "\t- [ ] subtarea de dos",
        "- nota con hijas",
        "\t- [ ] hija de la nota",
        "- [ ] migrada",
        d(20),
        "- [ ] futura",
    )

    /** The rows the home's Pendientes block shows as open first-level tasks, in its order: what the widget must show. */
    private fun expected(model: JournalModel, showNotes: Boolean): List<WidgetRow> =
        homeBlocks(Projections.pendientes(model, ListOptions(showNotes = showNotes))).pending.rows
            .filter { it.depth == 0 && it.kind == RowKind.Task(TaskState.PENDING) && !it.isContext }
            .map { WidgetRow(it.key, it.text) }

    @Test
    fun theRowsAreTheFirstLevelOpenTasksOfThePendientesBlockInItsOrder() {
        val model = journal(*mixed)

        val rows = tasks(WidgetTasks.contentOf(loaded(model), showNotes = true)).rows

        assertEquals(listOf("futura", "dos", "migrada", "uno"), rows.map { it.text })
        assertEquals(expected(model, showNotes = true), rows)
    }

    @Test
    fun noSubtaskDoneUnknownMigratedOriginalOrNoteIsARow() {
        val rows = tasks(WidgetTasks.contentOf(loaded(journal(*mixed)), showNotes = true)).rows.map { it.text }

        for (absent in listOf("sub de la hecha", "hecha", "dudosa", "subtarea de dos", "nota con hijas", "hija de la nota")) {
            assertTrue("$absent is not a widget row", absent !in rows)
        }
        assertEquals("the [>] original is not a row, only its pending copy", 1, rows.count { it == "migrada" })
    }

    @Test
    fun theRowsAreAtMostFive() {
        val model = journal(d(2), "- [ ] t1", "- [ ] t2", "- [ ] t3", "- [ ] t4", "- [ ] t5", "- [ ] t6", "- [ ] t7")

        val rows = tasks(WidgetTasks.contentOf(loaded(model), showNotes = true)).rows

        assertEquals(5, WidgetTasks.MAX_ROWS)
        assertEquals(listOf("t1", "t2", "t3", "t4", "t5"), rows.map { it.text })
        assertEquals(expected(model, showNotes = true).take(5), rows)
    }

    @Test
    fun eachRowCarriesTheKeyOfTheProjectionWithTheSameShowNotes() {
        // A note with the same text the same day shares the key base with the task (research Pitfall 6).
        val model = journal(d(2), "- igual", "- [ ] igual", "- [ ] otra")

        for (showNotes in listOf(true, false)) {
            val rows = tasks(WidgetTasks.contentOf(loaded(model), showNotes)).rows
            assertEquals("showNotes=$showNotes", expected(model, showNotes), rows)
            assertEquals(listOf("igual", "otra"), rows.map { it.text })
        }
    }

    @Test
    fun aJournalWithNoOpenFirstLevelTaskGivesNoRows() {
        val rows = tasks(WidgetTasks.contentOf(loaded(journal(d(2), "- [x] hecha", "- nota")), showNotes = true)).rows

        assertTrue(rows.isEmpty())
    }

    @Test
    fun loadingGivesTheLoadingSnapshot() {
        assertEquals(WidgetSnapshot.Loading, WidgetTasks.contentOf(RepositoryState.Loading, showNotes = true))
    }

    @Test
    fun everyStateWithoutAModelGivesItsMessage() {
        val cases = mapOf(
            RepositoryState.NoFile to WidgetMessage.NO_FILE,
            RepositoryState.NoPermission to WidgetMessage.NO_PERMISSION,
            RepositoryState.NotFound("/tmp/bujo.md") to WidgetMessage.NOT_FOUND,
            RepositoryState.ReadFailed("/tmp/bujo.md") to WidgetMessage.READ_FAILED,
            RepositoryState.ReadOnly("/tmp/bujo.md") to WidgetMessage.READ_ONLY,
        )
        for ((state, kind) in cases) {
            assertEquals("$state", WidgetSnapshot.Message(kind), WidgetTasks.contentOf(state, showNotes = true))
        }
    }
}
