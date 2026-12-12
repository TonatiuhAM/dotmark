package dev.tonatiuham.dotmark.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
import dev.tonatiuham.dotmark.ui.components.GlassNotice
import dev.tonatiuham.dotmark.ui.components.rememberNoticeTimeoutMillis
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.GlassScreen
import dev.tonatiuham.dotmark.ui.glass.GlassSurface
import dev.tonatiuham.dotmark.ui.morph.MorphKey
import dev.tonatiuham.dotmark.ui.morph.morphSource
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing
import dev.tonatiuham.dotmark.ui.theme.color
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
internal const val SECTION_SHOW_NOTES = "Mostrar notas en las listas"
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

/** Visual size of an accent swatch inside its 48 dp target, and the gap its selection ring leaves around it. */
private val SwatchSize = 36.dp
private val RingWidth = 2.dp

private val TimeFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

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
 * The settings screen (spec 15, SET-01, SET-02): a glass full screen (`glass.blur.sheet`) that scrolls as a whole, with
 * the eight sections of spec 15 section 2 in that order. Every control reports its change at once through [callbacks];
 * nothing is applied by a confirm button except the time of a notification (ADR-153). The path of the active file is
 * ellipsized in the middle on one line, the recents are at most five, and each control is at least 48 dp. [message] is
 * the short message of a refused pick, shown as a notice that clears itself. System back is handled by the root, so
 * there is no control for it here. [overlays] draws over everything (the notices of the root). The time sheet that is
 * open stays open over a fold, which keeps the [session]; one that was open in another is closed.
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
    val colors = LocalDotmarkColors.current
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

    GlassScreen(
        modifier = modifier.fillMaxSize().background(colors.background).testTag(SETTINGS_SCREEN_TAG),
        // Nothing scrolls behind the glass of the settings: the background is the glass source.
        list = { source -> Box(source) },
        overlays = {
            Box(Modifier.fillMaxSize()) {
                GlassSurface(level = GlassLevel.SHEET, shape = RectangleShape, modifier = Modifier.fillMaxSize()) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = Spacing.lg),
                    ) {
                        Text(
                            text = SETTINGS_TITLE,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(vertical = Spacing.md).semantics { heading() },
                        )
                        FileSection(activePath, recentFiles, callbacks)
                        SectionDivider()
                        SwitchRow(SECTION_LEFT_HANDED, settings.leftHanded, callbacks.onLeftHanded, SETTINGS_LEFT_HANDED_TAG)
                        SectionDivider()
                        ThemeSection(settings.themeMode, callbacks.onTheme)
                        SectionDivider()
                        AccentSection(settings.accent, callbacks.onAccent)
                        SectionDivider()
                        NotificationsSection(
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
                        SectionDivider()
                        SwitchRow(SECTION_SHOW_NOTES, settings.showNotes, callbacks.onShowNotes, SETTINGS_SHOW_NOTES_TAG)
                        SectionDivider()
                        RecentDoneSection(settings.recentDoneCount, callbacks.onStepRecent)
                        SectionDivider()
                        StorageSection(storageGranted, callbacks.onGrantStorage)
                        Box(Modifier.padding(bottom = Spacing.xl))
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

/** Saves the time sheet that is open for the [session] it is open in: in another one none is. */
private fun editingSaver(session: Long) = listSaver<MutableState<NotificationKind?>, Any?>(
    save = { listOf(session, it.value) },
    restore = { (savedIn, kind) -> if (savedIn == session) mutableStateOf(kind as NotificationKind?) else null },
)

@Composable
private fun SectionDivider() {
    HorizontalDivider(color = LocalDotmarkColors.current.overlay)
}

/** The caption of a section with several controls (`type.label`, UI-SPEC "Typography"). */
@Composable
private fun Caption(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = LocalDotmarkColors.current.textSecondary,
        modifier = modifier.padding(top = Spacing.md, bottom = Spacing.xs),
    )
}

/** A neutral 48 dp button for the settings: an outline in `overlay`, never the accent (UI-SPEC accent list is closed). */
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

/** "Archivo activo": the path, the recents and "Elegir otro" (spec 15 section 3, spec 04 section 3.2). */
@Composable
private fun FileSection(activePath: String?, recentFiles: List<RecentFile>, callbacks: SettingsCallbacks) {
    val colors = LocalDotmarkColors.current
    Column(Modifier.fillMaxWidth()) {
        Caption(SECTION_FILE)
        if (activePath != null) {
            Text(
                text = activePath,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.MiddleEllipsis,
                modifier = Modifier.fillMaxWidth().testTag(SETTINGS_PATH_TAG),
            )
        }
        // C-02, ADR-209: the recents show their file name (and a folder where names repeat); the active path line above
        // keeps the full path (Q8). The labels are computed over the listed recents only (R6).
        val listed = recentFiles.take(MAX_LISTED_RECENTS)
        val labels = remember(listed) { recentLabels(listed.map { it.path }) }
        listed.forEachIndexed { index, recent ->
            RecentFileRow(
                recent = recent,
                label = labels[index],
                onOpen = { callbacks.onRecent(recent.path) },
                onRemove = { callbacks.onRemoveRecent(recent.path) },
                rowTag = SETTINGS_RECENT_TAG_PREFIX + recent.path,
                removeTag = SETTINGS_REMOVE_TAG_PREFIX + recent.path,
                selected = false,
            )
        }
        SettingsButton(
            label = ACTION_PICK_OTHER,
            onClick = callbacks.onChooseFile,
            modifier = Modifier.padding(top = Spacing.sm, bottom = Spacing.md),
        )
    }
}

/** A label with a switch as one 48 dp toggle; the switch is accent while on (UI-SPEC accent list, item 3). */
@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit, tag: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Target)
            .padding(vertical = Spacing.xs)
            .testTag(tag)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = LocalDotmarkColors.current.textPrimary,
            modifier = Modifier.weight(1f).padding(end = Spacing.md),
        )
        SettingsSwitch(checked)
    }
}

/** The switch itself; the toggle around it carries the click, so it is drawn with no handler of its own. */
@Composable
private fun SettingsSwitch(checked: Boolean) {
    val colors = LocalDotmarkColors.current
    Switch(
        checked = checked,
        onCheckedChange = null,
        colors = SwitchDefaults.colors(
            checkedThumbColor = colors.onAccent,
            checkedTrackColor = colors.accent,
            uncheckedThumbColor = colors.textPrimary,
            uncheckedTrackColor = colors.surface,
            uncheckedBorderColor = colors.overlay,
        ),
    )
}

/** "Tema": three segments, the chosen one in the accent (UI-SPEC accent list, item 2). */
@Composable
private fun ThemeSection(current: ThemeMode, onChange: (ThemeMode) -> Unit) {
    val colors = LocalDotmarkColors.current
    val segmentColors = SegmentedButtonDefaults.colors(
        activeContainerColor = colors.accent,
        activeContentColor = colors.onAccent,
        activeBorderColor = colors.overlay,
        inactiveContainerColor = Color.Transparent,
        inactiveContentColor = colors.textSecondary,
        inactiveBorderColor = colors.overlay,
    )
    val options = listOf(
        ThemeMode.LIGHT to THEME_LIGHT,
        ThemeMode.DARK to THEME_DARK,
        ThemeMode.AUTOMATIC to THEME_AUTOMATIC,
    )
    Column(Modifier.fillMaxWidth().padding(bottom = Spacing.md)) {
        Caption(SECTION_THEME)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            options.forEachIndexed { at, (mode, label) ->
                SegmentedButton(
                    selected = current == mode,
                    onClick = { onChange(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index = at, count = options.size),
                    modifier = Modifier.heightIn(min = Target).testTag(SETTINGS_THEME_TAG_PREFIX + mode.name),
                    colors = segmentColors,
                    icon = {},
                    label = { Text(text = label, style = MaterialTheme.typography.labelLarge, maxLines = 1) },
                )
            }
        }
    }
}

/** "Color de acento": the 14 accents as 48 dp swatches; the chosen one has a 2 dp ring in the accent. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccentSection(current: Accent, onChange: (Accent) -> Unit) {
    val colors = LocalDotmarkColors.current
    Column(Modifier.fillMaxWidth().padding(bottom = Spacing.md)) {
        Caption(SECTION_ACCENT)
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Accent.entries.forEach { accent ->
                val selected = accent == current
                Box(
                    modifier = Modifier
                        .size(Target)
                        .testTag(SETTINGS_ACCENT_TAG_PREFIX + accent.name)
                        .semantics { contentDescription = accent.displayName() }
                        .selectable(selected = selected, role = Role.RadioButton, onClick = { onChange(accent) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(SwatchSize).background(accent.color(), CircleShape))
                    if (selected) Box(Modifier.size(Target).border(RingWidth, colors.accent, CircleShape))
                }
            }
        }
    }
}

/** "Notificaciones": a switch and a time for each of the three, and the system block line when it applies. */
@Composable
private fun NotificationsSection(
    settings: AppSettings,
    blocked: Boolean,
    onEnabled: (NotificationKind, Boolean) -> Unit,
    onEditTime: (NotificationKind) -> Unit,
    onGrant: () -> Unit,
) {
    val colors = LocalDotmarkColors.current
    Column(Modifier.fillMaxWidth().padding(bottom = Spacing.md)) {
        Caption(SECTION_NOTIFICATIONS)
        NotificationKind.entries.forEach { kind ->
            val setting = settings.notification(kind)
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = Target),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = kind.displayName(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                SettingsButton(
                    label = setting.time.format(TimeFormat),
                    onClick = { onEditTime(kind) },
                    description = "${kind.displayName()} ${setting.time.format(TimeFormat)}",
                    modifier = Modifier
                        .morphSource(MorphKey.Time(kind), radius = Radii.surface)
                        .testTag(SETTINGS_NOTIFICATION_TIME_TAG_PREFIX + kind.name),
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = Target)
                        .testTag(SETTINGS_NOTIFICATION_SWITCH_TAG_PREFIX + kind.name)
                        .semantics { contentDescription = kind.displayName() }
                        .toggleable(
                            value = setting.enabled,
                            role = Role.Switch,
                            onValueChange = { onEnabled(kind, it) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    SettingsSwitch(setting.enabled)
                }
            }
        }
        if (blocked) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = NOTIFICATIONS_BLOCKED_TEXT,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textSecondary,
                    modifier = Modifier.weight(1f),
                )
                SettingsButton(label = ACTION_GRANT_NOTIFICATIONS, onClick = onGrant)
            }
        }
    }
}

/** "Terminadas recientes en el home": "-" N "+" over 0 to 20; each end disables its own button (spec 15 section 2). */
@Composable
private fun RecentDoneSection(count: Int, onStep: (Int) -> Unit) {
    val colors = LocalDotmarkColors.current
    Column(Modifier.fillMaxWidth().padding(bottom = Spacing.md)) {
        Caption(SECTION_RECENT_DONE)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            SettingsButton(
                label = "-",
                description = DESCRIPTION_STEP_DOWN,
                onClick = { onStep(-1) },
                enabled = count > RECENT_DONE_RANGE.first,
                modifier = Modifier.testTag(SETTINGS_STEP_DOWN_TAG),
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = Target).testTag(SETTINGS_STEP_VALUE_TAG),
            )
            SettingsButton(
                label = "+",
                description = DESCRIPTION_STEP_UP,
                onClick = { onStep(+1) },
                enabled = count < RECENT_DONE_RANGE.last,
                modifier = Modifier.testTag(SETTINGS_STEP_UP_TAG),
            )
        }
    }
}

/** "Permiso de almacenamiento": the state, re-read by the host on every resume, and the way to the system screen. */
@Composable
private fun StorageSection(granted: Boolean, onGrant: () -> Unit) {
    val colors = LocalDotmarkColors.current
    Column(Modifier.fillMaxWidth().padding(bottom = Spacing.md)) {
        Caption(SECTION_STORAGE)
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = Target),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(
                text = if (granted) STORAGE_GRANTED else STORAGE_NOT_GRANTED,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            SettingsButton(label = ACTION_GRANT_STORAGE, onClick = onGrant)
        }
    }
}
