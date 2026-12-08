package dev.tonatiuham.dotmark.data

import dev.tonatiuham.dotmark.core.action.Actions
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicBoolean

class PermissionStateTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val granted = AtomicBoolean(true)
    private val spy = SpyFileOps()
    private val prefs = InMemoryPreferencesStore()
    private val repo = testRepository(ops = spy, prefs = prefs, permission = { granted.get() })

    private val content = "# 2026\n\n- [ ] a\n".toByteArray(Charsets.UTF_8)

    private fun journal(): Path =
        folder.root.toPath().resolve("bujo.md").also { Files.write(it, content) }

    private fun createEntry() =
        Actions.createEntry(LocalDate.of(2026, 12, 1), NewEntryKind.TASK, "b", emptyList())

    @Test
    fun noPermissionAtStart() = runBlocking {
        val file = journal()
        prefs.useFile(file.toString())
        granted.set(false)

        repo.start()

        assertEquals(RepositoryState.NoPermission, repo.state.value)
        assertEquals(0, spy.reads)
    }

    @Test
    fun revocationDetectedOnRefresh() = runBlocking {
        val file = journal()
        repo.setActiveFile(file.toString())
        assertTrue(repo.state.value is RepositoryState.Loaded)

        granted.set(false)
        repo.refresh()

        assertEquals(RepositoryState.NoPermission, repo.state.value)
    }

    @Test
    fun revokedWriteNotWritable() = runBlocking {
        val file = journal()
        repo.setActiveFile(file.toString())

        granted.set(false)
        val outcome = repo.write(createEntry(), file.toString())

        assertEquals(WriteOutcome.NotWritable(NotWritableReason.NO_PERMISSION), outcome)
        assertEquals(RepositoryState.NoPermission, repo.state.value)
        assertArrayEquals(content, Files.readAllBytes(file))
    }

    @Test
    fun regrantReloads() = runBlocking {
        val file = journal()
        prefs.useFile(file.toString())
        granted.set(false)
        repo.start()
        assertEquals(RepositoryState.NoPermission, repo.state.value)

        granted.set(true)
        repo.refresh()

        val state = repo.state.value
        assertTrue("state was $state", state is RepositoryState.Loaded)
        assertEquals(Fingerprint.of(content), (state as RepositoryState.Loaded).fingerprint)
    }
}
