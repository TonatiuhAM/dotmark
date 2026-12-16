package dev.tonatiuham.dotmark.ui.layout

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.tonatiuham.dotmark.domain.projection.MonthGroup
import dev.tonatiuham.dotmark.domain.projection.daysIn
import dev.tonatiuham.dotmark.domain.projection.initialMonth
import dev.tonatiuham.dotmark.domain.projection.monthLabel
import dev.tonatiuham.dotmark.domain.projection.monthWeeks
import dev.tonatiuham.dotmark.domain.projection.nextMonthWithEntries
import dev.tonatiuham.dotmark.domain.projection.previousMonthWithEntries
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.morph.MorphKey
import dev.tonatiuham.dotmark.ui.morph.morphSource
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import java.time.LocalDate
import java.time.YearMonth

/** What TalkBack reads on the two arrows of the calendar (ADR-208, Q6). */
internal const val DESCRIPTION_PREVIOUS_MONTH = "Mes anterior"
internal const val DESCRIPTION_NEXT_MONTH = "Mes siguiente"

/** The weekday row, Monday first, with the abbreviations of spec 03 (ADR-208, Q6). */
internal val Weekdays = listOf("Lun", "Mar", "Mie", "Jue", "Vie", "Sab", "Dom")

/** The alpha of the accent circle of a day with entries and of the glow behind it (provisional, ADR-178). */
private const val CIRCLE_ALPHA = 0.30f
private const val GLOW_ALPHA = 0.45f

/** The circle takes this fraction of the cell's side; the glow fades out to the edge of the cell. */
private const val CIRCLE_RADIUS_FRACTION = 0.34f

/**
 * The accent circle of a day with entries with the soft glow behind it, drawn behind the number (ADR-208). The one drawing
 * of «Fechas» and of the calendar of the day filter, because one meaning has one look (UI-SPEC item 6 of the accent list).
 */
internal fun Modifier.entryDayGlow(accent: Color): Modifier = drawBehind {
    val center = Offset(size.width / 2f, size.height / 2f)
    val glow = size.minDimension / 2f
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(0.55f to accent.copy(alpha = GLOW_ALPHA), 1f to Color.Transparent),
            center = center,
            radius = glow,
        ),
        radius = glow,
        center = center,
    )
    drawCircle(accent.copy(alpha = CIRCLE_ALPHA), radius = size.minDimension * CIRCLE_RADIUS_FRACTION, center = center)
}

/**
 * The "Fechas" calendar (C-01, ADR-208): one month at a time, dim, where each day of [days] with at least one valid entry
 * has its number inside a glowing accent circle. The arrows go only to the previous or next month that has entries and are
 * dimmed and inert at the first and the last one. Tapping a highlighted day calls [onDay] (the day view, ADR-181); a day
 * without entries cannot be tapped. The day shown in the right pane ([shown]) has the `selection` background and is exposed
 * as selected. Cells are square and as wide as the panel allows (a seventh of it, ADR-208 Q5): that is an exception to the
 * 48 dp minimum, only here, and the whole cell is the touch area.
 *
 * The month is opened by [initialMonth] (the month of the day shown, else the newest with entries), kept while the panel
 * stays on screen and re-opened by the same rule when the panel appears after a fold, when [daysPath] changes (a file switch)
 * or when the month shown loses its last entry (R4). It is saved as its ISO text. [daysPath] is the file [days] was computed
 * from, not the active path: the active path changes before the new file's days arrive, and the rule must run on the new
 * file's days (review WR-01).
 */
@Composable
internal fun DatesCalendar(
    days: List<MonthGroup>,
    shown: Screen,
    daysPath: String?,
    dateLabel: (LocalDate) -> String,
    onDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shownDay = (shown as? Screen.Day)?.date
    var monthText by rememberSaveable(daysPath) { mutableStateOf(initialMonth(shownDay, days)?.toString()) }
    val kept = monthText?.let { YearMonth.parse(it) }?.takeIf { month -> days.any { it.month == month } }
    val month = kept ?: initialMonth(shownDay, days) ?: return
    // R4: the month shown has no entries any more (or there was none when the panel opened), so it is the opening month again.
    LaunchedEffect(month) { if (monthText != month.toString()) monthText = month.toString() }

    val previous = previousMonthWithEntries(days, month)
    val next = nextMonthWithEntries(days, month)
    val withEntries = daysIn(days, month)

    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            MonthArrow(DESCRIPTION_PREVIOUS_MONTH, enabled = previous != null, pointsRight = false) { previous?.let { monthText = it.toString() } }
            Text(
                text = monthLabel(month),
                style = MaterialTheme.typography.bodySmall,
                color = LocalDotmarkColors.current.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .testTag(NAV_MONTH_TAG_PREFIX + month)
                    .semantics { heading() },
            )
            MonthArrow(DESCRIPTION_NEXT_MONTH, enabled = next != null, pointsRight = true) { next?.let { monthText = it.toString() } }
        }
        Row(Modifier.fillMaxWidth()) {
            for (weekday in Weekdays) {
                Text(
                    text = weekday,
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalDotmarkColors.current.textDim,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        for (week in monthWeeks(month)) {
            Row(Modifier.fillMaxWidth()) {
                for (day in week) {
                    val cell = Modifier.weight(1f).aspectRatio(1f)
                    when {
                        day == null -> Box(cell)
                        day in withEntries -> HighlightedDay(day, selected = day == shownDay, label = dateLabel(day), onClick = { onDay(day) }, modifier = cell)
                        else -> DimDay(day, cell)
                    }
                }
            }
        }
    }
}

/** A day without entries: its number in `textDim`, no action, read as its number. */
@Composable
private fun DimDay(day: LocalDate, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Text(
            text = day.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodySmall,
            color = LocalDotmarkColors.current.textDim,
        )
    }
}

/**
 * A day with entries (ADR-208): its number in `textPrimary` over an accent circle with a soft glow behind it, tagged
 * `navDay:` plus the ISO date, read with its date [label] and selectable (the day shown carries the `selection` background
 * under the circle, Q9). The whole cell is the touch area, and what the view of the day grows out of (spec 18 section 3.4).
 */
@Composable
private fun HighlightedDay(day: LocalDate, selected: Boolean, label: String, onClick: () -> Unit, modifier: Modifier) {
    val colors = LocalDotmarkColors.current
    val accent = colors.accent
    Box(
        modifier = modifier
            .testTag(NAV_DAY_TAG_PREFIX + day)
            .clip(RoundedCornerShape(Radii.chip))
            .background(if (selected) colors.selection else Color.Transparent)
            .entryDayGlow(accent)
            .semantics { contentDescription = label }
            .selectable(selected = selected, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = day.dayOfMonth.toString(), style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
        // Its view comes out of the whole cell, which stays as it is: it marks the day shown.
        Box(Modifier.matchParentSize().morphSource(MorphKey.Day(day), radius = Radii.chip))
    }
}

/**
 * One arrow of the header: a 48 dp target with a chevron drawn like the navigation icons. Without a month on its side
 * ([enabled] false) it is drawn in `textDim`, has no click and is exposed as disabled.
 */
@Composable
internal fun MonthArrow(description: String, enabled: Boolean, pointsRight: Boolean, onClick: () -> Unit) {
    val colors = LocalDotmarkColors.current
    val color = if (enabled) colors.textSecondary else colors.textDim
    Box(
        modifier = Modifier
            .size(RailButtonSize)
            .semantics { contentDescription = description }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(IconSize)) { drawChevron(color, IconStroke.toPx(), pointsRight) }
    }
}

private fun DrawScope.drawChevron(color: Color, strokeWidth: Float, pointsRight: Boolean) {
    val tipX = if (pointsRight) 0.62f else 0.38f
    val backX = if (pointsRight) 0.38f else 0.62f
    val tip = Offset(size.width * tipX, size.height * 0.5f)
    drawLine(color, Offset(size.width * backX, size.height * 0.25f), tip, strokeWidth, StrokeCap.Round)
    drawLine(color, Offset(size.width * backX, size.height * 0.75f), tip, strokeWidth, StrokeCap.Round)
}
