package dev.tonatiuham.dotmark.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_CONFIRM_TAG
import dev.tonatiuham.dotmark.ui.sheets.COMPOSER_TEXT_TAG
import dev.tonatiuham.dotmark.ui.sheets.ComposerMode
import dev.tonatiuham.dotmark.ui.sheets.EntryComposer
import dev.tonatiuham.dotmark.ui.sheets.TAG_ERROR_TAG
import dev.tonatiuham.dotmark.ui.sheets.TAG_ERROR_TEXT
import dev.tonatiuham.dotmark.ui.sheets.TAG_FIELD_TAG
import dev.tonatiuham.dotmark.ui.sheets.TAG_SUGGESTIONS_TAG
import dev.tonatiuham.dotmark.ui.sheets.TagField
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** CRE-01 and the composer rules of spec 07: the switch, the confirm gating, line breaks, Enter and the tag field. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ComposerTest {
    @get:Rule val rule = createComposeRule()

    private data class Confirmed(val kind: NewEntryKind, val text: String, val tags: List<String>)

    private val confirmed = mutableListOf<Confirmed>()
    private var busy by mutableStateOf(false)

    private fun showComposer(
        mode: ComposerMode = ComposerMode.NEW,
        startKind: NewEntryKind = NewEntryKind.TASK,
        suggestions: List<String> = listOf("CASA", "PSICO"),
        busyOnConfirm: Boolean = false,
    ) {
        rule.setContent {
            DotmarkTheme {
                EntryComposer(
                    mode = mode,
                    startKind = startKind,
                    suggestions = suggestions,
                    busy = busy,
                    onConfirm = { kind, text, tags ->
                        confirmed += Confirmed(kind, text, tags)
                        if (busyOnConfirm) busy = true
                    },
                    onDismiss = {},
                )
            }
        }
    }

    @Test
    fun opensOnTareaWithTheFocusInTheTextFieldAndTheTaskLabels() {
        showComposer()

        rule.onNodeWithTag(COMPOSER_TEXT_TAG).assertIsFocused()
        rule.onNodeWithText("Agregar tarea").assertExists()
        rule.onNodeWithText("Escribe una tarea").assertExists()
        rule.onAllNodesWithText("Agregar nota").assertCountEquals(0)
        rule.onNode(isToggleable()).assertIsOff()
    }

    @Test
    fun switchingToNotaRelabelsTheConfirmButtonAndThePlaceholder() {
        showComposer()

        rule.onNode(isToggleable()).performClick()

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
    fun aTagTypedButNotCommittedIsPartOfTheConfirmedTags() {
        showComposer()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("casa ")
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("psico")

        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).performClick()

        assertEquals(listOf(Confirmed(NewEntryKind.TASK, "llamar", listOf("CASA", "PSICO"))), confirmed)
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

    // --- ADR-160: tags core does not accept block the confirmation ------------------------------------------------

    @Test
    fun aTagWithAnAccentShowsTheInlineErrorNamingTheAllowedCharactersAndBlocksTheConfirmation() {
        showComposer()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")

        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("año")

        rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertExists()
        rule.onNodeWithText(TAG_ERROR_TEXT, useUnmergedTree = true).assertExists()
        assertTrue("the error names the allowed characters", TAG_ERROR_TEXT.contains("A-Z") && TAG_ERROR_TEXT.contains("_"))
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).assertIsNotEnabled()
        rule.onNodeWithTag(TAG_FIELD_TAG).assertTextContains("año")
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performKeyInput { pressKey(Key.Enter) }
        assertEquals("a hardware Enter does not confirm either", emptyList<Confirmed>(), confirmed)
    }

    @Test
    fun anInvalidTagIsNeverCommittedAsAChipNorStrippedInSilence() {
        showComposer()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")

        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("año ")

        rule.onAllNodesWithText("AÑO").assertCountEquals(0)
        rule.onNodeWithTag(TAG_FIELD_TAG).assertTextContains("año")
        rule.onNodeWithTag(TAG_ERROR_TAG, useUnmergedTree = true).assertExists()
        rule.onNodeWithTag(TAG_FIELD_TAG).performKeyInput { pressKey(Key.Enter) }
        rule.onAllNodesWithText("AÑO").assertCountEquals(0)
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).assertIsNotEnabled()
    }

    @Test
    fun correctingTheTagClearsTheErrorAndEnablesTheConfirmation() {
        showComposer()
        rule.onNodeWithTag(COMPOSER_TEXT_TAG).performTextInput("llamar")
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("año")
        rule.onNodeWithTag(COMPOSER_CONFIRM_TAG).assertIsNotEnabled()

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
    fun withNoTagsInTheFileThereIsNoSuggestionListAndTypingIsFree() {
        showTagField(emptyList())

        rule.onNodeWithTag(TAG_SUGGESTIONS_TAG).assertDoesNotExist()
        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("libre")
        rule.onNodeWithTag(TAG_SUGGESTIONS_TAG).assertDoesNotExist()
        rule.onNodeWithTag(TAG_FIELD_TAG).assertTextContains("libre")
    }

    @Test
    fun aSuggestionListNoLongerMatchingTheInputDisappears() {
        showTagField(listOf("CASA"))

        rule.onNodeWithTag(TAG_FIELD_TAG).performTextInput("zz")

        rule.onNodeWithTag(TAG_SUGGESTIONS_TAG).assertDoesNotExist()
    }
}
