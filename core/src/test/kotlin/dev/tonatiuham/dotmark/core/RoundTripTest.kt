package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.testsupport.Fixtures
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume
import org.junit.Test

class RoundTripTest {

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
            val bytes = Fixtures.synthetic(name)
            val result = LosslessCodec.read(bytes)
            assertTrue("$name must read as Ok", result is ParseResult.Ok)
            val out = LosslessCodec.write((result as ParseResult.Ok).document)
            assertTrue("$name round trip differs", bytes.contentEquals(out))
        }
    }
}
