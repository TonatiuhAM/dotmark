package dev.tonatiuham.dotmark.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.unit.toSize
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.domain.HeadingFixPreview
import dev.tonatiuham.dotmark.domain.modelOf
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.FormatProblem
import dev.tonatiuham.dotmark.domain.projection.FormatProblemList
import dev.tonatiuham.dotmark.domain.projection.ProblemKind
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.ui.components.TAG_PILL_TAG
import dev.tonatiuham.dotmark.ui.sheets.EDIT_SAVE_TAG
import dev.tonatiuham.dotmark.ui.sheets.EDIT_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.EditSheet
import dev.tonatiuham.dotmark.ui.sheets.FORMAT_LIST_TAG
import dev.tonatiuham.dotmark.ui.sheets.FormatProblemsList
import dev.tonatiuham.dotmark.ui.sheets.HeadingFixConfirm
import dev.tonatiuham.dotmark.ui.sheets.MalformedFixSheet
import dev.tonatiuham.dotmark.ui.sheets.TAG_ERROR_TAG
import dev.tonatiuham.dotmark.ui.sheets.TAG_FIELD_TAG
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** ACT-04, CRE-02, NOTE-02 and the format fixes of spec 03 section 3.9 as sheets: what shows, in which order, when. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EditSheetTest {
    @get:Rule val rule = createComposeRule()

    private val date = LocalDate.of(2026, 12, 1)

    private fun row(
        kind: RowKind = RowKind.Task(TaskState.PENDING),
        text: String = "llamar",
        tags: List<String> = emptyList(),
        depth: Int = 0,
        firstLevel: Boolean = depth == 0,
    ) = EntryRow("k", 3, depth, kind, text, tags, date, isContext = false, firstLevel = firstLevel)

    private class Calls {
        val saved = mutableListOf<Pair<String, List<String>>>()
        val children = mutableListOf<NewEntryKind>()
        val converted = mutableListOf<Pair<String, List<String>>>()
        var hoisted = 0
        var childOfPrevious = 0
        var deleted = 0
    }

    private val calls = Calls()

    private fun showSheet(
        row: EntryRow,
        suggestions: List<String> = emptyList(),
        busy: Boolean = false,
        canMakeChild: Boolean = true,
        initialTags: List<String> = row.tags,
    ) {
        rule.setContent {
            DotmarkTheme {
                EditSheet(
                    row = row,
                    suggestions = suggestions,
                    busy = busy,
                    canMakeChild = canMakeChild,
                    onSave = { text, tags -> calls.saved += text to tags },
                    onAddChild = { calls.children += it },
                    onConvert = { text, tags -> calls.converted += text to tags },
                    onFixHoist = { calls.hoisted++ },
                    onFixChild = { calls.childOfPrevious++ },
                    onDelete = { calls.deleted++ },
                    onDismiss = {},
                    initialTags = initialTags,
                )
            }
        }
    }

    private var shown by mutableStateOf(row())

    /** The sheet of [shown], a new one every time it changes. */
    private fun showShown() {
        rule.setContent {
            DotmarkTheme {
                key(shown) {
                    EditSheet(
                        row = shown,
                        suggestions = emptyList(),
                        busy = false,
                        canMakeChild = true,
                        onSave = { _, _ -> },
                        onAddChild = {},
                        onConvert = { _, _ -> },
                        onFixHoist = {},
                        onFixChild = {},
                        onDelete = {},
                        onDismiss = {},
                        id = shown,
                    )
                }
            }
        }
    }

    private fun SemanticsNode.place(): Rect = Rect(positionInRoot, size.toSize())

    /** Where the button [text] is, even out of the window: the panel scrolls. */
    private fun place(text: String): Rect = rule.onNodeWithText(text).fetchSemanticsNode().place()

    private fun placeOfTag(tag: String): Rect = rule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().place()

    /** "Borrar" is at the left edge of the panel and "Guardar cambios" at the right one, on one line, under [over]. */
    private fun assertFoot(over: Rect) {
        val field = placeOfTag(EDIT_TEXT_TAG)
        val (delete, save) = place("Borrar") to placeOfTag(EDIT_SAVE_TAG)
        assertEquals("Borrar, at the left", field.left, delete.left, 0.5f)
        assertEquals("Guardar cambios, at the right", field.right, save.right, 0.5f)
        assertTrue("apart: $delete, $save", delete.right < save.left)
        assertEquals("on one line", delete.center.y, save.center.y, 0.5f)
        assertTrue("under the rest: $over, $delete", over.bottom < delete.top)
    }

    /** The two "Añadir" are side by side, from one edge of the panel to the other, and [third] is under the first. */
    private fun assertTwoColumns(third: String?) {
        val field = placeOfTag(EDIT_TEXT_TAG)
        val (subtask, subnote) = place("Añadir subtarea") to place("Añadir subnota")
        assertTrue("under the tags", placeOfTag(TAG_FIELD_TAG).bottom < subtask.top)
        assertEquals("side by side", subtask.top, subnote.top, 0f)
        assertEquals("as wide one as the other", subtask.size, subnote.size)
        assertEquals("at the left", field.left, subtask.left, 0.5f)
        assertEquals("at the right", field.right, subnote.right, 0.5f)
        assertTrue("apart", subtask.right < subnote.left)
        if (third == null) {
            assertFoot(subtask)
        } else {
            val convert = place(third)
            assertTrue("$third, on the second row", subtask.bottom < convert.top)
            assertEquals("$third, under the first", subtask.left to subtask.width, convert.left to convert.width)
            assertFoot(convert)
        }
    }

    @Test
    fun aFirstLevelPendingTaskShowsTextTagsChildActionsAndBorrarInThatOrder() {
        showSheet(row())

        assertTrue("text, tags", placeOfTag(EDIT_TEXT_TAG).bottom < placeOfTag(TAG_FIELD_TAG).top)
        assertTwoColumns(third = "Convertir en nota")
        rule.onAllNodesWithText("Convertir en tarea").assertCountEquals(0)
        rule.onAllNodesWithText("Corregir").assertCountEquals(0)
        rule.onNodeWithTag(EDIT_SAVE_TAG).assertExists()
    }

    @Test
    fun aSubtaskOffersConvertirEnNotaAloneInTheFirstColumn() {
        showSheet(row(depth = 1, firstLevel = false))

        val (field, convert) = placeOfTag(EDIT_TEXT_TAG) to place("Convertir en nota")
        assertEquals("at the left", field.left, convert.left, 0.5f)
        assertTrue("no wider than a column: $convert", convert.right < field.center.x)
        assertFoot(convert)
    }

    @Test
    fun aDoneFirstLevelTaskOffersTheTwoChildActionsAndNothingElse() {
        showSheet(row(kind = RowKind.Task(TaskState.DONE)))

        assertTwoColumns(third = null)
        rule.onAllNodesWithText("Convertir en nota").assertCountEquals(0)
        rule.onAllNodesWithText("Convertir en tarea").assertCountEquals(0)
    }

    @Test
    fun aDoneSubtaskHasOnlyTheFootUnderItsTags() {
        showSheet(row(kind = RowKind.Task(TaskState.DONE), depth = 1, firstLevel = false))

        assertFoot(placeOfTag(TAG_FIELD_TAG))
    }

    @Test
    fun thereIsMoreSpaceOverTheFootThanBetweenAnyTwoOtherGroups() {
        showShown()
        for (tags in listOf(emptyList(), listOf("CASA"))) {
            shown = row(tags = tags)
            rule.waitForIdle()
            val groups = listOfNotNull(
                placeOfTag(EDIT_TEXT_TAG),
                placeOfTag(TAG_FIELD_TAG),
                if (tags.isEmpty()) null else placeOfTag(TAG_PILL_TAG),
                place("Añadir subtarea"),
                place("Convertir en nota"),
                place("Borrar"),
            )
            val gaps = groups.zipWithNext { above, below -> below.top - above.bottom }
            assertTrue("with $tags: $gaps", gaps.dropLast(1).all { it > 0f && it < gaps.last() })
        }
    }

    @Test
    fun aDepthOneTaskOffersNoChildActions() {
        showSheet(row(depth = 1, firstLevel = false))

        rule.onAllNodesWithText("Añadir subtarea").assertCountEquals(0)
        rule.onAllNodesWithText("Añadir subnota").assertCountEquals(0)
        rule.onNodeWithText("Borrar").assertExists()
    }

    @Test
    fun anUnknownStateTaskGetsTheSameSheetAsAPendingOne() {
        showSheet(row(kind = RowKind.Task(TaskState.UNKNOWN)))

        rule.onNodeWithText("Añadir subtarea").assertExists()
        rule.onNodeWithText("Borrar").assertExists()
        rule.onNodeWithTag(EDIT_SAVE_TAG).assertIsEnabled()
    }

    @Test
    fun aFirstLevelNoteAlsoOffersConvertirEnTareaBetweenTheChildActionsAndBorrar() {
        showSheet(row(kind = RowKind.Note, text = "idea"))

        assertTwoColumns(third = "Convertir en tarea")
        rule.onNodeWithText("Convertir en tarea").performScrollTo().performClick()
        assertEquals(1, calls.converted.size)
    }

    @Test
    fun convertirIsDisabledWhileTheWriteRuns() {
        showSheet(row(kind = RowKind.Note, text = "idea"), busy = true)

        rule.onNodeWithText("Convertir en tarea").assertIsNotEnabled()
        rule.onNodeWithText("Convertir en tarea").performClick()
        assertEquals(0, calls.converted.size)
    }

    @Test
    fun onlyAPendingTaskOffersConvertirEnNota() {
        fun task(state: TaskState) = row(kind = RowKind.Task(state))
        val pending = task(TaskState.PENDING)
        val offers = listOf(
            pending to listOf("Convertir en nota"),
            pending.copy(depth = 1, firstLevel = false) to listOf("Convertir en nota"),
            row(kind = RowKind.Note) to listOf("Convertir en tarea"),
            row(kind = RowKind.Note, depth = 1) to listOf("Convertir en tarea"),
            row(kind = RowKind.Malformed, firstLevel = false) to emptyList(),
        ) + TaskState.entries.minus(TaskState.PENDING).flatMap { listOf(task(it), task(it).copy(depth = 1, firstLevel = false)) }.map { it to emptyList() }
        showShown()
        for ((row, buttons) in offers) {
            shown = row
            rule.waitForIdle()
            for (button in listOf("Convertir en nota", "Convertir en tarea")) {
                val expected = if (button in buttons) 1 else 0
                assertEquals("$button on ${row.kind} at depth ${row.depth}", expected, rule.onAllNodesWithText(button).fetchSemanticsNodes().size)
            }
        }
    }

    /** What [check] says, given the button, of the panel of each of the two kinds of entry that convert. */
    private fun forBothConversions(tags: List<String> = emptyList(), busy: Boolean = false, check: (String) -> Unit) {
        val kinds = mapOf<String, RowKind>("Convertir en nota" to RowKind.Task(TaskState.PENDING), "Convertir en tarea" to RowKind.Note)
        var label by mutableStateOf(kinds.keys.first())
        rule.setContent {
            DotmarkTheme {
                key(label) {
                    EditSheet(
                        row = row(kind = kinds.getValue(label), text = "idea", tags = tags),
                        suggestions = emptyList(),
                        busy = busy,
                        canMakeChild = true,
                        onSave = { text, saved -> calls.saved += text to saved },
                        onAddChild = {},
                        onConvert = { text, converted -> calls.converted += text to converted },
                        onFixHoist = {},
                        onFixChild = {},
                        onDelete = {},
                        onDismiss = {},
                        id = label,
                    )
                }
            }
        }
        for (button in kinds.keys) {
            label = button
            rule.waitForIdle()
            calls.converted.clear()
            check(button)
        }
    }

    @Test
    fun convertirPassesTheTextAndTheTagsOfThePanel() {
        forBothConversions(tags = listOf("CASA")) { button ->
            rule.onNodeWithText(button).performScrollTo().performClick()
            assertEquals("as it opened", listOf("idea" to listOf("CASA")), calls.converted)

            rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement("otra")
            rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("psico ")
            rule.onNodeWithText(button).performScrollTo().performClick()
            assertEquals("as it was typed", "otra" to listOf("CASA", "PSICO"), calls.converted.last())
        }
        assertEquals("converting is not saving", 0, calls.saved.size)
    }

    @Test
    fun convertirIsDisabledExactlyWhenGuardarCambiosIs() {
        forBothConversions { button ->
            fun assertBoth(enabled: Boolean) {
                val expected = if (enabled) isEnabled() else isNotEnabled()
                rule.onNodeWithTag(EDIT_SAVE_TAG).assert(expected)
                rule.onNodeWithText(button).assert(expected).performScrollTo().performClick()
                assertEquals(if (enabled) 1 else 0, calls.converted.size)
                calls.converted.clear()
            }
            assertBoth(enabled = true)
            for (text in listOf("", "  ", "\$A: ")) {
                rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement(text)
                assertBoth(enabled = false)
            }
            rule.onNodeWithTag(EDIT_TEXT_TAG).performTextReplacement("otra")
            assertBoth(enabled = true)
        }
    }

    @Test
    fun convertirAndGuardarCambiosAreDisabledWhileAWriteRuns() {
        forBothConversions(busy = true) { button ->
            rule.onNodeWithText(button).assertIsNotEnabled()
            rule.onNodeWithTag(EDIT_SAVE_TAG).assertIsNotEnabled()
        }
    }

    @Test
    fun aMalformedEntryOffersCorregirAndItsTwoChoices() {
        showSheet(row(kind = RowKind.Malformed, text = "sangrada", firstLevel = false), canMakeChild = true)

        rule.onNodeWithText("Corregir").assertExists()
        rule.onAllNodesWithText("Pasar a nivel superior").assertCountEquals(0)
        rule.onNodeWithText("Corregir").performClick()

        rule.onNodeWithText("Pasar a nivel superior").assertExists()
        rule.onNodeWithText("Hacer subtarea de la anterior").assertExists()
        rule.onNodeWithText("Hacer subtarea de la anterior").performClick()
        assertEquals(1, calls.childOfPrevious)
        rule.onNodeWithText("Pasar a nivel superior").performClick()
        assertEquals(1, calls.hoisted)
    }

    /** The texts of what can be tapped, from top to bottom. */
    private fun buttons(): List<String> = rule.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        .sortedBy { it.positionInRoot.y }.mapNotNull { it.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") }

    /** The [labels] are pills of the panel, one under another and from edge to edge of it. */
    private fun assertPills(vararg labels: String) {
        assertEquals(labels.toList(), buttons())
        val places = labels.map(::place)
        for (place in places) {
            assertEquals("$place", 52f, place.height, 0f)
            assertEquals("$place", 16f to rule.onRoot().fetchSemanticsNode().size.width - 16f, place.left to place.right)
        }
        places.zipWithNext { above, below -> assertTrue("apart: $above, $below", above.bottom + 8f <= below.top) }
    }

    @Test
    fun aMalformedEntryHasItsLineAndItsFixesAsButtonsAndNothingElse() {
        for (firstLevel in listOf(false, true)) {
            shown = row(kind = RowKind.Malformed, text = "sangrada", firstLevel = firstLevel)
            if (!firstLevel) showShown()
            rule.waitForIdle()
            rule.onNodeWithText("sangrada").assertExists()
            rule.onNodeWithTag(TAG_FIELD_TAG).assertDoesNotExist()
            assertPills("Corregir")
            assertTrue("under its line", place("sangrada").bottom + 8f <= place("Corregir").top)
            rule.onNodeWithText("Corregir").performClick()
            assertPills("Corregir", "Pasar a nivel superior", "Hacer subtarea de la anterior")
        }
    }

    @Test
    fun theSheetOfAMalformedEntryOfTheFormatListHasTheSameButtons() {
        rule.setContent {
            DotmarkTheme {
                MalformedFixSheet(canMakeChild = true, busy = false, onHoist = { calls.hoisted++ }, onChild = {}, onDismiss = {})
            }
        }
        assertPills("Pasar a nivel superior", "Hacer subtarea de la anterior")
        rule.onNodeWithText("Pasar a nivel superior").performClick()
        assertEquals(1, calls.hoisted)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theConfirmationsOfTheFormatListKeepTheirButtons() {
        rule.setContent {
            DotmarkTheme { HeadingFixConfirm(HeadingFixPreview.Ready("## 1.dic.mar", "## 01.Dic.Mar"), false, {}, {}) }
        }
        val places = listOf("Corregir encabezado", "Dejar como está").map(::place)
        assertEquals("$places", listOf(48f, 48f), places.map { it.height })
    }

    @Test
    fun theSubtaskChoiceIsHiddenWhenThereIsNoPreviousEntry() {
        showSheet(row(kind = RowKind.Malformed, text = "sangrada", firstLevel = false), canMakeChild = false)

        rule.onNodeWithText("Corregir").performClick()

        rule.onNodeWithText("Pasar a nivel superior").assertExists()
        rule.onAllNodesWithText("Hacer subtarea de la anterior").assertCountEquals(0)
    }

    @Test
    fun guardarCambiosIsDisabledAfterClearingTheText() {
        showSheet(row())
        rule.onNodeWithTag(EDIT_SAVE_TAG).assertIsEnabled()

        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextClearance()
        rule.onNodeWithTag(EDIT_SAVE_TAG).assertIsNotEnabled()

        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextInput("   ")
        rule.onNodeWithTag(EDIT_SAVE_TAG).assertIsNotEnabled()
        assertEquals(0, calls.saved.size)
    }

    @Test
    fun borrarCallsOnDeleteAtOnceWithNoConfirmation() {
        showSheet(row())

        rule.onNodeWithText("Borrar").performClick()

        assertEquals(1, calls.deleted)
        rule.onAllNodesWithText("Cancelar").assertCountEquals(0)
        rule.onAllNodesWithText("¿Borrar?").assertCountEquals(0)
    }

    @Test
    fun savingPassesTheEditedTextAndTheTagsAndRemovingEveryChipSavesNoTags() {
        showSheet(row(tags = listOf("CASA")), suggestions = listOf("CASA", "PSICO"))
        rule.onNodeWithTag(EDIT_TEXT_TAG).assertTextContains("llamar")

        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextClearance()
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextInput("nuevo")
        rule.onNodeWithTag(EDIT_SAVE_TAG).performScrollTo().performClick()
        assertEquals(listOf("nuevo" to listOf("CASA")), calls.saved)

        // The chip of CASA is removed; saving writes no tags.
        rule.onAllNodesWithText("CASA")[0].performScrollTo().performClick()
        rule.onNodeWithTag(EDIT_SAVE_TAG).performScrollTo().performClick()
        assertEquals("nuevo" to emptyList<String>(), calls.saved.last())
    }

    @Test
    fun theSheetOpensWithTheTagsItWasGiven() {
        showSheet(row(tags = listOf("CASA", "PSICO")), initialTags = listOf("PSICO"))

        // Only the entry's own tag is a chip: a tag inherited from the parent is not written into the line on save.
        rule.onAllNodesWithText("PSICO").assertCountEquals(1)
        rule.onAllNodesWithText("CASA").assertCountEquals(0)
    }

    @Test
    fun aTagCoreRejectsShowsTheInlineErrorWhenItIsTriedAndSavingDropsIt() {
        showSheet(row(tags = listOf("CASA")))

        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("año")
        rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput(" ")

        rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertExists()
        rule.onNodeWithTag(TAG_FIELD_TAG).assertTextContains("año")
        rule.onNodeWithTag(EDIT_SAVE_TAG).assertIsEnabled()
        rule.onNodeWithTag(EDIT_SAVE_TAG).performScrollTo().performClick()
        assertEquals(listOf("llamar" to listOf("CASA")), calls.saved)
    }

    @Test
    fun whatIsLeftTypedInTheTagFieldIsNotSavedNorConverted() {
        forBothConversions(tags = listOf("CASA")) { button ->
            calls.saved.clear()
            for (left in listOf("psico", "año")) {
                rule.onNodeWithTag(TAG_FIELD_TAG).performTextReplacement(left)
                rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertDoesNotExist()
                rule.onNodeWithText(button).assertIsEnabled().performScrollTo().performClick()
                rule.onNodeWithTag(EDIT_SAVE_TAG).assertIsEnabled().performScrollTo().performClick()
            }
            val only = "idea" to listOf("CASA")
            assertEquals("saved", listOf(only, only), calls.saved)
            assertEquals("converted", listOf(only, only), calls.converted)
        }
    }

    @Test
    fun aTextThatIsOnlyATagPrefixBlocksSavingToo() {
        showSheet(row())

        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextClearance()
        rule.onNodeWithTag(EDIT_TEXT_TAG).performTextInput("\$A: ")

        rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertExists()
        rule.onNodeWithTag(EDIT_SAVE_TAG).assertIsNotEnabled()
    }

    // --- Format fixes ---------------------------------------------------------------------------------------------

    @Test
    fun theHeadingConfirmationShowsTheOldAndTheNewHeadingAndBothButtons() {
        var confirmed = 0
        var cancelled = 0
        rule.setContent {
            DotmarkTheme {
                HeadingFixConfirm(
                    preview = HeadingFixPreview.Ready("## 1.dic.mar", "## 01.Dic.Mar"),
                    busy = false,
                    onConfirm = { confirmed++ },
                    onCancel = { cancelled++ },
                )
            }
        }

        rule.onNodeWithText("Se cambiará «## 1.dic.mar» por «## 01.Dic.Mar».").assertExists()
        rule.onNodeWithText("Dejar como está").performClick()
        assertEquals(1, cancelled)
        assertEquals("nothing is confirmed by leaving it as it is", 0, confirmed)
        rule.onNodeWithText("Corregir encabezado").performClick()
        assertEquals(1, confirmed)
    }

    @Test
    fun aHeadingThatCannotBeFixedOffersOnlyDejarComoEsta() {
        rule.setContent {
            DotmarkTheme {
                HeadingFixConfirm(
                    preview = HeadingFixPreview.CannotFix("UNREADABLE_MONTH"),
                    busy = false,
                    onConfirm = {},
                    onCancel = {},
                )
            }
        }

        rule.onNodeWithText("No se puede corregir: el mes no se lee o la fecha no existe.").assertExists()
        rule.onNodeWithText("Dejar como está").assertExists()
        rule.onAllNodesWithText("Corregir encabezado").assertCountEquals(0)
    }

    @Test
    fun theFormatListScrollsOverAHundredAndTwentyProblemsEachWithCorregir() {
        val model = modelOf("# 2026\n\n## 01.Dic.Mar\n- [ ] a\n")
        val problems = FormatProblemList(
            model,
            (0 until 120).map { FormatProblem(index = it, kind = ProblemKind.HEADING, text = "## problema $it") },
        )
        val fixed = mutableListOf<FormatProblem>()
        rule.setContent {
            DotmarkTheme {
                FormatProblemsList(problems = problems, onFix = { fixed += it }, onDismiss = {})
            }
        }

        rule.onNodeWithText("Problemas de formato").assertExists()
        rule.onNodeWithText("## problema 0").assertExists()
        rule.onNodeWithTag(FORMAT_LIST_TAG).performScrollToIndex(119)
        rule.onNodeWithText("## problema 119").assertExists()
        rule.onAllNodesWithText("Corregir")[0].assertExists()

        rule.onAllNodesWithText("Corregir").onLast().performClick()
        assertEquals(119, fixed.single().index)
    }
}
