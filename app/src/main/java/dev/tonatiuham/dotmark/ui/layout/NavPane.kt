package dev.tonatiuham.dotmark.ui.layout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tonatiuham.dotmark.data.RecentFile
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.projection.MonthGroup
import dev.tonatiuham.dotmark.domain.recentLabels
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.domain.tags.tagAccent
import dev.tonatiuham.dotmark.ui.AppViewModel
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.components.OutlinedTagChip
import dev.tonatiuham.dotmark.ui.components.TagChip
import dev.tonatiuham.dotmark.ui.displayName
import dev.tonatiuham.dotmark.ui.filter.InlineFilter
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.GlassScreen
import dev.tonatiuham.dotmark.ui.glass.GlassSurface
import dev.tonatiuham.dotmark.ui.motion.ProvideRubberBandOverscroll
import dev.tonatiuham.dotmark.ui.settings.MAX_LISTED_RECENTS
import dev.tonatiuham.dotmark.ui.settings.RecentFileRow
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing
import dev.tonatiuham.dotmark.ui.theme.color
import java.time.LocalDate
import java.util.Locale

/** Test tag prefix of the section headers of the left panel. */
internal const val NAV_SECTION_TAG_PREFIX = "navSection:"

/** Test tag prefix of the screen rows of the left panel ("Pantallas" section); the ritual row ends in "RITUAL". */
internal const val NAV_SCREEN_TAG_PREFIX = "navScreen:"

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
 * whether the repository allows it. A tap only changes navigation, through the same entry points as the screens menu, so
 * it never writes to the file (T-05-01). In a read-only file the ritual row does nothing (ADR-177).
 */
@Composable
fun NavPaneHost(
    viewModel: AppViewModel,
    modifier: Modifier = Modifier,
    showRail: Boolean = false,
    railSide: ThumbSide = ThumbSide.Start,
) {
    val screen by viewModel.screen.collectAsStateWithLifecycle()
    val ritualDoneToday by viewModel.ritualDoneToday.collectAsStateWithLifecycle()
    val state by viewModel.repositoryState.collectAsStateWithLifecycle()
    val dates by viewModel.daysIndex.collectAsStateWithLifecycle()
    val tags by viewModel.panelTags.collectAsStateWithLifecycle()
    val views by viewModel.views.collectAsStateWithLifecycle()
    val recents by viewModel.recentFiles.collectAsStateWithLifecycle()
    val activePath by viewModel.activePath.collectAsStateWithLifecycle()
    // While a sheet, the screens menu or "Ver qué pasó" is open over the content pane the panel stays drawn but inert (Q10).
    val sheetOpen by viewModel.sheetOpen.collectAsStateWithLifecycle()
    val menuOpen by viewModel.menuOpen.collectAsStateWithLifecycle()
    val discardOpen by viewModel.discardOpen.collectAsStateWithLifecycle()
    // A sheet the content pane draws on its own, such as the settings' time sheet (review WR-03).
    val contentOverlayOpen by viewModel.contentOverlayOpen.collectAsStateWithLifecycle()
    // The tags included in the filter of the screen shown in the content pane; the ritual and the settings have no filter (D-06).
    val selectedTags = (screen as? Screen.Listing)?.let { views.getValue(it.viewKey).filter.included.mapTo(HashSet()) { tag -> tag.uppercase(Locale.ROOT) } }
        ?: emptySet()
    // The rail in the panel shows the active-filter dot of the screen shown; a read-only file has no list to filter (ADR-148).
    val filterActive = state !is RepositoryState.ReadOnly &&
        ((screen as? Screen.Listing)?.let { views.getValue(it.viewKey).filter.isActive } ?: false)
    // The inline filter of the Tags block edits the filter and group mode of the screen shown (spec 17 section 3.3, ADR-224).
    val shownView = (screen as? Screen.Listing)?.let { views.getValue(it.viewKey) }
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
        onDay = viewModel::onDay,
        recents = recents,
        activePath = activePath,
        onRecent = viewModel::onPanelRecent,
        onRemoveRecent = viewModel::removeRecent,
        inert = sheetOpen || menuOpen || discardOpen || contentOverlayOpen,
        modifier = modifier,
        showRail = showRail,
        railSide = railSide,
        filterActive = filterActive,
        onScreens = viewModel::openMenu,
        onFilter = viewModel::openFilter,
        onSettings = viewModel::openSettings,
        datesPath = dates.path,
        inlineFilter = shownView?.filter ?: TagFilter(),
        inlineGrouped = shownView?.grouped ?: false,
        onInlineFilter = viewModel::applyView,
    )
}

/**
 * The glass left panel of the two-pane layout (UI-SPEC "NavPane"): the `backgroundSecondary` fill that is the glass source,
 * one full-pane `GlassSurface(SHEET)` over it (as the settings screen does), and in it one scrolling column with rubber-band
 * overscroll and the system-bar insets. It has no title, no top or bottom bar and no rail. The section "Pantallas" lists the
 * five screens and the ritual; the row of the screen [shown] is selected (the ritual row while the ritual is shown, none
 * while another screen such as the settings is). The section "Tags" lists the [tags] of the file as chips, filled when they are
 * in [selectedTags] (the filter of the screen shown). The section "Fechas" is one month calendar of the [days] (C-01,
 * ADR-208) that selects the day shown; [datesPath] is the file [days] was computed from, which reopens the calendar on a file
 * switch once that file's days are there (review WR-01). The section "Archivos recientes" lists at most five of the [recents] like the settings do (the
 * [activePath] is selected, an unavailable file is dimmed with "Quitar"); it has no way to pick another file (D-16). Rows wrap
 * their text, never cut it, so "Ritual de migración" and its mark fit a 234 dp pane. With [inert] (a sheet, the menu or "Ver qué
 * pasó" is open over the content pane) the panel stays drawn but ignores every tap and scroll and is hidden from accessibility
 * (Q10, ADR-204). The "Tags" section opens with the inline filter ([InlineFilter], spec 17 section 3.3): it edits
 * [inlineFilter] and [inlineGrouped], the filter and group mode of the screen [shown], and reports each change at once to
 * [onInlineFilter]; [filterActive] puts the active-filter state on its row. On a screen with no filter (the settings, the
 * ritual) the row is folded and inert (R-7).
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
    showRail: Boolean = false,
    filterActive: Boolean = false,
    onScreens: () -> Unit = {},
    onFilter: () -> Unit = {},
    onSettings: () -> Unit = {},
    railSide: ThumbSide = ThumbSide.Start,
    datesPath: String? = activePath,
    inlineFilter: TagFilter = TagFilter(),
    inlineGrouped: Boolean = false,
    onInlineFilter: (TagFilter, Boolean) -> Unit = { _, _ -> },
) {
    val colors = LocalDotmarkColors.current
    // C-04, ADR-211, R1: the rail goes with the content pane's screens that carry it on the outer screen (lists, a day, the
    // read-only shell), not with the settings or the ritual (ADR-193).
    val railShown = showRail && shown != Screen.Settings && shown != Screen.Ritual
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navigationBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // The panel's rail hides when the panel's own list scrolls down, not when the content list does (Q4 A).
    val listState = rememberLazyListState()
    val hide = rememberHideOnScroll(listState)
    GlassScreen(
        modifier = modifier
            .fillMaxSize()
            .background(colors.backgroundSecondary)
            // Behind a sheet, the menu or the discard panel a screen reader must not focus or activate the panel (Q10).
            .then(if (inert) Modifier.semantics { hideFromAccessibility() } else Modifier),
        // Nothing scrolls behind the glass of the panel: the flat background is the glass source, as in the settings.
        list = { source -> Box(source) },
        overlays = {
            GlassSurface(level = GlassLevel.SHEET, shape = RectangleShape, modifier = Modifier.fillMaxSize()) {
                ProvideRubberBandOverscroll {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize().nestedScroll(hide.nestedScrollConnection),
                        contentPadding = PaddingValues(
                            start = Spacing.sm,
                            end = Spacing.sm,
                            top = statusBarTop + Spacing.sm,
                            // The last rows scroll clear of the rail when it shows (R2 mirrored for the panel).
                            bottom = navigationBarBottom + Spacing.lg + if (railShown) ActionRailHeight + Spacing.lg else 0.dp,
                        ),
                    ) {
                        screensSection(shown, ritualDoneToday, ritualEnabled, onScreen, onRitual)
                        tagsSection(tags, selectedTags, tagColor, onTag) {
                            InlineFilter(
                                available = tags,
                                filter = inlineFilter,
                                grouped = inlineGrouped,
                                filterActive = filterActive,
                                enabled = shown is Screen.Listing,
                                tagColor = tagColor,
                                onChange = onInlineFilter,
                            )
                        }
                        datesSection(shown, days, datesPath, dateLabel, onDay)
                        recentsSection(recents, activePath, onRecent, onRemoveRecent)
                    }
                }
                // The rail at the panel's outer bottom corner (Q3 A): below the inert overlay, so it is covered by it (ADR-204).
                if (railShown) {
                    // It hides with the panel's own list and comes back like the rail of the outer screen (Q4 A, ADR-065, ADR-091); the
                    // padding is inside the visibility so the slide takes the whole stack off screen.
                    AnimatedVisibility(
                        visible = hide.shown,
                        modifier = Modifier.align(if (railSide == ThumbSide.Start) Alignment.BottomStart else Alignment.BottomEnd),
                        enter = railEnter(),
                        exit = railExit(),
                    ) {
                        Box(Modifier.navigationBarsPadding().padding(Spacing.lg)) {
                            ActionRail(
                                filterActive = filterActive,
                                onScreens = onScreens,
                                onFilter = onFilter,
                                onSettings = onSettings,
                            )
                        }
                    }
                }
                // Above the list, so a tap or a scroll never reaches a row: the panel is inert while an overlay is open (Q10).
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
        },
    )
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

/** The "Pantallas" section: its header, the five lists and the ritual row with "✓ hecho hoy" when it was done today. */
private fun LazyListScope.screensSection(
    shown: Screen,
    ritualDoneToday: Boolean,
    ritualEnabled: Boolean,
    onScreen: (ListScreen) -> Unit,
    onRitual: () -> Unit,
) {
    item(key = "section-screens-header", contentType = "section-header") { NavSectionHeader(NAV_SECTION_SCREENS) }
    items(ScreenRows, key = { "screen-${it.name}" }, contentType = { "screen-row" }) { list ->
        MenuEntry(
            name = list.displayName(),
            selected = shown == Screen.Entries(list),
            onClick = { onScreen(list) },
            tag = NAV_SCREEN_TAG_PREFIX + list.name,
        )
    }
    item(key = "screen-ritual", contentType = "screen-row") {
        MenuEntry(
            name = RITUAL_MENU_ENTRY,
            selected = shown == Screen.Ritual,
            // In a read-only file the ritual cannot run, so its row does nothing (ADR-177).
            onClick = { if (ritualEnabled) onRitual() },
            trailing = if (ritualDoneToday) RITUAL_DONE_TODAY_MARK else null,
            tag = NAV_SCREEN_TAG_PREFIX + "RITUAL",
        )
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
