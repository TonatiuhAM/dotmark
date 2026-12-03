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
    private val cr: Byte = 0x0D
    private val lf: Byte = 0x0A

    private fun bytes(name: String) = Fixtures.synthetic(name)

    private fun strictlyDecodes(b: ByteArray): Boolean = try {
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

    private fun contains(b: ByteArray, needle: ByteArray): Boolean {
        for (i in 0..b.size - needle.size) {
            var ok = true
            for (j in needle.indices) if (b[i + j] != needle[j]) { ok = false; break }
            if (ok) return true
        }
        return false
    }

    @Test
    fun directoryMatchesList() {
        val onDisk = File("src/test/resources/fixtures").listFiles()!!
            .filter { it.isFile }
            .map { it.name }
            .toSortedSet()
        assertEquals("fixtures on disk vs Fixtures.SYNTHETIC", onDisk.toList(), Fixtures.SYNTHETIC.toSortedSet().toList())
        assertEquals("Fixtures.SYNTHETIC must be sorted and without duplicates", Fixtures.SYNTHETIC.sorted(), Fixtures.SYNTHETIC)
        assertEquals(Fixtures.SYNTHETIC.size, Fixtures.SYNTHETIC.toSet().size)
    }

    @Test
    fun emptyAndBomOnly() {
        assertEquals(0, bytes("empty.md").size)
        assertTrue(bytes("bom-only.md").contentEquals(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())))
    }

    @Test
    fun bomFixtureStartsWithBom() {
        assertTrue(startsWithBom(bytes("bom.md")))
    }

    @Test
    fun crlfFixtureHasOnlyCrlf() {
        val b = bytes("crlf.md")
        assertTrue(contains(b, byteArrayOf(cr, lf)))
        for (i in b.indices) if (b[i] == lf) assertTrue("bare LF at $i", i > 0 && b[i - 1] == cr)
    }

    @Test
    fun mixedEolFixture() {
        val b = bytes("mixed-eol.md")
        var bareLf = false
        var crlf = false
        var bareCr = false
        for (i in b.indices) {
            if (b[i] == lf) {
                if (i > 0 && b[i - 1] == cr) crlf = true else bareLf = true
            }
            if (b[i] == cr && (i + 1 >= b.size || b[i + 1] != lf)) bareCr = true
        }
        assertTrue("bare LF", bareLf)
        assertTrue("CRLF", crlf)
        assertTrue("CR not followed by LF", bareCr)
        assertTrue("must not end in LF", b.last() != lf)
    }

    @Test
    fun noFinalNewlineFixture() {
        assertTrue(bytes("no-final-newline.md").last() != lf)
    }

    @Test
    fun nonUtf8FixtureFailsStrictDecode() {
        assertFalse(strictlyDecodes(bytes("non-utf8.md")))
    }

    @Test
    fun tabsAndTrailingSpacesFixtures() {
        assertTrue(contains(bytes("tabs.md"), byteArrayOf(0x09)))
        assertTrue(contains(bytes("trailing-spaces.md"), byteArrayOf(0x20, 0x0A)))
    }

    @Test
    fun ordinaryFixturesAreCleanUtf8() {
        val special = setOf(
            "empty.md", "bom-only.md", "bom.md", "crlf.md", "mixed-eol.md",
            "no-final-newline.md", "non-utf8.md",
        )
        for (name in Fixtures.SYNTHETIC) {
            if (name in special) continue
            val b = bytes(name)
            assertTrue("$name decodes strictly", strictlyDecodes(b))
            assertFalse("$name has no BOM", startsWithBom(b))
            assertFalse("$name has no CR", b.any { it == cr })
            assertTrue("$name ends in LF", b.isNotEmpty() && b.last() == lf)
        }
    }
}
