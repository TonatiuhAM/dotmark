package dev.tonatiuham.dotmark.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.tonatiuham.dotmark.data.ByteDiff
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

/** Tracer: a tap on the circle of a pending task writes exactly one `[x]` into a real temp file. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TracerEndToEndTest {
    @get:Rule val rule = createComposeRule()
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun tappingTheCircleWritesOneStateCharacter() {
        val file: File = folder.newFile("bujo.md")
        val original = listOf("# 2026", "", dayHeading(LocalDate.of(2026, 12, 1)), "- [ ] a", "- [ ] b")
            .joinToString("\n", postfix = "\n")
            .toByteArray(Charsets.UTF_8)
        file.writeBytes(original)

        val preferences = InMemoryPreferencesStore()
        val repository = testRepository(prefs = preferences, watcher = FakeFileWatcher())
        runBlocking { repository.setActiveFile(file.absolutePath) }
        val container = AppContainer(repository, preferences, PermissionChecker { true }, Clock { LocalDate.of(2026, 12, 2) })
        val viewModel = AppViewModel(container)

        rule.setContent { AppRoot(viewModel) }
        rule.waitUntil(5_000) { rule.onAllNodesWithText("a").fetchSemanticsNodes().isNotEmpty() }

        // Row "a" comes first (same day, file order).
        rule.onAllNodesWithContentDescription("Marcar como hecha")[0].performClick()
        rule.waitUntil(5_000) { !file.readBytes().contentEquals(original) }
        // "a" leaves the pending rows and moves to the recent-done block (VIEW-01): one circle marks done ("b"), one
        // marks pending ("a").
        rule.waitUntil(5_000) { rule.onAllNodesWithContentDescription("Marcar como hecha").fetchSemanticsNodes().size == 1 }

        val after = file.readBytes()
        val diff = ByteDiff.diff(original, after)
        assertEquals(1, diff.removed.size)
        assertEquals(1, diff.added.size)
        val oldLine = ByteDiff.lines(original)[diff.removed.single()]
        val newLine = ByteDiff.lines(after)[diff.added.single()]
        assertEquals(oldLine.length, newLine.length)
        val changed = oldLine.indices.filter { oldLine[it] != newLine[it] }
        assertEquals(1, changed.size)
        assertEquals(' ', oldLine[changed.single()])
        assertEquals('x', newLine[changed.single()])

        assertEquals(1, rule.onAllNodesWithContentDescription("Marcar como pendiente").fetchSemanticsNodes().size)
        rule.onNodeWithText("b").assertExists()
    }
}
