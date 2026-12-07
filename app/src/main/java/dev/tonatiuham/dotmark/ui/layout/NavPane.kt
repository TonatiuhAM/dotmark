package dev.tonatiuham.dotmark.ui.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.projection.MonthGroup
import dev.tonatiuham.dotmark.domain.projection.monthLabel
import dev.tonatiuham.dotmark.ui.AppViewModel
import dev.tonatiuham.dotmark.ui.Screen
import dev.tonatiuham.dotmark.ui.displayName
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.GlassScreen
import dev.tonatiuham.dotmark.ui.glass.GlassSurface
import dev.tonatiuham.dotmark.ui.motion.ProvideRubberBandOverscroll
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing
import java.time.LocalDate
import java.time.YearMonth

/** Test tag prefix of the section headers of the left panel. */
internal const val NAV_SECTION_TAG_PREFIX = "navSection:"

/** Test tag prefix of the screen rows of the left panel ("Pantallas" section); the ritual row ends in "RITUAL". */
internal const val NAV_SCREEN_TAG_PREFIX = "navScreen:"

/** Test tag prefix of the tag boxes of the "Tags" section (followed by the uppercase tag name). */
internal const val NAV_TAG_TAG_PREFIX = "navTag:"

/** Test tag prefix of the day rows of the "Fechas" section (followed by the ISO date). */
internal const val NAV_DAY_TAG_PREFIX = "navDay:"

/** Test tag prefix of the month headers of the "Fechas" section (followed by the year and month, `2026-12`). */
internal const val NAV_MONTH_TAG_PREFIX = "navMonth:"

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
fun NavPaneHost(viewModel: AppViewModel, modifier: Modifier = Modifier) {
    val screen by viewModel.screen.collectAsStateWithLifecycle()
    val ritualDoneToday by viewModel.ritualDoneToday.collectAsStateWithLifecycle()
    val state by viewModel.repositoryState.collectAsStateWithLifecycle()
    val days by viewModel.daysIndex.collectAsStateWithLifecycle()
    NavPane(
        shown = screen,
        ritualDoneToday = ritualDoneToday,
        ritualEnabled = state !is RepositoryState.ReadOnly,
        days = days,
        dateLabel = viewModel::dateLabel,
        onScreen = { viewModel.navigate(Screen.Entries(it)) },
        onRitual = viewModel::openRitual,
        onDay = { viewModel.navigate(Screen.Day(it)) },
        modifier = modifier,
    )
}

/**
 * The glass left panel of the two-pane layout (UI-SPEC "NavPane"): the `backgroundSecondary` fill that is the glass source,
 * one full-pane `GlassSurface(SHEET)` over it (as the settings screen does), and in it one scrolling column with rubber-band
 * overscroll and the system-bar insets. It has no title, no top or bottom bar and no rail. The section "Pantallas" lists the
 * five screens and the ritual; the row of the screen [shown] is selected (the ritual row while the ritual is shown, none
 * while another screen such as the settings is). The section "Fechas" lists the [days] by month, always expanded, and
 * selects the day shown. Rows wrap their text, never cut it, so "Ritual de migración" and its mark
 * fit a 234 dp pane.
 */
@Composable
fun NavPane(
    shown: Screen,
    ritualDoneToday: Boolean,
    ritualEnabled: Boolean,
    days: List<MonthGroup>,
    dateLabel: (LocalDate) -> String,
    onScreen: (ListScreen) -> Unit,
    onRitual: () -> Unit,
    onDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalDotmarkColors.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navigationBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    GlassScreen(
        modifier = modifier.fillMaxSize().background(colors.backgroundSecondary),
        // Nothing scrolls behind the glass of the panel: the flat background is the glass source, as in the settings.
        list = { source -> Box(source) },
        overlays = {
            GlassSurface(level = GlassLevel.SHEET, shape = RectangleShape, modifier = Modifier.fillMaxSize()) {
                ProvideRubberBandOverscroll {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = Spacing.sm,
                            end = Spacing.sm,
                            top = statusBarTop + Spacing.sm,
                            bottom = navigationBarBottom + Spacing.lg,
                        ),
                    ) {
                        screensSection(shown, ritualDoneToday, ritualEnabled, onScreen, onRitual)
                        // The Tags section of plan 05-05 goes here, between Pantallas and Fechas (spec 14 section 3.4).
                        datesSection(shown, days, dateLabel, onDay)
                    }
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
 * The "Fechas" section (D-03): a divider, its header and, for each month newest first, a month header and one row per day
 * newest first. Months are always expanded, with no collapse control, no sticky header and no count. A day row shows the
 * ADR-147 label of [dateLabel] and is selected while its day view is the screen [shown]. With no days (a read-only file, no
 * entries) only the header shows.
 */
private fun LazyListScope.datesSection(
    shown: Screen,
    days: List<MonthGroup>,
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
    for (group in days) {
        item(key = "month-${group.month}", contentType = "month-header") { MonthHeader(group.month) }
        items(group.days, key = { "day-$it" }, contentType = { "day-row" }) { day ->
            MenuEntry(
                name = dateLabel(day),
                selected = shown == Screen.Day(day),
                onClick = { onDay(day) },
                tag = NAV_DAY_TAG_PREFIX + day,
            )
        }
    }
}

/** A month header of "Fechas": `bodySmall`, `textSecondary`, with heading semantics (UI-SPEC "Typography", "Spacing Scale"). */
@Composable
private fun MonthHeader(month: YearMonth) {
    Text(
        text = monthLabel(month),
        style = MaterialTheme.typography.bodySmall,
        color = LocalDotmarkColors.current.textSecondary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Spacing.md, end = Spacing.md, top = Spacing.md, bottom = Spacing.xs)
            .testTag(NAV_MONTH_TAG_PREFIX + month)
            .semantics { heading() },
    )
}
