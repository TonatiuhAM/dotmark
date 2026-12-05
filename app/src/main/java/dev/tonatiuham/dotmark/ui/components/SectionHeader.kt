package dev.tonatiuham.dotmark.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.tonatiuham.dotmark.ui.theme.Spacing
import java.util.Locale

/** The name of the group of entries without any effective tag (spec 09 section 3.4). */
internal const val SIN_TAG_LABEL = "sin tag"

/**
 * The header of one group of the group-by-tag mode (spec 09 section 3.4, `type.label`): the tag in uppercase in its own
 * [color], or "sin tag" when [tag] is null (the caller passes a neutral color then). It is a heading for TalkBack.
 */
@Composable
fun SectionHeader(tag: String?, color: Color, modifier: Modifier = Modifier) {
    Text(
        text = tag?.uppercase(Locale.ROOT) ?: SIN_TAG_LABEL,
        style = MaterialTheme.typography.labelLarge,
        color = color,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = Spacing.lg, bottom = Spacing.sm)
            .semantics { heading() },
    )
}
