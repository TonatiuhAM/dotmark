package dev.tonatiuham.dotmark.ui.sheets

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import dev.tonatiuham.dotmark.domain.isValidTagName
import dev.tonatiuham.dotmark.ui.components.PillGap
import dev.tonatiuham.dotmark.ui.components.TagPill
import dev.tonatiuham.dotmark.ui.components.TagPillKind
import dev.tonatiuham.dotmark.ui.components.pillWidth
import dev.tonatiuham.dotmark.ui.morph.MorphEnd
import dev.tonatiuham.dotmark.ui.morph.morphElement
import dev.tonatiuham.dotmark.ui.morph.morphTag
import dev.tonatiuham.dotmark.ui.motion.LocalReduceMotion
import dev.tonatiuham.dotmark.ui.motion.MotionTokens
import dev.tonatiuham.dotmark.ui.motion.Springs
import dev.tonatiuham.dotmark.ui.motion.motionSpring
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.Spacing
import java.util.Locale

/** Test tags of the tag field and of the row of pills under it. */
internal const val TAG_FIELD_TAG = "tagInput"
internal const val TAG_ROW_TAG = "tagRow"

/** Placeholder of the tag field (UI-SPEC "Composer placeholders, tags field"). */
internal const val TAG_FIELD_PLACEHOLDER = "Tags"

/**
 * The inline error of the tag field when a tag that was tried has characters core does not accept, or the text is only a
 * tag prefix (ADR-160; the wording is that of spec 07 section 3).
 */
internal const val TAG_ERROR_TEXT = "Los tags solo admiten letras A-Z sin acentos, dígitos y _."

/** Test tag of the inline error of the tag field. */
internal const val TAG_ERROR_TAG = "tagError"

/** The colors of the text fields of the sheets: no accent, which is reserved (UI-SPEC "Color", accent list). */
@Composable
internal fun sheetTextFieldColors(): TextFieldColors {
    val colors = LocalDotmarkColors.current
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedBorderColor = colors.textSecondary,
        unfocusedBorderColor = colors.overlay,
        errorBorderColor = colors.error,
        cursorColor = colors.textPrimary,
        errorCursorColor = colors.error,
        focusedPlaceholderColor = colors.textSecondary,
        unfocusedPlaceholderColor = colors.textSecondary,
        errorTextColor = colors.textPrimary,
        errorPlaceholderColor = colors.textSecondary,
        errorSupportingTextColor = colors.error,
    )
}

/**
 * The tag field of the composer and the edit sheet (spec 06 section 3.4.1, ADR-239): the input where a tag is searched or a
 * new one is typed and, right under it, one row of pills that scrolls sideways: the tags that are [chosen], as they were
 * assigned, and then the others of the file ([suggestions]). Typing leaves those that start with it, or, when there are none
 * and it is a valid name, a pill that creates it. A tag is committed with a space or Enter, or by tapping a pill; it is
 * shown and kept uppercase. With no pill there is no row.
 *
 * The state is hoisted: [chosen] are the committed tags, [pending] the text being typed, which is not a tag until it is
 * committed (ADR-243). The "Listo" of the keyboard commits it too, and hides the keyboard. Characters core does not accept
 * are never removed in silence (ADR-160): a word that is not a valid tag is not committed and stays in the input, with the
 * error under it until something else is typed. [error], when set, is what keeps the sheet from confirming, shown there too.
 *
 * The pills of the chosen tags travel with the [morph] they are in (spec 18 section 3.3). The panel "Crear" gives the input
 * its own [colors] and a [leadingIcon] (spec 07 section 4.1).
 */
@Composable
fun TagField(
    chosen: List<String>,
    pending: String,
    suggestions: List<String>,
    onChosenChange: (List<String>) -> Unit,
    onPendingChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    morph: MorphEnd? = null,
    colors: TextFieldColors = sheetTextFieldColors(),
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val row = rememberLazyListState()

    /** Commits the valid [names] in order on top of [chosen]; a name already chosen is not added twice. */
    fun commit(names: List<String>) {
        var next = chosen
        names.filter(::isValidTagName).map { it.uppercase(Locale.ROOT) }.forEach { tag -> if (tag !in next) next = next + tag }
        if (next != chosen) onChosenChange(next)
    }

    /** The last name that was tried and refused. */
    var refused by rememberSaveable { mutableStateOf("") }
    SideEffect { if (refused != pending) refused = "" }

    /** Leaves [text] in the input after trying to commit it. */
    fun refuse(text: String) {
        refused = text
        onPendingChange(text)
    }

    /** What is typed becomes a tag, if it is a valid one. */
    fun commitPending() {
        if (isValidTagName(pending)) {
            commit(listOf(pending))
            onPendingChange("")
        } else {
            refuse(pending)
        }
    }

    Column(modifier.fillMaxWidth()) {
        val message = error ?: TAG_ERROR_TEXT.takeIf { refused.isNotEmpty() && refused == pending }
        OutlinedTextField(
            value = pending,
            onValueChange = { typed ->
                if (typed != pending) row.requestScrollToItem(0)
                if (typed.none(Char::isWhitespace)) {
                    onPendingChange(typed)
                } else {
                    // A space (or a pasted list) ends a tag: every complete word is committed, the last stays typed. From
                    // the first word that is not a valid tag on, nothing is committed and the words stay in the input.
                    val words = typed.split(Regex("\\s+"))
                    val firstInvalid = words.dropLast(1).indexOfFirst { !isValidTagName(it) && it.isNotEmpty() }
                    if (firstInvalid < 0) {
                        commit(words.dropLast(1))
                        onPendingChange(words.last())
                    } else {
                        commit(words.take(firstInvalid))
                        refuse(words.drop(firstInvalid).joinToString(""))
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag(TAG_FIELD_TAG)
                .onPreviewKeyEvent { event ->
                    if (event.key == Key.Enter || event.key == Key.NumPadEnter) {
                        // Taken here, both ways, so the field never turns it into "Listo".
                        if (event.type == KeyEventType.KeyDown) commitPending()
                        true
                    } else {
                        false
                    }
                },
            placeholder = { Text(TAG_FIELD_PLACEHOLDER, style = MaterialTheme.typography.bodyLarge) },
            leadingIcon = leadingIcon,
            textStyle = MaterialTheme.typography.bodyLarge,
            singleLine = true,
            isError = message != null,
            supportingText = message?.let {
                { Text(it, modifier = Modifier.testTag(TAG_ERROR_TAG), style = MaterialTheme.typography.bodySmall) }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    commitPending()
                    defaultKeyboardAction(ImeAction.Done)
                },
            ),
            shape = MaterialTheme.shapes.medium,
            colors = colors,
        )
        val pills = pillsOf(chosen, suggestions, typed = pending)
        if (pills.isNotEmpty()) {
            TagRow(
                pills = pills,
                state = row,
                onTap = { pill ->
                    // The row stays where it is, and does not follow the pill it had first to its new place.
                    row.requestScrollToItem(row.firstVisibleItemIndex, row.firstVisibleItemScrollOffset)
                    if (pill.kind == TagPillKind.ASSIGNED) {
                        onChosenChange(chosen.filterNot { it.equals(pill.name, ignoreCase = true) })
                    } else {
                        commit(listOf(pill.name))
                        onPendingChange("")
                    }
                },
                modifier = Modifier.padding(top = Spacing.xs),
                morph = morph,
            )
        }
    }
}

/** One pill of the row. */
private data class Pill(val name: String, val kind: TagPillKind) {
    /** Its identity in the row: a tag is one, on either side and whatever its capitals; the one that creates is the other. */
    val key: String get() = if (kind == TagPillKind.NEW) "" else name
}

/** The pills there are with [typed] in the field, in the order of the row (spec 06 section 3.4.1 point 3). */
private fun pillsOf(chosen: List<String>, suggestions: List<String>, typed: String): List<Pill> {
    val assigned = chosen.map { it.uppercase(Locale.ROOT) }.distinct()
    val available = suggestions.map { it.uppercase(Locale.ROOT) }.distinct() - assigned.toSet()
    val found = assigned.map { Pill(it, TagPillKind.ASSIGNED) } + available.map { Pill(it, TagPillKind.AVAILABLE) }
    val left = found.filter { it.name.startsWith(typed, ignoreCase = true) }
    return if (left.isEmpty() && isValidTagName(typed)) listOf(Pill(typed, TagPillKind.NEW)) else left
}

/** The [pills] on one line that scrolls sideways, where one that changes place moves to it. */
@Composable
private fun TagRow(
    pills: List<Pill>,
    state: LazyListState,
    onTap: (Pill) -> Unit,
    modifier: Modifier,
    morph: MorphEnd?,
) {
    val reduce = LocalReduceMotion.current
    val fade = tween<Float>(if (reduce) MotionTokens.FADE_REDUCED_MS else MotionTokens.FADE_MS)
    val move = if (reduce) null else motionSpring<IntOffset>(Springs.bouncy)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val fitting = if (morph == null) 0 else rememberFitting(pills, constraints.maxWidth)
        LazyRow(
            modifier = Modifier.fillMaxWidth().testTag(TAG_ROW_TAG),
            state = state,
            horizontalArrangement = Arrangement.spacedBy(PillGap),
        ) {
            itemsIndexed(pills, key = { _, pill -> pill.key }) { i, pill ->
                val travels = pill.kind == TagPillKind.ASSIGNED && state.isInSight(pill.key, atFirst = i < fitting)
                TagPill(
                    name = pill.name,
                    kind = pill.kind,
                    onClick = { onTap(pill) },
                    modifier = Modifier.animateItem(fadeInSpec = fade, placementSpec = move, fadeOutSpec = fade),
                    face = Modifier.morphElement(morph.takeIf { travels }, morphTag(pill.name)),
                )
            }
        }
    }
}

/**
 * Whether the whole of the item [key] is in the visible part of the row: one that is not, or that is only composed for
 * later, is not an end of any flight (spec 18 section 3.3 point 2). Before the first layout, [atFirst].
 */
@Composable
private fun LazyListState.isInSight(key: Any, atFirst: Boolean): Boolean {
    val inSight by remember(this, key, atFirst) {
        derivedStateOf {
            val row = layoutInfo
            if (row.visibleItemsInfo.isEmpty()) return@derivedStateOf atFirst
            row.visibleItemsInfo.any {
                it.key == key && it.offset >= row.viewportStartOffset && it.offset + it.size <= row.viewportEndOffset
            }
        }
    }
    return inSight
}

/**
 * How many of the [pills] are whole in a row [room] wide that is at its start. The flight of a panel that opens begins with
 * the first layout of its row, so which ones it takes has to be known before that.
 */
@Composable
private fun rememberFitting(pills: List<Pill>, room: Int): Int {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelMedium
    val density = LocalDensity.current
    return remember(pills, room, measurer, style, density) {
        with(density) {
            var end = -PillGap.roundToPx()
            pills.takeWhile { pill ->
                end += PillGap.roundToPx() + pillWidth(measurer.measure(pill.name, style, maxLines = 1, softWrap = false).size.width)
                end <= room
            }.size
        }
    }
}
