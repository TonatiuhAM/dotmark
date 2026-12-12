package dev.tonatiuham.dotmark.ui.sheets

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * What is typed in the panels that write (the composer, the edit panel, the composer of a child), kept by the id of each
 * opening above the screens, so it outlives a file that cannot be read for a moment: the screen with the panels goes and
 * comes back, and the panel keeps its text (ADR-251 (b), spec 04 section 6). It holds no file and writes nothing.
 */
class SheetDrafts {
    private val drafts = HashMap<Any, Any>()

    /** The draft of the opening [id], made by [create] the first time. */
    @Suppress("UNCHECKED_CAST")
    internal fun <T : Any> of(id: Any, create: () -> T): T = drafts.getOrPut(id, create) as T

    /** Forgets the drafts of every opening but [ids]: called when a panel opens, so a closed one is not kept. */
    fun keepOnly(ids: Set<Any>) {
        drafts.keys.retainAll(ids)
    }
}

/** The drafts of the app; without them (a panel composed on its own) a panel keeps its text in its own composition. */
val LocalSheetDrafts = staticCompositionLocalOf<SheetDrafts?> { null }
