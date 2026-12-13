package dev.tonatiuham.dotmark.ui.glass

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.shadow.ShadowContext
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.LayoutDirection

/**
 * [shadow] in [shape], drawn as `Modifier.dropShadow(shape, shadow)` draws it (the same painter and renderer, so the same
 * pixels), but kept only for the size the surface has now (ADR-257 (h), review CR-01). `dropShadow` draws through the
 * window's shadow cache, which keeps the shadow of every size it is drawn at, a bitmap each, and never lets one go: a surface
 * that grows or shrinks left one per frame of every flight. This one draws through a cache of its own that it empties when
 * the size changes, so it keeps one bitmap, and that it empties when the surface leaves.
 */
internal fun Modifier.glassShadow(shape: Shape, shadow: Shadow): Modifier = this then GlassShadowElement(shape, shadow)

private data class GlassShadowElement(val shape: Shape, val shadow: Shadow) : ModifierNodeElement<GlassShadowNode>() {
    override fun create(): GlassShadowNode = GlassShadowNode(shape, shadow)

    override fun update(node: GlassShadowNode) = node.update(shape, shadow)

    override fun InspectorInfo.inspectableProperties() {
        name = "glassShadow"
        properties["shape"] = shape
        properties["shadow"] = shadow
    }
}

private class GlassShadowNode(private var shape: Shape, private var shadow: Shadow) :
    Modifier.Node(),
    DrawModifierNode {
    private val shadows = OneShadow()
    private var painter: Painter? = null

    fun update(shape: Shape, shadow: Shadow) {
        if (shape != this.shape || shadow != this.shadow) painter = null
        this.shape = shape
        this.shadow = shadow
    }

    override fun ContentDrawScope.draw() {
        shadows.keepOnly(shape, size, layoutDirection, density, shadow)
        val painter = painter ?: shadows.context.createDropShadowPainter(shape, shadow).also { painter = it }
        with(painter) { draw(size) }
        drawContent()
    }

    override fun onDetach() {
        painter = null
        shadows.release()
    }
}

/**
 * A shadow cache that keeps one shadow: before a shadow of another shape, size, layout direction, density or [Shadow] is
 * drawn through [context], [keepOnly] empties it, and [release] empties it for good. Those are what the cache keys its
 * shadows by, so it never has two.
 */
internal class OneShadow {
    val context: ShadowContext = ShadowContext()
    private var drawn: List<Any>? = null

    /** Empties the cache unless what is drawn next is the shadow it has. */
    fun keepOnly(shape: Shape, size: Size, layoutDirection: LayoutDirection, density: Float, shadow: Shadow) {
        val next = listOf(shape, size, layoutDirection, density, shadow)
        if (next == drawn) return
        if (drawn == null) keptShadows++ else context.clearCache()
        drawn = next
    }

    /** Empties the cache, and lets its shadow, a bitmap, go. */
    fun release() {
        if (drawn != null) keptShadows--
        drawn = null
        context.clearCache()
    }

    companion object {
        /** How many shadows, a bitmap each, every [OneShadow] keeps together now: what a test counts (review CR-01). */
        var keptShadows: Int = 0
            private set
    }
}
