package dev.tonatiuham.dotmark.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.data.RecentFile
import dev.tonatiuham.dotmark.domain.recentLabels
import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.domain.settings.AppSettings
import dev.tonatiuham.dotmark.domain.settings.NotificationKind
import dev.tonatiuham.dotmark.domain.settings.RECENT_DONE_RANGE
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import dev.tonatiuham.dotmark.ui.components.AmberNotice
import dev.tonatiuham.dotmark.ui.components.GlassCard
import dev.tonatiuham.dotmark.ui.components.GlassCardGap
import dev.tonatiuham.dotmark.ui.components.GlassDivider
import dev.tonatiuham.dotmark.ui.components.GlassNotice
import dev.tonatiuham.dotmark.ui.components.GlassPillButton
import dev.tonatiuham.dotmark.ui.components.GlassSegmented
import dev.tonatiuham.dotmark.ui.components.GlassStepper
import dev.tonatiuham.dotmark.ui.components.GlassSwitch
import dev.tonatiuham.dotmark.ui.components.PanelIcon
import dev.tonatiuham.dotmark.ui.components.PillVisualHeight
import dev.tonatiuham.dotmark.ui.components.StatusChip
import dev.tonatiuham.dotmark.ui.components.ValuePill
import dev.tonatiuham.dotmark.ui.components.drawBackArrowIcon
import dev.tonatiuham.dotmark.ui.components.drawBellIcon
import dev.tonatiuham.dotmark.ui.components.drawCheckedCircleIcon
import dev.tonatiuham.dotmark.ui.components.drawCrossIcon
import dev.tonatiuham.dotmark.ui.components.drawDriveIcon
import dev.tonatiuham.dotmark.ui.components.drawFilledPill
import dev.tonatiuham.dotmark.ui.components.drawFolderIcon
import dev.tonatiuham.dotmark.ui.components.drawGlow
import dev.tonatiuham.dotmark.ui.components.drawGlowRoundRect
import dev.tonatiuham.dotmark.ui.components.drawHandIcon
import dev.tonatiuham.dotmark.ui.components.drawNotesIcon
import dev.tonatiuham.dotmark.ui.components.drawPaletteIcon
import dev.tonatiuham.dotmark.ui.components.glassGradientBackground
import dev.tonatiuham.dotmark.ui.components.innerEdge
import dev.tonatiuham.dotmark.ui.components.innerFill
import dev.tonatiuham.dotmark.ui.components.lineInk
import dev.tonatiuham.dotmark.ui.components.rememberNoticeTimeoutMillis
import dev.tonatiuham.dotmark.ui.glass.GlassScreen
import dev.tonatiuham.dotmark.ui.layout.IconStroke
import dev.tonatiuham.dotmark.ui.morph.MorphKey
import dev.tonatiuham.dotmark.ui.morph.morphClose
import dev.tonatiuham.dotmark.ui.morph.morphSource
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.motion.Springs
import dev.tonatiuham.dotmark.ui.motion.motionSpring
import dev.tonatiuham.dotmark.ui.nav.pillSlot
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing
import dev.tonatiuham.dotmark.ui.theme.color
import dev.tonatiuham.dotmark.ui.theme.inkOn
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Test tags of the screen and of the controls a test needs to find (the labels are shared by several nodes). */
internal const val SETTINGS_SCREEN_TAG = "settingsScreen"
internal const val SETTINGS_PATH_TAG = "settingsPath"
internal const val SETTINGS_RECENT_TAG_PREFIX = "settingsRecent:"
internal const val SETTINGS_REMOVE_TAG_PREFIX = "settingsRemove:"
internal const val SETTINGS_ACCENT_TAG_PREFIX = "settingsAccent:"
internal const val SETTINGS_THEME_TAG_PREFIX = "settingsTheme:"
internal const val SETTINGS_LEFT_HANDED_TAG = "settingsLeftHanded"
internal const val SETTINGS_SHOW_NOTES_TAG = "settingsShowNotes"
internal const val SETTINGS_NOTIFICATION_SWITCH_TAG_PREFIX = "settingsNotificationSwitch:"
internal const val SETTINGS_NOTIFICATION_TIME_TAG_PREFIX = "settingsNotificationTime:"
internal const val SETTINGS_STEP_DOWN_TAG = "settingsRecentDoneDown"
internal const val SETTINGS_STEP_UP_TAG = "settingsRecentDoneUp"
internal const val SETTINGS_STEP_VALUE_TAG = "settingsRecentDoneValue"
internal const val SETTINGS_CARD_TAG_PREFIX = "settingsCard:"
internal const val SETTINGS_THEME_TAG = "settingsTheme"
internal const val SETTINGS_RECENTS_TAG = "settingsRecents"

/** The six glass cards of the screen, in the order of the mockup (spec 15 section 4.1, ADR-245). */
internal enum class SettingsCard { FILE, PREFERENCES, ACCENT, NOTIFICATIONS, LISTS, STORAGE }

/** Test semantics: the path of the recent the highlight of the active file goes to, or null when none has it. */
internal val RecentHighlight = SemanticsPropertyKey<String?>("RecentHighlight")
internal var SemanticsPropertyReceiver.recentHighlight by RecentHighlight

/** Test semantics: whether a control is drawn dimmed (the time of a notification that is off, spec 15 section 4.1). */
internal val Dimmed = SemanticsPropertyKey<Boolean>("Dimmed")
internal var SemanticsPropertyReceiver.dimmed by Dimmed

/** What a screen reader says for the back arrow (spec 15 section 4.1, ADR-245). */
internal const val DESCRIPTION_BACK = "Atrás"

/** The storage button once the permission is granted (spec 15 section 4.1, ADR-245). */
internal const val ACTION_MANAGE_STORAGE = "Administrar"

/** The copy of the screen (UI-SPEC "Copywriting Contract", spec 15 section 2). */
internal const val SETTINGS_TITLE = "Configuración"
internal const val SECTION_FILE = "Archivo activo"
internal const val SECTION_LEFT_HANDED = "Modo zurdo"
internal const val SECTION_THEME = "Tema"
internal const val SECTION_ACCENT = "Color de acento"
internal const val SECTION_NOTIFICATIONS = "Notificaciones"
internal const val SECTION_SHOW_NOTES = "Mostrar las notas de hoy en Pendientes"
internal const val SECTION_RECENT_DONE = "Terminadas recientes en el home"

/** What a screen reader says for the "-" and "+" of the stepper (ADR-180). */
internal const val DESCRIPTION_STEP_DOWN = "Reducir terminadas recientes"
internal const val DESCRIPTION_STEP_UP = "Aumentar terminadas recientes"
internal const val SECTION_STORAGE = "Permiso de almacenamiento"
internal const val ACTION_PICK_OTHER = "Elegir otro"
internal const val ACTION_REMOVE_RECENT = "Quitar"
internal const val THEME_LIGHT = "Claro"
internal const val THEME_DARK = "Oscuro"
internal const val THEME_AUTOMATIC = "Automático"
internal const val NOTIFICATIONS_BLOCKED_TEXT = "Las notificaciones están desactivadas en el sistema."
internal const val ACTION_GRANT_NOTIFICATIONS = "Conceder"
internal const val STORAGE_GRANTED = "Concedido"
internal const val STORAGE_NOT_GRANTED = "No concedido"
internal const val ACTION_GRANT_STORAGE = "Conceder acceso"

/** The three notifications by their name (UI-SPEC "Copywriting Contract", spec 13 section 3). */
/** The Catppuccin name of an accent as spec 01 section 3 writes it ("Rosewater", "Mauve"...); what a screen reader says. */
internal fun Accent.displayName(): String = name.lowercase().replaceFirstChar { it.uppercase() }

internal fun NotificationKind.displayName(): String = when (this) {
    NotificationKind.RITUAL -> "Ritual de migración"
    NotificationKind.AFTERNOON -> "Revisión de la tarde"
    NotificationKind.NIGHT -> "Revisión de la noche"
}

/** Every control of the screen is at least 48 dp (spec 01 section 6). */
private val Target = 48.dp

/** The cards are one column of at most 600 dp, in the middle of a wide window (spec 15 section 4.1). */
private val ColumnMaxWidth = 600.dp

/** How far the cards are from the edges of the screen: close to them, as in the mockup. */
private val ScreenMargin = Spacing.sm

/** An accent swatch inside its 48 dp target, the ring of the chosen one around it and the width of that ring. */
private val SwatchRadius = 16.dp
private val RingRadius = 21.dp
private val RingWidth = 2.dp

/** At most this many accents in a row (spec 15 section 4.1); fewer when the card is narrower. */
private const val MAX_SWATCHES_IN_A_ROW = 8

/** The edge of the chosen recent (spec 15 section 4.1: about 2 dp), and how much of the accent its tint has. */
private val HighlightWidth = 2.dp
private const val HIGHLIGHT_TINT_ALPHA = 0.10f
private const val HIGHLIGHT_GLOW_ALPHA = 0.70f

/** How faint a recent that is not available is drawn. */
private const val UNAVAILABLE_ALPHA = 0.5f

/** The visible size of the small remove button of a recent, in its 48 dp target. */
private val RemoveVisualSize = 28.dp

/** The icon of a card or of a row. */
private val RowIconSize = 22.dp

private val TimeFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/** The title of a card and the label "Tema": the body size, heavier (the mockup's headers). */
@Composable
private fun cardTitleStyle(): TextStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)

/** What the screen asks of its host. Every default does nothing, so a test can set only what it observes. */
class SettingsCallbacks(
    val onTheme: (ThemeMode) -> Unit = {},
    val onAccent: (Accent) -> Unit = {},
    val onLeftHanded: (Boolean) -> Unit = {},
    val onShowNotes: (Boolean) -> Unit = {},
    val onNotificationEnabled: (NotificationKind, Boolean) -> Unit = { _, _ -> },
    val onNotificationTime: (NotificationKind, LocalTime) -> Unit = { _, _ -> },
    val onStepRecent: (Int) -> Unit = {},
    val onRecent: (String) -> Unit = {},
    val onRemoveRecent: (String) -> Unit = {},
    val onChooseFile: () -> Unit = {},
    val onGrantStorage: () -> Unit = {},
    val onGrantNotifications: () -> Unit = {},
    /** The answer of the system to the POST_NOTIFICATIONS request, whatever it is: the host reads the state again. */
    val onNotificationPermissionResult: () -> Unit = {},
    val onClearMessage: () -> Unit = {},
    /**
     * Whether the time sheet is open over the screen, told each time it changes and false when the screen leaves: the left
     * panel is inert under it as under every other sheet over the content pane (ADR-204, review WR-03).
     */
    val onTimeSheetOpen: (Boolean) -> Unit = {},
)

/**
 * The settings screen (spec 15, SET-01, SET-02), in glass cards (section 4.1, ADR-245): a back arrow and the title over six
 * glass cards on a subtle gradient, in the order of the mockup (the file, the preferences of use, the accent, the
 * notifications, the lists and the storage permission), one column of at most 600 dp in the middle of a wide window, that
 * scrolls under the title. Every control reports its change at once through [callbacks]; nothing is applied by a confirm
 * button except the time of a notification (ADR-153). The arrow does what the back of the system does, which the root
 * handles. A new accent reaches the screen with a soft change of colour (`motion.fade`). [message] is the short message
 * of a refused pick, shown as a notice that clears itself. [overlays] draws over everything (the notices of the root). The
 * time sheet that is open stays open over a fold, which keeps the [session]; one that was open in another is closed.
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    activePath: String?,
    recentFiles: List<RecentFile>,
    message: String?,
    storageGranted: Boolean,
    notificationsBlocked: Boolean,
    callbacks: SettingsCallbacks,
    modifier: Modifier = Modifier,
    session: Long = 0,
    overlays: @Composable BoxScope.() -> Unit = {},
) {
    val theme = LocalDotmarkColors.current
    val reduce = LocalReduceMotion.current
    val accent by animateColorAsState(
        targetValue = theme.accent,
        animationSpec = tween(if (reduce) MotionTokens.FADE_REDUCED_MS else MotionTokens.FADE_MS),
        label = "accent",
    )
    val colors = remember(theme, accent) { if (accent == theme.accent) theme else theme.copy(accent = accent) }
    val context = LocalContext.current
    val requestNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        callbacks.onNotificationPermissionResult()
    }
    // The sheet keeps its last time while it plays its exit; each opening gets a fresh picker state. Their count outlives a
    // fold, as what is chosen in a picker does, so no opening finds what was chosen in another one.
    var editing by rememberSaveable(saver = editingSaver(session)) { mutableStateOf<NotificationKind?>(null) }
    var lastEditing by remember { mutableStateOf<NotificationKind?>(null) }
    var openings by rememberSaveable { mutableIntStateOf(0) }
    val kindOnSheet = editing
    if (kindOnSheet != null) lastEditing = kindOnSheet
    val timeSheetOpen = kindOnSheet != null
    DisposableEffect(timeSheetOpen) {
        callbacks.onTimeSheetOpen(timeSheetOpen)
        onDispose { callbacks.onTimeSheetOpen(false) }
    }

    CompositionLocalProvider(LocalDotmarkColors provides colors) {
        GlassScreen(
            modifier = modifier.fillMaxSize().testTag(SETTINGS_SCREEN_TAG),
            // The gradient is what the glass of the cards blurs; nothing else is behind them.
            list = { source -> Box(source.glassGradientBackground()) },
            overlays = {
                Box(Modifier.fillMaxSize()) {
                    Column(Modifier.fillMaxSize().statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
                        TopBar(Modifier.widthIn(max = ColumnMaxWidth + ScreenMargin * 2).fillMaxWidth())
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                // The navigation bar is out of the scroll, so what is scrolled to is never under it.
                                .navigationBarsPadding()
                                .verticalScroll(rememberScrollState())
                                .padding(top = Spacing.xs, bottom = Spacing.xl),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            // The cards come close to the edges of the screen, as in the mockup.
                            Column(
                                modifier = Modifier
                                    .widthIn(max = ColumnMaxWidth + ScreenMargin * 2)
                                    .fillMaxWidth()
                                    .padding(horizontal = ScreenMargin),
                                verticalArrangement = Arrangement.spacedBy(GlassCardGap),
                            ) {
                                FileCard(activePath, recentFiles, callbacks)
                                PreferencesCard(settings, callbacks)
                                AccentCard(settings.accent, callbacks.onAccent)
                                NotificationsCard(
                                    settings = settings,
                                    blocked = notificationsBlocked,
                                    onEnabled = { kind, enabled ->
                                        // Asked when the user turns one on, never before (T-04-31); the switch is stored either way.
                                        if (enabled &&
                                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                                            PackageManager.PERMISSION_GRANTED
                                        ) {
                                            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                        callbacks.onNotificationEnabled(kind, enabled)
                                    },
                                    onEditTime = { kind ->
                                        openings++
                                        editing = kind
                                    },
                                    onGrant = callbacks.onGrantNotifications,
                                )
                                ListsCard(settings, callbacks)
                                StorageCard(storageGranted, callbacks.onGrantStorage)
                            }
                        }
                    }
                    if (message != null) {
                        key(message) {
                            GlassNotice(
                                text = message,
                                actionLabel = null,
                                onAction = {},
                                onTimeout = callbacks.onClearMessage,
                                timeoutMillis = rememberNoticeTimeoutMillis(),
                                noticeKey = message,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .navigationBarsPadding()
                                    .padding(Spacing.lg),
                            )
                        }
                    }
                    overlays()
                    lastEditing?.let { kind ->
                        key(kind) {
                            TimePickerSheet(
                                initial = settings.notification(kind).time,
                                onConfirm = { time ->
                                    // A second tap may come before the sheet knows that it closes.
                                    if (editing != null) {
                                        callbacks.onNotificationTime(kind, time)
                                        editing = null
                                    }
                                },
                                onDismiss = { editing = null },
                                visible = kindOnSheet != null,
                                kind = kind,
                                id = openings,
                                onReopen = { editing = kind },
                            )
                        }
                    }
                }
            },
        )
    }
}

/** Saves the time sheet that is open for the [session] it is open in: in another one none is. */
private fun editingSaver(session: Long) = listSaver<MutableState<NotificationKind?>, Any?>(
    save = { listOf(session, it.value) },
    restore = { (savedIn, kind) -> if (savedIn == session) mutableStateOf(kind as NotificationKind?) else null },
)

/**
 * The back arrow, read "Atrás", and the big title (spec 15 section 4.1). The arrow sends a back to the activity, so it does
 * exactly what the back of the system does: the settings close into their circle or their gear with the same morph
 * ([18-morph-transitions] section 3.4 row 3). Tapped while they close, it opens them again, as their other closing
 * controls do ([morphClose]).
 */
@Composable
private fun TopBar(modifier: Modifier) {
    val colors = LocalDotmarkColors.current
    val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    Row(
        modifier = modifier.heightIn(min = 64.dp).padding(start = Spacing.xs, end = Spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Box(
            modifier = Modifier
                .size(Target)
                .morphClose()
                .clip(CircleShape)
                .semantics { contentDescription = DESCRIPTION_BACK }
                .clickable(role = Role.Button) { dispatcher?.onBackPressed() },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(24.dp)) { drawBackArrowIcon(colors.textPrimary, IconStroke.toPx()) }
        }
        Text(
            text = SETTINGS_TITLE,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
    }
}

/** A glass card of the screen, tagged as [card]. */
@Composable
private fun SettingsGlassCard(card: SettingsCard, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    GlassCard(Modifier.testTag(SETTINGS_CARD_TAG_PREFIX + card.name), content = content)
}

/** The header of a card: its [icon] and its [title] (spec 15 section 4.1). */
@Composable
private fun CardHeader(icon: PanelIcon, title: String) {
    val colors = LocalDotmarkColors.current
    Row(
        modifier = Modifier.heightIn(min = 32.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        RowIcon(icon)
        Text(text = title, style = cardTitleStyle(), color = colors.textPrimary, modifier = Modifier.semantics { heading() })
    }
}

@Composable
private fun RowIcon(icon: PanelIcon) {
    val colors = LocalDotmarkColors.current
    Canvas(Modifier.size(RowIconSize)) { icon(colors.textSecondary, IconStroke.toPx() * 0.8f) }
}

/** A neutral 48 dp button with an outline in `overlay`: the "Quitar" of the recents of the left panel ([RecentFileRow]). */
@Composable
internal fun SettingsButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    description: String? = null,
) {
    val colors = LocalDotmarkColors.current
    val shape = RoundedCornerShape(Radii.surface)
    Box(
        modifier = modifier
            // What a screen reader says when the label alone does not say what the button belongs to.
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)
            .heightIn(min = Target)
            .widthIn(min = Target)
            .clip(shape)
            .border(1.dp, colors.overlay, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) colors.textPrimary else colors.textDim,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Card 1, "Archivo activo" (spec 15 sections 3 and 4.1, spec 04 section 3.2): the full path, dimmed and on one line with an
 * ellipsis in the middle, the recents, each in its own pill, and "Elegir otro", which opens the picker of the system.
 */
@Composable
private fun FileCard(activePath: String?, recentFiles: List<RecentFile>, callbacks: SettingsCallbacks) {
    val colors = LocalDotmarkColors.current
    SettingsGlassCard(SettingsCard.FILE) {
        CardHeader({ c, w -> drawFolderIcon(c, w) }, SECTION_FILE)
        if (activePath != null) {
            Text(
                text = activePath,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.MiddleEllipsis,
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.xs).testTag(SETTINGS_PATH_TAG),
            )
        }
        // C-02, ADR-209: the recents show their file name (and a folder where names repeat); the active path line above
        // keeps the full path (Q8). The labels are computed over the listed recents only (R6).
        val listed = recentFiles.take(MAX_LISTED_RECENTS)
        val labels = remember(listed) { recentLabels(listed.map { it.path }) }
        if (listed.isNotEmpty()) {
            Spacer(Modifier.height(Spacing.sm))
            RecentList(listed, labels, activePath, callbacks)
        }
        GlassPillButton(
            label = ACTION_PICK_OTHER,
            onClick = callbacks.onChooseFile,
            icon = { c, w -> drawFolderIcon(c, w) },
            modifier = Modifier.padding(top = Spacing.sm),
        )
    }
}

/**
 * The recents, each a pill of 48 dp; the active one is highlighted: an edge of the accent with a soft glow and a light
 * tint, drawn over the list, which slides from one row to another with `spring.snappy` when the active file changes, as the
 * pill of the sections does (with reduce motion it fades out and in where it goes). Every row is as high, so the highlight
 * is where its row is.
 */
@Composable
private fun RecentList(listed: List<RecentFile>, labels: List<String>, activePath: String?, callbacks: SettingsCallbacks) {
    val colors = LocalDotmarkColors.current
    val reduce = LocalReduceMotion.current
    val travel = motionSpring<Float>(Springs.snappy)
    val active = listed.indexOfFirst { it.available && it.path == activePath }.takeIf { it >= 0 }
    val position = remember { Animatable((active ?: 0).toFloat()) }
    val seen = remember { Animatable(if (active == null) 0f else 1f) }
    LaunchedEffect(active, reduce) {
        if (active == null) {
            seen.animateTo(0f, tween(MotionTokens.FADE_MS))
            return@LaunchedEffect
        }
        val target = active.toFloat()
        when {
            seen.value == 0f -> {
                position.snapTo(target)
                seen.animateTo(1f, tween(MotionTokens.FADE_MS))
            }
            position.value == target && position.targetValue == target -> Unit
            reduce -> {
                seen.animateTo(0f, tween(MotionTokens.FADE_REDUCED_MS / 2))
                position.snapTo(target)
                seen.animateTo(1f, tween(MotionTokens.FADE_REDUCED_MS / 2))
            }
            else -> position.animateTo(target, travel)
        }
    }
    val highlighted = active?.let { listed[it].path }
    Column(
        Modifier
            .fillMaxWidth()
            .testTag(SETTINGS_RECENTS_TAG)
            .semantics { recentHighlight = highlighted }
            .drawWithContent {
                drawContent()
                val alpha = seen.value
                if (alpha <= 0f) return@drawWithContent
                val row = Target.toPx()
                val height = PillVisualHeight.toPx()
                val at = Offset(0f, row * position.value + (row - height) / 2f)
                val box = Size(size.width, height)
                val radius = Radii.row.toPx()
                val width = HighlightWidth.toPx()
                drawGlowRoundRect(at, box, radius, colors.accent.copy(alpha = HIGHLIGHT_GLOW_ALPHA * alpha), width * 1.5f)
                drawRoundRect(colors.accent.copy(alpha = HIGHLIGHT_TINT_ALPHA * alpha), at, box, CornerRadius(radius))
                drawRoundRect(
                    colors.accent.copy(alpha = alpha),
                    Offset(at.x + width / 2f, at.y + width / 2f),
                    Size(box.width - width, box.height - width),
                    CornerRadius(radius - width / 2f),
                    style = Stroke(width),
                )
            },
    ) {
        listed.forEachIndexed { index, recent ->
            RecentPill(
                recent = recent,
                label = labels[index],
                selected = index == active,
                onOpen = { callbacks.onRecent(recent.path) },
                onRemove = { callbacks.onRemoveRecent(recent.path) },
            )
        }
    }
}

/**
 * One recent (spec 15 section 4.1, ADR-209): a pill one level darker than the card with a radio button and its [label] on
 * one line, which opens it; TalkBack reads its full path. The active one is [selected] (its tap does nothing new, ADR-176
 * point 74). One that is not available is dimmed, with no radio button, cannot be chosen and has a small remove button at
 * its right, read "Quitar" and its path, which only forgets it (the file on disk is not touched).
 */
@Composable
private fun RecentPill(recent: RecentFile, label: String, selected: Boolean, onOpen: () -> Unit, onRemove: () -> Unit) {
    val colors = LocalDotmarkColors.current
    val faint = if (recent.available) 1f else UNAVAILABLE_ALPHA
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(Target)
            .testTag(SETTINGS_RECENT_TAG_PREFIX + recent.path)
            .then(
                if (recent.available) Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onOpen) else Modifier,
            )
            .drawBehind {
                val height = PillVisualHeight.toPx()
                val at = Offset(0f, (size.height - height) / 2f)
                val fill = innerFill(colors)
                drawFilledPill(
                    at,
                    Size(size.width, height),
                    fill.copy(alpha = fill.alpha * faint),
                    innerEdge(colors).copy(alpha = innerEdge(colors).alpha * faint),
                    Radii.row.toPx(),
                )
            }
            .padding(start = Spacing.md, end = if (recent.available) Spacing.md else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        if (recent.available) RadioMark(selected)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (recent.available) colors.textPrimary else colors.textDim,
            maxLines = 1,
            overflow = TextOverflow.MiddleEllipsis,
            modifier = Modifier.weight(1f).semantics { contentDescription = recent.path },
        )
        if (!recent.available) RemoveButton(recent.path, onRemove)
    }
}

/** The radio button of a recent: an empty ring, or full of the accent with a check when chosen; it fades between the two. */
@Composable
private fun RadioMark(selected: Boolean) {
    val colors = LocalDotmarkColors.current
    val on by animateFloatAsState(if (selected) 1f else 0f, tween(MotionTokens.FADE_MS), label = "radio")
    Canvas(Modifier.size(20.dp)) {
        if (on < 1f) {
            drawCircle(colors.textSecondary.copy(alpha = 0.8f * (1f - on)), size.minDimension / 2f - 0.75.dp.toPx(), style = Stroke(1.5.dp.toPx()))
        }
        if (on > 0f) {
            val ink = inkOn(colors.accent)
            drawCheckedCircleIcon(colors.accent.copy(alpha = on), ink.copy(alpha = on), 2.dp.toPx())
        }
    }
}

/** The small remove button of a recent that is not available, read "Quitar" and its [path] (ADR-209). */
@Composable
private fun RemoveButton(path: String, onRemove: () -> Unit) {
    val colors = LocalDotmarkColors.current
    Box(
        modifier = Modifier
            .size(Target)
            .testTag(SETTINGS_REMOVE_TAG_PREFIX + path)
            .semantics { contentDescription = "$ACTION_REMOVE_RECENT $path" }
            .clickable(role = Role.Button, onClick = onRemove),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(RemoveVisualSize)
                .drawBehind {
                    drawCircle(lineInk(colors).copy(alpha = 0.08f))
                    drawCircle(innerEdge(colors), style = Stroke(1.dp.toPx()))
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(16.dp)) { drawCrossIcon(colors.textSecondary, 1.75.dp.toPx()) }
        }
    }
}

/** A label with a glass switch as one 48 dp toggle; the switch is of the accent while on. */
@Composable
private fun SwitchRow(icon: PanelIcon?, label: String, checked: Boolean, onChange: (Boolean) -> Unit, tag: String, style: TextStyle) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Target)
            .testTag(tag)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        if (icon != null) RowIcon(icon)
        Text(text = label, style = style, color = LocalDotmarkColors.current.textPrimary, modifier = Modifier.weight(1f))
        GlassSwitch(checked)
    }
}

/**
 * Card 2, the preferences of use (spec 15 section 4.1): "Modo zurdo" with its hand and its switch, a fine divider and
 * "Tema" with its segmented selector of glass, whose pill is that of the sections (`LiquidPill`).
 */
@Composable
private fun PreferencesCard(settings: AppSettings, callbacks: SettingsCallbacks) {
    val modes = listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.AUTOMATIC)
    val chosen = modes.indexOf(settings.themeMode)
    SettingsGlassCard(SettingsCard.PREFERENCES) {
        SwitchRow(
            icon = { c, w -> drawHandIcon(c, w) },
            label = SECTION_LEFT_HANDED,
            checked = settings.leftHanded,
            onChange = callbacks.onLeftHanded,
            tag = SETTINGS_LEFT_HANDED_TAG,
            style = cardTitleStyle(),
        )
        GlassDivider()
        Text(
            text = SECTION_THEME,
            style = cardTitleStyle(),
            color = LocalDotmarkColors.current.textPrimary,
            modifier = Modifier.padding(top = Spacing.sm, bottom = Spacing.xs),
        )
        GlassSegmented(
            options = listOf(THEME_LIGHT, THEME_DARK, THEME_AUTOMATIC),
            selected = chosen,
            onSelect = { callbacks.onTheme(modes[it]) },
            modifier = Modifier.testTag(SETTINGS_THEME_TAG).semantics { pillSlot = chosen },
            segmentModifier = { Modifier.testTag(SETTINGS_THEME_TAG_PREFIX + modes[it].name) },
        )
    }
}

/**
 * Card 3, "Color de acento" (spec 15 section 4.1): the 14 accents of spec 01 section 4.1, in rows of up to 8 that fit the
 * width, each a 48 dp target read by its Catppuccin name (ADR-180). The chosen one has an outer ring with a glow of its colour
 * and a small glass reflection, which fade in and out as the choice changes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccentCard(current: Accent, onChange: (Accent) -> Unit) {
    SettingsGlassCard(SettingsCard.ACCENT) {
        CardHeader({ c, w -> drawPaletteIcon(c, w) }, SECTION_ACCENT)
        Spacer(Modifier.height(Spacing.xs))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val fit = ((maxWidth.value + 0.5f) / Target.value).toInt()
            val inRow = fit.coerceIn(1, MAX_SWATCHES_IN_A_ROW)
            // Whole pixels, rounded down, so the rounding of each gap never pushes the last swatch to the next row.
            val density = LocalDensity.current
            val gap = if (inRow > 1) {
                with(density) { (((maxWidth - Target * inRow) / (inRow - 1)).toPx().toInt()).toDp() }
            } else {
                0.dp
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                maxItemsInEachRow = inRow,
            ) {
                Accent.entries.forEach { accent -> Swatch(accent, accent == current) { onChange(accent) } }
            }
        }
    }
}

@Composable
private fun Swatch(accent: Accent, selected: Boolean, onClick: () -> Unit) {
    val chosen by animateFloatAsState(if (selected) 1f else 0f, tween(MotionTokens.FADE_MS), label = "swatch")
    val fill = accent.color()
    Box(
        modifier = Modifier
            .size(Target)
            .testTag(SETTINGS_ACCENT_TAG_PREFIX + accent.name)
            .semantics { contentDescription = accent.displayName() }
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .drawBehind {
                val radius = SwatchRadius.toPx()
                val ring = RingRadius.toPx()
                if (chosen > 0f) {
                    drawGlow(fill.copy(alpha = 0.8f * chosen), 6.dp.toPx()) { canvas, paint ->
                        paint.style = android.graphics.Paint.Style.STROKE
                        paint.strokeWidth = RingWidth.toPx() * 1.5f
                        canvas.drawCircle(center.x, center.y, ring, paint)
                    }
                }
                drawCircle(fill, radius)
                if (chosen > 0f) {
                    drawCircle(fill.copy(alpha = chosen), ring, style = Stroke(RingWidth.toPx()))
                    // The small glass reflection, at the top left of the swatch.
                    drawCircle(
                        Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.65f * chosen), Color.Transparent),
                            center = Offset(center.x - radius * 0.35f, center.y - radius * 0.4f),
                            radius = radius * 0.55f,
                        ),
                        radius * 0.55f,
                        Offset(center.x - radius * 0.35f, center.y - radius * 0.4f),
                    )
                }
            },
    )
}

/**
 * Card 4, "Notificaciones" (spec 15 section 4.1, spec 13): a row for each, with a dot, its name, a pill with its time,
 * dimmed while it is off, from which the time picker grows ([TimePickerSheet]), and a switch. While the notifications are
 * off in the system, the amber notice with "Conceder".
 */
@Composable
private fun NotificationsCard(
    settings: AppSettings,
    blocked: Boolean,
    onEnabled: (NotificationKind, Boolean) -> Unit,
    onEditTime: (NotificationKind) -> Unit,
    onGrant: () -> Unit,
) {
    val colors = LocalDotmarkColors.current
    SettingsGlassCard(SettingsCard.NOTIFICATIONS) {
        CardHeader({ c, w -> drawBellIcon(c, w) }, SECTION_NOTIFICATIONS)
        NotificationKind.entries.forEach { kind ->
            val setting = settings.notification(kind)
            val time = setting.time.format(TimeFormat)
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Box(Modifier.padding(start = Spacing.xs).size(5.dp).drawBehind { drawCircle(colors.textSecondary) })
                Text(
                    text = kind.displayName(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f).padding(start = Spacing.xs),
                )
                ValuePill(
                    text = time,
                    onClick = { onEditTime(kind) },
                    dimmed = !setting.enabled,
                    description = "${kind.displayName()} $time",
                    modifier = Modifier
                        .morphSource(MorphKey.Time(kind), radius = Target / 2)
                        .testTag(SETTINGS_NOTIFICATION_TIME_TAG_PREFIX + kind.name)
                        .semantics { dimmed = !setting.enabled },
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = Target)
                        .testTag(SETTINGS_NOTIFICATION_SWITCH_TAG_PREFIX + kind.name)
                        .semantics { contentDescription = kind.displayName() }
                        .toggleable(value = setting.enabled, role = Role.Switch, onValueChange = { onEnabled(kind, it) }),
                    contentAlignment = Alignment.Center,
                ) {
                    GlassSwitch(setting.enabled)
                }
            }
        }
        if (blocked) {
            AmberNotice(
                text = NOTIFICATIONS_BLOCKED_TEXT,
                actionLabel = ACTION_GRANT_NOTIFICATIONS,
                onAction = onGrant,
                modifier = Modifier.padding(top = Spacing.sm),
            )
        }
    }
}

/**
 * Card 5, the lists (spec 15 section 4.1): "Mostrar las notas de hoy en Pendientes" with its icon and switch, a fine divider and
 * "Terminadas recientes en el home" with the glass stepper from 0 to 20; each end disables its own button.
 */
@Composable
private fun ListsCard(settings: AppSettings, callbacks: SettingsCallbacks) {
    val colors = LocalDotmarkColors.current
    SettingsGlassCard(SettingsCard.LISTS) {
        SwitchRow(
            icon = { c, w -> drawNotesIcon(c, w) },
            label = SECTION_SHOW_NOTES,
            checked = settings.showNotes,
            onChange = callbacks.onShowNotes,
            tag = SETTINGS_SHOW_NOTES_TAG,
            style = MaterialTheme.typography.bodyLarge,
        )
        GlassDivider()
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(
                text = SECTION_RECENT_DONE,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            GlassStepper(
                value = settings.recentDoneCount,
                range = RECENT_DONE_RANGE,
                onStep = callbacks.onStepRecent,
                downDescription = DESCRIPTION_STEP_DOWN,
                upDescription = DESCRIPTION_STEP_UP,
                downModifier = Modifier.testTag(SETTINGS_STEP_DOWN_TAG),
                upModifier = Modifier.testTag(SETTINGS_STEP_UP_TAG),
                valueModifier = Modifier.testTag(SETTINGS_STEP_VALUE_TAG),
            )
        }
    }
}

/**
 * Card 6, "Permiso de almacenamiento" (spec 15 section 4.1, ADR-245): the state chip, re-read by the host on every resume,
 * and "Conceder acceso" while it is not granted or "Administrar" once it is; both open the same screen of the system.
 */
@Composable
private fun StorageCard(granted: Boolean, onOpen: () -> Unit) {
    SettingsGlassCard(SettingsCard.STORAGE) {
        CardHeader({ c, w -> drawDriveIcon(c, w) }, SECTION_STORAGE)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            StatusChip(text = if (granted) STORAGE_GRANTED else STORAGE_NOT_GRANTED, positive = granted)
            Spacer(Modifier.weight(1f))
            GlassPillButton(label = if (granted) ACTION_MANAGE_STORAGE else ACTION_GRANT_STORAGE, onClick = onOpen)
        }
    }
}
