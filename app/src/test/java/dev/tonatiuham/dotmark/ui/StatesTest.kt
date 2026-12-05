package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import dev.tonatiuham.dotmark.data.FakeFileWatcher
import dev.tonatiuham.dotmark.data.FaultyFileOps
import dev.tonatiuham.dotmark.data.InMemoryPreferencesStore
import dev.tonatiuham.dotmark.data.PermissionChecker
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.data.testRepository
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.Clock
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.ui.layout.SHELL_TITLE_TAG
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicBoolean

/**
 * STATE-01 under Robolectric: the first-use screen with its two steps, the no-permission, not-found and read/write-error
 * cards, and the read-only file (no rows, banner, "+" disabled, bytes untouched). The access is a switchable fake and the
 * lifecycle moves are the ones the system makes when the user comes back from its screen.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StatesTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val folder = TemporaryFolder()

    private val today = LocalDate.of(2026, 12, 2)
    private val day1 = LocalDate.of(2026, 12, 1)
    private val preferences = InMemoryPreferencesStore()
    private val granted = AtomicBoolean(true)
    private val ops = FaultyFileOps()
    private lateinit var container: AppContainer
    private lateinit var viewModel: AppViewModel

    private fun journal(vararg lines: String): ByteArray =
        (listOf("# 2026", "", dayHeading(day1)) + lines).joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)

    private fun newFile(name: String, bytes: ByteArray): File = folder.newFile(name).also { it.writeBytes(bytes) }

    /** Builds the container over [ops], the switchable access and the in-memory preferences; the app is not composed yet. */
    private fun build() {
        val repository = testRepository(ops = ops, prefs = preferences, permission = { granted.get() }, watcher = FakeFileWatcher(), debounceMillis = 50)
        container = AppContainer(repository, preferences, PermissionChecker { granted.get() }, Clock { today })
    }

    /** Composes the app and waits until [ready] holds. */
    private fun show(ready: () -> Boolean) {
        viewModel = AppViewModel(container)
        rule.setContent { AppRoot(viewModel) }
        rule.waitUntil(5_000, ready)
    }

    private fun count(text: String): Int = rule.onAllNodesWithText(text).fetchSemanticsNodes().size

    private fun waitForText(text: String) = rule.waitUntil(5_000) { count(text) > 0 }

    private fun waitForNoText(text: String) = rule.waitUntil(5_000) { count(text) == 0 }

    private fun titleShown() = rule.onAllNodesWithTag(SHELL_TITLE_TAG).fetchSemanticsNodes().isNotEmpty()

    private fun isEnabled(text: String): Boolean = runCatching { rule.onNodeWithText(text).assertIsEnabled() }.isSuccess

    /** What the system does around the screen it opens for the user: the app leaves the foreground and comes back. */
    private fun leaveAndReturn(whileAway: () -> Unit = {}) {
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        whileAway()
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
    }

    // ---- first use ------------------------------------------------------------------------------------------------

    @Test
    fun firstUseShowsStepOneAboveStepTwoDisabledAndNoAddButton() {
        granted.set(false)
        build()
        show { count("Antes de empezar") > 0 }

        rule.onNodeWithText("Antes de empezar").assertIsDisplayed()
        assertEquals(
            "the body explains why the access is needed",
            1,
            rule.onAllNodesWithText("dotmark necesita acceso a todos los archivos", substring = true).fetchSemanticsNodes().size,
        )
        rule.onNodeWithText("Conceder acceso").assertIsEnabled()
        rule.onNodeWithText("Elegir archivo .md").assertIsNotEnabled()
        val step1 = rule.onNodeWithText("Conceder acceso").getBoundsInRoot().top
        val step2 = rule.onNodeWithText("Elegir archivo .md").getBoundsInRoot().top
        assertTrue("step 1 is above step 2", step1 < step2)
        assertEquals("no rail and no plus on a state screen", 0, rule.onAllNodesWithContentDescription("Agregar").fetchSemanticsNodes().size)
        assertEquals(0, rule.onAllNodesWithContentDescription("Configuración").fetchSemanticsNodes().size)
    }

    @Test
    fun grantingAccessAndComingBackEnablesStepTwoAndAValidPickLoadsTheFile() {
        granted.set(false)
        val file = newFile("bujo.md", journal("- [ ] tarea de prueba"))
        build()
        show { count("Antes de empezar") > 0 }
        rule.onNodeWithText("Elegir archivo .md").assertIsNotEnabled()

        leaveAndReturn { granted.set(true) }
        rule.waitUntil(5_000) { isEnabled("Elegir archivo .md") }
        rule.onNodeWithText("Conceder acceso").assertIsNotEnabled()

        rule.runOnUiThread { viewModel.onPicked("com.android.externalstorage.documents", "raw:" + file.absolutePath) }
        rule.waitUntil(5_000) { titleShown() }

        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals("Pendientes")
        waitForText("tarea de prueba")
        assertEquals(0, count("Antes de empezar"))
    }

    @Test
    fun aRefusedPickIsToldOverTheFirstUseScreenAndTheStateStays() {
        build()
        show { count("Antes de empezar") > 0 }

        rule.runOnUiThread { viewModel.onPicked("com.android.externalstorage.documents", "primary:notas.txt") }

        waitForText("Elige un archivo .md.")
        rule.onNodeWithText("Antes de empezar").assertIsDisplayed()
        assertEquals(RepositoryState.NoFile, container.repository.state.value)
    }

    // ---- no permission ---------------------------------------------------------------------------------------------

    @Test
    fun revokedAccessShowsTheNoPermissionCardAndGrantingItAgainShowsTheListWithoutARestart() {
        val file = newFile("bujo.md", journal("- [ ] tarea de prueba"))
        build()
        runBlocking { container.repository.setActiveFile(file.absolutePath) }
        show { titleShown() }
        waitForText("tarea de prueba")

        leaveAndReturn { granted.set(false) }
        waitForText("Falta el acceso a los archivos")
        rule.onNodeWithText("Se revocó el acceso a todos los archivos. Concédelo de nuevo para seguir usando tu archivo.").assertIsDisplayed()
        rule.onNodeWithText("Conceder acceso").assertIsEnabled()
        assertEquals("no rail and no plus", 0, rule.onAllNodesWithContentDescription("Agregar").fetchSemanticsNodes().size)

        leaveAndReturn { granted.set(true) }
        waitForText("tarea de prueba")
        assertEquals(0, count("Falta el acceso a los archivos"))
    }

    // ---- file not found --------------------------------------------------------------------------------------------

    @Test
    fun aDeletedFileShowsNotFoundWithTheAvailableRecentsAndTappingOneLoadsIt() {
        val other = newFile("otra.md", journal("- [ ] de la otra"))
        val active = newFile("bujo.md", journal("- [ ] de la activa"))
        build()
        runBlocking {
            container.repository.setActiveFile(other.absolutePath)
            container.repository.setActiveFile(active.absolutePath)
        }
        show { titleShown() }
        waitForText("de la activa")

        active.delete()
        runBlocking { container.repository.refresh() }

        waitForText("No se encontró el archivo")
        rule.onNodeWithText("El archivo activo se movió o se borró. Elige otro o uno reciente.").assertIsDisplayed()
        rule.onNodeWithText("Elegir otro").assertIsEnabled()
        rule.onNodeWithTag("stateRecent:" + other.absolutePath).assertIsDisplayed()
        assertEquals("the deleted file is not offered as a recent", 0, rule.onAllNodesWithTag("stateRecent:" + active.absolutePath).fetchSemanticsNodes().size)

        rule.onNodeWithTag("stateRecent:" + other.absolutePath).performClick()

        waitForText("de la otra")
        assertEquals(0, count("No se encontró el archivo"))
    }

    // ---- read or write error ---------------------------------------------------------------------------------------

    @Test
    fun anUnreadableFileShowsReintentarWhichOnlyRereadsAndRecoversOnceTheFaultIsGone() {
        val bytes = journal("- [ ] tarea de prueba")
        val file = newFile("bujo.md", bytes)
        build()
        runBlocking { container.repository.setActiveFile(file.absolutePath) }
        show { titleShown() }
        waitForText("tarea de prueba")

        ops.failRead = IOException("injected: read")
        runBlocking { container.repository.refresh() }
        waitForText("No se pudo leer o escribir el archivo. Revisa que siga ahí.")
        assertEquals("a read error has no heading", 0, count("No se encontró el archivo"))

        val readsBefore = ops.reads
        val writesBefore = ops.writes
        repeat(3) { round ->
            rule.onNodeWithText("Reintentar").performClick()
            rule.waitUntil(5_000) { ops.reads == readsBefore + round + 1 }
        }
        rule.waitForIdle()
        assertEquals("each tap reads once", readsBefore + 3, ops.reads)
        assertEquals("a retry never writes", writesBefore, ops.writes)
        assertArrayEquals(bytes, file.readBytes())
        rule.onNodeWithText("Reintentar").assertIsDisplayed()

        ops.failRead = null
        rule.onNodeWithText("Reintentar").performClick()

        waitForText("tarea de prueba")
        assertEquals("the list shows once", 1, count("tarea de prueba"))
        assertEquals(0, count("Reintentar"))
    }

    // ---- read-only -------------------------------------------------------------------------------------------------

    @Test
    fun aFileThatIsNotUtf8ShowsTheBannerNoRowsAndADisabledPlusThatWritesNothing() {
        // "café" in ISO-8859-1: the byte 0xE9 is not valid UTF-8.
        val bytes = ("# 2026\n\n" + dayHeading(day1) + "\n- [ ] caf").toByteArray(Charsets.UTF_8) + byteArrayOf(0xE9.toByte(), '\n'.code.toByte())
        val file = newFile("bujo.md", bytes)
        val filesBefore = folder.root.list()!!.sorted()
        build()
        runBlocking { container.repository.setActiveFile(file.absolutePath) }
        show { titleShown() }

        waitForText("El archivo no está en UTF-8, así que solo se puede leer. dotmark no lo modificará.")
        rule.onNodeWithTag(SHELL_TITLE_TAG).assertTextEquals("Pendientes")
        assertEquals("no garbled entry", 0, count("caf"))
        assertEquals("no empty-list copy that invites to add", 0, count("No tienes tareas pendientes"))
        rule.onNodeWithContentDescription("Agregar").assertIsNotEnabled()

        rule.onNodeWithContentDescription("Agregar").performClick()
        rule.waitForIdle()

        assertNull("the composer did not open", viewModel.composer.value)
        assertEquals(0, count("Agregar tarea"))
        assertEquals("nothing was written", 0, ops.writes)
        assertArrayEquals("the bytes are unchanged", bytes, file.readBytes())
        assertEquals("no temp file was left", filesBefore, folder.root.list()!!.sorted())
        assertTrue(container.repository.state.value is RepositoryState.ReadOnly)
    }
}
