package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.domain.ritual.ritualQueue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RitualTest {
    private val today = LocalDate.of(2026, 12, 4)

    private fun d(day: Int, month: Int = 12, year: Int = 2026): String = dayHeading(LocalDate.of(year, month, day))

    /** A journal under `# 2026` made of [lines]. */
    private fun journal(vararg lines: String): JournalModel =
        modelOf((listOf("# 2026", "") + lines).joinToString("\n") + "\n")

    private fun texts(model: JournalModel, on: LocalDate = today) = ritualQueue(model, on).map { it.text }

    // ---- RIT-01: which tasks and in which order ----------------------------------------------------------

    @Test
    fun theQueueHoldsEarlierFirstLevelPendingTasksNewestDayFirstWithFileOrderInsideADay() {
        val model = journal(
            d(1), "- [ ] primera del 1", "- [ ] segunda del 1",
            d(3), "- [ ] del 3",
            d(4), "- [ ] de hoy",
            d(5), "- [ ] de mañana",
        )

        val queue = ritualQueue(model, today)

        assertEquals(listOf("del 3", "primera del 1", "segunda del 1"), queue.map { it.text })
        assertEquals(listOf(3, 1, 1), queue.map { it.date.dayOfMonth })
        assertTrue(queue[1].index < queue[2].index)
    }

    @Test
    fun aTaskDatedYesterdayIsQueuedAndOneDatedTodayIsNot() {
        val model = journal(d(3), "- [ ] ayer", d(4), "- [ ] hoy")

        assertEquals(listOf("ayer"), texts(model))
        assertEquals(listOf("hoy", "ayer"), texts(model, on = LocalDate.of(2026, 12, 5)))
    }

    @Test
    fun datesCompareAsLocalDatesAcrossYearHeadingsNotAsHeadingText() {
        // "20.Dic" sorts after "03.Ene" as text, but 2026-01-03 is the newer date.
        val model = modelOf(
            listOf(
                "# 2026", "", d(3, month = 1), "- [ ] enero 2026", "",
                "# 2025", "", d(20, year = 2025), "- [ ] diciembre 2025", "",
            ).joinToString("\n") + "\n",
        )

        val queue = ritualQueue(model, LocalDate.of(2026, 2, 1))

        assertEquals(listOf("enero 2026", "diciembre 2025"), queue.map { it.text })
        assertEquals(listOf(LocalDate.of(2026, 1, 3), LocalDate.of(2025, 12, 20)), queue.map { it.date })
    }

    @Test
    fun onlyPendingAndUnknownFirstLevelTasksAreQueuedNotOtherStatesNotesOrSubtasks() {
        val model = journal(
            d(1),
            "- [x] hecha", "- [-] cancelada", "- [/] cancelada 2", "- [>] migrada", "- nota",
            "- [?] desconocida", "- [ ] pendiente", "\t- [ ] subtarea pendiente",
        )

        assertEquals(listOf("desconocida", "pendiente"), texts(model))
    }

    @Test
    fun aFirstLevelUnknownTaskDatedEarlierIsInTheQueue() {
        val model = journal(d(2), "- [?] rara", d(4), "- [?] rara de hoy")

        val queue = ritualQueue(model, today)

        assertEquals(listOf("rara"), queue.map { it.text })
    }

    @Test
    fun aModelWithNoEarlierFirstLevelPendingTaskYieldsAnEmptyQueue() {
        assertTrue(ritualQueue(journal(d(4), "- [ ] hoy", d(1), "- [x] hecha"), today).isEmpty())
        assertTrue(ritualQueue(modelOf(""), today).isEmpty())
        assertTrue(ritualQueue(journal(d(1), "- [ ] pendiente", "- nota"), LocalDate.of(2026, 12, 1)).isEmpty())
    }

    // ---- RIT-01: cards -----------------------------------------------------------------------------------

    @Test
    fun aSubtaskIsListedOnItsParentsCardWithItsStateAndNotAsACardOfItsOwn() {
        val model = journal(
            d(1),
            "- [ ] \$CASA: padre", "\t- [ ] sub pendiente", "\t- [x] sub hecha", "\t- nota hija", "\t- [-] sub cancelada",
        )

        val queue = ritualQueue(model, today)

        assertEquals(1, queue.size)
        val card = queue[0]
        assertEquals("padre", card.text)
        assertEquals(listOf("CASA"), card.tags)
        assertEquals(LocalDate.of(2026, 12, 1), card.date)
        assertEquals(listOf("sub pendiente", "sub hecha", "nota hija", "sub cancelada"), card.children.map { it.text })
        assertEquals(
            listOf(
                RowKind.Task(TaskState.PENDING), RowKind.Task(TaskState.DONE), RowKind.Note, RowKind.Task(TaskState.CANCELLED),
            ),
            card.children.map { it.kind },
        )
        assertTrue(card.children.all { it.depth == 1 && !it.isContext && !it.firstLevel })
        assertEquals(listOf(listOf("CASA")), card.children.map { it.tags }.distinct())
    }

    @Test
    fun cardAndChildKeysAreUniqueAndStableForIdenticalLines() {
        val model = journal(d(1), "- [ ] igual", "\t- [ ] hijo", d(2), "- [ ] igual", "\t- [ ] hijo")

        val queue = ritualQueue(model, today)
        val keys = queue.flatMap { listOf(it.key) + it.children.map { c -> c.key } }

        assertEquals(4, keys.size)
        assertEquals(keys.size, keys.toSet().size)
        assertEquals(keys, ritualQueue(model, today).flatMap { listOf(it.key) + it.children.map { c -> c.key } })
    }

    @Test
    fun aCardCarriesTheModelAndTheLineIndexOfItsTask() {
        val model = journal(d(1), "- [ ] uno", "- [ ] dos")

        val queue = ritualQueue(model, today)

        assertTrue(queue.all { it.model === model })
        assertEquals(listOf("uno", "dos"), queue.map { (model.kindAt(it.index) as LineKind.Task).text })
    }

    // ---- RIT-01: recomputed from the current model -------------------------------------------------------

    @Test
    fun afterTheHeadTaskIsMarkedDoneProjectingAgainYieldsTheNextCardFirst() {
        fun model(first: String) = journal(d(1), "- [ ] segunda", d(3), "- [$first] primera")

        val before = ritualQueue(model(" "), today)
        val after = ritualQueue(model("x"), today)

        assertEquals(listOf("primera", "segunda"), before.map { it.text })
        assertEquals(listOf("segunda"), after.map { it.text })
        assertEquals("segunda", after.first().text)
    }
}
