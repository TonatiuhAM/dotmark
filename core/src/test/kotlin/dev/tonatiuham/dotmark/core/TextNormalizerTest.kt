package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.writer.NormalizedText
import dev.tonatiuham.dotmark.core.writer.TextNormalizer
import org.junit.Assert.assertEquals
import org.junit.Test

class TextNormalizerTest {

    private fun ok(tags: List<String>, text: String) = NormalizedText.Ok(tags, text)

    private fun rejected(reason: RejectReason) = NormalizedText.Rejected(reason)

    @Test
    fun lineBreaksBecomeOneSpaceEach() {
        assertEquals(ok(emptyList(), "uno dos tres cuatro"), TextNormalizer.normalize("uno\ndos\r\ntres\rcuatro", emptyList()))
    }

    @Test
    fun surroundingWhitespaceIsTrimmedAndInnerKept() {
        assertEquals(ok(emptyList(), "a  b"), TextNormalizer.normalize("  a  b \t", emptyList()))
        // a leading and a trailing break become spaces and are trimmed
        assertEquals(ok(emptyList(), "a b"), TextNormalizer.normalize("\na\nb\n", emptyList()))
    }

    @Test
    fun leadingTagPrefixesBecomeUppercaseTags() {
        assertEquals(ok(listOf("A", "B"), "hola"), TextNormalizer.normalize("  \$a:  \$b: hola  ", emptyList()))
    }

    @Test
    fun fieldTagsComeFirstAndDuplicatesAreDropped() {
        assertEquals(ok(listOf("B", "A"), "x"), TextNormalizer.normalize("\$a: x", listOf("B")))
        assertEquals(ok(listOf("PSICO"), "x"), TextNormalizer.normalize("\$psico: x", listOf("PSICO")))
        assertEquals(ok(listOf("A", "B"), "x"), TextNormalizer.normalize("\$a: \$B: \$b: x", listOf("a")))
    }

    @Test
    fun nonTagPrefixesStayInText() {
        assertEquals(ok(emptyList(), "\$CAFÉ: x"), TextNormalizer.normalize("\$CAFÉ: x", emptyList()))
        assertEquals(ok(emptyList(), "\$A:x"), TextNormalizer.normalize("\$A:x", emptyList()))
        assertEquals(ok(emptyList(), "Pagar \$200"), TextNormalizer.normalize("Pagar \$200", emptyList()))
    }

    @Test
    fun emptyOrOnlyTagPrefixesIsRejected() {
        assertEquals(rejected(RejectReason.EMPTY_TEXT), TextNormalizer.normalize("", emptyList()))
        assertEquals(rejected(RejectReason.EMPTY_TEXT), TextNormalizer.normalize("  \n ", emptyList()))
        assertEquals(rejected(RejectReason.EMPTY_TEXT), TextNormalizer.normalize("\$A: ", emptyList()))
        assertEquals(rejected(RejectReason.EMPTY_TEXT), TextNormalizer.normalize("\$A: \$B:", emptyList()))
    }

    @Test
    fun invalidFieldTagIsRejected() {
        assertEquals(rejected(RejectReason.INVALID_TAG), TextNormalizer.normalize("x", listOf("CAFÉ")))
        assertEquals(rejected(RejectReason.INVALID_TAG), TextNormalizer.normalize("x", listOf("")))
        assertEquals(rejected(RejectReason.INVALID_TAG), TextNormalizer.normalize("x", listOf("A B")))
        assertEquals(rejected(RejectReason.INVALID_TAG), TextNormalizer.normalize("", listOf("A B")))
    }
}
