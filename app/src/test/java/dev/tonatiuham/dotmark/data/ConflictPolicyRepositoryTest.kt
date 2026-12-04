package dev.tonatiuham.dotmark.data

import dev.tonatiuham.dotmark.core.action.Actions
import dev.tonatiuham.dotmark.core.dates.SpanishDates
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.file.Files
import java.time.LocalDate

class ConflictPolicyRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun createEntryWrittenThroughPipeline() = runBlocking {
        val dir = folder.root.toPath()
        val file = dir.resolve("bujo.md")
        val heading = SpanishDates.formatDayHeading(LocalDate.of(2026, 12, 1))
        Files.write(file, "# 2026\n\n$heading\n- [ ] a\n".toByteArray(Charsets.UTF_8))
        val repo = testRepository()

        repo.setActiveFile(file.toString())
        assertTrue(repo.state.value is RepositoryState.Loaded)

        val written = async(start = CoroutineStart.UNDISPATCHED) {
            repo.events.first { it is RepositoryEvent.Written }
        }
        val outcome = repo.write(Actions.createEntry(LocalDate.of(2026, 12, 1), NewEntryKind.TASK, "b", emptyList()))

        assertTrue(outcome is WriteOutcome.Written)
        val bytes = Files.readAllBytes(file)
        assertEquals("# 2026\n\n$heading\n- [ ] a\n- [ ] b\n", String(bytes, Charsets.UTF_8))
        assertEquals(listOf("bujo.md"), NioFileOps().list(dir))
        val state = repo.state.value as RepositoryState.Loaded
        assertEquals(Fingerprint.of(bytes), state.fingerprint)
        assertEquals(Fingerprint.of(bytes), (outcome as WriteOutcome.Written).fingerprint)
        val event = withTimeout(2_000) { written.await() } as RepositoryEvent.Written
        assertEquals(Fingerprint.of(bytes), event.fingerprint)
    }
}
