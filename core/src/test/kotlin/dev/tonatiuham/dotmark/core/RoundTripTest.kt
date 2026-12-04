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
        for (name in Fixtures.SYNTHETIC) {
            val bytes = Fixtures.synthetic(name)
            val result = LosslessCodec.read(bytes)
            assertTrue("$name did not read as Ok", result is ParseResult.Ok)
            val out = LosslessCodec.write((result as ParseResult.Ok).document)
            assertTrue("$name round trip differs", bytes.contentEquals(out))
        }
    }

    private fun firstDifference(a: ByteArray, b: ByteArray): Int {
        val n = minOf(a.size, b.size)
        for (i in 0 until n) if (a[i] != b[i]) return i
        return if (a.size == b.size) -1 else n
    }
}
