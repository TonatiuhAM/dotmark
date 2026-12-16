package dev.tonatiuham.dotmark.ui.lists

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.unit.IntOffset
import dev.tonatiuham.dotmark.domain.projection.DaySection
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.dayHeadingLabel
import dev.tonatiuham.dotmark.ui.components.DayHeading
import dev.tonatiuham.dotmark.ui.components.SwipeAction
import dev.tonatiuham.dotmark.ui.motion.Springs
import dev.tonatiuham.dotmark.ui.motion.motionSpring
import java.time.LocalDate

/** Key prefix of the day headings; row keys start with the epoch day of their date and a `|`, so it never collides with one. */
private const val DAY_KEY_PREFIX = "day|"

/** Content type of the day headings, apart from the rows and the other headers so the list reuses each kind well. */
private const val DAY_HEADER_TYPE = "day-header"

/**
 * The lists that are read by day (ADR-264 D-03): for each of [sections], in order, a [DayHeading] followed by the cards of
 * that day. The heading is a plain item that scrolls away with the list (D-13, never a sticky header), keyed by the epoch day
 * of its date, not by its text, so the item stays when the text changes at midnight (R-3). The rows are those of the
 * projection, keyed as they are, and draw no date of their own (the heading is the date, ADR-165): the card parts are
 * computed inside each section, so a note listed at the first level under a task that is not in the list still starts its
 * own card. The callbacks, [inset], [opens], [onLongPress] and [fill] are those of [entryRows]. The text of a heading is
 * [dayHeadingLabel] against [today].
 */
fun LazyListScope.dayRows(
    sections: List<DaySection>,
    today: LocalDate,
    tagColor: (String) -> Color,
    onCircleTap: (EntryRow) -> Unit,
    onSwipe: (EntryRow, SwipeAction) -> Unit,
    onBodyClick: (EntryRow) -> Unit,
    inset: ListInset = ListInset.None,
    opens: Boolean = true,
    onLongPress: ((EntryRow) -> Unit)? = null,
    fill: (EntryRow) -> Color = { Color.Unspecified },
) {
    for (section in sections) {
        item(key = DAY_KEY_PREFIX + section.date.toEpochDay(), contentType = DAY_HEADER_TYPE) {
            DayHeading(
                text = dayHeadingLabel(section.date, today),
                relative = section.date == today || section.date == today.minusDays(1),
                modifier = Modifier.animateItem(placementSpec = motionSpring<IntOffset>(Springs.bouncy)).listInset(inset),
            )
        }
        val parts = cardParts(section.rows)
        itemsIndexed(section.rows, key = { _, row -> row.key }) { at, row ->
            val highlight = fill(row)
            EntryItem(
                row = row,
                dateLabel = NO_DATE,
                tagColor = tagColor,
                onCircleTap = onCircleTap,
                onSwipe = onSwipe,
                onBodyClick = onBodyClick,
                inset = inset,
                opens = opens,
                part = parts[at],
                gapAbove = at > 0,
                fill = highlight,
                highlighted = highlight.isSpecified,
                onLongPress = onLongPress,
            )
        }
    }
}

/** The date label of a row under a day heading: none, so the row draws no date line. */
private val NO_DATE: (LocalDate) -> String = { "" }
