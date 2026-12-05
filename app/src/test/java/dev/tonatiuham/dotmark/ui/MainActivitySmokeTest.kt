package dev.tonatiuham.dotmark.ui

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import dev.tonatiuham.dotmark.DotmarkApp
import dev.tonatiuham.dotmark.MainActivity
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Launches the real [MainActivity] over the empty DataStore of the Robolectric sandbox (no journal anywhere): with no
 * stored active file the repository publishes `NoFile` (the first-use screen), and the container owned by [DotmarkApp]
 * survives a recreation. The sandbox cannot model the all-files access, so [NoAllFilesAccessEnvironment] answers it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], shadows = [NoAllFilesAccessEnvironment::class])
class MainActivitySmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun showsNoFile() = composeRule.onAllNodesWithText("Antes de empezar").fetchSemanticsNodes().isNotEmpty()

    @Test
    fun launchShowsNoFileAndRecreationKeepsTheContainer() {
        composeRule.waitUntil(5_000) { showsNoFile() }
        val container = (composeRule.activity.application as DotmarkApp).container

        composeRule.activityRule.scenario.recreate()

        composeRule.waitUntil(5_000) { showsNoFile() }
        assertSame(container, (composeRule.activity.application as DotmarkApp).container)
    }
}
