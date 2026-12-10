package dev.tonatiuham.dotmark.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.ui.morph.MorphEnd
import dev.tonatiuham.dotmark.ui.morph.isTravelling
import dev.tonatiuham.dotmark.ui.morph.morphElement
import dev.tonatiuham.dotmark.ui.morph.morphTag
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing
import java.util.Locale

/** A tag chip (spec 09, UI-SPEC): uppercase `type.tag`, `radius.chip`, fill [color], content `onAccent`. */
@Composable
fun TagChip(name: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text = name.uppercase(Locale.ROOT),
        style = MaterialTheme.typography.labelMedium,
        color = LocalDotmarkColors.current.onAccent,
        modifier = modifier
            .background(color, RoundedCornerShape(Radii.chip))
            .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
    )
}

/**
 * An unselected tag chip: same shape and text as [TagChip], but only the 1 dp outline carries the tag [color] and the text is
 * `textPrimary`. The filter sheet and the left panel both draw their unselected tags with it (ADR-174).
 */
@Composable
internal fun OutlinedTagChip(name: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text = name.uppercase(Locale.ROOT),
        style = MaterialTheme.typography.labelMedium,
        color = LocalDotmarkColors.current.textPrimary,
        modifier = modifier
            .border(1.dp, color, RoundedCornerShape(Radii.chip))
            .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
    )
}

/** The chips of an entry, wrapping onto further lines with `space.sm` gaps. They travel with the [morph] they are in. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagChipRow(tags: List<String>, tagColor: (String) -> Color, modifier: Modifier = Modifier, morph: MorphEnd? = null) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        val flies = isTravelling(morph)
        tags.forEach { tag ->
            val flight = Modifier.morphElement(morph, morphTag(tag))
            if (flies) FlyingTagChip(tag, tagColor(tag), flight) else TagChip(tag, tagColor(tag), flight)
        }
    }
}
