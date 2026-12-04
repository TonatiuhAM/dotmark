package dev.tonatiuham.dotmark.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.file.Files
import java.nio.file.Path

/** D-14: the orphan temp of the active file (and only that one) is removed at start and on an active-file switch. */
class OrphanTempCleanupTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun dir(): Path = folder.root.toPath()

    private fun put(name: String, text: String = "# 2026\n") {
        Files.write(dir().resolve(name), text.toByteArray(Charsets.UTF_8))
    }

    private fun names(): List<String> = NioFileOps().list(dir()).sorted()

    @Test
    fun startDeletesOnlyActiveTemp() = runBlocking {
        put("bujo.md")
        put(".bujo.md.dotmark-tmp", "half written")
        put(".otro.md.dotmark-tmp", "someone else's")
        put("notas.dotmark-tmp", "not hidden")
        val prefs = InMemoryPreferencesStore()
        prefs.useFile(dir().resolve("bujo.md").toString())
        val repo = testRepository(prefs = prefs)

        repo.start()

        assertEquals(listOf(".otro.md.dotmark-tmp", "bujo.md", "notas.dotmark-tmp"), names())
        assertTrue(repo.state.value is RepositoryState.Loaded)
    }

    @Test
    fun switchDeletesNewActiveTemp() = runBlocking {
        put("bujo.md")
        put("otro.md")
        put(".bujo.md.dotmark-tmp", "belongs to the file we leave")
        put(".otro.md.dotmark-tmp", "orphan of the new active file")
        val repo = testRepository()

        repo.setActiveFile(dir().resolve("otro.md").toString())

        assertEquals(listOf(".bujo.md.dotmark-tmp", "bujo.md", "otro.md"), names())
        assertTrue(repo.state.value is RepositoryState.Loaded)
    }

    @Test
    fun noPermissionNoCleanup() = runBlocking {
        put("bujo.md")
        put(".bujo.md.dotmark-tmp", "orphan")
        val prefs = InMemoryPreferencesStore()
        prefs.useFile(dir().resolve("bujo.md").toString())
        val repo = testRepository(prefs = prefs, permission = PermissionChecker { false })

        repo.start()

        assertEquals(RepositoryState.NoPermission, repo.state.value)
        assertEquals(listOf(".bujo.md.dotmark-tmp", "bujo.md"), names())
    }

    @Test
    fun missingTempIsFine() = runBlocking {
        put("bujo.md")
        val prefs = InMemoryPreferencesStore()
        prefs.useFile(dir().resolve("bujo.md").toString())
        val repo = testRepository(prefs = prefs)

        repo.start()

        assertTrue(repo.state.value is RepositoryState.Loaded)
        assertEquals(listOf("bujo.md"), names())
    }
}
