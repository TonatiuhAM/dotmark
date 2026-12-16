package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.domain.projection.ListOptions
import dev.tonatiuham.dotmark.domain.projection.Projections
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.domain.projection.WidgetMessage
import dev.tonatiuham.dotmark.domain.projection.WidgetRow
import dev.tonatiuham.dotmark.domain.projection.WidgetSnapshot
import dev.tonatiuham.dotmark.domain.projection.WidgetTaskRef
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

    /** The day the journals of this class take as today: the day of most of their fixtures. */
    private val today = LocalDate.of(2026, 12, 2)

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

    /**
     * The rows the home's Pendientes block shows as open first-level tasks, in its order: what the widget must show, as
     * (key, text) pairs.
     */
    private fun expected(model: JournalModel, showNotes: Boolean): List<Pair<String, String>> =
        homeBlocks(Projections.pendientes(model, ListOptions(showNotes = showNotes, today = today))).pending.rows
            .filter { it.depth == 0 && it.kind == RowKind.Task(TaskState.PENDING) && !it.isContext }
            .map { it.key to it.text }

    /** The (key, text) of each widget row, to compare with [expected]. */
    private fun keyed(rows: List<WidgetRow>): List<Pair<String, String>> = rows.map { it.key to it.text }

    @Test
    fun theRowsAreTheFirstLevelOpenTasksOfThePendientesBlockInItsOrder() {
        val model = journal(*mixed)

        val rows = tasks(WidgetTasks.contentOf(loaded(model), showNotes = true, today)).rows

        assertEquals(listOf("futura", "dos", "migrada", "uno"), rows.map { it.text })
        assertEquals(expected(model, showNotes = true), keyed(rows))
    }

    @Test
    fun noSubtaskDoneUnknownMigratedOriginalOrNoteIsARow() {
        val rows = tasks(WidgetTasks.contentOf(loaded(journal(*mixed)), showNotes = true, today)).rows.map { it.text }

        for (absent in listOf("sub de la hecha", "hecha", "dudosa", "subtarea de dos", "nota con hijas", "hija de la nota")) {
            assertTrue("$absent is not a widget row", absent !in rows)
        }
        assertEquals("the [>] original is not a row, only its pending copy", 1, rows.count { it == "migrada" })
    }

    @Test
    fun theRowsAreAtMostFive() {
        val model = journal(d(2), "- [ ] t1", "- [ ] t2", "- [ ] t3", "- [ ] t4", "- [ ] t5", "- [ ] t6", "- [ ] t7")

        val rows = tasks(WidgetTasks.contentOf(loaded(model), showNotes = true, today)).rows

        assertEquals(5, WidgetTasks.MAX_ROWS)
        assertEquals(listOf("t1", "t2", "t3", "t4", "t5"), rows.map { it.text })
        assertEquals(expected(model, showNotes = true).take(5), keyed(rows))
    }

    @Test
    fun eachRowCarriesTheKeyOfTheProjectionWithTheSameShowNotes() {
        // A note with the same text the same day shares the key base with the task (research Pitfall 6).
        val model = journal(d(2), "- igual", "- [ ] igual", "- [ ] otra")

        for (showNotes in listOf(true, false)) {
            val rows = tasks(WidgetTasks.contentOf(loaded(model), showNotes, today)).rows
            assertEquals("showNotes=$showNotes", expected(model, showNotes), keyed(rows))
            assertEquals(listOf("igual", "otra"), rows.map { it.text })
        }
    }

    @Test
    fun aJournalWithNoOpenFirstLevelTaskGivesNoRows() {
        val rows = tasks(WidgetTasks.contentOf(loaded(journal(d(2), "- [x] hecha", "- nota")), showNotes = true, today)).rows

        assertTrue(rows.isEmpty())
    }

    @Test
    fun loadingGivesTheLoadingSnapshot() {
        assertEquals(WidgetSnapshot.Loading, WidgetTasks.contentOf(RepositoryState.Loading, showNotes = true, today))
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
            assertEquals("$state", WidgetSnapshot.Message(kind), WidgetTasks.contentOf(state, showNotes = true, today))
        }
    }

    @Test
    fun withMoreThanFiveOpenFirstLevelTasksTheOverflowIsTheRest() {
        val model = journal(d(2), "- [ ] t1", "- [ ] t2", "- [ ] t3", "- [ ] t4", "- [ ] t5", "- [ ] t6", "- [ ] t7")

        val content = tasks(WidgetTasks.contentOf(loaded(model), showNotes = true, today))

        assertEquals(5, content.rows.size)
        assertEquals(2, content.overflow)
    }

    @Test
    fun withExactlyFiveOrNoOpenTasksThereIsNoOverflow() {
        val five = tasks(WidgetTasks.contentOf(loaded(journal(d(2), "- [ ] t1", "- [ ] t2", "- [ ] t3", "- [ ] t4", "- [ ] t5")), true, today))
        val none = tasks(WidgetTasks.contentOf(loaded(journal(d(2), "- [x] hecha", "- nota")), showNotes = true, today))

        assertEquals(5, five.rows.size)
        assertEquals(0, five.overflow)
        assertTrue(none.rows.isEmpty())
        assertEquals(0, none.overflow)
    }

    @Test
    fun aDoneParentAnUnknownTaskANoteAndASubtaskDoNotCountTowardTheOverflow() {
        val five = arrayOf("- [ ] t1", "- [ ] t2", "- [ ] t3", "- [ ] t4", "- [ ] t5")
        val others = arrayOf("- [x] hecha", "\t- [ ] sub de la hecha", "- [?] dudosa", "- nota", "\t- [ ] hija de la nota")

        val withFive = tasks(WidgetTasks.contentOf(loaded(journal(d(2), *five, *others)), showNotes = true, today))
        val withSix = tasks(WidgetTasks.contentOf(loaded(journal(d(2), *five, "- [ ] t6", "\t- [ ] sub de t6", *others)), true, today))

        assertEquals(0, withFive.overflow)
        assertEquals(1, withSix.overflow)
    }

    @Test
    fun eachRowCountsItsOpenSubtasksOnly() {
        val model = journal(
            d(2),
            "- [ ] dos abiertas",
            "\t- [ ] a",
            "\t- [x] b",
            "\t- nota hija",
            "\t- [ ] c",
            "- [ ] una abierta",
            "\t- [ ] d",
            "- [ ] sin subtareas",
        )

        val rows = tasks(WidgetTasks.contentOf(loaded(model), showNotes = true, today)).rows

        assertEquals(listOf("dos abiertas", "una abierta", "sin subtareas"), rows.map { it.text })
        assertEquals(listOf(2, 1, 0), rows.map { it.pendingSubtasks })
    }

    @Test
    fun anOpenSubtaskIsCountedOnceAndItsOwnChildrenAreNot() {
        // Subtasks are one level deep from the app (ADR-037): the counter is of the task's direct children only.
        val model = journal(d(2), "- [ ] padre", "\t- [ ] hija", "\t\t- [ ] nieta", "\t- [x] hecha", "\t\t- [ ] nieta abierta")

        val row = tasks(WidgetTasks.contentOf(loaded(model), showNotes = true, today)).rows.single()

        assertEquals(1, row.pendingSubtasks)
    }

    @Test
    fun aRowsTagsAreThoseOfItsProjectionRowInTheirOrder() {
        val model = journal(d(2), "- [ ] \$casa: \$urgente: limpiar", "- [ ] \$trabajo: informe", "- [ ] sin tags")

        val rows = tasks(WidgetTasks.contentOf(loaded(model), showNotes = true, today)).rows
        val projected = Projections.pendientes(model, ListOptions(showNotes = true, today = today)).rows.associateBy { it.key }

        assertEquals(listOf(listOf("CASA", "URGENTE"), listOf("TRABAJO"), emptyList()), rows.map { it.tags })
        for (row in rows) assertEquals(row.text, projected.getValue(row.key).tags, row.tags)
    }

    @Test
    fun eachRowKeyIsTheKeyOfTheSameLineInPendientesForEitherValueOfShowNotes() {
        // A note and a task with the same raw text at the same level share the key base (research Pitfall 6).
        val model = journal(d(1), "- igual", "- [ ] igual", d(2), "- [ ] igual", "- igual", "- [ ] igual")
        val lines = model.document.lines.indices.filter {
            (model.kindAt(it) as? LineKind.Task)?.state == TaskState.PENDING
        }

        for (showNotes in listOf(true, false)) {
            val rows = tasks(WidgetTasks.contentOf(loaded(model), showNotes, today)).rows
            val byLine = Projections.pendientes(model, ListOptions(showNotes, today)).rows.associateBy { it.index }
            val keys = homeBlocks(Projections.pendientes(model, ListOptions(showNotes, today))).pending.rows
                .filter { it.index in lines }
                .map { byLine.getValue(it.index).key }

            assertEquals("showNotes=$showNotes", 3, rows.size)
            assertEquals("showNotes=$showNotes", keys, rows.map { it.key })
        }
    }

    @Test
    fun aCopyMigratedOnTheSameDayAsItsOriginalHasTheKeyItHasInPendientes() {
        // D-06: the [>] original is not in Pendientes, so it takes no occurrence number from the copy's key (R-6).
        val model = journal(d(2), "- [>] mover", "- [ ] mover", "- nota", "- [ ] otra", "- [ ] mover")

        for (showNotes in listOf(true, false)) {
            val rows = tasks(WidgetTasks.contentOf(loaded(model), showNotes, today)).rows
            val projected = Projections.pendientes(model, ListOptions(showNotes, today)).rows.associateBy { it.key }

            assertEquals("showNotes=$showNotes", listOf("mover", "otra", "mover"), rows.map { it.text })
            assertEquals("showNotes=$showNotes", expected(model, showNotes), keyed(rows))
            for (row in rows) assertEquals(row.text, row.text, projected.getValue(row.key).text)
        }
    }

    @Test
    fun aNoteOfTodayChangesNoRowAndANoteOfAnotherDayNeitherShowsNorMovesAKey() {
        val withNotes = journal(d(1), "- nota de ayer", "- [ ] uno", d(2), "- nota de hoy", "- [ ] dos")
        val without = journal(d(1), "- [ ] uno", d(2), "- [ ] dos")

        for (showNotes in listOf(true, false)) {
            val a = tasks(WidgetTasks.contentOf(loaded(withNotes), showNotes, today)).rows
            val b = tasks(WidgetTasks.contentOf(loaded(without), showNotes, today)).rows
            assertEquals(listOf("dos", "uno"), a.map { it.text })
            assertEquals(b.map { it.key to it.text }, a.map { it.key to it.text })
        }
    }

    @Test
    fun everyRowCarriesTheReferenceOfItsLineWithItsKey() {
        val model = journal(d(1), "- [ ] igual", d(2), "- [ ] igual", "\t- [ ] sub", "- [ ] igual", "- [ ] otra")

        val rows = tasks(WidgetTasks.contentOf(loaded(model), showNotes = true, today)).rows
        val byKey = Projections.pendientes(model, ListOptions(showNotes = true, today = today)).rows.associateBy { it.key }

        assertEquals(4, rows.size)
        for (row in rows) {
            val line = byKey.getValue(row.key)
            assertEquals(row.key, line.index, row.ref.index)
            assertEquals(row.key, model.document.lines[line.index].text, row.ref.block.first())
            assertEquals(row.key, row.key, row.ref.key)
            assertEquals(row.key, WidgetTaskRef.of(model, line), row.ref)
        }
        val withSub = rows.single { it.ref.block.size > 1 }
        assertEquals(listOf("- [ ] igual", "\t- [ ] sub"), withSub.ref.block)
    }
}
