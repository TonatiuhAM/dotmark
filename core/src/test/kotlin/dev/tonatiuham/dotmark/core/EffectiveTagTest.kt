package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.testsupport.doc
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import org.junit.Assert.assertEquals
import org.junit.Test

class EffectiveTagTest {

    @Test
    fun tagsFixtureInheritsTransitively() {
        val m = JournalParser.parse(fixtureDoc("tags.md"))
        assertEquals(listOf("A_1", "B2"), m.effectiveTagsOf(9))
        assertEquals(listOf("HIJA", "A_1", "B2"), m.effectiveTagsOf(10))
        assertEquals(listOf("NIETA", "HIJA", "A_1", "B2"), m.effectiveTagsOf(11))
    }

    @Test
    fun specExample() {
        val m = JournalParser.parse(fixtureDoc("spec-example.md"))
        assertEquals(listOf("PSICO"), m.effectiveTagsOf(6))
        assertEquals(listOf("PSICO"), m.effectiveTagsOf(5))
        assertEquals(emptyList<String>(), m.effectiveTagsOf(11)) // note child of an untagged note
        assertEquals(emptyList<String>(), m.effectiveTagsOf(13)) // MalformedEntry: own tags only
        assertEquals(emptyList<String>(), m.effectiveTagsOf(0)) // not an entry
        assertEquals(emptyList<String>(), m.effectiveTagsOf(9))
    }

    @Test
    fun duplicatesAreDroppedKeepingTheFirst() {
        val m = JournalParser.parse(doc("# 2026\n## 30.Nov.Lun\n- [ ] \$PSICO: p\n\t- [ ] \$PSICO: x\n\t\t- [ ] \$A: \$PSICO: \$a: y\n"))
        assertEquals(listOf("PSICO"), m.effectiveTagsOf(3))
        assertEquals(listOf("A", "PSICO"), m.effectiveTagsOf(4))
    }

    @Test
    fun malformedEntryUsesItsInnerOwnTagsOnly() {
        val m = JournalParser.parse(doc("# 2026\n## 30.Nov.Lun\n- [ ] \$PADRE: p\n  - [ ] \$HIJA: x\n"))
        assertEquals(listOf("HIJA"), m.effectiveTagsOf(3))
    }

    @Test
    fun inheritanceStopsAtHeadings() {
        val m = JournalParser.parse(doc("# 2026\n## 30.Nov.Lun\n- [ ] \$PADRE: p\n## 29.Nov.Dom\n\t- [ ] x\n"))
        assertEquals(emptyList<String>(), m.effectiveTagsOf(4))
    }
}
