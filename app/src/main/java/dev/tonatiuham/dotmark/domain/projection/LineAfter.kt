package dev.tonatiuham.dotmark.domain.projection

import dev.tonatiuham.dotmark.core.model.Document

/**
 * Where the line [line] of [before] is in [after], one write later, or null when it is gone or there is no telling. Only the
 * lines that did not change say it, from both ends of the file: what is above all of the change keeps its place, what is
 * below all of it moves by what was added or taken out, and a change of one line in its place is that line. A line taken out
 * from among others like it might have been any of them, and none of those is found.
 */
fun lineAfter(before: Document, after: Document, line: Int): Int? {
    val old = before.lines
    val new = after.lines
    if (line !in old.indices) return null
    val shorter = minOf(old.size, new.size)
    var same = 0
    while (same < shorter && old[same].text == new[same].text) same++
    val added = new.size - old.size
    if (added == 0 && same == old.size) return line
    var sameBelow = 0
    while (sameBelow < shorter && old[old.lastIndex - sameBelow].text == new[new.lastIndex - sameBelow].text) sameBelow++
    // The two overlap when the same lines could be above the change or below it.
    val above = minOf(same, shorter - sameBelow)
    val below = minOf(sameBelow, shorter - same)
    return when {
        line < above -> line
        line >= old.size - below -> line + added
        added == 0 && old.size - below - above == 1 -> line
        else -> null
    }
}
