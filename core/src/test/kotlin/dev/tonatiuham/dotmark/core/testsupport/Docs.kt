package dev.tonatiuham.dotmark.core.testsupport

import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.parse.LosslessCodec

/** Builds a [Document] from text (UTF-8, optional BOM) through the real codec. */
fun doc(text: String, bom: Boolean = false): Document {
    val body = text.toByteArray(Charsets.UTF_8)
    val bytes = if (bom) byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + body else body
    val result = LosslessCodec.read(bytes)
    check(result is ParseResult.Ok) { "doc() needs valid UTF-8" }
    return result.document
}

fun Document.bytes(): ByteArray = LosslessCodec.write(this)

/** A versioned synthetic fixture read through the codec. */
fun fixtureDoc(name: String): Document {
    val result = LosslessCodec.read(Fixtures.synthetic(name))
    check(result is ParseResult.Ok) { "fixture $name is not valid UTF-8" }
    return result.document
}
