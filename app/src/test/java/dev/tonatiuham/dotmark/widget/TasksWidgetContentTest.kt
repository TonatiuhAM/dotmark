package dev.tonatiuham.dotmark.widget

import android.appwidget.AppWidgetHostView
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import kotlinx.coroutines.runBlocking
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.AndroidResourceImageProvider
import androidx.glance.Emittable
import androidx.glance.EmittableImage
import androidx.glance.action.Action
import androidx.glance.action.ActionModifier
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.RunCallbackAction
import androidx.glance.appwidget.action.StartActivityIntentAction
import androidx.glance.appwidget.testing.unit.GlanceAppWidgetUnitTest
import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.testing.GlanceNodeMatcher
import androidx.glance.testing.unit.MappedNode
import androidx.glance.testing.unit.hasAnyDescendant
import androidx.glance.testing.unit.hasContentDescriptionEqualTo
import androidx.glance.testing.unit.hasText
import androidx.glance.testing.unit.hasTextEqualTo
import androidx.glance.testing.unit.assertHasNoClickAction
import dev.tonatiuham.dotmark.R
import dev.tonatiuham.dotmark.domain.UseCaseFixture
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.WidgetMessage
import dev.tonatiuham.dotmark.domain.projection.WidgetSnapshot
import dev.tonatiuham.dotmark.domain.projection.WidgetTaskRef
import dev.tonatiuham.dotmark.domain.projection.WidgetTasks
import dev.tonatiuham.dotmark.domain.settings.AppSettings
import dev.tonatiuham.dotmark.ui.components.DESCRIPTION_MARK_DONE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * The widget's Glance content (spec 12 §2 to §4, ADR-258, UI-SPEC "Screens and Layout Contract", "Copywriting Contract"
 * and its TalkBack table): the rows over a real repository's Loaded model, the Compact and Regular layouts, the "+",
 * «+N más» and the taps, each of which must open the app through a [WidgetRequest] intent. Synthetic journal in a temp
 * folder only.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TasksWidgetContentTest {
    @get:Rule val folder = TemporaryFolder()

    private val regular = DpSize(180.dp, 110.dp)
    private val compact = DpSize(110.dp, 110.dp)
    private val tall = DpSize(110.dp, 180.dp)

    private fun d(day: Int): String = dayHeading(LocalDate.of(2026, 12, day))

    private fun snapshotOf(vararg lines: String): WidgetSnapshot.Tasks =
        WidgetTasks.contentOf(UseCaseFixture(folder, listOf("# 2026", "") + lines).repository.state.value, showNotes = true, today = LocalDate.of(2026, 12, 2))
            as WidgetSnapshot.Tasks

    /** A day of [count] first-level open tasks named t1, t2, …, with nothing else. */
    private fun tasks(count: Int): WidgetSnapshot.Tasks =
        snapshotOf(d(2), *Array(count) { "- [ ] t${it + 1}" })

    /** Three rows: two open subtasks and a tag, one open subtask, nothing. */
    private val withSubtasks
        get() = snapshotOf(
            d(2),
            "- [ ] \$trabajo: llamar a Ana", "\t- [ ] a", "\t- [x] hecha", "\t- [ ] b",
            "- [ ] una sub", "\t- [ ] c",
            "- [ ] sola",
        )

    private fun render(
        size: DpSize,
        snapshot: WidgetSnapshot,
        ticking: Set<String> = emptySet(),
        block: GlanceAppWidgetUnitTest.() -> Unit,
    ) = runGlanceAppWidgetUnitTest {
        setContext(RuntimeEnvironment.getApplication())
        setAppWidgetSize(size)
        provideComposable { WidgetContent(snapshot, WidgetPalette.of(AppSettings()), ticking) }
        block()
    }

    /** The request a node's start-activity action carries, or null when it has none. */
    private fun requestOf(emittable: Emittable): WidgetRequest? {
        val action = emittable.modifier.foldIn<Action?>(null) { found, element -> found ?: (element as? ActionModifier)?.action }
        return (action as? StartActivityIntentAction)?.intent?.toWidgetRequest()
    }

    private fun opening(request: WidgetRequest) =
        GlanceNodeMatcher<MappedNode>("opens $request") { requestOf(it.value.emittable) == request }

    private val opensSomething = GlanceNodeMatcher<MappedNode>("opens a request") { requestOf(it.value.emittable) != null }

    /** The reference a node's run-callback action hands to [TickCallback], or null when it has no such action. */
    private fun tickOf(emittable: Emittable): WidgetTaskRef? {
        val action = emittable.modifier.foldIn<Action?>(null) { found, element -> found ?: (element as? ActionModifier)?.action }
        val run = action as? RunCallbackAction ?: return null
        if (run.callbackClass != TickCallback::class.java) return null
        return run.parameters[TickCallback.RefKey]?.let(WidgetTaskRef::decode)
    }

    private fun ticks(ref: WidgetTaskRef) = GlanceNodeMatcher<MappedNode>("ticks ${ref.key}") { tickOf(it.value.emittable) == ref }

    private val ticksSomething = GlanceNodeMatcher<MappedNode>("ticks a task") { tickOf(it.value.emittable) != null }

    /** An image of the drawable [res], with [tinted] saying whether it has a colour filter. */
    private fun image(res: Int, tinted: Boolean) = GlanceNodeMatcher<MappedNode>("image $res, tinted $tinted") {
        val image = it.value.emittable as? EmittableImage
        (image?.provider as? AndroidResourceImageProvider)?.resId == res && (image.colorFilterParams != null) == tinted
    }

    @Test
    fun theContentOfALoadedModelShowsEveryWidgetRowAndNoSubtaskOrDoneTask() {
        val fixture = UseCaseFixture(
            folder,
            listOf(
                "# 2026", "",
                d(1), "- [ ] primera", "- [x] terminada", "\t- [ ] sub de la terminada",
                d(2), "- [ ] segunda", "\t- [ ] subtarea de la segunda", "- nota del día",
            ),
        )
        val snapshot = WidgetTasks.contentOf(fixture.repository.state.value, showNotes = true, today = LocalDate.of(2026, 12, 2))

        runGlanceAppWidgetUnitTest {
            setContext(RuntimeEnvironment.getApplication())
            setAppWidgetSize(DpSize(180.dp, 110.dp))
            provideComposable { WidgetContent(snapshot, WidgetPalette.of(AppSettings())) }

            for (text in listOf("segunda", "primera")) onNode(hasTextEqualTo(text)).assertExists()
            for (text in listOf("subtarea de la segunda", "terminada", "sub de la terminada", "nota del día")) {
                onNode(hasTextEqualTo(text)).assertDoesNotExist()
            }
        }
    }

    @Test
    fun inRegularARowShowsItsTextItsTagsAndItsOpenSubtaskCounter() = render(regular, withSubtasks) {
        for (text in listOf("llamar a Ana", "TRABAJO", "2 subtareas", "una sub", "1 subtarea", "sola")) {
            onNode(hasTextEqualTo(text)).assertExists()
        }
        // Two counters only: a row with no open subtask has none.
        onAllNodes(hasText("subtarea")).assertCountEquals(2)
        onNode(hasContentDescriptionEqualTo("llamar a Ana, Pendiente, TRABAJO, 2 subtareas")).assertExists()
        onNode(hasContentDescriptionEqualTo("una sub, Pendiente, 1 subtarea")).assertExists()
        onNode(hasContentDescriptionEqualTo("sola, Pendiente")).assertExists()
    }

    @Test
    fun inCompactARowShowsItsTextOnly() = render(compact, withSubtasks) {
        for (text in listOf("llamar a Ana", "una sub", "sola")) onNode(hasTextEqualTo(text)).assertExists()
        onNode(hasTextEqualTo("TRABAJO")).assertDoesNotExist()
        onAllNodes(hasText("subtarea")).assertCountEquals(0)
        onNode(hasContentDescriptionEqualTo("llamar a Ana, Pendiente")).assertExists()
        onNode(hasContentDescriptionEqualTo("una sub, Pendiente")).assertExists()
        onNode(hasContentDescriptionEqualTo("llamar a Ana, Pendiente, TRABAJO, 2 subtareas")).assertDoesNotExist()
    }

    @Test
    fun aTallWidgetHasTheRegularLayout() = render(tall, withSubtasks) {
        onNode(hasTextEqualTo("TRABAJO")).assertExists()
        onNode(hasTextEqualTo("2 subtareas")).assertExists()
        onNode(hasContentDescriptionEqualTo("llamar a Ana, Pendiente, TRABAJO, 2 subtareas")).assertExists()
    }

    @Test
    fun withEightTasksFiveRowsShowAndThenPlusThreeMore() = render(regular, tasks(8)) {
        onAllNodes(hasContentDescriptionEqualTo("Marcar como hecha")).assertCountEquals(5)
        for (n in 1..5) onNode(hasTextEqualTo("t$n")).assertExists()
        for (n in 6..8) onNode(hasTextEqualTo("t$n")).assertDoesNotExist()
        onNode(hasTextEqualTo("+3 más")).assertExists()
        onNode(hasContentDescriptionEqualTo("Ver 3 pendientes más")).assertExists()
            .assert(opening(WidgetRequest.Pending))
    }

    @Test
    fun withSixTasksTheLastLineIsPlusOneMore() = render(compact, tasks(6)) {
        onNode(hasTextEqualTo("+1 más")).assertExists()
        onNode(hasContentDescriptionEqualTo("Ver 1 pendiente más")).assertExists().assert(opening(WidgetRequest.Pending))
    }

    @Test
    fun withFiveTasksThereIsNoMoreLine() = render(regular, tasks(5)) {
        onAllNodes(hasContentDescriptionEqualTo("Marcar como hecha")).assertCountEquals(5)
        onAllNodes(hasText("más")).assertCountEquals(0)
        onAllNodes(opening(WidgetRequest.Pending)).assertCountEquals(0)
    }

    @Test
    fun thePlusOpensCreateEachRowOpensItsTaskAndTheRingOpensNothing() {
        val snapshot = withSubtasks
        val regularDescriptions = listOf("llamar a Ana, Pendiente, TRABAJO, 2 subtareas", "una sub, Pendiente, 1 subtarea", "sola, Pendiente")
        for (size in listOf(regular, compact)) render(size, snapshot) {
            onNode(hasContentDescriptionEqualTo("Agregar")).assertExists().assert(opening(WidgetRequest.Create))
            snapshot.rows.forEachIndexed { i, row ->
                val description = if (size == compact) "${row.text}, Pendiente" else regularDescriptions[i]
                onNode(hasContentDescriptionEqualTo(description)).assertExists().assert(opening(WidgetRequest.Task(row.key)))
                // The row's target is outside the circle target.
                onNode(opening(WidgetRequest.Task(row.key)).and(hasAnyDescendant(hasContentDescriptionEqualTo("Marcar como hecha"))))
                    .assertDoesNotExist()
            }
            onAllNodes(opening(WidgetRequest.Task(snapshot.rows.first().key))).assertCountEquals(1)
            val rings = onAllNodes(hasContentDescriptionEqualTo("Marcar como hecha"))
            rings.assertCountEquals(snapshot.rows.size)
            onAllNodes(hasContentDescriptionEqualTo("Marcar como hecha").and(opensSomething)).assertCountEquals(0)
        }
    }

    @Test
    fun compactIsTwoByTwoAndAnyLargerSizeIsRegular() {
        assertTrue(WidgetSizes.isCompact(DpSize(110.dp, 110.dp)))
        for (size in listOf(DpSize(180.dp, 110.dp), DpSize(110.dp, 180.dp), DpSize(250.dp, 250.dp), DpSize(400.dp, 110.dp), DpSize(110.dp, 400.dp))) {
            assertFalse("$size", WidgetSizes.isCompact(size))
        }
        assertEquals(
            setOf(WidgetSizes.Compact, WidgetSizes.RegularWide, WidgetSizes.RegularTall),
            (TasksWidget().sizeMode as? SizeMode.Responsive)?.sizes,
        )
    }

    @Test
    fun loadingShowsThePlusAndNoText() {
        for (size in listOf(regular, compact)) render(size, WidgetSnapshot.Loading) {
            onNode(hasContentDescriptionEqualTo("Agregar")).assertExists().assert(opening(WidgetRequest.Create))
            onAllNodes(hasText("")).assertCountEquals(0)
            onAllNodes(hasContentDescriptionEqualTo("Marcar como hecha")).assertCountEquals(0)
        }
    }

    /** No first-level open task: a done one, a note, and a done task whose subtask is still open. */
    private val empty
        get() = snapshotOf(d(2), "- [x] hecha", "- nota", "- [x] \$trabajo: hecha con sub", "\t- [ ] sub")

    @Test
    fun withNoOpenTaskThePlusAndTheEmptyStateShow() {
        val snapshot = empty
        assertEquals(0, snapshot.rows.size)
        for (size in listOf(regular, compact)) render(size, snapshot) {
            onNode(hasContentDescriptionEqualTo("Agregar")).assertExists().assert(opening(WidgetRequest.Create))
            onNode(hasTextEqualTo("No tienes tareas pendientes")).assertExists().assertHasNoClickAction()
            onNode(hasTextEqualTo("Toca + para agregar una.")).assertExists().assertHasNoClickAction()
            onAllNodes(hasText("")).assertCountEquals(2)
        }
    }

    @Test
    fun withNoOpenTaskAClickOnThePanelOpensPendientesAndThePlusStillOpensCreate() {
        // ADR-260: the panel, anywhere outside the "+", opens Pendientes with no highlight; the "+" keeps its own action.
        for (size in listOf(regular, compact)) render(size, empty) {
            onNode(opening(WidgetRequest.Pending)).assertExists()
                .assert(hasAnyDescendant(hasTextEqualTo("No tienes tareas pendientes")))
                .assert(hasAnyDescendant(hasTextEqualTo("Toca + para agregar una.")))
            onAllNodes(opening(WidgetRequest.Pending)).assertCountEquals(1)
            onNode(hasContentDescriptionEqualTo("Agregar")).assertExists().assert(opening(WidgetRequest.Create))
            onAllNodes(opening(WidgetRequest.Create)).assertCountEquals(1)
            onAllNodes(opening(WidgetRequest.Open)).assertCountEquals(0)
            onAllNodes(opensSomething).assertCountEquals(2)
        }
    }

    /** The target a laid-out view is in: itself or its nearest ancestor with a click action. */
    private fun View.target(size: DpSize): View {
        var v: View = this
        while (!v.hasOnClickListeners()) v = v.parent as? View ?: error("$size: $this is in no target")
        return v
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun withNoOpenTaskThePendientesTargetFillsTheWidgetAndThePlusSitsOnItWithItsOwnTarget() {
        for (size in listOf(regular, compact)) {
            val host = laidOut(size, empty)
            val widget = Rect(0, 0, host.width, host.height)
            val panel = host.textViews().single { it.text.toString() == "No tienes tareas pendientes" }.target(size)
            val bounds = panel.boundsIn(host)
            assertEquals("$size: the empty state's target $bounds is the whole widget $widget", widget, bounds)
            // Glance puts the click on a frame around the "+"'s view, which carries the description.
            val plus = host.withDescription("Agregar").single().target(size)
            assertTrue("$size: the + has its own target, not the panel's", plus !== panel)
            assertTrue("$size: the + ${plus.boundsIn(host)} is on the panel $bounds", bounds.contains(plus.boundsIn(host)))
        }
    }

    @Test
    fun eachMessageShowsItsTextAndAbrirDotmarkWithNoPlusAndTheWholeWidgetOpensTheApp() {
        val messages = mapOf(
            WidgetMessage.NO_FILE to "Elige tu archivo .md para ver tus pendientes",
            WidgetMessage.NO_PERMISSION to "Falta el acceso a los archivos",
            WidgetMessage.NOT_FOUND to "No se encontró el archivo",
            WidgetMessage.READ_FAILED to "No se pudo leer el archivo",
            WidgetMessage.READ_ONLY to "El archivo solo se puede leer",
        )
        assertEquals(WidgetMessage.entries.toSet(), messages.keys)
        for ((kind, message) in messages) for (size in listOf(regular, compact)) render(size, WidgetSnapshot.Message(kind)) {
            onNode(hasTextEqualTo(message)).assertExists()
            onNode(hasTextEqualTo("Abrir dotmark")).assertExists()
            onAllNodes(hasText("")).assertCountEquals(2)
            onNode(hasContentDescriptionEqualTo("Agregar")).assertDoesNotExist()
            onNode(hasContentDescriptionEqualTo("$message. Abrir dotmark")).assertExists()
                .assert(opening(WidgetRequest.Open))
                .assert(hasAnyDescendant(hasTextEqualTo(message)))
            onAllNodes(opensSomething).assertCountEquals(1)
        }
    }

    // ---- the tick (WID-02, D-08, UI-SPEC "Tap the circle", P-7, P-15) ----

    @Test
    fun eachRingTicksItsOwnRow() {
        val snapshot = withSubtasks
        for (size in listOf(regular, compact)) render(size, snapshot) {
            snapshot.rows.forEach { row ->
                onNode(hasContentDescriptionEqualTo(DESCRIPTION_MARK_DONE).and(ticks(row.ref))).assertExists()
                onAllNodes(ticks(row.ref)).assertCountEquals(1)
            }
            onAllNodes(ticksSomething).assertCountEquals(snapshot.rows.size)
            onAllNodes(ticksSomething.and(opensSomething)).assertCountEquals(0)
        }
    }

    @Test
    fun twoRowsCarryTheirOwnReferences() {
        val snapshot = snapshotOf(d(2), "- [ ] igual", "- [ ] igual")
        val (first, second) = snapshot.rows
        assertTrue("two identical lines, two references", first.ref != second.ref)
        render(regular, snapshot) {
            onAllNodes(ticks(first.ref)).assertCountEquals(1)
            onAllNodes(ticks(second.ref)).assertCountEquals(1)
        }
    }

    @Test
    fun aRowBeingTickedShowsTheDoneGlyphAndItsCircleTakesNoTap() {
        val snapshot = withSubtasks
        val ticked = snapshot.rows.first()
        for (size in listOf(regular, compact)) render(size, snapshot, ticking = setOf(ticked.key)) {
            onNode(hasContentDescriptionEqualTo("Hecha")).assertExists().assertHasNoClickAction()
            onNode(hasContentDescriptionEqualTo("Hecha").and(hasAnyDescendant(image(R.drawable.widget_circle_done, tinted = false))))
                .assertExists()
            onAllNodes(image(R.drawable.widget_circle_done, tinted = false)).assertCountEquals(1)
            onAllNodes(image(R.drawable.widget_circle_outline, tinted = true)).assertCountEquals(snapshot.rows.size - 1)
            onAllNodes(ticks(ticked.ref)).assertCountEquals(0)
            onAllNodes(ticksSomething).assertCountEquals(snapshot.rows.size - 1)
            onAllNodes(hasContentDescriptionEqualTo(DESCRIPTION_MARK_DONE)).assertCountEquals(snapshot.rows.size - 1)
            // Its row still opens the task, and reads as before: only the circle changes (UI-SPEC R-2).
            val description = if (size == compact) "${ticked.text}, Pendiente" else "llamar a Ana, Pendiente, TRABAJO, 2 subtareas"
            onNode(hasContentDescriptionEqualTo(description)).assertExists().assert(opening(WidgetRequest.Task(ticked.key)))
        }
    }

    /**
     * The views the launcher builds from the content, laid out at [size]: the RemoteViews Glance makes, applied in an
     * [AppWidgetHostView] as a launcher does (the list adapter is only set under one).
     */
    @OptIn(ExperimentalGlanceRemoteViewsApi::class)
    private fun laidOut(size: DpSize, snapshot: WidgetSnapshot): View {
        val context = RuntimeEnvironment.getApplication()
        val views = runBlocking {
            GlanceRemoteViews().compose(context, size) { WidgetContent(snapshot, WidgetPalette.of(AppSettings())) }.remoteViews
        }
        val density = context.resources.displayMetrics.density
        val width = (size.width.value * density).toInt()
        val height = (size.height.value * density).toInt()
        val host = AppWidgetHostView(context).apply { setPadding(0, 0, 0, 0) }
        host.addView(views.apply(context, host), FrameLayout.LayoutParams(width, height))
        repeat(2) {
            host.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
            )
            host.layout(0, 0, width, height)
        }
        return host
    }

    private fun View.textViews(): List<TextView> = when (this) {
        is TextView -> listOf(this)
        is ViewGroup -> (0 until childCount).flatMap { getChildAt(it).textViews() }
        else -> emptyList()
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun inRegularThePillsAndTheCounterGetTheirFullHeightInTheRow() {
        val texts = laidOut(DpSize(250.dp, 250.dp), withSubtasks).textViews()

        for (text in listOf("llamar a Ana", "TRABAJO", "2 subtareas")) {
            val view = texts.single { it.text.toString() == text }
            assertTrue("$text is ${view.height} px high, its line ${view.lineHeight}", view.height >= view.lineHeight)
        }
    }

    // ---- the floating "+" in 2x2 (ADR-259, UI-SPEC P-3) ----

    /** Every laid-out view whose content description is [description], the TalkBack text Glance puts on its view. */
    private fun View.withDescription(description: String): List<View> {
        val own = if (contentDescription?.toString() == description) listOf(this) else emptyList()
        return own + ((this as? ViewGroup)?.let { g -> (0 until g.childCount).flatMap { g.getChildAt(it).withDescription(description) } }
            ?: emptyList())
    }

    /** Where this view is drawn inside [root], in pixels, from its own and its parents' positions and scrolls. */
    private fun View.boundsIn(root: View): Rect {
        var x = left
        var y = top
        var v: View = this
        while (v !== root) {
            val parent = v.parent as View
            x += parent.left - parent.scrollX
            y += parent.top - parent.scrollY
            v = parent
        }
        x -= root.left
        y -= root.top
        return Rect(x, y, x + width, y + height)
    }

    private fun overlaps(a: Rect, b: Rect) = a.left < b.right && b.left < a.right && a.top < b.bottom && b.top < a.bottom

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun inCompactTwoRowsFitUnderTheFloatingPlusAndTheFirstLeavesItsCornerFree() {
        val host = laidOut(compact, tasks(5))
        val widget = Rect(0, 0, host.width, host.height)
        val plus = host.withDescription("Agregar").single().boundsIn(host)
        assertTrue("the + target $plus is in the top end corner", plus.top < plus.height() && widget.right - plus.right < plus.width())

        for (n in 1..2) {
            val ring = host.withDescription(DESCRIPTION_MARK_DONE).map { it.boundsIn(host) }.sortedBy { it.top }[n - 1]
            val text = host.withDescription("t$n, Pendiente").single().boundsIn(host)
            for ((what, bounds) in listOf("ring" to ring, "text" to text)) {
                assertTrue("row $n: the $what $bounds has a height", bounds.height() > 0)
                assertTrue("row $n: the $what $bounds is inside the widget $widget", widget.contains(bounds))
            }
        }
        // The first row's circle and text never sit under the "+".
        val first = host.withDescription("t1, Pendiente").single().boundsIn(host)
        val firstRing = host.withDescription(DESCRIPTION_MARK_DONE).map { it.boundsIn(host) }.minBy { it.top }
        assertFalse("the first row's text $first is under the + $plus", overlaps(first, plus))
        assertFalse("the first row's ring $firstRing is under the + $plus", overlaps(firstRing, plus))
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun inRegularThePlusKeepsItsStripAboveTheRows() {
        for (size in listOf(regular, tall, DpSize(250.dp, 250.dp))) {
            val host = laidOut(size, tasks(3))
            val plus = host.withDescription("Agregar").single().boundsIn(host)
            // The rows the list laid out: the first, and as many more as the size shows (three at 250 x 250).
            val texts = (1..3).mapNotNull { host.withDescription("t$it, Pendiente").singleOrNull()?.boundsIn(host) }
            assertTrue("$size: the first row is laid out", host.withDescription("t1, Pendiente").size == 1)
            if (size == DpSize(250.dp, 250.dp)) assertEquals("$size: rows laid out", 3, texts.size)
            val rings = host.withDescription(DESCRIPTION_MARK_DONE).map { it.boundsIn(host) }
            assertTrue("$size: the first row ${texts.first()} is below the + $plus", texts.first().top >= plus.bottom)
            for (r in rings) assertTrue("$size: the ring $r is below the + $plus", r.top >= plus.bottom)
            // Every row is as wide as the others: no row leaves room for the "+".
            assertEquals("$size: the rows' ends", 1, texts.map { it.right }.toSet().size)
        }
    }
}
