package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.model.IndentUnit
import dev.tonatiuham.dotmark.core.testsupport.Fixtures
import dev.tonatiuham.dotmark.core.testsupport.bytes
import dev.tonatiuham.dotmark.core.testsupport.doc
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import org.junit.Assert.assertArrayEquals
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

    private fun parse(text: String) = JournalParser.parse(doc(text))

    @Test
    fun levelsAreComparedAsIntegers() {
        val m = parse("# 2026\n## 30.Nov.Lun\n- [ ] a\n\t\t- [ ] b\n\t- [ ] c\n- [ ] d\n")
        // lines: 0 year, 1 day, 2 a, 3 b, 4 c, 5 d
        assertEquals(2, m.parentOf(3))
        assertEquals(2, m.parentOf(4))
        assertNull(m.parentOf(5))
    }

    @Test
    fun mixedUnitsShareLevels() {
        val m = parse("# 2026\n## 30.Nov.Lun\n- [ ] a\n    - [ ] b\n\t\t- [ ] c\n")
        assertEquals(2, m.parentOf(3))
        assertEquals(3, m.parentOf(4))
    }

    @Test
    fun adjacencyAndSiblings() {
        val m = parse("# 2026\n## 30.Nov.Lun\n- [ ] a\n- [ ] b\n\t\t- [ ] c\n\t- [ ] d\n\t- [ ] e\n")
        assertNull(m.parentOf(3)) // same level as the previous entry: sibling
        assertEquals(3, m.parentOf(4)) // level 2 right after level 0
        assertEquals(3, m.parentOf(5)) // later level 1 becomes the child of level 0
        assertEquals(3, m.parentOf(6)) // sibling of the previous level-1 entry
        assertEquals(listOf(4, 5, 6), m.descendantsOf(3))
        assertEquals(listOf(4, 5, 6), m.childrenOf(3)) // the level-2 and the later level-1 entries are siblings
    }

    @Test
    fun firstEntryAndEmptyDocuments() {
        val m = parse("# 2026\n## 30.Nov.Lun\n\t- [ ] a\n")
        assertNull(m.parentOf(2))
        assertTrue(m.isFirstLevel(2))
        val headings = parse("# 2026\n## 30.Nov.Lun\n")
        for (i in 0 until headings.size) {
            assertNull(headings.parentOf(i))
            assertEquals(emptyList<Int>(), headings.childrenOf(i))
        }
        assertEquals(IndentUnit.TAB, headings.dominantIndentUnit)
        assertEquals(0, parse("").size)
        assertEquals(IndentUnit.TAB, parse("").dominantIndentUnit)
    }

    @Test
    fun headingsCutAndOpaqueLinesDoNot() {
        val m = parse("# 2026\n## 30.Nov.Lun\n- [ ] a\n## 29.Nov.Dom\n\t- [ ] b\n- [ ] c\n==X==\n\t- [ ] d\n## 99.Zzz.Foo\n\t- [ ] e\n")
        assertNull(m.parentOf(4)) // after a valid heading
        assertEquals(5, m.parentOf(7)) // opaque line does not cut
        assertEquals(5, m.parentOf(9)) // malformed day heading does not cut
    }

    @Test
    fun queriesNeverTouchTheDocument() {
        for (name in listOf("children.md", "spec-example.md", "tags.md", "indent-valid.md")) {
            val d = fixtureDoc(name)
            val before = d.bytes()
            val m = JournalParser.parse(d)
            for (i in 0 until m.size) {
                m.parentOf(i); m.childrenOf(i); m.descendantsOf(i); m.depthOf(i); m.isFirstLevel(i); m.effectiveTagsOf(i)
            }
            m.dominantIndentUnit
            assertArrayEquals(name, before, d.bytes())
        }
    }

    @Test
    fun dominantIndentUnit() {
        assertEquals(IndentUnit.TAB, JournalParser.parse(fixtureDoc("indent-valid.md")).dominantIndentUnit)
        assertEquals(IndentUnit.TAB, JournalParser.parse(fixtureDoc("children.md")).dominantIndentUnit)
        assertEquals(IndentUnit.TAB, JournalParser.parse(fixtureDoc("year-only.md")).dominantIndentUnit)
        val spaces = parse("# 2026\n## 30.Nov.Lun\n- [ ] a\n    - [ ] b\n        - [ ] c\n    - [ ] d\n\t- [ ] e\n")
        assertEquals(IndentUnit.FOUR_SPACES, spaces.dominantIndentUnit)
        assertEquals("    ", IndentUnit.FOUR_SPACES.prefix)
        assertEquals("\t", IndentUnit.TAB.prefix)
        // malformed entries do not vote: one valid tab line against one malformed-space line
        val ignoring = parse("# 2026\n## 30.Nov.Lun\n- [ ] a\n\t- [ ] b\n  - [ ] c\n   - [ ] d\n")
        assertEquals(IndentUnit.TAB, ignoring.dominantIndentUnit)
    }
}
