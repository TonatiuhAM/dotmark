package dev.tonatiuham.dotmark.ui.settings

import dev.tonatiuham.dotmark.domain.settings.Accent
import dev.tonatiuham.dotmark.ui.theme.dotmarkColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * The dial of the time picker uses neutral roles only (user decision on point 78 of plan 04-17): the UI-SPEC list of uses
 * of the accent is closed and does not name the time dial, so neither the accent nor its content color may reach it.
 */
class TimePickerRolesTest {
    private fun allColors(roles: TimePickerRoles) = listOf(
        roles.dial,
        roles.dialUnselectedContent,
        roles.dialSelectedContent,
        roles.selector,
        roles.timeSelectorSelectedContainer,
        roles.timeSelectorSelectedContent,
        roles.timeSelectorUnselectedContainer,
        roles.timeSelectorUnselectedContent,
    )

    @Test
    fun noRoleOfTheDialIsTheAccentForAnyAccentOrTheme() {
        for (dark in listOf(true, false)) {
            for (accent in Accent.entries) {
                val colors = dotmarkColors(dark, accent)
                val roles = timePickerRoles(colors)
                assertFalse("$accent dark=$dark uses the accent", colors.accent in allColors(roles))
            }
        }
    }

    @Test
    fun theDialUsesTheNeutralRolesSurfaceTextPrimaryAndSelection() {
        for (dark in listOf(true, false)) {
            val colors = dotmarkColors(dark, Accent.MAUVE)
            val roles = timePickerRoles(colors)
            assertEquals(colors.surface, roles.dial)
            assertEquals(colors.textPrimary, roles.dialUnselectedContent)
            assertEquals(colors.textPrimary, roles.dialSelectedContent)
            assertEquals(colors.selection, roles.selector)
            assertEquals(colors.selection, roles.timeSelectorSelectedContainer)
            assertEquals(colors.textPrimary, roles.timeSelectorSelectedContent)
            assertEquals(colors.surface, roles.timeSelectorUnselectedContainer)
            assertEquals(colors.textPrimary, roles.timeSelectorUnselectedContent)
        }
    }
}
