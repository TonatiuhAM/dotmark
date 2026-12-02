package dev.tonatiuham.dotmark.spike

import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * One candidate constant. [fallback] is what androidx HapticFeedbackConstantsCompat maps an API 34 constant to
 * on API 31 to 33 (RESEARCH section 4); null for constants that already exist at API 30 or lower.
 */
private data class HapticCandidate(val name: String, val api: Int, val constant: Int, val fallback: Int? = null)

private val CONFIRM = HapticCandidate("CONFIRM", 30, HapticFeedbackConstants.CONFIRM)
private val TOGGLE_ON = HapticCandidate("TOGGLE_ON", 34, HapticFeedbackConstants.TOGGLE_ON, HapticFeedbackConstants.CONTEXT_CLICK)
private val CONTEXT_CLICK = HapticCandidate("CONTEXT_CLICK", 23, HapticFeedbackConstants.CONTEXT_CLICK)
private val CLOCK_TICK = HapticCandidate("CLOCK_TICK", 21, HapticFeedbackConstants.CLOCK_TICK)
private val KEYBOARD_TAP = HapticCandidate("KEYBOARD_TAP", 8, HapticFeedbackConstants.KEYBOARD_TAP)
private val GESTURE_THRESHOLD_ACTIVATE = HapticCandidate(
    "GESTURE_THRESHOLD_ACTIVATE", 34, HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE, HapticFeedbackConstants.CONTEXT_CLICK,
)
private val SEGMENT_TICK = HapticCandidate("SEGMENT_TICK", 34, HapticFeedbackConstants.SEGMENT_TICK, HapticFeedbackConstants.CONTEXT_CLICK)
private val GESTURE_END = HapticCandidate("GESTURE_END", 30, HapticFeedbackConstants.GESTURE_END)
private val REJECT = HapticCandidate("REJECT", 30, HapticFeedbackConstants.REJECT)

/** Exactly the four ADR-069 moments; no other moment is offered (extra ideas live in the research doc). */
private data class HapticMoment(val title: String, val key: String, val candidates: List<HapticCandidate>)

private val MOMENTS = listOf(
    HapticMoment("Marcar", "haptic.check", listOf(CONFIRM, TOGGLE_ON, CONTEXT_CLICK, CLOCK_TICK, KEYBOARD_TAP)),
    HapticMoment("Umbral del swipe", "haptic.swipeThreshold", listOf(GESTURE_THRESHOLD_ACTIVATE, SEGMENT_TICK, CLOCK_TICK, CONTEXT_CLICK)),
    HapticMoment("Migrar", "haptic.migrate", listOf(CONFIRM, GESTURE_END, CONTEXT_CLICK)),
    HapticMoment("Decisión del ritual", "haptic.ritualDecision", listOf(CONFIRM, CONTEXT_CLICK, SEGMENT_TICK, REJECT)),
)

private fun View.perform(c: HapticCandidate) {
    // API 34 constants only on API 34+; below that the androidx fallback is what the app would do.
    val constant = if (Build.VERSION.SDK_INT >= c.api) c.constant else (c.fallback ?: c.constant)
    performHapticFeedback(constant)
}

@Composable
fun SceneHaptics() {
    val ctx = LocalContext.current
    val view = LocalView.current
    val scheme = MaterialTheme.colorScheme
    val silent = remember { mutableStateListOf<String>() }
    val touchFeedbackOn = Settings.System.getInt(ctx.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 1

    Column(
        Modifier
            .fillMaxSize()
            .background(scheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Hápticos", style = MaterialTheme.typography.titleLarge, color = scheme.onBackground)
        Text(
            "Respuesta táctil del sistema: ${if (touchFeedbackOn) "activada" else "DESACTIVADA (actívala para esta prueba)"}",
            color = if (touchFeedbackOn) scheme.onBackground else androidx.compose.ui.graphics.Color(0xFFF9E2AF),
        )
        Text(
            "Solo los cuatro momentos de ADR-069. Elige por tacto; marca \"No vibra\" si una constante no se siente.",
            color = scheme.onSurfaceVariant,
            fontSize = 13.sp,
        )
        MOMENTS.forEach { moment ->
            Text(moment.title, style = MaterialTheme.typography.titleMedium, color = scheme.onBackground)
            moment.candidates.forEach { c ->
                val silentKey = "${moment.key}/${c.name}"
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { view.perform(c) },
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) { Text("Probar") }
                        Text("${c.name} (API ${c.api})", color = scheme.onBackground, modifier = Modifier.weight(1f))
                        PickButton({ Picks.record(ctx, moment.key, c.name) })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (c.fallback != null) {
                            Button(
                                onClick = { view.performHapticFeedback(c.fallback) },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                            ) { Text("Probar alternativa API 31–33") }
                        }
                        Switch(
                            checked = silentKey in silent,
                            onCheckedChange = {
                                if (it) silent.add(silentKey) else silent.remove(silentKey)
                                Picks.record(ctx, "haptic.silent", silent.joinToString(",").ifEmpty { "(ninguna)" })
                            },
                        )
                        Text("No vibra", color = scheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                }
            }
            PickedLabel(moment.key)
        }
        PickedLabel("haptic.silent")
    }
}
