package dev.tonatiuham.dotmark.domain

import dev.tonatiuham.dotmark.core.action.DiscardInfo

/** What the UI needs to know about a use case; mapped exhaustively from the repository's write outcome. */
sealed interface UseCaseResult {
    data object Done : UseCaseResult

    data class Warn(val info: DiscardInfo) : UseCaseResult

    data class RolledBack(val reason: String) : UseCaseResult

    data object NotReady : UseCaseResult
}
