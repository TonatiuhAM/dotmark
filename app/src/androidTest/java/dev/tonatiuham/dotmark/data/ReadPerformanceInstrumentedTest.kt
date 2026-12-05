package dev.tonatiuham.dotmark.data

import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tonatiuham.dotmark.core.model.ParseResult
import dev.tonatiuham.dotmark.core.parse.JournalParser
import dev.tonatiuham.dotmark.core.parse.LosslessCodec
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale

/**
 * D-12 on the Z Fold: reading, fingerprinting, decoding and parsing a synthetic 10,000-line file takes a median of at
 * most 100 ms over 7 measured runs after 2 warm-ups. Only numbers are logged (tag DotmarkPerf, ASVS V8).
 */
@RunWith(AndroidJUnit4::class)
class ReadPerformanceInstrumentedTest {
    private var dir: Path? = null

    @After
    fun tearDown() {
        dir?.let { InstrumentedFiles.deleteDir(it) }
    }

    @Test
    fun tenThousandLinesMedianWithin100ms() {
        val created = InstrumentedFiles.newDir()
        dir = created
        val file = created.resolve("journal.md")
        Files.write(file, InstrumentedFiles.syntheticJournal(10_000).toByteArray(Charsets.UTF_8))
        val ops = NioFileOps()

        repeat(WARM_UPS) { readOnce(ops, file) }
        val runsMs = List(RUNS) {
            val started = SystemClock.elapsedRealtimeNanos()
            val size = readOnce(ops, file)
            val elapsed = (SystemClock.elapsedRealtimeNanos() - started) / 1_000_000.0
            assertEquals(10_000, size)
            elapsed
        }

        val median = runsMs.sorted()[RUNS / 2]
        Log.i(
            "DotmarkPerf",
            "median_ms=" + format(median) + " runs_ms=" + runsMs.joinToString(",") { format(it) },
        )
        assertTrue("median was $median ms", median <= 100.0)
    }

    /** read + fingerprint + decode + parse; returns the number of parsed lines. */
    private fun readOnce(ops: FileOps, file: Path): Int {
        val bytes = ops.read(file)
        Fingerprint.of(bytes)
        val parsed = LosslessCodec.read(bytes)
        assertTrue(parsed is ParseResult.Ok)
        return JournalParser.parse((parsed as ParseResult.Ok).document).size
    }

    private fun format(ms: Double): String = String.format(Locale.ROOT, "%.1f", ms)

    private companion object {
        const val WARM_UPS = 2
        const val RUNS = 7
    }
}
