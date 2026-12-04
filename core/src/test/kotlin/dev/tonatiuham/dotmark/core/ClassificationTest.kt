package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.model.JournalModel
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
import dev.tonatiuham.dotmark.core.testsupport.bytes
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Test
import java.time.LocalDate

class ClassificationTest {

    private val nov30 = LocalDate.of(2026, 11, 30)

    private fun model(name: String): JournalModel = JournalParser.parse(fixtureDoc(name))

    private inline fun <reified T : LineKind> JournalModel.at(i: Int): T {
        val kind = kindAt(i)
        assertTrue("line $i expected ${T::class.simpleName} but was ${kind::class.simpleName}", kind is T)
        return kind as T
    }

    @Test
    fun specExample() {
        val m = model("spec-example.md")
        assertEquals(18, m.size)
        for (i in listOf(0, 1, 3, 9, 15)) assertEquals("line $i", OpaqueLine, m.kindAt(i))
        assertEquals(YearHeading(2026), m.kindAt(2))
        assertEquals(DayHeading(nov30), m.kindAt(4))

        val t5 = m.at<Task>(5)
        assertEquals(TaskState.PENDING, t5.state)
        assertEquals(0, t5.level)
        assertEquals(listOf("PSICO"), t5.tags)
        assertEquals("Tarea 1 de psico", t5.text)

        val t6 = m.at<Task>(6)
        assertEquals(TaskState.PENDING, t6.state)
        assertEquals(1, t6.level)
        assertEquals(TaskState.DONE, m.at<Task>(7).state)
        assertEquals(1, m.at<Task>(7).level)
        val t8 = m.at<Task>(8)
        assertEquals(TaskState.DONE, t8.state)
        assertEquals("Comprar pan", t8.text)

        m.at<Note>(10)
        assertEquals(1, m.at<Note>(11).level)
        assertEquals(listOf("NAVIDAD"), m.at<Note>(12).tags)

        val bad = m.at<MalformedEntry>(13)
        val inner = bad.inner as Task
        assertEquals(TaskState.PENDING, inner.state)
        assertEquals("Mal indentada", inner.text)

        val t14 = m.at<Task>(14)
        assertEquals(TaskState.CANCELLED, t14.state)
        assertEquals("/", t14.stateChar)

        m.at<MalformedDayHeading>(16)
        val t17 = m.at<Task>(17)
        assertEquals(TaskState.UNKNOWN, t17.state)
        assertEquals("?", t17.stateChar)

        // Only entries carry an original date; the opaque line 9 inside the range (==PSICOLOGA==) has none.
        for (i in listOf(5, 6, 7, 8, 10, 11, 12, 13, 14, 17)) assertEquals("line $i", nov30, m.dateOf(i))
        for (i in listOf(0, 1, 2, 3, 4, 9, 15, 16)) assertNull("line $i", m.dateOf(i))
    }

    @Test
    fun parsingNeverChangesTheDocument() {
        for (name in Fixtures.SYNTHETIC) {
            if (name == "non-utf8.md") continue
            val document = fixtureDoc(name)
            val before = document.bytes()
            JournalParser.parse(document)
            assertArrayEquals(name, before, document.bytes())
        }
    }

    @Test
    fun everySyntheticFixtureHasOneKindPerLine() {
        for (name in Fixtures.SYNTHETIC) {
            if (name == "non-utf8.md") continue
            val document = fixtureDoc(name)
            val m = JournalParser.parse(document)
            assertEquals(name, document.lines.size, m.size)
            val counts = (0 until m.size).groupingBy { m.kindAt(it)::class }.eachCount()
            assertEquals(name, m.size, counts.values.sum())
        }
    }

    @Test
    fun realFixtureEveryLineOneKind() {
        val bytes = Fixtures.private("bullet-journal.md")
        Assume.assumeTrue("real fixture absent (git-ignored)", bytes != null)
        val result = LosslessCodec.read(bytes!!)
        assertTrue("real fixture must read as Ok", result is ParseResult.Ok)
        val document = (result as ParseResult.Ok).document
        val model = JournalParser.parse(document)
        assertEquals("model size must equal the line count", document.lines.size, model.size)
        var firstYear = -1
        for (i in 0 until model.size) {
            if (model.kindAt(i) is YearHeading) {
                firstYear = i
                break
            }
        }
        val limit = if (firstYear < 0) model.size else firstYear
        for (i in 0 until limit) {
            // Index and kind only: the real fixture is private (ADR-079).
            assertEquals("line $i before the first year heading must be OpaqueLine, was ${model.kindAt(i)::class.simpleName}", OpaqueLine, model.kindAt(i))
        }
        assertArrayEquals("document bytes changed by parsing", bytes, document.bytes())
    }
}
