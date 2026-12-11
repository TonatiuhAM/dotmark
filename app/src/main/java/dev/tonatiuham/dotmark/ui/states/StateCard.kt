package dev.tonatiuham.dotmark.ui.states

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.data.RecentFile
import dev.tonatiuham.dotmark.ui.components.Banner
import dev.tonatiuham.dotmark.ui.glass.GlassLevel
import dev.tonatiuham.dotmark.ui.glass.GlassScreen
import dev.tonatiuham.dotmark.ui.glass.GlassSurface
import dev.tonatiuham.dotmark.ui.settings.ACTION_GRANT_STORAGE
import dev.tonatiuham.dotmark.ui.settings.ACTION_PICK_OTHER
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Radii
import dev.tonatiuham.dotmark.ui.theme.Spacing

/** Copy of the state cards (UI-SPEC "Copywriting Contract", spec 01 section 9). */
internal const val NO_PERMISSION_HEADING = "Falta el acceso a los archivos"
internal const val NO_PERMISSION_BODY =
    "Se revocó el acceso a todos los archivos. Concédelo de nuevo para seguir usando tu archivo."
internal const val NOT_FOUND_HEADING = "No se encontró el archivo"
internal const val NOT_FOUND_BODY = "El archivo activo se movió o se borró. Elige otro o uno reciente."
internal const val READ_FAILED_BODY = "No se pudo leer o escribir el archivo. Revisa que siga ahí."
internal const val ACTION_RETRY = "Reintentar"

/** The permanent banner of a file that is not valid UTF-8 (spec 03 section 3.10, spec 01 section 9, ADR-148). */
internal const val READ_ONLY_BANNER_TEXT =
    "El archivo no está en UTF-8, así que solo se puede leer. dotmark no lo modificará."

/** Test tags of the state card and of the recents it offers (the tag of a recent is this prefix and its path). */
internal const val STATE_CARD_TAG = "stateCard"
internal const val STATE_RECENT_TAG_PREFIX = "stateRecent:"

/** Every button of the cards is at least 48 dp (spec 01 section 6). */
private val Target = 48.dp

/** A button of a state card: its [label], what it does and whether it can be pressed now. */
class StateAction(val label: String, val onClick: () -> Unit, val enabled: Boolean = true)

/**
 * A state screen (spec 01 section 9, UI-SPEC "First-use and state screens"): one glass card (`glass.blur.sheet`,
 * `radius.sheet`) centered on the background, with no capsule and no "+". The [heading] (`type.screenTitle`) is optional, the
 * [body] is `type.entry`, [extra] sits between the body and the buttons, and the [primary] button comes above the optional
 * [secondary] one, both 48 dp. [overlays] draw over the card (the notices of the root).
 */
@Composable
fun StateCard(
    heading: String?,
    body: String,
    primary: StateAction,
    secondary: StateAction? = null,
    modifier: Modifier = Modifier,
    overlays: @Composable BoxScope.() -> Unit = {},
    extra: @Composable ColumnScope.() -> Unit = {},
) {
    val colors = LocalDotmarkColors.current
    GlassScreen(
        modifier = modifier.fillMaxSize().background(colors.background),
        // Nothing scrolls behind the card: the background is the glass source.
        list = { source -> Box(source) },
        overlays = {
            Box(Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(Spacing.lg),
                    contentAlignment = Alignment.Center,
                ) {
                    GlassSurface(
                        level = GlassLevel.SHEET,
                        shape = RoundedCornerShape(Radii.sheet),
                        modifier = Modifier.fillMaxWidth().testTag(STATE_CARD_TAG),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(Spacing.xl),
                            verticalArrangement = Arrangement.spacedBy(Spacing.md),
                        ) {
                            if (heading != null) {
                                Text(
                                    text = heading,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.textPrimary,
                                    modifier = Modifier.semantics { heading() },
                                )
                            }
                            Text(text = body, style = MaterialTheme.typography.bodyLarge, color = colors.textSecondary)
                            extra()
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                StateButton(primary, filled = true)
                                if (secondary != null) StateButton(secondary, filled = false)
                            }
                        }
                    }
                }
                overlays()
            }
        },
    )
}

/**
 * A 48 dp button of a card. The primary one is filled with `surface` and the secondary one only outlined, both neutral:
 * the UI-SPEC accent list is closed (the "+", selections, switches, sheet confirms, filter dot, loading bar) and has no
 * entry for these buttons (an open question of plan 04-18); giving the primary the accent is a change to this one place.
 */
@Composable
private fun StateButton(action: StateAction, filled: Boolean, modifier: Modifier = Modifier) {
    val colors = LocalDotmarkColors.current
    val shape = RoundedCornerShape(Radii.surface)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Target)
            .clip(shape)
            .then(if (filled) Modifier.background(colors.surface) else Modifier)
            .border(1.dp, colors.overlay, shape)
            .clickable(enabled = action.enabled, role = Role.Button, onClick = action.onClick)
            .padding(horizontal = Spacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = action.label,
            style = MaterialTheme.typography.labelLarge,
            color = if (action.enabled) colors.textPrimary else colors.textDim,
            textAlign = TextAlign.Center,
        )
    }
}

/** The all-files access was revoked: the card offers the system screen to grant it again (spec 04 section 3.1). */
@Composable
fun NoPermissionCard(onGrant: () -> Unit, overlays: @Composable BoxScope.() -> Unit = {}) {
    StateCard(
        heading = NO_PERMISSION_HEADING,
        body = NO_PERMISSION_BODY,
        primary = StateAction(ACTION_GRANT_STORAGE, onGrant),
        overlays = overlays,
    )
}

/**
 * The active file moved or was deleted: "Elegir otro" opens the picker and each available recent is a 48 dp row that
 * switches to it. A recent that no longer exists is not offered (spec 04 section 3.2).
 */
@Composable
fun NotFoundCard(
    recents: List<RecentFile>,
    onPick: () -> Unit,
    onRecent: (String) -> Unit,
    overlays: @Composable BoxScope.() -> Unit = {},
) {
    val colors = LocalDotmarkColors.current
    StateCard(
        heading = NOT_FOUND_HEADING,
        body = NOT_FOUND_BODY,
        primary = StateAction(ACTION_PICK_OTHER, onPick),
        overlays = overlays,
        extra = {
            recents.filter { it.available }.forEach { recent ->
                Text(
                    text = recent.path,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.MiddleEllipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(min = Target)
                        .heightIn(min = Target)
                        .testTag(STATE_RECENT_TAG_PREFIX + recent.path)
                        .clickable(role = Role.Button) { onRecent(recent.path) }
                        .padding(vertical = Spacing.md),
                )
            }
        },
    )
}

/** The file exists but could not be read: no heading, the message and "Reintentar", which only reads it again. */
@Composable
fun ReadFailedCard(onRetry: () -> Unit, overlays: @Composable BoxScope.() -> Unit = {}) {
    StateCard(
        heading = null,
        body = READ_FAILED_BODY,
        primary = StateAction(ACTION_RETRY, onRetry),
        overlays = overlays,
    )
}

/** The permanent warning banner of a read-only file (the answer to question (d), ADR-148). */
@Composable
fun ReadOnlyBanner(modifier: Modifier = Modifier) {
    Banner(text = READ_ONLY_BANNER_TEXT, modifier = modifier)
}
