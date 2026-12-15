package dev.tonatiuham.dotmark.widget

import dev.tonatiuham.dotmark.core.action.AnchorMatch
import dev.tonatiuham.dotmark.core.action.Anchors
import dev.tonatiuham.dotmark.core.model.LineKind
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.di.AppContainer
import dev.tonatiuham.dotmark.domain.UseCaseResult
import dev.tonatiuham.dotmark.domain.projection.WidgetTaskRef
import kotlinx.coroutines.delay
import kotlin.time.TimeSource

/**
 * What a tick from the widget came to. [WRITTEN]: the task is done in the file. [NOT_WRITTEN]: the line was found but the
 * pipeline did not write it (discarded, refused, not writable, failed). [MISSING]: the line drawn is not in the file as it
 * is now, or is no longer a pending task. [NOT_LOADED]: there is no file to write (no file, no access, not readable).
 */
enum class WidgetTickOutcome { WRITTEN, NOT_WRITTEN, MISSING, NOT_LOADED }

/**
 * The tick of a task from the widget (WID-02, spec 12 §3 "marcar desde el widget", D-08, research Pattern 2). The only
 * path by which the widget writes to the journal. The widget's picture may be older than the file (Syncthing with the app
 * closed, Pitfall 2), so the line is never ticked by its index: the anchor drawn with the row is re-found on the file as it
 * is now, and only a pending task found there is written, through the app's own use case and pipeline (spec 04 §3.5).
 */
object WidgetTick {
    /** The least time the done glyph shows before the final render (UI-SPEC P-7). */
    const val DONE_GLYPH_MIN_MS = 250L

    /**
     * 1. The row's key joins the ticking set and the widget is drawn: its circle shows the done glyph (D-08). [render]
     *    returns once the widget is drawn ([WidgetDraw]), so the glyph is on the screen before anything is written.
     * 2. The repository is started if the launcher created this process for the tap (Pitfall 3), then re-read, so the
     *    model is the file as it is now.
     * 3. With no loaded file, nothing is written.
     * 4. The drawn anchor (its region, text, ordinal, identical count and subtasks, ADR-126) is re-found on that model; a
     *    line found that is still a pending task is ticked with the widget's [AppContainer.widgetTaskUseCases], whose
     *    undo stack is not the app's (research A9). The repository verifies it once more under its lock.
     * 5. The glyph stays at least [glyphMillis] since the first render has drawn it (a first render in a process the tap
     *    created also starts the repository, so it can take longer than that).
     * 6. Always, also on an exception, the key leaves the set and the widget is drawn again: the task is gone when it
     *    was written, and back with its ring otherwise (spec 12 §6).
     *
     * The work is one read, one parse and one atomic write (Pitfall 4); nothing waits on the UI.
     */
    suspend fun run(
        container: AppContainer,
        ref: WidgetTaskRef,
        render: suspend () -> Unit,
        glyphMillis: Long = DONE_GLYPH_MIN_MS,
    ): WidgetTickOutcome {
        container.widgetTicks.add(ref.key)
        try {
            render()
            val shown = TimeSource.Monotonic.markNow()
            val outcome = tick(container, ref)
            val left = glyphMillis - shown.elapsedNow().inWholeMilliseconds
            if (left > 0) delay(left)
            return outcome
        } finally {
            container.widgetTicks.remove(ref.key)
            render()
        }
    }

    private suspend fun tick(container: AppContainer, ref: WidgetTaskRef): WidgetTickOutcome {
        container.ensureStarted()
        container.repository.refresh()
        val loaded = container.repository.state.value as? RepositoryState.Loaded ?: return WidgetTickOutcome.NOT_LOADED
        val model = loaded.model
        val index = when (val match = Anchors.find(model, ref.toLineAnchor())) {
            is AnchorMatch.Found -> match.index
            is AnchorMatch.Missing -> return WidgetTickOutcome.MISSING
        }
        if ((model.kindAt(index) as? LineKind.Task)?.state != TaskState.PENDING) return WidgetTickOutcome.MISSING
        return when (container.widgetTaskUseCases.toggleDone(model, index)) {
            is UseCaseResult.Done -> WidgetTickOutcome.WRITTEN
            else -> WidgetTickOutcome.NOT_WRITTEN
        }
    }
}
