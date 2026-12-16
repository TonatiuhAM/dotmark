package dev.tonatiuham.dotmark.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.GlanceAppWidgetManager
import dev.tonatiuham.dotmark.DotmarkApp
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.UseCaseResult
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.WidgetSnapshot
import dev.tonatiuham.dotmark.domain.projection.WidgetTaskRef
import dev.tonatiuham.dotmark.domain.projection.WidgetTasks
import dev.tonatiuham.dotmark.ui.AllFilesAccessEnvironment
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

/**
 * The widget is drawn when the app asks for it, not whenever Glance gets to it (WID-02, WID-03, spec 12 §3 and §4, UI-SPEC
 * P-7; plan 06-08 device check). On the Z Fold, a widget update returned before anything was drawn, and drew nothing at all
 * while Glance's session job, stopped by the system, waited in WorkManager: a tick wrote the file, the widget kept the task
 * for half a minute, and the done glyph never showed. Here a widget is placed in Robolectric's AppWidgetManager, which
 * applies the views the app hands it, as a launcher does, and each case reads what it shows the moment a draw returns. The
 * app's own container, over a synthetic journal in a temp folder.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], shadows = [AllFilesAccessEnvironment::class])
class WidgetDrawTest {
    @get:Rule val folder = TemporaryFolder()

    private val app = RuntimeEnvironment.getApplication() as DotmarkApp
    private val today = LocalDate.now()
    private lateinit var journal: File

    /** What a placed widget shows: its texts and its content descriptions. */
    private data class Shown(val texts: List<String>, val descriptions: List<String>)

    /** The app's container, its active file a journal of [entries] under today's heading. */
    private fun opened(vararg entries: String): AppContainer {
        journal = File(folder.newFolder(), "bujo.md")
        journal.writeText((listOf("# ${today.year}", "", dayHeading(today)) + entries).joinToString("\n", postfix = "\n"))
        return app.container.also { runBlocking { it.repository.setActiveFile(journal.absolutePath) } }
    }

    /**
     * A widget on the home screen, bound to the app's receiver as a launcher binds it. Every update is applied to fresh
     * views: Robolectric applies an update in place by calling `RemoteViews.reapply` itself, and that leaves the list's
     * old items in its adapter (checked: same adapter, old count), where a launcher's host gives the list the new ones.
     */
    private fun placed(): Int {
        val launcher = shadowOf(AppWidgetManager.getInstance(app))
        launcher.addBoundWidget(WIDGET, AppWidgetProviderInfo().apply { provider = ComponentName(app, TasksWidgetReceiver::class.java) })
        launcher.setAlwaysRecreateViewsDuringUpdate(true)
        return WIDGET
    }

    private fun View.all(): List<View> = when (this) {
        is ViewGroup -> listOf(this) + (0 until childCount).flatMap { getChildAt(it).all() }
        else -> listOf(this)
    }

    private fun exactly(px: Int) = View.MeasureSpec.makeMeasureSpec(px, View.MeasureSpec.EXACTLY)

    /** What the placed widget shows right now, laid out as a launcher lays it out, or null when nothing was ever drawn. */
    private fun shownNow(): Shown? {
        val root = shadowOf(AppWidgetManager.getInstance(app)).getViewFor(WIDGET) ?: return null
        repeat(2) {
            root.measure(exactly(SIDE), exactly(SIDE))
            root.layout(0, 0, SIDE, SIDE)
        }
        val views = root.all()
        return Shown(views.filterIsInstance<TextView>().map { it.text.toString() }, views.mapNotNull { it.contentDescription?.toString() })
    }

    private fun shown(): Shown = shownNow().also { assertNotNull("nothing is drawn on the widget", it) }!!

    private fun loaded(container: AppContainer) = (container.repository.state.value as RepositoryState.Loaded).model

    private fun index(container: AppContainer, line: String): Int =
        loaded(container).document.lines.indexOfFirst { it.text == line }.also { check(it >= 0) { "no line $line" } }

    /** The reference the widget's row for [text] carries, with the stored "mostrar notas", as the widget draws it. */
    private fun refOf(container: AppContainer, text: String): WidgetTaskRef {
        val showNotes = runBlocking { container.preferences.settings().first().showNotes }
        val content = WidgetTasks.contentOf(container.repository.state.value, showNotes, today) as WidgetSnapshot.Tasks
        return content.rows.single { it.text == text }.ref
    }

    @Test
    fun whenADrawReturnsThePlacedWidgetShowsTheFileAsItIsThen() {
        val container = opened("- [ ] alfa", "- [ ] beta")
        placed()

        runBlocking { container.widgetUpdater.refresh() }
        assertEquals(listOf("alfa", "beta"), shown().texts)

        // The file changes (the app ticks «alfa»): the next draw shows it as soon as it returns.
        val result = runBlocking { container.taskUseCases.toggleDone(loaded(container), index(container, "- [ ] alfa")) }
        assertTrue("the tick was written: $result", result is UseCaseResult.Done)
        runBlocking { container.widgetUpdater.refresh() }
        assertEquals(listOf("beta"), shown().texts)
    }

    @Test
    fun aTickHasDrawnTheDoneGlyphBeforeItWritesAndTheWidgetWithoutTheTaskWhenItEnds() {
        val container = opened("- [ ] alfa", "- [ ] beta")
        placed()
        val before = journal.readBytes()
        val drawn = ArrayList<Pair<Shown?, ByteArray>>()

        val outcome = runBlocking {
            WidgetTick.run(container, refOf(container, "beta"), render = {
                container.widgetUpdater.refresh()
                drawn += shownNow() to journal.readBytes()
            })
        }

        assertEquals(WidgetTickOutcome.WRITTEN, outcome)
        assertEquals(2, drawn.size)
        val (first, fileThen) = drawn[0]
        assertNotNull("the first render drew nothing", first)
        assertArrayEquals("the first render was drawn before the write", before, fileThen)
        assertEquals(listOf("alfa", "beta"), first!!.texts)
        assertEquals("one circle shows the done glyph: $first", 1, first.descriptions.count { it == "Hecha" })
        val (last, fileAtEnd) = drawn[1]
        assertNotNull("the final render drew nothing", last)
        assertEquals(listOf("alfa"), last!!.texts)
        assertEquals(0, last.descriptions.count { it == "Hecha" })
        assertTrue("beta is done in the file", String(fileAtEnd, Charsets.UTF_8).contains("- [x] beta\n"))
    }

    @Test
    fun aTapOnTheCircleTicksTheTaskAndTheWidgetNoLongerShowsItWhenTheTapEnds() {
        val container = opened("- [ ] alfa", "- [ ] beta")
        val id = placed()
        val ref = refOf(container, "beta")

        runBlocking {
            TickCallback().onAction(app, GlanceAppWidgetManager(app).getGlanceIdBy(id), actionParametersOf(TickCallback.RefKey to ref.encode()))
        }

        assertTrue("beta is done in the file", journal.readText().contains("- [x] beta\n"))
        assertEquals(listOf("alfa"), shown().texts)
    }

    private companion object {
        const val WIDGET = 7

        /** The side, in px, the widget is laid out at. */
        const val SIDE = 600
    }
}
