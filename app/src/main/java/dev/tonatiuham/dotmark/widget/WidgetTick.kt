package dev.tonatiuham.dotmark.widget

import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.projection.WidgetTaskRef

/** What a tick from the widget came to. */
enum class WidgetTickOutcome { WRITTEN, NOT_WRITTEN, MISSING, NOT_LOADED }

/** RED stub: the signature only. */
object WidgetTick {
    const val DONE_GLYPH_MIN_MS = 250L

    @Suppress("UNUSED_PARAMETER")
    suspend fun run(
        container: AppContainer,
        ref: WidgetTaskRef,
        render: suspend () -> Unit,
        glyphMillis: Long = DONE_GLYPH_MIN_MS,
    ): WidgetTickOutcome = WidgetTickOutcome.NOT_LOADED
}
