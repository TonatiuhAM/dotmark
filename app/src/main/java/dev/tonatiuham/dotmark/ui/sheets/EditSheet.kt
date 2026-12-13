package dev.tonatiuham.dotmark.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.domain.entryInputProblem
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.ui.components.ActionPill
import dev.tonatiuham.dotmark.ui.components.ActionPillLook
import dev.tonatiuham.dotmark.ui.components.PanelIcon
import dev.tonatiuham.dotmark.ui.components.drawBinIcon
import dev.tonatiuham.dotmark.ui.components.drawChecklistIcon
import dev.tonatiuham.dotmark.ui.components.drawNoteIcon
import dev.tonatiuham.dotmark.ui.components.drawSwapIcon
import dev.tonatiuham.dotmark.ui.morph.MORPH_TEXT
import dev.tonatiuham.dotmark.ui.morph.MorphEnd
import dev.tonatiuham.dotmark.ui.morph.MorphKey
import dev.tonatiuham.dotmark.ui.morph.MorphKind
import dev.tonatiuham.dotmark.ui.morph.MorphSurface
import dev.tonatiuham.dotmark.ui.morph.isTravelling
import dev.tonatiuham.dotmark.ui.morph.morphElement
import dev.tonatiuham.dotmark.ui.morph.morphSource
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing

/** Test tags of the edit sheet. */
internal const val EDIT_TEXT_TAG = "editText"
internal const val EDIT_SAVE_TAG = "editSave"

/** Test tag of the text of the edit sheet while it flies. */
internal const val MORPH_TEXT_TAG = "morphText"

/** Labels of the edit sheet (UI-SPEC "Copywriting Contract"; spec 06 section 3.4, spec 08). */
internal const val ACTION_SAVE = "Guardar cambios"
internal const val ACTION_ADD_SUBTASK = "Añadir subtarea"
internal const val ACTION_ADD_SUBNOTE = "Añadir subnota"
internal const val ACTION_CONVERT_TO_TASK = "Convertir en tarea"
internal const val ACTION_CONVERT_TO_NOTE = "Convertir en nota"
internal const val ACTION_DELETE = "Borrar"

/**
 * The edit sheet of an entry (spec 06 section 3.4, spec 08, UI-SPEC "EditSheet and EntryComposer"): the glass panel the
 * card with [morphKey] becomes (spec 18 section 3.3). From top to bottom (section 3.4.1, ADR-239): the text, the tags, the
 * actions in two columns and the foot. The actions are those that apply, in this order: "Añadir subtarea" and "Añadir
 * subnota" (first-level entries only, ADR-037) and "Convertir en tarea" (notes only) or "Convertir en nota" (pending tasks
 * only, whose state is not lost, ADR-240). Adding a child hands over what was typed, which is saved first when it changed
 * (ADR-251 (c)). In the foot, "Borrar" ([onDelete]) asks whether to delete the entry with its
 * children ([DeleteConfirm], which it becomes) and "Guardar cambios" is the single accent button; it is disabled for blank
 * text and while [busy], and so are the conversion and the two child actions, which save what was typed too (ADR-257 (e)). Every button is disabled while [busy],
 * so a second tap cannot run a write twice.
 *
 * [initialTags] are the entry's own tags (not the ones inherited from its parent), so saving never writes an inherited
 * tag into the line. A malformed entry has no entry text core can rewrite or delete, so its sheet offers the fixes
 * only: "Corregir", which expands "Pasar a nivel superior" and, when [canMakeChild], "Hacer subtarea de la anterior";
 * [fixExpanded] opens them at once.
 *
 * What is typed belongs to [id], the opening: the panel is the same one for another [id], even in the middle of its close,
 * and only what is in it starts again. In a flight the text and the chips go between the card and the panel. [onReopen] is what a tap that turns its close round does ([MorphSurface]).
 */
@Composable
fun EditSheet(
    row: EntryRow,
    suggestions: List<String>,
    busy: Boolean,
    canMakeChild: Boolean,
    onSave: (String, List<String>) -> Unit,
    onAddChild: (NewEntryKind, String, List<String>) -> Unit,
    onConvert: (String, List<String>) -> Unit,
    onFixHoist: () -> Unit,
    onFixChild: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    initialTags: List<String> = row.tags,
    fixExpanded: Boolean = false,
    visible: Boolean = true,
    morphKey: MorphKey = MorphKey.Row(row.key),
    id: Any = Unit,
    onReopen: () -> Unit = {},
) {
    val colors = LocalDotmarkColors.current
    val malformed = row.kind == RowKind.Malformed
    val drafts = LocalSheetDrafts.current
    // Above the screens, so the text outlives a file that cannot be read for a moment (ADR-251 (b)).
    val draft = if (drafts != null) {
        remember(drafts, id) { drafts.of(id) { EditDraft(row.text, initialTags, fixExpanded) } }
    } else {
        key(id) { rememberEditDraft(row.text, initialTags, fixExpanded) }
    }
    var text by draft.text
    var chosen by draft.chosen
    var pending by draft.pending
    var showFix by draft.showFix
    // ADR-160, ADR-243: a text that is only a tag prefix blocks saving, with an inline error. What is left typed in the tag
    // field is not a tag and blocks nothing.
    val tagError = if (!malformed && entryInputProblem(text, chosen) != null) TAG_ERROR_TEXT else null
    val canSave = text.isNotBlank() && !busy && tagError == null

    MorphSurface(
        key = morphKey,
        open = visible,
        kind = MorphKind.Panel,
        title = if (malformed) ACTION_FIX else ACTION_SAVE,
        onDismiss = onDismiss,
        modifier = modifier,
        onReopen = onReopen,
    ) {
        val morph = remember(morphKey) { MorphEnd(morphKey, inSurface = true) }
        if (malformed) {
            // Core rewrites and deletes entries only; a malformed line is fixed first (spec 03 section 3.9).
            Text(
                text = row.text,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
                modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.sm).morphElement(morph, MORPH_TEXT),
            )
        } else {
            val travels = isTravelling(morph)
            Box(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = flattenLineBreaks(it) },
                    modifier = Modifier.fillMaxWidth().testTag(EDIT_TEXT_TAG),
                    textStyle = MaterialTheme.typography.bodyLarge,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    shape = MaterialTheme.shapes.medium,
                    colors = if (travels) sheetTextFieldColors().withoutText() else sheetTextFieldColors(),
                )
                if (travels) TravellingText(text, morph)
            }
            TagField(
                chosen = chosen,
                pending = pending,
                suggestions = suggestions,
                onChosenChange = { chosen = it },
                onPendingChange = { pending = it },
                modifier = Modifier.padding(top = Spacing.lg),
                error = tagError,
                morph = morph,
            )
        }
        if (malformed) {
            Column(Modifier.padding(top = Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
                ActionPill(ACTION_FIX, onClick = { showFix = true }, modifier = Modifier.fillMaxWidth(), enabled = !busy)
                if (showFix) {
                    MalformedFixChoice(canMakeChild = canMakeChild, onHoist = onFixHoist, onChild = onFixChild, enabled = !busy)
                }
            }
        } else {
            val actions = buildList {
                if (row.firstLevel) {
                    // They save what was typed first, so they are disabled when it cannot be saved, as "Convertir" (ADR-257 (e)).
                    add(PanelAction(ACTION_ADD_SUBTASK, DrawScope::drawChecklistIcon, canSave, NewEntryKind.TASK) { if (canSave) onAddChild(NewEntryKind.TASK, text, chosen) })
                    add(PanelAction(ACTION_ADD_SUBNOTE, DrawScope::drawNoteIcon, canSave, NewEntryKind.NOTE) { if (canSave) onAddChild(NewEntryKind.NOTE, text, chosen) })
                }
                conversionOf(row.kind)?.let { label ->
                    add(PanelAction(label, DrawScope::drawSwapIcon, canSave) { if (canSave) onConvert(text, chosen) })
                }
            }
            ActionGrid(actions)
            PanelFoot(
                canDelete = !busy,
                onDelete = onDelete,
                canSave = canSave,
                onSave = { if (canSave) onSave(text, chosen) },
            )
        }
    }
}

/** One of the actions of the panel; the composer of a [child] of that kind comes out of it. */
private class PanelAction(
    val label: String,
    val icon: PanelIcon,
    val enabled: Boolean,
    val child: NewEntryKind? = null,
    val onClick: () -> Unit,
)

/** The [actions] in two columns, in order: one that is alone in its row is at the left (spec 06 section 3.4.1 point 4). */
@Composable
private fun ActionGrid(actions: List<PanelAction>) {
    for (pair in actions.chunked(2)) {
        Row(
            // One is as high as the other, even if the label of only one of them takes two lines.
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.lg).height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            for (action in pair) {
                ActionPill(
                    label = action.label,
                    onClick = action.onClick,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(action.child?.let { Modifier.morphSource(MorphKey.Child(it)) } ?: Modifier),
                    icon = action.icon,
                    enabled = action.enabled,
                )
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

/** The foot of the panel, further from what is over it than anything else (spec 06 section 3.4.1 point 5). */
@Composable
private fun PanelFoot(canDelete: Boolean, onDelete: () -> Unit, canSave: Boolean, onSave: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.xxl),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ActionPill(
            label = ACTION_DELETE,
            onClick = onDelete,
            modifier = Modifier.morphSource(MorphKey.Delete),
            look = ActionPillLook.DELETE,
            icon = DrawScope::drawBinIcon,
            enabled = canDelete,
        )
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            ActionPill(
                label = ACTION_SAVE,
                onClick = onSave,
                modifier = Modifier.testTag(EDIT_SAVE_TAG),
                look = ActionPillLook.ACCENT,
                enabled = canSave,
            )
        }
    }
}

/** The conversion an entry of [kind] offers, or null with none (spec 06 section 3.4.2). */
private fun conversionOf(kind: RowKind): String? = when (kind) {
    RowKind.Note -> ACTION_CONVERT_TO_TASK
    is RowKind.Task -> ACTION_CONVERT_TO_NOTE.takeIf { kind.state == TaskState.PENDING }
    RowKind.Malformed -> null
}

/** The colors of a field whose text is drawn by [TravellingText]. */
private fun TextFieldColors.withoutText(): TextFieldColors = copy(
    focusedTextColor = Color.Transparent,
    unfocusedTextColor = Color.Transparent,
    errorTextColor = Color.Transparent,
)

/**
 * The [text] of the field in its place, on its way to the card or from it: only the text of a field flies, and not its box.
 */
@Composable
private fun TravellingText(text: String, morph: MorphEnd) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = LocalDotmarkColors.current.textPrimary,
        modifier = Modifier
            .padding(OutlinedTextFieldDefaults.contentPadding())
            .morphElement(morph, MORPH_TEXT)
            .clearAndSetSemantics { testTag = MORPH_TEXT_TAG },
    )
}

/** What is typed and chosen in an edit sheet. */
private class EditDraft(
    val text: MutableState<String>,
    val chosen: MutableState<List<String>>,
    val pending: MutableState<String>,
    val showFix: MutableState<Boolean>,
) {
    constructor(text: String, tags: List<String>, fixExpanded: Boolean) :
        this(mutableStateOf(text), mutableStateOf(tags), mutableStateOf(""), mutableStateOf(fixExpanded))
}

@Composable
private fun rememberEditDraft(text: String, tags: List<String>, fixExpanded: Boolean): EditDraft {
    val typed = rememberSaveable { mutableStateOf(text) }
    val chosen = rememberSaveable { mutableStateOf(tags) }
    val pending = rememberSaveable { mutableStateOf("") }
    val showFix = rememberSaveable { mutableStateOf(fixExpanded) }
    return remember { EditDraft(typed, chosen, pending, showFix) }
}
