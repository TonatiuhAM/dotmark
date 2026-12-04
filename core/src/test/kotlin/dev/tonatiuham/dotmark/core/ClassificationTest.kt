package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.LineKind.DayHeading
import dev.tonatiuham.dotmark.core.model.LineKind.MalformedDayHeading
import dev.tonatiuham.dotmark.core.model.LineKind.MalformedEntry
import dev.tonatiuham.dotmark.core.model.LineKind.Note
import dev.tonatiuham.dotmark.core.model.LineKind.OpaqueLine
import dev.tonatiuham.dotmark.core.model.LineKind.Task
import dev.tonatiuham.dotmark.core.model.LineKind.YearHeading
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.testsupport.Fixtures
import dev.tonatiuham.dotmark.core.testsupport.doc
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Test
import java.time.LocalDate

class ClassificationTest {

    private fun kinds(name: String) = JournalParser.parse(fixtureDoc(name))

    private fun task(model: dev.tonatiuham.dotmark.core.model.JournalModel, i: Int): Task {
        val k = model.kindAt(i)
        assertTrue("line $i is ${k::class.simpleName}, expected Task", k is Task)
        return k as Task
    }

    private fun note(model: dev.tonatiuham.dotmark.core.model.JournalModel, i: Int): Note {
        val k = model.kindAt(i)
        assertTrue("line $i is ${k::class.simpleName}, expected Note", k is Note)
        return k as Note
    }

    @Test
    fun specExample() {
        val m = kinds("spec-example.md")
        assertEquals(18, m.size)
        for (i in listOf(0, 1, 3, 9, 15)) assertEquals("line $i", OpaqueLine, m.kindAt(i))
        assertEquals(YearHeading(2026), m.kindAt(2))
        assertEquals(DayHeading(LocalDate.of(2026, 11, 30)), m.kindAt(4))

        val t5 = task(m, 5)
        assertEquals(TaskState.PENDING, t5.state)
        assertEquals(0, t5.level)
        assertEquals(listOf("PSICO"), t5.tags)
        assertEquals("Tarea 1 de psico", t5.text)
        assertEquals(" ", t5.stateChar)
        assertEquals(3, t5.stateOffset)

        val t6 = task(m, 6)
        assertEquals(TaskState.PENDING, t6.state)
        assertEquals(1, t6.level)
        assertEquals("\t", t6.indent)
        assertEquals(4, t6.stateOffset)

        val t7 = task(m, 7)
        assertEquals(TaskState.DONE, t7.state)
        assertEquals(1, t7.level)

        val t8 = task(m, 8)
        assertEquals(TaskState.DONE, t8.state)
        assertEquals("Comprar pan", t8.text)

        assertEquals(0, note(m, 10).level)
        assertEquals(1, note(m, 11).level)
        assertEquals(listOf("NAVIDAD"), note(m, 12).tags)

        val mal = m.kindAt(13)
        assertTrue("line 13 is ${mal::class.simpleName}", mal is MalformedEntry)
        val inner = (mal as MalformedEntry).inner
        assertTrue(inner is Task)
        assertEquals(TaskState.PENDING, (inner as Task).state)
        assertEquals("Mal indentada", inner.text)
        assertEquals(" ", mal.indent)

        val t14 = task(m, 14)
        assertEquals(TaskState.CANCELLED, t14.state)
        assertEquals("/", t14.stateChar)

        assertTrue(m.kindAt(16) is MalformedDayHeading)

        val t17 = task(m, 17)
        assertEquals(TaskState.UNKNOWN, t17.state)
        assertEquals("?", t17.stateChar)

        val nov30 = LocalDate.of(2026, 11, 30)
        // Only entries carry a date; line 9 (==PSICOLOGA==) is opaque.
        for (i in (5..14) - 9) assertEquals("dateOf $i", nov30, m.dateOf(i))
        assertEquals(nov30, m.dateOf(17))
        for (i in listOf(0, 1, 2, 3, 4, 9, 15, 16)) assertNull("dateOf $i", m.dateOf(i))
        assertNull(m.yearOf(0))
        assertEquals(2026, m.yearOf(2))
        assertEquals(2026, m.yearOf(17))
    }

    @Test
    fun realFixtureEveryLineOneKind() {
        val bytes = Fixtures.private("bullet-journal.md")
        Assume.assumeTrue("real fixture absent (git-ignored)", bytes != null)
        val result = LosslessCodec.read(bytes!!)
        assertTrue("real fixture did not read as Ok", result is ParseResult.Ok)
        val document = (result as ParseResult.Ok).document
        val model = JournalParser.parse(document)

        assertEquals("model size differs from line count", document.lines.size, model.size)
        var firstYear = -1
        for (i in 0 until model.size) {
            if (model.kindAt(i) is YearHeading) {
                firstYear = i
                break
            }
        }
        val limit = if (firstYear < 0) model.size else firstYear
        for (i in 0 until limit) {
            val k = model.kindAt(i)
            // Index and kind only: never the line text of the private fixture.
            assertTrue("line $i before the first year is ${k::class.simpleName}, expected OpaqueLine", k === OpaqueLine)
        }
        val out = LosslessCodec.write(document)
        assertTrue("bytes changed after parsing", bytes.contentEquals(out))
    }

    @Test
    fun precedencePutsHeadingsBeforeOpaqueAndEntriesBeforeNotes() {
        val m = JournalParser.parse(doc("# 2026\n## 30.Nov.Lun\n- [x] a\n - [ ] a\n\t\n"))
        assertEquals(YearHeading(2026), m.kindAt(0))
        assertEquals(DayHeading(LocalDate.of(2026, 11, 30)), m.kindAt(1))
        assertTrue(m.kindAt(2) is Task)
        assertTrue(m.kindAt(3) is MalformedEntry)
        assertEquals(OpaqueLine, m.kindAt(4))
        assertEquals(5, m.size)
    }

    @Test
    fun modelLineIndexMatchesDocumentLineIndex() {
        val d = fixtureDoc("migration-chain.md")
        val m = JournalParser.parse(d)
        assertEquals(d.lines.size, m.size)
        for (i in 0 until m.size) {
            val text = d.lines[i].text
            val k = m.kindAt(i)
            if (k is YearHeading) assertEquals("line $i", "# ${k.year}", text)
        }
    }

    @Test
    fun parsingDoesNotChangeTheDocument() {
        val d = doc("# 2026\n\n## 30.Nov.Lun\n- [ ] a\r\n - [x] b")
        val before = LosslessCodec.write(d)
        JournalParser.parse(d)
        assertTrue(before.contentEquals(LosslessCodec.write(d)))
    }
}
