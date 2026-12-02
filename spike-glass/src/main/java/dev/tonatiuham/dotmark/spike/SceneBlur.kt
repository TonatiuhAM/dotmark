package dev.tonatiuham.dotmark.spike

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

private val words = listOf(
    "comprar", "leche", "llamar", "al", "dentista", "revisar", "informe", "trimestral", "pagar", "recibo",
    "luz", "preparar", "reunión", "del", "lunes", "escribir", "correo", "cliente", "arreglar", "bicicleta",
    "ordenar", "escritorio", "reservar", "mesa", "cena", "estudiar", "capítulo", "kotlin", "sacar", "basura",
    "renovar", "seguro", "coche", "enviar", "factura", "limpiar", "cocina", "leer", "artículo", "pendiente",
)
private val tagNames = listOf("TRABAJO", "CASA", "SALUD", "FINANZAS", "ESTUDIO", "COMPRAS")
private val dates = listOf("01.Dic.Mar", "30.Nov.Lun", "29.Nov.Dom", "28.Nov.Sáb", "27.Nov.Vie", "26.Nov.Jue")

private data class SpikeRow(val text: String, val tags: List<String>, val date: String, val done: Boolean)

private fun buildRows(count: Int): List<SpikeRow> {
    val rnd = Random(42)
    return List(count) {
        val n = 2 + rnd.nextInt(9)
        val text = List(n) { words[rnd.nextInt(words.size)] }.joinToString(" ").replaceFirstChar { c -> c.uppercase() }
        val tags = List(rnd.nextInt(3)) { tagNames[rnd.nextInt(tagNames.size)] }.distinct()
        SpikeRow(text, tags, dates[rnd.nextInt(dates.size)], rnd.nextInt(4) == 0)
    }
}

private val chipAccents = listOf(
    Color(0xFFCBA6F7), Color(0xFF89B4FA), Color(0xFFA6E3A1), Color(0xFFF9E2AF), Color(0xFFFAB387), Color(0xFFF38BA8),
)

@Composable
private fun RowItem(row: SpikeRow) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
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
        Column(Modifier.padding(start = 8.dp)) {
            Text(row.text, color = scheme.onBackground, fontSize = 16.sp, maxLines = 2)
            if (row.tags.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 2.dp)) {
                    row.tags.forEach { tag ->
                        val accent = chipAccents[tagNames.indexOf(tag).coerceAtLeast(0) % chipAccents.size]
                        Text(
                            tag.uppercase(),
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(accent.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Text(row.date, color = scheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

/**
 * Blur perf scene (D-03a): a long busy list auto-scrolls under a glass rail, a separate glass "+" and a
 * glass sheet. All three glass surfaces are SIBLINGS of the list (RESEARCH Pitfall 6).
 */
@Composable
fun SceneBlur(args: SpikeArgs) {
    val dark = isSystemInDarkTheme()
    val backend = remember(args.backend) { backendFor(args.backend) }
    val rows = remember { buildRows(1000) }
    val listState = rememberLazyListState()
    val base = if (dark) SpikeColors.MochaBase else SpikeColors.LatteBase
    val tint = (if (dark) SpikeColors.MochaSurface0 else SpikeColors.LatteMantle).copy(alpha = 0.72f)
    val scheme = MaterialTheme.colorScheme

    LaunchedEffect(args) {
        listState.scrollToItem(500)
        delay(args.warmupMs.toLong())
        val end = System.nanoTime() + args.seconds * 1_000_000_000L
        var dir = 1f
        while (System.nanoTime() < end) {
            listState.animateScrollBy(1600f * dir, tween(1000, easing = LinearEasing))
            dir = -dir
        }
    }

    with(backend) {
        val source = rememberSource()
        BoxWithConstraints(Modifier.fillMaxSize().background(base)) {
            val sheetHeight = maxHeight * 0.4f

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().glassSource(source),
                contentPadding = PaddingValues(top = 48.dp, bottom = 16.dp),
            ) {
                items(rows) { RowItem(it) }
            }

            // Vertical glass rail with three 48 dp icon buttons.
            val railShape = RoundedCornerShape(28.dp)
            Column(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = sheetHeight + 16.dp + 56.dp + 16.dp)
                    .glassSurface(
                        source,
                        GlassParams(args.railBlurDp.dp, tint, base, args.noise, railShape),
                    )
                    .padding(vertical = 4.dp),
            ) {
                listOf("≡", "⌕", "⚙").forEach { glyph ->
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Text(glyph, color = scheme.onBackground, fontSize = 20.sp)
                    }
                }
            }

            // Separate glass "+" with Mauve tint.
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = sheetHeight + 16.dp)
                    .size(56.dp)
                    .glassSurface(
                        source,
                        GlassParams(
                            args.railBlurDp.dp,
                            SpikeColors.Mauve.copy(alpha = 0.55f),
                            base,
                            args.noise,
                            CircleShape,
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text("+", color = scheme.onBackground, fontSize = 28.sp)
            }

            // Glass sheet across the bottom 40 % with rounded top corners.
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(sheetHeight)
                    .glassSurface(
                        source,
                        GlassParams(
                            args.sheetBlurDp.dp,
                            tint,
                            base,
                            args.noise,
                            RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                        ),
                    )
                    .navigationBarsPadding()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Nueva tarea", color = scheme.onBackground, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text("Texto de ejemplo de la hoja de vidrio sobre la lista.", color = scheme.onBackground, fontSize = 14.sp)
                Text("Segunda línea de la hoja para comparar contraste.", color = scheme.onSurfaceVariant, fontSize = 14.sp)
                Text("Tercera línea, tono secundario.", color = scheme.onSurfaceVariant, fontSize = 14.sp)
            }

            Text(
                "backend=${args.backend} riel=${args.railBlurDp} hoja=${args.sheetBlurDp} ruido=${args.noise}",
                color = scheme.onBackground,
                fontSize = 11.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(8.dp),
            )
        }
    }
}
