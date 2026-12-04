package dev.tonatiuham.dotmark.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FingerprintTest {
    @Test
    fun emptyInputHash() {
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            Fingerprint.of(ByteArray(0)),
        )
    }

    @Test
    fun abcHash() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            Fingerprint.of("abc".toByteArray(Charsets.UTF_8)),
        )
    }

    @Test
    fun lineSeparatorChangesTheFingerprint() {
        assertNotEquals(
            Fingerprint.of("a\n".toByteArray(Charsets.UTF_8)),
            Fingerprint.of("a\r\n".toByteArray(Charsets.UTF_8)),
        )
    }

    @Test
    fun resultIs64LowercaseHexChars() {
        val hash = Fingerprint.of("Café ☕".toByteArray(Charsets.UTF_8))
        assertEquals(64, hash.length)
        assertTrue(hash.all { it in '0'..'9' || it in 'a'..'f' })
    }
}
