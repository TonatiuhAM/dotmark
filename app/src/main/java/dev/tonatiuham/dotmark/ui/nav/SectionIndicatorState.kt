package dev.tonatiuham.dotmark.ui.nav

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.tonatiuham.dotmark.ui.Screen

// RED stub (plan 05.1-06 Task 2): the API compiles so SectionIndicatorTest fails on its assertions; nothing animates.

class SectionIndicatorState(initialSlot: Int?, val lastSlot: Int) {
    val position = Animatable(initialSlot?.toFloat() ?: 0f)
    val alpha = Animatable(if (initialSlot == null) 0f else 1f)
    var dragging by mutableStateOf(false)
    var targetSlot: Int? by mutableStateOf(initialSlot)
        internal set

    fun stretch(slotHeightDp: Float, reduceMotion: Boolean): Float = 1f
}

@Composable
fun rememberSectionIndicatorState(screen: Screen, form: NavForm): SectionIndicatorState =
    remember(form) { SectionIndicatorState(pillSlot(screen, form), if (form == NavForm.ONE_PANE) 3 else 5) }
