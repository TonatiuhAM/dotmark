package dev.tonatiuham.dotmark.ui.layout

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tonatiuham.dotmark.data.RecentFile
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.projection.MonthGroup
import dev.tonatiuham.dotmark.domain.recentLabels
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.domain.tags.tagAccent
import dev.tonatiuham.dotmark.ui.AppViewModel
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.offersDays
import dev.tonatiuham.dotmark.ui.components.OutlinedTagChip
import dev.tonatiuham.dotmark.ui.components.TagChip
import dev.tonatiuham.dotmark.ui.displayName
import dev.tonatiuham.dotmark.ui.filter.InlineFilter
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.GlassScreen
import dev.tonatiuham.dotmark.ui.glass.GlassSurface
import dev.tonatiuham.dotmark.ui.morph.LocalMorphHost
import dev.tonatiuham.dotmark.ui.morph.MorphKey
import dev.tonatiuham.dotmark.ui.morph.morphSource
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.motion.ProvideRubberBandOverscroll
import dev.tonatiuham.dotmark.ui.motion.rememberPressFeedback
import dev.tonatiuham.dotmark.ui.nav.NavForm
import dev.tonatiuham.dotmark.ui.nav.PillSlot
import dev.tonatiuham.dotmark.ui.nav.PillVisible
import dev.tonatiuham.dotmark.ui.nav.SectionIndicatorState
import dev.tonatiuham.dotmark.ui.nav.drawLiquidPill
import dev.tonatiuham.dotmark.ui.nav.liquidPillColors
import dev.tonatiuham.dotmark.ui.nav.pillSlot
import dev.tonatiuham.dotmark.ui.nav.pillVisible
import dev.tonatiuham.dotmark.ui.nav.rememberSectionIndicatorState
import dev.tonatiuham.dotmark.ui.nav.rowSpan
import dev.tonatiuham.dotmark.ui.onDayTapped
import dev.tonatiuham.dotmark.ui.settings.MAX_LISTED_RECENTS
import dev.tonatiuham.dotmark.ui.settings.RecentFileRow
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing
import dev.tonatiuham.dotmark.ui.theme.color
import java.time.LocalDate
import java.util.Locale

/** Test tag prefix of the section headers of the left panel. */
internal const val NAV_SECTION_TAG_PREFIX = "navSection:"

/** Test tag prefix of the screen rows of the left panel ("Pantallas" section); the ritual row ends in "RITUAL". */
internal const val NAV_SCREEN_TAG_PREFIX = "navScreen:"

/** Test tag of the one list item that holds the six "Pantallas" rows and draws the pill behind them (spec 17 section 3.3, R-2). */
internal const val NAV_SCREEN_ROWS_TAG = "navScreenRows"

/** Test tag prefix of the tag boxes of the "Tags" section (followed by the uppercase tag name). */
internal const val NAV_TAG_TAG_PREFIX = "navTag:"

/** Test tag prefix of the highlighted day cells of the "Fechas" calendar (followed by the ISO date). */
internal const val NAV_DAY_TAG_PREFIX = "navDay:"

/** Test tag prefix of the month label of the "Fechas" calendar (followed by the year and month, `2026-12`). */
internal const val NAV_MONTH_TAG_PREFIX = "navMonth:"

/** Test tag prefix of the recent-file rows of the "Archivos recientes" section (followed by the path). */
internal const val NAV_RECENT_TAG_PREFIX = "navRecent:"

/** Test tag prefix of the "Quitar" buttons of the unavailable recent files (followed by the path). */
internal const val NAV_REMOVE_TAG_PREFIX = "navRemove:"

/** Test tag of the floating glass panel of the sidebar (spec 17 section 3.3). */
internal const val NAV_SIDEBAR_TAG = "navSidebar"

/** Test tag of the fixed header row of the sidebar: the "Pantallas" title and the gear (ADR-230 R-3). */
internal const val NAV_HEADER_TAG = "navHeader"

/** Test tag of the gear "Configuración" at the end of the sidebar's header (D6, ADR-193). */
internal const val NAV_GEAR_TAG = "navGear"

/** The four section headers of the left panel, in order (spec 14 section 3.4; sentence case of the spec's lowercase labels). */
internal const val NAV_SECTION_SCREENS = "Pantallas"
internal const val NAV_SECTION_TAGS = "Tags"
internal const val NAV_SECTION_DATES = "Fechas"
internal const val NAV_SECTION_RECENTS = "Archivos recientes"

/** The list screens of the "Pantallas" section, in order (spec 14 section 3.2); the ritual row follows them. */
private val ScreenRows = listOf(
    ListScreen.PENDIENTES,
    ListScreen.TERMINADAS,
    ListScreen.MIGRADAS,
    ListScreen.CANCELADAS,
    ListScreen.NOTAS,
)

/**
 * The left panel wired to the app (spec 14 section 3.4, ADR-064): the screen shown, whether the ritual was done today and
 * whether the repository allows it. A tap only changes navigation, through the same entry points as the rest of the app, so
 * it never writes to the file (T-05-01). In a read-only file the ritual row does nothing (ADR-177). The gear opens the
 * settings in the content pane (ADR-193). [indicator] is the pill state hoisted in AppRoot from the shown screen (spec 17
 * section 3.5); the panel only reads it.
 */
@Composable
fun NavPaneHost(viewModel: AppViewModel, indicator: SectionIndicatorState, modifier: Modifier = Modifier) {
    val screen by viewModel.screen.collectAsStateWithLifecycle()
    val ritualDoneToday by viewModel.ritualDoneToday.collectAsStateWithLifecycle()
    val state by viewModel.repositoryState.collectAsStateWithLifecycle()
    val dates by viewModel.daysIndex.collectAsStateWithLifecycle()
    val tags by viewModel.panelTags.collectAsStateWithLifecycle()
    val views by viewModel.views.collectAsStateWithLifecycle()
    val recents by viewModel.recentFiles.collectAsStateWithLifecycle()
    val activePath by viewModel.activePath.collectAsStateWithLifecycle()
    val host = LocalMorphHost.current
    // While a sheet or "Ver qué pasó" is open over the content pane the panel stays drawn but inert (Q10, ADR-204); the screens
    // menu does not exist on two panes (spec 17 section 3.3).
    val sheetOpen by viewModel.sheetOpen.collectAsStateWithLifecycle()
    val discardOpen by viewModel.discardOpen.collectAsStateWithLifecycle()
    // A sheet the content pane draws on its own, such as the settings' time sheet (review WR-03).
    val contentOverlayOpen by viewModel.contentOverlayOpen.collectAsStateWithLifecycle()
    // The tags included in the filter of the screen shown in the content pane; the ritual and the settings have no filter (D-06).
    val selectedTags = (screen as? Screen.Listing)?.let { views.getValue(it.viewKey).filter.included.mapTo(HashSet()) { tag -> tag.uppercase(Locale.ROOT) } }
        ?: emptySet()
    // The "Filtros" row shows the active-filter state of the screen shown; a read-only file has no list to filter (ADR-148).
    val filterActive = state !is RepositoryState.ReadOnly &&
        ((screen as? Screen.Listing)?.let { views.getValue(it.viewKey).isActive } ?: false)
    // The inline filter of the Tags block edits the filter and group mode of the screen shown (spec 17 section 3.3, ADR-224).
    val shownView = (screen as? Screen.Listing)?.let { views.getValue(it.viewKey) }
    val today by viewModel.today.collectAsStateWithLifecycle()
    NavPane(
        shown = screen,
        ritualDoneToday = ritualDoneToday,
        ritualEnabled = state !is RepositoryState.ReadOnly,
        tags = tags,
        selectedTags = selectedTags,
        tagColor = { tag -> tagAccent(tag).color() },
        days = dates.months,
        dateLabel = viewModel::dateLabel,
        onScreen = { viewModel.navigate(Screen.Entries(it)) },
        onRitual = viewModel::openRitual,
        onTag = viewModel::onTagTap,
        onDay = { viewModel.onDayTapped(it, host) },
        recents = recents,
        activePath = activePath,
        onRecent = viewModel::onPanelRecent,
        onRemoveRecent = viewModel::removeRecent,
        inert = sheetOpen || discardOpen || contentOverlayOpen,
        modifier = modifier,
        filterActive = filterActive,
        // As the settings open or close beside it, a tap on the gear turns them round, as the day of the calendar does (spec
        // 18 section 3.5, review WR-02); at rest it leaves them as they are.
        onSettings = { if (screen == Screen.Settings) host?.turnBack(MorphKey.Settings) else viewModel.openSettings() },
        datesPath = dates.path,
        inlineFilter = shownView?.filter ?: TagFilter(),
        inlineGrouped = shownView?.grouped ?: false,
        onInlineFilter = viewModel::applyView,
        inlineDays = shownView?.days,
        // A day opened from «Fechas» has no day filter, only tags: the same rule as the popover's host (D-20).
        showDays = (screen as? Screen.Listing)?.viewKey?.offersDays == true,
        today = today,
        indicator = indicator,
    )
}

/**
 * The floating sidebar of the two-pane layout (spec 17 section 3.3, UI-SPEC "Two panes: the floating sidebar"): over the
 * `backgroundSecondary` fill that is the glass source, one `GlassSurface(SHEET)` panel with `radius.sheet` corners and
 * `glass.shadow`, [SidebarMargin] inside the pane beyond the system-bar insets (P-4, P-5). Nothing is drawn over it: no
 * capsule, no "+", no menu (G-05-1). In it a fixed 48 dp header row holds the "Pantallas" title and the gear "Configuración"
 * ([onSettings], ADR-193), and below it one scrolling column with rubber-band overscroll, clipped at the header's bottom
 * edge, so nothing scrolls under the header (ADR-230 R-3). The sidebar never hides on scroll (R-1).
 *
 * The section "Pantallas" lists the five screens and the ritual; the row of the screen [shown] is selected (the ritual row
 * while the ritual is shown, none while another screen such as the settings is) and carries the pill of [indicator], which
 * slides between the rows (R-2); without a hoisted state the panel derives one from [shown]. The section "Tags" lists the [tags] of the
 * file as chips, filled when they are in [selectedTags] (the filter of the screen shown). The section "Fechas" is one month
 * calendar of the [days] (C-01, ADR-208) that selects the day shown; [datesPath] is the file [days] was computed from, which
 * reopens the calendar on a file switch once that file's days are there (review WR-01). The section "Archivos recientes"
 * lists at most five of the [recents] like the settings do (the [activePath] is selected, an unavailable file is dimmed with
 * "Quitar"); it has no way to pick another file (D-16). Rows wrap their text, never cut it, so "Ritual de migración" and its
 * mark fit a 234 dp pane. With [inert] (a sheet or "Ver qué pasó" is open over the content pane) the whole panel, header
 * included, stays drawn but ignores every tap and scroll and has no node for accessibility services (Q10, ADR-204). The
 * "Tags" section opens with the inline filter ([InlineFilter], spec 17 section 3.3): it edits [inlineFilter] and
 * [inlineDays] (with [showDays]) and [inlineGrouped], the view of the screen [shown], and reports each change at once to
 * [onInlineFilter]; the calendar of its day part is drawn from [today] and the [days] with entries.
 * [filterActive] puts the active-filter state on its row. On a screen with no filter (the settings, the ritual) the row is
 * folded and inert (R-7).
 */
@Composable
fun NavPane(
    shown: Screen,
    ritualDoneToday: Boolean,
    ritualEnabled: Boolean,
    tags: List<String>,
    selectedTags: Set<String>,
    tagColor: (String) -> Color,
    days: List<MonthGroup>,
    dateLabel: (LocalDate) -> String,
    onScreen: (ListScreen) -> Unit,
    onRitual: () -> Unit,
    onTag: (String) -> Unit,
    onDay: (LocalDate) -> Unit,
    recents: List<RecentFile>,
    activePath: String?,
    onRecent: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
    modifier: Modifier = Modifier,
    inert: Boolean = false,
    filterActive: Boolean = false,
    onSettings: () -> Unit = {},
    datesPath: String? = activePath,
    inlineFilter: TagFilter = TagFilter(),
    inlineGrouped: Boolean = false,
    onInlineFilter: (TagFilter, DayFilter?, Boolean) -> Unit = { _, _, _ -> },
    inlineDays: DayFilter? = null,
    showDays: Boolean = false,
    today: LocalDate,
    indicator: SectionIndicatorState = rememberSectionIndicatorState(shown, NavForm.SIDEBAR),
) {
    val colors = LocalDotmarkColors.current
    GlassScreen(
        modifier = modifier
            .fillMaxSize()
            .background(colors.backgroundSecondary)
            // Behind a sheet or the discard panel a screen reader must not focus or activate the panel (Q10). Nothing covers it,
            // and a node's hideFromAccessibility does not hide what is inside it, so its nodes go (review WR-01).
            .then(if (inert) Modifier.clearAndSetSemantics { } else Modifier),
        // Nothing scrolls behind the glass of the panel: the flat background is the glass source, as in the settings.
        list = { source -> Box(source) },
        overlays = {
            // The margin is on this Box, never in the surface's modifier: the glass modifier chain would apply it twice (05-17).
            Box(Modifier.fillMaxSize().systemBarsPadding().padding(SidebarMargin)) {
                GlassSurface(
                    level = GlassLevel.SHEET,
                    shape = RoundedCornerShape(Radii.sheet),
                    shadow = true,
                    modifier = Modifier.fillMaxSize().testTag(NAV_SIDEBAR_TAG),
                ) {
                    ProvideRubberBandOverscroll {
                        Column(Modifier.fillMaxSize()) {
                            SidebarHeader(onSettings)
                            LazyColumn(
                                // Clipped at the header's bottom edge: a row never scrolls under the header (R-3).
                                modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds(),
                                contentPadding = PaddingValues(start = Spacing.sm, end = Spacing.sm, top = 0.dp, bottom = Spacing.lg),
                            ) {
                                screensSection(shown, ritualDoneToday, ritualEnabled, onScreen, onRitual, indicator)
                                tagsSection(tags, selectedTags, tagColor, onTag) {
                                    InlineFilter(
                                        available = tags,
                                        filter = inlineFilter,
                                        grouped = inlineGrouped,
                                        filterActive = filterActive,
                                        enabled = shown is Screen.Listing,
                                        tagColor = tagColor,
                                        onChange = onInlineFilter,
                                        today = today,
                                        entryDays = days,
                                        days = inlineDays,
                                        showDays = showDays,
                                        blockKey = (shown as? Screen.Listing)?.viewKey ?: Unit,
                                    )
                                }
                                datesSection(shown, days, datesPath, dateLabel, onDay)
                                recentsSection(recents, activePath, onRecent, onRemoveRecent)
                            }
                        }
                    }
                    // Over the header and the list, so a tap or a scroll never reaches them: the panel is inert while an
                    // overlay is open (Q10, ADR-204).
                    if (inert) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                                        }
                                    }
                                },
                        )
                    }
                }
            }
        },
    )
}

/** The margin of the floating sidebar inside the navigation pane, beyond the system-bar insets (`space.sm`, P-4). */
private val SidebarMargin = Spacing.sm

/** The height of the sidebar's fixed header row, and the touch box of its gear (spec 01 section 6). */
private val SidebarHeaderHeight = 48.dp

/**
 * The fixed header of the sidebar (spec 17 section 3.3, D6, ADR-230 R-3): one 48 dp row with the "Pantallas" title (a heading,
 * its own `space.md` start inset) and, at its end, the gear "Configuración". It is outside the scrolling list, so it never moves.
 */
@Composable
private fun SidebarHeader(onSettings: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(SidebarHeaderHeight).testTag(NAV_HEADER_TAG),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NavSectionHeader(NAV_SECTION_SCREENS, Modifier.weight(1f))
        SidebarGear(onSettings)
    }
}

/**
 * The gear of the sidebar's header (UI-SPEC "Gear"): a flat 24 dp settings icon in `textPrimary` in a 48 x 48 dp button
 * named "Configuración", no glass of its own (no glass on glass). A press scales it to `press.scale.control` 0,92 with
 * `spring.press` and shows a round white highlight at `press.brighten` behind the icon (ADR-229).
 */
@Composable
private fun SidebarGear(onClick: () -> Unit) {
    val colors = LocalDotmarkColors.current
    val source = remember { MutableInteractionSource() }
    val press = rememberPressFeedback(source, MotionTokens.PRESS_SCALE_CONTROL)
    Box(
        modifier = Modifier
            .morphSource(MorphKey.Settings)
            .size(SidebarHeaderHeight)
            .testTag(NAV_GEAR_TAG)
            .graphicsLayer {
                scaleX = press.scale
                scaleY = press.scale
            }
            .drawBehind { drawCircle(Color.White.copy(alpha = press.brighten)) }
            .semantics { contentDescription = DESCRIPTION_SETTINGS }
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(IconSize)) { drawSettingsIcon(colors.textPrimary, IconStroke.toPx()) }
    }
}

/** A section header: `labelLarge`, `textSecondary`, with heading semantics (UI-SPEC "Typography"). */
@Composable
internal fun NavSectionHeader(name: String, modifier: Modifier = Modifier) {
    Text(
        text = name,
        style = MaterialTheme.typography.labelLarge,
        color = LocalDotmarkColors.current.textSecondary,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.md)
            .padding(bottom = Spacing.xs)
            .testTag(NAV_SECTION_TAG_PREFIX + name)
            .semantics { heading() },
    )
}

/**
 * The "Pantallas" rows (spec 17 section 3.3, R-2): the five lists and the ritual row with "✓ hecho hoy" when it was done today,
 * as one list item, so the pill that marks the shown section lives in one coordinate space with them and scrolls with them.
 * Their title is the fixed header.
 */
private fun LazyListScope.screensSection(
    shown: Screen,
    ritualDoneToday: Boolean,
    ritualEnabled: Boolean,
    onScreen: (ListScreen) -> Unit,
    onRitual: () -> Unit,
    indicator: SectionIndicatorState,
) {
    item(key = "screen-rows", contentType = "screen-rows") {
        PantallasRows(shown, ritualDoneToday, ritualEnabled, onScreen, onRitual, indicator)
    }
}

/** The number of "Pantallas" rows: the five lists and the ritual. */
private const val PANTALLAS_ROW_COUNT = 6

/** The inset of the pill from its row on every side (`space.xs`, UI-SPEC P-6). */
private val PillInset = Spacing.xs

/** The corner radius of the sidebar pill: a full capsule on a one-line 40 dp pill (UI-SPEC P-6). */
private val PillRadius = 20.dp

/** The minimum height of a "Pantallas" row (spec 01 section 6). */
private val SectionRowMinHeight = 48.dp

/**
 * The top and height of each "Pantallas" row inside their column, in px, written when the rows are placed. [revision] changes
 * with them, so the pill is drawn again when a row moves or changes height (the ritual row gaining "✓ hecho hoy").
 */
private class RowBounds(count: Int) {
    val tops = FloatArray(count)
    val heights = FloatArray(count)
    var revision by mutableIntStateOf(0)
        private set

    fun update(index: Int, top: Float, height: Float) {
        if (tops[index] == top && heights[index] == height) return
        tops[index] = top
        heights[index] = height
        revision++
    }
}

/**
 * The six "Pantallas" rows in their order of today (Pendientes, Terminadas, Migradas, Canceladas, Notas, Ritual) with the
 * [LiquidPill][drawLiquidPill] behind them (spec 17 sections 3.1, 3.3, 3.5; R-2). The pill replaces the accent marker on
 * these rows only: it is drawn at the bounds of the row at [indicator]'s animated position, interpolated between two rows so
 * it slides and resizes with `spring.snappy`, inset `space.xs` with a 20 dp radius (P-6), stretched along its travel around
 * its own center (P-13, never with reduce motion) and faded by the indicator's alpha (P-14). The row of the screen [shown]
 * is selected; with no section none is and the pill is not drawn. The column reports the indicator's target as the test
 * semantics [PillSlot] and [PillVisible].
 */
@Composable
private fun PantallasRows(
    shown: Screen,
    ritualDoneToday: Boolean,
    ritualEnabled: Boolean,
    onScreen: (ListScreen) -> Unit,
    onRitual: () -> Unit,
    indicator: SectionIndicatorState,
) {
    val pill = liquidPillColors()
    val reduceMotion = LocalReduceMotion.current
    val bounds = remember { RowBounds(PANTALLAS_ROW_COUNT) }
    val shownSlot = pillSlot(shown, NavForm.SIDEBAR)
    Column(
        Modifier
            .fillMaxWidth()
            .testTag(NAV_SCREEN_ROWS_TAG)
            .semantics {
                pillSlot = indicator.targetSlot
                pillVisible = indicator.targetSlot != null
            }
            .drawBehind {
                // Read so the pill is drawn again once the rows are placed or change height.
                bounds.revision
                val (rowTop, rowHeight) = rowSpan(indicator.position.value, bounds.tops, bounds.heights)
                val inset = PillInset.toPx()
                val baseHeight = rowHeight - 2 * inset
                if (baseHeight <= 0f) return@drawBehind
                val height = baseHeight * indicator.stretch(rowHeight.toDp().value, reduceMotion)
                val centerY = rowTop + rowHeight / 2f
                drawLiquidPill(
                    topLeft = Offset(inset, centerY - height / 2f),
                    size = Size(size.width - 2 * inset, height),
                    cornerRadius = PillRadius.toPx(),
                    fill = pill.fill,
                    rimTop = pill.rimTop,
                    rimSide = pill.rimSide,
                    alpha = indicator.alpha.value,
                )
            },
    ) {
        ScreenRows.forEachIndexed { slot, list ->
            SectionRow(
                name = list.displayName(),
                selected = shownSlot == slot,
                onClick = { onScreen(list) },
                tag = NAV_SCREEN_TAG_PREFIX + list.name,
                onPlaced = { top, height -> bounds.update(slot, top, height) },
            )
        }
        SectionRow(
            name = RITUAL_MENU_ENTRY,
            selected = shownSlot == ScreenRows.size,
            // In a read-only file the ritual cannot run, so its row does nothing (ADR-177).
            onClick = { if (ritualEnabled) onRitual() },
            tag = NAV_SCREEN_TAG_PREFIX + "RITUAL",
            trailing = if (ritualDoneToday) RITUAL_DONE_TODAY_MARK else null,
            onPlaced = { top, height -> bounds.update(ScreenRows.size, top, height) },
        )
    }
}

/**
 * One "Pantallas" row: at least 48 dp tall, its text `space.md` inside the row with no marker slot, wrapping instead of being
 * cut, and the optional [trailing] text at its end. It is a selectable tab (TalkBack reads the active one as selected) with
 * the list ripple and no press scale (P-16); it has no background of its own, the pill behind the rows marks the active
 * one. [onPlaced] gets its top and height inside the rows' column, in px.
 */
@Composable
private fun SectionRow(
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    onPlaced: (top: Float, height: Float) -> Unit,
    trailing: String? = null,
) {
    val colors = LocalDotmarkColors.current
    Row(
        modifier = Modifier
            .onGloballyPositioned { coordinates ->
                onPlaced(coordinates.positionInParent().y, coordinates.size.height.toFloat())
            }
            .fillMaxWidth()
            .heightIn(min = SectionRowMinHeight)
            .testTag(tag)
            .clip(RoundedCornerShape(Radii.row))
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f).padding(vertical = Spacing.md),
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.padding(start = Spacing.sm),
            )
        }
    }
}

/**
 * The "Tags" section (D-05..D-07): a divider, its header, the [inlineFilter] row ("Filtros", spec 17 section 3.3) and the
 * [tags] as chips in their own colors, wrapping in a `FlowRow` inset by `space.md`. Each chip sits in a box of at least 48 x 48 dp that is selectable: filled ([TagChip]) when its tag is in
 * [selected], outlined otherwise, never in the accent color. With no tags only the header and the "Filtros" row show, with no count and no text.
 */
@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.tagsSection(
    tags: List<String>,
    selected: Set<String>,
    tagColor: (String) -> Color,
    onTag: (String) -> Unit,
    inlineFilter: @Composable () -> Unit,
) {
    item(key = "section-tags-divider", contentType = "section-divider") {
        HorizontalDivider(
            color = LocalDotmarkColors.current.overlay,
            modifier = Modifier.padding(vertical = Spacing.md),
        )
    }
    item(key = "section-tags-header", contentType = "section-header") { NavSectionHeader(NAV_SECTION_TAGS) }
    // Above the chips, and shown with no tags too: then it opens on its labels and switch only (ADR-174).
    item(key = "section-tags-filters", contentType = "inline-filter") { inlineFilter() }
    if (tags.isEmpty()) return
    item(key = "section-tags-chips", contentType = "tag-chips") {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            for (tag in tags) {
                val isSelected = tag.uppercase(Locale.ROOT) in selected
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = TagBoxTarget, minHeight = TagBoxTarget)
                        .testTag(NAV_TAG_TAG_PREFIX + tag)
                        .selectable(selected = isSelected, role = Role.Checkbox, onClick = { onTag(tag) }),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        TagChip(name = tag, color = tagColor(tag))
                    } else {
                        OutlinedTagChip(name = tag, color = tagColor(tag))
                    }
                }
            }
        }
    }
}

/** The 48 dp touch target of a tag chip (spec 01 section 6); the chip itself is about 24 dp tall. */
private val TagBoxTarget = 48.dp

/**
 * The "Fechas" section (C-01, ADR-208, which replaces the list by month of ADR-183): a divider, its header and, when [days]
 * is not empty, one [DatesCalendar] item. The calendar highlights the days that have entries, moves only between months
 * that have them, selects the day [shown] and opens a day with [onDay]; [daysPath], the file [days] was computed from, makes
 * it open again on a file switch once the new file's days are there (review WR-01). With no days (a read-only file, no
 * entries) only the header shows (ADR-205).
 */
private fun LazyListScope.datesSection(
    shown: Screen,
    days: List<MonthGroup>,
    daysPath: String?,
    dateLabel: (LocalDate) -> String,
    onDay: (LocalDate) -> Unit,
) {
    item(key = "section-dates-divider", contentType = "section-divider") {
        HorizontalDivider(
            color = LocalDotmarkColors.current.overlay,
            modifier = Modifier.padding(vertical = Spacing.md),
        )
    }
    item(key = "section-dates-header", contentType = "section-header") { NavSectionHeader(NAV_SECTION_DATES) }
    if (days.isEmpty()) return
    item(key = "dates-calendar", contentType = "dates-calendar") {
        DatesCalendar(days = days, shown = shown, daysPath = daysPath, dateLabel = dateLabel, onDay = onDay)
    }
}

/**
 * The "Archivos recientes" section (D-16, Q7, ADR-196): a divider, its header and at most [MAX_LISTED_RECENTS] of the [recents]
 * as the shared [RecentFileRow] of the settings, each showing its file name (a folder too where listed names repeat, C-02,
 * ADR-209). The row of the [activePath] is selected and does nothing when tapped; another
 * available one switches the active file at once; an unavailable one is dimmed, not tappable, and offers "Quitar" (which only
 * forgets it). There is no "Elegir otro" here: picking another file stays in the settings. The recents are never empty because
 * the active file is listed (ADR-205).
 */
private fun LazyListScope.recentsSection(
    recents: List<RecentFile>,
    activePath: String?,
    onRecent: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
) {
    item(key = "section-recents-divider", contentType = "section-divider") {
        HorizontalDivider(
            color = LocalDotmarkColors.current.overlay,
            modifier = Modifier.padding(vertical = Spacing.md),
        )
    }
    item(key = "section-recents-header", contentType = "section-header") { NavSectionHeader(NAV_SECTION_RECENTS) }
    // C-02, ADR-209, R6: the labels are computed over the listed recents (up to five, unavailable ones included).
    val listed = recents.take(MAX_LISTED_RECENTS)
    val labels = recentLabels(listed.map { it.path })
    itemsIndexed(listed, key = { _, recent -> "recent-${recent.path}" }, contentType = { _, _ -> "recent-row" }) { index, recent ->
        RecentFileRow(
            recent = recent,
            label = labels[index],
            onOpen = { onRecent(recent.path) },
            onRemove = { onRemoveRecent(recent.path) },
            rowTag = NAV_RECENT_TAG_PREFIX + recent.path,
            removeTag = NAV_REMOVE_TAG_PREFIX + recent.path,
            selected = recent.path == activePath,
            reserveMarker = true,
        )
    }
}
