package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.model.RawLine
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.testsupport.Fixtures
import dev.tonatiuham.dotmark.core.testsupport.Fuzz
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume
import org.junit.Test

class RoundTripTest {

    private fun document(bytes: ByteArray, label: String): Document {
        val result = LosslessCodec.read(bytes)
        assertTrue("$label did not read as Ok", result is ParseResult.Ok)
        return (result as ParseResult.Ok).document
    }

    @Test
    fun realFixtureRoundTrip() {
        val bytes = Fixtures.private("bullet-journal.md")
        Assume.assumeTrue("real fixture absent (git-ignored)", bytes != null)
        val result = LosslessCodec.read(bytes!!)
        assertTrue("real fixture did not read as Ok", result is ParseResult.Ok)
        val out = LosslessCodec.write((result as ParseResult.Ok).document)
        // Never print bytes or text of the private file: only the first differing offset and its line number.
        val offset = firstDifference(bytes, out)
        if (offset >= 0) {
            var line = 0
            for (i in 0 until minOf(offset, bytes.size)) if (bytes[i] == '\n'.code.toByte()) line++
            fail("real fixture round trip differs at byte offset $offset (0-based line $line)")
        }
    }

    @Test
    fun syntheticFixturesRoundTrip() {
        for (name in Fixtures.SYNTHETIC - Fixtures.NON_UTF8) {
            val bytes = Fixtures.synthetic(name)
            val out = LosslessCodec.write(document(bytes, name))
            assertTrue("$name round trip differs", bytes.contentEquals(out))
        }
    }

    @Test
    fun nonUtf8IsReadOnly() {
        val bytes = Fixtures.synthetic(Fixtures.NON_UTF8)
        val result = LosslessCodec.read(bytes)
        assertTrue("non-utf8.md must be ReadOnly", result is ParseResult.ReadOnly)
        val readOnly = result as ParseResult.ReadOnly
        assertTrue(bytes.contentEquals(readOnly.bytes))
        val first = readOnly.bytes
        first[0] = 0x00
        assertTrue("ReadOnly must return a defensive copy", bytes.contentEquals(readOnly.bytes))
        // The source array is copied on construction too.
        val source = bytes.copyOf()
        val ro = LosslessCodec.read(source) as ParseResult.ReadOnly
        source[0] = 0x00
        assertTrue(bytes.contentEquals(ro.bytes))
    }

    @Test
    fun mixedEolPreserved() {
        val doc = document(Fixtures.synthetic("mixed-eol.md"), "mixed-eol.md")
        assertEquals(listOf("\n", "\r\n", "\r\n", "\n", "\r\n", "\r\n", ""), doc.lines.map { it.eol })
        assertTrue("line 4 text contains a CR", doc.lines[4].text.contains('\r'))
        assertFalse("line 4 text does not end in CR", doc.lines[4].text.endsWith('\r'))
        assertTrue("line 5 text ends in CR", doc.lines[5].text.endsWith('\r'))
    }

    @Test
    fun crBeforeCrlfIsTextAndLoneCrStaysInText() {
        val doc = document("a\r\r\nb\rc".toByteArray(), "inline")
        assertEquals(listOf(RawLine("a\r", "\r\n"), RawLine("b\rc", "")), doc.lines)
        assertTrue("a\r\r\nb\rc".toByteArray().contentEquals(LosslessCodec.write(doc)))
    }

    @Test
    fun bomFlagAndFirstLine() {
        val doc = document(Fixtures.synthetic("bom.md"), "bom.md")
        assertTrue(doc.bom)
        assertEquals("# 2026", doc.lines[0].text)
        val plain = document(Fixtures.synthetic("year-only.md"), "year-only.md")
        assertFalse(plain.bom)
    }

    @Test
    fun emptyAndBomOnly() {
        val empty = document(Fixtures.synthetic("empty.md"), "empty.md")
        assertFalse(empty.bom)
        assertEquals(0, empty.lines.size)
        val bomOnly = document(Fixtures.synthetic("bom-only.md"), "bom-only.md")
        assertTrue(bomOnly.bom)
        assertEquals(0, bomOnly.lines.size)
        assertEquals(0, LosslessCodec.write(empty).size)
        assertTrue(Fixtures.synthetic("bom-only.md").contentEquals(LosslessCodec.write(bomOnly)))
    }

    @Test
    fun oneLineWithoutFinalNewline() {
        val bytes = "sin salto".toByteArray()
        val doc = document(bytes, "inline")
        assertEquals(listOf(RawLine("sin salto", "")), doc.lines)
        assertTrue(bytes.contentEquals(LosslessCodec.write(doc)))
    }

    @Test
    fun readIsPure() {
        for (name in Fixtures.SYNTHETIC - Fixtures.NON_UTF8) {
            val bytes = Fixtures.synthetic(name)
            val snapshot = bytes.copyOf()
            val a = document(bytes, name)
            assertTrue("$name: input changed by read", snapshot.contentEquals(bytes))
            val b = document(bytes, name)
            assertEquals("$name: two reads differ", a, b)
        }
    }

    @Test
    fun documentCopiesItsLines() {
        val source = mutableListOf(RawLine("a", "\n"))
        val doc = Document(false, source)
        source.add(RawLine("b", ""))
        assertEquals(1, doc.lines.size)
        assertNotEquals(source, doc.lines)
    }

    @Test
    fun isWellFormed() {
        assertTrue(Document(false, listOf(RawLine("a", "\n"), RawLine("b", ""))).isWellFormed())
        assertFalse(Document(false, listOf(RawLine("a", ""), RawLine("b", ""))).isWellFormed())
        assertFalse(Document(false, listOf(RawLine("\uD83C", ""))).isWellFormed())
        assertTrue(Document(false, emptyList()).isWellFormed())
    }

    @Test
    fun fuzzRoundTrip() {
        for (seed in 0 until 2000) {
            val bytes = Fuzz.text(seed, maxTokens = 60).toByteArray(Charsets.UTF_8)
            val result = LosslessCodec.read(bytes)
            assertTrue("seed=$seed not Ok", result is ParseResult.Ok)
            val out = LosslessCodec.write((result as ParseResult.Ok).document)
            assertTrue("seed=$seed", bytes.contentEquals(out))
        }
    }

    @Test(timeout = 10_000)
    fun longLineRoundTrip() {
        val text = "- [ ] " + "x".repeat(1_000_000)
        val bytes = text.toByteArray(Charsets.UTF_8)
        val doc = document(bytes, "long line")
        assertEquals(1, doc.lines.size)
        assertTrue(bytes.contentEquals(LosslessCodec.write(doc)))
    }

    private fun firstDifference(a: ByteArray, b: ByteArray): Int {
        val n = minOf(a.size, b.size)
        for (i in 0 until n) if (a[i] != b[i]) return i
        return if (a.size == b.size) -1 else n
    }
}
