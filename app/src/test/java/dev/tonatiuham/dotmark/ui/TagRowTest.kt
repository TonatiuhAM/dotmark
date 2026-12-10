package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.tags.tagAccent
import dev.tonatiuham.dotmark.ui.components.TagPillKind
import dev.tonatiuham.dotmark.ui.components.pillFill
import dev.tonatiuham.dotmark.ui.morph.FRAME_MS
import dev.tonatiuham.dotmark.ui.morph.eachFrame
import dev.tonatiuham.dotmark.ui.morph.windowPixels
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.sheets.TAG_FIELD_TAG
import dev.tonatiuham.dotmark.ui.sheets.TagField
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import dev.tonatiuham.dotmark.ui.theme.color
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The row of pills under the tag field (spec 06 section 3.4.1 point 3, spec 01 section 7.2, ADR-239, ADR-243). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TagRowTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var chosen by mutableStateOf(emptyList<String>())
    private var hidden = 0

    private val keyboard = object : SoftwareKeyboardController {
        override fun hide() {
            hidden++
        }

        override fun show() = Unit
    }

    /** The tag field alone, in a panel [wide], for an entry with the tags [own] in a file with the tags [file]. */
    private fun show(file: List<String>, own: List<String> = emptyList(), wide: Dp = 320.dp, reduceMotion: Boolean = false) {
        chosen = own
        rule.setContent {
            CompositionLocalProvider(LocalReduceMotion provides reduceMotion, LocalSoftwareKeyboardController provides keyboard) {
                DotmarkTheme {
                    Box(Modifier.fillMaxSize().background(Color.Black)) {
                        var pending by rememberSaveable { mutableStateOf("") }
                        TagField(
                            chosen = chosen,
                            pending = pending,
                            suggestions = file,
                            onChosenChange = { chosen = it },
                            onPendingChange = { pending = it },
                            modifier = Modifier.width(wide),
                        )
                    }
                }
            }
        }
    }

    private val inTheRow = hasAnyAncestor(hasTestTag("tagRow"))

    /** The pills that are laid out: a lazy row can have others composed for later. */
    private fun pillNodes() = rule.onAllNodes(hasClickAction() and inTheRow).fetchSemanticsNodes()
        .filter { it.layoutInfo.isPlaced }.sortedBy { it.positionInRoot.x }

    /** What the pills say, from the start of the row. */
    private fun pills(): List<String> = pillNodes().map { it.config[SemanticsProperties.Text].joinToString(" ") }

    private fun hasRow(): Boolean = rule.onAllNodes(hasTestTag("tagRow")).fetchSemanticsNodes().isNotEmpty()

    private fun scroll() = rule.onNodeWithTag("tagRow").fetchSemanticsNode().config[SemanticsProperties.HorizontalScrollAxisRange]

    private fun tap(pill: String) = rule.onNodeWithText(pill).performClick()

    private fun type(text: String) = rule.onNodeWithTag(TAG_FIELD_TAG).performTextReplacement(text)

    /** What tapping each pill does, as TalkBack says it. */
    private fun offers(): Map<String, String?> =
        pillNodes().associate { it.config[SemanticsProperties.Text].joinToString(" ") to it.config[SemanticsActions.OnClick].label }

    // ---- What is in it, and in which order ----

    @Test
    fun theAssignedTagsComeFirstAsTheyWereAssignedAndThenTheOthersOfTheFileEachOnce() {
        show(file = listOf("ALFA", "BETA", "CASA", "DOS"), own = listOf("DOS", "alfa", "ALFA"))
        assertEquals(listOf("DOS", "ALFA", "BETA", "CASA"), pills())
        assertEquals(mapOf("DOS" to "Quitar", "ALFA" to "Quitar", "BETA" to "Añadir", "CASA" to "Añadir"), offers())

        tap("CASA")
        rule.waitForIdle()
        assertEquals("the last one assigned is the last of the assigned", listOf("DOS", "ALFA", "CASA", "BETA"), pills())
        assertEquals(listOf("DOS", "alfa", "ALFA", "CASA"), chosen)
    }

    @Test
    fun aFileWithNoTagsHasNoRowUntilOneIsAssigned() {
        show(file = emptyList())
        assertTrue(!hasRow())
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("nuevo ")
        assertEquals(listOf("NUEVO"), pills())
        tap("NUEVO")
        rule.waitForIdle()
        assertTrue(!hasRow())
    }

    @Test
    fun theRowIsOneLineThatScrollsSidewaysAndIsNeverTaller() {
        val many = List(12) { "ETIQUETA_$it" }
        show(file = many, wide = 160.dp)
        val height = rule.onNodeWithTag("tagRow").fetchSemanticsNode().boundsInRoot.height
        assertEquals("the height of one pill", pillNodes().first().size.height.toFloat(), height, 0.5f)
        assertTrue("it does not fit", pills().size < many.size)
        assertTrue("there is more to see", scroll().maxValue() > 0f)
        val seen = LinkedHashSet<String>()
        for (i in many.indices) {
            rule.onNodeWithTag("tagRow").performScrollToIndex(i)
            assertEquals("one line", 1, pillNodes().map { it.positionInRoot.y }.distinct().size)
            seen += pills()
        }
        assertEquals("every one can be reached", many, seen.toList())
        assertEquals(height, rule.onNodeWithTag("tagRow").fetchSemanticsNode().boundsInRoot.height, 0f)
    }

    // ---- Tapping ----

    @Test
    fun tappingAnAssignedPillRemovesItAndItGoesToTheAvailableOnesIfTheFileHasIt() {
        show(file = listOf("ALFA", "CASA"), own = listOf("CASA", "SUYA"))
        assertEquals(listOf("CASA", "SUYA", "ALFA"), pills())

        tap("CASA")
        rule.waitForIdle()
        assertEquals(listOf("SUYA"), chosen)
        assertEquals(listOf("SUYA", "ALFA", "CASA"), pills())

        tap("SUYA")
        rule.waitForIdle()
        assertEquals(emptyList<String>(), chosen)
        assertEquals("no entry of the file has it", listOf("ALFA", "CASA"), pills())
    }

    @Test
    fun tappingAnAvailablePillAssignsItAndEmptiesTheField() {
        show(file = listOf("ALFA", "CASA", "CINE"))
        type("ca")
        assertEquals(listOf("CASA"), pills())

        tap("CASA")
        rule.waitForIdle()

        assertEquals(listOf("CASA"), chosen)
        rule.onNodeWithTag(TAG_FIELD_TAG).assertTextContains("")
        assertEquals(listOf("CASA", "ALFA", "CINE"), pills())
    }

    @Test
    fun tappingAPillLeavesTheFocusAndTheKeyboardWhereTheyAre() {
        show(file = listOf("ALFA", "CASA"), own = listOf("SUYA"))
        rule.onNodeWithTag(TAG_FIELD_TAG).performClick()
        rule.onNodeWithTag(TAG_FIELD_TAG).assertIsFocused()
        for (pill in listOf("CASA", "SUYA", "CASA")) {
            tap(pill)
            rule.waitForIdle()
            rule.onNodeWithTag(TAG_FIELD_TAG).assertIsFocused()
        }
        type("nuevo")
        tap("Crear «nuevo»")
        rule.onNodeWithTag(TAG_FIELD_TAG).assertIsFocused()
        assertEquals("the keyboard stays", 0, hidden)
        assertEquals(listOf("NUEVO"), chosen)
    }

    // ---- Typing ----

    @Test
    fun typingKeepsTheTagsThatStartWithItAssignedOrNotWhateverTheCapitals() {
        show(file = listOf("CASA", "CINE", "PSICO"), own = listOf("COCHE", "SUYA"))

        type("c")
        assertEquals(listOf("COCHE", "CASA", "CINE"), pills())
        type("Co")
        assertEquals(listOf("COCHE"), pills())
        type("as")
        assertEquals("it is the start of the tag that counts", listOf("Crear «as»"), pills())
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextClearance()
        assertEquals(listOf("COCHE", "SUYA", "CASA", "CINE", "PSICO"), pills())
    }

    @Test
    fun whenNoTagStartsWithItAPillCreatesItAndAssignsItInCapitals() {
        show(file = listOf("CASA"), own = listOf("SUYA"))
        type("nuevo_2")
        assertEquals(listOf("Crear «nuevo_2»"), pills())
        assertEquals(mapOf<String, String?>("Crear «nuevo_2»" to "Añadir"), offers())

        tap("Crear «nuevo_2»")
        rule.waitForIdle()

        assertEquals(listOf("SUYA", "NUEVO_2"), chosen)
        rule.onNodeWithTag(TAG_FIELD_TAG).assertTextContains("")
        assertEquals(listOf("SUYA", "NUEVO_2", "CASA"), pills())
    }

    @Test
    fun aNameThatIsNotValidHasNoPillAtAll() {
        show(file = listOf("CASA"), own = listOf("SUYA"))
        for (invalid in listOf("año", "casa!", "ñ")) {
            type(invalid)
            assertTrue("«$invalid»: ${if (hasRow()) pills() else null}", !hasRow())
        }
        type("")
        assertEquals("they are all back", listOf("SUYA", "CASA"), pills())
    }

    @Test
    fun aSpaceStillCreatesATagWhenOthersMatch() {
        show(file = listOf("CASA"))
        type("ca")
        assertEquals(listOf("CASA"), pills())
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput(" ")
        assertEquals(listOf("CA"), chosen)
        assertEquals(listOf("CA", "CASA"), pills())
    }

    @Test
    fun typingTakesTheRowToItsStart() {
        show(file = List(12) { "ETIQUETA_$it" }, wide = 160.dp)
        rule.onNodeWithTag("tagRow").performScrollToIndex(11)
        assertTrue(scroll().value() > 0f)
        type("eti")
        rule.waitForIdle()
        assertEquals(0f, scroll().value(), 0f)
        assertEquals("ETIQUETA_0", pills().first())
    }

    // ---- It does not jump ----

    @Test
    fun theRowDoesNotFollowAPillThatChangesSide() {
        // Names of one length, so every place of the row is as wide as any other.
        show(file = List(12) { "ETIQUETA_" + ('A' + it) }, own = listOf("ETIQUETA_A", "ETIQUETA_B"), wide = 200.dp)
        fun tops(): List<Rect> = pillNodes().map { it.boundsInRoot }

        val start = tops()
        tap("ETIQUETA_A")
        rule.waitForIdle()
        assertEquals("at the start it stays at the start", 0f, scroll().value(), 0f)
        assertEquals(listOf("ETIQUETA_B", "ETIQUETA_A"), pills().take(2))
        assertEquals("the places are the same", start, tops())

        rule.onNodeWithTag("tagRow").performScrollToIndex(11)
        rule.waitForIdle()
        val (end, places) = scroll().value() to tops()
        assertTrue("it is at the end", end > 0f && !canScrollMore())
        tap("ETIQUETA_L")
        rule.waitForIdle()
        assertEquals("an available one is assigned: ${pills()}", end, scroll().value(), 0f)
        assertEquals(places, tops())
        assertEquals(listOf("ETIQUETA_B", "ETIQUETA_L"), chosen)

        rule.runOnIdle { chosen = List(12) { "ETIQUETA_" + ('A' + it) } }
        rule.waitForIdle()
        rule.onNodeWithTag("tagRow").performScrollToIndex(11)
        rule.waitForIdle()
        assertEquals("the places at the end are the same", places, tops())
        tap("ETIQUETA_J")
        rule.waitForIdle()
        assertEquals("an assigned one is removed: ${pills()}", end, scroll().value(), 0f)
        assertEquals(places, tops())
        assertEquals("ETIQUETA_J", pills().last())
        assertEquals(11, chosen.size)
    }

    private fun canScrollMore(): Boolean = scroll().let { it.value() < it.maxValue() }

    // ---- What it feels and sounds like ----

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun everyPillIsBigEnoughToTouchAndSaysWhatItDoes() {
        show(file = listOf("CASA"), own = listOf("SUYA"))
        fun assertPills(expected: Map<String, String>) {
            assertEquals(expected, offers())
            for (pill in pillNodes()) {
                assertTrue("${pill.boundsInRoot} to the touch", pill.boundsInRoot.height >= 48f)
                assertEquals(Role.Button, pill.config.getOrNull(SemanticsProperties.Role))
            }
            val faces = rule.onAllNodes(hasTestTag("tagPill") and inTheRow, useUnmergedTree = true).fetchSemanticsNodes()
            assertEquals(expected.size, faces.size)
            faces.forEach { assertEquals("to the eye", 32, it.size.height) }
        }
        assertPills(mapOf("SUYA" to "Quitar", "CASA" to "Añadir"))
        type("otra")
        assertPills(mapOf("Crear «otra»" to "Añadir"))
    }

    /** Those of ADR-242 (d), which the user accepted as built on the Z Fold on 2026-12-09. */
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theValuesTheUserChoseOnTheFold() {
        val accent = tagAccent("CASA").color()
        assertEquals("assigned", accent, pillFill(accent, TagPillKind.ASSIGNED))
        for (kind in listOf(TagPillKind.AVAILABLE, TagPillKind.NEW)) {
            assertEquals("$kind", accent.copy(alpha = 0.70f), pillFill(accent, kind))
        }

        show(file = listOf("BETA", "CASA"), own = listOf("ALFA"))
        val faces = rule.onAllNodes(hasTestTag("tagPill") and inTheRow, useUnmergedTree = true).fetchSemanticsNodes()
            .map { it.boundsInRoot }.sortedBy { it.left }
        assertEquals("how high each is", listOf(32f, 32f, 32f), faces.map { it.height })
        faces.zipWithNext().forEach { (a, b) -> assertEquals("between one and the next", 8f, b.left - a.right, 0.5f) }
    }

    // ---- How it moves ----

    private fun left(pill: String): Float = rule.onNodeWithText(pill).fetchSemanticsNode().positionInRoot.x

    @Test
    fun aPillThatChangesSideMovesThere() {
        show(file = listOf("ALFA", "BETA", "CASA"))
        val from = left("CASA")
        val path = rule.eachFrame(change = { tap("CASA") }) { left("CASA") }
        val to = left("CASA")
        assertEquals("it is the first now", listOf("CASA", "ALFA", "BETA"), pills())
        assertTrue("from $from to $to", from - to > 40f)
        val between = path.filter { it > to + 1f && it < from - 1f }.distinct()
        assertTrue("it goes there little by little: $path", between.size > 5)
        path.zipWithNext().forEach { (a, b) -> assertTrue("with no jump: $path", abs(a - b) < (from - to) * 0.4f) }
    }

    @Test
    fun withReduceMotionAPillThatChangesSideIsThereAtOnce() {
        show(file = listOf("ALFA", "BETA", "CASA"), reduceMotion = true)
        val from = left("CASA")
        val path = rule.eachFrame(change = { tap("CASA") }) { left("CASA") }
        val to = left("CASA")
        assertTrue(from - to > 40f)
        assertEquals("it is in one place or the other", emptyList<Float>(), path.filter { it != from && it != to })
        assertTrue("at once: $path", path.indexOf(to) <= 2)
    }

    /** The colour of the pill [tag] in each frame while it is assigned, at its left end where nothing is written. */
    private fun colours(tag: String): List<Color> = rule.eachFrame(frames = 40, change = { tap(tag) }) {
        val face = rule.onAllNodes(hasTestTag("tagPill") and inTheRow, useUnmergedTree = true).fetchSemanticsNodes().single()
        val at = face.boundsInRoot
        Color(windowPixels(rule.activity).getPixel(at.left.toInt() + 5, at.center.y.toInt()))
    }

    private fun assertFadesTo(tag: String, colours: List<Color>): List<Color> {
        val fill = tagAccent(tag).color()
        assertTrue("it ends solid: ${colours.last()}, $fill", far(colours.last(), fill) < 0.02f)
        assertTrue("it starts dimmer", far(colours.first(), fill) > 0.1f)
        val between = colours.filter { far(it, fill) > 0.02f && far(it, colours.first()) > 0.02f }
        assertTrue("it changes little by little: $colours", between.size > 3)
        return colours.dropWhile { far(it, fill) > 0.02f }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun aPillThatIsAssignedChangesItsLookSoftly() {
        show(file = listOf("CASA"))
        assertFadesTo("CASA", colours("CASA"))
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun withReduceMotionItFadesInATenthAndAHalfOfASecond() {
        show(file = listOf("CASA"), reduceMotion = true)
        val colours = colours("CASA")
        val solid = assertFadesTo("CASA", colours)
        val lasts = (colours.size - solid.size) * FRAME_MS
        assertTrue("$lasts ms", lasts in 100..200)
    }

    private fun far(a: Color, b: Color): Float = maxOf(abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue))

    @Test
    fun theOldListAndTheChipsOverTheFieldAreGone() {
        show(file = listOf("CASA"), own = listOf("SUYA"))
        val field = rule.onNodeWithTag(TAG_FIELD_TAG).fetchSemanticsNode().boundsInRoot
        for (pill in pillNodes()) assertTrue("under the field", pill.boundsInRoot.top >= field.bottom - 0.5f)
        rule.onAllNodesWithText("SUYA").assertCountEquals(1)
        rule.onAllNodesWithText("CASA").assertCountEquals(1)
        assertEquals("the field is the first thing", 0f, field.top, 0.5f)
    }
}
