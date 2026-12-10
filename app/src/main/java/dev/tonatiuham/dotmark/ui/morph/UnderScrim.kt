package dev.tonatiuham.dotmark.ui.morph

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints

/** What the scrim of an open surface covers. Not blurred yet. */
internal fun Modifier.underScrim(surface: MorphKey? = null): Modifier = this then UnderScrimElement(surface)

/** The element of [underScrim]. */
internal data class UnderScrimElement(val surface: MorphKey?) : ModifierNodeElement<UnderScrimNode>() {
    override fun create() = UnderScrimNode()

    override fun update(node: UnderScrimNode) = Unit

    override fun InspectorInfo.inspectableProperties() {
        name = "underScrim"
        properties["surface"] = surface
    }
}

internal class UnderScrimNode : Modifier.Node(), LayoutModifierNode {
    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
}
