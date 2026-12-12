package dev.tonatiuham.dotmark.ui.components

import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.GlassSurface
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing
import kotlinx.coroutines.delay
import kotlin.math.max

/** How long a notice stays: about 5 s (spec 06 section 3.5, ADR-140). */
internal const val NOTICE_BASE_TIMEOUT_MS = 5000

/** The action of the undo notice (UI-SPEC "Copywriting Contract"). */
internal const val ACTION_UNDO = "Deshacer"

/** Minimum size of the action of a notice: the 48 dp touch target (spec 01 section 6). */
private val ActionTarget = 48.dp

/**
 * How long a notice stays: [NOTICE_BASE_TIMEOUT_MS], or the accessibility timeout when that is longer. [recommended]
 * is `AccessibilityManager.getRecommendedTimeoutMillis` with the base timeout, so the user's "time to take action"
 * setting lengthens the notice and never shortens it.
 */
fun noticeTimeoutMillis(recommended: (Int) -> Int): Long =
    max(NOTICE_BASE_TIMEOUT_MS, recommended(NOTICE_BASE_TIMEOUT_MS)).toLong()

/**
 * The timeout of a notice that carries text and controls (assumption A7): `getRecommendedTimeoutMillis(5000,
 * FLAG_CONTENT_TEXT or FLAG_CONTENT_CONTROLS)` of the system accessibility manager.
 */
@Composable
internal fun rememberNoticeTimeoutMillis(): Long {
    val context = LocalContext.current
    return remember(context) {
        val manager = context.getSystemService(AccessibilityManager::class.java)
        noticeTimeoutMillis { base ->
            manager?.getRecommendedTimeoutMillis(
                base,
                AccessibilityManager.FLAG_CONTENT_TEXT or AccessibilityManager.FLAG_CONTENT_CONTROLS,
            ) ?: base
        }
    }
}

/**
 * An in-window glass notice (`glass.blur.rail`, `radius.surface`), never a separate window: [text] in `type.label` and,
 * when [actionLabel] is given, a 48 dp action that calls [onAction]. It calls [onTimeout] once, [timeoutMillis] after
 * it appears; [noticeKey] identifies the notice, so a new notice restarts the countdown even with the same text. With
 * [actionDelayMillis] the action takes a tap only once the notice has been shown that long.
 */
@Composable
fun GlassNotice(
    text: String,
    actionLabel: String?,
    onAction: () -> Unit,
    onTimeout: () -> Unit,
    timeoutMillis: Long,
    noticeKey: Any,
    modifier: Modifier = Modifier,
    actionDelayMillis: Long = 0,
) {
    val colors = LocalDotmarkColors.current
    val onTimeoutNow by rememberUpdatedState(onTimeout)
    LaunchedEffect(noticeKey) {
        delay(timeoutMillis)
        onTimeoutNow()
    }
    var armed by remember(noticeKey) { mutableStateOf(actionDelayMillis <= 0) }
    if (!armed) {
        LaunchedEffect(noticeKey) {
            delay(actionDelayMillis)
            armed = true
        }
    }
    GlassSurface(
        level = GlassLevel.RAIL,
        shape = RoundedCornerShape(Radii.surface),
        modifier = modifier,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
                modifier = Modifier
                    .weight(1f, fill = false)
                    // A notice that appears ("Tarea completada", a failed write) is read out by TalkBack (review WR-08).
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .padding(
                        start = Spacing.lg,
                        end = if (actionLabel == null) Spacing.lg else Spacing.sm,
                        top = Spacing.md,
                        bottom = Spacing.md,
                    ),
            )
            if (actionLabel != null) {
                Box(
                    modifier = Modifier
                        .heightIn(min = ActionTarget)
                        .widthIn(min = ActionTarget)
                        .clickable(enabled = armed, role = Role.Button, onClick = onAction)
                        .padding(horizontal = Spacing.md),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = actionLabel, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                }
            }
        }
    }
}

/**
 * The undo notice (D-07, D-08): [kindText] ("Tarea completada", ...) with "Deshacer". "Deshacer" calls [onUndo]; the
 * timeout calls [onTimeout] and never touches the undo stack (D-09). With [waitsDoubleTap] (the offer that follows an undo)
 * "Deshacer" takes a tap only once the notice has been shown for the system's double-tap time, so the second tap of a quick
 * double tap does not undo the next action too (ADR-251 (a)).
 */
@Composable
fun UndoSnackbar(
    kindText: String,
    onUndo: () -> Unit,
    onTimeout: () -> Unit,
    noticeKey: Any,
    modifier: Modifier = Modifier,
    waitsDoubleTap: Boolean = false,
) {
    GlassNotice(
        text = kindText,
        actionLabel = ACTION_UNDO,
        onAction = onUndo,
        onTimeout = onTimeout,
        timeoutMillis = rememberNoticeTimeoutMillis(),
        noticeKey = noticeKey,
        modifier = modifier,
        actionDelayMillis = if (waitsDoubleTap) LocalViewConfiguration.current.doubleTapTimeoutMillis else 0,
    )
}
