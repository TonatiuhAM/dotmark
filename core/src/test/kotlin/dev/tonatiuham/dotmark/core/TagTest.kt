package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.parse.EntryScanner
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.parse.TagScanner
import dev.tonatiuham.dotmark.core.testsupport.fixtureDoc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TagTest {

    private fun entry(line: String): LineKind.Entry {
        val kind = EntryScanner.scan(line)
        assertTrue("[$line] expected an entry", kind is LineKind.Entry)
        return kind as LineKind.Entry
    }

    private fun assertTags(line: String, tags: List<String>, text: String) {
        val e = entry(line)
        assertEquals("tags of [$line]", tags, e.tags)
        assertEquals("text of [$line]", text, e.text)
    }

    @Test
    fun tagsFixture() {
        val m = JournalParser.parse(fixtureDoc("tags.md"))
        fun e(i: Int) = m.kindAt(i) as LineKind.Entry
        assertEquals(listOf("PSICO"), e(3).tags)
        assertEquals("Tarea 1 de psico", e(3).text)
        assertEquals(listOf("CASA", "URGENTE"), e(4).tags)
        assertEquals("Pagar luz", e(4).text)
        assertTrue(m.kindAt(5) is LineKind.Note)
        assertEquals(listOf("NAVIDAD"), e(5).tags)
        assertEquals(emptyList<String>(), e(6).tags)
        assertEquals("\$PSICO:sin espacio", e(6).text)
        assertEquals(emptyList<String>(), e(7).tags)
        assertEquals("\$CAF\u00C9: no es tag", e(7).text)
        assertEquals(emptyList<String>(), e(8).tags)
        assertEquals("Pagar \$200", e(8).text)
        assertEquals(listOf("A_1", "B2"), e(9).tags)
        assertEquals("dos tags", e(9).text)
    }

    @Test
    fun emptyAndEdgeTags() {
        assertTags("- [ ] \$A: ", listOf("A"), "")
        assertTags("- [ ] \$: x", emptyList(), "\$: x")
        assertTags("- [ ] \$A:  \$B: x", listOf("A"), " \$B: x")
        assertTags("- \$a: \$A: x", listOf("A", "A"), "x")
        assertTags("- [ ] plain", emptyList(), "plain")
    }

    @Test
    fun namesAreAsciiAndUppercasedWithRootLocale() {
        assertTags("- [ ] \$i: x", listOf("I"), "x")
        assertTags("- [ ] \$\u00D1: x", emptyList(), "\$\u00D1: x")
        assertTags("- [ ] \$CAF\u00C9: x", emptyList(), "\$CAF\u00C9: x")
        val previous = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("tr"))
            assertEquals(listOf("I"), TagScanner.scan("\$i: x").first)
        } finally {
            java.util.Locale.setDefault(previous)
        }
    }

    @Test
    fun tagWithoutColonOrSpaceIsText() {
        assertEquals(Pair(emptyList<String>(), "\$A x"), TagScanner.scan("\$A x"))
        assertEquals(Pair(emptyList<String>(), "\$A:"), TagScanner.scan("\$A:"))
        assertEquals(Pair(emptyList<String>(), "\$A:\tx"), TagScanner.scan("\$A:\tx"))
        assertEquals(Pair(emptyList<String>(), ""), TagScanner.scan(""))
        assertEquals(Pair(emptyList<String>(), "\$"), TagScanner.scan("\$"))
    }

    @Test
    fun textKeepsTrailingWhitespaceUntrimmed() {
        assertTags("- [ ] \$A: texto \t", listOf("A"), "texto \t")
    }
}
