package dev.tonatiuham.dotmark.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import dev.tonatiuham.dotmark.domain.settings.NotificationKind
import dev.tonatiuham.dotmark.ui.morph.MorphKey
import dev.tonatiuham.dotmark.ui.morph.MorphKind
import dev.tonatiuham.dotmark.ui.morph.MorphSurface
import dev.tonatiuham.dotmark.ui.sheets.ConfirmButton
import dev.tonatiuham.dotmark.ui.theme.DotmarkColors
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing
import java.time.LocalTime

/** The confirm button of the time picker (user answer, ADR-153). */
internal const val SAVE_TIME_LABEL = "Guardar hora"

/** Test tags of the sheet and of its confirm button. */
internal const val TIME_PICKER_SHEET_TAG = "timePickerSheet"
internal const val TIME_PICKER_SAVE_TAG = "timePickerSave"

/** The colors the dial of the time picker is drawn with, one per [TimePickerDefaults.colors] slot that [TimePickerSheet] sets. */
internal data class TimePickerRoles(
    val dial: Color,
    val dialUnselectedContent: Color,
    val dialSelectedContent: Color,
    val selector: Color,
    val timeSelectorSelectedContainer: Color,
    val timeSelectorSelectedContent: Color,
    val timeSelectorUnselectedContainer: Color,
    val timeSelectorUnselectedContent: Color,
)

/**
 * The roles the dial of the time picker uses for the current theme: neutral ones only, because the UI-SPEC list of uses of
 * the accent is closed and does not name the dial (user decision on point 78, ADR-176). The chosen hour or minute and the
 * hand use `selection`, the role of every other neutral selected state (ADR-174 point 55), with `textPrimary` on it.
 */
internal fun timePickerRoles(colors: DotmarkColors): TimePickerRoles = TimePickerRoles(
    dial = colors.surface,
    dialUnselectedContent = colors.textPrimary,
    dialSelectedContent = colors.textPrimary,
    selector = colors.selection,
    timeSelectorSelectedContainer = colors.selection,
    timeSelectorSelectedContent = colors.textPrimary,
    timeSelectorUnselectedContainer = colors.surface,
    timeSelectorUnselectedContent = colors.textPrimary,
)

/**
 * The time picker of a notification (spec 15 section 2): the Material 3 [TimePicker] in a 24-hour dial, on the glass panel
 * the time button of [kind] becomes (spec 18 section 3.4 row 12), never a `TimePickerDialog`, which is a separate window and
 * would break the native glass (UI-SPEC "Component Inventory"). The dial uses neutral roles, not the accent. The time
 * applies only on the single accent button "Guardar hora" (ADR-153); closing the sheet any other way (the scrim, back) keeps
 * the stored time. The dial of each opening, the [id], starts from [initial], the stored time. [onReopen] is what a tap that
 * turns its close round does ([MorphSurface]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerSheet(
    initial: LocalTime,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    kind: NotificationKind = NotificationKind.RITUAL,
    id: Any = Unit,
    onReopen: () -> Unit = {},
) {
    val roles = timePickerRoles(LocalDotmarkColors.current)
    val state = key(id) { rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = true) }
    MorphSurface(
        key = MorphKey.Time(kind),
        open = visible,
        kind = MorphKind.Panel,
        title = SAVE_TIME_LABEL,
        onDismiss = onDismiss,
        modifier = modifier.testTag(TIME_PICKER_SHEET_TAG),
        onReopen = onReopen,
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TimePicker(
                state = state,
                colors = TimePickerDefaults.colors(
                    clockDialColor = roles.dial,
                    clockDialUnselectedContentColor = roles.dialUnselectedContent,
                    clockDialSelectedContentColor = roles.dialSelectedContent,
                    selectorColor = roles.selector,
                    timeSelectorSelectedContainerColor = roles.timeSelectorSelectedContainer,
                    timeSelectorSelectedContentColor = roles.timeSelectorSelectedContent,
                    timeSelectorUnselectedContainerColor = roles.timeSelectorUnselectedContainer,
                    timeSelectorUnselectedContentColor = roles.timeSelectorUnselectedContent,
                ),
            )
        }
        ConfirmButton(
            label = SAVE_TIME_LABEL,
            enabled = true,
            onClick = { onConfirm(LocalTime.of(state.hour, state.minute)) },
            modifier = Modifier.padding(top = Spacing.lg),
            buttonModifier = Modifier.testTag(TIME_PICKER_SAVE_TAG),
        )
    }
}
