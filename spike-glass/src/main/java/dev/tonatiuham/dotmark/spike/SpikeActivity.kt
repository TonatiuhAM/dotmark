package dev.tonatiuham.dotmark.spike

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Spike palette: Catppuccin Mocha (.spec/01-design.md 4.1) and Latte neutrals (4.3) with Mocha accents. */
object SpikeColors {
    val MochaBase = Color(0xFF1E1E2E)
    val MochaMantle = Color(0xFF181825)
    val MochaCrust = Color(0xFF11111B)
    val MochaSurface0 = Color(0xFF313244)
    val MochaSurface1 = Color(0xFF45475A)
    val MochaSurface2 = Color(0xFF585B70)
    val MochaOverlay1 = Color(0xFF7F849C)
    val MochaText = Color(0xFFCDD6F4)
    val MochaSubtext0 = Color(0xFFA6ADC8)
    val Mauve = Color(0xFFCBA6F7)

    val LatteBase = Color(0xFFEFF1F5)
    val LatteMantle = Color(0xFFE6E9EF)
    val LatteCrust = Color(0xFFDCE0E8)
    val LatteText = Color(0xFF4C4F69)
    val LatteSubtext0 = Color(0xFF6C6F85)
    val LatteOverlay1 = Color(0xFF8C8FA1)
}

/** Extras of the activity; every value is clamped and unknown input falls back to the default (T-01-01). */
data class SpikeArgs(
    val scene: String = "menu",
    val backend: String = "haze",
    val railBlurDp: Int = 20,
    val sheetBlurDp: Int = 28,
    val noise: Float = 0f,
    val seconds: Int = 20,
    val warmupMs: Int = 3000,
) {
    companion object {
        private val scenes = setOf("menu", "blur", "springs", "haptics", "look", "resumen")
        private val backends = setOf("none", "haze", "native")

        @Suppress("DEPRECATION")
        private fun Bundle.number(key: String): Double? = when (val v = get(key)) {
            is Number -> v.toDouble()
            is String -> v.toDoubleOrNull()
            else -> null
        }

        @Suppress("DEPRECATION")
        private fun Bundle.text(key: String): String? = get(key) as? String

        fun from(intent: Intent?): SpikeArgs {
            val d = SpikeArgs()
            val extras = intent?.extras ?: return d
            val sceneRaw = extras.text("scene")
            val backendRaw = extras.text("backend")
            return SpikeArgs(
                scene = if (sceneRaw != null && sceneRaw in scenes) sceneRaw else d.scene,
                backend = if (backendRaw != null && backendRaw in backends) backendRaw else d.backend,
                railBlurDp = extras.number("railBlurDp")?.toInt()?.coerceIn(0, 64) ?: d.railBlurDp,
                sheetBlurDp = extras.number("sheetBlurDp")?.toInt()?.coerceIn(0, 64) ?: d.sheetBlurDp,
                noise = extras.number("noise")?.toFloat()?.takeIf { it.isFinite() }?.coerceIn(0f, 0.5f) ?: d.noise,
                seconds = extras.number("seconds")?.toInt()?.coerceIn(5, 120) ?: d.seconds,
                warmupMs = extras.number("warmupMs")?.toInt()?.coerceIn(0, 10000) ?: d.warmupMs,
            )
        }
    }
}

@Composable
fun SpikeTheme(dark: Boolean, content: @Composable () -> Unit) {
    val scheme = if (dark) {
        darkColorScheme(
            primary = SpikeColors.Mauve,
            background = SpikeColors.MochaBase,
            surface = SpikeColors.MochaBase,
            surfaceVariant = SpikeColors.MochaSurface0,
            onBackground = SpikeColors.MochaText,
            onSurface = SpikeColors.MochaText,
            onSurfaceVariant = SpikeColors.MochaSubtext0,
            outline = SpikeColors.MochaOverlay1,
        )
    } else {
        lightColorScheme(
            primary = SpikeColors.Mauve,
            background = SpikeColors.LatteBase,
            surface = SpikeColors.LatteBase,
            surfaceVariant = SpikeColors.LatteMantle,
            onBackground = SpikeColors.LatteText,
            onSurface = SpikeColors.LatteText,
            onSurfaceVariant = SpikeColors.LatteSubtext0,
            outline = SpikeColors.LatteOverlay1,
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

class SpikeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initial = SpikeArgs.from(intent)
        setContent {
            val dark = isSystemInDarkTheme()
            var args by remember { mutableStateOf(initial) }
            // Back from a feel scene returns to the menu (the blur scene keeps the default behaviour).
            BackHandler(enabled = args.scene != "menu" && args.scene != "blur") { args = SpikeArgs() }
            SpikeTheme(dark) {
                when (args.scene) {
                    "blur" -> SceneBlur(args)
                    "springs" -> SceneSprings()
                    "haptics" -> SceneHaptics()
                    "look" -> SceneLook()
                    "resumen" -> SceneResumen()
                    else -> SpikeMenu(onPick = { args = it })
                }
            }
        }
    }
}

@Composable
fun SpikeMenu(onPick: (SpikeArgs) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("dotmark spike", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
        Text("Blur (medición)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
        listOf("none", "haze", "native").forEach { backend ->
            Button(
                onClick = { onPick(SpikeArgs(scene = "blur", backend = backend)) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Blur: $backend") }
        }
        MenuEntry("Springs y overscroll", "springs", onPick)
        MenuEntry("Hápticos", "haptics", onPick)
        MenuEntry("Vidrio y muestra", "look", onPick)
        MenuEntry("Resumen de elecciones", "resumen", onPick)
    }
}

@Composable
private fun MenuEntry(label: String, scene: String, onPick: (SpikeArgs) -> Unit) {
    Button(onClick = { onPick(SpikeArgs(scene = scene)) }, modifier = Modifier.fillMaxWidth()) { Text(label) }
}
