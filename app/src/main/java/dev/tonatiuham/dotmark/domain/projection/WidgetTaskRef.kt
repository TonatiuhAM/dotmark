package dev.tonatiuham.dotmark.domain.projection

import dev.tonatiuham.dotmark.core.action.Anchors
import dev.tonatiuham.dotmark.core.action.LineAnchor
import dev.tonatiuham.dotmark.core.action.Region
import dev.tonatiuham.dotmark.core.model.JournalModel
import java.time.LocalDate

/**
 * What a tap on a widget row carries (research Pattern 1 and Pattern 2 step 5, Pitfall 2): the row's [key] for the app,
 * and the anchor of its line taken when the widget was drawn, with its descendants (spec 04 section 3.5, ADR-124..126).
 * The widget's picture may be stale by the time of the tap, so the line is re-found on the file as it is then with
 * [Anchors.find] on [toLineAnchor]: by text in the same day ([epochDay], or [year] for undated lines), the same [ordinal]
 * among [identicalCount] identical lines, and the same [block] (the line and its descendants), or not at all.
 *
 * The reference travels as the one string of [encode] (research Pattern 3) and comes back as untrusted text (T-06-20):
 * [decode] gives the reference that encodes to exactly that text, or null; it never throws. Pure Kotlin (domainIsPure).
 */
data class WidgetTaskRef(
    val key: String,
    val epochDay: Long?,
    val year: Int?,
    val index: Int,
    val ordinal: Int,
    val identicalCount: Int,
    val block: List<String>,
) {
    fun toLineAnchor(): LineAnchor = LineAnchor(
        index = index,
        region = Region(epochDay?.let(LocalDate::ofEpochDay), year),
        withDescendants = true,
        block = block,
        ordinal = ordinal,
        identicalCount = identicalCount,
    )

    /**
     * The fields in a fixed order, each written as its length in UTF-16 units, `:`, and the field itself, so no character
     * of a task can end a field early: the format version, [key], [epochDay] and [year] (empty when null), [index],
     * [ordinal], [identicalCount], the number of lines of [block], and those lines.
     */
    fun encode(): String {
        val fields = listOf(
            FORMAT_VERSION,
            key,
            epochDay?.toString().orEmpty(),
            year?.toString().orEmpty(),
            index.toString(),
            ordinal.toString(),
            identicalCount.toString(),
            block.size.toString(),
        ) + block
        val out = StringBuilder()
        for (field in fields) out.append(field.length).append(':').append(field)
        return out.toString()
    }

    companion object {
        /** Bumped whenever the fields change; a reference of another version is no reference. */
        private const val FORMAT_VERSION = "1"

        /** The fields before the block lines. */
        private const val HEAD = 8

        /** A count or a length as [encode] writes it: digits, no sign, no leading zero, at most 9 digits. */
        private val COUNT = Regex("0|[1-9][0-9]{0,8}")

        /** A number field as [encode] writes it: an optional minus, then digits with no leading zero (no "-0"). */
        private val NUMBER = Regex("0|-?[1-9][0-9]{0,18}")

        /** The widget row's reference: the anchor of its line with its descendants, taken on the [model] it was drawn from. */
        fun of(model: JournalModel, row: EntryRow): WidgetTaskRef {
            val anchor = Anchors.anchor(model, row.index, withDescendants = true)
            return WidgetTaskRef(
                key = row.key,
                epochDay = anchor.region.date?.toEpochDay(),
                year = anchor.region.year,
                index = anchor.index,
                ordinal = anchor.ordinal,
                identicalCount = anchor.identicalCount,
                block = anchor.block,
            )
        }

        /** The reference [text] encodes, or null for anything else (malformed, truncated, another version, impossible). */
        fun decode(text: String): WidgetTaskRef? {
            val fields = fieldsOf(text) ?: return null
            if (fields.size < HEAD || fields[0] != FORMAT_VERSION) return null
            val epochDay = optional(fields[2]) { it.toLongOrNull() } ?: return null
            val year = optional(fields[3]) { it.toIntOrNull() } ?: return null
            val index = count(fields[4]) ?: return null
            val ordinal = count(fields[5]) ?: return null
            val identicalCount = count(fields[6]) ?: return null
            val lines = count(fields[7]) ?: return null
            if (lines < 1 || fields.size != HEAD + lines) return null
            if (identicalCount < 1 || ordinal >= identicalCount) return null
            val day = epochDay.value
            if (day != null && day !in LocalDate.MIN.toEpochDay()..LocalDate.MAX.toEpochDay()) return null
            return WidgetTaskRef(
                key = fields[1],
                epochDay = day,
                year = year.value,
                index = index,
                ordinal = ordinal,
                identicalCount = identicalCount,
                block = fields.subList(HEAD, fields.size).toList(),
            )
        }

        /** The length-prefixed fields of [text], or null when a length is malformed or runs past the end. */
        private fun fieldsOf(text: String): List<String>? {
            val fields = ArrayList<String>()
            var at = 0
            while (at < text.length) {
                val colon = text.indexOf(':', at)
                if (colon < 0) return null
                val length = count(text.substring(at, colon)) ?: return null
                val start = colon + 1
                if (length > text.length - start) return null
                fields.add(text.substring(start, start + length))
                at = start + length
            }
            return fields
        }

        private fun count(field: String): Int? = if (COUNT.matches(field)) field.toInt() else null

        /** A nullable number field: empty is null; otherwise it must be a [NUMBER] that [parse] reads. Null when malformed. */
        private fun <T : Any> optional(field: String, parse: (String) -> T?): Present<T>? = when {
            field.isEmpty() -> Present(null)
            NUMBER.matches(field) -> parse(field)?.let { Present(it) }
            else -> null
        }

        /** A decoded nullable field: [value] null means the field was empty, not malformed. */
        private class Present<T : Any>(val value: T?)
    }
}
