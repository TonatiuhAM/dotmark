package dev.tonatiuham.dotmark.core.parse

import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.model.RawLine
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

/**
 * Lossless byte layer (spec 03 sections 3.1 and 3.10). Reading splits on LF only, keeping each line's exact
 * separator; writing concatenates BOM and `text + eol` in order. Both functions are pure.
 */
object LosslessCodec {
    private const val BOM_CHAR = '﻿'

    /** Strict UTF-8 decode. Invalid input yields [ParseResult.ReadOnly], which has no [Document]. */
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
        val bom = decoded.isNotEmpty() && decoded[0] == BOM_CHAR
        val start0 = if (bom) 1 else 0
        return ParseResult.Ok(Document(bom, splitLines(decoded, start0)))
    }

    /** Strict UTF-8 encode of BOM + every line's text and separator, in list order. */
    fun write(document: Document): ByteArray {
        val sb = StringBuilder()
        if (document.bom) sb.append(BOM_CHAR)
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

    private fun splitLines(text: String, from: Int): List<RawLine> {
        val out = ArrayList<RawLine>()
        var start = from
        while (start < text.length) {
            val nl = text.indexOf('\n', start)
            if (nl < 0) {
                out.add(RawLine(text.substring(start), ""))
                break
            }
            if (nl > start && text[nl - 1] == '\r') {
                out.add(RawLine(text.substring(start, nl - 1), "\r\n"))
            } else {
                out.add(RawLine(text.substring(start, nl), "\n"))
            }
            start = nl + 1
        }
        return out
    }
}
