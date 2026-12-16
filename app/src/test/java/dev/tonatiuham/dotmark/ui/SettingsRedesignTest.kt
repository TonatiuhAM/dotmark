package dev.tonatiuham.dotmark.ui

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_SHOW_NOTES_TAG
import org.junit.Assert.assertFalse
import org.robolectric.RuntimeEnvironment
import androidx.compose.ui.unit.toSize
import dev.tonatiuham.dotmark.data.RecentFile
import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.domain.settings.AppSettings
import dev.tonatiuham.dotmark.domain.settings.NotificationKind
import dev.tonatiuham.dotmark.domain.settings.ThemeMode
import dev.tonatiuham.dotmark.ui.nav.PillSlot
import dev.tonatiuham.dotmark.ui.settings.Dimmed
import dev.tonatiuham.dotmark.ui.settings.RecentHighlight
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_CARD_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_NOTIFICATION_TIME_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_RECENTS_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_RECENT_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_REMOVE_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_STEP_DOWN_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_STEP_UP_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_STEP_VALUE_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_THEME_TAG
import dev.tonatiuham.dotmark.ui.settings.SETTINGS_THEME_TAG_PREFIX
import dev.tonatiuham.dotmark.ui.settings.SettingsCallbacks
import dev.tonatiuham.dotmark.ui.settings.SettingsCard
import dev.tonatiuham.dotmark.ui.settings.SettingsScreen
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import dev.tonatiuham.dotmark.ui.theme.LocalDotmarkColors
import dev.tonatiuham.dotmark.ui.theme.color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The settings in glass cards (spec 15 section 4.1, ADR-245), the screen on its own: the six cards in the order of the mockup,
 * the back arrow, the highlight of the active recent, the remove button of an unavailable one, the theme pill, the stepper,
 * the dimmed time, the amber notice, the storage button by its state, the one column on a wide window and the soft change
 * of the accent. What is stored and how is not theirs: the callbacks only record what was asked.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class SettingsRedesignTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var settings by mutableStateOf(AppSettings())
    private var activePath by mutableStateOf<String?>(null)
    private var recents by mutableStateOf(emptyList<RecentFile>())
    private var storageGranted by mutableStateOf(true)
    private var blocked by mutableStateOf(false)

    private val accents = mutableListOf<Color>()
    private var backs = 0

    private fun show(callbacks: SettingsCallbacks = SettingsCallbacks()) {
        rule.setContent {
            DotmarkTheme(themeMode = ThemeMode.DARK, accent = settings.accent) {
                // Registered before the screen: the back of the system reaches it when nothing in the screen is open.
                BackHandler { backs++ }
                SettingsScreen(
                    settings = settings,
                    activePath = activePath,
                    recentFiles = recents,
                    message = null,
                    storageGranted = storageGranted,
                    notificationsBlocked = blocked,
                    callbacks = callbacks,
                    overlays = {
                        // What the screen gives what it draws as the accent, frame by frame.
                        val accent = LocalDotmarkColors.current.accent
                        SideEffect { if (accents.lastOrNull() != accent) accents += accent }
                    },
                )
            }
        }
        rule.waitForIdle()
    }

    private fun set(change: () -> Unit) {
        rule.runOnUiThread(change)
        rule.waitForIdle()
    }

    private fun card(card: SettingsCard): SemanticsNodeInteraction = rule.onNodeWithTag(SETTINGS_CARD_TAG_PREFIX + card.name)

    /** Where a node is laid out, whole, whether or not the scroll shows it. */
    private fun SemanticsNodeInteraction.placed(): Rect = fetchSemanticsNode().let { Rect(it.positionInRoot, it.size.toSize()) }

    private fun text(text: String): SemanticsNodeInteraction = rule.onNodeWithText(text, useUnmergedTree = true)

    private fun config(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().config

    private fun isSelected(tag: String): Boolean? = config(tag).getOrNull(SemanticsProperties.Selected)

    private fun count(text: String): Int = rule.onAllNodesWithText(text).fetchSemanticsNodes().size

    @Test
    fun theSixCardsComeInTheOrderOfTheMockupAndEachHoldsItsOptions() {
        recents = listOf(RecentFile("/a/j.md", available = true))
        activePath = "/a/j.md"
        show()

        val cards = SettingsCard.entries.map { card(it).placed() }
        assertEquals("top to bottom in the order of the mockup", cards.map { it.top }.sorted(), cards.map { it.top })
        cards.zipWithNext().forEach { (above, below) -> assertTrue("cards do not overlap", above.bottom <= below.top) }
        val holds = mapOf(
            SettingsCard.FILE to listOf("Archivo activo", "Elegir otro"),
            SettingsCard.PREFERENCES to listOf("Modo zurdo", "Tema", "Claro", "Oscuro", "Automático"),
            SettingsCard.ACCENT to listOf("Color de acento"),
            SettingsCard.NOTIFICATIONS to listOf("Notificaciones", "Ritual de migración", "Revisión de la tarde", "Revisión de la noche"),
            SettingsCard.LISTS to listOf("Mostrar las notas de hoy en Pendientes", "Terminadas recientes en el home"),
            SettingsCard.STORAGE to listOf("Permiso de almacenamiento", "Concedido"),
        )
        holds.forEach { (card, texts) ->
            val box = cards[card.ordinal]
            texts.forEach { assertTrue("$it is in the card $card", box.contains(text(it).placed().center)) }
        }
    }

    /**
     * The row of «Mostrar las notas de hoy en Pendientes» at font scale 1.3 on the width of the outer screen (ADR-264 D-11): the
     * text may wrap, so the row grows in height and nothing is cut. Robolectric lays glyphs out about one pixel wide, so the
     * real wrap is checked on the device; what is fixed here is that the text is told to wrap and not to cut, and that it stays
     * in its card, clear of the switch.
     */
    @Test
    @Config(qualifiers = "w344dp-h891dp")
    fun theNotesRowLabelWrapsAndIsNeverCutAtFontScaleOnePointThreeOnTheOuterScreen() {
        RuntimeEnvironment.setFontScale(1.3f)
        show()
        val label = "Mostrar las notas de hoy en Pendientes"
        rule.onNodeWithText(label, useUnmergedTree = true).performScrollTo()
        rule.waitForIdle()

        val node = rule.onNodeWithText(label, useUnmergedTree = true).fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        val layout = results.first()
        for (line in 0 until layout.lineCount) assertFalse("line $line is not ellipsized", layout.isLineEllipsized(line))
        assertFalse("no line is cut at the bottom", layout.didOverflowHeight)
        assertEquals("it may wrap onto as many lines as it needs", Int.MAX_VALUE, layout.layoutInput.maxLines)
        assertTrue("it wraps instead of being cut", layout.layoutInput.softWrap && layout.layoutInput.overflow != TextOverflow.Ellipsis)
        assertEquals("at the font scale asked for", 1.3f, rule.density.fontScale, 0.001f)
        val box = card(SettingsCard.LISTS).placed()
        assertTrue("the label is inside its card: ${node.boundsInRoot} in $box", node.boundsInRoot.left >= box.left && node.boundsInRoot.right <= box.right)
        val row = rule.onNodeWithTag(SETTINGS_SHOW_NOTES_TAG).placed()
        assertTrue("the label ends before the 50 dp switch at the end of the row", node.boundsInRoot.right <= row.right - rule.density.run { 50.dp.toPx() })
        assertTrue("the row holds the whole label", node.boundsInRoot.bottom <= row.bottom + 0.5f && node.boundsInRoot.top >= row.top - 0.5f)
    }

    @Test
    fun theBackArrowIsReadAtrasAndDoesWhatTheBackOfTheSystemDoes() {
        show()

        val arrow = rule.onNodeWithContentDescription("Atrás")
        assertEquals(Role.Button, arrow.fetchSemanticsNode().config[SemanticsProperties.Role])
        arrow.performClick()
        rule.waitForIdle()

        assertEquals("one back, as the system's", 1, backs)
    }

    @Test
    fun theActiveRecentIsTheSelectedOneAndTheHighlightFollowsTheActiveFile() {
        recents = listOf(RecentFile("/a/uno.md", available = true), RecentFile("/a/dos.md", available = true), RecentFile("/a/ido.md", available = false))
        activePath = "/a/uno.md"
        show()

        assertEquals(true, isSelected(SETTINGS_RECENT_TAG_PREFIX + "/a/uno.md"))
        assertEquals(false, isSelected(SETTINGS_RECENT_TAG_PREFIX + "/a/dos.md"))
        assertEquals("/a/uno.md", config(SETTINGS_RECENTS_TAG).getOrNull(RecentHighlight))

        set { activePath = "/a/dos.md" }

        assertEquals(false, isSelected(SETTINGS_RECENT_TAG_PREFIX + "/a/uno.md"))
        assertEquals(true, isSelected(SETTINGS_RECENT_TAG_PREFIX + "/a/dos.md"))
        assertEquals("the highlight goes to the new active file", "/a/dos.md", config(SETTINGS_RECENTS_TAG).getOrNull(RecentHighlight))
        assertNull("an unavailable one has no option to choose", isSelected(SETTINGS_RECENT_TAG_PREFIX + "/a/ido.md"))
        rule.onNodeWithTag(SETTINGS_RECENT_TAG_PREFIX + "/a/ido.md").assertHasNoClickAction()
    }

    @Test
    fun anUnavailableRecentHasASmallRemoveButtonReadQuitarWithItsPathAndNoText() {
        val removed = mutableListOf<String>()
        recents = listOf(RecentFile("/a/ido.md", available = false), RecentFile("/a/aqui.md", available = true))
        show(SettingsCallbacks(onRemoveRecent = { removed += it }))

        assertEquals("the button has no text", 0, count("Quitar"))
        val remove = rule.onNodeWithTag(SETTINGS_REMOVE_TAG_PREFIX + "/a/ido.md")
        assertEquals(listOf("Quitar /a/ido.md"), remove.fetchSemanticsNode().config[SemanticsProperties.ContentDescription])
        remove.performScrollTo().performClick()

        assertEquals("it forgets that one, as «Quitar» did", listOf("/a/ido.md"), removed)
    }

    @Test
    fun theThemePillGoesToTheChosenThemeAndFollowsItsChange() {
        settings = AppSettings(themeMode = ThemeMode.DARK)
        show()

        assertEquals("on Oscuro", 1, config(SETTINGS_THEME_TAG).getOrNull(PillSlot))
        assertEquals(true, isSelected(SETTINGS_THEME_TAG_PREFIX + "DARK"))

        set { settings = settings.copy(themeMode = ThemeMode.LIGHT) }
        assertEquals("on Claro", 0, config(SETTINGS_THEME_TAG).getOrNull(PillSlot))
        assertEquals(true, isSelected(SETTINGS_THEME_TAG_PREFIX + "LIGHT"))
        assertEquals(false, isSelected(SETTINGS_THEME_TAG_PREFIX + "DARK"))

        set { settings = settings.copy(themeMode = ThemeMode.AUTOMATIC) }
        assertEquals("on Automático", 2, config(SETTINGS_THEME_TAG).getOrNull(PillSlot))
    }

    /** The numbers the value of the stepper draws now, in the unmerged tree. */
    private fun shownNumbers(): List<String> = rule.onAllNodes(
        hasAnyAncestor(hasTestTag(SETTINGS_STEP_VALUE_TAG)) and androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(SemanticsProperties.Text),
        useUnmergedTree = true,
    ).fetchSemanticsNodes().map { node -> node.config[SemanticsProperties.Text].joinToString { it.text } }

    @Test
    fun eachEndDisablesItsButtonAndTheNumberChangesWithAShortAnimation() {
        settings = AppSettings(recentDoneCount = 0)
        show()
        rule.onNodeWithTag(SETTINGS_STEP_DOWN_TAG).assertIsNotEnabled()
        rule.onNodeWithTag(SETTINGS_STEP_UP_TAG).assertIsEnabled()

        set { settings = settings.copy(recentDoneCount = 20) }
        rule.onNodeWithTag(SETTINGS_STEP_DOWN_TAG).assertIsEnabled()
        rule.onNodeWithTag(SETTINGS_STEP_UP_TAG).assertIsNotEnabled()

        set { settings = settings.copy(recentDoneCount = 5) }
        rule.onNodeWithTag(SETTINGS_STEP_DOWN_TAG).assertIsEnabled()
        rule.onNodeWithTag(SETTINGS_STEP_UP_TAG).assertIsEnabled()

        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { settings = settings.copy(recentDoneCount = 6) }
        repeat(3) {
            rule.waitForIdle()
            rule.mainClock.advanceTimeByFrame()
        }
        assertEquals("on its way, the number that goes and the one that comes", setOf("5", "6"), shownNumbers().toSet())
        rule.mainClock.advanceTimeBy(1_000)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals("then only the new one", listOf("6"), shownNumbers())
    }

    @Test
    fun theTimeOfANotificationThatIsOffLooksDimmed() {
        settings = AppSettings().let { s ->
            s.copy(notifications = s.notifications.map { if (it.kind == NotificationKind.AFTERNOON) it.copy(enabled = false) else it })
        }
        show()

        assertEquals(true, config(SETTINGS_NOTIFICATION_TIME_TAG_PREFIX + "AFTERNOON").getOrNull(Dimmed))
        assertEquals(false, config(SETTINGS_NOTIFICATION_TIME_TAG_PREFIX + "RITUAL").getOrNull(Dimmed))
        rule.onNodeWithTag(SETTINGS_NOTIFICATION_TIME_TAG_PREFIX + "AFTERNOON").assertHasClickAction()
    }

    @Test
    fun theAmberNoticeIsInTheNotificationsCardOnlyWhileTheyAreOffInTheSystem() {
        var granted = 0
        blocked = true
        show(SettingsCallbacks(onGrantNotifications = { granted++ }))

        val notice = text("Las notificaciones están desactivadas en el sistema.")
        assertTrue("in the card", card(SettingsCard.NOTIFICATIONS).placed().contains(notice.placed().center))
        rule.onNodeWithText("Conceder").performScrollTo().performClick()
        assertEquals(1, granted)

        set { blocked = false }
        assertEquals("with the permission it is gone", 0, count("Las notificaciones están desactivadas en el sistema."))
        assertEquals(0, count("Conceder"))
    }

    @Test
    fun theStorageCardShowsItsChipAndConcederAccesoOrAdministrarByTheState() {
        var opened = 0
        storageGranted = false
        show(SettingsCallbacks(onGrantStorage = { opened++ }))

        assertTrue(card(SettingsCard.STORAGE).placed().contains(text("No concedido").placed().center))
        assertEquals(0, count("Administrar"))
        rule.onNodeWithText("Conceder acceso").performScrollTo().performClick()
        assertEquals(1, opened)

        set { storageGranted = true }
        assertTrue(card(SettingsCard.STORAGE).placed().contains(text("Concedido").placed().center))
        assertEquals("granted, it is no longer offered", 0, count("Conceder acceso"))
        rule.onNodeWithText("Administrar").performScrollTo().performClick()
        assertEquals("the same screen of the system", 2, opened)
    }

    @Test
    @Config(qualifiers = "w933dp-h704dp")
    fun onAWideWindowTheCardsAreOneColumnOfAtMost600DpInTheMiddle() {
        show()
        val window = rule.onRoot().fetchSemanticsNode().boundsInRoot
        val most = 600f * rule.density.density

        SettingsCard.entries.forEach {
            val placed = card(it).placed()
            assertTrue("$it: at most 600 dp wide, ${placed.width}", placed.width <= most + 1f)
            assertEquals("$it: in the middle", window.center.x, placed.center.x, 1f)
        }
    }

    @Test
    fun aNewAccentIsSeenWithASoftChangeOfColour() {
        show()
        accents.clear()

        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { settings = settings.copy(accent = Accent.TEAL) }
        repeat(20) {
            rule.waitForIdle()
            rule.mainClock.advanceTimeByFrame()
        }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()

        val between = accents.filter { it != Accent.MAUVE.color() && it != Accent.TEAL.color() }
        assertTrue("the colour passes through others on its way, $accents", between.isNotEmpty())
        assertEquals("and ends on the new accent", Accent.TEAL.color(), accents.last())
    }
}
