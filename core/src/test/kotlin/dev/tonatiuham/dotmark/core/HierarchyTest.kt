package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.testsupport.Fixtures
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Test

class HierarchyTest {

    @Test
    fun childrenFixture() {
        val m = JournalParser.parse(fixtureDoc("children.md"))
        assertEquals(listOf(4, 5, 7, 9, 11), m.childrenOf(3))
        assertEquals(listOf(4, 5, 6, 7, 9, 11), m.descendantsOf(3))
        assertEquals(3, m.parentOf(4))
        assertEquals(5, m.parentOf(6))
        assertEquals(2, m.depthOf(6))
        assertEquals(0, m.depthOf(3))
        assertNull(m.parentOf(3))
        assertTrue(m.kindAt(10) is LineKind.MalformedEntry)
        assertNull(m.parentOf(10))
        for (i in 0 until m.size) assertFalse("10 is in the children of $i", 10 in m.childrenOf(i))
        assertEquals(12, m.parentOf(13))
        assertNull(m.parentOf(16))
        assertTrue(m.isFirstLevel(16))
        assertTrue(m.isFirstLevel(3))
        assertFalse(m.isFirstLevel(4))
        assertFalse(m.isFirstLevel(10))
        assertFalse(m.isFirstLevel(8))
    }

    @Test
    fun realFixtureParentsAreConsistent() {
        val bytes = Fixtures.private("bullet-journal.md")
        Assume.assumeTrue("real fixture absent (git-ignored)", bytes != null)
        val result = LosslessCodec.read(bytes!!)
        assertTrue("real fixture must read as Ok", result is ParseResult.Ok)
        val m = JournalParser.parse((result as ParseResult.Ok).document)
        fun name(i: Int) = m.kindAt(i)::class.simpleName
        for (i in 0 until m.size) {
            val k = m.kindAt(i)
            if (k !is LineKind.Entry) {
                assertNull("line $i (${name(i)}) is not an entry and has a parent", m.parentOf(i))
                continue
            }
            val p = m.parentOf(i) ?: continue
            assertTrue("parent $p of line $i must come before it", p < i)
            val pk = m.kindAt(p)
            assertTrue("parent $p of line $i is ${name(p)}, not an entry", pk is LineKind.Entry)
            assertTrue(
                "parent $p of line $i does not have a smaller level",
                (pk as LineKind.Entry).level < k.level,
            )
            for (j in p + 1 until i) {
                val between = m.kindAt(j)
                assertFalse(
                    "line $j (${name(j)}) between parent $p and child $i is a valid heading",
                    between is LineKind.YearHeading || between is LineKind.DayHeading,
                )
            }
        }
    }
}
