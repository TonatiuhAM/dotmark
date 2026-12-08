package dev.tonatiuham.dotmark.ui

import android.os.Environment
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tonatiuham.dotmark.core.action.Actions
import dev.tonatiuham.dotmark.core.dates.SpanishDates
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.data.InstrumentedFiles
import dev.tonatiuham.dotmark.data.NioFileOps
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.WriteOutcome
import dev.tonatiuham.dotmark.domain.FilePathResolver
import dev.tonatiuham.dotmark.domain.PickResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate

/**
 * Assumption A5 on the Z Fold (plan 04-19, SET-02): a document id of the external-storage provider for a file in shared
 * storage resolves through [FilePathResolver] to a path the repository opens and renames in. The document id is built the
 * way the provider builds it: "primary:" plus the path relative to the primary volume's root.
 *
 * The test works inside its own `dotmark-instrumented-<UUID>` directory and deletes it afterwards (T-04-35).
 */
@RunWith(AndroidJUnit4::class)
class PickerPathInstrumentedTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var dir: Path
    private lateinit var file: Path

    private val day = LocalDate.of(2026, 12, 1)
    private val original = "# 2026\n\n${SpanishDates.formatDayHeading(day)}\n- [ ] a\n"

    @Before
    fun setUp() {
        dir = InstrumentedFiles.newDir()
        file = dir.resolve("bujo.md")
        Files.write(file, original.toByteArray(Charsets.UTF_8))
    }

    @After
    fun tearDown() {
        scope.cancel()
        InstrumentedFiles.deleteDir(dir)
    }

    /** The document id the external-storage provider gives [path]: "primary:" plus the path under the primary root. */
    private fun documentIdOf(path: Path): String =
        "primary:" + Environment.getExternalStorageDirectory().toPath().relativize(path).toString().replace('\\', '/')

    @Test
    fun aPrimaryDocumentIdResolvesToThePathTheRepositoryRenamesIn() = runBlocking {
        val result = FilePathResolver.check("com.android.externalstorage.documents", documentIdOf(file))

        assertTrue("result was $result", result is PickResult.Accepted)
        val resolved = (result as PickResult.Accepted).path
        assertEquals("the document id resolves to exactly the file's absolute path", file.toString(), resolved)

        val repo = InstrumentedFiles.repository(scope)
        repo.setActiveFile(resolved)
        assertTrue("state was ${repo.state.value}", repo.state.value is RepositoryState.Loaded)
        val outcome = repo.write(Actions.createEntry(day, NewEntryKind.TASK, "b", emptyList()), resolved)

        assertTrue("outcome was $outcome", outcome is WriteOutcome.Written)
        assertArrayEquals(
            "only the added line differs",
            (original + "- [ ] b\n").toByteArray(Charsets.UTF_8),
            Files.readAllBytes(file),
        )
        assertEquals("no temp file is left next to the file", listOf("bujo.md"), NioFileOps().list(dir))
    }

    @Test
    fun aTxtDocumentIdIsNotMarkdown() {
        val txt = dir.resolve("bujo.txt")
        Files.write(txt, original.toByteArray(Charsets.UTF_8))

        val result = FilePathResolver.check("com.android.externalstorage.documents", documentIdOf(txt))

        assertEquals(PickResult.NotMarkdown, result)
    }

    @Test
    fun aGoogleDriveAuthorityIsNotLocal() {
        val result = FilePathResolver.check("com.google.android.apps.docs.storage", documentIdOf(file))

        assertEquals(PickResult.NotLocal, result)
    }
}
