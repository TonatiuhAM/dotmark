package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.dates.SpanishDates
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import java.time.LocalDate

/** A model parsed from synthetic [text] (never the live journal or the private fixture). */
fun modelOf(text: String): JournalModel {
    val parsed = LosslessCodec.read(text.toByteArray(Charsets.UTF_8))
    return JournalParser.parse((parsed as ParseResult.Ok).document)
}

/** The `## DD.Mmm.Ddd` line for [date]. */
fun dayHeading(date: LocalDate): String = SpanishDates.formatDayHeading(date)
