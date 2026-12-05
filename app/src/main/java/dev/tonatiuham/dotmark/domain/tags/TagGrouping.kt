package dev.tonatiuham.dotmark.domain.tags

import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.ProjectedList

/** One group of the group-by-tag mode (spec 09 section 3.4); [tag] is null for the "sin tag" section. */
data class TagSection(val tag: String?, val rows: List<EntryRow>)

/** Key prefix of the "sin tag" section; it contains a space, which no tag name can. */
private const val SIN_TAG_KEY = "sin tag"

/**
 * Splits [list] into one section per tag of [order] that has rows, in that order, and a trailing "sin tag" section
 * (tag null) when rows without any effective tag exist (ADR-151). Each row is evaluated by its effective tags, so
 * an entry with several tags appears once in each of its sections (ADR-092) and a child whose parent does not
 * belong to the section brings the parent as a context row (ADR-146). Inside a section rows keep the projection
 * order. A tag present in [list] but missing from [order] is appended after the ordered ones, alphabetically.
 * Every row key is prefixed with its section (`TAG/key`) so keys stay unique across sections. Empty sections are
 * not returned, so an empty list gives no section.
 */
fun groupByTag(list: ProjectedList, order: List<String>): List<TagSection> {
    val present = HashSet<String>()
    for (row in list.rows) {
        if (!row.isContext) row.tags.mapTo(present) { it.normalized() }
    }
    val ordered = order.map { it.normalized() }.distinct()
    val names = ordered.filter { it in present } + present.filter { it !in ordered }.sortedWith(ROOT_ORDER)

    val sections = ArrayList<TagSection>()
    for (name in names) {
        val kept = keepRows(list) { row -> row.tags.any { it.normalized() == name } }
        if (kept.rows.isNotEmpty()) sections += TagSection(name, kept.rows.prefixed(name))
    }
    val untagged = keepRows(list) { row -> row.tags.isEmpty() }
    if (untagged.rows.isNotEmpty()) sections += TagSection(null, untagged.rows.prefixed(SIN_TAG_KEY))
    return sections
}

private fun List<EntryRow>.prefixed(section: String): List<EntryRow> = map { it.copy(key = "$section/${it.key}") }
