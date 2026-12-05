package dev.tonatiuham.dotmark

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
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
            DotmarkTheme {
                AppRoot(viewModel)
            }
        }
    }
}
