package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.testsupport.Fixtures
import dev.tonatiuham.dotmark.core.testsupport.doc
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Test

/** Parent links, children and descendants (spec 03 section 3.5, D-07 to D-10, ADR-036, ADR-037). */
class HierarchyTest {

    private fun model(name: String) = JournalParser.parse(fixtureDoc(name))

    @Test
    fun childrenFixture() {
        val m = model("children.md")
        assertEquals(listOf(4, 5, 7, 9, 11), m.childrenOf(3))
        assertEquals(listOf(4, 5, 6, 7, 9, 11), m.descendantsOf(3))
        assertEquals(3, m.parentOf(4))
        assertEquals(5, m.parentOf(6))
        assertEquals(2, m.depthOf(6))
        assertEquals(1, m.depthOf(4))
        assertEquals(0, m.depthOf(3))
        // MalformedEntry (D-10): neither parent nor child.
        assertTrue(m.kindAt(10) is LineKind.MalformedEntry)
        assertNull(m.parentOf(10))
        for (i in 0 until m.size) {
            assertFalse("malformed line in children of $i", 10 in m.childrenOf(i))
            assertFalse("malformed line in descendants of $i", 10 in m.descendantsOf(i))
        }
        // Entry after the malformed line attaches to the entry before it (D-10).
        assertEquals(3, m.parentOf(11))
        assertEquals(3, m.parentOf(9))
        // Second parent.
        assertEquals(12, m.parentOf(13))
        assertEquals(listOf(13), m.childrenOf(12))
        // Heading cuts the hierarchy (D-08): the indented entry after `## 30.Nov.Lun` has no parent.
        assertTrue(m.kindAt(15) is LineKind.DayHeading)
        assertNull(m.parentOf(16))
        assertTrue(m.isFirstLevel(16))
        assertTrue(m.isFirstLevel(3))
        assertFalse(m.isFirstLevel(4))
        // Non-entries are never first-level and have no parent.
        assertFalse(m.isFirstLevel(0))
        assertNull(m.parentOf(8))
        assertNull(m.parentOf(0))
    }

    private val head = "# 2026\n## 30.Nov.Lun\n"

    @Test
    fun skippedLevelThenShallowerBecomesChildOfLevelZero() {
        // 2 a, 3 b (level 2), 4 c (level 1), 5 d (level 0)
        val m = JournalParser.parse(doc(head + "- [ ] a\n\t\t- [ ] b\n\t- [ ] c\n- [ ] d\n"))
        assertEquals(2, m.parentOf(3))
        assertEquals(2, m.parentOf(4))
        assertNull(m.parentOf(5))
        assertEquals(listOf(3, 4), m.childrenOf(2))
    }

    @Test
    fun mixedTabAndSpaceUnitsCompareAsIntegerLevels() {
        val m = JournalParser.parse(doc(head + "- [ ] a\n    - [ ] b\n\t\t- [ ] c\n"))
        assertEquals(2, m.parentOf(3))
        assertEquals(3, m.parentOf(4))
        assertEquals(2, m.depthOf(4))
    }

    @Test
    fun sameLevelIsSiblingNotChild() {
        val m = JournalParser.parse(doc(head + "- [ ] a\n- [ ] b\n\t- [ ] c\n\t- [ ] d\n"))
        assertNull(m.parentOf(3))
        assertEquals(3, m.parentOf(4))
        assertEquals(3, m.parentOf(5))
        assertEquals(listOf(4, 5), m.childrenOf(3))
        assertEquals(emptyList<Int>(), m.childrenOf(2))
    }

    @Test
    fun anyDepthIsRead() {
        val m = JournalParser.parse(doc(head + "- [ ] a\n\t- [ ] b\n\t\t- [ ] c\n\t\t\t- [ ] d\n\t\t\t\t- e\n"))
        assertEquals(4, m.depthOf(6))
        assertEquals(listOf(3, 4, 5, 6), m.descendantsOf(2))
        assertEquals(listOf(6), m.descendantsOf(5))
    }

    @Test
    fun firstEntryAndEntryAfterHeadingHaveNoParent() {
        val m = JournalParser.parse(doc(head + "\t- [ ] a\n- [ ] b\n## 29.Nov.Dom\n\t- [ ] c\n"))
        assertNull(m.parentOf(2))
        assertTrue(m.isFirstLevel(2))
        assertNull(m.parentOf(3))
        assertNull(m.parentOf(5))
        assertTrue(m.isFirstLevel(5))
    }

    @Test
    fun headingOnlyDocumentsHaveNoLinks() {
        for (m in listOf(model("year-only.md"), model("empty.md"), JournalParser.parse(doc(head)))) {
            for (i in 0 until m.size) {
                assertNull(m.parentOf(i))
                assertEquals(emptyList<Int>(), m.childrenOf(i))
                assertEquals(0, m.depthOf(i))
                assertFalse(m.isFirstLevel(i))
            }
        }
    }

    @Test
    fun malformedDayHeadingAndYearHeadingBehaviour() {
        // A malformed day heading does not cut (D-08); a valid year heading does.
        val m = JournalParser.parse(doc("# 2026\n## 30.Nov.Lun\n- [ ] a\n## 99.Zzz.Lun\n\t- [ ] b\n# 2027\n\t- [ ] c\n"))
        assertTrue(m.kindAt(3) is LineKind.MalformedDayHeading)
        assertEquals(2, m.parentOf(4))
        assertNull(m.parentOf(6))
    }

    @Test
    fun opaqueLinesDoNotCutButMalformedEntryIsSkipped() {
        val m = JournalParser.parse(doc(head + "- [ ] a\nprosa\n\n\t- [ ] b\n  - [ ] x\n\t- [ ] c\n"))
        assertEquals(2, m.parentOf(5))
        assertTrue(m.kindAt(6) is LineKind.MalformedEntry)
        assertEquals(2, m.parentOf(7))
        assertEquals(listOf(5, 7), m.childrenOf(2))
    }

    @Test
    fun childrenAndDescendantsAreAscendingOnEveryFixture() {
        for (name in listOf("children.md", "tags.md", "spec-example.md", "indent-valid.md", "tabs.md", "migration-chain.md")) {
            val m = model(name)
            for (i in 0 until m.size) {
                assertEquals(m.childrenOf(i).sorted(), m.childrenOf(i))
                assertEquals(m.descendantsOf(i).sorted(), m.descendantsOf(i))
                assertEquals(m.descendantsOf(i).distinct(), m.descendantsOf(i))
            }
        }
    }

    @Test
    fun realFixtureParentsAreConsistent() {
        val bytes = Fixtures.private("bullet-journal.md")
        Assume.assumeTrue("real fixture absent (git-ignored)", bytes != null)
        val result = LosslessCodec.read(bytes!!)
        assertTrue("real fixture did not read as Ok", result is ParseResult.Ok)
        val m = JournalParser.parse((result as ParseResult.Ok).document)

        for (i in 0 until m.size) {
            val kind = m.kindAt(i)
            val p = m.parentOf(i)
            if (kind !is LineKind.Entry) {
                assertNull("non-entry line $i (${kind::class.simpleName}) has a parent", p)
                continue
            }
            if (p == null) continue
            assertTrue("parent $p of $i is not before it", p < i)
            val pk = m.kindAt(p)
            assertTrue("parent $p of $i is ${pk::class.simpleName}, not an Entry", pk is LineKind.Entry)
            assertTrue(
                "parent $p of $i does not have a smaller level",
                (pk as LineKind.Entry).level < kind.level,
            )
            for (j in p + 1 until i) {
                val jk = m.kindAt(j)
                assertFalse(
                    "heading ${jk::class.simpleName} at $j lies between parent $p and child $i",
                    jk is LineKind.YearHeading || jk is LineKind.DayHeading,
                )
            }
        }
    }
}
