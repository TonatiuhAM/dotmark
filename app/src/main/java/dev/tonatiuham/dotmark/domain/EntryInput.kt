package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.writer.NormalizedText
import dev.tonatiuham.dotmark.core.writer.TextNormalizer

/** What is wrong with the tags of an entry the user is about to write (ADR-160, spec 07 sections 3 and 6). */
enum class EntryInputProblem {
    /** A tag has a character outside `A-Z`, `a-z`, digits and `_` (for example `año`; spec 03 section 3.7). */
    INVALID_TAG,

    /** The text is only a tag prefix such as `$A: `, so nothing would be left of the entry. */
    ONLY_TAG_PREFIX,
}

/**
 * The tag problem core's [TextNormalizer] would refuse [rawText] with [fieldTags] for, or null when there is none, so
 * the composer and the edit sheet can block the confirmation with an inline error instead of letting core answer with
 * a `Rejected` the user cannot tell apart from any other (ADR-160). The rule is core's own: this class asks the
 * normalizer and never repeats the allowed characters. A blank text is not a tag problem (the confirm button is
 * disabled for it on its own account).
 */
fun entryInputProblem(rawText: String, fieldTags: List<String>): EntryInputProblem? {
    if (rawText.isBlank()) return null
    return when ((TextNormalizer.normalize(rawText, fieldTags) as? NormalizedText.Rejected)?.reason) {
        RejectReason.INVALID_TAG -> EntryInputProblem.INVALID_TAG
        RejectReason.EMPTY_TEXT -> EntryInputProblem.ONLY_TAG_PREFIX
        else -> null
    }
}

/** Whether [name] is a tag core accepts: not empty and only the characters core allows. */
fun isValidTagName(name: String): Boolean =
    name.isNotEmpty() && (TextNormalizer.normalize("x", listOf(name)) as? NormalizedText.Rejected)?.reason != RejectReason.INVALID_TAG
