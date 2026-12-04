package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.LineKind.MalformedEntry
import dev.tonatiuham.dotmark.core.model.LineKind.Note
import dev.tonatiuham.dotmark.core.model.LineKind.OpaqueLine
import dev.tonatiuham.dotmark.core.model.LineKind.Task
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.core.parse.EntryScanner
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskStateTest {

    private fun model(name: String): JournalModel = JournalParser.parse(fixtureDoc(name))

    private fun JournalModel.task(i: Int): Task {
        val kind = kindAt(i)
        assertTrue("line $i expected Task but was ${kind::class.simpleName}", kind is Task)
        return kind as Task
    }

    private fun JournalModel.note(i: Int): Note {
        val kind = kindAt(i)
        assertTrue("line $i expected Note but was ${kind::class.simpleName}", kind is Note)
        return kind as Note
    }

    @Test
    fun statesFixture() {
        val m = model("states.md")
        assertEquals(TaskState.PENDING, m.task(3).state)
        assertEquals(TaskState.DONE, m.task(4).state)
        assertEquals(TaskState.MIGRATED, m.task(5).state)
        assertEquals(TaskState.CANCELLED, m.task(6).state)
        assertEquals("-", m.task(6).stateChar)
        assertEquals(TaskState.CANCELLED, m.task(7).state)
        assertEquals("/", m.task(7).stateChar)
        assertEquals(TaskState.UNKNOWN, m.task(8).state)
        assertEquals("X", m.task(8).stateChar)
        assertEquals(TaskState.UNKNOWN, m.task(9).state)
        assertEquals("?", m.task(9).stateChar)
    }

    @Test
    fun stateIsExactlyOneCodePoint() {
        val m = model("states.md")
        val emoji = m.task(10)
        assertEquals(TaskState.UNKNOWN, emoji.state)
        assertEquals("🎉", emoji.stateChar)
        assertEquals(2, emoji.stateChar.length)
        assertEquals(3, emoji.stateOffset)
        assertEquals("emoji", emoji.text)
        // Not tasks: no single code point between the brackets.
        assertEquals("[] vacia", m.note(11).text)
        assertEquals("[ab] dos", m.note(12).text)
    }

    @Test
    fun stateOffsetFollowsTheIndent() {
        val tab = EntryScanner.scan("\t- [x] a") as Task
        assertEquals(4, tab.stateOffset)
        val spaces = EntryScanner.scan("        - [x] a") as Task
        assertEquals(11, spaces.stateOffset)
        assertEquals(2, spaces.level)
    }

    @Test
    fun emptyTextTasksAndNotes() {
        val m = model("empty-task.md")
        assertEquals("", m.task(3).text)
        assertEquals(TaskState.PENDING, m.task(3).state)
        assertEquals("texto", m.task(4).text)
        assertEquals("", m.task(5).text)
        assertEquals("", m.note(6).text)
        assertEquals(OpaqueLine, m.kindAt(7))
    }

    @Test
    fun fromStateCharMapsEveryState() {
        assertEquals(TaskState.PENDING, TaskState.fromStateChar(" "))
        assertEquals(TaskState.DONE, TaskState.fromStateChar("x"))
        assertEquals(TaskState.MIGRATED, TaskState.fromStateChar(">"))
        assertEquals(TaskState.CANCELLED, TaskState.fromStateChar("-"))
        assertEquals(TaskState.CANCELLED, TaskState.fromStateChar("/"))
        assertEquals(TaskState.UNKNOWN, TaskState.fromStateChar("X"))
        assertEquals(TaskState.UNKNOWN, TaskState.fromStateChar("!"))
        assertEquals(TaskState.UNKNOWN, TaskState.fromStateChar("🎉"))
    }

    @Test
    fun indentationValidity() {
        val valid = model("indent-valid.md")
        val levels = listOf(3 to 0, 4 to 1, 5 to 2, 6 to 0, 7 to 1)
        for ((i, level) in levels) assertEquals("line $i", level, valid.task(i).level)
        assertEquals(2, valid.note(8).level)

        val invalid = model("indent-invalid.md")
        assertEquals(0, invalid.task(3).level)
        for (i in 4..9) {
            val kind = invalid.kindAt(i)
            assertTrue("line $i expected MalformedEntry but was ${kind::class.simpleName}", kind is MalformedEntry)
        }
        assertTrue((invalid.kindAt(5) as MalformedEntry).inner is Note)
        assertEquals(" ", (invalid.kindAt(4) as MalformedEntry).indent)
        assertEquals("un espacio", ((invalid.kindAt(4) as MalformedEntry).inner as Task).text)
    }

    @Test
    fun linesBeforeTheFirstYearAreOpaque() {
        val m = model("before-first-year.md")
        for (i in 0..3) assertEquals("line $i", OpaqueLine, m.kindAt(i))
        assertEquals(LineKind.YearHeading(2026), m.kindAt(4))
        m.task(7)
    }

    @Test
    fun sectionMarkerAndWhitespaceOnlyLinesAreOpaque() {
        val sections = model("section-marker.md")
        assertEquals(OpaqueLine, sections.kindAt(4))
        sections.task(3)
        sections.task(5)
        assertEquals(OpaqueLine, model("tabs.md").kindAt(4))
    }

    @Test
    fun precedenceAndNonEntries() {
        assertTrue(EntryScanner.scan("- [x] a") is Task)
        assertTrue(EntryScanner.scan(" - [ ] a") is MalformedEntry)
        for (opaque in listOf("  prose", "* item", "+ item", "-item", "-\titem", "-", "", "\t", "    ")) {
            assertEquals("[$opaque]", null, EntryScanner.scan(opaque))
        }
        assertEquals("[", (EntryScanner.scan("- [") as Note).text)
    }
}
