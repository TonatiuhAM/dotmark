package dev.tonatiuham.dotmark.spike

import android.content.Context
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.time.Instant
import java.util.Locale

/**
 * Pick recorder of the spike. Every choice goes three ways: logcat (tag SpikePick, "key=value"),
 * SharedPreferences "spike_picks" (latest value per key) and an appended line in picks.txt of the
 * app-specific external files dir (no permission needed). Values are spike choices only, no user data.
 */
object Picks {
    const val TAG = "SpikePick"
    private const val PREFS = "spike_picks"
    private const val FILE = "picks.txt"

    /** Exactly the section 7 keys of the research document contract (plan 01-02). */
    val SESSION_KEYS: List<String> = listOf(
        "spring.rail", "spring.sheet", "spring.reflow", "spring.press", "spring.reduced",
        "press.scale", "press.brighten", "motion.overscroll", "reduceMotion.systemScale",
        "haptic.check", "haptic.swipeThreshold", "haptic.migrate", "haptic.ritualDecision", "haptic.silent",
        "glass.blur.rail", "glass.blur.sheet", "glass.tint.dark", "glass.tint.light",
        "glass.rim.style", "glass.rim.top", "glass.rim.side", "glass.rim.width", "glass.noise", "glass.parity",
        "radius.chip", "radius.row", "radius.surface", "radius.sheet",
        "comentarios.espaciado", "comentarios.tipografia",
    )

    /** Observed or free-text keys are not required to close the session. */
    private val OPTIONAL_KEYS = setOf(
        "reduceMotion.systemScale", "haptic.silent", "comentarios.espaciado", "comentarios.tipografia",
    )
    val REQUIRED_KEYS: List<String> = SESSION_KEYS.filter { it !in OPTIONAL_KEYS }

    /** Bumped on every write so composables that read picks recompose. */
    var version by mutableIntStateOf(0)
        private set

    fun record(context: Context, key: String, value: String) {
        Log.i(TAG, "$key=$value")
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(key, value).apply()
        appendLine(context, "${Instant.now()} $key=$value")
        version++
    }

    fun get(context: Context, key: String): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(key, null)

    fun reset(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        Log.i(TAG, "reset")
        appendLine(context, "${Instant.now()} reset")
        version++
    }

    private fun appendLine(context: Context, line: String) {
        try {
            val dir = context.getExternalFilesDir(null) ?: return
            File(dir, FILE).appendText(line + "\n")
        } catch (e: java.io.IOException) {
            Log.w(TAG, "picks.txt no escrito: ${e.message}")
        }
    }
}

/** Decimal comma, as the research document writes numbers. */
fun fmt(value: Float, decimals: Int = 1): String =
    String.format(Locale.forLanguageTag("es-ES"), "%.${decimals}f", value)

/** Horizontal row of selectable chips; the caller keeps the selection state. */
@Composable
fun ChoiceChips(options: List<String>, selected: String, enabled: Boolean = true, onSelect: (String) -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                enabled = enabled,
                onClick = { onSelect(option) },
                label = { Text(option) },
            )
        }
    }
}

/** "Elegir" button used next to every candidate. */
@Composable
fun PickButton(onClick: () -> Unit, label: String = "Elegir", enabled: Boolean = true) {
    OutlinedButton(onClick = onClick, enabled = enabled, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) { Text(label) }
}

/** Shows the latest stored pick of a key under a control (recomposes when picks change). */
@Composable
fun PickedLabel(key: String) {
    val ctx = LocalContext.current
    @Suppress("UNUSED_VARIABLE") val v = Picks.version
    Text(
        "$key: ${Picks.get(ctx, key) ?: "— sin elegir"}",
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 12.sp,
    )
}

/** Last scene: every session key with its stored value; missing required keys in Yellow. */
@Composable
fun SceneResumen() {
    val ctx = LocalContext.current
    @Suppress("UNUSED_VARIABLE") val v = Picks.version
    val scheme = MaterialTheme.colorScheme
    val warning = androidx.compose.ui.graphics.Color(0xFFF9E2AF)
    Column(
        Modifier
            .fillMaxSize()
            .background(scheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("Resumen de elecciones", style = MaterialTheme.typography.titleLarge, color = scheme.onBackground)
        val missing = Picks.REQUIRED_KEYS.count { Picks.get(ctx, it) == null }
        Text(
            if (missing == 0) "Todas las claves obligatorias tienen elección." else "Faltan $missing claves obligatorias.",
            color = if (missing == 0) scheme.onBackground else warning,
        )
        Picks.SESSION_KEYS.forEach { key ->
            val value = Picks.get(ctx, key)
            val required = key in Picks.REQUIRED_KEYS
            val color = when {
                value != null -> scheme.onBackground
                required -> warning
                else -> scheme.onSurfaceVariant
            }
            Column(Modifier.fillMaxWidth()) {
                Text(key, color = scheme.onSurfaceVariant, fontSize = 12.sp)
                Text(value ?: "— sin elegir", color = color, fontSize = 15.sp)
            }
        }
        Button(onClick = { Picks.reset(ctx) }, modifier = Modifier.fillMaxWidth()) { Text("Borrar elecciones") }
    }
}
