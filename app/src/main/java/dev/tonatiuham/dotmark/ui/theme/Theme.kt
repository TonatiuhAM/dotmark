package dev.tonatiuham.dotmark.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

// RED skeleton: replaced in the GREEN commit.
@Composable
fun DotmarkTheme(content: @Composable () -> Unit) {
    MaterialTheme(typography = DotmarkTypography, content = content)
}
