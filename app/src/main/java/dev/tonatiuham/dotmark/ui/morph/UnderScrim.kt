package dev.tonatiuham.dotmark.ui.morph

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset

/**
 * The one line of what the scrim of an open surface covers (spec 18 section 4.2): it blurs a little, as far as the scrim is
 * dark ([MorphHostState.scrimBlur]). Put it on what is covered, and never on anything the surface is in, which would blur
 * the surface too; outside a glass source, so glass blurs what it has behind only once. [surface] is for what is itself a
 * surface, which only those that opened over it cover.
 *
 * With nothing open it adds no layer and no effect, and it never composes nor measures anything again: opening and closing
 * place this element once more, and the blur is an attribute of its layer. It takes no space.
 */
internal fun Modifier.underScrim(surface: MorphKey? = null): Modifier =
    this.then(UnderScrimElement(surface)).padding(LayerMargin)

/**
 * A layer with an effect keeps only what is inside its bounds, so they go this far beyond the element: the shadow of a
 * glass control (`glass.shadow`) is drawn out there, and it would vanish whenever something opened.
 */
private val LayerMargin = 24.dp

/** The element of [underScrim]. */
internal data class UnderScrimElement(val surface: MorphKey?) : ModifierNodeElement<UnderScrimNode>() {
    override fun create() = UnderScrimNode(surface)

    override fun update(node: UnderScrimNode) {
        node.surface = surface
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "underScrim"
        properties["surface"] = surface
    }
}

internal class UnderScrimNode(var surface: MorphKey?) :
    Modifier.Node(), LayoutModifierNode, CompositionLocalConsumerModifierNode {

    private val blurred: GraphicsLayerScope.() -> Unit = {
        val radius = currentValueOf(LocalMorphHost)?.scrimBlur(surface)?.toPx() ?: 0f
        // Decal: at its edges it fades out, instead of smearing what is there.
        renderEffect = if (radius > 0f) BlurEffect(radius, radius, TileMode.Decal) else null
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val margin = LayerMargin.roundToPx()
        val placeable = measurable.measure(constraints.offset(2 * margin, 2 * margin))
        return layout(placeable.width - 2 * margin, placeable.height - 2 * margin) {
            if (currentValueOf(LocalMorphHost)?.isUnderScrim(surface) == true) {
                placeable.placeWithLayer(-margin, -margin, layerBlock = blurred)
            } else {
                placeable.place(-margin, -margin)
            }
        }
    }
}
