package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.model.IndentUnit
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.bytes
import dev.tonatiuham.dotmark.core.testsupport.doc
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Effective tags are the union own + ancestors (ADR-085, D-19) and the dominant indent unit (D-18, ADR-082). */
class EffectiveTagTest {

    private fun model(name: String) = JournalParser.parse(fixtureDoc(name))

    @Test
    fun tagsFixtureUnionThroughAllAncestors() {
        val m = model("tags.md")
        assertEquals(listOf("A_1", "B2"), m.effectiveTagsOf(9))
        assertEquals(listOf("HIJA", "A_1", "B2"), m.effectiveTagsOf(10))
        assertEquals(listOf("NIETA", "HIJA", "A_1", "B2"), m.effectiveTagsOf(11))
    }

    @Test
    fun specExampleChildOfTaggedAndOfUntaggedParent() {
        val m = model("spec-example.md")
        assertEquals(listOf("PSICO"), m.effectiveTagsOf(5))
        assertEquals(listOf("PSICO"), m.effectiveTagsOf(6))
        assertEquals(emptyList<String>(), m.effectiveTagsOf(10))
        assertEquals(emptyList<String>(), m.effectiveTagsOf(11))
        assertEquals(listOf("NAVIDAD"), m.effectiveTagsOf(12))
    }

    @Test
    fun malformedEntryHasOnlyItsOwnTags() {
        val m = model("spec-example.md")
        assertTrue(m.kindAt(13) is LineKind.MalformedEntry)
        assertEquals(emptyList<String>(), m.effectiveTagsOf(13))
        val inline = JournalParser.parse(doc("# 2026\n## 30.Nov.Lun\n- [ ] \$P: padre\n - [ ] \$X: mala\n"))
        assertTrue(inline.kindAt(3) is LineKind.MalformedEntry)
        assertEquals(listOf("X"), inline.effectiveTagsOf(3))
    }

    @Test
    fun nonEntriesHaveNoEffectiveTags() {
        val m = model("spec-example.md")
        for (i in intArrayOf(0, 2, 4, 9)) assertEquals(emptyList<String>(), m.effectiveTagsOf(i))
    }

    @Test
    fun duplicateOfParentTagAppearsOnceKeepingFirst() {
        val m = JournalParser.parse(doc("# 2026\n## 30.Nov.Lun\n- [ ] \$PSICO: padre\n\t- [ ] \$PSICO: hija\n"))
        assertEquals(listOf("PSICO"), m.effectiveTagsOf(3))
        val m2 = JournalParser.parse(doc("# 2026\n## 30.Nov.Lun\n- [ ] \$A: \$B: p\n\t- [ ] \$C: \$A: h\n"))
        assertEquals(listOf("C", "A", "B"), m2.effectiveTagsOf(3))
    }

    @Test
    fun headingCutsInheritance() {
        val m = JournalParser.parse(doc("# 2026\n## 30.Nov.Lun\n- [ ] \$A: p\n## 29.Nov.Dom\n\t- [ ] h\n"))
        assertEquals(emptyList<String>(), m.effectiveTagsOf(4))
    }

    @Test
    fun dominantIndentUnitOnFixtures() {
        assertEquals(IndentUnit.TAB, model("indent-valid.md").dominantIndentUnit) // 2 tab vs 2 space lines: tie
        assertEquals(IndentUnit.TAB, model("children.md").dominantIndentUnit)
        assertEquals(IndentUnit.TAB, model("year-only.md").dominantIndentUnit)
    }

    @Test
    fun dominantIndentUnitInline() {
        val spaces = JournalParser.parse(
            doc("# 2026\n## 30.Nov.Lun\n- [ ] a\n    - [ ] b\n        - [ ] c\n    - [ ] d\n\t- [ ] e\n"),
        )
        assertEquals(IndentUnit.FOUR_SPACES, spaces.dominantIndentUnit)
        val none = JournalParser.parse(doc("# 2026\n## 30.Nov.Lun\n- [ ] a\n- [ ] b\n"))
        assertEquals(IndentUnit.TAB, none.dominantIndentUnit)
        val tabs = JournalParser.parse(doc("# 2026\n## 30.Nov.Lun\n- [ ] a\n\t- [ ] b\n    - [ ] c\n\t- d\n"))
        assertEquals(IndentUnit.TAB, tabs.dominantIndentUnit)
        assertEquals("\t", IndentUnit.TAB.prefix)
        assertEquals("    ", IndentUnit.FOUR_SPACES.prefix)
    }

    @Test
    fun malformedEntriesDoNotCountForTheDominantUnit() {
        // Three invalid space-indented lines (one space) do not outvote one valid tab-indented entry.
        val m = JournalParser.parse(doc("# 2026\n## 30.Nov.Lun\n- [ ] a\n\t- [ ] b\n - [ ] x\n - [ ] y\n - [ ] z\n"))
        assertEquals(IndentUnit.TAB, m.dominantIndentUnit)
    }

    @Test
    fun noQueryChangesTheDocumentBytes() {
        for (name in listOf("children.md", "tags.md", "spec-example.md", "indent-valid.md", "migration-chain.md")) {
            val d = fixtureDoc(name)
            val before = d.bytes()
            val m = JournalParser.parse(d)
            for (i in 0 until m.size) {
                m.parentOf(i)
                m.childrenOf(i)
                m.descendantsOf(i)
                m.depthOf(i)
                m.isFirstLevel(i)
                m.effectiveTagsOf(i)
            }
            m.dominantIndentUnit
            assertArrayEquals("bytes changed for $name", before, d.bytes())
            assertArrayEquals("bytes changed for $name", before, m.document.bytes())
        }
    }
}
