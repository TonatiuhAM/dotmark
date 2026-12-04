package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.LineKind.Note
import dev.tonatiuham.dotmark.core.model.LineKind.Task
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.doc
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskStateTest {

    private fun model(name: String): JournalModel = JournalParser.parse(fixtureDoc(name))

    private fun task(m: JournalModel, i: Int): Task {
        val k = m.kindAt(i)
        assertTrue("line $i is ${k::class.simpleName}, expected Task", k is Task)
        return k as Task
    }

    private fun note(m: JournalModel, i: Int): Note {
        val k = m.kindAt(i)
        assertTrue("line $i is ${k::class.simpleName}, expected Note", k is Note)
        return k as Note
    }

    /** One-line journal under a valid day heading; returns the classification of the entry line (index 3). */
    private fun lineKind(entryLine: String): LineKind {
        val m = JournalParser.parse(doc("# 2026\n\n## 30.Nov.Lun\n$entryLine\n"))
        return m.kindAt(3)
    }

    @Test
    fun fromStateCharMapsEveryCode() {
        assertEquals(TaskState.PENDING, TaskState.fromStateChar(" "))
        assertEquals(TaskState.DONE, TaskState.fromStateChar("x"))
        assertEquals(TaskState.MIGRATED, TaskState.fromStateChar(">"))
        assertEquals(TaskState.CANCELLED, TaskState.fromStateChar("-"))
        assertEquals(TaskState.CANCELLED, TaskState.fromStateChar("/"))
        for (c in listOf("X", "?", "🎉", "", "xx", "*")) {
            assertEquals("state '$c'", TaskState.UNKNOWN, TaskState.fromStateChar(c))
        }
    }

    @Test
    fun statesFixture() {
        val m = model("states.md")
        val expected = listOf(
            3 to (TaskState.PENDING to " "),
            4 to (TaskState.DONE to "x"),
            5 to (TaskState.MIGRATED to ">"),
            6 to (TaskState.CANCELLED to "-"),
            7 to (TaskState.CANCELLED to "/"),
            8 to (TaskState.UNKNOWN to "X"),
            9 to (TaskState.UNKNOWN to "?"),
            10 to (TaskState.UNKNOWN to "🎉"),
        )
        for ((i, e) in expected) {
            val t = task(m, i)
            assertEquals("state at line $i", e.first, t.state)
            assertEquals("stateChar at line $i", e.second, t.stateChar)
            assertEquals("stateOffset at line $i", 3, t.stateOffset)
        }
        assertEquals(2, task(m, 10).stateChar.length)
        assertEquals("[] vacia", note(m, 11).text)
        assertEquals("[ab] dos", note(m, 12).text)
    }

    @Test
    fun emptyTextsFixture() {
        val m = model("empty-task.md")
        assertEquals("", task(m, 3).text)
        assertEquals("texto", task(m, 4).text)
        assertEquals("", task(m, 5).text)
        assertEquals("", note(m, 6).text)
        assertEquals(LineKind.OpaqueLine, m.kindAt(7))
    }

    @Test
    fun codePointStateAtOffsetWithIndent() {
        val k = lineKind("\t- [🎉] emoji")
        assertTrue(k is Task)
        k as Task
        assertEquals("🎉", k.stateChar)
        assertEquals(TaskState.UNKNOWN, k.state)
        assertEquals(1 + 3, k.stateOffset)
        assertEquals("emoji", k.text)
    }

    @Test
    fun indentationValidityFixtures() {
        val valid = model("indent-valid.md")
        val levels = listOf(0, 1, 2, 0, 1, 2)
        for ((n, level) in levels.withIndex()) {
            val k = valid.kindAt(3 + n)
            assertTrue("line ${3 + n} is ${k::class.simpleName}, expected Entry", k is LineKind.Entry)
            assertEquals("level at line ${3 + n}", level, (k as LineKind.Entry).level)
        }

        val invalid = model("indent-invalid.md")
        assertTrue(invalid.kindAt(3) is Task)
        for (i in 4..9) {
            val k = invalid.kindAt(i)
            assertTrue("line $i is ${k::class.simpleName}, expected MalformedEntry", k is LineKind.MalformedEntry)
        }
        assertTrue((invalid.kindAt(5) as LineKind.MalformedEntry).inner is Note)
        for (i in listOf(4, 6, 7, 8, 9)) {
            assertTrue((invalid.kindAt(i) as LineKind.MalformedEntry).inner is Task)
        }
    }

    @Test
    fun precedenceAndOpaqueShapes() {
        assertTrue("- [x] a", lineKind("- [x] a") is Task)
        assertTrue(" - [ ] a", lineKind(" - [ ] a") is LineKind.MalformedEntry)
        for (opaque in listOf("  prose", "* item", "+ item", "-item", "-\titem", "-", "", "\t", "   ")) {
            assertEquals("'$opaque'", LineKind.OpaqueLine, lineKind(opaque))
        }
        assertTrue(lineKind("- ") is Note)
        assertTrue(lineKind("- []") is Note)
        assertTrue(lineKind("- [ab]") is Note)
    }

    @Test
    fun beforeFirstYearIsOpaque() {
        val m = model("before-first-year.md")
        for (i in 0..3) assertEquals("line $i", LineKind.OpaqueLine, m.kindAt(i))
        assertEquals(LineKind.YearHeading(2026), m.kindAt(4))
        assertTrue(m.kindAt(7) is Task)
    }

    @Test
    fun sectionMarkerAndWhitespaceOnlyLinesAreOpaque() {
        assertEquals(LineKind.OpaqueLine, model("section-marker.md").kindAt(4))
        assertEquals(LineKind.OpaqueLine, model("tabs.md").kindAt(4))
    }

    @Test
    fun everySyntheticFixtureHasOneKindPerLine() {
        for (name in dev.tonatiuham.dotmark.core.testsupport.Fixtures.SYNTHETIC - dev.tonatiuham.dotmark.core.testsupport.Fixtures.NON_UTF8) {
            val d = fixtureDoc(name)
            val m = JournalParser.parse(d)
            assertEquals("$name size", d.lines.size, m.size)
            var yearN = 0; var dayN = 0; var malDayN = 0; var taskN = 0; var noteN = 0; var malEntN = 0; var opaqueN = 0
            for (i in 0 until m.size) {
                when (m.kindAt(i)) {
                    is LineKind.YearHeading -> yearN++
                    is LineKind.DayHeading -> dayN++
                    is LineKind.MalformedDayHeading -> malDayN++
                    is Task -> taskN++
                    is Note -> noteN++
                    is LineKind.MalformedEntry -> malEntN++
                    LineKind.OpaqueLine -> opaqueN++
                }
            }
            assertEquals("$name kind counts", d.lines.size, yearN + dayN + malDayN + taskN + noteN + malEntN + opaqueN)
        }
    }

    @Test
    fun emptyDocumentHasZeroLines() {
        val m = JournalParser.parse(doc(""))
        assertEquals(0, m.size)
    }
}
