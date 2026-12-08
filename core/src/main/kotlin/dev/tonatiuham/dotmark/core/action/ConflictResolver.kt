package dev.tonatiuham.dotmark.core.action

import dev.tonatiuham.dotmark.core.edit.Edit
import dev.tonatiuham.dotmark.core.edit.RejectReason
import dev.tonatiuham.dotmark.core.model.JournalModel

/** Why an action was discarded instead of retried (spec 04 section 3.5, D-05..D-07). */
enum class DiscardReason {
    /** The target line is not there as it was, but something else is at its place. */
    TARGET_CHANGED,

    /** The target line is not there and nothing is at its place. */
    TARGET_GONE,

    /** The number of identical lines in the region changed (D-06). */
    DUPLICATES_CHANGED,

    /** The target is there but its descendant block differs (D-07). */
    BLOCK_CHANGED,

    /**
     * Every line of a batch is there, but what is around them changed what the batch would write (ADR-210):
     * the re-plan on the fresh file differs from what the user confirmed.
     */
    CONTEXT_CHANGED,
}

/** The data of the "Ver qué pasó" notice (ADR-100): what was attempted, the line before and the line now. */
data class DiscardInfo(
    val attempted: AttemptedAction,
    val lineBefore: List<String>,
    val lineNow: List<String>?,
    val reason: DiscardReason,
)

sealed interface Resolution {
    data class Ready(val edit: Edit, val warnings: Set<ActionWarning> = emptySet()) : Resolution

    data object NoChange : Resolution

    data class Rejected(val reason: RejectReason) : Resolution

    data class Discarded(val info: DiscardInfo) : Resolution
}

/**
 * Applies the conflict policy of spec 04 section 3.5 on freshly read content: insertions are re-planned, line
 * actions are re-found and re-planned at the found index, anything else is discarded with its notice data.
 * Pure; always resolves against the fresh model, also when the file did not change.
 */
object ConflictResolver {
    fun resolve(action: Action, fresh: JournalModel): Resolution = when (action) {
        is InsertAction -> action.plan(fresh).toResolution()
        is AnchoredAction -> when (val match = Anchors.find(fresh, action.anchor)) {
            is AnchorMatch.Found -> action.plan(fresh, match.index).toResolution()
            is AnchorMatch.Missing -> Resolution.Discarded(
                DiscardInfo(action.attempted, action.anchor.block, match.lineNow, match.reason),
            )
        }
        is EditAction -> EditRetargeter.retarget(action, fresh)
        is BatchAction -> resolveBatch(action, fresh)
    }

    /** Every anchor must be found; the first one missing discards the whole batch with that line's notice data. */
    private fun resolveBatch(action: BatchAction, fresh: JournalModel): Resolution {
        val found = ArrayList<Int>(action.anchors.size)
        for (anchor in action.anchors) {
            when (val match = Anchors.find(fresh, anchor)) {
                is AnchorMatch.Found -> found.add(match.index)
                is AnchorMatch.Missing -> return Resolution.Discarded(
                    DiscardInfo(action.attempted, anchor.block, match.lineNow, match.reason),
                )
            }
        }
        return action.plan(fresh, found)
    }

    private fun PlanResult.toResolution(): Resolution = when (this) {
        is PlanResult.Ready -> Resolution.Ready(edit, warnings)
        PlanResult.NoChange -> Resolution.NoChange
        is PlanResult.Rejected -> Resolution.Rejected(reason)
    }
}
