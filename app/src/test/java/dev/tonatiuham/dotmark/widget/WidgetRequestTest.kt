package dev.tonatiuham.dotmark.widget

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import dev.tonatiuham.dotmark.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The intent contract between the widget and [MainActivity] (research Pattern 3, T-06-12): an explicit component, one fixed
 * action, the kind and the row key as extras only, no data URI, and the flags that reach the instance already open.
 * Parsing is lenient: [MainActivity] is exported, so any intent can arrive, and anything unexpected is no request.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WidgetRequestTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private val all = listOf(WidgetRequest.Create, WidgetRequest.Task("2026-12-01|3"), WidgetRequest.Pending, WidgetRequest.Open)

    @Test
    fun everyRequestGoesThroughItsIntentAndBack() {
        for (request in all) assertEquals(request, request.toIntent(context).toWidgetRequest())
    }

    @Test
    fun theIntentNamesMainActivityWithTheFixedActionTheFlagsAndNoData() {
        val flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        for (request in all) {
            val intent = request.toIntent(context)
            assertEquals(ComponentName(context, MainActivity::class.java), intent.component)
            assertEquals(WIDGET_REQUEST_ACTION, intent.action)
            assertEquals("$request flags", flags, intent.flags and flags)
            assertNull("$request has no data", intent.data)
        }
    }

    @Test
    fun onlyTheKeyTravelsAndItTravelsInTheExtras() {
        val intent = WidgetRequest.Task("k").toIntent(context)
        assertEquals("k", intent.getStringExtra(EXTRA_ROW_KEY))
        assertEquals("the action is the fixed one", WIDGET_REQUEST_ACTION, intent.action)
        assertNull(intent.dataString)
        assertTrue("only the kind and the key", intent.extras?.keySet() == setOf(EXTRA_REQUEST_KIND, EXTRA_ROW_KEY))
    }

    @Test
    fun aKeyWithABarAnEmojiAndSpacesRoundTrips() {
        val request = WidgetRequest.Task("2026-12-01 | día 🎉|3 a b")
        assertEquals(request, request.toIntent(context).toWidgetRequest())
    }

    @Test
    fun aLauncherIntentIsNoRequest() {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setClass(context, MainActivity::class.java)
        assertNull(launcher.toWidgetRequest())
    }

    @Test
    fun anUnknownKindIsNoRequest() {
        val intent = WidgetRequest.Create.toIntent(context).putExtra(EXTRA_REQUEST_KIND, "DELETE_EVERYTHING")
        assertNull(intent.toWidgetRequest())
    }

    @Test
    fun aTaskWithNoKeyIsNoRequest() {
        val intent = WidgetRequest.Task("k").toIntent(context)
        intent.removeExtra(EXTRA_ROW_KEY)
        assertNull(intent.toWidgetRequest())
        assertNull(WidgetRequest.Task("k").toIntent(context).putExtra(EXTRA_ROW_KEY, "").toWidgetRequest())
    }

    @Test
    fun anEmptyIntentIsNoRequest() {
        assertNull(Intent().toWidgetRequest())
        assertNull(Intent(WIDGET_REQUEST_ACTION).toWidgetRequest())
    }

    @Test
    fun aKindOfAnotherTypeIsNoRequest() {
        val intent = Intent(WIDGET_REQUEST_ACTION).setClass(context, MainActivity::class.java).putExtra(EXTRA_REQUEST_KIND, 7)
        assertNull(intent.toWidgetRequest())
    }

    /** What the activity keeps after handing a request over: the same intent without it, so it is handled once (T-06-13). */
    @Test
    fun theIntentWithoutTheRequestIsNoRequest() {
        for (request in all) {
            val intent = request.toIntent(context)
            val kept = intent.withoutWidgetRequest()
            assertNull(kept.toWidgetRequest())
            assertEquals(intent.component, kept.component)
            assertEquals("the original is unchanged", request, intent.toWidgetRequest())
        }
    }
}
