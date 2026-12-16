package dev.tonatiuham.dotmark.ui.filter

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.projection.MonthGroup
import dev.tonatiuham.dotmark.domain.projection.dayFilterFromText
import dev.tonatiuham.dotmark.domain.projection.dayFilterToText
import dev.tonatiuham.dotmark.domain.tags.Combiner
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.layout.ThumbSide
import dev.tonatiuham.dotmark.ui.morph.MorphKey
import dev.tonatiuham.dotmark.ui.morph.MorphKind
import dev.tonatiuham.dotmark.ui.morph.MorphSurface
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.morph.morphOption
import dev.tonatiuham.dotmark.ui.morph.rememberMorphAnchor
import dev.tonatiuham.dotmark.ui.morph.sheetScroll
import dev.tonatiuham.dotmark.ui.sheets.ConfirmButton
import dev.tonatiuham.dotmark.ui.theme.Spacing
import java.time.LocalDate

/** Test tags of the sheet: one per tag chip and area (prefix plus the tag), the group switch and the confirm button. */
internal const val FILTER_INCLUDE_TAG_PREFIX = "filterInclude:"
internal const val FILTER_EXCLUDE_TAG_PREFIX = "filterExclude:"
internal const val FILTER_GROUP_TAG = "filterGroup"
internal const val FILTER_APPLY_TAG = "filterApply"

/** Labels of the sheet (UI-SPEC "Copywriting Contract": filter labels, ADR-153) and of its two combiner segments. */
internal const val LABEL_INCLUDE = "Incluir"
internal const val LABEL_EXCLUDE = "Excluir"
internal const val LABEL_GROUP = "Agrupar por tag"
internal const val LABEL_COMBINER_AND = "Y (todos)"
internal const val LABEL_COMBINER_OR = "O (alguno)"
internal const val APPLY_FILTER_LABEL = "Aplicar filtro"

/** The filter is 320 dp wide at most (spec 18 section 3.4). */
private val FilterMaxWidth = 320.dp

/**
 * The filter (spec 09 section 3.3, UI-SPEC "Tags and filter"): the Filtros circle, grown into a glass popover beside it
 * (spec 18 section 3.4, [MorphSurface]), with an "Incluir" area (the tags of the file as selectable chips and the Y / O
 * segmented control), an "Excluir" area, the "Agrupar por tag" switch and the single accent button "Aplicar filtro"
 * (ADR-153). It grows from the [thumbSide] towards the content, 320 dp wide at most, and scrolls inside when it does not
 * fit. Nothing is applied until its button: [onApply] then receives the filter built from the selection and the group mode,
 * and the owner closes the filter. A tag is in at most one of the two areas: choosing it in one takes it out of the other,
 * and choosing it again unselects it.
 *
 * [available] are the tags of the file, in the order they are shown (ADR-151); the selection starts from [current] and
 * [grouped]. A tag of [current] that is no longer in [available] is neither shown nor applied (spec 09 section 6).
 * The selection survives a configuration change and is kept while [id] is the same: another one is another opening, which
 * starts again, and [onReopen] puts back the one that is closing. The options are the shared [FilterOptions] and every
 * choice follows the rules of [FilterSelection], the same ones as the inline filter of the sidebar (spec 17 section 3.3,
 * ADR-224).
 *
 * With [showDays] the sheet also offers the day part, first (ADR-264 P-2), and [days] is the day the selection starts from;
 * [onApply] then reports it with the tags and the group mode, null when no day is chosen. The day is part of the draft, so a
 * fold keeps it. A list shows it, a day opened from «Fechas» does not (D-20). [today] and [entryDays] (the days of the file that
 * have any entry, newest month first) are what the calendar of the day part needs, and have no default so that no caller falls
 * back to another clock than the app's.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TagFilterSheet(
    available: List<String>,
    current: TagFilter,
    grouped: Boolean,
    tagColor: (String) -> Color,
    onApply: (TagFilter, DayFilter?, Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    thumbSide: ThumbSide = ThumbSide.End,
    id: Long = 0,
    onReopen: () -> Unit = {},
    days: DayFilter? = null,
    showDays: Boolean = false,
    today: LocalDate,
    entryDays: List<MonthGroup>,
) {
    val draft = key(id) { rememberDraft(FilterSelection.from(current, grouped, days.takeIf { showDays })) }
    var selection by draft
    val anchor = rememberMorphAnchor(MorphKey.Filter, visible, thumbSide, FilterMaxWidth)
    MorphSurface(
        key = MorphKey.Filter,
        open = visible,
        kind = MorphKind.Anchored(anchor.place),
        title = APPLY_FILTER_LABEL,
        onDismiss = onDismiss,
        modifier = modifier.then(anchor.box),
        onReopen = onReopen,
    ) {
        // With reduce motion the scroll that shows the calendar is immediate, as the unfolding has no size change (ADR-106).
        val spec = if (LocalReduceMotion.current) ImmediateBringIntoView else LocalBringIntoViewSpec.current
        CompositionLocalProvider(LocalBringIntoViewSpec provides spec) {
        Column(Modifier.sheetScroll(rememberScrollState())) {
            FilterOptions(
                available = available,
                selection = selection,
                tagColor = tagColor,
                // Every choice goes through the shared rules of FilterSelection, the same ones as the inline filter (ADR-224).
                onChange = { selection = it },
                includeTagPrefix = FILTER_INCLUDE_TAG_PREFIX,
                excludeTagPrefix = FILTER_EXCLUDE_TAG_PREFIX,
                groupTag = FILTER_GROUP_TAG,
                dayBlock = if (showDays) {
                    {
                        // Under the id of the opening, as the draft is: a new opening starts folded and with nothing pending.
                        key(id) {
                            DayFilterBlock(
                                days = selection.days,
                                onChange = { selection = selection.chooseDay(it) },
                                onSet = { selection = selection.withDay(it) },
                                today = today,
                                entryDays = entryDays,
                                tagPrefix = FILTER_DAY_TAG_PREFIX,
                                bringIntoView = true,
                            )
                        }
                    }
                } else {
                    null
                },
            )
            ConfirmButton(
                label = APPLY_FILTER_LABEL,
                enabled = true,
                // Reads the saved selection itself, so a tap right after a choice applies that choice.
                onClick = { onApply(draft.value.toFilter(available), draft.value.days.takeIf { showDays }, draft.value.grouped) },
                modifier = Modifier.morphOption(if (showDays) FILTER_BLOCKS + 1 else FILTER_BLOCKS).padding(top = Spacing.lg),
                buttonModifier = Modifier.testTag(FILTER_APPLY_TAG),
            )
        }
        }
    }
}

/** A scroll to bring something into view that takes no time: what reduce motion asks for. */
@OptIn(ExperimentalFoundationApi::class)
private object ImmediateBringIntoView : BringIntoViewSpec {
    override val scrollAnimationSpec: AnimationSpec<Float> = snap()
}

/** What is chosen in one opening of the filter, which starts from [start]; a fold keeps it. */
@Composable
private fun rememberDraft(start: FilterSelection): MutableState<FilterSelection> =
    rememberSaveable(stateSaver = SelectionSaver) { mutableStateOf(start) }

internal val SelectionSaver = listSaver<FilterSelection, Any>(
    // The day is saved as its text, "" for none: a saver holds strings and numbers only (ADR-264 T-06.1-05).
    save = { listOf(ArrayList(it.included), ArrayList(it.excluded), it.combiner.name, it.grouped, it.days?.let(::dayFilterToText) ?: "") },
    // A selection saved before the day existed has four values: it restores with no day.
    restore = { saved ->
        FilterSelection(
            tags(saved[0]), tags(saved[1]), Combiner.valueOf(saved[2] as String), saved[3] as Boolean,
            (saved.getOrNull(4) as? String)?.let(::dayFilterFromText),
        )
    },
)

private fun tags(saved: Any): List<String> = (saved as List<*>).map { it as String }
