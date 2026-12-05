package dev.tonatiuham.dotmark.domain.tags

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.LineKind

/**
 * The tags of the file (spec 09 section 3.2, ADR-158 a): the own tags of every dated Task and Note of [model],
 * distinct, sorted alphabetically by their uppercase name with `Locale.ROOT` comparison (ADR-151). An entry before the
 * first valid day heading has no date and is never shown, so its tags do not count; a MalformedEntry is not a Task or
 * Note either. Computed from the model each time, so a tag no longer on any entry is simply absent from the next call.
 */
fun availableTags(model: JournalModel): List<String> {
    val names = HashSet<String>()
    for (i in 0 until model.size) {
        val kind = model.kindAt(i)
        if (kind is LineKind.Entry && model.dateOf(i) != null) kind.tags.mapTo(names) { it.normalized() }
    }
    return names.sortedWith(ROOT_ORDER)
}

/** Alphabetical order of uppercase names with no locale involved (ADR-151): plain `String.compareTo`. */
internal val ROOT_ORDER: Comparator<String> = Comparator { a, b -> a.compareTo(b) }
