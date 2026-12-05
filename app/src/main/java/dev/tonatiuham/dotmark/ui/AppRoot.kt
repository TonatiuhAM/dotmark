package dev.tonatiuham.dotmark.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.domain.projection.ProjectedList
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
import dev.tonatiuham.dotmark.ui.layout.AddButtonSize
import dev.tonatiuham.dotmark.ui.layout.ScreensMenu
import dev.tonatiuham.dotmark.ui.layout.Shell
import dev.tonatiuham.dotmark.ui.lists.emptyStateItem
import dev.tonatiuham.dotmark.ui.lists.entryRows
import dev.tonatiuham.dotmark.ui.lists.recentDoneBlock
import dev.tonatiuham.dotmark.ui.motion.LocalHaptics
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.rememberSystemReduceMotion
import dev.tonatiuham.dotmark.ui.motion.rememberViewHaptics
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing
import dev.tonatiuham.dotmark.ui.theme.color

/** Accessibility label of the loading indicator; it has no visible text (UI-SPEC "Copywriting Contract"). */
internal const val DESCRIPTION_LOADING = "Cargando"

/** Height of the loading indicator (UI-SPEC accent list, item 5). */
private val LoadingBarHeight = 2.dp

/**
 * Root screen. A loaded file is shown in the glass [Shell] (rail, "+", screens menu); every other `RepositoryState`
 * is still rendered with its UI-SPEC copy, and the glass state cards replace those plain Texts in later plans without
 * changing this `when`. While the file loads, the previous content stays on screen under a 2 dp accent progress bar.
 */
@Composable
fun AppRoot(viewModel: AppViewModel) {
    RepositoryLifecycleEffect(viewModel.repository)
    CompositionLocalProvider(
        LocalHaptics provides rememberViewHaptics(),
        LocalReduceMotion provides rememberSystemReduceMotion(),
    ) {
        val state by viewModel.repositoryState.collectAsStateWithLifecycle()
        val screen by viewModel.screen.collectAsStateWithLifecycle()
        val menuOpen by viewModel.menuOpen.collectAsStateWithLifecycle()
        val current by viewModel.current.collectAsStateWithLifecycle()
        val recentDone by viewModel.recentDone.collectAsStateWithLifecycle()
        val lastContent by viewModel.lastContent.collectAsStateWithLifecycle()
        val discardOpen by viewModel.discardOpen.collectAsStateWithLifecycle()
        // Back closes the "Ver qué pasó" panel, then the menu, then returns to Pendientes; at Pendientes it is not
        // intercepted (leaves the app).
        BackHandler(enabled = discardOpen || menuOpen || screen != Screen.Home) { viewModel.onBack() }
        when (state) {
            is RepositoryState.Loaded -> {
                val list = current
                val shown = screen
                if (list != null && shown is Screen.Entries) {
                    EntriesScreen(viewModel, shown, list, recentDone, menuOpen)
                }
            }
            RepositoryState.Loading -> {
                val previous = lastContent
                val shown = screen
                if (previous != null && shown is Screen.Entries) {
                    EntriesScreen(viewModel, shown, previous, recentDone = null, menuOpen = menuOpen, loading = true)
                } else {
                    LoadingBar(Modifier.statusBarsPadding())
                }
            }
            RepositoryState.NoFile -> Text("Antes de empezar")
            RepositoryState.NoPermission -> Text("Falta el acceso a los archivos")
            is RepositoryState.NotFound -> Text("No se encontró el archivo")
            is RepositoryState.ReadOnly ->
                Text("El archivo no está en UTF-8, así que solo se puede leer. dotmark no lo modificará.")
            is RepositoryState.ReadFailed -> Text("No se pudo leer o escribir el archivo. Revisa que siga ahí.")
        }
    }
}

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
 * One entry screen in the shell: the banners in the top slot, the title, then the rows (or the empty state) and, on
 * Pendientes, the recent-done block with "Ver todas". [loading] adds the progress bar over the rows of [list], which
 * are then the previous content. [recentDone] is null on every screen but Pendientes.
 */
@Composable
internal fun EntriesScreen(
    viewModel: AppViewModel,
    screen: Screen.Entries,
    list: ProjectedList,
    recentDone: ProjectedList?,
    menuOpen: Boolean,
    loading: Boolean = false,
) {
    // One scroll state per screen: a new screen starts at the top, a configuration change keeps the position.
    val listState = key(screen) { rememberLazyListState() }
    val conflictFiles by viewModel.conflictFiles.collectAsStateWithLifecycle()
    val formatProblems by viewModel.formatProblems.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    val discard by viewModel.discard.collectAsStateWithLifecycle()
    val discardOpen by viewModel.discardOpen.collectAsStateWithLifecycle()
    val noticeTimeout = rememberNoticeTimeoutMillis()
    val tagColor = { name: String -> tagAccent(name).color() }
    Shell(
        title = screen.list.displayName(),
        listState = listState,
        filterActive = false,
        onScreens = viewModel::openMenu,
        onFilter = {}, // The filter sheet arrives in plan 04-15.
        onSettings = {}, // The settings screen arrives in plan 04-17.
        onAdd = {}, // The composer arrives in plan 04-13.
        banners = {
            if (conflictFiles.isNotEmpty()) SyncConflictBanner(conflictFiles)
            val problems = formatProblems?.count ?: 0
            if (problems > 0) FormatBanner(count = problems, onReview = viewModel::openFormatList)
            if (discard != null) {
                Banner(text = DISCARD_BANNER_TEXT, actionLabel = ACTION_WHAT_HAPPENED, onAction = viewModel::openDiscard)
            }
        },
        list = {
            if (list.rows.isEmpty()) {
                emptyStateItem(screen.list)
            } else {
                entryRows(
                    list = list,
                    dateLabel = viewModel::dateLabel,
                    tagColor = tagColor,
                    onCircleTap = { row -> viewModel.onCircleTap(list, row) },
                    onSwipe = { row, action -> viewModel.onSwipe(list, row, action) },
                    onBodyClick = viewModel::openEdit,
                )
            }
            if (recentDone != null) {
                recentDoneBlock(
                    list = recentDone,
                    dateLabel = viewModel::dateLabel,
                    tagColor = tagColor,
                    onCircleTap = { row -> viewModel.onCircleTap(recentDone, row) },
                    onSwipe = { row, action -> viewModel.onSwipe(recentDone, row, action) },
                    onBodyClick = viewModel::openEdit,
                    onShowAll = viewModel::showAll,
                )
            }
        },
        overlays = {
            if (loading) LoadingBar(Modifier.align(Alignment.TopCenter).statusBarsPadding())
            // The notice sits at the bottom start; its end padding keeps it clear of the "+" and the rail stack.
            notice?.let { shown ->
                val position = Modifier
                    .align(Alignment.BottomStart)
                    .navigationBarsPadding()
                    .padding(start = Spacing.lg, bottom = Spacing.lg, end = AddButtonSize + Spacing.lg * 2)
                key(shown.id) {
                    when (shown) {
                        is Notice.Undo -> UndoSnackbar(
                            kindText = shown.kind.noticeText(),
                            onUndo = viewModel::onUndo,
                            onTimeout = viewModel::onNoticeTimeout,
                            noticeKey = shown.id,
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
            ScreensMenu(
                visible = menuOpen,
                current = screen.list,
                onSelect = { viewModel.navigate(Screen.Entries(it)) },
                onDismiss = viewModel::closeMenu,
            )
            val discarded = discard
            if (discardOpen && discarded != null) DiscardPanel(info = discarded, onClose = viewModel::closeDiscard)
        },
    )
}
