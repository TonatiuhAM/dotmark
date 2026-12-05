package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.ListOptions
import dev.tonatiuham.dotmark.domain.projection.Projections
import dev.tonatiuham.dotmark.domain.projection.RowKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ProjectionTest {
    private fun d(day: Int, month: Int = 12, year: Int = 2026): String = dayHeading(LocalDate.of(year, month, day))

    /** A journal under `# 2026` made of [lines]. */
    private fun journal(vararg lines: String): JournalModel =
        modelOf((listOf("# 2026", "") + lines).joinToString("\n") + "\n")

    private fun pend(model: JournalModel, showNotes: Boolean = true) = Projections.pendientes(model, ListOptions(showNotes))

    private fun texts(rows: List<EntryRow>) = rows.map { it.text }

    // ---- ordering -------------------------------------------------------------------------------------------

    @Test
    fun pendientesOrdersByDateDescendingThenFileOrderIncludingFutureDays() {
        val model = journal(d(1), "- [ ] a1", "- [ ] a2", d(3), "- [ ] b", d(5), "- [ ] c")

        val rows = pend(model).rows

        assertEquals(listOf("c", "b", "a1", "a2"), texts(rows))
        assertEquals(LocalDate.of(2026, 12, 5), rows[0].date)
        assertTrue(rows.all { it.kind == RowKind.Task(TaskState.PENDING) })
    }

    @Test
    fun adjacentDaysAreNewestFirstWithNoHeaderRows() {
        val model = journal(d(2), "- [ ] viejo", d(3), "- [ ] nuevo")

        val rows = pend(model).rows

        assertEquals(listOf("nuevo", "viejo"), texts(rows))
        assertEquals(2, rows.size)
    }

    @Test
    fun projectingTwiceGivesEqualRowsAndKeys() {
        val model = journal(d(1), "- [ ] a", "- [x] b", "\t- [ ] c", d(2), "- [ ] d", "- nota")

        assertEquals(pend(model).rows, pend(model).rows)
    }

    @Test
    fun emptyAndSingleCases() {
        assertTrue(pend(journal()).rows.isEmpty())
        assertTrue(pend(journal(d(1), "- [x] solo hecha")).rows.isEmpty())
        assertEquals(listOf("una"), texts(pend(journal(d(1), "- [ ] una")).rows))
    }

    // ---- which entries ----------------------------------------------------------------------------------------

    @Test
    fun unknownTasksAreIncludedAndUndatedEntriesAreNot() {
        val model = journal("- [ ] sin fecha", d(1), "- [?] rara", "- [ ] normal")

        val rows = pend(model).rows

        assertEquals(listOf("rara", "normal"), texts(rows))
        assertEquals(RowKind.Task(TaskState.UNKNOWN), rows[0].kind)
    }

    @Test
    fun migratedOriginalIsShownOnlyWhilePendingCopyExists() {
        val withCopy = journal(d(1), "- [>] mover", "- [>] sin copia", d(2), "- [ ] mover")
        val rows = pend(withCopy).rows
        assertEquals(listOf("mover", "mover"), texts(rows))
        assertEquals(
            listOf(RowKind.Task(TaskState.PENDING), RowKind.Task(TaskState.MIGRATED)),
            rows.map { it.kind },
        )
        assertEquals(listOf(LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 1)), rows.map { it.date })

        val copyDone = journal(d(1), "- [>] mover", d(2), "- [x] mover")
        assertTrue(pend(copyDone).rows.isEmpty())
    }

    @Test
    fun taskMigratedSeveralTimesShowsOnlyTheOriginalWhoseCopyIsPending() {
        val model = journal(d(1), "- [>] m", d(2), "- [>] m", d(3), "- [ ] m")

        val rows = pend(model).rows

        assertEquals(
            listOf(
                LocalDate.of(2026, 12, 3) to RowKind.Task(TaskState.PENDING),
                LocalDate.of(2026, 12, 2) to RowKind.Task(TaskState.MIGRATED),
            ),
            rows.map { it.date to it.kind },
        )
    }

    @Test
    fun malformedEntryWithDateIsShownAsMalformed() {
        val model = journal(d(1), "  - [ ] mal sangrada", "- [ ] bien")
        val malformedIndex = (0 until model.size).first { model.kindAt(it) is LineKind.MalformedEntry }

        val rows = pend(model).rows

        assertEquals(listOf("mal sangrada", "bien"), texts(rows))
        assertEquals(RowKind.Malformed, rows[0].kind)
        assertEquals(malformedIndex, rows[0].index)
        assertFalse(rows[0].firstLevel)
    }

    // ---- hierarchy (ADR-052, ADR-144) ----------------------------------------------------------------------

    @Test
    fun doneParentWithPendingChildBringsTheParentAsContext() {
        val model = journal(d(1), "- [x] padre", "\t- [ ] hijo")

        val rows = pend(model).rows

        assertEquals(listOf("padre", "hijo"), texts(rows))
        assertEquals(RowKind.Task(TaskState.DONE), rows[0].kind)
        assertTrue(rows[0].isContext)
        assertEquals(0, rows[0].depth)
        assertFalse(rows[1].isContext)
        assertEquals(1, rows[1].depth)
    }

    @Test
    fun pendingParentShowsChildNotesButNotChildrenOfOtherStates() {
        val model = journal(d(1), "- [ ] padre", "\t- [x] hecho", "\t- nota hija")

        val rows = pend(model, showNotes = false).rows

        assertEquals(listOf("padre", "nota hija"), texts(rows))
        assertEquals(RowKind.Note, rows[1].kind)
        assertEquals(1, rows[1].depth)
    }

    @Test
    fun ancestorsAreBroughtAllTheWayUp() {
        val model = journal(d(1), "- [x] abuelo", "\t- [x] padre", "\t\t- [ ] nieto")

        val rows = pend(model).rows

        assertEquals(listOf("abuelo", "padre", "nieto"), texts(rows))
        assertEquals(listOf(true, true, false), rows.map { it.isContext })
        assertEquals(listOf(0, 1, 2), rows.map { it.depth })
    }

    // ---- day notes (ADR-090) ----------------------------------------------------------------------------------

    @Test
    fun dayNotesAppearInFileOrderOnlyOnDaysWithAVisibleTask() {
        val model = journal(
            d(1), "- nota previa", "- [ ] t", "- nota siguiente",
            d(2), "- [x] hecha", "- nota sin tarea visible",
        )

        assertEquals(listOf("nota previa", "t", "nota siguiente"), texts(pend(model, showNotes = true).rows))
        assertEquals(listOf("t"), texts(pend(model, showNotes = false).rows))
    }

    @Test
    fun noteChildrenOfShownEntriesAreShownEvenWhenTheSettingIsOff() {
        val model = journal(d(1), "- [ ] t", "\t- subnota")

        assertEquals(listOf("t", "subnota"), texts(pend(model, showNotes = false).rows))
    }

    // ---- row content ------------------------------------------------------------------------------------------

    @Test
    fun rowTextAndTagsAreExactlyWhatCoreParsed() {
        val model = journal(d(1), "- [ ] \$work: hecho  con  ==resaltado== 🙂 ")

        val row = pend(model).rows.single()
        val kind = model.kindAt(row.index) as LineKind.Task

        assertEquals(kind.text, row.text)
        assertTrue(row.text.endsWith("hecho  con  ==resaltado== 🙂 "))
        assertEquals(model.effectiveTagsOf(row.index), row.tags)
        assertEquals(listOf("WORK"), row.tags)
    }

    // ---- keys -------------------------------------------------------------------------------------------------

    @Test
    fun duplicateLinesGetDistinctKeys() {
        val model = journal(d(1), "- [ ] igual", "- [ ] igual")

        val keys = pend(model).rows.map { it.key }

        assertEquals(2, keys.toSet().size)
    }

    @Test
    fun unchangedRowsKeepTheirKeyAcrossModelsThatDifferElsewhere() {
        val a = journal(d(1), "- [ ] estable", d(2), "- [ ] otra")
        val b = journal(d(1), "- [ ] estable", d(2), "- [ ] otra editada", "- [ ] extra")

        val keyA = pend(a).rows.first { it.text == "estable" }.key
        val keyB = pend(b).rows.first { it.text == "estable" }.key

        assertEquals(keyA, keyB)
    }

    // ---- recent done (ADR-048, ADR-145) ------------------------------------------------------------------------

    private fun doneModel(): JournalModel = journal(
        d(1), "- [x] a", "\t- [x] a1", "\t- [ ] a2",
        d(2), "- [x] b",
        d(3), "- [x] c", "- [ ] pendiente", "\t- [x] hijo hecho de pendiente",
    )

    @Test
    fun recentDoneHoldsTheNewestFirstLevelDoneTasks() {
        val rows = Projections.recentDone(doneModel(), 2).rows

        assertEquals(listOf("c", "b"), texts(rows))
        assertTrue(rows.all { !it.isContext && it.kind == RowKind.Task(TaskState.DONE) })
    }

    @Test
    fun recentDoneCarriesEachTasksDoneChildrenOnly() {
        val rows = Projections.recentDone(doneModel(), 3).rows

        assertEquals(listOf("c", "b", "a", "a1"), texts(rows))
        assertEquals(listOf(0, 0, 0, 1), rows.map { it.depth })
    }

    @Test
    fun recentDoneIsEmptyWithZeroOrNoDoneTasksAndShortWithFewer() {
        assertTrue(Projections.recentDone(doneModel(), 0).rows.isEmpty())
        assertTrue(Projections.recentDone(journal(d(1), "- [ ] x"), 5).rows.isEmpty())
        assertEquals(listOf("sola"), texts(Projections.recentDone(journal(d(1), "- [x] sola"), 5).rows))
    }

    @Test
    fun recentDoneWithNoPendingStillWorksAlongsideEmptyPendientes() {
        val model = journal(d(1), "- [x] hecha")

        assertTrue(pend(model).rows.isEmpty())
        assertEquals(listOf("hecha"), texts(Projections.recentDone(model, 5).rows))
    }
}
