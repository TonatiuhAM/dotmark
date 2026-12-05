package dev.tonatiuham.dotmark.domain.tags

import dev.tonatiuham.dotmark.domain.settings.Accent
import java.util.Locale

/**
 * The accent of a tag (spec 09 section 3.5, ADR-092): the `String.hashCode` of its uppercase `Locale.ROOT` name,
 * reduced with `floorMod` to an index of [Accent.entries] (spec 01 section 4.2 order). `hashCode` is specified by
 * the JVM, so the same tag has the same accent on every device and run. No Android types; the UI turns the
 * [Accent] into a color.
 */
fun tagAccent(name: String): Accent {
    val accents = Accent.entries
    return accents[Math.floorMod(name.uppercase(Locale.ROOT).hashCode(), accents.size)]
}
