package dev.tonatiuham.dotmark.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.ui.Screen

/** Test tag of the section capsule. */
internal const val SECTION_CAPSULE_TAG = "sectionCapsule"

/** RED stub: replaced by the capsule in the GREEN commit. */
@Composable
fun SectionCapsule(
    shown: Screen,
    indicator: SectionIndicatorState,
    onSection: (ListScreen) -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
}
