package dev.tonatiuham.dotmark.core.parse

import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.model.RawLine
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

/**
 * Byte layer of the core: strict UTF-8 read into raw lines and byte-exact write.
 *
 * Both functions are pure. The file is never regenerated from a parsed model (03 3.1):
 * [write] concatenates the BOM (if any) and the text plus separator of every line, in order.
 */
object LosslessCodec {
    private const val BOM = '﻿'

    fun read(bytes: ByteArray): ParseResult {
        val decoded: String = try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
        } catch (e: CharacterCodingException) {
            return ParseResult.ReadOnly(bytes)
        }
        val bom = decoded.isNotEmpty() && decoded[0] == BOM
        val start0 = if (bom) 1 else 0
        return ParseResult.Ok(Document(bom, splitLines(decoded, start0)))
    }

    fun write(document: Document): ByteArray {
        val sb = StringBuilder()
        if (document.bom) sb.append(BOM)
        for (line in document.lines) {
            sb.append(line.text).append(line.eol)
        }
        val encoded = Charsets.UTF_8.newEncoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .encode(CharBuffer.wrap(sb))
        val out = ByteArray(encoded.remaining())
        encoded.get(out)
        return out
    }

    /** Splits on LF only; a CR right before the LF belongs to the separator, any other CR stays in the text. */
    private fun splitLines(text: String, from: Int): List<RawLine> {
        val out = ArrayList<RawLine>()
        var start = from
        while (start < text.length) {
            val nl = text.indexOf('\n', start)
            if (nl < 0) {
                out += RawLine(text.substring(start), "")
                break
            }
            if (nl > start && text[nl - 1] == '\r') {
                out += RawLine(text.substring(start, nl - 1), "\r\n")
            } else {
                out += RawLine(text.substring(start, nl), "\n")
            }
            start = nl + 1
        }
        return out
    }
}
