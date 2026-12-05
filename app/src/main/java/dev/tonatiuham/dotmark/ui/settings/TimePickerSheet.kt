package dev.tonatiuham.dotmark.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import dev.tonatiuham.dotmark.ui.sheets.ConfirmButton
import dev.tonatiuham.dotmark.ui.sheets.GlassSheet
import dev.tonatiuham.dotmark.ui.sheets.SheetOrigin
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing
import java.time.LocalTime

/** The confirm button of the time picker (user answer, ADR-153). */
internal const val SAVE_TIME_LABEL = "Guardar hora"

/** Test tags of the sheet and of its confirm button. */
internal const val TIME_PICKER_SHEET_TAG = "timePickerSheet"
internal const val TIME_PICKER_SAVE_TAG = "timePickerSave"

/**
 * The time picker of a notification (spec 15 section 2): the Material 3 [TimePicker] in a 24-hour dial inside an
 * in-window glass sheet, never a `TimePickerDialog`, which is a separate window and would break the native glass
 * (UI-SPEC "Component Inventory"). The time applies only on the single accent button "Guardar hora" (ADR-153);
 * closing the sheet any other way (the scrim, back) keeps the stored time. [initial] is the stored time.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerSheet(
    initial: LocalTime,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
) {
    val colors = LocalDotmarkColors.current
    val state = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = true)
    GlassSheet(visible = visible, origin = SheetOrigin, onDismiss = onDismiss, modifier = modifier.testTag(TIME_PICKER_SHEET_TAG)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TimePicker(
                state = state,
                colors = TimePickerDefaults.colors(
                    clockDialColor = colors.surface,
                    clockDialUnselectedContentColor = colors.textPrimary,
                    clockDialSelectedContentColor = colors.onAccent,
                    selectorColor = colors.accent,
                    timeSelectorSelectedContainerColor = colors.accent,
                    timeSelectorSelectedContentColor = colors.onAccent,
                    timeSelectorUnselectedContainerColor = colors.surface,
                    timeSelectorUnselectedContentColor = colors.textPrimary,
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
