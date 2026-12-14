package dev.tonatiuham.dotmark.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.testing.unit.hasTextEqualTo
import dev.tonatiuham.dotmark.domain.UseCaseFixture
import dev.tonatiuham.dotmark.domain.dayHeading
import dev.tonatiuham.dotmark.domain.projection.WidgetTasks
import dev.tonatiuham.dotmark.domain.settings.AppSettings
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * The widget's Glance content over a real repository's Loaded model (spec 12 §2, ADR-258): the text of every widget row
 * is shown, and no subtask, no done task and no note. Synthetic journal in a temp folder only.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TasksWidgetContentTest {
    @get:Rule val folder = TemporaryFolder()

    private fun d(day: Int): String = dayHeading(LocalDate.of(2026, 12, day))

    @Test
    fun theContentOfALoadedModelShowsEveryWidgetRowAndNoSubtaskOrDoneTask() {
        val fixture = UseCaseFixture(
            folder,
            listOf(
                "# 2026", "",
                d(1), "- [ ] primera", "- [x] terminada", "\t- [ ] sub de la terminada",
                d(2), "- [ ] segunda", "\t- [ ] subtarea de la segunda", "- nota del día",
            ),
        )
        val snapshot = WidgetTasks.contentOf(fixture.repository.state.value, showNotes = true)

        runGlanceAppWidgetUnitTest {
            setContext(RuntimeEnvironment.getApplication())
            setAppWidgetSize(DpSize(180.dp, 110.dp))
            provideComposable { WidgetContent(snapshot, AppSettings()) }

            for (text in listOf("segunda", "primera")) onNode(hasTextEqualTo(text)).assertExists()
            for (text in listOf("subtarea de la segunda", "terminada", "sub de la terminada", "nota del día")) {
                onNode(hasTextEqualTo(text)).assertDoesNotExist()
            }
        }
    }
}
