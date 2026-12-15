package dev.tonatiuham.dotmark

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dev.tonatiuham.dotmark.ui.AppRoot
import dev.tonatiuham.dotmark.ui.AppViewModel
import dev.tonatiuham.dotmark.ui.theme.DotmarkTheme
import dev.tonatiuham.dotmark.ui.theme.applySplashTheme
import dev.tonatiuham.dotmark.widget.toWidgetRequest
import dev.tonatiuham.dotmark.widget.withoutWidgetRequest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val container get() = (application as DotmarkApp).container
    private val viewModel: AppViewModel by viewModels { AppViewModel.factory(container) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // A recreation (fold, unfold, process death) gets the same intent again: only a fresh launch hands it over (T-06-13).
        if (savedInstanceState == null) handOver(intent)
        keepSplashTheme()
        setContent {
            // The stored theme and accent re-theme the whole app as soon as they change (spec 15 section 3, SET-02).
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            DotmarkTheme(themeMode = settings.themeMode, accent = settings.accent) {
                AppRoot(viewModel)
            }
        }
    }

    /**
     * Keeps the splash screen of the next starts on the stored theme (ADR-263). It reads the store itself: the view model's
     * settings are the defaults until the first read, which would give Android the wrong theme for a moment.
     */
    private fun keepSplashTheme() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                container.preferences.settings().map { it.themeMode }.distinctUntilChanged().collect { applySplashTheme(it) }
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
