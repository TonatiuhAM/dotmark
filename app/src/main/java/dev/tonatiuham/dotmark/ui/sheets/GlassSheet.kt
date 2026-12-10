package dev.tonatiuham.dotmark.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import dev.tonatiuham.dotmark.ui.components.ACTION_CLOSE
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.GlassSurface
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.motion.Springs
import dev.tonatiuham.dotmark.ui.motion.motionSpring
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing

/** The "+" sits at the bottom end of the window, so a sheet opened from it grows from that corner. */
val PlusOrigin = TransformOrigin(1f, 1f)

/** Origin of the sheets that do not open from a button (edit, fixes, format list): the bottom edge, centered. */
val SheetOrigin = TransformOrigin(0.5f, 1f)

/** The scrim over the list while a sheet is open. The specs name the scrim but give no opacity; 0.32 is the M3 default. */
private const val SCRIM_ALPHA = 0.32f

/** Scale a sheet starts from (and returns to) when it opens from its origin button. */
private const val SHEET_SCALE = 0.8f

/** Test tag of the scrim, so a test can tap outside the sheet. */
internal const val SHEET_SCRIM_TAG = "sheetScrim"

/**
 * A bottom-anchored glass sheet (UI-SPEC "EditSheet and EntryComposer"): an in-window sibling overlay, never a separate
 * window (`Dialog`, `ModalBottomSheet`), so the native backdrop of the glass keeps working. A scrim and the sheet are
 * siblings in one box; tapping the scrim calls [onDismiss]. The sheet has `radius.sheet` top corners, `space.lg`
 * padding, the navigation-bar inset and `imePadding()`, so the keyboard lifts it instead of covering it. It scales and
 * fades in from [origin] and leaves the same way with `spring.bouncy`; with reduce motion it only fades
 * (`motion.fade.reduced`). [visible] false plays the exit, so the caller keeps the composable in the tree until it ends.
 * [fullHeight] makes the sheet fill the window below the status bar (the format-problem list). [title] is the spoken
 * title of the sheet (`paneTitle`): the visible name the UI-SPEC already gives the sheet, so a screen reader announces
 * it when it opens (ADR-180).
 */
@Composable
fun GlassSheet(
    title: String,
    visible: Boolean,
    origin: TransformOrigin,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    fullHeight: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val reduce = LocalReduceMotion.current
    // Starting at false and moving to the first target plays the enter transition on the first composition.
    val state = remember { MutableTransitionState(false) }
    state.targetState = visible
    Box(modifier.fillMaxSize()) {
        AnimatedVisibility(
            visibleState = state,
            enter = fadeIn(tween(if (reduce) MotionTokens.FADE_REDUCED_MS else MotionTokens.FADE_MS)),
            exit = fadeOut(tween(if (reduce) MotionTokens.FADE_REDUCED_MS else MotionTokens.FADE_MS)),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = SCRIM_ALPHA))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = ACTION_CLOSE,
                        role = Role.Button,
                        onClick = onDismiss,
                    )
                    .testTag(SHEET_SCRIM_TAG),
            )
        }
        AnimatedVisibility(
            visibleState = state,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding()
                .then(if (fullHeight) Modifier.fillMaxSize().statusBarsPadding() else Modifier),
            enter = sheetEnter(origin, reduce),
            exit = sheetExit(origin, reduce),
        ) {
            GlassSurface(
                level = GlassLevel.SHEET,
                shape = RoundedCornerShape(topStart = Radii.sheet, topEnd = Radii.sheet),
                modifier = Modifier
                    .then(if (fullHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                    .semantics { paneTitle = title }
                    // The sheet swallows taps so one on its own surface never reaches the scrim and closes it. A pointer
                    // handler, not `clickable`: that would merge the whole sheet into one accessibility node.
                    .pointerInput(Unit) { detectTapGestures { } },
            ) {
                // A sheet that fills the window holds a lazy list of its own, so it cannot also scroll as a whole.
                val body = Modifier.navigationBarsPadding()
                Column(
                    if (fullHeight) body.padding(Spacing.lg).fillMaxSize() else body.sheetScroll(rememberScrollState()),
                    content = content,
                )
            }
        }
    }
}

/**
 * The scroll of a sheet and the room around what is in it. The room at the bottom scrolls with the rest, so the scroll does
 * not cut the shadow of the last thing of the sheet.
 */
internal fun Modifier.sheetScroll(state: ScrollState): Modifier =
    padding(start = Spacing.lg, top = Spacing.lg, end = Spacing.lg).verticalScroll(state).padding(bottom = Spacing.lg)

@Composable
private fun sheetEnter(origin: TransformOrigin, reduce: Boolean): EnterTransition =
    if (reduce) {
        fadeIn(tween(MotionTokens.FADE_REDUCED_MS))
    } else {
        fadeIn(motionSpring(Springs.bouncy)) +
            scaleIn(motionSpring(Springs.bouncy), initialScale = SHEET_SCALE, transformOrigin = origin)
    }

@Composable
private fun sheetExit(origin: TransformOrigin, reduce: Boolean): ExitTransition =
    if (reduce) {
        fadeOut(tween(MotionTokens.FADE_REDUCED_MS))
    } else {
        fadeOut(motionSpring(Springs.bouncy)) +
            scaleOut(motionSpring(Springs.bouncy), targetScale = SHEET_SCALE, transformOrigin = origin)
    }
