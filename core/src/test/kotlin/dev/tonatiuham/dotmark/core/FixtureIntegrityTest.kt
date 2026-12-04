package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.testsupport.Fixtures
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checks the defining bytes of the fixtures on raw bytes, never on decoded or trimmed text. */
class FixtureIntegrityTest {
    private val lf = '\n'.code.toByte()
    private val cr = '\r'.code.toByte()

    private fun bytes(name: String) = Fixtures.synthetic(name)

    private fun strictDecodes(b: ByteArray): Boolean = try {
        Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(b))
        true
    } catch (e: CharacterCodingException) {
        false
    }

    private fun startsWithBom(b: ByteArray) =
        b.size >= 3 && b[0] == 0xEF.toByte() && b[1] == 0xBB.toByte() && b[2] == 0xBF.toByte()

    private fun hasCrlf(b: ByteArray) = (0 until b.size - 1).any { b[it] == cr && b[it + 1] == lf }

    private fun hasBareLf(b: ByteArray) = b.indices.any { b[it] == lf && (it == 0 || b[it - 1] != cr) }

    private fun hasCrNotBeforeLf(b: ByteArray) =
        b.indices.any { b[it] == cr && (it + 1 >= b.size || b[it + 1] != lf) }

    @Test
    fun syntheticListIsSorted() {
        assertEquals(Fixtures.SYNTHETIC.sorted(), Fixtures.SYNTHETIC)
        assertEquals(Fixtures.SYNTHETIC.size, Fixtures.SYNTHETIC.toSet().size)
    }

    @Test
    fun directoryMatchesList() {
        val dir = File("src/test/resources/fixtures")
        assertTrue("fixtures directory not found from ${dir.absoluteFile.parent}", dir.isDirectory)
        val onDisk = dir.listFiles()!!.filter { it.isFile }.map { it.name }.sorted()
        val missingFromList = onDisk - Fixtures.SYNTHETIC.toSet()
        val missingOnDisk = Fixtures.SYNTHETIC - onDisk.toSet()
        assertTrue("on disk but not in Fixtures.SYNTHETIC: $missingFromList", missingFromList.isEmpty())
        assertTrue("in Fixtures.SYNTHETIC but not on disk: $missingOnDisk", missingOnDisk.isEmpty())
    }

    @Test
    fun emptyAndBomOnly() {
        assertEquals(0, bytes("empty.md").size)
        assertTrue(bytes("bom-only.md").contentEquals(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())))
        assertTrue(startsWithBom(bytes("bom.md")))
    }

    @Test
    fun crlfFixtureHasOnlyCrlf() {
        val b = bytes("crlf.md")
        assertTrue(hasCrlf(b))
        assertFalse("crlf.md has a bare LF", hasBareLf(b))
    }

    @Test
    fun mixedEolFixtureMixesSeparators() {
        val b = bytes("mixed-eol.md")
        assertTrue("no bare LF", hasBareLf(b))
        assertTrue("no CRLF", hasCrlf(b))
        assertTrue("no CR outside CRLF", hasCrNotBeforeLf(b))
        assertTrue("must not end in LF", b.last() != lf)
    }

    @Test
    fun noFinalNewlineFixtureHasNoFinalLf() {
        val b = bytes("no-final-newline.md")
        assertTrue(b.isNotEmpty() && b.last() != lf)
    }

    @Test
    fun nonUtf8FailsStrictDecode() {
        assertFalse(strictDecodes(bytes(Fixtures.NON_UTF8)))
    }

    @Test
    fun tabsAndTrailingSpaces() {
        assertTrue(bytes("tabs.md").contains(0x09.toByte()))
        val b = bytes("trailing-spaces.md")
        assertTrue((0 until b.size - 1).any { b[it] == 0x20.toByte() && b[it + 1] == lf })
    }

    @Test
    fun otherFixturesAreCleanUtf8WithLfAndFinalNewline() {
        val special = setOf(
            "empty.md", "bom-only.md", "bom.md", "crlf.md", "mixed-eol.md", "no-final-newline.md",
            Fixtures.NON_UTF8,
        )
        for (name in Fixtures.SYNTHETIC - special) {
            val b = bytes(name)
            assertTrue("$name does not decode strictly", strictDecodes(b))
            assertFalse("$name has a BOM", startsWithBom(b))
            assertFalse("$name contains CR", b.contains(cr))
            assertTrue("$name does not end in LF", b.isNotEmpty() && b.last() == lf)
        }
    }
}
