package dev.tonatiuham.dotmark.ui.sheets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.isValidTagName
import dev.tonatiuham.dotmark.domain.tags.tagAccent
import dev.tonatiuham.dotmark.ui.components.TagChip
import dev.tonatiuham.dotmark.ui.morph.MorphEnd
import dev.tonatiuham.dotmark.ui.morph.morphElement
import dev.tonatiuham.dotmark.ui.morph.morphTag
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing
import dev.tonatiuham.dotmark.ui.theme.color
import java.util.Locale

/** Test tags of the tag field, its suggestion list and the rows of that list. */
internal const val TAG_FIELD_TAG = "tagInput"
internal const val TAG_SUGGESTIONS_TAG = "tagSuggestions"

/** Placeholder of the tag field (UI-SPEC "Composer placeholders, tags field"). */
internal const val TAG_FIELD_PLACEHOLDER = "Tags"

/**
 * The inline error of the tag field when a tag that was tried has characters core does not accept, or the text is only a
 * tag prefix (ADR-160; the wording is that of spec 07 section 3).
 */
internal const val TAG_ERROR_TEXT = "Los tags solo admiten letras A-Z sin acentos, dígitos y _."

/** Test tag of the inline error of the tag field. */
internal const val TAG_ERROR_TAG = "tagError"

/** Click label of a chosen tag chip: a tap removes it. */
internal const val ACTION_REMOVE_TAG = "Quitar"

/** The 48 dp touch target of chips that act and of suggestion rows (spec 01 section 6). */
private val Target = 48.dp

/** The colors of the text fields of the sheets: no accent, which is reserved (UI-SPEC "Color", accent list). */
@Composable
internal fun sheetTextFieldColors(): TextFieldColors {
    val colors = LocalDotmarkColors.current
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedBorderColor = colors.textSecondary,
        unfocusedBorderColor = colors.overlay,
        errorBorderColor = colors.error,
        cursorColor = colors.textPrimary,
        errorCursorColor = colors.error,
        focusedPlaceholderColor = colors.textSecondary,
        unfocusedPlaceholderColor = colors.textSecondary,
        errorTextColor = colors.textPrimary,
        errorPlaceholderColor = colors.textSecondary,
        errorSupportingTextColor = colors.error,
    )
}

/**
 * The tag field of the composer and the edit sheet (spec 07 section 3, spec 09): the chosen tags as removable
 * uppercase chips, the input where a new tag is typed and, directly below, an in-window list of the file's tags that are
 * not chosen yet and start with what was typed (no `DropdownMenu`: that is a separate window). The list is not
 * composed at all when there is nothing to suggest, so a file with no tags allows free typing only. A tag is committed
 * with a space or Enter, or by tapping a suggestion; it is shown and kept uppercase.
 *
 * The state is hoisted: [chosen] are the committed tags, [pending] the text being typed, which is not a tag until it is
 * committed (ADR-243). The "Listo" of the keyboard commits it too, and hides the keyboard. Characters core does not accept
 * are never removed in silence (ADR-160): a word that is not a valid tag is not committed and stays in the input, with the
 * error under it until something else is typed. [error], when set, is what keeps the sheet from confirming, shown there too.
 *
 * The chosen chips travel with the [morph] they are in (spec 18 section 3.3).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagField(
    chosen: List<String>,
    pending: String,
    suggestions: List<String>,
    onChosenChange: (List<String>) -> Unit,
    onPendingChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    morph: MorphEnd? = null,
) {
    val colors = LocalDotmarkColors.current

    /** Commits the valid [names] in order on top of [chosen]; a name already chosen is not added twice. */
    fun commit(names: List<String>) {
        var next = chosen
        names.filter(::isValidTagName).map { it.uppercase(Locale.ROOT) }.forEach { tag -> if (tag !in next) next = next + tag }
        if (next != chosen) onChosenChange(next)
    }

    /** The last name that was tried and refused. */
    var refused by rememberSaveable { mutableStateOf("") }
    SideEffect { if (refused != pending) refused = "" }

    /** Leaves [text] in the input after trying to commit it. */
    fun refuse(text: String) {
        refused = text
        onPendingChange(text)
    }

    /** What is typed becomes a tag, if it is a valid one. */
    fun commitPending() {
        if (isValidTagName(pending)) {
            commit(listOf(pending))
            onPendingChange("")
        } else {
            refuse(pending)
        }
    }

    Column(modifier.fillMaxWidth()) {
        if (chosen.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                modifier = Modifier.padding(bottom = Spacing.sm),
            ) {
                chosen.forEach { tag ->
                    Box(
                        modifier = Modifier
                            .heightIn(min = Target)
                            .clickable(onClickLabel = ACTION_REMOVE_TAG, role = Role.Button) {
                                onChosenChange(chosen - tag)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        TagChip(name = tag, color = tagAccent(tag).color(), modifier = Modifier.morphElement(morph, morphTag(tag)))
                    }
                }
            }
        }
        val message = error ?: TAG_ERROR_TEXT.takeIf { refused.isNotEmpty() && refused == pending }
        OutlinedTextField(
            value = pending,
            onValueChange = { typed ->
                if (typed.none(Char::isWhitespace)) {
                    onPendingChange(typed)
                } else {
                    // A space (or a pasted list) ends a tag: every complete word is committed, the last stays typed. From
                    // the first word that is not a valid tag on, nothing is committed and the words stay in the input.
                    val words = typed.split(Regex("\\s+"))
                    val firstInvalid = words.dropLast(1).indexOfFirst { !isValidTagName(it) && it.isNotEmpty() }
                    if (firstInvalid < 0) {
                        commit(words.dropLast(1))
                        onPendingChange(words.last())
                    } else {
                        commit(words.take(firstInvalid))
                        refuse(words.drop(firstInvalid).joinToString(""))
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag(TAG_FIELD_TAG)
                .onPreviewKeyEvent { event ->
                    if (event.key == Key.Enter || event.key == Key.NumPadEnter) {
                        // Taken here, both ways, so the field never turns it into "Listo".
                        if (event.type == KeyEventType.KeyDown) commitPending()
                        true
                    } else {
                        false
                    }
                },
            placeholder = { Text(TAG_FIELD_PLACEHOLDER, style = MaterialTheme.typography.bodyLarge) },
            textStyle = MaterialTheme.typography.bodyLarge,
            singleLine = true,
            isError = message != null,
            supportingText = message?.let {
                { Text(it, modifier = Modifier.testTag(TAG_ERROR_TAG), style = MaterialTheme.typography.bodySmall) }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    commitPending()
                    defaultKeyboardAction(ImeAction.Done)
                },
            ),
            shape = MaterialTheme.shapes.medium,
            colors = sheetTextFieldColors(),
        )
        val remaining = suggestions
            .filter { name -> chosen.none { it.equals(name, ignoreCase = true) } }
            .filter { name -> name.startsWith(pending, ignoreCase = true) }
        if (remaining.isNotEmpty()) {
            Column(Modifier.fillMaxWidth().testTag(TAG_SUGGESTIONS_TAG)) {
                remaining.forEach { name ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Target)
                            .clickable(role = Role.Button) {
                                commit(listOf(name))
                                onPendingChange("")
                            }
                            .padding(horizontal = Spacing.md),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            text = name.uppercase(Locale.ROOT),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary,
                        )
                    }
                }
            }
        }
    }
}
