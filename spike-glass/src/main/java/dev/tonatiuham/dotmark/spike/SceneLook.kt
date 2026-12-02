package dev.tonatiuham.dotmark.spike

import android.util.Log
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

private const val TYPE_TAG = "SpikeType"

/** Everything the control panel changes; one instance per scene. */
private class LookState {
    var dark by mutableStateOf(true)
    var backend by mutableStateOf("haze")
    var railBlur by mutableIntStateOf(20)
    var sheetBlur by mutableIntStateOf(28)
    var tintDark by mutableFloatStateOf(0.72f)
    var tintLight by mutableFloatStateOf(0.80f)
    var rimStyle by mutableStateOf(RimStyle.Vertical)
    var rimTop by mutableFloatStateOf(0.35f)
    var rimSide by mutableFloatStateOf(0.10f)
    var rimWidth by mutableFloatStateOf(1f)
    var noise by mutableFloatStateOf(0f)
    var chipPill by mutableStateOf(true)
    var radiusRow by mutableIntStateOf(12)
    var radiusSurface by mutableIntStateOf(16)
    var radiusSheet by mutableIntStateOf(28)

    val tint: Float get() = if (dark) tintDark else tintLight
    val chipShape: Shape get() = if (chipPill) RoundedCornerShape(percent = 50) else RoundedCornerShape(8.dp)
    val rowShape: Shape get() = RoundedCornerShape(radiusRow.dp)
    val rim: RimParams get() = RimParams(rimStyle, rimTop, rimSide, rimWidth.dp)
}

// WCAG 2.x relative luminance and contrast ratio (RESEARCH "Contrast check", D-14).
private fun lin(c: Float): Float = if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
private fun luminance(c: Color): Float = 0.2126f * lin(c.red) + 0.7152f * lin(c.green) + 0.0722f * lin(c.blue)
private fun contrast(a: Color, b: Color): Float {
    val la = luminance(a)
    val lb = luminance(b)
    return (max(la, lb) + 0.05f) / (min(la, lb) + 0.05f)
}
private fun over(tint: Color, alpha: Float, backdrop: Color): Color = Color(
    tint.red * alpha + backdrop.red * (1f - alpha),
    tint.green * alpha + backdrop.green * (1f - alpha),
    tint.blue * alpha + backdrop.blue * (1f - alpha),
    1f,
)

private val WARNING = Color(0xFFF9E2AF)
private val accents = listOf(
    Color(0xFFCBA6F7), Color(0xFF89B4FA), Color(0xFFA6E3A1), Color(0xFFF9E2AF), Color(0xFFFAB387), Color(0xFFF38BA8),
)
private val words = listOf(
    "comprar", "leche", "llamar", "dentista", "revisar", "informe", "pagar", "recibo", "preparar", "reunión",
    "escribir", "correo", "arreglar", "bicicleta", "reservar", "mesa", "estudiar", "capítulo", "sacar", "basura",
)
private val tagNames = listOf("TRABAJO", "CASA", "SALUD", "FINANZAS")

private data class LookRowData(val text: String, val tags: List<String>, val date: String, val done: Boolean)

private fun lookRows(count: Int): List<LookRowData> {
    val rnd = Random(3)
    return List(count) {
        val text = List(2 + rnd.nextInt(6)) { words[rnd.nextInt(words.size)] }.joinToString(" ")
            .replaceFirstChar { c -> c.uppercase() }
        LookRowData(
            text,
            List(rnd.nextInt(3)) { tagNames[rnd.nextInt(tagNames.size)] }.distinct(),
            "0${1 + rnd.nextInt(9)}.Dic.Mar",
            rnd.nextInt(4) == 0,
        )
    }
}

/** TaskRow-like row (spec 01 section 7): 24 dp circle in a 48 dp target, entry, tags, original date. */
@Composable
private fun SampleRow(row: LookRowData, state: LookState, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .background(scheme.surfaceVariant.copy(alpha = 0.5f), state.rowShape)
            .padding(end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .then(
                        if (row.done) Modifier.background(SpikeColors.Mauve)
                        else Modifier.border(2.dp, scheme.outline, CircleShape),
                    ),
            )
        }
        Column(Modifier.padding(start = 8.dp, top = 4.dp, bottom = 4.dp)) {
            Text(row.text, style = MaterialTheme.typography.bodyLarge, color = scheme.onBackground, maxLines = 2)
            if (row.tags.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 4.dp)) {
                    row.tags.forEach { tag ->
                        val accent = accents[tagNames.indexOf(tag) % accents.size]
                        Text(
                            tag,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                            modifier = Modifier
                                .clip(state.chipShape)
                                .background(accent.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Text(
                row.date,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
fun SceneLook() {
    val state = remember { LookState() }
    var tab by remember { mutableStateOf("Vidrio") }
    var panelOpen by remember { mutableStateOf(true) }
    val ctx = LocalContext.current

    // RESEARCH A6: print the compiled Material 3 baseline once so the doc quotes real numbers.
    LaunchedEffect(Unit) {
        val t = Typography()
        listOf(
            "displayLarge" to t.displayLarge, "displayMedium" to t.displayMedium, "displaySmall" to t.displaySmall,
            "headlineLarge" to t.headlineLarge, "headlineMedium" to t.headlineMedium, "headlineSmall" to t.headlineSmall,
            "titleLarge" to t.titleLarge, "titleMedium" to t.titleMedium, "titleSmall" to t.titleSmall,
            "bodyLarge" to t.bodyLarge, "bodyMedium" to t.bodyMedium, "bodySmall" to t.bodySmall,
            "labelLarge" to t.labelLarge, "labelMedium" to t.labelMedium, "labelSmall" to t.labelSmall,
        ).forEach { (name, s: TextStyle) ->
            Log.i(
                TYPE_TAG,
                "$name size=${s.fontSize.value}sp line=${s.lineHeight.value}sp " +
                    "weight=${s.fontWeight?.weight} tracking=${s.letterSpacing.value}sp",
            )
        }
    }

    SpikeTheme(state.dark) {
        val scheme = MaterialTheme.colorScheme
        Column(Modifier.fillMaxSize().background(scheme.background).statusBarsPadding()) {
            // Collapsible, non-glass control panel.
            Column(Modifier.fillMaxWidth().background(scheme.surfaceVariant).padding(horizontal = 12.dp, vertical = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChips(listOf("Vidrio", "Muestra de espaciado y tipografía"), tab) { tab = it }
                }
                OutlinedButton(onClick = { panelOpen = !panelOpen }) { Text(if (panelOpen) "Ocultar panel" else "Mostrar panel") }
                if (panelOpen) {
                    Column(
                        Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ControlPanel(state, glassControls = tab == "Vidrio", ctx = ctx)
                    }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (tab == "Vidrio") {
                    key(state.backend) { GlassStage(state) }
                } else {
                    SampleTab(state)
                }
            }
        }
    }
}

@Composable
private fun <T> Selector(
    label: String,
    key: String?,
    options: List<T>,
    selected: T,
    text: (T) -> String,
    enabled: Boolean = true,
    onSelect: (T) -> Unit,
) {
    val ctx = LocalContext.current
    Column {
        Text(if (key != null) "$label ($key)" else label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                ChoiceChips(options.map(text), text(selected), enabled) { s -> onSelect(options.first { text(it) == s }) }
            }
            if (key != null) PickButton({ Picks.record(ctx, key, text(selected)) }, enabled = enabled)
        }
    }
}

private fun dp1(v: Float): String = if (v % 1f == 0f) "${v.toInt()} dp" else "${fmt(v)} dp"

@Composable
private fun ControlPanel(state: LookState, glassControls: Boolean, ctx: android.content.Context) {
    Selector("Tema", null, listOf(true, false), state.dark, { if (it) "oscuro" else "claro" }) { state.dark = it }
    Selector("Radios", "radius.chip", listOf(true, false), state.chipPill, { if (it) "pill" else "8 dp" }) { state.chipPill = it }
    Selector("Radio fila", "radius.row", listOf(12, 16), state.radiusRow, { "$it dp" }) { state.radiusRow = it }
    Selector("Radio superficie", "radius.surface", listOf(16, 20), state.radiusSurface, { "$it dp" }) { state.radiusSurface = it }
    Selector("Radio hoja", "radius.sheet", listOf(24, 28), state.radiusSheet, { "$it dp" }) { state.radiusSheet = it }
    if (!glassControls) return
    Selector("Backend", null, listOf("haze", "native"), state.backend, { if (it == "haze") "haze" else "nativo" }) { state.backend = it }
    Selector("Blur riel", "glass.blur.rail", listOf(12, 20, 28, 40), state.railBlur, { "$it dp" }) { state.railBlur = it }
    Selector("Blur hoja", "glass.blur.sheet", listOf(20, 28, 40), state.sheetBlur, { "$it dp" }) { state.sheetBlur = it }
    Selector(
        "Tinte oscuro sobre Surface0", "glass.tint.dark", listOf(0.55f, 0.65f, 0.72f, 0.80f), state.tintDark,
        { fmt(it, 2) }, enabled = state.dark,
    ) { state.tintDark = it }
    Selector(
        "Tinte claro sobre Base de Latte", "glass.tint.light", listOf(0.65f, 0.72f, 0.80f, 0.88f), state.tintLight,
        { fmt(it, 2) }, enabled = !state.dark,
    ) { state.tintLight = it }
    Selector("Borde: degradado", "glass.rim.style", listOf(RimStyle.Vertical, RimStyle.Sweep), state.rimStyle,
        { if (it == RimStyle.Vertical) "vertical" else "sweep" }) { state.rimStyle = it }
    Selector("Borde: alfa arriba", "glass.rim.top", listOf(0.25f, 0.35f, 0.50f), state.rimTop, { fmt(it, 2) }) { state.rimTop = it }
    Selector("Borde: alfa lados", "glass.rim.side", listOf(0.06f, 0.10f, 0.15f), state.rimSide, { fmt(it, 2) }) { state.rimSide = it }
    Selector("Borde: grosor", "glass.rim.width", listOf(0.5f, 1f), state.rimWidth, { dp1(it) }) { state.rimWidth = it }
    Selector("Ruido", "glass.noise", listOf(0f, 0.05f, 0.15f), state.noise, { fmt(it, 2) }) { state.noise = it }

    // D-14: contrast of the text over the current tint, on the theme base and on the worst-case backdrop.
    val tintColor = if (state.dark) SpikeColors.MochaSurface0 else SpikeColors.LatteBase
    val base = if (state.dark) SpikeColors.MochaBase else SpikeColors.LatteBase
    val worst = if (state.dark) Color.White else SpikeColors.MochaCrust
    val text = if (state.dark) SpikeColors.MochaText else SpikeColors.LatteText
    val sub = if (state.dark) SpikeColors.MochaSubtext0 else SpikeColors.LatteSubtext0
    val rows = listOf(
        "Text sobre base" to contrast(text, over(tintColor, state.tint, base)),
        "Text peor caso" to contrast(text, over(tintColor, state.tint, worst)),
        "Subtext0 sobre base" to contrast(sub, over(tintColor, state.tint, base)),
        "Subtext0 peor caso" to contrast(sub, over(tintColor, state.tint, worst)),
    )
    Text("Contraste con tinte ${fmt(state.tint, 2)} (mínimo 4,5:1)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { (label, ratio) ->
            Column {
                Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${fmt(ratio)}:1", color = if (ratio < 4.5f) WARNING else MaterialTheme.colorScheme.onBackground, fontSize = 14.sp)
            }
        }
    }
    Text("¿Haze y nativo se ven iguales? (glass.parity)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { Picks.record(ctx, "glass.parity", "iguales") }) { Text("Haze y nativo se ven iguales") }
        OutlinedButton(onClick = { Picks.record(ctx, "glass.parity", "distintos") }) { Text("Se ven distintos") }
    }
}

/** Busy scrolling backdrop plus glass rail, accent "+" and sheet, all siblings of the list (Pitfall 6). */
@Composable
private fun GlassStage(state: LookState) {
    val backend = remember { backendFor(state.backend) }
    val rows = remember { lookRows(300) }
    val listState = rememberLazyListState()
    val scheme = MaterialTheme.colorScheme
    val base = if (state.dark) SpikeColors.MochaBase else SpikeColors.LatteBase
    val tintColor = (if (state.dark) SpikeColors.MochaSurface0 else SpikeColors.LatteBase).copy(alpha = state.tint)
    val accentTint = SpikeColors.Mauve.copy(alpha = state.tint)

    LaunchedEffect(Unit) {
        listState.scrollToItem(100)
        var dir = 1f
        while (true) {
            listState.animateScrollBy(700f * dir, tween(2000, easing = LinearEasing))
            dir = -dir
        }
    }

    with(backend) {
        val source = rememberSource()
        BoxWithConstraints(Modifier.fillMaxSize().background(base)) {
            val sheetHeight = maxHeight * 0.4f
            LazyColumn(Modifier.fillMaxSize().glassSource(source), state = listState) {
                items(rows) { SampleRow(it, state) }
            }
            Column(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = sheetHeight + 16.dp + 56.dp + 16.dp)
                    .glassSurface(
                        source,
                        GlassParams(state.railBlur.dp, tintColor, base, state.noise, RoundedCornerShape(percent = 50), state.rim),
                    )
                    .padding(vertical = 4.dp),
            ) {
                listOf("≡", "⌕", "⚙").forEach { glyph ->
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Text(glyph, color = scheme.onBackground, fontSize = 20.sp)
                    }
                }
            }
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = sheetHeight + 16.dp)
                    .size(56.dp)
                    .glassSurface(
                        source,
                        GlassParams(state.railBlur.dp, accentTint, base, state.noise, CircleShape, state.rim),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text("+", color = scheme.onBackground, fontSize = 28.sp)
            }
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(sheetHeight)
                    .glassSurface(
                        source,
                        GlassParams(
                            state.sheetBlur.dp, tintColor, base, state.noise,
                            RoundedCornerShape(topStart = state.radiusSheet.dp, topEnd = state.radiusSheet.dp), state.rim,
                        ),
                    )
                    .navigationBarsPadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Nueva tarea", style = MaterialTheme.typography.titleLarge, color = scheme.onBackground)
                Text("Texto principal sobre la hoja de vidrio.", style = MaterialTheme.typography.bodyLarge, color = scheme.onBackground)
                Text("Texto secundario (Subtext0) sobre vidrio.", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("TRABAJO", "CASA").forEachIndexed { i, tag ->
                        Text(
                            tag,
                            style = MaterialTheme.typography.labelMedium,
                            color = accents[i],
                            modifier = Modifier
                                .clip(state.chipShape)
                                .background(accents[i].copy(alpha = 0.2f))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(state.radiusSurface.dp))
                        .background(scheme.onBackground.copy(alpha = 0.10f))
                        .padding(12.dp),
                ) { Text("Superficie con radius.surface", color = scheme.onBackground, fontSize = 13.sp) }
            }
            Text(
                "${state.backend} · riel ${state.railBlur} · hoja ${state.sheetBlur} · tinte ${fmt(state.tint, 2)}",
                color = scheme.onBackground,
                fontSize = 11.sp,
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
            )
        }
    }
}

/** D-17: one spacing and type scale for both screens, shown in dark and light with the chosen radii. */
@Composable
private fun SampleTab(state: LookState) {
    val rows = remember { lookRows(4) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
    ) {
        listOf(true, false).forEach { dark ->
            SpikeTheme(dark) {
                val scheme = MaterialTheme.colorScheme
                Column(
                    Modifier.fillMaxWidth().background(scheme.background).padding(vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        if (dark) "Oscuro" else "Claro",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    Text("Hoy", style = MaterialTheme.typography.titleLarge, color = scheme.onBackground, modifier = Modifier.padding(horizontal = 16.dp))
                    rows.forEach { SampleRow(it, state) }
                    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {}) { Text("Migrar", style = MaterialTheme.typography.labelLarge) }
                        OutlinedButton(onClick = {}) { Text("Cancelar", style = MaterialTheme.typography.labelLarge) }
                    }
                    Box(
                        Modifier
                            .padding(horizontal = 16.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(state.radiusSurface.dp))
                            .background(scheme.surfaceVariant)
                            .padding(16.dp),
                    ) { Text("Aviso en una superficie (radius.surface)", style = MaterialTheme.typography.labelLarge, color = scheme.onBackground) }
                    // Spacing scale swatches: 4 / 8 / 12 / 16 / 24 / 32 dp.
                    Row(
                        Modifier.padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        listOf(4, 8, 12, 16, 24, 32).forEach { step ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(step.dp).background(SpikeColors.Mauve))
                                Text("$step", fontSize = 10.sp, color = scheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
