package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.data.SyntheticJournal
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.FormatProblems
import dev.tonatiuham.dotmark.domain.projection.ListOptions
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.projection.ProblemKind
import dev.tonatiuham.dotmark.domain.projection.Projections
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.domain.projection.originalDateLabel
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
    fun recentDoneKeysNeverCollideWithPendientesKeys() {
        val model = journal(d(1), "- [x] padre", "\t- [ ] hijo")

        val pendKeys = pend(model).rows.map { it.key }.toSet()
        val doneKeys = Projections.recentDone(model, 5).rows.map { it.key }

        assertEquals(listOf("padre"), texts(Projections.recentDone(model, 5).rows))
        assertTrue(doneKeys.none { it in pendKeys })
    }

    @Test
    fun recentDoneWithNoPendingStillWorksAlongsideEmptyPendientes() {
        val model = journal(d(1), "- [x] hecha")

        assertTrue(pend(model).rows.isEmpty())
        assertEquals(listOf("hecha"), texts(Projections.recentDone(model, 5).rows))
    }

    // ---- Terminadas, Migradas, Canceladas (spec 05 sections 3.2-3.5) ------------------------------------------------

    private fun mixedModel(): JournalModel = journal(
        d(1), "- [x] h1", "- [>] m1", "- [-] c1", "- [/] c2", "- [ ] p1",
        d(2), "- [x] h2", "- [x] h3", "- [>] m2", "- [ ] p2",
    )

    @Test
    fun eachStateListHoldsOnlyItsOwnStateNewestDayFirstThenFileOrder() {
        val model = mixedModel()

        assertEquals(listOf("h2", "h3", "h1"), texts(Projections.terminadas(model).rows))
        assertEquals(listOf("m2", "m1"), texts(Projections.migradas(model).rows))
        assertEquals(listOf("c1", "c2"), texts(Projections.canceladas(model).rows))
    }

    @Test
    fun emptyStateListsAreEmpty() {
        val model = journal(d(1), "- [ ] solo pendiente")

        assertTrue(Projections.terminadas(model).rows.isEmpty())
        assertTrue(Projections.migradas(model).rows.isEmpty())
        assertTrue(Projections.canceladas(model).rows.isEmpty())
    }

    @Test
    fun migradasListsEveryMigratedTaskEvenWithoutACopy() {
        val model = journal(d(1), "- [>] sin copia", "- [>] con copia", d(2), "- [x] con copia")

        assertEquals(listOf("sin copia", "con copia"), texts(Projections.migradas(model).rows))
    }

    @Test
    fun hierarchyAppliesToEveryList() {
        val model = journal(
            d(1), "- [ ] padre pendiente", "\t- [x] hijo hecho", "\t- [ ] hijo pendiente", "\t- nota hija",
            "- [x] hecho con hijo pendiente", "\t- [ ] pendiente bajo hecho",
        )

        val rows = Projections.terminadas(model).rows

        assertEquals(
            listOf("padre pendiente", "hijo hecho", "nota hija", "hecho con hijo pendiente"),
            texts(rows),
        )
        assertEquals(listOf(true, false, false, false), rows.map { it.isContext })
        assertEquals(listOf(0, 1, 1, 0), rows.map { it.depth })
    }

    @Test
    fun dayNotesFollowTheSameRuleInEveryList() {
        val model = journal(
            d(1), "- [x] h", "- nota del dia",
            d(2), "- [ ] p", "- nota otro dia",
        )

        assertEquals(listOf("h", "nota del dia"), texts(Projections.terminadas(model, ListOptions(showNotes = true)).rows))
        assertEquals(listOf("h"), texts(Projections.terminadas(model, ListOptions(showNotes = false)).rows))
        assertTrue(Projections.canceladas(model, ListOptions(showNotes = true)).rows.isEmpty())
    }

    @Test
    fun forScreenDispatchesToTheFiveProjections() {
        val model = mixedModel()
        val options = ListOptions(showNotes = true)

        assertEquals(Projections.pendientes(model, options).rows, Projections.forScreen(ListScreen.PENDIENTES, model, options).rows)
        assertEquals(Projections.terminadas(model, options).rows, Projections.forScreen(ListScreen.TERMINADAS, model, options).rows)
        assertEquals(Projections.migradas(model, options).rows, Projections.forScreen(ListScreen.MIGRADAS, model, options).rows)
        assertEquals(Projections.canceladas(model, options).rows, Projections.forScreen(ListScreen.CANCELADAS, model, options).rows)
        assertEquals(Projections.notas(model).rows, Projections.forScreen(ListScreen.NOTAS, model, options).rows)
    }

    @Test
    fun stateListKeysSurviveChangesElsewhere() {
        val a = journal(d(1), "- [x] estable", d(2), "- [x] otra")
        val b = journal(d(1), "- [x] estable", d(2), "- [x] otra", "- [x] extra", d(3), "- [ ] nueva")

        val keyA = Projections.terminadas(a).rows.first { it.text == "estable" }.key
        val keyB = Projections.terminadas(b).rows.first { it.text == "estable" }.key

        assertEquals(keyA, keyB)
        assertEquals(Projections.terminadas(a).rows, Projections.terminadas(a).rows)
    }

    // ---- format problems (spec 03 section 3.9) ---------------------------------------------------------------------

    @Test
    fun formatProblemsListsEveryMalformedLineInFileOrder() {
        val model = journal(
            d(1), "  - [ ] mal sangrada", "- [ ] bien",
            "## 45.Dic.Mar", "- [x] bajo el heading roto",
            "   - nota mal sangrada",
        )
        val expected = (0 until model.size).filter {
            val kind = model.kindAt(it)
            kind is LineKind.MalformedEntry || kind is LineKind.MalformedDayHeading
        }
        assertEquals(3, expected.size)

        val list = FormatProblems.of(model)

        assertEquals(expected, list.items.map { it.index })
        assertEquals(listOf(ProblemKind.ENTRY, ProblemKind.HEADING, ProblemKind.ENTRY), list.items.map { it.kind })
        assertEquals(listOf("  - [ ] mal sangrada", "## 45.Dic.Mar", "   - nota mal sangrada"), list.items.map { it.text })
        assertEquals(3, list.count)
    }

    @Test
    fun cleanFileHasNoFormatProblems() {
        val list = FormatProblems.of(journal(d(1), "- [ ] a", "- nota", "\t- [x] b"))

        assertEquals(0, list.count)
        assertTrue(list.items.isEmpty())
    }

    // ---- size smoke (ADR-133 scale) ----------------------------------------------------------------------------------

    @Test
    fun projectingTenThousandLinesStaysUnderOneSecond() {
        val model = modelOf(SyntheticJournal.text(10_000))
        val options = ListOptions(showNotes = true)
        ListScreen.entries.forEach { Projections.forScreen(it, model, options) } // warm-up

        val start = System.nanoTime()
        val sizes = ListScreen.entries.associateWith { Projections.forScreen(it, model, options).rows.size }
        FormatProblems.of(model)
        val millis = (System.nanoTime() - start) / 1_000_000

        assertTrue("projections took $millis ms", millis < 1000)
        // The synthetic journal has pending, done and note entries but no migrated or cancelled ones.
        assertTrue(sizes.getValue(ListScreen.PENDIENTES) > 0)
        assertTrue(sizes.getValue(ListScreen.TERMINADAS) > 0)
        assertTrue(sizes.getValue(ListScreen.NOTAS) > 0)
    }

    // ---- original date label (ADR-147) ---------------------------------------------------------------------------

    @Test
    fun dateLabelOmitsTheYearOnlyInTheCurrentYear() {
        val today = LocalDate.of(2026, 12, 4)

        assertEquals("01.Dic.Mar", originalDateLabel(LocalDate.of(2026, 12, 1), today))
        assertEquals("01.Dic.Lun · 2025", originalDateLabel(LocalDate.of(2025, 12, 1), today))
        assertEquals("09.Ene.Vie", originalDateLabel(LocalDate.of(2026, 1, 9), today))
        assertEquals("31.Dic.Vie · 2027", originalDateLabel(LocalDate.of(2027, 12, 31), today))
    }

    @Test
    fun dateLabelEqualsTheHeadingTextWithoutTheMarker() {
        val today = LocalDate.of(2026, 12, 4)
        for (offset in 0L..400L) {
            val date = LocalDate.of(2026, 1, 1).plusDays(offset)
            val label = originalDateLabel(date, today)
            val expected = dayHeading(date).removePrefix("## ") + if (date.year != today.year) " · ${date.year}" else ""
            assertEquals(expected, label)
        }
    }
}
