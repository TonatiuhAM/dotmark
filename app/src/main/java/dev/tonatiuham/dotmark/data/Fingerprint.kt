package dev.tonatiuham.dotmark.data

import java.security.MessageDigest

/** Fingerprint of a file's exact bytes (spec 04 section 3.3): 64 lowercase hex characters. */
object Fingerprint {
    fun of(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            val v = b.toInt() and 0xFF
            sb.append(HEX[v ushr 4]).append(HEX[v and 0x0F])
        }
        return sb.toString()
    }

    private const val HEX = "0123456789abcdef"
}
