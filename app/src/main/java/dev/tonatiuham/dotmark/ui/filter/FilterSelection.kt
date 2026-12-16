package dev.tonatiuham.dotmark.ui.filter

import dev.tonatiuham.dotmark.domain.projection.DayFilter
import dev.tonatiuham.dotmark.domain.tags.Combiner
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import java.util.Locale

internal fun String.normalized(): String = uppercase(Locale.ROOT)

/**
 * What the user has chosen in the filter (spec 09 section 3.3): the [included] tags, the [excluded] ones, the [combiner] of
 * the included ones and the group mode [grouped]. The one implementation of the filter's toggling rules, shared by the
 * filter sheet and the inline filter of the sidebar (spec 17 section 3.3, ADR-224), so both give the same filter for the
 * same choices. A tag is in at most one of the two areas: choosing it in one takes it out of the other, and choosing it
 * again unselects it. Tags are held uppercased (`Locale.ROOT`), the form the chips use. The day [days] is one more value of the
 * selection that the tags never touch, and that choosing a day never touches them (ADR-264 D-05); there is at most one, so
 * choosing another replaces it and choosing the same one again removes it. [toFilter] is the tags only.
 */
internal data class FilterSelection(
    val included: List<String> = emptyList(),
    val excluded: List<String> = emptyList(),
    val combiner: Combiner = Combiner.AND,
    val grouped: Boolean = false,
    val days: DayFilter? = null,
) {
    /** [tag] under "Incluir": added (and taken out of "Excluir") when it was not included, removed when it was. */
    fun toggleInclude(tag: String): FilterSelection {
        val name = tag.normalized()
        return if (name in included) {
            copy(included = included - name)
        } else {
            copy(included = included + name, excluded = excluded - name)
        }
    }

    /** [tag] under "Excluir": the mirror of [toggleInclude]. */
    fun toggleExclude(tag: String): FilterSelection {
        val name = tag.normalized()
        return if (name in excluded) {
            copy(excluded = excluded - name)
        } else {
            copy(excluded = excluded + name, included = included - name)
        }
    }

    fun withCombiner(combiner: Combiner): FilterSelection = copy(combiner = combiner)

    fun withGrouped(grouped: Boolean): FilterSelection = copy(grouped = grouped)

    /** [day] as the day of the selection: the one already chosen is removed (as a tag chip is), another one replaces it. */
    fun chooseDay(day: DayFilter): FilterSelection = copy(days = day.takeIf { it != days })

    /** [day] as the day of the selection, whatever there was: what the calendar and «Quitar día» give (null removes it). */
    fun withDay(day: DayFilter?): FilterSelection = copy(days = day)

    /**
     * The filter of this selection over the tags of the file, [available], in their order (ADR-151): a chosen tag that is no
     * longer in [available] is not applied (spec 09 section 6). The group mode is [grouped].
     */
    fun toFilter(available: List<String>): TagFilter {
        val tags = available.map { it.normalized() }
        return TagFilter(
            included = tags.filter { it in included }.toSet(),
            combiner = combiner,
            excluded = tags.filter { it in excluded }.toSet(),
        )
    }

    companion object {
        /** The selection a filter and a group mode start from, with their tags uppercased as the chips show them. */
        fun from(filter: TagFilter, grouped: Boolean, days: DayFilter? = null): FilterSelection = FilterSelection(
            included = filter.included.map { it.normalized() },
            excluded = filter.excluded.map { it.normalized() },
            combiner = filter.combiner,
            grouped = grouped,
            days = days,
        )
    }
}
