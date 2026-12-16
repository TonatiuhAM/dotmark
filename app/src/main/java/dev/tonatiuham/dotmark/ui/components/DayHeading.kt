package dev.tonatiuham.dotmark.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing

/**
 * The heading of one day in the lists that are read by day (ADR-264 D-03, D-12, P-1): [text] as `dayHeadingLabel` gives it, in
 * `type.label` and `textSecondary`. With [relative] (the day is today or yesterday) the first word, «Hoy» or «Ayer», is in
 * `textPrimary`, so those two days are landmarks while scrolling. The spacing and the semantics are those of [SectionHeader]:
 * 16 dp above and 8 dp below, a heading for TalkBack. It wraps and is never truncated; it does nothing when tapped, and the
 * list does not keep it on top (D-13).
 */
@Composable
fun DayHeading(text: String, relative: Boolean, modifier: Modifier = Modifier) {
    val colors = LocalDotmarkColors.current
    val first = text.substringBefore(' ')
    Text(
        text = if (relative && first.length < text.length) {
            buildAnnotatedString {
                withStyle(SpanStyle(color = colors.textPrimary)) { append(first) }
                append(text.substring(first.length))
            }
        } else {
            buildAnnotatedString { append(text) }
        },
        style = MaterialTheme.typography.labelLarge,
        color = colors.textSecondary,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = Spacing.lg, bottom = Spacing.sm)
            .semantics { heading() },
    )
}
