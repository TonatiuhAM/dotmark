package dev.tonatiuham.dotmark.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.itemsIndexed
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
import dev.tonatiuham.dotmark.R
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.projection.WidgetMessage
import dev.tonatiuham.dotmark.domain.projection.WidgetRow
import dev.tonatiuham.dotmark.domain.projection.WidgetSnapshot
import dev.tonatiuham.dotmark.domain.tags.tagAccent
import dev.tonatiuham.dotmark.ui.components.DESCRIPTION_MARK_DONE
import dev.tonatiuham.dotmark.ui.components.stateName
import dev.tonatiuham.dotmark.ui.layout.DESCRIPTION_ADD
import dev.tonatiuham.dotmark.ui.lists.emptyBody
import dev.tonatiuham.dotmark.ui.lists.emptyHeading
import dev.tonatiuham.dotmark.ui.states.NOT_FOUND_HEADING
import dev.tonatiuham.dotmark.ui.states.NO_PERMISSION_HEADING
import dev.tonatiuham.dotmark.ui.theme.color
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
 * The widget's Glance content (spec 12 §2 to §4 and §6, ADR-258, UI-SPEC "Screens and Layout Contract" and "States"): a
 * full-size panel in the app's panel colour (solid, D-01) with the system widget corner radius. With a file, a top
 * strip holding only the accent "+" at the end (D-02, not mirrored, ADR-258), then the rows, flat on the panel (P-14),
 * and «+N más» when there are more (D-06); in Compact with tasks there is no strip and the "+" floats at the top end
 * over the list (ADR-259); with no open task, the empty state under the "+", the rest of the panel opening Pendientes
 * (ADR-260); while the file is first read, the strip alone (P-13).
 * Without a file to show, the message of its state and «Abrir dotmark», with no "+", the whole panel opening the app
 * (P-12, R-5). The layout follows the size (D-07): Compact is one line per task, Regular up to two lines with the tag
 * pills and the counter. Every tap that opens the app is a [WidgetRequest] intent; the circle of a row ticks it, and
 * the rows whose key is in [ticking] show the done glyph (D-08). Glance composables only (research Pitfall 1).
 */
@Composable
fun WidgetContent(snapshot: WidgetSnapshot, palette: WidgetPalette, ticking: Set<String> = emptySet()) {
    val context = LocalContext.current
    val compact = WidgetSizes.isCompact(LocalSize.current)
    val panel = GlanceModifier
        .fillMaxSize()
        .appWidgetBackground()
        .background(palette.panel)
        .cornerRadius(android.R.dimen.system_app_widget_background_radius)
        .padding(PanelPadding)
    when (snapshot) {
        is WidgetSnapshot.Message -> MessagePanel(context, messageOf(snapshot.kind), compact, palette, panel)
        WidgetSnapshot.Loading -> Column(modifier = panel) { TopStrip(context, palette) }
        is WidgetSnapshot.Tasks -> when {
            // No open task (ADR-260): the whole panel opens Pendientes; the "+", drawn after the text, is on top of it in
            // the strip's place and takes its own taps.
            snapshot.rows.isEmpty() -> Box(
                modifier = panel.clickable(actionStartActivity(WidgetRequest.Pending.toIntent(context))),
                contentAlignment = Alignment.TopEnd,
            ) {
                Column(modifier = GlanceModifier.fillMaxSize()) {
                    Spacer(GlanceModifier.height(Target))
                    EmptyState(compact, palette)
                }
                PlusButton(context, palette)
            }
            // 2x2 (ADR-259, UI-SPEC P-3): no strip; the "+" floats at the top end over the list, drawn after it so it is on
            // top and takes its own taps, and the first row leaves that corner free.
            compact -> Box(modifier = panel, contentAlignment = Alignment.TopEnd) {
                TaskList(context, snapshot, ticking, compact = true, palette, GlanceModifier.fillMaxSize())
                PlusButton(context, palette)
            }
            else -> Column(modifier = panel) {
                TopStrip(context, palette)
                TaskList(context, snapshot, ticking, compact = false, palette, GlanceModifier.fillMaxWidth().defaultWeight())
            }
        }
    }
}

/** The rows, flat on the panel (P-14), then «+N más» when there are more (D-06); in Compact the first leaves the "+" corner free. */
@Composable
private fun TaskList(
    context: Context,
    snapshot: WidgetSnapshot.Tasks,
    ticking: Set<String>,
    compact: Boolean,
    palette: WidgetPalette,
    modifier: GlanceModifier,
) {
    LazyColumn(modifier = modifier) {
        itemsIndexed(snapshot.rows, itemId = { _, row -> stableId(row.key) }) { i, row ->
            TaskRow(context, row, row.key in ticking, compact, palette, underPlus = compact && i == 0)
        }
        if (snapshot.overflow > 0) item(itemId = OVERFLOW_ITEM_ID) { MoreRow(context, snapshot.overflow, palette) }
    }
}

/** The text of each message (spec 12 §6, ADR-258): the app's own headings where it has one, the approved copy otherwise. */
internal fun messageOf(kind: WidgetMessage): String = when (kind) {
    WidgetMessage.NO_FILE -> NO_FILE_MESSAGE
    WidgetMessage.NO_PERMISSION -> NO_PERMISSION_HEADING
    WidgetMessage.NOT_FOUND -> NOT_FOUND_HEADING
    WidgetMessage.READ_FAILED -> READ_FAILED_MESSAGE
    WidgetMessage.READ_ONLY -> READ_ONLY_MESSAGE
}

internal const val NO_FILE_MESSAGE = "Elige tu archivo .md para ver tus pendientes"
internal const val READ_FAILED_MESSAGE = "No se pudo leer el archivo"
internal const val READ_ONLY_MESSAGE = "El archivo solo se puede leer"

/** The action under every message; the whole widget is its target. */
internal const val OPEN_APP_ACTION = "Abrir dotmark"

/** Empty and message texts: two lines in Compact, three in Regular, cut with «…» (UI-SPEC "Typography"). */
private fun stateLines(compact: Boolean): Int = if (compact) 2 else 3

/**
 * A message (P-12): no strip and no "+", because the composer cannot write without a file. The message and, 4 dp below,
 * «Abrir dotmark», start-aligned and centred in the panel, which is one target that opens the app on its own state screen.
 */
@Composable
private fun MessagePanel(context: Context, message: String, compact: Boolean, palette: WidgetPalette, panel: GlanceModifier) {
    Column(
        modifier = panel
            .clickable(actionStartActivity(WidgetRequest.Open.toIntent(context)))
            .semantics { contentDescription = "$message. $OPEN_APP_ACTION" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.Start,
    ) {
        Column(modifier = GlanceModifier.fillMaxWidth().padding(horizontal = TextInset)) {
            Text(text = message, style = TextStyle(color = palette.textPrimary, fontSize = 16.sp), maxLines = stateLines(compact))
            Text(
                text = OPEN_APP_ACTION,
                style = TextStyle(color = palette.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
                modifier = GlanceModifier.padding(top = CounterTop),
            )
        }
    }
}

/** No open task (spec 12 §6): the app's empty heading and body under the "+", inside the panel's Pendientes target (ADR-260). */
@Composable
private fun EmptyState(compact: Boolean, palette: WidgetPalette) {
    Column(modifier = GlanceModifier.fillMaxWidth().padding(horizontal = TextInset)) {
        Text(
            text = emptyHeading(ListScreen.PENDIENTES),
            style = TextStyle(color = palette.textPrimary, fontSize = 16.sp),
            maxLines = stateLines(compact),
        )
        emptyBody(ListScreen.PENDIENTES)?.let {
            Text(
                text = it,
                style = TextStyle(color = palette.textSecondary, fontSize = 16.sp),
                maxLines = stateLines(compact),
                modifier = GlanceModifier.padding(top = CounterTop),
            )
        }
    }
}

/** The 48 dp strip with the "+" at its end (P-3): Regular, and Compact while loading. */
@Composable
private fun TopStrip(context: Context, palette: WidgetPalette) {
    Row(
        modifier = GlanceModifier.fillMaxWidth().height(Target),
        horizontalAlignment = Alignment.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlusButton(context, palette)
    }
}

/**
 * The "+": a 40 dp accent disc with the glyph in onAccent, in a 48 dp target that opens «Crear» (P-4). At the end, never
 * mirrored by the left-handed setting (ADR-258).
 */
@Composable
private fun PlusButton(context: Context, palette: WidgetPalette) {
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

/**
 * One task (UI-SPEC "Task row"): the 48 dp circle target, then the text column, which is the target that opens the task
 * (outside the circle, spec 12 §3). The circle ticks the task ([Circle]); while it is [ticking] only the circle changes
 * (UI-SPEC R-2). TalkBack reads the row as «{texto}, Pendiente» and, in Regular, its tags and counter (spec 01 §7.1). A
 * Compact row [underPlus] (the first) ends 48 dp from the end, the floating "+" target's width, in place of the text's 12 dp
 * inset, so its circle and text never sit under the "+" (ADR-259, UI-SPEC R-6).
 */
@Composable
private fun TaskRow(
    context: Context,
    row: WidgetRow,
    ticking: Boolean,
    compact: Boolean,
    palette: WidgetPalette,
    underPlus: Boolean = false,
) {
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
        Row(
            modifier = GlanceModifier.fillMaxWidth().height(Target).padding(end = if (underPlus) Target else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Circle(row, ticking, palette)
            Column(
                modifier = GlanceModifier.defaultWeight().fillMaxHeight().padding(end = if (underPlus) 0.dp else TextInset).then(open),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = row.text, style = text, maxLines = 1)
            }
        }
    } else {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Circle(row, ticking, palette)
            // The target is at least 48 dp high through the spacer, never by filling the row: a wrap-height row gives a
            // filling child the height of its tallest other child, the ring target, and would cut the pills and counter.
            Box(modifier = GlanceModifier.defaultWeight().then(open)) {
                Spacer(GlanceModifier.height(Target))
                Column(modifier = GlanceModifier.fillMaxWidth().padding(top = TextInset, end = TextInset, bottom = TextInset)) {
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
}

/**
 * The 48 dp circle target (D-03; no system check box, ADR-258). Pending: the 24 dp ring tinted overlay, whose tap runs
 * [TickCallback] with the row's reference (D-08). While the row is [ticking]: the done glyph, the stateDone disc with the
 * onAccent check, untinted, read as «Hecha», and no action, so a second tap does nothing (UI-SPEC P-7, P-15). No haptic
 * (UI-SPEC R-1).
 */
@Composable
private fun Circle(row: WidgetRow, ticking: Boolean, palette: WidgetPalette) {
    val target = GlanceModifier.size(Target)
    if (ticking) {
        Box(
            modifier = target.semantics { contentDescription = TaskState.DONE.stateName() },
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.widget_circle_done),
                contentDescription = null,
                modifier = GlanceModifier.size(RingGlyph),
            )
        }
    } else {
        Box(
            modifier = target
                .clickable(actionRunCallback<TickCallback>(actionParametersOf(TickCallback.RefKey to row.ref.encode())))
                .semantics { contentDescription = DESCRIPTION_MARK_DONE },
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
}

/** The tag pills in one row that does not wrap; what does not fit is cut at the end (P-8). Pills only, never the accent. */
@Composable
private fun Pills(tags: List<String>, palette: WidgetPalette) {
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
private fun MoreRow(context: Context, count: Int, palette: WidgetPalette) {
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
