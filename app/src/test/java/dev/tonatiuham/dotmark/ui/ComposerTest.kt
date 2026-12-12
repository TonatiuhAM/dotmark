package dev.tonatiuham.dotmark.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_CONFIRM_TAG
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.ComposerMode
import dev.tonatiuham.dotmark.ui.sheets.EntryComposer
import dev.tonatiuham.dotmark.ui.sheets.TAG_ERROR_TAG
import dev.tonatiuham.dotmark.ui.sheets.TAG_ERROR_TEXT
import dev.tonatiuham.dotmark.ui.sheets.TAG_FIELD_TAG
import dev.tonatiuham.dotmark.ui.sheets.TagField
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** CRE-01 and the composer rules of spec 07: the switch, the confirm gating, line breaks, Enter and the tag field. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ComposerTest {
    @get:Rule val rule = createComposeRule()

    private data class Confirmed(val kind: NewEntryKind, val text: String, val tags: List<String>)

    private val confirmed = mutableListOf<Confirmed>()
    private var busy by mutableStateOf(false)

    @Composable
    private fun Composer(
        mode: ComposerMode = ComposerMode.NEW,
        startKind: NewEntryKind = NewEntryKind.TASK,
        busyOnConfirm: Boolean = false,
    ) {
        EntryComposer(
            mode = mode,
            startKind = startKind,
            suggestions = listOf("CASA", "PSICO"),
            busy = busy,
            onConfirm = { kind, text, tags ->
                confirmed += Confirmed(kind, text, tags)
                if (busyOnConfirm) busy = true
            },
            onDismiss = {},
        )
    }

    private fun showComposer(
        mode: ComposerMode = ComposerMode.NEW,
        startKind: NewEntryKind = NewEntryKind.TASK,
        busyOnConfirm: Boolean = false,
    ) {
        rule.setContent { DotmarkTheme { Composer(mode, startKind, busyOnConfirm) } }
    }

    @Test
    fun opensOnTareaWithTheFocusInTheTextFieldAndTheTaskLabels() {
        showComposer()

        rule.onNodeWithTag(COMPOSER_TEXT_TAG).assertIsFocused()
        rule.onNodeWithText("Agregar tarea").assertExists()
        rule.onNodeWithText("Escribe una tarea").assertExists()
        rule.onAllNodesWithText("Agregar nota").assertCountEquals(0)
        rule.onNode(hasText("Tarea") and isSelectable()).assertIsSelected()
        rule.onNode(hasText("Nota") and isSelectable()).assertIsNotSelected()
    }

    @Test
    fun switchingToNotaRelabelsTheConfirmButtonAndThePlaceholder() {
        showComposer()

        rule.onNode(hasText("Nota") and isSelectable()).performClick()

        rule.onNodeWithText("Agregar nota").assertExists()
        rule.onNodeWithText("Escribe una nota").assertExists()
        rule.onAllNodesWithText("Agregar tarea").assertCountEquals(0)

        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("idea")
        rule.onNodeWithText("Agregar nota").performClick()
        assertEquals(listOf(Confirmed(NewEntryKind.NOTE, "idea", emptyList())), confirmed)
    }

    @Test
    fun theConfirmButtonIsDisabledForEmptyAndWhitespaceTextAndEnabledOtherwise() {
        showComposer()
        val button = rule.onNodeWithTag(COMPOSER_CONFIRM_TAG)

        button.assertIsNotEnabled()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("   ")
        button.assertIsNotEnabled()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("a")
        button.assertIsEnabled()
    }

    @Test
    fun tagsWithBlankTextCannotConfirm() {
        showComposer()

        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("casa ")

        rule.onNodeWithText("CASA").assertExists()
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).assertIsNotEnabled()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("  ")
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).assertIsNotEnabled()
        assertEquals(emptyList<Confirmed>(), confirmed)
    }

    @Test
    fun aLineBreakIsShownAsASpaceAndAHardwareEnterConfirmsOnceWithTheCurrentText() {
        showComposer()

        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("a\nb")
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).assertTextContains("a b")

        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performKeyInput { pressKey(Key.Enter) }

        assertEquals(listOf(Confirmed(NewEntryKind.TASK, "a b", emptyList())), confirmed)
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).assertTextContains("a b")
    }

    @Test
    fun anEnterWithBlankTextConfirmsNothing() {
        showComposer()

        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performKeyInput { pressKey(Key.Enter) }

        assertEquals(emptyList<Confirmed>(), confirmed)
    }

    @Test
    fun aSecondClickBeforeTheResultDoesNotConfirmAgain() {
        showComposer(busyOnConfirm = true)
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")

        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).performClick()
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).assertIsNotEnabled()
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).performClick()

        assertEquals(1, confirmed.size)
    }

    @Test
    fun whatIsLeftTypedInTheTagFieldIsNotATagAndBlocksNothing() {
        showComposer()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("casa ")

        for (left in listOf("psico", "año")) {
            rule.onNodeWithTag(TAG_FIELD_TAG).performTextReplacement(left)
            rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertDoesNotExist()
            rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).assertIsEnabled()
            rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).performClick()
            assertEquals(Confirmed(NewEntryKind.TASK, "llamar", listOf("CASA")), confirmed.last())
        }
        assertEquals(2, confirmed.size)
    }

    @Test
    fun whatIsLeftTypedInTheTagFieldOfTheChildComposerIsNotATagEither() {
        showComposer(mode = ComposerMode.CHILD)
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("hija")

        for (left in listOf("psico", "año")) {
            rule.onNodeWithTag(TAG_FIELD_TAG).performTextReplacement(left)
            rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertDoesNotExist()
            rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).assertIsEnabled()
            rule.onNodeWithTag(COMPOSER_TEXT_TAG).requestFocus().performKeyInput { pressKey(Key.Enter) }
            assertEquals(Confirmed(NewEntryKind.TASK, "hija", emptyList()), confirmed.last())
        }
        assertEquals(2, confirmed.size)
    }

    @Test
    fun theChildComposerHidesTheSwitchAndUsesTheKindOfTheChosenAction() {
        showComposer(mode = ComposerMode.CHILD, startKind = NewEntryKind.NOTE)

        rule.onAllNodesWithText("Tarea").assertCountEquals(0)
        rule.onNodeWithText("Agregar nota").assertExists()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("hija")
        rule.onNodeWithText("Agregar nota").performClick()

        assertEquals(listOf(Confirmed(NewEntryKind.NOTE, "hija", emptyList())), confirmed)
    }

    // --- The button that confirms (spec 07 section 4, ADR-239) ---------------------------------------------------

    /** The labels of everything that can be tapped but the scrim, the tags and the switch. */
    private fun buttons(): List<String> = rule.onAllNodes(hasClickAction() and hasRole(Role.Button)).fetchSemanticsNodes()
        .mapNotNull { it.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") } - listOf("CASA", "PSICO").toSet()

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    /** "[label]" is the only button: a pill of the panel, under the tags and at the right edge. */
    private fun assertConfirms(label: String) {
        assertEquals(listOf(label), buttons())
        val field = rule.onNodeWithTag(COMPOSER_TEXT_TAG).fetchSemanticsNode().boundsInRoot
        val confirm = rule.onNodeWithText(label).fetchSemanticsNode()
        assertEquals("as high as the buttons of the panel", 52, confirm.size.height)
        assertEquals("at the right", field.right, confirm.boundsInRoot.right, 0.5f)
        // With the "+" at its left (ADR-252) it no longer fits in the right half of the narrowest panel: it is as wide as its
        // icon, its label and the room at its ends, and no wider.
        val text = rule.onNode(hasText(label), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val dp = rule.density.density
        assertEquals("as wide as its label: from its start", confirm.boundsInRoot.left + 48 * dp, text.left, 1f)
        assertEquals("as wide as its label: to its end", confirm.boundsInRoot.right - 24 * dp, text.right, 1f)
        assertTrue(rule.onNodeWithTag(TAG_FIELD_TAG).fetchSemanticsNode().boundsInRoot.bottom < confirm.boundsInRoot.top)
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).assertTextEquals(label)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theComposerConfirmsWithAPillOfThePanelAndHasNoOtherButton() {
        showComposer()
        assertConfirms("Agregar tarea")
        rule.onNode(hasText("Nota") and isSelectable()).performClick()
        assertConfirms("Agregar nota")
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theChildComposerConfirmsWithAPillOfThePanelAndHasNeitherSwitchNorOtherButton() {
        showComposer(mode = ComposerMode.CHILD)
        assertConfirms("Agregar tarea")
        rule.onAllNodes(isSelectable()).assertCountEquals(0)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun pressingTheButtonThatConfirmsShrinksIt() {
        showComposer()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")
        fun width(): Float = rule.onNode(hasText("Agregar tarea"), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.width
        val rest = width()
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(1_000)
        assertEquals(rest * 0.96f, width(), 0.5f)
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).performTouchInput { up() }
        assertEquals(listOf(Confirmed(NewEntryKind.TASK, "llamar", emptyList())), confirmed)
    }

    // --- ADR-160, ADR-243: a tag core does not accept is not added; a text that is only a prefix blocks -----------

    @Test
    fun aTagWithAnAccentShowsTheInlineErrorNamingTheAllowedCharactersWhenItIsTriedAndBlocksNothing() {
        showComposer()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")

        val field = rule.onNodeWithTag(TAG_FIELD_TAG)
        field.performTextInput("año")
        rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertDoesNotExist()

        val tries = listOf<() -> Unit>(
            { field.performTextInput(" ") },
            { field.performKeyInput { pressKey(Key.Enter) } },
            { field.performImeAction() },
        )
        for (trying in tries) {
            field.performTextReplacement("año")
            trying()
            rule.onNodeWithText(TAG_ERROR_TEXT, useUnmergedTree = true).assertExists()
            rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertExists()
            field.assertTextContains("año")
            rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).assertIsEnabled()
            field.performTextReplacement("añ")
            rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertDoesNotExist()
        }
        assertTrue("the error names the allowed characters", TAG_ERROR_TEXT.contains("A-Z") && TAG_ERROR_TEXT.contains("_"))

        field.performTextReplacement("año")
        field.performKeyInput { pressKey(Key.Enter) }
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).requestFocus().performKeyInput { pressKey(Key.Enter) }
        assertEquals("it is dropped", listOf(Confirmed(NewEntryKind.TASK, "llamar", emptyList())), confirmed)
    }

    /** The error is about what is typed: it does not come back by typing the same again. */
    @Test
    fun theErrorOfATriedTagGoesForGoodWhenWhatIsTypedChanges() {
        showComposer()
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("año ")
        rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertExists()

        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("s")
        rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextReplacement("año")
        rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun theErrorOfATriedTagSurvivesAFold() {
        val restoration = StateRestorationTester(rule)
        restoration.setContent { DotmarkTheme { Composer() } }
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("año ")
        rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertExists()

        restoration.emulateSavedInstanceStateRestore()

        rule.onNodeWithTag(TAG_FIELD_TAG).assertTextContains("año")
        rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertExists()
    }

    @Test
    fun anInvalidTagIsNeverCommittedAsAChipNorStrippedInSilenceAndBlocksNothing() {
        showComposer()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")

        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("año ")

        rule.onAllNodesWithText("AÑO").assertCountEquals(0)
        rule.onNodeWithTag(TAG_FIELD_TAG).assertTextContains("año")
        rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertExists()
        rule.onNodeWithTag(TAG_FIELD_TAG).performKeyInput { pressKey(Key.Enter) }
        rule.onAllNodesWithText("AÑO").assertCountEquals(0)
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).assertIsEnabled()
    }

    @Test
    fun correctingTheTagClearsTheError() {
        showComposer()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("año ")
        rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertExists()

        rule.onNodeWithTag(TAG_FIELD_TAG).performTextClearance()
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("ano")

        rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).assertIsEnabled()
    }

    @Test
    fun aTextThatIsOnlyATagPrefixShowsTheSameErrorAndBlocksTheConfirmation() {
        showComposer()

        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("\$A: ")

        rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertExists()
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).assertIsNotEnabled()

        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("hola")
        rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).assertIsEnabled()
    }

    @Test
    fun validTagsShowNoError() {
        showComposer()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")

        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("psico_2 ")

        rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithText("PSICO_2").assertExists()
    }

    // --- "Listo" of the keyboard ----------------------------------------------------------------------------------

    /** Counts how many times the keyboard is told to hide. */
    private class Keyboard : SoftwareKeyboardController {
        var hidden = 0

        override fun hide() {
            hidden++
        }

        override fun show() = Unit
    }

    private fun showComposerWithAKeyboard(): Keyboard {
        val keyboard = Keyboard()
        rule.setContent {
            CompositionLocalProvider(LocalSoftwareKeyboardController provides keyboard) { DotmarkTheme { Composer() } }
        }
        return keyboard
    }

    @Test
    fun listoInTheTagFieldAddsWhatIsTypedAndHidesTheKeyboard() {
        val keyboard = showComposerWithAKeyboard()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("nuevo")

        rule.onNodeWithTag(TAG_FIELD_TAG).performImeAction()

        rule.onNodeWithText("NUEVO").assertExists()
        rule.onNodeWithTag(TAG_FIELD_TAG).assertTextContains("")
        assertEquals("the keyboard hides", 1, keyboard.hidden)
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).performClick()
        assertEquals(listOf(Confirmed(NewEntryKind.TASK, "llamar", listOf("NUEVO"))), confirmed)
    }

    @Test
    fun listoInTheTagFieldWithAnInvalidNameShowsTheErrorAndWithNoneOnlyHidesTheKeyboard() {
        val keyboard = showComposerWithAKeyboard()
        rule.onNodeWithTag(TAG_FIELD_TAG).performImeAction()
        assertEquals("with nothing typed", 1, keyboard.hidden)
        rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertDoesNotExist()

        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("año")
        rule.onNodeWithTag(TAG_FIELD_TAG).performImeAction()
        assertEquals("with an invalid name", 2, keyboard.hidden)
        rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertExists()
        rule.onNodeWithTag(TAG_FIELD_TAG).assertTextContains("año")
    }

    @Test
    fun listoInTheTextFieldOnlyHidesTheKeyboard() {
        val keyboard = showComposerWithAKeyboard()
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("nuevo")
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")

        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performImeAction()

        assertEquals(1, keyboard.hidden)
        rule.onNodeWithTag(TAG_FIELD_TAG).assertTextContains("nuevo")
        rule.onAllNodesWithText("NUEVO").assertCountEquals(0)
        assertEquals(emptyList<Confirmed>(), confirmed)
    }

    @Test
    fun aHardwareEnterInTheTagFieldAddsWhatIsTypedOnceAndLeavesTheKeyboard() {
        val keyboard = showComposerWithAKeyboard()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("nuevo")

        rule.onNodeWithTag(TAG_FIELD_TAG).performKeyInput { pressKey(Key.Enter) }

        rule.onAllNodesWithText("NUEVO").assertCountEquals(1)
        assertEquals(0, keyboard.hidden)
        assertEquals("it does not confirm", emptyList<Confirmed>(), confirmed)
    }

    // --- TagField on its own --------------------------------------------------------------------------------------

    private fun showTagField(suggestions: List<String>) {
        rule.setContent {
            DotmarkTheme {
                var chosen by rememberSaveable { mutableStateOf(emptyList<String>()) }
                var pending by rememberSaveable { mutableStateOf("") }
                TagField(
                    chosen = chosen,
                    pending = pending,
                    suggestions = suggestions,
                    onChosenChange = { chosen = it },
                    onPendingChange = { pending = it },
                )
            }
        }
    }

    @Test
    fun theSuggestionsAreFilteredByThePrefixTypedAndATapAddsAnUppercaseChip() {
        showTagField(listOf("CASA", "PSICO"))
        rule.onNodeWithText("CASA").assertExists()
        rule.onNodeWithText("PSICO").assertExists()

        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("ps")
        rule.onAllNodesWithText("CASA").assertCountEquals(0)
        rule.onNodeWithText("PSICO").assertExists()

        rule.onNodeWithText("PSICO").performClick()

        // The chip stays, the suggestion is gone (a chosen tag is not offered again) and the input is clear.
        rule.onAllNodesWithText("PSICO").assertCountEquals(1)
        rule.onNodeWithText("CASA").assertExists()
        rule.onNodeWithTag(TAG_FIELD_TAG).assertTextContains("")
    }

    @Test
    fun aSpaceCommitsTheTypedTagAsAnUppercaseChipAndAChipTapRemovesIt() {
        showTagField(emptyList())

        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("nuevo ")

        rule.onNodeWithText("NUEVO").assertExists()
        rule.onNodeWithText("NUEVO").performClick()
        rule.onAllNodesWithText("NUEVO").assertCountEquals(0)
    }

    @Test
    fun enterCommitsTheTypedTag() {
        showTagField(emptyList())

        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("psico")
        rule.onNodeWithTag(TAG_FIELD_TAG).performKeyInput { pressKey(Key.Enter) }

        rule.onNodeWithText("PSICO").assertExists()
    }

    @Test
    fun withNoTagsInTheFileThereIsNoRowAndTypingIsFree() {
        showTagField(emptyList())

        rule.onNodeWithTag("tagRow").assertDoesNotExist()
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("libre")
        rule.onNodeWithTag(TAG_FIELD_TAG).assertTextContains("libre")
        rule.onNodeWithText("Crear «libre»").assertExists()
    }

    @Test
    fun aRowThatNoLongerMatchesTheInputOffersOnlyToCreateIt() {
        showTagField(listOf("CASA"))

        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("zz")

        rule.onAllNodesWithText("CASA").assertCountEquals(0)
        rule.onNodeWithText("Crear «zz»").assertExists()
    }
}
