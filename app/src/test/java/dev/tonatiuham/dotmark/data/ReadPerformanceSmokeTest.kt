package dev.tonatiuham.dotmark.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.file.Files

/** JVM smoke bound only; the 100 ms median target is measured on the device (D-12, plan 03-09). */
class ReadPerformanceSmokeTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun tenThousandLinesSmoke() = runBlocking {
        val text = SyntheticJournal.text(10_000)
        assertEquals(10_000, text.count { it == '\n' })
        val file = folder.root.toPath().resolve("bujo.md")
        Files.write(file, text.toByteArray(Charsets.UTF_8))
        val repo = testRepository()

        val started = System.nanoTime()
        repo.setActiveFile(file.toString())
        val elapsedMs = (System.nanoTime() - started) / 1_000_000

        val state = repo.state.value
        assertTrue("state was $state", state is RepositoryState.Loaded)
        assertEquals(10_000, (state as RepositoryState.Loaded).model.size)
        assertTrue("read took $elapsedMs ms", elapsedMs < 3_000)
    }
}
