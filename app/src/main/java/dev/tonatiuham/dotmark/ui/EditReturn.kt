package dev.tonatiuham.dotmark.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import dev.tonatiuham.dotmark.core.model.JournalModel
import dev.tonatiuham.dotmark.data.RepositoryState
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.ProjectedList
import dev.tonatiuham.dotmark.domain.projection.lineAfter
import dev.tonatiuham.dotmark.ui.morph.LocalMorphHost
import dev.tonatiuham.dotmark.ui.morph.MorphHostState
import kotlinx.coroutines.flow.first

/** What became of the card of an entry whose edit panel closed because the entry was written. */
private enum class CardAfterWrite {
    /** No such panel is closing. */
    None,

    /** The list does not show yet what was written. */
    Awaited,

    /** It is there, and the panel goes back to it. */
    Found,

    /** It is not, and the panel fades; its row leaves the list after that. */
    Gone,
}

/**
 * How an edit panel goes back to the list after it wrote its entry (spec 18 section 3.3 points 5 and 6). The write changes
 * the file, so the list changes too, and its rows are others: here the card is looked for in the list read from the file
 * just written, and the panel is told to go back to it or that it is gone.
 *
 * While the panel still writes, while that list has not come and while the panel of a card that is gone fades, the list
 * keeps the rows it had ([sectionFor]), so nothing moves in it and the row leaves after the panel. Nothing can be done to
 * those rows: the panel and its scrim take every tap, and an action is always on the file its own row was read from.
 */
@Stable
internal class EditReturn(private val viewModel: AppViewModel, private val host: MorphHostState) {
    private var card by mutableStateOf(CardAfterWrite.None)

    /** The entry whose panel is open, and then the one whose panel closes after it was written. */
    private var edited: EditTarget? = null
    private var written: EditTarget? = null

    /** The row [written] is in the new list, with that list. */
    private var found: Pair<ProjectedList, EntryRow>? = null

    /** Whether the panel was asked to open again before that row was known. */
    private var reopens = false

    /** What the list shows. */
    private var shown: EntriesSection? = null

    /** Whether a panel closes after a write. */
    val isClosing: Boolean get() = card != CardAfterWrite.None

    /** What the list has to show when it could show [fresh], with [target] open and, if it is [busy], being written. */
    fun follow(fresh: EntriesSection, target: EditTarget?, busy: Boolean): EntriesSection {
        if (target != null) {
            edited = target
            end()
        } else {
            edited?.let(::closed)
            edited = null
        }
        if (card == CardAfterWrite.Awaited) look(fresh)
        val keeps = (target != null && busy) || card == CardAfterWrite.Awaited || card == CardAfterWrite.Gone
        val kept = shown?.takeIf { keeps && it.screen == fresh.screen }
        return (kept ?: fresh).also { shown = it }
    }

    /** The panel of [target] closes: if it was written, its card has to be found before it goes anywhere. */
    private fun closed(target: EditTarget) {
        val key = host.card?.key
        if (viewModel.writtenEdit !== target || key == null || !host.isShown(key)) return
        written = target
        card = CardAfterWrite.Awaited
        host.awaitCard()
    }

    private fun look(fresh: EntriesSection) {
        val target = written ?: return
        val loaded = (viewModel.repositoryState.value as? RepositoryState.Loaded)?.model
        if (host.card?.gone == true) {
            card = CardAfterWrite.Gone
        } else if (fresh.isOf(loaded)) {
            val match = find(target, fresh)
            found = match?.let { (list, item) -> list to item.copy(key = item.key.removePrefix(groupOf(target))) }
            card = if (match != null) CardAfterWrite.Found else CardAfterWrite.Gone
            if (match != null) host.cardIsAt(match.second.key) else host.cardIsGone()
        }
    }

    /** Whether all it shows was read from [model]. */
    private fun EntriesSection.isOf(model: JournalModel?): Boolean =
        model != null && list.model === model && (recentDone == null || recentDone.model === model)

    /** What the key of the open card has before that of its row: its group, or nothing (see `groupedRows`). */
    private fun groupOf(target: EditTarget): String = host.card?.item.orEmpty().removeSuffix(target.row.key)

    /** The item of [section], in the group it was in, that is the line of [target] now, with its date. */
    private fun find(target: EditTarget, section: EntriesSection): Pair<ProjectedList, EntryRow>? {
        val line = lineAfter(target.model.document, section.list.model.document, target.row.index) ?: return null
        val group = groupOf(target)
        val here = if (group.isEmpty()) section.list.rows.takeIf { section.sections == null } else section.sections?.flatMap { it.rows }
        val recent = section.recentDone.takeIf { group.isEmpty() }
        fun List<EntryRow>.itsRow() = firstOrNull { it.index == line && it.date == target.row.date && it.key.startsWith(group) }
        return here?.itsRow()?.let { section.list to it } ?: recent?.rows?.itsRow()?.let { recent to it }
    }

    /** The panel that closes is asked to open again: with the entry as it was written, if it is still in the list. */
    fun reopen() {
        reopens = card == CardAfterWrite.Awaited || card == CardAfterWrite.Found
        openAgain()
    }

    /** Opens again what [reopen] asked for, once its row is known. */
    fun openAgain() {
        if (!reopens || card == CardAfterWrite.Awaited) return
        reopens = false
        val (list, row) = found ?: return
        if (viewModel.writtenEdit === written) viewModel.openEdit(list, row)
    }

    /** Waits until the panel is gone and its row, if it goes too, has been seen once with nothing over it. */
    suspend fun awaitEnd() {
        snapshotFlow { host.card?.key?.let(host::isShown) == true }.first { !it }
        withFrameNanos {}
        end()
    }

    private fun end() {
        card = CardAfterWrite.None
        written = null
        found = null
        reopens = false
        host.stopAwaitingCard()
    }
}

/** The [EditReturn] of an entry screen, or null with no morph host. */
@Composable
internal fun rememberEditReturn(viewModel: AppViewModel): EditReturn? {
    val host = LocalMorphHost.current ?: return null
    return remember(viewModel, host) { EditReturn(viewModel, host) }
}

/** What the list has to show ([EditReturn.follow]), for as long as the screen is composed. */
@Composable
internal fun EditReturn?.sectionFor(fresh: EntriesSection, target: EditTarget?, busy: Boolean): EntriesSection {
    if (this == null) return fresh
    val shown = follow(fresh, target, busy)
    if (isClosing) {
        SideEffect { openAgain() }
        LaunchedEffect(this) { awaitEnd() }
    }
    return shown
}
