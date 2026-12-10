package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.RawLine
import dev.tonatiuham.dotmark.domain.projection.lineAfter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Which line of the file a write left where the edited one was (spec 18 §3.3): never one of another entry. */
class LineAfterTest {
    private fun doc(lines: String) = Document(bom = false, lines = lines.map { RawLine(it.toString(), "\n") })

    /** Where each line of [before] is in [after]; a dash is none. */
    private fun after(before: String, after: String): String =
        before.indices.joinToString("") { line -> lineAfter(doc(before), doc(after), line)?.toString() ?: "-" }

    @Test
    fun nothingChanged() = assertEquals("012", after("abc", "abc"))

    @Test
    fun oneLineChangedInItsPlace() {
        assertEquals("012", after("abc", "axc"))
        assertEquals("the first", "012", after("abc", "xbc"))
        assertEquals("the last", "012", after("abc", "abx"))
    }

    @Test
    fun oneOfSeveralEqualLinesChanged() = assertEquals("0123", after("aaab", "axab"))

    @Test
    fun aDeletedLineIsNowhere() {
        assertEquals("0-1", after("abc", "ac"))
        assertEquals("with its children", "0--1", after("abcd", "ad"))
        assertEquals("the last", "01-", after("abc", "ab"))
    }

    @Test
    fun aLineDeletedAmongEqualOnesMightBeAnyOfThem() {
        assertEquals("0---3", after("baaac", "baac"))
        assertEquals("only the equal ones next to it", "0--23", after("baacd", "bacd"))
    }

    @Test
    fun linesAddedPushTheOnesBelow() {
        assertEquals("013", after("abc", "abxc"))
        assertEquals("234", after("abc", "xyabc"))
    }

    @Test
    fun aChangeOfSeveralLinesTellsOfNoneOfThem() {
        assertEquals("0--3", after("abcd", "axyd"))
        assertEquals("0--2", after("abcd", "axd"))
    }

    @Test
    fun aLineThatIsNotThere() {
        assertNull(lineAfter(doc("ab"), doc("ab"), 2))
        assertNull(lineAfter(doc("ab"), doc("ab"), -1))
        assertEquals("--", after("ab", ""))
    }
}
