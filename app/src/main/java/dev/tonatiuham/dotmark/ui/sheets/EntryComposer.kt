package dev.tonatiuham.dotmark.ui.sheets

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.core.insertion.NewEntryKind
import dev.tonatiuham.dotmark.domain.entryInputProblem
import dev.tonatiuham.dotmark.ui.components.ACTION_CLOSE
import dev.tonatiuham.dotmark.ui.components.GlassCircleIconButton
import dev.tonatiuham.dotmark.ui.components.GlassSegmented
import dev.tonatiuham.dotmark.ui.components.PanelIcon
import dev.tonatiuham.dotmark.ui.components.PrimaryPill
import dev.tonatiuham.dotmark.ui.components.drawChecklistIcon
import dev.tonatiuham.dotmark.ui.components.drawCrossIcon
import dev.tonatiuham.dotmark.ui.components.drawNoteIcon
import dev.tonatiuham.dotmark.ui.components.drawTagIcon
import dev.tonatiuham.dotmark.ui.components.lineInk
import dev.tonatiuham.dotmark.ui.layout.IconStroke
import dev.tonatiuham.dotmark.ui.layout.drawAddIcon
import dev.tonatiuham.dotmark.ui.morph.LocalMorphProgress
import dev.tonatiuham.dotmark.ui.morph.MorphKey
import dev.tonatiuham.dotmark.ui.morph.MorphKind
import dev.tonatiuham.dotmark.ui.morph.MorphSurface
import dev.tonatiuham.dotmark.ui.morph.MorphTokens
import dev.tonatiuham.dotmark.ui.morph.PanelLook
import dev.tonatiuham.dotmark.ui.morph.dragToClose
import dev.tonatiuham.dotmark.ui.morph.morphClose
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing
import kotlinx.coroutines.flow.first

/** Test tags of the composer. */
internal const val COMPOSER_TEXT_TAG = "composerText"
internal const val COMPOSER_CONFIRM_TAG = "composerConfirm"
internal const val COMPOSER_HANDLE_TAG = "composerHandle"

/** The title of the panel, also that of the composer of a child (spec 07 section 4.1, ADR-252). */
internal const val TITLE_CREATE = "Crear"

/** Labels and placeholders of the composer (UI-SPEC "Copywriting Contract"). */
internal const val LABEL_TASK = "Tarea"
internal const val LABEL_NOTE = "Nota"
internal const val PLACEHOLDER_TASK = "Escribe una tarea"
internal const val PLACEHOLDER_NOTE = "Escribe una nota"
internal const val CONFIRM_TASK = "Agregar tarea"
internal const val CONFIRM_NOTE = "Agregar nota"

/** The 48 dp touch target (spec 01 section 6). */
private val Target = 48.dp

// The look of the panel "Crear" (spec 07 section 4.1, ADR-252): proposals of the agent after the mockup, to be confirmed on
// the Fold as those of ADR-242 (d) were.

/** The top corners of the panel. */
private val PanelRadius = 32.dp

/** The drag handle, and how much of the ink of the fine lines it has. */
private val HandleWidth = 36.dp
private val HandleHeight = 4.dp
private const val HANDLE_ALPHA_DARK = 0.28f
private const val HANDLE_ALPHA_LIGHT = 0.22f

/** The icon at the start of a field, a little lighter in its stroke than those of the buttons. */
private val FieldIconSize = 22.dp
private const val FIELD_ICON_STROKE = 0.85f

/** The fill of the fields, white over the glass of the panel, and their fine edge. */
private const val FIELD_FILL_DARK = 0.07f
private const val FIELD_FILL_LIGHT = 0.55f
private const val FIELD_EDGE_DARK = 0.16f
private const val FIELD_EDGE_LIGHT = 0.18f

/** How the composer is used: a new entry under today's heading, or a child of the entry being edited. */
enum class ComposerMode { NEW, CHILD }

/**
 * Entry line breaks become spaces as they are typed or pasted: an entry is one markdown line (spec 07, ADR-055). Core
 * does the same on write; this keeps the field honest about what will be written.
 */
internal fun flattenLineBreaks(text: String): String = text.replace("\r\n", " ").replace('\r', ' ').replace('\n', ' ')

/**
 * The composer of new entries (spec 07, UI-SPEC "EditSheet and EntryComposer"): the glass panel "Crear" (spec 07 section 4.1,
 * ADR-252) the origin with [morphKey] becomes, the "+" unless it is told another (spec 18 section 3.4 row 1), with the focus
 * in the text field. From the top: the drag handle, the title, the text field and the tag field with their icons, the row of
 * tags, the segmented selector Tarea / Nota and, at the bottom, "×" and the primary button. The selector always starts on
 * Tarea (ADR-094) for [ComposerMode.NEW]; for [ComposerMode.CHILD] the kind is [startKind], chosen by the edit sheet action,
 * and there is no selector. The primary button follows the kind ("Agregar tarea" or "Agregar nota"), is dimmed and inert
 * for blank text and while [busy], and a hardware Enter confirms. "×", "Atrás", the scrim and a drag down on the handle
 * close it and write nothing. There is no date control: the date is the day of confirming (ADR-056).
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
        look = PanelLook(radius = PanelRadius, top = Spacing.sm),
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
        val colors = LocalDotmarkColors.current
        val fade = tween<Float>(if (LocalReduceMotion.current) MotionTokens.FADE_REDUCED_MS else MotionTokens.FADE_MS)
        val fields = composerFieldColors()
        Header(onDismiss)
        OutlinedTextField(
            value = text,
            onValueChange = { text = flattenLineBreaks(it) },
            modifier = Modifier
                .padding(top = Spacing.md)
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
                Crossfade(isNote, animationSpec = fade, label = "placeholder") { note ->
                    Text(if (note) PLACEHOLDER_NOTE else PLACEHOLDER_TASK, style = MaterialTheme.typography.bodyLarge)
                }
            },
            leadingIcon = {
                Crossfade(isNote, animationSpec = fade, label = "icon") { note ->
                    FieldIcon(if (note) NoteIcon else TaskIcon, colors.textSecondary)
                }
            },
            textStyle = MaterialTheme.typography.bodyLarge,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            shape = MaterialTheme.shapes.medium,
            colors = fields,
        )
        TagField(
            chosen = chosen,
            pending = pending,
            suggestions = suggestions,
            onChosenChange = { chosen = it },
            onPendingChange = { pending = it },
            modifier = Modifier.padding(top = Spacing.lg),
            error = tagError,
            colors = fields,
            leadingIcon = { FieldIcon(TagIcon, colors.textSecondary) },
        )
        if (mode == ComposerMode.NEW) {
            GlassSegmented(
                options = listOf(LABEL_TASK, LABEL_NOTE),
                selected = if (isNote) 1 else 0,
                onSelect = { isNote = it == 1 },
                modifier = Modifier.align(Alignment.End).padding(top = Spacing.lg).width(IntrinsicSize.Max),
                icons = listOf(TaskIcon, NoteIcon),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = if (mode == ComposerMode.NEW) Spacing.md else Spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassCircleIconButton(
                icon = { ink, stroke -> drawCrossIcon(ink, stroke) },
                description = ACTION_CLOSE,
                onClick = onDismiss,
                modifier = Modifier.morphClose(),
            )
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                PrimaryPill(
                    label = if (isNote) CONFIRM_NOTE else CONFIRM_TASK,
                    onClick = ::confirm,
                    modifier = Modifier.testTag(COMPOSER_CONFIRM_TAG),
                    icon = { ink, stroke -> drawAddIcon(ink, stroke) },
                    enabled = canConfirm,
                )
            }
        }
    }
}

/** The icons of the panel: a task, a note and a tag (spec 07 section 4.1). */
private val TaskIcon: PanelIcon = { ink, stroke -> drawChecklistIcon(ink, stroke) }
private val NoteIcon: PanelIcon = { ink, stroke -> drawNoteIcon(ink, stroke) }
private val TagIcon: PanelIcon = { ink, stroke -> drawTagIcon(ink, stroke) }

/** The icon at the start of a field of the panel. */
@Composable
private fun FieldIcon(icon: PanelIcon, ink: Color) {
    Canvas(Modifier.size(FieldIconSize)) { icon(ink, IconStroke.toPx() * FIELD_ICON_STROKE) }
}

/**
 * The top of the panel: the drag handle in the middle and the title "Crear" under it, at the start. A drag down on any of it
 * closes the panel as "Atrás" does ([dragToClose]).
 */
@Composable
private fun Header(onDismiss: () -> Unit) {
    val colors = LocalDotmarkColors.current
    Column(Modifier.fillMaxWidth().dragToClose(onDismiss)) {
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .size(HandleWidth, HandleHeight)
                .background(lineInk(colors).copy(alpha = if (colors.isDark) HANDLE_ALPHA_DARK else HANDLE_ALPHA_LIGHT), CircleShape)
                .testTag(COMPOSER_HANDLE_TAG),
        )
        Text(
            text = TITLE_CREATE,
            modifier = Modifier.padding(top = Spacing.md),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.textPrimary,
        )
    }
}

/**
 * The fields of the panel "Crear" (spec 07 section 4.1): glass a level lighter than the panel with a fine edge, and the edge
 * of the accent on the one with the focus.
 */
@Composable
private fun composerFieldColors(): TextFieldColors {
    val colors = LocalDotmarkColors.current
    val light = Color.White.copy(alpha = if (colors.isDark) FIELD_FILL_DARK else FIELD_FILL_LIGHT)
    val edge = lineInk(colors).copy(alpha = if (colors.isDark) FIELD_EDGE_DARK else FIELD_EDGE_LIGHT)
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedContainerColor = light,
        unfocusedContainerColor = light,
        errorContainerColor = light,
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = edge,
        errorBorderColor = colors.error,
        cursorColor = colors.textPrimary,
        errorCursorColor = colors.error,
        focusedPlaceholderColor = colors.textSecondary,
        unfocusedPlaceholderColor = colors.textSecondary,
        errorTextColor = colors.textPrimary,
        errorPlaceholderColor = colors.textSecondary,
        errorSupportingTextColor = colors.error,
        focusedLeadingIconColor = colors.textSecondary,
        unfocusedLeadingIconColor = colors.textSecondary,
        errorLeadingIconColor = colors.textSecondary,
    )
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
