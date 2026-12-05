package dev.tonatiuham.dotmark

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

class MainActivity : ComponentActivity() {
    private val viewModel: AppViewModel by viewModels {
        AppViewModel.factory((application as DotmarkApp).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // The stored theme and accent re-theme the whole app as soon as they change (spec 15 section 3, SET-02).
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            DotmarkTheme(themeMode = settings.themeMode, accent = settings.accent) {
                AppRoot(viewModel)
            }
        }
    }
}
