package dev.tonatiuham.dotmark.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.SizeMode

/**
 * The widget's two layouts (D-07, spec 12 §4): Compact at 2x2 (one line per task, no tags, no counter) and Regular at
 * any larger size in either direction (up to two lines, tags and counter). The sizes are 2 and 3 launcher cells by
 * Android's 70n - 30 rule (UI-SPEC P-6). They are a starting point, set on the Fold's two displays in plan 06-08.
 */
object WidgetSizes {
    val Compact = DpSize(110.dp, 110.dp)
    val RegularWide = DpSize(180.dp, 110.dp)
    val RegularTall = DpSize(110.dp, 180.dp)

    /** Glance composes the content once per bucket and the launcher shows the largest one that fits. */
    val Responsive: SizeMode = SizeMode.Responsive(setOf(Compact, RegularWide, RegularTall))

    /** Whether [size] gets the Compact layout: it reaches neither Regular bucket, as Glance picks the bucket. */
    fun isCompact(size: DpSize): Boolean =
        !(size.width >= RegularWide.width && size.height >= RegularWide.height) &&
            !(size.width >= RegularTall.width && size.height >= RegularTall.height)
}
