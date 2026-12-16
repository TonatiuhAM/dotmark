package dev.tonatiuham.dotmark.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.domain.projection.ProblemKind
import dev.tonatiuham.dotmark.domain.projection.DaySection
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.HomeBlocks
import dev.tonatiuham.dotmark.domain.projection.ProjectedList
import dev.tonatiuham.dotmark.domain.projection.dayFilterLabel
import dev.tonatiuham.dotmark.domain.projection.dayFilterSpokenLabel
import dev.tonatiuham.dotmark.domain.projection.homeBlocks
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.domain.tags.TagSection
import dev.tonatiuham.dotmark.domain.tags.tagAccent
import dev.tonatiuham.dotmark.ui.components.Banner
import dev.tonatiuham.dotmark.ui.components.ACTION_WHAT_HAPPENED
import dev.tonatiuham.dotmark.ui.components.DISCARD_BANNER_TEXT
import dev.tonatiuham.dotmark.ui.components.DiscardPanel
import dev.tonatiuham.dotmark.ui.components.FormatBanner
import dev.tonatiuham.dotmark.ui.components.GlassNotice
import dev.tonatiuham.dotmark.ui.components.SyncConflictBanner
import dev.tonatiuham.dotmark.ui.components.UndoSnackbar
import dev.tonatiuham.dotmark.ui.components.rememberNoticeTimeoutMillis
import dev.tonatiuham.dotmark.ui.filter.ActiveFilterRow
import dev.tonatiuham.dotmark.ui.filter.TagFilterSheet
import dev.tonatiuham.dotmark.ui.layout.AdaptiveRoot
import dev.tonatiuham.dotmark.ui.layout.AddButtonSize
import dev.tonatiuham.dotmark.ui.layout.ListFrame
import dev.tonatiuham.dotmark.ui.layout.ListScrollRequest
import dev.tonatiuham.dotmark.ui.layout.NavPaneHost
import dev.tonatiuham.dotmark.ui.layout.NoMotion
import dev.tonatiuham.dotmark.ui.layout.PaneLayout
import dev.tonatiuham.dotmark.ui.layout.ThumbSide
import dev.tonatiuham.dotmark.ui.layout.rememberPaneLayout
import dev.tonatiuham.dotmark.ui.layout.sectionTransform
import dev.tonatiuham.dotmark.ui.layout.thumbSideOf
import dev.tonatiuham.dotmark.ui.lists.TaskOptionsMenu
import dev.tonatiuham.dotmark.ui.lists.dayRows
import dev.tonatiuham.dotmark.ui.lists.emptyStateItem
import dev.tonatiuham.dotmark.ui.lists.entryRows
import dev.tonatiuham.dotmark.ui.lists.filterEmptyStateItem
import dev.tonatiuham.dotmark.ui.lists.pendingMessageItem
import dev.tonatiuham.dotmark.ui.lists.groupedRows
import dev.tonatiuham.dotmark.ui.lists.isItemOf
import dev.tonatiuham.dotmark.ui.lists.listInset
import dev.tonatiuham.dotmark.ui.lists.listInsetFor
import dev.tonatiuham.dotmark.ui.lists.homeBlockRows
import dev.tonatiuham.dotmark.ui.lists.rememberRowHighlight
import dev.tonatiuham.dotmark.ui.lists.recentDoneBlock
import dev.tonatiuham.dotmark.ui.morph.LocalMorphHost
import dev.tonatiuham.dotmark.ui.morph.LocalPanelTopRoom
import dev.tonatiuham.dotmark.ui.morph.LocalOriginsShown
import dev.tonatiuham.dotmark.ui.morph.MorphHost
import dev.tonatiuham.dotmark.ui.morph.MorphHostState
import dev.tonatiuham.dotmark.ui.morph.MorphKey
import dev.tonatiuham.dotmark.ui.morph.MorphKind
import dev.tonatiuham.dotmark.ui.morph.MorphSurface
import dev.tonatiuham.dotmark.ui.morph.morphSource
import dev.tonatiuham.dotmark.ui.motion.LocalHaptics
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.rememberSystemReduceMotion
import dev.tonatiuham.dotmark.ui.motion.rememberViewHaptics
import dev.tonatiuham.dotmark.ui.nav.MorePopover
import dev.tonatiuham.dotmark.ui.nav.NavForm
import dev.tonatiuham.dotmark.ui.nav.SectionIndicatorState
import dev.tonatiuham.dotmark.ui.nav.rememberSectionIndicatorState
import dev.tonatiuham.dotmark.ui.nav.sectionMotion
import dev.tonatiuham.dotmark.ui.permissions.allFilesAccessIntent
import dev.tonatiuham.dotmark.ui.permissions.appNotificationSettingsIntent
import dev.tonatiuham.dotmark.ui.permissions.notificationsBlocked
import dev.tonatiuham.dotmark.ui.permissions.startSystemSettings
import dev.tonatiuham.dotmark.ui.ritual.RitualPhase
import dev.tonatiuham.dotmark.ui.ritual.RitualScreen
import dev.tonatiuham.dotmark.ui.ritual.RitualViewModel
import dev.tonatiuham.dotmark.ui.settings.SettingsCallbacks
import dev.tonatiuham.dotmark.ui.settings.SettingsScreen
import dev.tonatiuham.dotmark.ui.settings.SettingsViewModel
import dev.tonatiuham.dotmark.ui.settings.rememberMarkdownPicker
import dev.tonatiuham.dotmark.ui.sheets.LocalSheetDrafts
import dev.tonatiuham.dotmark.ui.states.FirstUseScreen
import dev.tonatiuham.dotmark.ui.states.NoPermissionCard
import dev.tonatiuham.dotmark.ui.states.NotFoundCard
import dev.tonatiuham.dotmark.ui.states.ReadFailedCard
import dev.tonatiuham.dotmark.ui.states.ReadOnlyBanner
import dev.tonatiuham.dotmark.ui.states.rememberGrantAccess
import dev.tonatiuham.dotmark.ui.sheets.ComposerMode
import dev.tonatiuham.dotmark.ui.sheets.DeleteConfirm
import dev.tonatiuham.dotmark.ui.sheets.EditSheet
import dev.tonatiuham.dotmark.ui.sheets.EntryComposer
import dev.tonatiuham.dotmark.ui.sheets.FixAllConfirm
import dev.tonatiuham.dotmark.ui.sheets.FormatProblemsList
import dev.tonatiuham.dotmark.ui.sheets.HeadingFixConfirm
import dev.tonatiuham.dotmark.ui.sheets.MalformedFixSheet
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing
import dev.tonatiuham.dotmark.ui.theme.color
import java.time.LocalDate

/** Accessibility label of the loading indicator; it has no visible text (UI-SPEC "Copywriting Contract"). */
internal const val DESCRIPTION_LOADING = "Cargando"

/** The banner text of a write that was discarded because a note changed outside the app (spec 08 section 6). */
internal const val NOTE_CHANGED_BANNER_TEXT = "La nota cambió por fuera; se recargó la lista."

/** Height of the loading indicator (UI-SPEC accent list, item 5). */
private val LoadingBarHeight = 2.dp

/**
 * Root screen. A loaded file is shown in the glass [ListFrame] (the section capsule, the circles, "+" and the "Más"
 * popover). Every other `RepositoryState` has its own screen (STATE-01, spec 01 section 9): the first-use screen, the
 * no-permission, not-found and read/write-error glass cards (no capsule, no circles, no "+"), and, for a file that is not UTF-8, the shell with its permanent read-only banner, no
 * rows and the "+" disabled (ADR-148). While the file loads, the previous content stays on screen under a 2 dp accent
 * progress bar. The storage permission is read again on every resume, so granting or revoking it in the system screen
 * changes the first-use screen without a restart; the repository re-reads the file on every start. Every resume also
 * refreshes the home-screen widget (spec 04 §3.7) and reads the date again, so the day headings and the day filter follow it
 * (ADR-264 R-3).
 */
@Composable
fun AppRoot(viewModel: AppViewModel, paneLayout: PaneLayout = rememberPaneLayout()) {
    RepositoryLifecycleEffect(viewModel.repository, viewModel::ensureRepositoryStarted)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPermission()
        viewModel.refreshWidget()
        viewModel.refreshToday()
    }
    DayChangeEffect(viewModel::refreshToday)
    CompositionLocalProvider(
        LocalHaptics provides rememberViewHaptics(),
        LocalReduceMotion provides rememberSystemReduceMotion(),
        LocalSheetDrafts provides viewModel.sheetDrafts,
    ) {
        val state by viewModel.repositoryState.collectAsStateWithLifecycle()
        val screen by viewModel.screen.collectAsStateWithLifecycle()
        val menuOpen by viewModel.menuOpen.collectAsStateWithLifecycle()
        val content by viewModel.content.collectAsStateWithLifecycle()
        val recentDone by viewModel.recentDone.collectAsStateWithLifecycle()
        val lastContent by viewModel.lastContent.collectAsStateWithLifecycle()
        val discardOpen by viewModel.discardOpen.collectAsStateWithLifecycle()
        val sheetOpen by viewModel.sheetOpen.collectAsStateWithLifecycle()
        // "Modo zurdo" is read here once and handed down as an explicit parameter, so toggling it in the settings mirrors the
        // thumb controls at once, on both screens, without recreating anything (spec 14 section 3.6, D-08..D-11).
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        val thumbSide = thumbSideOf(settings.leftHanded)
        // Back closes an open sheet first, then the "Ver qué pasó" panel, then the "Más" popover, then returns to Pendientes; at
        // Pendientes it is not intercepted (leaves the app).
        BackHandler(enabled = sheetOpen || discardOpen || menuOpen || screen != Screen.Home) { viewModel.onBack() }
        // The left panel exists only with two panes and a file to navigate: loaded, reloading with the previous content on
        // screen, or read-only. Without a file (first use, no permission, not found, read error, first load) the state
        // card or the progress bar fills the whole window (spec 14 section 3.4, ADR-201).
        val hasFile = state is RepositoryState.Loaded || state is RepositoryState.ReadOnly ||
            (state == RepositoryState.Loading && lastContent != null)
        val showNav = paneLayout == PaneLayout.TWO && hasFile
        // The form of the navigation follows the panes shown, which follow the window size, never a user choice (ADR-195):
        // it decides the order a section change slides by (spec 17 §4.3, R-4).
        val form = if (showNav) NavForm.SIDEBAR else NavForm.ONE_PANE
        // The one pill state of the form shown, derived only from the shown screen and never written back (spec 17 section 3.5,
        // section 4.1): created on the active slot, so after a recreation the pill is already there (ADR-232).
        val under = rememberUnder(viewModel, screen, form)
        val indicator = rememberSectionIndicatorState(if (form == NavForm.ONE_PANE) under else screen, form)
        // There is no "Más" popover on two panes (spec 17 sections 3.3 and 6): going to two panes with it open closes it, so
        // back on one pane it starts closed, and a menu state opened while on two panes is closed at once.
        LaunchedEffect(showNav, menuOpen) {
            if (showNav && menuOpen) viewModel.closeMenu()
        }
        // At the root, over both panes and never behind a condition: the lists keep their saved state (spec 18 section 4.1, ADR-214).
        MorphHost {
            AdaptiveRoot(
                showNav = showNav,
                nav = { NavPaneHost(viewModel, indicator) },
                thumbSide = thumbSide,
                content = {
                    ContentHost(
                        viewModel = viewModel,
                        state = state,
                        screen = screen,
                        under = under,
                        menuOpen = menuOpen,
                        content = content,
                        recentDone = recentDone,
                        lastContent = lastContent,
                        thumbSide = thumbSide,
                        form = form,
                        indicator = indicator,
                    )
                },
            )
        }
    }
}

/**
 * What the content shows while [screen] is the one shown: that one or, under one that covers it (the settings and, on one
 * pane, the ritual), the one that was opened from.
 */
@Composable
private fun rememberUnder(viewModel: AppViewModel, screen: Screen, form: NavForm): Screen {
    val last = remember { Last<Screen.Listing>() }
    if (screen is Screen.Listing) last.value = screen
    fun isUnder(it: Screen) = it is Screen.Listing || (it == Screen.Ritual && form == NavForm.SIDEBAR)
    return when {
        isUnder(screen) -> screen
        isUnder(viewModel.previousScreen) -> viewModel.previousScreen
        else -> last.value ?: Screen.Home
    }
}

/**
 * Whether what is around is under a full screen, or is one that is going: the notices and the panels are those of the one
 * that is seen, and only there.
 */
private val LocalCovered = compositionLocalOf { false }

/**
 * What the content pane shows (everything the one-pane root showed before the two-pane layout): by state the entry list,
 * the progress bar, a state card or the read-only shell, and on two panes the ritual. Over them, the full screens (spec 18
 * section 3.6), which leave the screen they were opened from ([under]) as it was: on one pane the ritual and, in every
 * repository state, the settings.
 * It is composed from one single place, inside the fixed slot of [AdaptiveRoot], so its saved state survives a change
 * between one and two panes. Every sheet, notice, banner and menu it draws is anchored to the pane (D-14).
 */
@Composable
private fun ContentHost(
    viewModel: AppViewModel,
    state: RepositoryState,
    screen: Screen,
    under: Screen,
    menuOpen: Boolean,
    content: ScreenContent?,
    recentDone: ProjectedList?,
    lastContent: ProjectedList?,
    thumbSide: ThumbSide,
    form: NavForm,
    indicator: SectionIndicatorState,
) {
    // A change between entry screens keeps the one frame (key "frame") and its list slides inside it; any other change of
    // screen (the ritual) changes the key and goes through the same motion: by rank between sections (an entry list and the
    // ritual), a fade for a screen that is not a section (ADR-231, NAV-08). One under a full screen does not move. The
    // routing below reads only the lambda parameter for the screen; the repository state and the content are the current ones.
    val reduceMotion = LocalReduceMotion.current
    val transform = sectionTransform()
    val host = LocalMorphHost.current
    val today by viewModel.today.collectAsStateWithLifecycle()
    // The last content that was not null: while there is no list on screen nothing is projected, and once there is one again
    // its projection takes a while off the main thread. Meanwhile the frame shows the last rows it had instead of nothing.
    val heldContent = remember { Last<ScreenContent>() }
    if (content != null) heldContent.value = content
    val heldRecentDone = remember { Last<ProjectedList>() }
    if (recentDone != null) heldRecentDone.value = recentDone
    if (state !is RepositoryState.Loaded || (screen is Screen.Listing && screen != Screen.Home)) heldRecentDone.value = null
    val settingsOpen = screen == Screen.Settings
    val ritualOpen = form == NavForm.ONE_PANE && screen == Screen.Ritual &&
        (state is RepositoryState.Loaded || state == RepositoryState.Loading)
    val covered = settingsOpen || ritualOpen
    // The ritual is left once the settings are over it, and starts again as they go.
    val ritualGone = rememberRitualGone(settingsOpen, host)
    // The window behind everything is light in every theme, and would be seen through two screens that cross.
    val ground = Modifier.background(LocalDotmarkColors.current.background)
    Box(if (covered) ground.clearAndSetSemantics { } else ground) {
        CompositionLocalProvider(LocalCovered provides covered) {
            AnimatedContent(
                targetState = under.takeUnless { it == Screen.Ritual && ritualGone },
                transitionSpec = {
                    val (from, to) = initialState to targetState
                    val still = from == null || to == null || covered || host?.isFullScreenShown == true
                    if (still) NoMotion else transform(sectionMotion(from, to, form, reduceMotion))
                },
                contentAlignment = Alignment.TopStart,
                label = "content",
                contentKey = { if (it is Screen.Listing) FRAME_KEY else it },
            ) { shown ->
                if (shown != null) {
                    when (state) {
                        is RepositoryState.Loaded, RepositoryState.Loading -> {
                            // Loaded and reloading reach the one entry frame below, so a reload never re-creates it and the
                            // loading bar stays in the frame's overlay, never inside the sliding list.
                            val loading = state == RepositoryState.Loading
                            // The rows it kept while the file reloads: with their headings, when it kept them (ADR-264, spec 01 section 9).
                            val previous = lastContent?.let { list ->
                                heldContent.value?.takeIf { it.list === list } ?: ScreenContent(list, null, filteredEmpty = false, today = today)
                            }
                            val shownContent = if (loading) previous else content ?: heldContent.value ?: previous
                            if (shown == Screen.Ritual) {
                                RitualHost(viewModel, thumbSide)
                            } else if (shownContent != null && shown is Screen.Listing) {
                                EntriesScreen(
                                    viewModel, shown, shownContent.list, if (loading) null else recentDone ?: heldRecentDone.value, menuOpen,
                                    loading = loading, sections = shownContent.sections, filteredEmpty = shownContent.filteredEmpty,
                                    thumbSide = thumbSide, form = form, indicator = indicator,
                                    daySections = shownContent.daySections, today = shownContent.today ?: today,
                                    pendingFilteredOut = shownContent.pendingFilteredOut,
                                )
                            } else if (loading) {
                                LoadingBar(Modifier.statusBarsPadding())
                            }
                        }
                        RepositoryState.NoFile, RepositoryState.NoPermission, is RepositoryState.NotFound, is RepositoryState.ReadFailed ->
                            StateScreen(viewModel, state)
                        is RepositoryState.ReadOnly -> ReadOnlyScreen(viewModel, shown, menuOpen, thumbSide, form, indicator)
                    }
                }
            }
        }
    }
    RitualSurface(viewModel, ritualOpen, thumbSide)
    SettingsSurface(viewModel, settingsOpen)
}

/**
 * The ritual of one pane, out of its row in the menu "Más" and back into the segment (spec 18 section 3.4 row 5). One that is
 * still shown has only gone to the other form.
 */
@Composable
private fun RitualSurface(app: AppViewModel, open: Boolean, thumbSide: ThumbSide) {
    MorphSurface(
        key = MorphKey.Ritual,
        open = open,
        kind = MorphKind.FullScreen,
        title = null,
        onDismiss = { app.onBack() },
        onReopen = app::openRitual,
        fades = { app.screen.value == Screen.Ritual },
    ) {
        CompositionLocalProvider(LocalCovered provides !open) { RitualHost(app, thumbSide, open) }
    }
}

/** Whether the settings, which are [open], have come to rest over what is under them: until they close, whatever moves them. */
@Composable
private fun rememberRitualGone(open: Boolean, host: MorphHostState?): Boolean {
    // Open from the first frame (a fold), they are there already.
    var gone by remember { mutableStateOf(open) }
    val atRest = host == null || host.isAtRest(MorphKey.Settings)
    LaunchedEffect(open, atRest) {
        if (!open) gone = false else if (atRest) gone = true
    }
    return open && gone
}

/**
 * The settings, out of their circle or the gear and back into it (spec 18 section 3.4 row 3). They show in every repository
 * state, so a file that went missing can still be replaced from there, and they stay composed while a file switch moves the
 * state through Loading and in both pane forms (their scroll position and their panel stay). Only "Atrás" takes them back:
 * any other change of screen leaves them where they are to fade (ADR-231).
 */
@Composable
private fun SettingsSurface(app: AppViewModel, open: Boolean) {
    val left = remember { Last<Screen>() }
    if (open) left.value = null
    MorphSurface(
        key = MorphKey.Settings,
        open = open,
        kind = MorphKind.FullScreen,
        title = null,
        onDismiss = {
            app.onBack()
            left.value = app.screen.value.takeIf { it != Screen.Settings }
        },
        onReopen = app::openSettings,
        fades = { left.value == null },
    ) {
        CompositionLocalProvider(LocalCovered provides !open) { SettingsHost(app) }
    }
}

/** The key of every entry screen in the content's transition: they share one frame, whose list slides inside it. */
private const val FRAME_KEY = "frame"

/**
 * The glass card of a state without a file to list: first use, no permission, file not found and read/write error. They
 * share the system picker and the grant screen, and the notices of the root draw over the card, so a refused pick is told.
 */
@Composable
private fun StateScreen(app: AppViewModel, state: RepositoryState) {
    val grant = rememberGrantAccess()
    val pick = rememberMarkdownPicker(app::onPicked)
    val overlays: @Composable BoxScope.() -> Unit = {
        Notices(app, Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(Spacing.lg))
    }
    when (state) {
        RepositoryState.NoFile -> {
            val granted by app.storageGranted.collectAsStateWithLifecycle()
            FirstUseScreen(granted = granted, onGrant = grant, onPick = pick, overlays = overlays)
        }
        RepositoryState.NoPermission -> NoPermissionCard(onGrant = grant, overlays = overlays)
        is RepositoryState.NotFound -> {
            val recents by app.recentFiles.collectAsStateWithLifecycle()
            NotFoundCard(recents = recents, onPick = pick, onRecent = app::onRecent, overlays = overlays)
        }
        is RepositoryState.ReadFailed -> ReadFailedCard(onRetry = app::retry, overlays = overlays)
        // The other states have their own screens; nothing else is routed here.
        RepositoryState.Loading, is RepositoryState.ReadOnly, is RepositoryState.Loaded -> Unit
    }
}

/**
 * A file that is not valid UTF-8 (spec 03 section 3.10, ADR-148): the shell with the permanent read-only banner in the
 * banner slot, the title of the screen being shown and no rows, with the "+" disabled. Nothing is projected from the
 * file, so no entry can be garbled, and nothing can be written: the "+" does nothing and the repository refuses writes
 * anyway. The ritual needs a loaded file, so its row of the "Más" popover only closes the popover here (ADR-177).
 */
@Composable
private fun ReadOnlyScreen(
    app: AppViewModel,
    screen: Screen,
    menuOpen: Boolean,
    thumbSide: ThumbSide,
    form: NavForm,
    indicator: SectionIndicatorState,
) {
    val list = (screen as? Screen.Entries)?.list ?: (app.previousScreen as? Screen.Entries)?.list ?: Screen.Home.list
    // The section the frame shows: the day while a day view is shown, else the list (the last one while another screen is).
    val shown: Screen.Listing = (screen as? Screen.Day) ?: Screen.Entries(list)
    val sheetOpen by app.sheetOpen.collectAsStateWithLifecycle()
    val editTarget by app.editTarget.collectAsStateWithLifecycle()
    ListFrame(
        section = shown,
        sectionScreen = { it },
        form = form,
        thumbSide = thumbSide,
        showRail = form == NavForm.ONE_PANE,
        backgroundHidden = sheetOpen || menuOpen,
        menuOpen = menuOpen,
        onMenuDismiss = app::closeMenu,
        popover = {
            if (form == NavForm.ONE_PANE) MoreHost(app, shown, readOnly = true, menuOpen = menuOpen, thumbSide = thumbSide)
        },
        // The title is the shown screen's, a day label while a day view is shown (spec 14 section 6).
        title = { section ->
            when (section) {
                is Screen.Day -> app.dateLabel(section.date)
                is Screen.Entries -> section.list.displayName()
            }
        },
        filterActive = false,
        indicator = indicator,
        onSection = { app.navigate(Screen.Entries(it)) },
        onMore = app::openMenu,
        onFilter = app::openFilter,
        onSettings = app::openSettings,
        onAdd = {},
        writesEnabled = false,
        banners = { ReadOnlyBanner() },
        list = emptyList,
        overlays = {
            val noticePosition = undoNoticePosition(thumbSide)
            // UI-SPEC "Shell" layer order: the undo notice is drawn before the scrim and the sheets, so it stays below them.
            Notices(app, noticePosition, NoticeLayer.UNDO)
            Sheets(app, thumbSide, editTarget)
            Notices(app, noticePosition, NoticeLayer.MESSAGE)
        },
    )
}

/** No rows at all: the list of a read-only file is the title and nothing else (ADR-148). */
private val emptyList: LazyListScope.(Screen.Listing) -> Unit = {}

/** The discreet 2 dp accent progress bar of a loading file; transparent track, no visible text. */
@Composable
private fun LoadingBar(modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        modifier = modifier
            .fillMaxWidth()
            .height(LoadingBarHeight)
            .semantics { contentDescription = DESCRIPTION_LOADING },
        color = LocalDotmarkColors.current.accent,
        trackColor = Color.Transparent,
    )
}

/**
 * One entry screen in the shell: the banners in the top slot, the title, the chip row of an active filter, then the rows
 * (or the empty state, or the empty-by-filter state) and, on Pendientes, the recent-done block with "Ver todas".
 * [list] is the projection after the screen's filter; [sections], when not null, are its groups (group-by-tag mode) and
 * are shown instead of the flat rows; [daySections], when not null, are the rows by day (ADR-264 D-03) with their headings
 * made against [today]; [filteredEmpty] says the screen has entries but none meets the filter; [pendingFilteredOut], that the
 * filter left only «Notas de hoy» on Pendientes (ADR-264 Q-1). [loading]
 * adds the progress bar over the rows of [list], which are then the previous content. [recentDone] is null on every
 * screen but Pendientes. [indicator] is the pill state AppRoot hoists for the capsule; a screen composed on its own (a
 * test) derives one from [screen].
 */
@Composable
internal fun EntriesScreen(
    viewModel: AppViewModel,
    screen: Screen.Listing,
    list: ProjectedList,
    recentDone: ProjectedList?,
    menuOpen: Boolean,
    loading: Boolean = false,
    sections: List<TagSection>? = null,
    filteredEmpty: Boolean = false,
    thumbSide: ThumbSide = ThumbSide.End,
    form: NavForm = NavForm.ONE_PANE,
    indicator: SectionIndicatorState = rememberSectionIndicatorState(screen, form),
    daySections: List<DaySection>? = null,
    today: LocalDate = viewModel.today.value,
    pendingFilteredOut: Boolean = false,
) {
    val conflictFiles by viewModel.conflictFiles.collectAsStateWithLifecycle()
    val formatProblems by viewModel.formatProblems.collectAsStateWithLifecycle()
    val discard by viewModel.discard.collectAsStateWithLifecycle()
    val discardIsNote by viewModel.discardIsNote.collectAsStateWithLifecycle()
    val discardOpen by viewModel.discardOpen.collectAsStateWithLifecycle()
    val tagColor = { name: String -> tagAccent(name).color() }
    // How many recent done tasks the home shows: the stored setting (spec 05 section 3.1).
    val recentLimit = viewModel.settings.collectAsStateWithLifecycle().value.recentDoneCount
    // Each screen keeps its own filter and group mode (spec 09 section 3.3 point 6, ADR-092).
    val views by viewModel.views.collectAsStateWithLifecycle()
    val view = views.getValue(screen.viewKey)
    val sheetOpen by viewModel.sheetOpen.collectAsStateWithLifecycle()
    val editTarget by viewModel.editTarget.collectAsStateWithLifecycle()
    val composer by viewModel.composer.collectAsStateWithLifecycle()
    val discardOver by viewModel.discardOver.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val editReturn = rememberEditReturn(viewModel)
    val grown = rememberGrownDay(viewModel, screen)
    val home = rememberHomeUnderDay(viewModel, screen, recentDone)
    val fresh = if (screen == Screen.Home && home != null) home else EntriesSection(screen, list, sections, filteredEmpty, view, recentDone, today, daySections, pendingFilteredOut)
    // Everything the rows read, fixed for this section: the list that slides out keeps showing its own snapshot, and so does
    // the one an edit panel goes back to until it is known where (spec 18 section 3.3).
    val section = editReturn.sectionFor(fresh, editTarget, busy)
    // The controls inset of every list item but the title: 76 dp on the thumb side on one pane, none on two (spec 17 §3.6,
    // ADR-232 (b), ADR-233). It follows the form and the hand only, never the scroll (ADR-230 R-5).
    val inset = listInsetFor(form, thumbSide)
    // A task opened from the widget (spec 12 §3, D-10): once Pendientes shows the rows of the loaded file with its current
    // view, its item is scrolled into view and flashes; the target is used once, so neither a recreation nor a return to
    // Pendientes does it again.
    val highlight = rememberRowHighlight()
    val scrollRequest = rememberWidgetScrollRequest(viewModel, screen, section)
    val colors = LocalDotmarkColors.current
    val highlightFill = { row: EntryRow -> highlight.fillOf(row.key, colors) }
    // While the panel a discard kept open is open, its notice is over that panel's scrim, not under it (ADR-257 (c2)).
    val overKeptPanel = discardOver != null && (editTarget?.id == discardOver || composer?.id == discardOver)
    // How much of the top of the window that notice takes: a panel ends below it (a short window, a tall panel).
    var noticeRoom by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    val discardBanner: @Composable (Modifier) -> Unit = { modifier ->
        Banner(
            text = if (discardIsNote) NOTE_CHANGED_BANNER_TEXT else DISCARD_BANNER_TEXT,
            actionLabel = ACTION_WHAT_HAPPENED,
            onAction = viewModel::openDiscard,
            actionModifier = if (LocalCovered.current) Modifier else Modifier.morphSource(MorphKey.Discard),
            modifier = modifier,
        )
    }
    ListFrame(
        section = section,
        sectionScreen = { it.screen },
        form = form,
        thumbSide = thumbSide,
        showRail = form == NavForm.ONE_PANE,
        grown = grown,
        below = home.takeIf { screen is Screen.Day },
        scrollRequest = scrollRequest,
        onScrolled = { scrolled ->
            viewModel.scrollTargetHandled()
            highlight.start(scrolled.key)
        },
        backgroundHidden = sheetOpen || menuOpen || discardOpen,
        menuOpen = menuOpen,
        onMenuDismiss = viewModel::closeMenu,
        popover = {
            if (form == NavForm.ONE_PANE) MoreHost(viewModel, screen, readOnly = false, menuOpen = menuOpen, thumbSide = thumbSide)
        },
        title = { shown ->
            when (val shownScreen = shown.screen) {
                is Screen.Entries -> shownScreen.list.displayName()
                is Screen.Day -> viewModel.dateLabel(shownScreen.date)
            }
        },
        filterActive = view.isActive,
        indicator = indicator,
        onSection = { viewModel.navigate(Screen.Entries(it)) },
        onMore = viewModel::openMenu,
        onFilter = viewModel::openFilter,
        onSettings = viewModel::openSettings,
        onAdd = viewModel::openComposer,
        banners = {
            if (conflictFiles.isNotEmpty()) SyncConflictBanner(conflictFiles)
            val problems = formatProblems?.count ?: 0
            if (problems > 0) {
                FormatBanner(
                    count = problems,
                    onReview = viewModel::openFormatList,
                    actionModifier = Modifier.morphSource(MorphKey.FormatList),
                )
            }
            if (discard != null && !overKeptPanel) discardBanner(Modifier)
        },
        // Reads only the snapshot it is given, never the current state: a tap on a row of the list that is sliding out acts
        // on the row it shows, with the list it belongs to (T-05.1-06).
        list = { shown ->
            val shownList = shown.list
            if (shown.view.isActive) {
                item(key = "active-filter", contentType = "active-filter") {
                    ActiveFilterRow(
                        filter = shown.view.filter,
                        tagColor = tagColor,
                        onChange = { viewModel.applyView(it, shown.view.grouped) },
                        onClear = viewModel::clearFilter,
                        modifier = Modifier.listInset(inset),
                        dayLabel = shown.view.days?.let { dayFilterLabel(it, shown.today) },
                        onRemoveDay = viewModel::removeDayFilter,
                        daySpoken = shown.view.days?.let { dayFilterSpokenLabel(it, shown.today) },
                    )
                }
            }
            val shownSections = shown.sections
            val shownScreen = shown.screen
            // Only Pendientes as it is shown takes the highlight; a list that is leaving does not.
            val fill = if (shownScreen == screen && screen == Screen.Home) highlightFill else NoFill
            if (shown.filteredEmpty) {
                filterEmptyStateItem(onClear = viewModel::clearFilter, inset = inset)
            } else if (shownList.rows.isEmpty()) {
                // A day is listed in Fechas only while it has a valid entry, so it has no unfiltered empty state (UI-SPEC).
                if (shownScreen is Screen.Entries) emptyStateItem(shownScreen.list, inset)
            } else if (shownSections != null) {
                groupedRows(
                    sections = shownSections,
                    dateLabel = viewModel::dateLabel,
                    tagColor = tagColor,
                    onCircleTap = { row -> viewModel.onCircleTap(shownList, row) },
                    onSwipe = { row, action -> viewModel.onSwipe(shownList, row, action) },
                    onBodyClick = { row -> viewModel.openEdit(shownList, row) },
                    inset = inset,
                    opens = shownScreen == screen,
                    onLongPress = { row -> viewModel.openOptions(shownList, row) },
                    fill = fill,
                )
            } else if (shown.daySections != null) {
                // The lists read by day (ADR-264 D-03): a heading for each day and its cards, with no date of their own.
                dayRows(
                    sections = shown.daySections,
                    today = shown.today,
                    tagColor = tagColor,
                    onCircleTap = { row -> viewModel.onCircleTap(shownList, row) },
                    onSwipe = { row, action -> viewModel.onSwipe(shownList, row, action) },
                    onBodyClick = { row -> viewModel.openEdit(shownList, row) },
                    inset = inset,
                    opens = shownScreen == screen,
                    onLongPress = { row -> viewModel.openOptions(shownList, row) },
                    fill = fill,
                )
            } else if (shownScreen == Screen.Home) {
                // The home in its blocks (spec 05 section 3.1.1, ADR-248); the gestures act on the whole list they come from.
                // With no pending task left but «Notas de hoy», the message goes above the block (ADR-264 Q-1).
                if (shown.pendingMessageShown) pendingMessageItem(shown.pendingFilteredOut, viewModel::clearFilter, inset)
                homeBlockRows(
                    blocks = shown.blocks,
                    dateLabel = viewModel::dateLabel,
                    tagColor = tagColor,
                    onCircleTap = { row -> viewModel.onCircleTap(shownList, row) },
                    onSwipe = { row, action -> viewModel.onSwipe(shownList, row, action) },
                    onBodyClick = { row -> viewModel.openEdit(shownList, row) },
                    inset = inset,
                    opens = shownScreen == screen,
                    onLongPress = { row -> viewModel.openOptions(shownList, row) },
                    fill = fill,
                )
            } else {
                entryRows(
                    list = shownList,
                    dateLabel = viewModel::dateLabel,
                    tagColor = tagColor,
                    onCircleTap = { row -> viewModel.onCircleTap(shownList, row) },
                    onSwipe = { row, action -> viewModel.onSwipe(shownList, row, action) },
                    onBodyClick = { row -> viewModel.openEdit(shownList, row) },
                    inset = inset,
                    opens = shownScreen == screen,
                    onLongPress = { row -> viewModel.openOptions(shownList, row) },
                    fill = fill,
                )
            }
            val shownRecentDone = shown.recentDone
            if (shownRecentDone != null) {
                recentDoneBlock(
                    list = shownRecentDone,
                    dateLabel = viewModel::dateLabel,
                    tagColor = tagColor,
                    onCircleTap = { row -> viewModel.onCircleTap(shownRecentDone, row) },
                    onSwipe = { row, action -> viewModel.onSwipe(shownRecentDone, row, action) },
                    onBodyClick = { row -> viewModel.openEdit(shownRecentDone, row) },
                    onShowAll = viewModel::showAll,
                    inset = inset,
                    opens = shownScreen == screen,
                    onLongPress = { row -> viewModel.openOptions(shownRecentDone, row) },
                    // Its header is one of the home blocks, which the group-by-tag mode does not have (spec 05 section 3.1.1).
                    limit = recentLimit.takeIf { !shown.view.grouped },
                )
            }
        },
        overlays = {
            if (loading) LoadingBar(Modifier.align(Alignment.TopCenter).statusBarsPadding())
            // The notice stays anchored at the bottom start; its padding on the side of the thumb keeps it clear of the "+" and
            // the section capsule stack (Q2), and it clears the keyboard. The undo notice follows the UI-SPEC "Shell" layer order: drawn before the scrim and the
            // sheets, it stays below them while a sheet is open (user decision, point 49). A message is drawn after the
            // sheets, so a failed write is told while the sheet stays open.
            val noticePosition = undoNoticePosition(thumbSide)
            Notices(viewModel, noticePosition, NoticeLayer.UNDO)
            val noticeOver = discard != null && overKeptPanel
            CompositionLocalProvider(LocalPanelTopRoom provides if (noticeOver) noticeRoom else 0.dp) {
                Sheets(viewModel, thumbSide, editTarget, editReturn)
            }
            TaskOptionsHost(viewModel, thumbSide)
            Notices(viewModel, noticePosition, NoticeLayer.MESSAGE)
            if (noticeOver) {
                // Where the banners always are, at the top of the window, above the panel and clear of its text field; drawn
                // after the sheets, so TalkBack reaches it, and before "Ver qué pasó", which opens over it (ADR-257 (c2)).
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .onSizeChanged { noticeRoom = with(density) { it.height.toDp() } + Spacing.sm }
                        .statusBarsPadding()
                        .padding(horizontal = Spacing.lg),
                ) {
                    discardBanner(Modifier)
                }
            }
            WhatHappened(viewModel)
        },
    )
}

/** The fill of a list that takes no highlight. */
private val NoFill: (EntryRow) -> Color = { Color.Unspecified }

/**
 * Where the list goes for the task the widget opened ([AppViewModel.scrollTarget], spec 12 §3, D-10), or null. Only once
 * Pendientes is shown and [section] has the rows of the loaded file with the view it has now (a filter the request cleared
 * may still be on the rows for a few frames): then the item of the task is looked up in the items the list emits, and when
 * it is not there (the file changed meanwhile) the target is used with no scroll and no flash.
 */
@Composable
private fun rememberWidgetScrollRequest(viewModel: AppViewModel, screen: Screen.Listing, section: EntriesSection): ListScrollRequest? {
    val target by viewModel.scrollTarget.collectAsStateWithLifecycle()
    val content by viewModel.content.collectAsStateWithLifecycle()
    val state by viewModel.repositoryState.collectAsStateWithLifecycle()
    val key = target ?: return null
    val current = content
    val model = (state as? RepositoryState.Loaded)?.model
    val settled = screen == Screen.Home && section.screen == Screen.Home && current != null && current.screen == Screen.Home &&
        current.list === section.list && current.view == section.view && model != null && current.list.model === model
    if (!settled) return null
    val request = remember(section, key) { widgetScrollRequest(section, key) }
    if (request == null) LaunchedEffect(section, key) { viewModel.scrollTargetHandled() }
    return request
}

/**
 * The item of the row [key] among the items the list of [section] emits, in their order: the title, the chip row of an
 * active filter, then the sections of the group-by-tag mode (each header, then its rows), the home's blocks (each header,
 * then its rows) or the flat rows. Null when the list has no such item. In the group-by-tag mode a task is in each of its
 * tags' sections (spec 09 §3.4): its item is the first one, the one location the literal reading of spec 12 §3 ("hace
 * scroll hasta esa tarea y la resalta") gives, a reading for the device review.
 */
internal fun widgetScrollRequest(section: EntriesSection, key: String): ListScrollRequest? {
    val list = section.list
    val row = list.rows.firstOrNull { it.key == key }
    if (section.filteredEmpty || row == null) return null
    var index = 1 // the screen title
    if (section.view.isActive) index++ // the chip row of the filter
    val sections = section.sections
    if (sections != null) {
        for (group in sections) {
            index++ // the section's header
            val at = group.rows.indexOfFirst { isItemOf(it.key, row) }
            if (at >= 0) return ListScrollRequest(index + at, group.rows[at].key)
            index += group.rows.size
        }
        return null
    }
    if (section.screen == Screen.Home) {
        if (section.pendingMessageShown) index++ // the message above «Notas de hoy»
        for (block in listOf(section.blocks.pending.rows, section.blocks.notes.rows)) {
            if (block.isEmpty()) continue
            index++ // the block's header
            val at = block.indexOfFirst { it.key == key }
            if (at >= 0) return ListScrollRequest(index + at, key)
            index += block.size
        }
        return null
    }
    return ListScrollRequest(index + list.rows.indexOfFirst { it.key == key }, key)
}

/**
 * Pendientes as it is under the day that is [screen], and as it was there when [screen] is Pendientes again, until its own
 * rows and its [recentDone] come: they are projected off the main thread, and until then it would show those of the day.
 */
@Composable
private fun rememberHomeUnderDay(viewModel: AppViewModel, screen: Screen.Listing, recentDone: ProjectedList?): EntriesSection? {
    val under by viewModel.homeUnderDay.collectAsStateWithLifecycle()
    val content by viewModel.content.collectAsStateWithLifecycle()
    val views by viewModel.views.collectAsStateWithLifecycle()
    val view = views.getValue(Screen.Home.viewKey)
    val fresh = remember(under, view) {
        under?.let { (home, done) ->
            EntriesSection(Screen.Home, home.list, home.sections, home.filteredEmpty, view, done, home.today ?: viewModel.today.value, home.daySections, home.pendingFilteredOut)
        }
    }
    val held = remember { Last<EntriesSection>() }
    if (fresh != null) held.value = fresh
    val isNeeded = screen is Screen.Day || (screen == Screen.Home && (content?.screen != Screen.Home || recentDone == null))
    if (!isNeeded) held.value = null
    return held.value
}

/**
 * The immutable snapshot of one entry section that [ListFrame] slides: the [screen], its rows after the filter ([list]),
 * its groups ([sections]), whether the filter left it empty, its own filter, day and group mode ([view]) and, on Pendientes,
 * the recent-done block. [daySections] are its rows by day, when it is one of the lists read by day, and [today] the date
 * their headings were made against. Identity equality on purpose: a new snapshot of the same screen re-composes the rows without a
 * transition, and comparing the projections deeply on every frame would cost for nothing.
 */
internal class EntriesSection(
    val screen: Screen.Listing,
    val list: ProjectedList,
    val sections: List<TagSection>?,
    val filteredEmpty: Boolean,
    val view: ScreenView,
    val recentDone: ProjectedList?,
    val today: LocalDate,
    val daySections: List<DaySection>? = null,
    val pendingFilteredOut: Boolean = false,
) {
    /** The home's [list] in its blocks (spec 05 section 3.1.1), split once per snapshot and only where it is shown. */
    val blocks: HomeBlocks by lazy(LazyThreadSafetyMode.NONE) { homeBlocks(list) }

    /**
     * Whether Pendientes in its blocks has a message above «Notas de hoy», for it has no pending task left (ADR-264 Q-1):
     * [pendingFilteredOut] picks which. Never in the group mode, which has no blocks.
     */
    val pendingMessageShown: Boolean
        get() = screen == Screen.Home && sections == null && !filteredEmpty && blocks.pending.rows.isEmpty() && blocks.notes.rows.isNotEmpty()
}

/**
 * The "Más" popover of the one-pane screens with the arguments its hosts share, so the entry and read-only screens cannot
 * drift (spec 17 §3.2, D8): [screen] is the section the capsule shows (its row draws its icon active), a list row navigates
 * (which closes the popover), and the ritual row opens the ritual, which a read-only file cannot run, so there it only closes
 * the popover (ADR-177). "✓ hecho hoy" follows the view model. [thumbSide] puts it on the content side of the capsule
 * (ADR-226). There is no popover on two panes (spec 17 §3.3): the frames pass it only on one pane.
 */
@Composable
private fun MoreHost(app: AppViewModel, screen: Screen, readOnly: Boolean, menuOpen: Boolean, thumbSide: ThumbSide) {
    val ritualDoneToday by app.ritualDoneToday.collectAsStateWithLifecycle()
    MorePopover(
        visible = menuOpen,
        shown = screen,
        ritualDoneToday = ritualDoneToday,
        ritualEnabled = !readOnly,
        thumbSide = thumbSide,
        onSelect = { app.navigate(Screen.Entries(it)) },
        onRitual = if (readOnly) app::closeMenu else app::openRitual,
        onDismiss = app::closeMenu,
        onReopen = app::openMenu,
    )
}

/**
 * The menu "Opciones" of the held task (spec 06 §3.4.4, ADR-250 (c)), over the lists of the entry screens on one and two panes
 * and over the view of a day. It comes out of the card that was held ([MorphHostState.held]), fixed for each opening. Its
 * option first lets go of that card, which is about to leave the list, so the menu fades at its place, and then marks the
 * task done by the path of the circle.
 */
@Composable
private fun TaskOptionsHost(app: AppViewModel, thumbSide: ThumbSide) {
    val options by app.options.collectAsStateWithLifecycle()
    val host = LocalMorphHost.current
    Held(options) { target, visible ->
        key(target.id) {
            val morphKey = remember { MorphKey.Options(host?.held ?: target.row.key) }
            TaskOptionsMenu(
                key = morphKey,
                visible = visible,
                thumbSide = thumbSide,
                onDone = {
                    host?.release()
                    app.onOptionsDone()
                },
                onDismiss = app::closeOptions,
                onReopen = { app.reopen() },
            )
        }
    }
}

/**
 * Where the notices of an entry screen sit: anchored at the bottom start, clearing the keyboard and the navigation bar. The
 * padding on the side of the thumb clears the "+" and capsule stack (`AddButtonSize + space.lg * 2`), so with [ThumbSide.End]
 * the notice stops short of the stack at its end, and with [ThumbSide.Start] ("Modo zurdo") it begins right of it (Q2,
 * ADR-197): the anchor, the wording and "Deshacer" do not change (D-11).
 */
@Composable
private fun BoxScope.undoNoticePosition(thumbSide: ThumbSide): Modifier {
    val clearStack = AddButtonSize + Spacing.lg * 2
    return Modifier
        .align(Alignment.BottomStart)
        .imePadding()
        .navigationBarsPadding()
        .padding(
            start = if (thumbSide == ThumbSide.Start) clearStack else Spacing.lg,
            bottom = Spacing.lg,
            end = if (thumbSide == ThumbSide.Start) Spacing.lg else clearStack,
        )
}

/** Which notices a [Notices] call draws: the screens that have sheets draw the two kinds at different layers. */
private enum class NoticeLayer { ALL, UNDO, MESSAGE }

/**
 * The notice being shown, or nothing: the undo notice with "Deshacer", or a message. [position] places it; every notice
 * has its own id, so a new one restarts the timeout even with the same text. [layer] limits what this call draws, so
 * one screen can draw the undo notice below its sheets and the messages above them.
 */
@Composable
private fun Notices(viewModel: AppViewModel, position: Modifier, layer: NoticeLayer = NoticeLayer.ALL) {
    if (LocalCovered.current) return
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    val noticeTimeout = rememberNoticeTimeoutMillis()
    notice?.takeIf { layer == NoticeLayer.ALL || (layer == NoticeLayer.UNDO) == (it is Notice.Undo) }?.let { shown ->
        key(shown.id) {
            when (shown) {
                is Notice.Undo -> UndoSnackbar(
                    kindText = shown.kind.noticeText(),
                    onUndo = { viewModel.onUndo(shown.id) },
                    onTimeout = viewModel::onNoticeTimeout,
                    noticeKey = shown.id,
                    waitsDoubleTap = shown.afterUndo,
                    modifier = position,
                )
                is Notice.Message -> GlassNotice(
                    text = shown.text,
                    actionLabel = null,
                    onAction = {},
                    onTimeout = viewModel::onNoticeTimeout,
                    timeoutMillis = noticeTimeout,
                    noticeKey = shown.id,
                    modifier = position,
                )
            }
        }
    }
}

/** Height of the controls of the ritual (48 dp), used to lift the notice above the decision buttons. */
private val RitualControlHeight = 48.dp

/**
 * The migration ritual in place of the shell (spec 10): the ritual enters when this is composed and [open] and leaves when
 * it is not (back, "Salir" or completion), so leaving by any way writes nothing and stores no date (RIT-02). One that has
 * closed and is still seen shows what it showed, and nothing in it decides. The results of
 * the decisions go through the same mapping as the lists' (notices, discard banner), so the undo notice follows ADR-149;
 * when the queue runs out the root returns to Pendientes and shows "Ritual completado" (the message replaces the undo
 * notice of the last decision: an open question for the user). The notice and the discard banner draw above the ritual.
 */
@Composable
private fun RitualHost(app: AppViewModel, thumbSide: ThumbSide, open: Boolean = true) {
    val ritual: RitualViewModel = viewModel(factory = app.ritualViewModelFactory())
    val phase by ritual.phase.collectAsStateWithLifecycle()
    val busy by ritual.busy.collectAsStateWithLifecycle()
    val discard by app.discard.collectAsStateWithLifecycle()
    val discardIsNote by app.discardIsNote.collectAsStateWithLifecycle()
    val tagColor = { name: String -> tagAccent(name).color() }
    val held = remember { Last<RitualPhase>() }
    if (open) held.value = phase

    DisposableEffect(ritual, open) {
        // The app collects the ritual's results beyond this screen, so a decision still writing when the ritual is left
        // keeps its notice (review IN-01).
        app.collectRitual(ritual)
        val opening = if (open) ritual.start() else null
        onDispose { if (opening != null) ritual.exit(opening) }
    }
    RitualScreen(
        phase = held.value ?: phase,
        dateLabel = app::dateLabel,
        tagColor = tagColor,
        busy = busy,
        onDecide = { card, decision -> if (open) ritual.decide(card, decision) },
        onExit = {
            ritual.exit()
            app.navigate(Screen.Home)
        },
        thumbSide = thumbSide,
        overlays = {
            if (discard != null) {
                // Below "Salir", at the top; the card is centered and does not reach it.
                Banner(
                    text = if (discardIsNote) NOTE_CHANGED_BANNER_TEXT else DISCARD_BANNER_TEXT,
                    actionLabel = ACTION_WHAT_HAPPENED,
                    onAction = app::openDiscard,
                    actionModifier = if (LocalCovered.current) Modifier else Modifier.morphSource(MorphKey.Discard),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(start = Spacing.lg, end = Spacing.lg, top = RitualControlHeight + Spacing.sm),
                )
            }
            // Above the decision buttons at the bottom end, so the notice never covers them.
            Notices(
                app,
                Modifier
                    .align(Alignment.BottomStart)
                    .navigationBarsPadding()
                    .padding(start = Spacing.lg, end = Spacing.lg, bottom = RitualControlHeight + Spacing.xl + Spacing.lg),
            )
            WhatHappened(app)
        },
    )
}

/**
 * The settings over the shell (spec 15): the stored options, the file switch through the recents and the system
 * picker, and the two permissions. The storage permission and the notification block are read again on every resume,
 * after the user may have used the system screen that [SettingsScreen] sends them to. The root's notice draws above it.
 */
@Composable
private fun SettingsHost(app: AppViewModel) {
    val model: SettingsViewModel = viewModel(factory = app.settingsViewModelFactory())
    val settings by model.settings.collectAsStateWithLifecycle()
    val activePath by model.activePath.collectAsStateWithLifecycle()
    val recentFiles by model.recentFiles.collectAsStateWithLifecycle()
    val message by model.message.collectAsStateWithLifecycle()
    val storageGranted by model.storageGranted.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var blocked by remember { mutableStateOf(notificationsBlocked(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        model.refreshPermission()
        blocked = notificationsBlocked(context)
    }
    val choose = rememberMarkdownPicker(model::onPicked)
    val callbacks = remember(model, context) {
        SettingsCallbacks(
            onTheme = model::setTheme,
            onAccent = model::setAccent,
            onLeftHanded = model::setLeftHanded,
            onShowNotes = model::setShowNotes,
            onNotificationEnabled = model::setNotificationEnabled,
            onNotificationTime = model::setNotificationTime,
            onStepRecent = model::stepRecent,
            onRecent = model::onRecent,
            onRemoveRecent = model::removeRecent,
            onChooseFile = choose,
            onGrantStorage = { context.startSystemSettings(allFilesAccessIntent(context.packageName)) },
            onGrantNotifications = { context.startSystemSettings(appNotificationSettingsIntent(context.packageName)) },
            onNotificationPermissionResult = { blocked = notificationsBlocked(context) },
            onClearMessage = model::clearMessage,
            onTimeSheetOpen = app::reportContentOverlay,
        )
    }
    SettingsScreen(
        settings = settings,
        activePath = activePath,
        recentFiles = recentFiles,
        message = message,
        storageGranted = storageGranted,
        notificationsBlocked = blocked,
        callbacks = callbacks,
        session = model.session,
        overlays = {
            Notices(
                app,
                Modifier
                    .align(Alignment.BottomStart)
                    .navigationBarsPadding()
                    .padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.lg + RitualControlHeight + Spacing.lg),
            )
        },
    )
}

/** The last non-null value of a sheet's state, so the sheet can play its exit after the state that opened it is cleared. */
private class Last<T : Any> {
    var value: T? = null
}

/**
 * Composes [content] for the last non-null [value]; `visible` is false once [value] is null, which plays the sheet's exit.
 * Each sheet keys its own state to what opened it, so opening it again never shows what was typed the time before, unless
 * a tap turned its close round ([AppViewModel.reopen]).
 */
@Composable
private fun <T : Any> Held(value: T?, content: @Composable (held: T, visible: Boolean) -> Unit) {
    val last = remember { Last<T>() }
    if (value != null) last.value = value
    last.value?.let { content(it, value != null) }
}

/** The panel "Ver qué pasó", over the entry screens and the ritual. */
@Composable
private fun WhatHappened(app: AppViewModel) {
    if (LocalCovered.current) return
    val discard by app.discard.collectAsStateWithLifecycle()
    val open by app.discardOpen.collectAsStateWithLifecycle()
    val typed by app.discardTyped.collectAsStateWithLifecycle()
    Held(discard.takeIf { open }) { info, visible ->
        DiscardPanel(info = info, onClose = app::closeDiscard, visible = visible, onReopen = app::openDiscard, typed = typed)
    }
}

/**
 * The in-window sheets of the entry screens (specs 03, 06, 07, 08, 09): the filter, the format-problem list, the
 * edit sheet with the confirmation of its delete, the composer and the two format confirmations. Each is a sibling overlay with its own scrim, drawn in this
 * order, so the confirmations sit over the list and the edit sheet gives way to the child composer. The filter is on
 * the [thumbSide], where its circle is. [editTarget] is the open edit, and [editReturn] where it goes back to after a write.
 */
@Composable
private fun Sheets(viewModel: AppViewModel, thumbSide: ThumbSide, editTarget: EditTarget?, editReturn: EditReturn? = null) {
    val filterSheet by viewModel.filterSheet.collectAsStateWithLifecycle()
    val views by viewModel.views.collectAsStateWithLifecycle()
    val formatListOpen by viewModel.formatListOpen.collectAsStateWithLifecycle()
    val formatProblems by viewModel.formatProblems.collectAsStateWithLifecycle()
    val deleteConfirm by viewModel.deleteConfirm.collectAsStateWithLifecycle()
    val composer by viewModel.composer.collectAsStateWithLifecycle()
    val fixChoice by viewModel.fixChoice.collectAsStateWithLifecycle()
    val headingPreview by viewModel.headingPreview.collectAsStateWithLifecycle()
    val fixAllConfirm by viewModel.fixAllConfirm.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    val today by viewModel.today.collectAsStateWithLifecycle()
    val daysIndex by viewModel.daysIndex.collectAsStateWithLifecycle()

    Held(filterSheet) { state, visible ->
        // The chips are the tags of the file now (a vanished tag leaves the filter); the selection starts from the
        // screen's own filter and group mode.
        val view = views.getValue(state.key)
        // One surface for every opening, so a new one turns the close of the last one round.
        TagFilterSheet(
            available = suggestions,
            current = view.filter,
            grouped = view.grouped,
            tagColor = { name -> tagAccent(name).color() },
            // A day opened from «Fechas» has no day filter, only tags (ADR-264 D-20).
            days = view.days,
            showDays = state.key is ViewKey.OfList,
            today = today,
            entryDays = daysIndex.months,
            onApply = { filter, days, grouped -> viewModel.applyView(filter, days, grouped) },
            onDismiss = viewModel::closeFilter,
            visible = visible,
            thumbSide = thumbSide,
            id = state.id,
            // Once applied there is nothing to put back: the circle opens it again.
            onReopen = { if (!viewModel.reopen()) viewModel.openFilter() },
        )
    }
    Held(if (formatListOpen) formatProblems else null) { problems, visible ->
        // A list that has not caught up with the file yet shows buttons that may be about to go: nothing goes back to them.
        val shown by rememberUpdatedState(problems)
        val isCurrent = remember { { (viewModel.repositoryState.value as? RepositoryState.Loaded)?.model === shown.model } }
        CompositionLocalProvider(LocalOriginsShown provides isCurrent) {
            FormatProblemsList(
                problems = problems,
                onFix = { problem -> viewModel.onFixProblem(problems, problem) },
                onDismiss = viewModel::closeFormatList,
                visible = visible,
                // Only when at least one problem has a correction (C-03, ADR-210).
                onFixAll = if (problems.fixAll.items.isNotEmpty()) { { viewModel.onFixAll(problems) } } else null,
                onReopen = viewModel::openFormatList,
            )
        }
    }
    Held(editTarget) { target, visible ->
        // One surface for every edit of the same card, so a new one turns the close of the last one round.
        val morphKey = editMorphKey(target)
        key(morphKey) {
            val malformed = target.row.kind == RowKind.Malformed
            EditSheet(
                row = target.row,
                suggestions = suggestions,
                busy = busy,
                canMakeChild = malformed && remember(target) { viewModel.canMakeChild(target) },
                onSave = viewModel::onSaveEdit,
                onAddChild = viewModel::onAddChild,
                onConvert = viewModel::onConvert,
                onFixHoist = viewModel::onFixHoist,
                onFixChild = viewModel::onFixChild,
                onDelete = viewModel::onDelete,
                onDismiss = viewModel::closeSheet,
                initialTags = target.ownTags,
                fixExpanded = malformed,
                visible = visible,
                morphKey = morphKey,
                id = target.id,
                // After a write what was open is of a file that is no more: it opens what became of it.
                onReopen = { if (!viewModel.reopen()) editReturn?.reopen() },
            )
        }
    }
    // Over the edit panel, which stays open under it.
    Held(deleteConfirm) { delete, visible ->
        DeleteConfirm(
            isNote = delete.target.row.kind == RowKind.Note,
            children = delete.children,
            busy = busy,
            onConfirm = viewModel::onConfirmDelete,
            onCancel = viewModel::onCancelDelete,
            visible = visible,
            // After a write there is nothing to put back.
            onReopen = { viewModel.reopen() },
        )
    }
    Held(composer) { state, visible ->
        // The composer of a child comes out of its button in the edit panel, not of the "+" (spec 18 section 3.4 row 15).
        val morphKey = if (state.mode == ComposerMode.CHILD) MorphKey.Child(state.kind) else MorphKey.Plus
        // One surface for every opening from the same origin, so a new one turns the close of the last one round.
        key(morphKey) {
            EntryComposer(
                mode = state.mode,
                startKind = state.kind,
                suggestions = suggestions,
                busy = busy,
                onConfirm = viewModel::onCompose,
                onDismiss = viewModel::closeSheet,
                visible = visible,
                morphKey = morphKey,
                id = state.id,
                // After a write there is nothing to put back: the "+" opens a new composer.
                onReopen = { if (!viewModel.reopen() && morphKey == MorphKey.Plus) viewModel.openComposer() },
            )
        }
    }
    // Over the list of problems, which stays open under them. After a write there is nothing to put back: the line of the
    // problem may be another one by now.
    Held(fixChoice) { choice, visible ->
        val morphKey = MorphKey.FormatFix(choice.index, ProblemKind.ENTRY)
        key(morphKey) {
            MalformedFixSheet(
                canMakeChild = remember(choice) { viewModel.canMakeChild(choice) },
                busy = busy,
                onHoist = viewModel::onFixHoist,
                onChild = viewModel::onFixChild,
                onDismiss = viewModel::closeFixChoice,
                visible = visible,
                morphKey = morphKey,
                onReopen = { viewModel.reopen() },
            )
        }
    }
    Held(headingPreview) { fix, visible ->
        val morphKey = MorphKey.FormatFix(fix.index, ProblemKind.HEADING)
        key(morphKey) {
            HeadingFixConfirm(
                preview = fix.preview,
                busy = busy,
                onConfirm = viewModel::onConfirmHeadingFix,
                onCancel = viewModel::onCancelHeadingFix,
                visible = visible,
                morphKey = morphKey,
                onReopen = { viewModel.reopen() },
            )
        }
    }
    Held(fixAllConfirm) { batch, visible ->
        FixAllConfirm(
            batch = batch,
            busy = busy,
            onConfirm = viewModel::onConfirmFixAll,
            onLeave = viewModel::onCancelFixAll,
            visible = visible,
            onReopen = { viewModel.reopen() },
        )
    }
}

/** What the edit panel of [target] flies under: the card that was tapped, or that of its row if nothing was. */
@Composable
private fun editMorphKey(target: EditTarget): MorphKey.Row {
    val host = LocalMorphHost.current ?: return remember(target.id) { MorphKey.Row(target.row.key) }
    remember(host, target.id) {
        val tapped = host.card?.item
        if (tapped == null || !isItemOf(tapped, target.row)) host.openFromCard(target.row.key)
    }
    return host.card?.key ?: MorphKey.Row(target.row.key)
}
