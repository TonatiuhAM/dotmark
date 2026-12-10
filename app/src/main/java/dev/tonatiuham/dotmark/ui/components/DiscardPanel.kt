package dev.tonatiuham.dotmark.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.core.action.ActionKind
import dev.tonatiuham.dotmark.core.action.DiscardInfo
import dev.tonatiuham.dotmark.core.action.DiscardReason
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.GlassSurface
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing

/** The text and the action of the discarded-write banner (UI-SPEC "Copywriting Contract"). */
internal const val DISCARD_BANNER_TEXT = "No se aplicó el cambio: el archivo cambió mientras tanto."
internal const val ACTION_WHAT_HAPPENED = "Ver qué pasó"

/** Section labels of the panel (UI-SPEC "Copywriting Contract", resolved Q8). */
internal const val LABEL_ATTEMPTED = "Qué se intentó"
internal const val LABEL_BEFORE = "Como estaba"
internal const val LABEL_NOW = "Como está ahora"
internal const val TEXT_GONE = "Ya no existe"

/**
 * Said under "Como está ahora" when a "Corregir todo" was discarded because what surrounds its lines changed
 * ([DiscardReason.CONTEXT_CHANGED]): its lines are listed the same twice, so the panel says why (review WR-04). Proposed
 * copy, pending the user's confirmation (ADR-219).
 */
internal const val TEXT_CONTEXT_CHANGED =
    "Las líneas siguen igual, pero lo que las rodea cambió, así que la corrección ya no sería la misma."

/** The close button of the panel (user answer, ADR-153). */
internal const val ACTION_CLOSE = "Cerrar"

private const val SCRIM_ALPHA = 0.32f
private val CloseTarget = 48.dp
private val PanelMaxWidth = 560.dp

/**
 * The words that name [kind] in the "Qué se intentó" section. They reuse the copy the UI-SPEC already fixes for the
 * same actions (rail, sheets, ritual card, TalkBack actions); kinds that cover two actions name both.
 */
internal fun ActionKind.attemptedLabel(): String = when (this) {
    ActionKind.CREATE_ENTRY -> "Agregar tarea o nota"
    ActionKind.CREATE_CHILD -> "Añadir subtarea o subnota"
    ActionKind.TOGGLE_DONE -> "Marcar como hecha o pendiente"
    ActionKind.CANCEL -> "Cancelar"
    ActionKind.UNCANCEL -> "Descancelar"
    ActionKind.EDIT_ENTRY -> "Guardar cambios"
    ActionKind.CONVERT_NOTE -> "Convertir en tarea"
    ActionKind.CONVERT_TASK -> "Convertir en nota"
    ActionKind.DELETE_ENTRY -> "Borrar"
    ActionKind.FIX_DAY_HEADING -> "Corregir encabezado"
    ActionKind.HOIST_MALFORMED -> "Pasar a nivel superior"
    ActionKind.CHILD_OF_PREVIOUS -> "Hacer subtarea de la anterior"
    ActionKind.MIGRATE -> "Migrar"
    ActionKind.UNMIGRATE -> "Desmigrar"
    ActionKind.UNDO -> "Deshacer"
    ActionKind.FIX_ALL -> "Corregir todo"
}

/**
 * "Ver qué pasó" (spec 04 section 3.5, ADR-142): an in-window glass panel over a scrim, never a separate window. It
 * shows the repository's data as it is: what was attempted, the line as it was and the line now at that position, or
 * "Ya no existe" when nothing is there. There is no search for a moved line. A batch discarded because what surrounds its
 * lines changed lists the same lines twice and says so under them (ADR-219). The "Cerrar" button, the scrim and back
 * (handled by the view model) close it through [onClose]. Draw it as a sibling after the list, inside the overlay box.
 */
@Composable
fun BoxScope.DiscardPanel(info: DiscardInfo, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalDotmarkColors.current
    Box(
        modifier
            .matchParentSize()
            .background(Color.Black.copy(alpha = SCRIM_ALPHA))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = ACTION_CLOSE,
                role = Role.Button,
                onClick = onClose,
            ),
    )
    GlassSurface(
        level = GlassLevel.SHEET,
        shape = RoundedCornerShape(Radii.sheet),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .systemBarsPadding()
            .padding(Spacing.lg)
            .fillMaxWidth()
            .widthIn(max = PanelMaxWidth)
            // The panel is announced with the name of the action that opened it (ADR-180).
            .semantics { paneTitle = ACTION_WHAT_HAPPENED }
            // The panel swallows taps so one on its own surface never reaches the scrim and closes it.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(Spacing.lg)) {
            Section(LABEL_ATTEMPTED, listOfNotNull(info.attempted.kind.attemptedLabel(), info.attempted.targetLine))
            Section(LABEL_BEFORE, info.lineBefore)
            Section(LABEL_NOW, info.lineNow ?: listOf(TEXT_GONE))
            if (info.reason == DiscardReason.CONTEXT_CHANGED) {
                Text(
                    text = TEXT_CONTEXT_CHANGED,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(bottom = Spacing.md),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.End)
                    .heightIn(min = CloseTarget)
                    .widthIn(min = CloseTarget)
                    .clickable(role = Role.Button, onClick = onClose)
                    .padding(horizontal = Spacing.md),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = ACTION_CLOSE, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            }
        }
    }
}

@Composable
private fun Section(label: String, lines: List<String>) {
    val colors = LocalDotmarkColors.current
    Text(text = label, style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
    lines.forEach { line ->
        Text(
            text = line,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary,
            modifier = Modifier.padding(top = Spacing.xs),
        )
    }
    Spacer(Modifier.height(Spacing.md))
}
