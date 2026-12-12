package dev.tonatiuham.dotmark.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.domain.entryInputProblem
import dev.tonatiuham.dotmark.ui.components.ActionPill
import dev.tonatiuham.dotmark.ui.components.ActionPillLook
import dev.tonatiuham.dotmark.ui.morph.LocalMorphProgress
import dev.tonatiuham.dotmark.ui.morph.MorphKey
import dev.tonatiuham.dotmark.ui.morph.MorphKind
import dev.tonatiuham.dotmark.ui.morph.MorphSurface
import dev.tonatiuham.dotmark.ui.morph.MorphTokens
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing
import kotlinx.coroutines.flow.first

/** Test tags of the composer. */
internal const val COMPOSER_TEXT_TAG = "composerText"
internal const val COMPOSER_CONFIRM_TAG = "composerConfirm"

/** Labels and placeholders of the composer (UI-SPEC "Copywriting Contract"). */
internal const val LABEL_TASK = "Tarea"
internal const val LABEL_NOTE = "Nota"
internal const val PLACEHOLDER_TASK = "Escribe una tarea"
internal const val PLACEHOLDER_NOTE = "Escribe una nota"
internal const val CONFIRM_TASK = "Agregar tarea"
internal const val CONFIRM_NOTE = "Agregar nota"

/** The 48 dp touch target (spec 01 section 6). */
private val Target = 48.dp

/** How the composer is used: a new entry under today's heading, or a child of the entry being edited. */
enum class ComposerMode { NEW, CHILD }

/**
 * Entry line breaks become spaces as they are typed or pasted: an entry is one markdown line (spec 07, ADR-055). Core
 * does the same on write; this keeps the field honest about what will be written.
 */
internal fun flattenLineBreaks(text: String): String = text.replace("\r\n", " ").replace('\r', ' ').replace('\n', ' ')

/**
 * The composer of new entries (spec 07, UI-SPEC "EditSheet and EntryComposer"): the glass panel the origin with [morphKey]
 * becomes, the "+" unless it is told another (spec 18 section 3.4 row 1), with the focus in the text field. The
 * Tarea/Nota switch always starts on Tarea (ADR-094) for [ComposerMode.NEW]; for [ComposerMode.CHILD] the kind is
 * [startKind], chosen by the edit sheet action, and the switch is hidden. The confirm button follows the kind ("Agregar
 * tarea" or "Agregar nota"), is disabled for blank text and while [busy], and a hardware Enter confirms. There is no date control: the date is the day of confirming (ADR-056).
 * The tags passed to [onConfirm] are the assigned ones and no other: what is left typed in the tag field is dropped (ADR-243).
 *
 * The typed values survive a configuration change (fold, unfold), so a half-written entry is not lost. They belong to [id],
 * the opening: the panel is the same one for another [id], even in the middle of its close, and only what is in it starts
 * again. [onReopen] is what a tap that turns its close round does ([MorphSurface]).
 */
@Composable
fun EntryComposer(
    mode: ComposerMode,
    suggestions: List<String>,
    busy: Boolean,
    onConfirm: (NewEntryKind, String, List<String>) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    startKind: NewEntryKind = NewEntryKind.TASK,
    visible: Boolean = true,
    morphKey: MorphKey = MorphKey.Plus,
    id: Any = Unit,
    onReopen: () -> Unit = {},
) {
    val startsAsNote = mode == ComposerMode.CHILD && startKind == NewEntryKind.NOTE
    val drafts = LocalSheetDrafts.current
    // Above the screens, so the text outlives a file that cannot be read for a moment (ADR-251 (b)).
    val draft = if (drafts != null) {
        remember(drafts, id) { drafts.of(id) { ComposerDraft(startsAsNote) } }
    } else {
        key(id) { rememberComposerDraft(isNote = startsAsNote) }
    }
    var text by draft.text
    var isNote by draft.isNote
    var chosen by draft.chosen
    var pending by draft.pending

    val kind = if (isNote) NewEntryKind.NOTE else NewEntryKind.TASK
    // ADR-160, ADR-243: a text that is only a tag prefix blocks the confirmation, with an inline error. What is left
    // typed in the tag field is not a tag and blocks nothing.
    val tagError = if (entryInputProblem(text, chosen) != null) TAG_ERROR_TEXT else null
    val canConfirm = text.isNotBlank() && !busy && tagError == null
    fun confirm() {
        if (canConfirm) onConfirm(kind, text, chosen)
    }

    MorphSurface(
        key = morphKey,
        open = visible,
        kind = MorphKind.Panel,
        title = if (isNote) CONFIRM_NOTE else CONFIRM_TASK,
        onDismiss = onDismiss,
        modifier = modifier,
        onReopen = onReopen,
    ) {
        val progress = LocalMorphProgress.current
        val focus = remember { FocusRequester() }
        val keyboard = LocalSoftwareKeyboardController.current
        LaunchedEffect(id, visible) {
            if (!visible) return@LaunchedEffect
            // The keyboard moves the composer, so it waits until most of the flight is over.
            snapshotFlow { progress() }.first { it >= MorphTokens.FOCUS_FROM }
            focus.requestFocus()
            // The field of a composer that opens again never lost the focus, but its keyboard left with the close.
            keyboard?.show()
        }
        if (mode == ComposerMode.NEW) {
            KindSwitch(isNote = isNote, onChange = { isNote = it })
        }
        OutlinedTextField(
            value = text,
            onValueChange = { text = flattenLineBreaks(it) },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focus)
                .testTag(COMPOSER_TEXT_TAG)
                .onPreviewKeyEvent { event ->
                    // A physical keyboard's Enter confirms; it never inserts a line break (spec 07 section 4).
                    if (event.key == Key.Enter || event.key == Key.NumPadEnter) {
                        if (event.type == KeyEventType.KeyDown) confirm()
                        true
                    } else {
                        false
                    }
                },
            placeholder = {
                Text(if (isNote) PLACEHOLDER_NOTE else PLACEHOLDER_TASK, style = MaterialTheme.typography.bodyLarge)
            },
            textStyle = MaterialTheme.typography.bodyLarge,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            shape = MaterialTheme.shapes.medium,
            colors = sheetTextFieldColors(),
        )
        TagField(
            chosen = chosen,
            pending = pending,
            suggestions = suggestions,
            onChosenChange = { chosen = it },
            onPendingChange = { pending = it },
            modifier = Modifier.padding(top = Spacing.lg),
            error = tagError,
        )
        Box(Modifier.fillMaxWidth().padding(top = Spacing.lg), contentAlignment = Alignment.CenterEnd) {
            ActionPill(
                label = if (isNote) CONFIRM_NOTE else CONFIRM_TASK,
                onClick = ::confirm,
                modifier = Modifier.testTag(COMPOSER_CONFIRM_TAG),
                look = ActionPillLook.ACCENT,
                enabled = canConfirm,
            )
        }
    }
}

/** What is typed in a composer. */
private class ComposerDraft(
    val text: MutableState<String>,
    val isNote: MutableState<Boolean>,
    val chosen: MutableState<List<String>>,
    val pending: MutableState<String>,
) {
    constructor(isNote: Boolean) : this(mutableStateOf(""), mutableStateOf(isNote), mutableStateOf(emptyList()), mutableStateOf(""))
}

@Composable
private fun rememberComposerDraft(isNote: Boolean): ComposerDraft {
    val text = rememberSaveable { mutableStateOf("") }
    val note = rememberSaveable { mutableStateOf(isNote) }
    val chosen = rememberSaveable { mutableStateOf(emptyList<String>()) }
    val pending = rememberSaveable { mutableStateOf("") }
    return remember { ComposerDraft(text, note, chosen, pending) }
}

/** The Tarea/Nota switch as one 48 dp toggle: the labels name the two sides and the switch is on for a note. */
@Composable
private fun KindSwitch(isNote: Boolean, onChange: (Boolean) -> Unit) {
    val colors = LocalDotmarkColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Target)
            .toggleable(value = isNote, role = Role.Switch, onValueChange = onChange)
            .padding(bottom = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Text(
            text = LABEL_TASK,
            style = MaterialTheme.typography.labelLarge,
            color = if (isNote) colors.textSecondary else colors.textPrimary,
        )
        Switch(
            checked = isNote,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.textPrimary,
                uncheckedTrackColor = colors.surface,
                uncheckedBorderColor = colors.overlay,
            ),
        )
        Text(
            text = LABEL_NOTE,
            style = MaterialTheme.typography.labelLarge,
            color = if (isNote) colors.textPrimary else colors.textSecondary,
        )
    }
}

/**
 * The single accent confirm button of a sheet (UI-SPEC accent list, item 4): 48 dp high, pill shaped, `onAccent` content.
 * Disabled it keeps the neutral surface so the sheet never shows a second accent control.
 */
@Composable
internal fun ConfirmButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonModifier: Modifier = Modifier,
) {
    val colors = LocalDotmarkColors.current
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = buttonModifier.heightIn(min = Target),
            shape = RoundedCornerShape(percent = 50),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accent,
                contentColor = colors.onAccent,
                disabledContainerColor = colors.surface,
                disabledContentColor = colors.textDim,
            ),
        ) {
            Text(text = label, style = MaterialTheme.typography.labelLarge)
        }
    }
}
