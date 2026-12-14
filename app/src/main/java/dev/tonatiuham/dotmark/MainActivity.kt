package dev.tonatiuham.dotmark

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tonatiuham.dotmark.ui.AppRoot
import dev.tonatiuham.dotmark.ui.AppViewModel
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import dev.tonatiuham.dotmark.widget.toWidgetRequest
import dev.tonatiuham.dotmark.widget.withoutWidgetRequest

class MainActivity : ComponentActivity() {
    private val viewModel: AppViewModel by viewModels {
        AppViewModel.factory((application as DotmarkApp).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // A recreation (fold, unfold, process death) gets the same intent again: only a fresh launch hands it over (T-06-13).
        if (savedInstanceState == null) handOver(intent)
        setContent {
            // The stored theme and accent re-theme the whole app as soon as they change (spec 15 section 3, SET-02).
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            DotmarkTheme(themeMode = settings.themeMode, accent = settings.accent) {
                AppRoot(viewModel)
            }
        }
    }

    /** A widget tap while the app is open reaches this instance (CLEAR_TOP and SINGLE_TOP, research Pattern 3). */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handOver(intent)
    }

    /**
     * Hands the widget request of [intent], if it carries one, to the view model, and keeps the intent without it, so it is
     * handled once (T-06-13). Any other intent (the launcher's) changes nothing.
     */
    private fun handOver(intent: Intent) {
        val request = intent.toWidgetRequest() ?: return
        setIntent(intent.withoutWidgetRequest())
        viewModel.onWidgetRequest(request)
    }
}
