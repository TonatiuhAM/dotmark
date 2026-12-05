package dev.tonatiuham.dotmark.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing

/**
 * The marker of a malformed entry (spec 01 section 7, UI-SPEC row table): a `warning` badge "Formato incorrecto"
 * and a 48 dp "Corregir" action that calls [onFix].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MalformedBadge(onFix: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalDotmarkColors.current
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.Center,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Formato incorrecto",
            style = MaterialTheme.typography.labelLarge,
            color = colors.onAccent,
            modifier = Modifier
                .background(colors.warning, RoundedCornerShape(Radii.chip))
                .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
        )
        Box(
            modifier = Modifier
                .widthIn(min = 48.dp)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(Radii.chip))
                .clickable(role = Role.Button, onClick = onFix)
                .padding(horizontal = Spacing.sm),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Corregir",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
                textDecoration = TextDecoration.Underline,
            )
        }
    }
}
