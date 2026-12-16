package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.domain.projection.ListOptions
import dev.tonatiuham.dotmark.domain.projection.Projections
import dev.tonatiuham.dotmark.domain.projection.RowKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Projections.day (D-01, Q5): a day's valid entries in file order, children under their parent. */
class DayProjectionTest {
    private fun d(day: Int, month: Int = 12, year: Int = 2026): String = dayHeading(LocalDate.of(year, month, day))

    private fun journal(vararg lines: String): JournalModel =
        modelOf((listOf("# 2026", "") + lines).joinToString("\n") + "\n")

    private val dec1 = LocalDate.of(2026, 12, 1)

    @Test
    fun everyStateAndNoteOfTheDayInFileOrderEachWithItsOwnKind() {
        val model = journal(
            d(1),
            "- [ ] pendiente", "- [x] hecha", "- [>] migrada", "- [-] cancelada", "- [?] rara", "- una nota",
        )

        val rows = Projections.day(model, dec1).rows

        assertEquals(listOf("pendiente", "hecha", "migrada", "cancelada", "rara", "una nota"), rows.map { it.text })
        assertEquals(
            listOf(
                RowKind.Task(TaskState.PENDING),
                RowKind.Task(TaskState.DONE),
                RowKind.Task(TaskState.MIGRATED),
                RowKind.Task(TaskState.CANCELLED),
                RowKind.Task(TaskState.UNKNOWN),
                RowKind.Note,
            ),
            rows.map { it.kind },
        )
    }

    @Test
    fun childrenFollowTheirParentAtTheRightDepthAndAreNeverContext() {
        val model = journal(d(1), "- [ ] padre", "\t- [ ] hijo tarea", "\t- hijo nota", "- [x] otra")

        val rows = Projections.day(model, dec1).rows

        assertEquals(listOf("padre", "hijo tarea", "hijo nota", "otra"), rows.map { it.text })
        assertEquals(listOf(0, 1, 1, 0), rows.map { it.depth })
        assertTrue(rows.none { it.isContext })
    }

    @Test
    fun malformedLinesAreLeftOutAndTheirValidSiblingsStay() {
        val model = journal(d(1), "- [ ] antes", "  - [ ] mal sangrada", "- [ ] despues")
        assertTrue((0 until model.size).any { model.kindAt(it) is LineKind.MalformedEntry })

        val rows = Projections.day(model, dec1).rows

        assertEquals(listOf("antes", "despues"), rows.map { it.text })
        assertTrue(rows.none { it.kind == RowKind.Malformed })
    }

    @Test
    fun otherDaysUndatedEntriesAndDatesWithoutHeadingGiveNothing() {
        val model = journal("- [ ] sin fecha", d(1), "- [ ] del uno", d(2), "- [ ] del dos")

        assertEquals(listOf("del uno"), Projections.day(model, dec1).rows.map { it.text })
        assertEquals(listOf("del dos"), Projections.day(model, LocalDate.of(2026, 12, 2)).rows.map { it.text })
        assertTrue(Projections.day(model, LocalDate.of(2026, 12, 3)).rows.isEmpty())
    }

    @Test
    fun keysEqualTheKeysOfTheSameLinesInPendientesAndProjectingTwiceIsEqual() {
        val model = journal(d(1), "- [ ] a", "\t- [ ] b", "- [ ] a", d(2), "- [ ] c")

        val day = Projections.day(model, dec1).rows
        val pend = Projections.pendientes(model, ListOptions(today = dec1)).rows.filter { it.date == dec1 }

        assertEquals(3, day.size)
        assertEquals(pend.associate { it.index to it.key }, day.associate { it.index to it.key })
        assertEquals(day, Projections.day(model, dec1).rows)
    }

    @Test
    fun notesAreShownEvenWhenPendientesHidesThem() {
        val model = journal(d(1), "- [ ] tarea", "- nota del dia")
        val hidden = Projections.pendientes(model, ListOptions(showNotes = false, today = dec1)).rows

        val rows = Projections.day(model, dec1).rows

        assertFalse(hidden.any { it.kind == RowKind.Note })
        assertEquals(listOf("tarea", "nota del dia"), rows.map { it.text })
        assertEquals(RowKind.Note, rows[1].kind)
    }

    @Test
    fun theProjectedListCarriesTheModelItWasBuiltFrom() {
        val model = journal(d(1), "- [ ] a")

        assertEquals(model, Projections.day(model, dec1).model)
    }
}
