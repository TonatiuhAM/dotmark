package dev.tonatiuham.dotmark.core.testsupport

import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.parse.LosslessCodec

/** Builds a [Document] from [text] (UTF-8, with an EF BB BF prefix when [bom]); requires a valid read. */
fun doc(text: String, bom: Boolean = false): Document {
    val body = text.toByteArray(Charsets.UTF_8)
    val bytes = if (bom) byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + body else body
    return (LosslessCodec.read(bytes) as ParseResult.Ok).document
}

fun Document.bytes(): ByteArray = LosslessCodec.write(this)

/** A versioned synthetic fixture as a [Document]; fails for the non-UTF-8 fixture. */
fun fixtureDoc(name: String): Document =
    (LosslessCodec.read(Fixtures.synthetic(name)) as ParseResult.Ok).document
