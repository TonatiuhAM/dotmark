package dev.tonatiuham.dotmark.ui.ritual

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.ritual.RitualCard
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.GlassScreen
import dev.tonatiuham.dotmark.ui.glass.GlassSurface
import dev.tonatiuham.dotmark.ui.layout.ThumbSide
import dev.tonatiuham.dotmark.ui.motion.HapticMoment
import dev.tonatiuham.dotmark.ui.motion.LocalHaptics
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.motion.Springs
import dev.tonatiuham.dotmark.ui.motion.motionSpring
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing
import java.time.LocalDate

/** Test tag of the ritual screen. */
internal const val RITUAL_SCREEN_TAG = "ritualScreen"

/** Test tag of the state of an empty ritual. */
internal const val RITUAL_EMPTY_TAG = "ritualEmpty"

/** The exit of the ritual (UI-SPEC "Copywriting Contract"). */
internal const val RITUAL_EXIT = "Salir"

/** The empty state of the ritual (spec 10 section 4, UI-SPEC "Copywriting Contract"). */
internal const val RITUAL_EMPTY_TEXT = "No hay pendientes anteriores"

/** The closing message shown on Pendientes when the queue runs out (spec 10 section 3 step 7). */
internal const val RITUAL_COMPLETED_TEXT = "Ritual completado"

internal const val RITUAL_ACTION_MIGRATE = "Migrar"
internal const val RITUAL_ACTION_CANCEL = "Cancelar"
internal const val RITUAL_ACTION_DONE = "Hecha"

/** Every control of the ritual is at least 48 dp tall (spec 01 section 6). */
private val ControlHeight = 48.dp

/**
 * The full-screen migration ritual (spec 10 section 4, UI-SPEC "MigrationCard / Ritual"): no capsule and no "+", one
 * [MigrationCard] centered, "Salir" at the top and, at the bottom end where the thumb rests, Migrar and Cancelar with
 * Hecha beside them. With [thumbSide] [ThumbSide.Start] ("Modo zurdo", D-10) the buttons sit at the bottom start in the
 * reversed order (Migrar, Cancelar, Hecha) and "Salir" at the top end; the card, the empty state and every decision are
 * the same. There is no skip control anywhere (RIT-01, ADR-059). The card changes with `spring.smooth` (a fade
 * under reduce motion) and each decision plays `haptic.ritualDecision` before [onDecide]. While [busy] every decision
 * control is disabled. An empty ritual shows "No hay pendientes anteriores" with its own "Salir". [overlays] draws over
 * everything (notices, banners, panels of the root).
 */
@Composable
fun RitualScreen(
    phase: RitualPhase,
    dateLabel: (LocalDate) -> String,
    tagColor: (String) -> Color,
    busy: Boolean,
    onDecide: (RitualCard, Decision) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    thumbSide: ThumbSide = ThumbSide.End,
    overlays: @Composable BoxScope.() -> Unit = {},
) {
    val colors = LocalDotmarkColors.current
    val haptics = LocalHaptics.current
    GlassScreen(
        modifier = modifier.fillMaxSize().background(colors.background).testTag(RITUAL_SCREEN_TAG),
        // Nothing scrolls behind the glass of the ritual: the background is the glass source.
        list = { source -> Box(source) },
        overlays = {
            Box(Modifier.fillMaxSize()) {
                when (phase) {
                    is RitualPhase.Active -> {
                        ExitButton(onExit, thumbSide, Modifier.align(exitAlignment(thumbSide)))
                        ActiveCard(phase.card, dateLabel, tagColor, busy) { card, decision ->
                            haptics.perform(HapticMoment.RITUAL_DECISION)
                            onDecide(card, decision)
                        }
                        DecisionButtons(
                            enabled = !busy,
                            onDecide = { decision ->
                                haptics.perform(HapticMoment.RITUAL_DECISION)
                                onDecide(phase.card, decision)
                            },
                            thumbSide = thumbSide,
                            modifier = Modifier.align(if (thumbSide == ThumbSide.Start) Alignment.BottomStart else Alignment.BottomEnd),
                        )
                    }
                    RitualPhase.Empty -> EmptyCard(onExit, Modifier.align(Alignment.Center))
                    // Entering or loading, or the instant the queue is done and the root is returning to Pendientes.
                    RitualPhase.Inactive, RitualPhase.Completed ->
                        ExitButton(onExit, thumbSide, Modifier.align(exitAlignment(thumbSide)))
                }
                overlays()
            }
        },
    )
}

/** The card of the first queue entry, centered, entering with `spring.smooth` when it changes. */
@Composable
private fun BoxScope.ActiveCard(
    current: RitualCard,
    dateLabel: (LocalDate) -> String,
    tagColor: (String) -> Color,
    busy: Boolean,
    onDecide: (RitualCard, Decision) -> Unit,
) {
    val reduce = LocalReduceMotion.current
    val offsetSpec = motionSpring<IntOffset>(Springs.smooth)
    val alphaSpec = motionSpring<Float>(Springs.smooth)
    Box(
        Modifier
            .align(Alignment.Center)
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            // Clears "Salir" above and the buttons below.
            .padding(top = ControlHeight + Spacing.sm, bottom = ControlHeight + Spacing.xl, start = Spacing.lg, end = Spacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = current,
            contentKey = { it.key },
            transitionSpec = {
                if (reduce) {
                    fadeIn(tween(MotionTokens.FADE_REDUCED_MS)) togetherWith fadeOut(tween(MotionTokens.FADE_REDUCED_MS))
                } else {
                    (slideInHorizontally(offsetSpec) { fullWidth -> fullWidth } + fadeIn(alphaSpec)) togetherWith
                        (slideOutHorizontally(offsetSpec) { fullWidth -> -fullWidth } + fadeOut(alphaSpec))
                }
            },
            label = "ritual.card",
        ) { shown ->
            MigrationCard(
                card = shown,
                dateLabel = dateLabel(shown.date),
                tagColor = tagColor,
                // The card that is leaving cannot decide again.
                enabled = !busy && shown.key == current.key,
                onDecide = { decision -> onDecide(shown, decision) },
            )
        }
    }
}

/** "Salir" sits at the top corner away from the thumb: the top start for a right-handed user, the top end for a left-handed one. */
private fun exitAlignment(thumbSide: ThumbSide): Alignment = if (thumbSide == ThumbSide.Start) Alignment.TopEnd else Alignment.TopStart

/** "Salir" at the top corner away from the thumb; it returns to Pendientes at any time and writes nothing (RIT-02). */
@Composable
private fun ExitButton(onExit: () -> Unit, thumbSide: ThumbSide, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .statusBarsPadding()
            .padding(
                start = if (thumbSide == ThumbSide.Start) 0.dp else Spacing.sm,
                end = if (thumbSide == ThumbSide.Start) Spacing.sm else 0.dp,
                top = Spacing.xs,
            )
            .heightIn(min = ControlHeight)
            .clickable(role = Role.Button, onClick = onExit)
            .padding(horizontal = Spacing.md),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = RITUAL_EXIT,
            style = MaterialTheme.typography.labelLarge,
            color = LocalDotmarkColors.current.textSecondary,
        )
    }
}

/**
 * Migrar and Cancelar next to each other in the thumb zone, with Hecha beside them (UI-SPEC). At the bottom end they read
 * Hecha, Cancelar, Migrar; at the bottom start ("Modo zurdo", D-10, ADR-190) the order is reversed, Migrar, Cancelar,
 * Hecha, so Migrar is still the button nearest the thumb. Each button keeps its own label and its own [Decision].
 */
@Composable
private fun DecisionButtons(enabled: Boolean, onDecide: (Decision) -> Unit, thumbSide: ThumbSide, modifier: Modifier = Modifier) {
    val buttons = listOf(
        RITUAL_ACTION_DONE to Decision.DONE,
        RITUAL_ACTION_CANCEL to Decision.CANCEL,
        RITUAL_ACTION_MIGRATE to Decision.MIGRATE,
    )
    Row(
        modifier = modifier.navigationBarsPadding().padding(Spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        (if (thumbSide == ThumbSide.Start) buttons.asReversed() else buttons).forEach { (label, decision) ->
            DecisionButton(label, enabled) { onDecide(decision) }
        }
    }
}

@Composable
private fun DecisionButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = LocalDotmarkColors.current
    GlassSurface(level = GlassLevel.RAIL, shape = RoundedCornerShape(Radii.surface)) {
        Box(
            modifier = Modifier
                .heightIn(min = ControlHeight)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = Spacing.lg),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) colors.textPrimary else colors.textDim,
            )
        }
    }
}

/** The empty ritual: a glass card with the message and its own "Salir" (spec 10 section 4). */
@Composable
private fun EmptyCard(onExit: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalDotmarkColors.current
    GlassSurface(
        level = GlassLevel.SHEET,
        shape = RoundedCornerShape(Radii.sheet),
        modifier = modifier.padding(Spacing.lg).fillMaxWidth().testTag(RITUAL_EMPTY_TAG),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(
                text = RITUAL_EMPTY_TEXT,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Box(
                modifier = Modifier
                    .heightIn(min = ControlHeight)
                    .clickable(role = Role.Button, onClick = onExit)
                    .padding(horizontal = Spacing.lg),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = RITUAL_EXIT, style = MaterialTheme.typography.labelLarge, color = colors.accent)
            }
        }
    }
}
