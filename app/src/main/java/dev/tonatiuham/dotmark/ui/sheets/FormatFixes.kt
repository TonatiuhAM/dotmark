package dev.tonatiuham.dotmark.ui.sheets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.core.writer.FixBatch
import dev.tonatiuham.dotmark.core.writer.FixKind
import dev.tonatiuham.dotmark.domain.HeadingFixPreview
import dev.tonatiuham.dotmark.domain.projection.FormatProblem
import dev.tonatiuham.dotmark.domain.projection.FormatProblemList
import dev.tonatiuham.dotmark.domain.projection.ProblemKind
import dev.tonatiuham.dotmark.ui.components.ActionPill
import dev.tonatiuham.dotmark.ui.morph.MorphKey
import dev.tonatiuham.dotmark.ui.morph.MorphKind
import dev.tonatiuham.dotmark.ui.morph.MorphSurface
import dev.tonatiuham.dotmark.ui.morph.morphClose
import dev.tonatiuham.dotmark.ui.morph.morphSource
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing

/** Test tags of the format-problem list and its rows. */
internal const val FORMAT_LIST_TAG = "formatProblemsList"
internal const val FORMAT_FIX_ALL_TAG = "formatFixAll"
internal const val FIX_ALL_SHEET_TAG = "fixAllSheet"
internal const val FIX_ALL_CONFIRM_TAG = "fixAllConfirm"

/** Copy of the format fixes (UI-SPEC "Copywriting Contract"; spec 03 section 3.9). */
internal const val FIX_HOIST = "Pasar a nivel superior"
internal const val FIX_CHILD = "Hacer subtarea de la anterior"
internal const val ACTION_FIX = "Corregir"
internal const val ACTION_FIX_HEADING = "Corregir encabezado"
internal const val ACTION_LEAVE_AS_IS = "Dejar como está"
internal const val ACTION_FIX_ALL = "Corregir todo"
internal const val TITLE_FIX_ALL = "Corregir todo"
internal const val TITLE_FORMAT_PROBLEMS = "Problemas de formato"
internal const val TEXT_CANNOT_FIX_HEADING = "No se puede corregir: el mes no se lee o la fecha no existe."

/** "Se cambiará «{heading actual}» por «{heading nuevo}»." (UI-SPEC "Heading fix confirmation"). */
internal fun headingFixSentence(current: String, preview: String): String = "Se cambiará «$current» por «$preview»."

/** The 48 dp touch target (spec 01 section 6). */
private val Target = 48.dp

/** The tallest the list of changes of "Corregir todo" grows before it scrolls; the buttons stay below it. */
private val FixAllListMaxHeight = 360.dp

/** The name of the correction an entry row receives (the line itself only changes its leading spaces). */
internal fun FixKind.fixName(): String = when (this) {
    FixKind.HOIST -> FIX_HOIST
    FixKind.CHILD -> FIX_CHILD
    FixKind.HEADING -> error("a heading row shows its before and after, not a correction name")
}

/** A heading row of the "Corregir todo" confirmation: «antes» → «después» (Q7, ADR-210). */
internal fun headingFixRow(before: String, after: String): String = "«$before» → «$after»"

/** A full-width 48 dp text action of a sheet. */
@Composable
internal fun SheetAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = LocalDotmarkColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Target)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.md),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) colors.textPrimary else colors.textDim,
        )
    }
}

/**
 * The two ways to fix a malformed entry (spec 03 section 3.9, ADR-083): "Pasar a nivel superior" always, and "Hacer
 * subtarea de la anterior" only when [canMakeChild] says the entry has an earlier task or note in its day (ADR-117). They
 * look like the actions of the edit panel (spec 06 section 3.4).
 * Plain content, so the edit sheet can show it inline; [MalformedFixSheet] puts it on its own sheet.
 */
@Composable
fun MalformedFixChoice(
    canMakeChild: Boolean,
    onHoist: () -> Unit,
    onChild: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
        ActionPill(FIX_HOIST, onHoist, Modifier.fillMaxWidth(), enabled = enabled)
        if (canMakeChild) ActionPill(FIX_CHILD, onChild, Modifier.fillMaxWidth(), enabled = enabled)
    }
}

/**
 * [MalformedFixChoice] on its own glass panel, for a malformed entry of the format-problem list: what its "Corregir", the
 * origin with [morphKey], becomes over the list.
 */
@Composable
fun MalformedFixSheet(
    canMakeChild: Boolean,
    busy: Boolean,
    onHoist: () -> Unit,
    onChild: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    morphKey: MorphKey = MorphKey.FormatFix(0, ProblemKind.ENTRY),
    onReopen: () -> Unit = {},
) {
    MorphSurface(
        key = morphKey,
        open = visible,
        kind = MorphKind.Panel,
        title = ACTION_FIX,
        onDismiss = onDismiss,
        modifier = modifier,
        onReopen = onReopen,
    ) {
        MalformedFixChoice(canMakeChild = canMakeChild, onHoist = onHoist, onChild = onChild, enabled = !busy)
    }
}

/**
 * The confirmation of a heading fix (spec 03 section 3.9), which "Corregir" of the heading, the origin with [morphKey],
 * becomes over the format-problem list: the heading as it is and the heading core would write, with
 * "Corregir encabezado" (the single accent button) and "Dejar como está". Nothing is written before the first one. When
 * core cannot fix the heading the sentence says so and only "Dejar como está" is offered.
 */
@Composable
fun HeadingFixConfirm(
    preview: HeadingFixPreview,
    busy: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    morphKey: MorphKey = MorphKey.FormatFix(0, ProblemKind.HEADING),
    onReopen: () -> Unit = {},
) {
    val colors = LocalDotmarkColors.current
    MorphSurface(
        key = morphKey,
        open = visible,
        kind = MorphKind.Panel,
        title = ACTION_FIX_HEADING,
        onDismiss = onCancel,
        modifier = modifier,
        onReopen = onReopen,
    ) {
        when (preview) {
            is HeadingFixPreview.Ready -> {
                Text(
                    text = headingFixSentence(preview.current, preview.preview),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textPrimary,
                )
                ConfirmButton(
                    label = ACTION_FIX_HEADING,
                    enabled = !busy,
                    onClick = onConfirm,
                    modifier = Modifier.padding(top = Spacing.lg),
                )
            }
            is HeadingFixPreview.CannotFix -> Text(
                text = TEXT_CANNOT_FIX_HEADING,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
            )
        }
        SheetAction(ACTION_LEAVE_AS_IS, onCancel, Modifier.morphClose())
    }
}

/**
 * The confirmation of "Corregir todo" (C-03, ADR-210), which that button becomes over the format-problem list.
 * One row per change of [batch] in file order, a heading as
 * «antes» → «después» and an entry as its line with the fix it gets (its correction only changes leading spaces, which
 * cannot be seen), then "Corregir todo" (the single accent button) and "Dejar como está". Nothing is written before the
 * first one; [onConfirm] writes exactly [batch], the one listed here. The list scrolls past [FixAllListMaxHeight].
 */
@Composable
fun FixAllConfirm(
    batch: FixBatch,
    busy: Boolean,
    onConfirm: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    onReopen: () -> Unit = {},
) {
    val colors = LocalDotmarkColors.current
    MorphSurface(
        key = MorphKey.FixAll,
        open = visible,
        kind = MorphKind.Panel,
        title = TITLE_FIX_ALL,
        onDismiss = onLeave,
        modifier = modifier,
        onReopen = onReopen,
    ) {
        Text(
            text = TITLE_FIX_ALL,
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
            modifier = Modifier.padding(bottom = Spacing.md).semantics { heading() },
        )
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = FixAllListMaxHeight).testTag(FIX_ALL_SHEET_TAG)) {
            items(batch.items, key = { it.index }) { item ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = Target)
                        .padding(vertical = Spacing.sm)
                        // One row reads as one thing for a screen reader: the line and what it gets.
                        .semantics(mergeDescendants = true) {},
                ) {
                    if (item.kind == FixKind.HEADING) {
                        Text(
                            text = headingFixRow(item.before, item.after),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textPrimary,
                        )
                    } else {
                        Text(text = item.before.trim(), style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                        Text(text = item.kind.fixName(), style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                    }
                }
            }
        }
        ConfirmButton(
            label = ACTION_FIX_ALL,
            enabled = !busy,
            onClick = onConfirm,
            modifier = Modifier.padding(top = Spacing.lg),
            buttonModifier = Modifier.testTag(FIX_ALL_CONFIRM_TAG),
        )
        SheetAction(ACTION_LEAVE_AS_IS, onLeave, Modifier.morphClose())
    }
}

/**
 * "Problemas de formato" (spec 03 section 3.9): the tall glass panel "Revisar" becomes, with one row per problem (the line
 * as it is in the file, wrapping) and its "Corregir" button. The list is lazy, so a file with over a hundred problems
 * scrolls. [onFixAll] adds the "Corregir todo" action under the title; null hides it.
 */
@Composable
fun FormatProblemsList(
    problems: FormatProblemList,
    onFix: (FormatProblem) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    onFixAll: (() -> Unit)? = null,
    onReopen: () -> Unit = {},
) {
    val colors = LocalDotmarkColors.current
    MorphSurface(
        key = MorphKey.FormatList,
        open = visible,
        kind = MorphKind.TallPanel,
        title = TITLE_FORMAT_PROBLEMS,
        onDismiss = onDismiss,
        modifier = modifier,
        onReopen = onReopen,
    ) {
        Text(
            text = TITLE_FORMAT_PROBLEMS,
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
            modifier = Modifier.padding(bottom = Spacing.md).semantics { heading() },
        )
        // "Corregir todo" is offered only when some problem has a correction (C-03, ADR-210): the caller passes null otherwise.
        if (onFixAll != null) {
            SheetAction(ACTION_FIX_ALL, onFixAll, modifier = Modifier.morphSource(MorphKey.FixAll).testTag(FORMAT_FIX_ALL_TAG))
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag(FORMAT_LIST_TAG)) {
            items(problems.items, key = { it.index }) { problem ->
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = Target),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    Text(
                        text = problem.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f).padding(vertical = Spacing.sm),
                    )
                    Box(
                        modifier = Modifier
                            .morphSource(MorphKey.FormatFix(problem.index, problem.kind))
                            .heightIn(min = Target)
                            .clickable(role = Role.Button) { onFix(problem) }
                            .padding(horizontal = Spacing.md),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = ACTION_FIX, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    }
                }
            }
        }
    }
}
