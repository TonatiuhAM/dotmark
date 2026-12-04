package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.parse.TagScanner
import dev.tonatiuham.dotmark.core.testsupport.doc
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Own tags only (spec 03 section 3.7); effective tags with inheritance are plan 02-05. */
class TagTest {

    private fun entry(m: JournalModel, i: Int): LineKind.Entry {
        val k = m.kindAt(i)
        assertTrue("line $i is ${k::class.simpleName}, expected Entry", k is LineKind.Entry)
        return k as LineKind.Entry
    }

    private fun entryOf(line: String): LineKind.Entry {
        val m = JournalParser.parse(doc("# 2026\n\n## 30.Nov.Lun\n$line\n"))
        return entry(m, 3)
    }

    @Test
    fun tagsFixture() {
        val m = JournalParser.parse(fixtureDoc("tags.md"))
        val expected = listOf(
            3 to (listOf("PSICO") to "Tarea 1 de psico"),
            4 to (listOf("CASA", "URGENTE") to "Pagar luz"),
            5 to (listOf("NAVIDAD") to "nota con tag en minusculas"),
            6 to (emptyList<String>() to "\$PSICO:sin espacio"),
            7 to (emptyList<String>() to "\$CAFÉ: no es tag"),
            8 to (emptyList<String>() to "Pagar \$200"),
            9 to (listOf("A_1", "B2") to "dos tags"),
        )
        for ((i, e) in expected) {
            val en = entry(m, i)
            assertEquals("tags at line $i", e.first, en.tags)
            assertEquals("text at line $i", e.second, en.text)
        }
        assertTrue(m.kindAt(5) is LineKind.Note)
    }

    @Test
    fun inlineEdges() {
        assertEquals(listOf("A") to "", entryOf("- [ ] \$A: ").let { it.tags to it.text })
        assertEquals(emptyList<String>() to "\$: x", entryOf("- [ ] \$: x").let { it.tags to it.text })
        assertEquals(listOf("I") to "x", entryOf("- [ ] \$i: x").let { it.tags to it.text })
        assertEquals(emptyList<String>() to "\$Ñ: x", entryOf("- [ ] \$Ñ: x").let { it.tags to it.text })
        assertEquals(listOf("A") to " \$B: x", entryOf("- [ ] \$A:  \$B: x").let { it.tags to it.text })
        assertEquals(listOf("A", "A") to "x", entryOf("- \$a: \$A: x").let { it.tags to it.text })
    }

    @Test
    fun scannerKeepsRemainderUnmodified() {
        assertEquals(listOf("A") to "texto  con espacios  ", TagScanner.scan("\$A: texto  con espacios  "))
        assertEquals(emptyList<String>() to "  \$A: x", TagScanner.scan("  \$A: x"))
        assertEquals(emptyList<String>() to "", TagScanner.scan(""))
        assertEquals(emptyList<String>() to "\$", TagScanner.scan("\$"))
        assertEquals(emptyList<String>() to "\$A", TagScanner.scan("\$A"))
        assertEquals(emptyList<String>() to "\$A:", TagScanner.scan("\$A:"))
        assertEquals(listOf("A") to "", TagScanner.scan("\$A: "))
        // A mid-text tag is text.
        assertEquals(emptyList<String>() to "x \$A: y", TagScanner.scan("x \$A: y"))
    }

    @Test
    fun longAdversarialPrefixesStayLinear() {
        val longName = "\$" + "A".repeat(200_000) + "x"
        assertEquals(emptyList<String>() to longName, TagScanner.scan(longName))
        val many = "\$A: ".repeat(50_000) + "fin"
        val (tags, rest) = TagScanner.scan(many)
        assertEquals(50_000, tags.size)
        assertEquals("fin", rest)
    }
}
