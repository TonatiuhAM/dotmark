package dev.tonatiuham.dotmark.core

import dev.tonatiuham.dotmark.core.edit.EditOutcome
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.insertion.Insertions
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import dev.tonatiuham.dotmark.core.testsupport.Fuzz
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Insertion on seeded fuzzed documents never throws, writes only its own lines and is undone byte-exact (SC-02). */
class InsertionFuzzTest {
    private val dates = listOf(LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1), LocalDate.of(2025, 3, 1))

    @Test
    fun createEntryOnFuzzedDocuments() {
        val ready = IntArray(dates.size)
        for (seed in 1..200) {
            val read = LosslessCodec.read(Fuzz.text(seed, maxTokens = 60).toByteArray(Charsets.UTF_8))
            val document = (read as? ParseResult.Ok)?.document ?: continue
            val model = JournalParser.parse(document)
            for ((k, date) in dates.withIndex()) {
                val ctx = "seed=$seed date=$date"
                val outcome = try {
                    Insertions.createEntry(model, date, NewEntryKind.TASK, "prueba", emptyList())
                } catch (e: Exception) {
                    fail("$ctx: createEntry threw ${e::class.simpleName}")
                    return
                }
                when (outcome) {
                    is EditOutcome.Ready -> {
                        assertOnlyInserted(ctx, document, outcome.edit, redact = false)
                        ready[k]++
                    }
                    is EditOutcome.Rejected -> assertEquals("$ctx: rejection", RejectReason.REPARSE_MISMATCH, outcome.reason)
                    EditOutcome.NoChange -> fail("$ctx: NoChange for an insertion")
                }
            }
        }
        for ((k, count) in ready.withIndex()) assertTrue("no Ready outcome for ${dates[k]}", count > 0)
    }
}
