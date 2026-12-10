package dev.tonatiuham.dotmark.ui.morph

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import java.util.Locale

/**
 * One end of the opening [key], for what travels inside it ([morphElement]): its surface ([inSurface]) or its origin.
 */
@Immutable
data class MorphEnd(val key: MorphKey, val inSurface: Boolean)

/** One thing that both ends of an opening draw, by the name it has in both. */
private data class MorphElementKey(val key: MorphKey, val name: String)

/** The text of an entry, which travels between its card and its edit panel. */
internal const val MORPH_TEXT = "text"

/** The chip of the tag [name], which does too. */
internal fun morphTag(name: String): String = "tag " + name.uppercase(Locale.ROOT)

/** Whether what is in [end] is travelling now, or about to: only in a morph, never at rest, in a fade or with no host. */
@Composable
internal fun isTravelling(end: MorphEnd?): Boolean {
    val host = LocalMorphHost.current
    if (host == null || end == null) return false
    val travelling by remember(host, end.key) { derivedStateOf { host.isAttached(end.key) } }
    return travelling
}

/**
 * Marks this as the thing called [name] of the [end] it is in (spec 18 section 3.3 point 2): in a flight, if the other end
 * has it too, it goes from its place in one to its place in the other, above both and drawn once. If not, it stays and fades
 * with its end. It is laid out at the size it has got to, and never scaled, so it must look the same in the two. With a null
 * [end], at rest, in a fade or with no host it adds nothing.
 */
@Composable
internal fun Modifier.morphElement(end: MorphEnd?, name: String): Modifier {
    val host = LocalMorphHost.current
    if (host == null || end == null || !isTravelling(end)) return this
    return with(host.sharedScope) {
        sharedElement(
            sharedContentState = rememberSharedContentState(MorphElementKey(end.key, name)),
            animatedVisibilityScope = host.rememberVisibility(end.key, seenWhenOpen = end.inSurface),
            boundsTransform = remember(host, end.key) { host.boundsTransform(end.key) },
            zIndexInOverlay = MorphTokens.ELEMENT_Z,
        )
    }
}
