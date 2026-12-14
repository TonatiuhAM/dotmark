package dev.tonatiuham.dotmark.widget

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * The keys of the widget rows being ticked right now (spec 12 §4, D-08, UI-SPEC P-7 and P-15): while a key is here its row
 * shows the done glyph and its circle takes no tap. One per [dev.tonatiuham.dotmark.di.AppContainer], so it lives with the
 * process and each test container starts empty.
 */
class WidgetTicks {
    private val ticking = MutableStateFlow<Set<String>>(emptySet())

    val keys: StateFlow<Set<String>> = ticking.asStateFlow()

    fun add(key: String) {
        ticking.update { it + key }
    }

    fun remove(key: String) {
        ticking.update { it - key }
    }
}
