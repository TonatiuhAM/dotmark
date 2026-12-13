package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.action.ActionWarning
import dev.tonatiuham.dotmark.core.action.DiscardInfo
import dev.tonatiuham.dotmark.core.model.JournalModel

/** What the UI needs to know about a use case; mapped exhaustively from the repository's write outcome. */
sealed interface UseCaseResult {
    /**
     * The action was written (or changed nothing). [offerUndo] is the kind of the undo entry the UI offers next (the
     * new entry after complete, migrate, cancel and delete; the next newest after an undo; null when there is none);
     * [warnings] are the action's non-fatal remarks, such as COPY_KEPT after an un-migrate (spec 06 section 3.2).
     */
    data class Done(
        val offerUndo: UndoKind? = null,
        val warnings: Set<ActionWarning> = emptySet(),
    ) : UseCaseResult

    /**
     * The action was discarded ([info] feeds "Ver qué pasó"). [fresh] is the model of the active file it was resolved on,
     * where a panel looks for its entry again (ADR-257 (c)); null when there is none.
     */
    data class Warn(val info: DiscardInfo, val fresh: JournalModel? = null) : UseCaseResult

    /**
     * An undo entry was dropped because the lines it wrote changed outside the app (or its edit was refused);
     * [info] feeds "Ver qué pasó" when the repository discarded it, [next] is the entry now at the top (D-08).
     */
    data class UndoDiscarded(val info: DiscardInfo?, val next: UndoKind?) : UseCaseResult

    data class RolledBack(val reason: String) : UseCaseResult

    data object NotReady : UseCaseResult
}
