package dev.tonatiuham.dotmark.widget

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.tonatiuham.dotmark.R
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.domain.projection.WidgetRow
import dev.tonatiuham.dotmark.domain.projection.WidgetSnapshot
import dev.tonatiuham.dotmark.domain.settings.AppSettings
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import dev.tonatiuham.dotmark.domain.tags.tagAccent
import dev.tonatiuham.dotmark.ui.components.DESCRIPTION_MARK_DONE
import dev.tonatiuham.dotmark.ui.components.stateName
import dev.tonatiuham.dotmark.ui.layout.DESCRIPTION_ADD
import dev.tonatiuham.dotmark.ui.theme.color
import dev.tonatiuham.dotmark.ui.theme.dotmarkColors
import java.util.Locale

// The approved copy of the widget (UI-SPEC "Copywriting Contract" and its TalkBack table, ADR-258).

/** The open-subtask counter under a task (D-04): «1 subtarea», «N subtareas». */
internal fun subtaskCounter(count: Int): String = if (count == 1) "1 subtarea" else "$count subtareas"

/** The last line with more than five open tasks (D-06): «+N más». */
internal fun moreLine(count: Int): String = "+$count más"

/** What TalkBack says for «+N más»: «Ver 1 pendiente más», «Ver N pendientes más». */
internal fun moreDescription(count: Int): String =
    if (count == 1) "Ver 1 pendiente más" else "Ver $count pendientes más"

// The widget layout values (UI-SPEC "Spacing Scale", "Widget layout values").

/** Panel inner padding (P-5). */
private val PanelPadding = 4.dp

/** The top strip, the touch targets, the minimum row and the «+N más» row (spec 01 §6, P-3, P-16). */
private val Target = 48.dp

/** The "+" disc (P-4) and its glyph. */
private val PlusDisc = 40.dp
private val PlusGlyph = 20.dp

/** The ring of a pending task (StateIndicators: GlyphSize). */
private val RingGlyph = 24.dp

/** Text column padding, pills and counter (space.md, space.sm, space.xs; radius.chip). */
private val TextInset = 12.dp
private val PillsTop = 8.dp
private val PillGap = 8.dp
private val PillHorizontal = 8.dp
private val PillVertical = 4.dp
private val PillCorner = 8.dp
private val CounterTop = 4.dp

/**
 * The widget's Glance content (spec 12 §2 to §4, ADR-258, UI-SPEC "Screens and Layout Contract"): a full-size panel in the
 * app's panel colour ([dev.tonatiuham.dotmark.ui.theme.DotmarkColors.glassUnderlay], solid, D-01) with the system widget
 * corner radius; a top strip holding only the accent "+" at the end (D-02, not mirrored, ADR-258); then the rows, flat on
 * the panel (P-14), and «+N más» when there are more (D-06). The layout follows the size (D-07): Compact is one line per
 * task, Regular up to two lines with the tag pills and the counter. Every tap that opens the app is a [WidgetRequest]
 * intent. Glance composables only (research Pitfall 1). The theme is the stored one; AUTOMATIC reads the context's night
 * mode for now.
 */
@Composable
fun WidgetContent(snapshot: WidgetSnapshot, settings: AppSettings) {
    val context = LocalContext.current
    val compact = WidgetSizes.isCompact(LocalSize.current)
    val dark = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.AUTOMATIC ->
            (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }
    val colors = dotmarkColors(dark, settings.accent)
    val palette = Palette(
        accent = ColorProvider(colors.accent),
        onAccent = ColorProvider(colors.onAccent),
        overlay = ColorProvider(colors.overlay),
        textPrimary = ColorProvider(colors.textPrimary),
        textSecondary = ColorProvider(colors.textSecondary),
    )
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(colors.glassUnderlay)
            .cornerRadius(android.R.dimen.system_app_widget_background_radius)
            .padding(PanelPadding),
    ) {
        if (snapshot is WidgetSnapshot.Tasks) {
            TopStrip(context, palette)
            LazyColumn(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                items(snapshot.rows, itemId = { stableId(it.key) }) { row -> TaskRow(context, row, compact, palette) }
                if (snapshot.overflow > 0) item(itemId = OVERFLOW_ITEM_ID) { MoreRow(context, snapshot.overflow, palette) }
            }
        }
    }
}

/** The colours the widget draws with. */
private class Palette(
    val accent: ColorProvider,
    val onAccent: ColorProvider,
    val overlay: ColorProvider,
    val textPrimary: ColorProvider,
    val textSecondary: ColorProvider,
)

/** The 48 dp strip with the "+" at its end: a 40 dp accent disc with the glyph in onAccent, in a 48 dp target (P-3, P-4). */
@Composable
private fun TopStrip(context: Context, palette: Palette) {
    Row(
        modifier = GlanceModifier.fillMaxWidth().height(Target),
        horizontalAlignment = Alignment.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = GlanceModifier
                .size(Target)
                .clickable(actionStartActivity(WidgetRequest.Create.toIntent(context)))
                .semantics { contentDescription = DESCRIPTION_ADD },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = GlanceModifier.size(PlusDisc).background(palette.accent).cornerRadius(PlusDisc / 2),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    provider = ImageProvider(R.drawable.widget_plus),
                    contentDescription = null,
                    modifier = GlanceModifier.size(PlusGlyph),
                    colorFilter = ColorFilter.tint(palette.onAccent),
                )
            }
        }
    }
}

/**
 * One task (UI-SPEC "Task row"): the 48 dp circle target with the app's ring, then the text column, which is the target
 * that opens the task (outside the circle, spec 12 §3). The ring has no action yet: the tick is plan 06-07. TalkBack
 * reads the row as «{texto}, Pendiente» and, in Regular, its tags and counter (spec 01 §7.1).
 */
@Composable
private fun TaskRow(context: Context, row: WidgetRow, compact: Boolean, palette: Palette) {
    val parts = buildList {
        add(row.text)
        add(TaskState.PENDING.stateName())
        if (!compact) {
            row.tags.forEach { add(it.uppercase(Locale.ROOT)) }
            if (row.pendingSubtasks > 0) add(subtaskCounter(row.pendingSubtasks))
        }
    }
    val open = GlanceModifier
        .clickable(actionStartActivity(WidgetRequest.Task(row.key).toIntent(context)))
        .semantics { contentDescription = parts.joinToString(", ") }
    val text = TextStyle(color = palette.textPrimary, fontSize = 16.sp)
    if (compact) {
        Row(modifier = GlanceModifier.fillMaxWidth().height(Target), verticalAlignment = Alignment.CenterVertically) {
            Ring(palette)
            Column(
                modifier = GlanceModifier.defaultWeight().fillMaxHeight().padding(end = TextInset).then(open),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = row.text, style = text, maxLines = 1)
            }
        }
    } else {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Ring(palette)
            Column(
                modifier = GlanceModifier.defaultWeight().fillMaxHeight()
                    .padding(top = TextInset, end = TextInset, bottom = TextInset).then(open),
            ) {
                Text(text = row.text, style = text, maxLines = 2)
                if (row.tags.isNotEmpty()) Pills(row.tags, palette)
                if (row.pendingSubtasks > 0) {
                    Text(
                        text = subtaskCounter(row.pendingSubtasks),
                        style = TextStyle(color = palette.textSecondary, fontSize = 12.sp),
                        maxLines = 1,
                        modifier = GlanceModifier.padding(top = CounterTop),
                    )
                }
            }
        }
    }
}

/** The 48 dp circle target with the 24 dp ring tinted overlay (D-03; no system check box, ADR-258). */
@Composable
private fun Ring(palette: Palette) {
    Box(
        modifier = GlanceModifier.size(Target).semantics { contentDescription = DESCRIPTION_MARK_DONE },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(R.drawable.widget_circle_outline),
            contentDescription = null,
            modifier = GlanceModifier.size(RingGlyph),
            colorFilter = ColorFilter.tint(palette.overlay),
        )
    }
}

/** The tag pills in one row that does not wrap; what does not fit is cut at the end (P-8). Pills only, never the accent. */
@Composable
private fun Pills(tags: List<String>, palette: Palette) {
    Row(modifier = GlanceModifier.padding(top = PillsTop)) {
        tags.forEachIndexed { i, tag ->
            if (i > 0) Spacer(GlanceModifier.width(PillGap))
            Text(
                text = tag.uppercase(Locale.ROOT),
                style = TextStyle(color = palette.onAccent, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
                modifier = GlanceModifier
                    .background(tagAccent(tag).color())
                    .cornerRadius(PillCorner)
                    .padding(horizontal = PillHorizontal, vertical = PillVertical),
            )
        }
    }
}

/** «+N más» (D-06, P-16): a 48 dp row whose text starts with the task text, opening Pendientes. */
@Composable
private fun MoreRow(context: Context, count: Int, palette: Palette) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(Target)
            .padding(start = Target, end = TextInset)
            .clickable(actionStartActivity(WidgetRequest.Pending.toIntent(context)))
            .semantics { contentDescription = moreDescription(count) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = moreLine(count),
            style = TextStyle(color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
        )
    }
}

/** The list id of «+N más»: a fixed id no row key gives in practice (row ids are hashes). */
private val OVERFLOW_ITEM_ID = stableId("\u0000widget:overflow")

/**
 * A stable list id from a row key (FNV-1a, 64 bits), so the launcher keeps the scroll position across updates. Never
 * negative: Glance reserves a negative range for its own ids.
 */
internal fun stableId(key: String): Long {
    var hash = -0x340d631b7bdddcdbL
    for (c in key) {
        hash = hash xor c.code.toLong()
        hash *= 0x100000001b3L
    }
    return hash and Long.MAX_VALUE
}
