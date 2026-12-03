package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.model.RawLine
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.testsupport.Fixtures
import dev.tonatiuham.dotmark.core.testsupport.Fuzz
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume
import org.junit.Test

class RoundTripTest {

    private fun document(bytes: ByteArray, label: String): Document {
        val result = LosslessCodec.read(bytes)
        assertTrue("$label must read as Ok", result is ParseResult.Ok)
        return (result as ParseResult.Ok).document
    }

    @Test
    fun realFixtureRoundTrip() {
        val bytes = Fixtures.private("bullet-journal.md")
        Assume.assumeTrue("real fixture absent (git-ignored)", bytes != null)
        val result = LosslessCodec.read(bytes!!)
        assertTrue("real fixture must read as Ok", result is ParseResult.Ok)
        val out = LosslessCodec.write((result as ParseResult.Ok).document)
        // Private content: report only the first differing offset and its 0-based line, never bytes or text.
        val n = minOf(bytes.size, out.size)
        var offset = -1
        for (i in 0 until n) {
            if (bytes[i] != out[i]) {
                offset = i
                break
            }
        }
        if (offset < 0 && bytes.size != out.size) offset = n
        if (offset >= 0) {
            var line = 0
            for (i in 0 until minOf(offset, bytes.size)) if (bytes[i] == '\n'.code.toByte()) line++
            fail("real fixture round trip differs at byte offset $offset (line $line)")
        }
    }

    @Test
    fun syntheticFixturesRoundTrip() {
        for (name in Fixtures.SYNTHETIC) {
            if (name == "non-utf8.md") continue
            val bytes = Fixtures.synthetic(name)
            val doc = document(bytes, name)
            assertTrue("$name round trip differs", bytes.contentEquals(LosslessCodec.write(doc)))
        }
    }

    @Test
    fun nonUtf8IsReadOnly() {
        val bytes = Fixtures.synthetic("non-utf8.md")
        val result = LosslessCodec.read(bytes)
        assertTrue("non-utf8.md must be ReadOnly", result is ParseResult.ReadOnly)
        val readOnly = result as ParseResult.ReadOnly
        assertTrue(bytes.contentEquals(readOnly.bytes))
        val first = readOnly.bytes
        first[0] = 0x00
        assertTrue("bytes must be a defensive copy", bytes.contentEquals(readOnly.bytes))
    }

    @Test
    fun mixedEolPreserved() {
        val doc = document(Fixtures.synthetic("mixed-eol.md"), "mixed-eol.md")
        assertEquals(
            listOf("\n", "\r\n", "\r\n", "\n", "\r\n", "\r\n", ""),
            doc.lines.map { it.eol },
        )
        assertTrue("line 4 text contains a lone CR", doc.lines[4].text.contains('\r'))
        assertTrue("line 5 text ends in CR", doc.lines[5].text.endsWith('\r'))
        assertEquals("a\r", RawLine("a\r", "\r\n").text)
    }

    @Test
    fun crBeforeCrlfStaysInText() {
        val bytes = "a\r\r\nb".toByteArray(Charsets.UTF_8)
        val doc = document(bytes, "inline")
        assertEquals(listOf(RawLine("a\r", "\r\n"), RawLine("b", "")), doc.lines)
        assertTrue(bytes.contentEquals(LosslessCodec.write(doc)))
    }

    @Test
    fun bomFlagAndFirstLine() {
        val doc = document(Fixtures.synthetic("bom.md"), "bom.md")
        assertTrue(doc.bom)
        assertEquals("# 2026", doc.lines[0].text)
        val out = LosslessCodec.write(doc)
        assertEquals(0xEF.toByte(), out[0])
        assertEquals(0xBB.toByte(), out[1])
        assertEquals(0xBF.toByte(), out[2])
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
    fun readIsPure() {
        val bytes = Fixtures.synthetic("mixed-eol.md")
        val copy = bytes.copyOf()
        val a = document(bytes, "first read")
        val b = document(bytes, "second read")
        assertTrue("input array unchanged by read", copy.contentEquals(bytes))
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
    }

    @Test
    fun fuzzRoundTrip() {
        for (seed in 0 until 2000) {
            val text = Fuzz.text(seed, maxTokens = 60)
            val bytes = text.toByteArray(Charsets.UTF_8)
            val result = LosslessCodec.read(bytes)
            if (result !is ParseResult.Ok) fail("seed=$seed read did not give Ok")
            val doc = (result as ParseResult.Ok).document
            if (!doc.isWellFormed()) fail("seed=$seed document not well-formed")
            if (!bytes.contentEquals(LosslessCodec.write(doc))) fail("seed=$seed round trip differs")
        }
    }

    @Test(timeout = 10_000)
    fun longLineRoundTrip() {
        val bytes = "x".repeat(1_000_000).toByteArray(Charsets.UTF_8)
        val doc = document(bytes, "long line")
        assertEquals(1, doc.lines.size)
        assertTrue(bytes.contentEquals(LosslessCodec.write(doc)))
    }
}
