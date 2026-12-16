package dev.tonatiuham.dotmark.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import dev.tonatiuham.dotmark.core.action.ActionKind
import dev.tonatiuham.dotmark.core.action.AttemptedAction
import dev.tonatiuham.dotmark.core.action.DiscardInfo
import dev.tonatiuham.dotmark.core.action.DiscardReason
import dev.tonatiuham.dotmark.core.model.TaskState
import dev.tonatiuham.dotmark.domain.HeadingFixPreview
import dev.tonatiuham.dotmark.domain.modelOf
import dev.tonatiuham.dotmark.domain.projection.EntryRow
import dev.tonatiuham.dotmark.domain.projection.FormatProblem
import dev.tonatiuham.dotmark.domain.projection.FormatProblemList
import dev.tonatiuham.dotmark.domain.projection.ListScreen
import dev.tonatiuham.dotmark.domain.projection.ProblemKind
import dev.tonatiuham.dotmark.domain.projection.RowKind
import dev.tonatiuham.dotmark.domain.tags.TagFilter
import dev.tonatiuham.dotmark.ui.components.DiscardPanel
import dev.tonatiuham.dotmark.ui.filter.TagFilterSheet
import dev.tonatiuham.dotmark.ui.layout.ThumbSide
import dev.tonatiuham.dotmark.ui.nav.MorePopover
import dev.tonatiuham.dotmark.ui.settings.TimePickerSheet
import dev.tonatiuham.dotmark.ui.sheets.ComposerMode
import dev.tonatiuham.dotmark.ui.sheets.DeleteConfirm
import dev.tonatiuham.dotmark.ui.sheets.EditSheet
import dev.tonatiuham.dotmark.ui.sheets.EntryComposer
import dev.tonatiuham.dotmark.ui.sheets.FormatProblemsList
import dev.tonatiuham.dotmark.ui.sheets.HeadingFixConfirm
import dev.tonatiuham.dotmark.ui.sheets.MalformedFixSheet
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime

/**
 * WR-08, ADR-180: each sheet, the "Más" popover and the "Ver qué pasó" panel announce themselves with the visible name
 * the UI-SPEC already gives them (`paneTitle`), so a screen reader says what opened.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PaneTitlesTest {
    @get:Rule val rule = createComposeRule()

    private fun hasPaneTitle(title: String) = SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, title)

    /** A button whose click label is "Cerrar": the scrim (the panel's own close button has no click label). */
    private val isCloseScrim = SemanticsMatcher("is a scrim button labelled Cerrar") {
        it.config.getOrNull(SemanticsProperties.Role) == Role.Button &&
            it.config.getOrNull(SemanticsActions.OnClick)?.label == "Cerrar"
    }

    private fun assertOnePane(title: String) = rule.onAllNodes(hasPaneTitle(title)).assertCountEquals(1)

    private val date = LocalDate.of(2026, 12, 1)

    private fun row(kind: RowKind) = EntryRow("k", 3, 0, kind, "llamar", emptyList(), date, isContext = false, firstLevel = true)

    private fun editSheet(kind: RowKind) {
        rule.setContent {
            DotmarkTheme {
                EditSheet(
                    row = row(kind),
                    suggestions = emptyList(),
                    busy = false,
                    canMakeChild = true,
                    onSave = { _, _ -> },
                    onAddChild = { _, _, _ -> },
                    onConvert = { _, _ -> },
                    onFixHoist = {},
                    onFixChild = {},
                    onDelete = {},
                    onDismiss = {},
                )
            }
        }
    }

    @Test
    fun theComposerIsAnnouncedWithTheLabelOfItsConfirmButtonAndFollowsTheSwitch() {
        rule.setContent {
            DotmarkTheme {
                EntryComposer(mode = ComposerMode.NEW, suggestions = emptyList(), busy = false, onConfirm = { _, _, _ -> }, onDismiss = {})
            }
        }
        assertOnePane("Agregar tarea")

        rule.onNode(hasText("Nota") and isSelectable()).performClick()

        assertOnePane("Agregar nota")
        rule.onAllNodes(hasPaneTitle("Agregar tarea")).assertCountEquals(0)
    }

    @Test
    fun theEditSheetIsAnnouncedAsGuardarCambios() {
        editSheet(RowKind.Task(TaskState.PENDING))
        assertOnePane("Guardar cambios")
    }

    @Test
    fun theEditSheetOfAMalformedEntryIsAnnouncedAsCorregir() {
        editSheet(RowKind.Malformed)
        assertOnePane("Corregir")
    }

    @Test
    fun theConfirmationOfADeleteIsAnnouncedAsBorrar() {
        rule.setContent { DotmarkTheme { DeleteConfirm(isNote = false, children = 2, busy = false, onConfirm = {}, onCancel = {}) } }
        assertOnePane("Borrar")
    }

    @Test
    fun theMalformedFixSheetIsAnnouncedAsCorregir() {
        rule.setContent { DotmarkTheme { MalformedFixSheet(canMakeChild = true, busy = false, onHoist = {}, onChild = {}, onDismiss = {}) } }
        assertOnePane("Corregir")
    }

    @Test
    fun theHeadingFixConfirmationIsAnnouncedAsCorregirEncabezado() {
        rule.setContent {
            DotmarkTheme {
                HeadingFixConfirm(preview = HeadingFixPreview.Ready("## 1.dic.mar", "## 01.Dic.Mar"), busy = false, onConfirm = {}, onCancel = {})
            }
        }
        assertOnePane("Corregir encabezado")
    }

    @Test
    fun theHeadingFixConfirmationIsAnnouncedTheSameWhenTheHeadingCannotBeFixed() {
        rule.setContent {
            DotmarkTheme {
                HeadingFixConfirm(preview = HeadingFixPreview.CannotFix("UNREADABLE_MONTH"), busy = false, onConfirm = {}, onCancel = {})
            }
        }
        assertOnePane("Corregir encabezado")
    }

    @Test
    fun theFormatListIsAnnouncedAsProblemasDeFormato() {
        val model = modelOf("# 2026\n\n## 01.Dic.Mar\n- [ ] a\n")
        val problems = FormatProblemList(model, listOf(FormatProblem(index = 0, kind = ProblemKind.HEADING, text = "## problema")))
        rule.setContent { DotmarkTheme { FormatProblemsList(problems = problems, onFix = {}, onDismiss = {}) } }
        assertOnePane("Problemas de formato")
    }

    @Test
    fun theFilterSheetIsAnnouncedAsAplicarFiltro() {
        rule.setContent {
            DotmarkTheme {
                TagFilterSheet(
                    available = listOf("CASA"),
                    current = TagFilter(),
                    grouped = false,
                    tagColor = { Color.Magenta },
                    onApply = { _, _, _ -> },
                    onDismiss = {},
                    today = java.time.LocalDate.of(2026, 12, 15),
                    entryDays = emptyList(),
                )
            }
        }
        assertOnePane("Aplicar filtro")
    }

    @Test
    fun theTimePickerSheetIsAnnouncedAsGuardarHora() {
        rule.setContent { DotmarkTheme { TimePickerSheet(initial = LocalTime.of(19, 0), onConfirm = {}, onDismiss = {}) } }
        assertOnePane("Guardar hora")
    }

    @Test
    fun theMorePopoverIsAnnouncedAsMas() {
        // Spec 17 §4.5: the popover's spoken title is the name of the button that opens it.
        rule.setContent {
            DotmarkTheme {
                MorePopover(
                    visible = true,
                    shown = Screen.Entries(ListScreen.PENDIENTES),
                    ritualDoneToday = false,
                    ritualEnabled = true,
                    thumbSide = ThumbSide.End,
                    onSelect = {},
                    onRitual = {},
                    onDismiss = {},
                )
            }
        }
        assertOnePane("Más")
        rule.onAllNodes(isCloseScrim).assertCountEquals(1)
    }

    @Test
    fun theDiscardPanelIsAnnouncedAsVerQuePaso() {
        val info = DiscardInfo(
            attempted = AttemptedAction(ActionKind.CANCEL, "- [ ] reciente"),
            lineBefore = listOf("- [ ] reciente"),
            lineNow = listOf("- [ ] otra"),
            reason = DiscardReason.TARGET_CHANGED,
        )
        rule.setContent { DotmarkTheme { Box { DiscardPanel(info = info, onClose = {}) } } }
        assertOnePane("Ver qué pasó")
        rule.onAllNodes(isCloseScrim).assertCountEquals(1)
    }
}
