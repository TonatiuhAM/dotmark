package dev.tonatiuham.dotmark.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** ADR-160: the tag problems the composer and the edit sheet block before anything is written. */
class EntryInputTest {
    @Test
    fun aTagWithAnAccentedLetterIsInvalid() {
        assertEquals(EntryInputProblem.INVALID_TAG, entryInputProblem("llamar", listOf("año")))
    }

    @Test
    fun aTagWithASymbolOrADashIsInvalid() {
        assertEquals(EntryInputProblem.INVALID_TAG, entryInputProblem("llamar", listOf("ca-sa")))
        assertEquals(EntryInputProblem.INVALID_TAG, entryInputProblem("llamar", listOf("a\$b")))
    }

    @Test
    fun anEmptyTagIsInvalid() {
        assertEquals(EntryInputProblem.INVALID_TAG, entryInputProblem("llamar", listOf("")))
    }

    @Test
    fun validTagsLettersDigitsAndUnderscoreAreNotAProblem() {
        assertNull(entryInputProblem("llamar", listOf("casa", "PSICO_2", "x9")))
    }

    @Test
    fun aTextThatIsOnlyATagPrefixIsAProblem() {
        assertEquals(EntryInputProblem.ONLY_TAG_PREFIX, entryInputProblem("\$A: ", emptyList()))
        assertEquals(EntryInputProblem.ONLY_TAG_PREFIX, entryInputProblem("\$A: \$B: ", listOf("C")))
    }

    @Test
    fun aTagPrefixFollowedByTextIsNotAProblem() {
        assertNull(entryInputProblem("\$A: hola", emptyList()))
    }

    @Test
    fun aBlankTextIsNotATagProblemEvenWithATag() {
        assertNull(entryInputProblem("", listOf("casa")))
        assertNull(entryInputProblem("   ", listOf("año")))
    }

    @Test
    fun anInvalidTagIsReportedBeforeAPrefixOnlyText() {
        assertEquals(EntryInputProblem.INVALID_TAG, entryInputProblem("\$A: ", listOf("año")))
    }

    @Test
    fun isValidTagNameFollowsTheCoreRule() {
        assertTrue(isValidTagName("casa"))
        assertTrue(isValidTagName("A_1"))
        assertFalse(isValidTagName(""))
        assertFalse(isValidTagName("año"))
        assertFalse(isValidTagName("a b"))
    }
}
