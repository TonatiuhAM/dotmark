package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.data.FileOps
import dev.tonatiuham.dotmark.data.FileRepository
import dev.tonatiuham.dotmark.data.NioFileOps
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.testRepository
import kotlinx.coroutines.runBlocking
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate

/**
 * A real temp journal wired to a repository, an undo stack and the task use cases with a fixed clock. Synthetic text
 * only (never the live journal). [lines] are joined with LF and a final newline.
 */
class UseCaseFixture(
    folder: TemporaryFolder,
    lines: List<String>,
    today: LocalDate = LocalDate.of(2026, 12, 2),
    ops: FileOps = NioFileOps(),
) {
    val file: File = File(folder.newFolder(), "bujo.md")
    val repository: FileRepository = testRepository(ops = ops)
    val undo = UndoStack()
    val useCases = TaskUseCases(repository, undo, Clock { today })

    init {
        file.writeBytes(lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8))
        runBlocking { repository.setActiveFile(file.absolutePath) }
    }

    val model: JournalModel get() = (repository.state.value as RepositoryState.Loaded).model

    /** The path the journal was opened with: the file a new entry is planned on (review CR-01). */
    val path: String get() = file.absolutePath

    /** Index of the first line equal to [text] in the model the repository holds now. */
    fun index(text: String): Int =
        model.document.lines.indexOfFirst { it.text == text }.also { check(it >= 0) { "line not found" } }

    fun bytes(): ByteArray = file.readBytes()

    fun text(): String = String(bytes(), Charsets.UTF_8)

    fun textLines(): List<String> = text().removeSuffix("\n").split("\n")

    /** An editor outside the app rewrites the file; the repository reloads it. */
    fun externalRewrite(lines: List<String>) {
        file.writeBytes(lines.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8))
        runBlocking { repository.refresh() }
    }
}
