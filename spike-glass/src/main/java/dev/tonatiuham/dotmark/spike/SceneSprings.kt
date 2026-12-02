package dev.tonatiuham.dotmark.spike

import android.content.Context
import android.content.ContextWrapper
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.IndicationNodeFactory
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sqrt

/** iOS (duration, bounce) to Compose spring, mass 1 (RESEARCH Pattern 4): k = (2 pi / duration)^2, zeta = 1 - bounce. */
fun springFromIos(durationS: Float, bounce: Float): SpringSpec<Float> =
    spring(dampingRatio = 1f - bounce, stiffness = stiffnessOf(durationS))

private fun stiffnessOf(durationS: Float): Float {
    val w = (2.0 * PI / durationS).toFloat()
    return w * w
}

data class SpringCandidate(val id: String, val durationS: Float, val bounce: Float) {
    val dampingRatio: Float get() = 1f - bounce
    val stiffness: Float get() = stiffnessOf(durationS)

    /** exp(-zeta pi / sqrt(1 - zeta^2)) * 100; zero when critically damped or over. */
    val overshootPct: Float
        get() {
            val z = dampingRatio.toDouble()
            return if (z >= 1.0) 0f else (exp(-z * PI / sqrt(1.0 - z * z)) * 100.0).toFloat()
        }

    fun <T> spec(): SpringSpec<T> = spring(dampingRatio = dampingRatio, stiffness = stiffness)

    fun label(): String = "$id · ζ ${fmt(dampingRatio, 2)} · k ${fmt(stiffness)} · rebase ${fmt(overshootPct)} %"

    /** Value recorded under the spring.* keys. */
    fun pickValue(): String = "$id (ζ ${fmt(dampingRatio, 2)}, k ${fmt(stiffness)})"
}

val MOTION_CANDIDATES = listOf(
    SpringCandidate("smooth", 0.5f, 0f),
    SpringCandidate("snappy", 0.5f, 0.15f),
    SpringCandidate("sutil-0.80", 0.45f, 0.20f),
    SpringCandidate("sutil-0.75", 0.40f, 0.25f),
    SpringCandidate("bouncy", 0.5f, 0.30f),
)
val PRESS_CANDIDATES = listOf(
    SpringCandidate("press-0.20", 0.20f, 0.10f),
    SpringCandidate("press-0.15", 0.15f, 0.15f),
    SpringCandidate("press-0.25", 0.25f, 0.10f),
)
val REDUCED_CANDIDATES = listOf(
    SpringCandidate("reducido-0.30", 0.30f, 0f),
    SpringCandidate("reducido-0.35", 0.35f, 0f),
)

private enum class Moment { Rail, Sheet, Reflow }

@Composable
fun SceneSprings() {
    var tab by remember { mutableIntStateOf(0) }
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxSize()
            .background(scheme.background)
            .statusBarsPadding(),
    ) {
        Text(
            "Springs y overscroll",
            style = MaterialTheme.typography.titleLarge,
            color = scheme.onBackground,
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp),
        )
        Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            ChoiceChips(listOf("Springs", "Overscroll"), if (tab == 0) "Springs" else "Overscroll") {
                tab = if (it == "Springs") 0 else 1
            }
        }
        if (tab == 0) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                MomentSection("Riel al hacer scroll", "spring.rail", Moment.Rail)
                MomentSection("Abrir hoja desde el +", "spring.sheet", Moment.Sheet)
                MomentSection("Recolocar filas", "spring.reflow", Moment.Reflow)
                PressSection()
                ReducedMotionSection()
            }
        } else {
            OverscrollSection(Modifier.weight(1f))
        }
    }
}

@Composable
private fun MomentSection(title: String, key: String, moment: Moment) {
    val ctx = LocalContext.current
    var shown by remember { mutableStateOf(true) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            MOTION_CANDIDATES.forEach { c ->
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    MomentStage(moment, shown, c)
                    Text(c.label(), fontSize = 10.sp, lineHeight = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    PickButton({ Picks.record(ctx, key, c.pickValue()) })
                }
            }
        }
        Button(onClick = { shown = !shown }) { Text("Reproducir") }
        PickedLabel(key)
    }
}

/** One small stage that plays [moment] with the spring of [c] whenever [shown] flips. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MomentStage(
    moment: Moment,
    shown: Boolean,
    c: SpringCandidate,
    sheetCrossfade: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val density = androidx.compose.ui.platform.LocalDensity.current
    val stageModifier = modifier
        .fillMaxWidth()
        .height(120.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(scheme.surfaceVariant)
    when (moment) {
        Moment.Rail -> {
            val p by animateFloatAsState(if (shown) 1f else 0f, c.spec<Float>(), label = "rail")
            val hidden = with(density) { 56.dp.toPx() }
            Box(stageModifier) {
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp)
                        .size(width = 18.dp, height = 80.dp)
                        .graphicsLayer { translationX = (1f - p) * hidden }
                        .background(SpikeColors.Mauve, RoundedCornerShape(9.dp)),
                )
            }
        }
        Moment.Sheet -> {
            val p by animateFloatAsState(
                if (shown) 1f else 0f,
                if (sheetCrossfade) tween(150) else c.spec<Float>(),
                label = "sheet",
            )
            val slide = with(density) { 24.dp.toPx() }
            Box(stageModifier) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 6.dp, bottom = 6.dp)
                        .size(24.dp)
                        .background(SpikeColors.Mauve, CircleShape),
                )
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 6.dp, bottom = 34.dp)
                        .size(width = 56.dp, height = 70.dp)
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(1f, 1f)
                            alpha = p.coerceIn(0f, 1f)
                            if (!sheetCrossfade) {
                                val s = 0.5f + 0.5f * p
                                scaleX = s
                                scaleY = s
                                translationY = (1f - p) * slide
                            }
                        }
                        .background(scheme.onSurfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                )
            }
        }
        Moment.Reflow -> {
            val ids = if (shown) listOf(0, 1, 2, 3) else listOf(0, 2, 3)
            val colors = listOf(Color(0xFF89B4FA), Color(0xFFF38BA8), Color(0xFFA6E3A1), Color(0xFFF9E2AF))
            LazyColumn(
                modifier = stageModifier,
                userScrollEnabled = false,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(ids, key = { it }) { id ->
                    Box(
                        Modifier
                            .animateItem(fadeInSpec = null, placementSpec = c.spec<IntOffset>(), fadeOutSpec = null)
                            .fillMaxWidth()
                            .height(24.dp)
                            .padding(horizontal = 4.dp)
                            .background(colors[id], RoundedCornerShape(6.dp)),
                    )
                }
            }
        }
    }
}

/** D-15: press feedback as a custom Indication (scale spring + brighten), always drawing the content. */
private data class PressIndication(
    val scaleTo: Float,
    val durationS: Float,
    val bounce: Float,
    val brighten: Float,
) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        PressIndicationNode(interactionSource, this)
}

private class PressIndicationNode(
    private val source: InteractionSource,
    private val cfg: PressIndication,
) : Modifier.Node(), DrawModifierNode {
    private val amount = Animatable(0f) // 0 = at rest, 1 = fully pressed

    override fun onAttach() {
        coroutineScope.launch {
            source.interactions.collect { interaction: Interaction ->
                when (interaction) {
                    is PressInteraction.Press -> launch { amount.animateTo(1f, springFromIos(cfg.durationS, cfg.bounce)) }
                    is PressInteraction.Release, is PressInteraction.Cancel ->
                        launch { amount.animateTo(0f, springFromIos(cfg.durationS, cfg.bounce)) }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        val p = amount.value
        val s = 1f + (cfg.scaleTo - 1f) * p
        scale(s) { this@draw.drawContent() }
        val alpha = (cfg.brighten * p).coerceIn(0f, 1f)
        if (alpha > 0f) drawCircle(Color.White.copy(alpha = alpha), radius = size.minDimension / 2f * s)
    }
}

@Composable
private fun PressSection() {
    val ctx = LocalContext.current
    val dark = isSystemInDarkTheme()
    val base = if (dark) SpikeColors.MochaBase else SpikeColors.LatteBase
    val scales = listOf(0.94f, 0.96f, 0.97f)
    val brightens = listOf(0.06f, 0.10f)
    var scaleIdx by remember { mutableIntStateOf(1) }
    var springIdx by remember { mutableIntStateOf(0) }
    var brightIdx by remember { mutableIntStateOf(0) }
    val press = PRESS_CANDIDATES[springIdx]
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Respuesta al tocar", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
        val backend = remember { backendFor("haze") }
        with(backend) {
            val source = rememberSource()
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(12.dp)),
            ) {
                val stripes = listOf(Color(0xFF89B4FA), Color(0xFFF38BA8), Color(0xFFA6E3A1), Color(0xFFF9E2AF), Color(0xFFFAB387))
                Column(Modifier.fillMaxSize().glassSource(source)) {
                    repeat(10) { Box(Modifier.fillMaxWidth().weight(1f).background(stripes[it % stripes.size])) }
                }
                val interaction = remember { MutableInteractionSource() }
                val indication = remember(scaleIdx, springIdx, brightIdx) {
                    PressIndication(scales[scaleIdx], press.durationS, press.bounce, brightens[brightIdx])
                }
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .size(64.dp)
                        .clickable(interactionSource = interaction, indication = indication, onClick = {})
                        .glassSurface(
                            source,
                            GlassParams(20.dp, SpikeColors.Mauve.copy(alpha = 0.55f), base, 0f, CircleShape),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("+", color = MaterialTheme.colorScheme.onBackground, fontSize = 28.sp)
                }
            }
        }
        Text("Escala al pulsar", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ChoiceChips(scales.map { fmt(it, 2) }, fmt(scales[scaleIdx], 2)) { label ->
                scaleIdx = scales.indexOfFirst { fmt(it, 2) == label }
            }
            PickButton({ Picks.record(ctx, "press.scale", fmt(scales[scaleIdx], 2)) })
        }
        Text("Muelle de pulsación", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ChoiceChips(PRESS_CANDIDATES.map { it.id }, press.id) { id ->
                springIdx = PRESS_CANDIDATES.indexOfFirst { it.id == id }
            }
            PickButton({ Picks.record(ctx, "spring.press", press.pickValue()) })
        }
        Text(press.label(), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        Text("Brillo al pulsar (alfa blanco)", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ChoiceChips(brightens.map { "+" + fmt(it, 2) }, "+" + fmt(brightens[brightIdx], 2)) { label ->
                brightIdx = brightens.indexOfFirst { "+" + fmt(it, 2) == label }
            }
            PickButton({ Picks.record(ctx, "press.brighten", "+" + fmt(brightens[brightIdx], 2)) })
        }
        PickedLabel("press.scale")
        PickedLabel("spring.press")
        PickedLabel("press.brighten")
    }
}

private fun Context.findLifecycleOwner(): LifecycleOwner? {
    var c: Context? = this
    while (c != null) {
        if (c is LifecycleOwner) return c
        c = (c as? ContextWrapper)?.baseContext
    }
    return null
}

@Composable
private fun ReducedMotionSection() {
    val ctx = LocalContext.current
    var reduce by remember { mutableStateOf(false) }
    var shown by remember { mutableStateOf(true) }
    var reducedIdx by remember { mutableIntStateOf(0) }
    var systemScale by remember { mutableFloatStateOf(1f) }

    // RESEARCH A3: read ANIMATOR_DURATION_SCALE on every resume and record it whenever it changes.
    val owner = remember(ctx) { ctx.findLifecycleOwner() }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val value = Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
                systemScale = value
                val text = fmt(value, 2)
                if (Picks.get(ctx, "reduceMotion.systemScale") != text) Picks.record(ctx, "reduceMotion.systemScale", text)
            }
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose { owner?.lifecycle?.removeObserver(observer) }
    }

    val reducedC = REDUCED_CANDIDATES[reducedIdx]
    val normalC = MOTION_CANDIDATES[1] // snappy as the stand-in for the normal path
    val active = if (reduce) reducedC else normalC
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Reducir movimiento", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
        Text(
            "ANIMATOR_DURATION_SCALE del sistema: ${fmt(systemScale, 2)} (se lee al volver a la app; cambia el ajuste de Samsung y vuelve)",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Switch(checked = reduce, onCheckedChange = { reduce = it })
            Text("Simular reducir movimiento", color = MaterialTheme.colorScheme.onBackground)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) { MomentStage(Moment.Rail, shown, active) }
            Column(Modifier.weight(1f)) { MomentStage(Moment.Sheet, shown, active, sheetCrossfade = reduce) }
            Column(Modifier.weight(1f)) { MomentStage(Moment.Reflow, shown, active) }
        }
        Text(
            if (reduce) "Con reducción: ${active.label()}; la hoja solo hace fundido (150 ms)." else "Normal: ${active.label()}",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
        )
        Button(onClick = { shown = !shown }) { Text("Reproducir") }
        REDUCED_CANDIDATES.forEachIndexed { i, c ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChips(listOf(c.id), if (i == reducedIdx) c.id else "") { reducedIdx = i }
                Text(c.label(), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                PickButton({ Picks.record(ctx, "spring.reduced", c.pickValue()) })
            }
        }
        PickedLabel("spring.reduced")
        PickedLabel("reduceMotion.systemScale")
    }
}

@Composable
private fun OverscrollSection(modifier: Modifier) {
    val ctx = LocalContext.current
    val dark = isSystemInDarkTheme()
    val base = if (dark) SpikeColors.MochaBase else SpikeColors.LatteBase
    val scheme = MaterialTheme.colorScheme
    var mode by remember { mutableStateOf("Estirar (Android)") }
    val stretch = mode.startsWith("Estirar")
    Column(modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ChoiceChips(listOf("Estirar (Android)", "Goma (iOS)"), mode) { mode = it }
            PickButton({ Picks.record(ctx, "motion.overscroll", if (stretch) "stretch" else "rubber") })
        }
        PickedLabel("motion.overscroll")
        val backend = remember { backendFor("haze") }
        with(backend) {
            val source = rememberSource()
            val rows = remember { List(100) { "Fila ${it + 1}" } }
            val glassTint = (if (dark) SpikeColors.MochaSurface0 else SpikeColors.LatteMantle).copy(alpha = 0.72f)
            Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(base)) {
                androidx.compose.runtime.key(stretch) {
                    val effect = if (stretch) rememberOverscrollEffect() else rememberRubberBandOverscrollEffect()
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().glassSource(source),
                        overscrollEffect = effect,
                    ) {
                        items(rows) { label ->
                            Text(
                                label,
                                color = scheme.onBackground,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                    .background(scheme.surfaceVariant, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 14.dp),
                            )
                        }
                    }
                }
                // Glass rail: a sibling of the list, outside the overscrolled node (RESEARCH Pitfall 6).
                Column(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 12.dp)
                        .glassSurface(source, GlassParams(20.dp, glassTint, base, 0f, RoundedCornerShape(28.dp)))
                        .padding(vertical = 4.dp),
                ) {
                    listOf("≡", "⌕", "⚙").forEach { glyph ->
                        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            Text(glyph, color = scheme.onBackground, fontSize = 20.sp)
                        }
                    }
                }
            }
        }
    }
}
