package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.domain.projection.Projections
import dev.tonatiuham.dotmark.domain.projection.RowKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NotesTest {
    private fun d(day: Int): String = dayHeading(LocalDate.of(2026, 12, day))

    private fun journal(vararg lines: String): JournalModel =
        modelOf((listOf("# 2026", "") + lines).joinToString("\n") + "\n")

    private fun texts(model: JournalModel) = Projections.notas(model).rows.map { it.text }

    @Test
    fun notesAreNewestDayFirstThenFileOrder() {
        val model = journal(d(1), "- vieja a", "- vieja b", d(3), "- nueva a", d(2), "- media")

        assertEquals(listOf("nueva a", "media", "vieja a", "vieja b"), texts(model))
    }

    @Test
    fun childNotesAreIndentedUnderTheirParentNote() {
        val model = journal(d(1), "- padre", "\t- hija 1", "\t- hija 2", "- otra")

        val rows = Projections.notas(model).rows

        assertEquals(listOf("padre", "hija 1", "hija 2", "otra"), rows.map { it.text })
        assertEquals(listOf(0, 1, 1, 0), rows.map { it.depth })
        assertEquals(listOf(true, false, false, true), rows.map { it.firstLevel })
        assertTrue(rows.all { it.kind == RowKind.Note && !it.isContext })
    }

    @Test
    fun tasksNeverAppearAndNoteChildrenOfTasksAreStillListed() {
        val model = journal(d(1), "- [ ] tarea", "\t- nota bajo tarea", "- [x] hecha", "- nota")

        val rows = Projections.notas(model).rows

        assertEquals(listOf("nota bajo tarea", "nota"), rows.map { it.text })
        assertEquals(listOf(0, 0), rows.map { it.depth })
    }

    @Test
    fun noNotesAndASingleNote() {
        assertTrue(texts(journal(d(1), "- [ ] solo tarea")).isEmpty())
        assertTrue(texts(journal()).isEmpty())
        assertEquals(listOf("unica"), texts(journal(d(1), "- unica")))
    }

    @Test
    fun undatedAndMalformedNotesAreNotListed() {
        val model = journal("- sin fecha", d(1), "  - mal sangrada", "- buena")

        assertEquals(listOf("buena"), texts(model))
    }

    @Test
    fun textIsAsCoreParsedAndTagsAreUppercaseChips() {
        val model = journal(d(1), "- \$work: ==resaltado== con emoji 🙂  ")

        val row = Projections.notas(model).rows.single()
        val kind = model.kindAt(row.index) as LineKind.Note

        assertEquals(kind.text, row.text)
        assertTrue(row.text.contains("==resaltado== con emoji 🙂"))
        assertEquals(listOf("WORK"), row.tags)
        assertEquals(LocalDate.of(2026, 12, 1), row.date)
    }

    @Test
    fun childNotesInheritTheParentsTags() {
        val model = journal(d(1), "- \$work: padre", "\t- hija")

        val rows = Projections.notas(model).rows

        assertEquals(listOf(listOf("WORK"), listOf("WORK")), rows.map { it.tags })
    }

    @Test
    fun orderIsStableAcrossProjectionsAndKeysAreDistinct() {
        val model = journal(d(2), "- x", "- x", d(1), "- y")

        val first = Projections.notas(model).rows
        val second = Projections.notas(model).rows

        assertEquals(first, second)
        assertEquals(3, first.map { it.key }.toSet().size)
    }
}
