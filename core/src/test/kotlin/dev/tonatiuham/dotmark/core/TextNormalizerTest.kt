package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.writer.NormalizedText
import dev.tonatiuham.dotmark.core.writer.TextNormalizer
import org.junit.Assert.assertEquals
import org.junit.Test

/** The normalization shared by edit and (Phase 3) create: D-12, D-16, ADR-055, ADR-057, ADR-085. */
class TextNormalizerTest {

    private fun ok(tags: List<String>, text: String) = NormalizedText.Ok(tags, text)

    private fun rejected(reason: RejectReason) = NormalizedText.Rejected(reason)

    @Test
    fun everyLineBreakKindBecomesOneSpace() {
        assertEquals(ok(emptyList(), "uno dos tres cuatro"), TextNormalizer.normalize("uno\ndos\r\ntres\rcuatro", emptyList()))
        // CRLF is one break, not two.
        assertEquals(ok(emptyList(), "a b"), TextNormalizer.normalize("a\r\nb", emptyList()))
        assertEquals(ok(emptyList(), "a  b"), TextNormalizer.normalize("a\n\nb", emptyList()))
    }

    @Test
    fun resultNeverContainsALineBreak() {
        val result = TextNormalizer.normalize("\n\r\nx\r\ny\n", emptyList()) as NormalizedText.Ok
        assertEquals("x y", result.text)
        assertEquals(false, result.text.any { it == '\n' || it == '\r' })
    }

    @Test
    fun leadingTagPrefixesBecomeUppercaseTagsAndTextIsTrimmed() {
        assertEquals(ok(listOf("A", "B"), "hola"), TextNormalizer.normalize("  \$a:  \$b: hola  ", emptyList()))
        assertEquals(ok(listOf("A_1", "B2"), "x"), TextNormalizer.normalize("\$a_1: \$b2: x", emptyList()))
    }

    @Test
    fun fieldTagsComeFirstAndDuplicatesAreDroppedKeepingTheFirst() {
        assertEquals(ok(listOf("B", "A"), "x"), TextNormalizer.normalize("\$a: x", listOf("B")))
        assertEquals(ok(listOf("PSICO"), "x"), TextNormalizer.normalize("\$psico: x", listOf("PSICO")))
        assertEquals(ok(listOf("PSICO"), "x"), TextNormalizer.normalize("x", listOf("psico", "PSICO")))
        assertEquals(ok(listOf("A", "B"), "x"), TextNormalizer.normalize("\$B: \$a: x", listOf("a", "b")))
    }

    @Test
    fun onlyTheGrammarOfAdr085IsATagPrefix() {
        // Non-ASCII name, missing space after the colon, prefix not at the start: all stay in the text.
        assertEquals(ok(emptyList(), "\$CAFÉ: x"), TextNormalizer.normalize("\$CAFÉ: x", emptyList()))
        assertEquals(ok(emptyList(), "\$A:x"), TextNormalizer.normalize("\$A:x", emptyList()))
        assertEquals(ok(emptyList(), "pagar \$A: x"), TextNormalizer.normalize("pagar \$A: x", emptyList()))
        assertEquals(ok(emptyList(), "\$: x"), TextNormalizer.normalize("\$: x", emptyList()))
        // Text that merely starts with `$` stays as is.
        assertEquals(ok(emptyList(), "\$200 de luz"), TextNormalizer.normalize("\$200 de luz", emptyList()))
    }

    @Test
    fun emptyOrOnlyTagPrefixTextIsRejected() {
        val empty = rejected(RejectReason.EMPTY_TEXT)
        assertEquals(empty, TextNormalizer.normalize("", emptyList()))
        assertEquals(empty, TextNormalizer.normalize("  \n ", emptyList()))
        assertEquals(empty, TextNormalizer.normalize("\$A: ", emptyList()))
        assertEquals(empty, TextNormalizer.normalize("\$A:   \$B:  ", emptyList()))
        assertEquals(empty, TextNormalizer.normalize("", listOf("X")))
    }

    @Test
    fun invalidFieldTagIsRejectedBeforeTheText() {
        val invalid = rejected(RejectReason.INVALID_TAG)
        assertEquals(invalid, TextNormalizer.normalize("x", listOf("CAFÉ")))
        assertEquals(invalid, TextNormalizer.normalize("x", listOf("")))
        assertEquals(invalid, TextNormalizer.normalize("x", listOf("A B")))
        assertEquals(invalid, TextNormalizer.normalize("x", listOf("A:")))
        // An invalid tag wins over empty text.
        assertEquals(invalid, TextNormalizer.normalize("", listOf("A B")))
    }

    @Test
    fun uppercasingIsLocaleIndependent() {
        val previous = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("tr"))
            assertEquals(ok(listOf("INFO"), "x"), TextNormalizer.normalize("\$info: x", emptyList()))
            assertEquals(ok(listOf("INFO"), "x"), TextNormalizer.normalize("x", listOf("info")))
        } finally {
            java.util.Locale.setDefault(previous)
        }
    }
}
