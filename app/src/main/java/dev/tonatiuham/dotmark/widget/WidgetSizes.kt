package dev.tonatiuham.dotmark.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.SizeMode

/** The widget's size buckets (D-07, UI-SPEC P-6). RED stub: the values and the rule are plan 06-05's GREEN. */
object WidgetSizes {
    val Compact = DpSize(110.dp, 110.dp)
    val RegularWide = DpSize(180.dp, 110.dp)
    val RegularTall = DpSize(110.dp, 180.dp)

    val Responsive: SizeMode = SizeMode.Responsive(setOf(Compact))

    fun isCompact(size: DpSize): Boolean = false
}
