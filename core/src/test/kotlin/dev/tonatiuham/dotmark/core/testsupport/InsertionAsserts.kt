package dev.tonatiuham.dotmark.core.testsupport

import dev.tonatiuham.dotmark.core.dates.SpanishDates
import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.model.Document
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.core.model.RawLine
import dev.tonatiuham.dotmark.core.parse.JournalParser
import java.time.LocalDate
import org.junit.Assert.assertTrue

/** A valid day heading line, never hand-computed (the weekday comes from [SpanishDates]). */
fun heading(year: Int, month: Int, day: Int): String =
    SpanishDates.formatDayHeading(LocalDate.of(year, month, day))

/** [parts] joined by LF with a final LF. */
fun lf(vararg parts: String): String = parts.joinToString("") { it + "\n" }

fun modelOf(text: String, bom: Boolean = false): JournalModel = JournalParser.parse(doc(text, bom))

fun readyEdit(outcome: EditOutcome): Edit {
    assertTrue("expected Ready but was $outcome", outcome is EditOutcome.Ready)
    return (outcome as EditOutcome.Ready).edit
}

/**
 * Applies the Ready edit of [outcome] to [before] and requires, with [LineDiff], that the result is [before] with
 * exactly [inserted] inserted at index [at] (each with [eol], the last one with [lastEol] when given), plus, when
 * [fixPreviousLastEol], the old last line given [eol] as separator (spec 03 section 3.10). Also requires the
 * inverse to restore the original bytes (SC-02). Returns the document after the edit.
 */
fun assertInsertion(
    before: Document,
    outcome: EditOutcome,
    at: Int,
    inserted: List<String>,
    eol: String = "\n",
    lastEol: String? = null,
    fixPreviousLastEol: Boolean = false,
): Document {
    val edit = readyEdit(outcome)
    val after = LineDiff.assertInverseRestores(before, edit)
    val expected = before.lines.toMutableList()
    if (fixPreviousLastEol) {
        val last = expected.last()
        expected[expected.size - 1] = RawLine(last.text, eol)
    }
    val insertedLines = inserted.mapIndexed { i, text ->
        RawLine(text, if (i == inserted.size - 1 && lastEol != null) lastEol else eol)
    }
    expected.addAll(at, insertedLines)
    LineDiff.assertLines(expected, after, redact = false)
    return after
}
