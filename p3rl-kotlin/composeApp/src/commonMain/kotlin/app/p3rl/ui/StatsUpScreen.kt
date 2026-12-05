package app.p3rl.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.p3rl.model.Stat
import app.p3rl.model.StatsUpEvent
import app.p3rl.ui.Motion.eased
import app.p3rl.ui.Motion.lerp
import app.p3rl.ui.Motion.seg
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/** Design canvas: everything is laid out on a 390 x 844 portrait frame and scaled to fit. */
private const val W = 390f
private const val H = 844f
private const val SKEW = 12f

private val ROW_Y = floatArrayOf(318f, 478f, 638f)
private const val GAUGE_X = 88f
private const val PLATE_X = 158f
private val SPARK_FROM = Offset(286f, 112f)

/**
 * Plays after an activity is logged: the backdrop wipes in, the title slab slides in, each point flies into its stat's
 * gauge, and a stat that crosses a threshold ranks up with a gold burst and a 3D flip of its rank number.
 * Tap once it has finished to close it.
 *
 * Everything is driven by one clock and drawn in the draw phase, so frames do not recompose (except twice per
 * rank-up, when the number changes).
 */
@Composable
fun StatsUpScreen(event: StatsUpEvent, onDone: () -> Unit, sfx: Sfx = Sfx.None, modifier: Modifier = Modifier) {
    val timeline = remember(event) { StatsUpTimeline(event) }
    val clock = remember(event) { mutableFloatStateOf(0f) }
    var exitAt by remember(event) { mutableStateOf(-1f) }

    LaunchedEffect(event) {
        var start = -1L
        var nextHit = 0
        val rankUps = timeline.rankUpAt.entries.sortedBy { it.value }.toMutableList()
        while (true) {
            withFrameNanos { now ->
                if (start < 0) start = now
                val t = (now - start) / 1_000_000f
                clock.floatValue = t
                while (nextHit < timeline.hits.size && t >= timeline.hits[nextHit].impact) {
                    sfx.play(Sfx.Cue.Hit); nextHit++
                }
                while (rankUps.isNotEmpty() && t >= rankUps.first().value) {
                    sfx.play(Sfx.Cue.RankUp); rankUps.removeAt(0)
                }
            }
            if (exitAt >= 0 && clock.floatValue >= exitAt + StatsUpTimeline.EXIT) {
                onDone(); break
            }
        }
    }

    val fonts = rememberFonts()
    val measurer = rememberTextMeasurer(cacheSize = 32)
    val exitF = { t: Float -> if (exitAt < 0) 0f else eased(t, exitAt, StatsUpTimeline.EXIT, Motion.InCubic) }

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                if (exitAt < 0 && clock.floatValue >= timeline.end) {
                    exitAt = clock.floatValue; sfx.play(Sfx.Cue.Close)
                }
            },
    ) {
        val k = minOf(maxWidth.value / W, maxHeight.value / H)
        val ox = (maxWidth.value - W * k) / 2f
        val oy = (maxHeight.value - H * k) / 2f

        // Everything except the rank numbers is one canvas.
        Box(
            Modifier.fillMaxSize().drawWithCache {
                val px = density * k
                // text is measured in design units; the canvas transform scales it up with everything else
                fun du(v: Float) = (v / density / fontScale).sp
                val title = if (event.isRankUp) "RANK UP!!" else "STATS UP!"
                val titleStyle = TextStyle(fontFamily = fonts.display, fontSize = du(50f), color = Color.White)
                val letters = title.map { measurer.measure(it.toString(), titleStyle) }
                val actStyle = TextStyle(
                    fontFamily = fonts.bodyItalic, fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic,
                    fontSize = du(15f), color = Color.White,
                )
                val act = measurer.measure(event.activity.name.uppercase(), actStyle)
                val gainStyle = actStyle.copy(color = Palette.Ink)
                val gain = measurer.measure(gainText(event), gainStyle)
                val labelStyle = TextStyle(fontFamily = fonts.display, fontSize = du(21f), color = Color.White)
                val labels = Stat.entries.map { measurer.measure(it.label, labelStyle) }
                val tStyle = TextStyle(
                    fontFamily = fonts.bodyItalic, fontWeight = FontWeight.SemiBold, fontStyle = FontStyle.Italic,
                    fontSize = du(14f), color = Color.White,
                )
                val oldTitles = Stat.entries.map { measurer.measure(it.titles[app.p3rl.model.rankOf(event.before[it]) - 1], tStyle) }
                val newTitles = Stat.entries.map { measurer.measure(it.titles[app.p3rl.model.rankOf(event.after[it]) - 1], tStyle.copy(color = Palette.Gold)) }
                val chipStyle = TextStyle(fontFamily = fonts.display, fontSize = du(12f), color = Palette.Ink)
                val chip = measurer.measure("RANK UP", chipStyle)
                val tapStyle = TextStyle(
                    fontFamily = fonts.body, fontWeight = FontWeight.ExtraBold,
                    fontSize = du(13f), color = Color.White, letterSpacing = du(3f),
                )
                val tap = measurer.measure("TAP TO CONTINUE", tapStyle)
                val texts = Texts(letters, act, gain, labels, oldTitles, newTitles, chip, tap)

                onDrawBehind {
                    val t = clock.floatValue
                    translate(ox * density, oy * density) {
                        scale(px, px, pivot = Offset.Zero) {
                            drawStatsUp(t, timeline, texts, exitF(t))
                        }
                    }
                }
            },
        )

        // Rank numbers: real composables so they can flip in 3D with perspective.
        for ((i, s) in Stat.entries.withIndex()) {
            RankNumber(s, i, timeline, clock, fonts, k, ox, oy, exitF)
        }
    }
}

@Composable
private fun RankNumber(
    s: Stat, row: Int, timeline: StatsUpTimeline, clock: State<Float>, fonts: Fonts,
    k: Float, ox: Float, oy: Float, exitF: (Float) -> Float,
) {
    val shown by remember(timeline) { derivedStateOf { timeline.rankShown(s, clock.value) } }
    val box = 90f
    Box(
        Modifier
            .offset { IntOffset(((ox + (GAUGE_X - box / 2) * k) * density).roundToInt(), ((oy + (ROW_Y[row] - box / 2) * k) * density).roundToInt()) }
            .requiredSize(Dp(box * k))
            .graphicsLayer {
                val t = clock.value
                val enter = rowEnter(t, row)
                translationX = (1f - enter) * 300f * k * density - exitF(t) * 60f * k * density
                alpha = seg(t, StatsUpTimeline.ROWS_IN + row * StatsUpTimeline.ROW_STAGGER + 120f, 160f) * (1f - exitF(t)) * dimFor(s, t, timeline)
                cameraDistance = 9f * density
                // a point landing makes the number jump
                val lastHit = timeline.hits.lastOrNull { it.stat == s && t >= it.impact }
                val pop = if (lastHit != null) 1f + 0.22f * (1f - eased(t, lastHit.impact, 260f, Motion.OutCubic)) else 1f
                scaleX = pop; scaleY = pop
                val ru = timeline.rankUpAt[s]
                rotationY = if (ru == null || t < ru) 0f else if (t < ru + StatsUpTimeline.FLIP_HALF) {
                    90f * eased(t, ru, StatsUpTimeline.FLIP_HALF, Motion.InCubic)
                } else {
                    -90f * (1f - eased(t, ru + StatsUpTimeline.FLIP_HALF, 300f, Motion.Back))
                }
                transformOrigin = TransformOrigin.Center
            },
        contentAlignment = Alignment.Center,
    ) {
        val gold = timeline.rankUpAt[s]?.let { shown > app.p3rl.model.rankOf(timeline.event.before[s]) } == true
        BasicText(
            shown.toString(),
            style = TextStyle(
                fontFamily = fonts.display, fontSize = (40 * k).sp, textAlign = TextAlign.Center,
                color = if (gold) Palette.Gold else Color.White,
            ),
        )
    }
}

private class Texts(
    val letters: List<TextLayoutResult>, val act: TextLayoutResult, val gain: TextLayoutResult,
    val labels: List<TextLayoutResult>, val oldTitles: List<TextLayoutResult>, val newTitles: List<TextLayoutResult>,
    val chip: TextLayoutResult, val tap: TextLayoutResult,
)

private fun gainText(e: StatsUpEvent): String =
    e.gained.joinToString("   ") { "+${e.activity.points[it]} ${it.label}" }

private fun rowEnter(t: Float, row: Int): Float =
    eased(t, StatsUpTimeline.ROWS_IN + row * StatsUpTimeline.ROW_STAGGER, 460f, Motion.Overshoot)

/** Rows that gain nothing step back once the points start flying. */
private fun dimFor(s: Stat, t: Float, tl: StatsUpTimeline): Float =
    if (s in tl.event.gained) 1f else lerp(1f, 0.42f, eased(t, StatsUpTimeline.FIRST_HIT - 250f, 300f, Motion.InOutCubic))

/** A parallelogram leaning right by [SKEW] degrees, like a CSS skewX(-12deg) box. */
private fun skewBox(x: Float, y: Float, w: Float, h: Float, path: Path = Path()): Path {
    val d = h * tan(SKEW * Motion.DEG)
    path.reset()
    path.moveTo(x + d, y); path.lineTo(x + w + d, y); path.lineTo(x + w, y + h); path.lineTo(x, y + h); path.close()
    return path
}

private fun DrawScope.drawStatsUp(t: Float, tl: StatsUpTimeline, tx: Texts, exit: Float) {
    val fade = 1f - exit

    // 1. scrim over whatever was underneath
    drawRect(Color.Black.copy(alpha = 0.55f * eased(t, 0f, 200f, Motion.OutCubic) * fade), size = Size(W, H))

    // 2. backdrop: a skewed band whose right edge sweeps across the screen
    val wipe = eased(t, StatsUpTimeline.WIPE, StatsUpTimeline.WIPE_DUR, Motion.OutCubic)
    val edge = lerp(-H * tan(SKEW * Motion.DEG) - 20f, W + 20f, wipe)
    val band = Path().apply {
        moveTo(-40f, -10f); lineTo(edge + H * tan(SKEW * Motion.DEG), -10f); lineTo(edge, H + 10f); lineTo(-40f, H + 10f); close()
    }
    clipPath(band) {
        drawRect(
            Brush.linearGradient(listOf(Palette.Violet, Palette.Night, Palette.Ink), Offset(0f, 0f), Offset(W * 0.6f, H)),
            size = Size(W, H), alpha = fade,
        )
        drawStreaks(t, fade)
    }
    // leading edge of the wipe: a bright sliver while it travels
    if (wipe < 1f) {
        val sliver = Path().apply {
            val d = H * tan(SKEW * Motion.DEG)
            moveTo(edge + d, -10f); lineTo(edge + d + 10f, -10f); lineTo(edge + 10f, H + 10f); lineTo(edge, H + 10f); close()
        }
        drawPath(sliver, Palette.Mint.copy(alpha = 0.9f * (1f - wipe)))
    }

    val shift = -exit * 60f
    translate(shift, 0f) {
        drawHeader(t, tl, tx, fade)
        for ((i, s) in Stat.entries.withIndex()) drawRow(t, tl, tx, s, i, fade)
        drawSparks(t, tl, fade)
        drawTap(t, tl, tx, fade)
    }
}

/** Slow diagonal light streaks drifting behind everything (ambient motion). */
private fun DrawScope.drawStreaks(t: Float, fade: Float) {
    val path = Path()
    val widths = floatArrayOf(26f, 6f, 60f, 12f, 3f, 34f, 8f)
    val speeds = floatArrayOf(18f, 34f, 10f, 26f, 44f, 14f, 30f)
    for (i in widths.indices) {
        val span = W + 260f
        val x = ((i * 97f + t / 1000f * speeds[i]) % span) - 130f
        drawPath(skewBox(x, -20f, widths[i], H + 40f, path), Color.White.copy(alpha = 0.045f * fade))
    }
}

private fun DrawScope.drawHeader(t: Float, tl: StatsUpTimeline, tx: Texts, fade: Float) {
    val slabIn = eased(t, StatsUpTimeline.SLAB_IN, 520f, Motion.Overshoot)
    val accentIn = eased(t, StatsUpTimeline.SLAB_IN + 70f, 520f, Motion.Overshoot)
    val coral = if (tl.event.isRankUp) Palette.Gold else Palette.Coral
    // accent slab behind, then the main slab
    drawPath(skewBox(lerp(-460f, -30f, accentIn), 82f, 360f, 92f), Palette.Mint.copy(alpha = fade))
    drawPath(skewBox(lerp(-460f, -40f, slabIn), 68f, 352f, 90f), coral.copy(alpha = fade))
    // dark underside stripe gives the slab some thickness
    drawPath(skewBox(lerp(-460f, -40f, slabIn), 152f, 352f, 6f), Palette.Ink.copy(alpha = 0.35f * fade))

    // title letters pop in one by one
    var x = 22f
    val baseY = 72f
    tx.letters.forEachIndexed { i, l ->
        val p = seg(t, 430f + i * 38f, 300f)
        if (p > 0f) {
            val s = Motion.Back.transform(p)
            val cx = x + l.size.width / 2f
            val cy = baseY + l.size.height / 2f
            translate(lerp(-40f, 0f, slabIn), 0f) {
                scale(s, s, pivot = Offset(cx, cy)) {
                    rotate(lerp(-18f, 0f, s.coerceAtMost(1f)), pivot = Offset(cx, cy)) {
                        drawText(l, color = Palette.Ink.copy(alpha = 0.35f * fade), topLeft = Offset(x + 3f, baseY + 3f))
                        drawText(l, alpha = fade, topLeft = Offset(x, baseY))
                    }
                }
            }
        }
        x += l.size.width * 0.94f
    }

    // activity name + what it gave, slide in under the slab
    val a = eased(t, 700f, 380f, Motion.OutCubic)
    drawText(tx.act, alpha = a * fade, topLeft = Offset(lerp(54f, 28f, a), 176f))
    val g = eased(t, 820f, 380f, Motion.Overshoot)
    val gw = tx.gain.size.width + 26f
    drawPath(skewBox(lerp(-gw, 20f, g), 200f, gw, 26f), Palette.Mint.copy(alpha = fade))
    drawText(tx.gain, alpha = fade, topLeft = Offset(lerp(-gw, 20f, g) + 16f, 200f + (26f - tx.gain.size.height) / 2f))
}

private fun DrawScope.drawRow(t: Float, tl: StatsUpTimeline, tx: Texts, s: Stat, row: Int, fade: Float) {
    val enter = rowEnter(t, row)
    if (enter <= 0f) return
    val dim = dimFor(s, t, tl)
    val alpha = fade * dim
    val cy = ROW_Y[row]
    val color = Palette.of(s)

    translate((1f - enter) * 300f, 0f) {
        // name plate
        val plateH = 78f
        val plateY = cy - plateH / 2f
        drawPath(skewBox(PLATE_X, plateY, W - PLATE_X + 30f, plateH), Color.White.copy(alpha = 0.07f * alpha))
        drawPath(skewBox(PLATE_X, plateY, 7f, plateH), color.copy(alpha = alpha))
        drawText(tx.labels[row], alpha = alpha, topLeft = Offset(PLATE_X + 30f, plateY + 10f))

        // title: swaps to the new one (gold) as the rank number flips
        val ru = tl.rankUpAt[s]
        if (ru == null || t < ru + StatsUpTimeline.FLIP_HALF) {
            val out = if (ru == null) 0f else eased(t, ru, StatsUpTimeline.FLIP_HALF, Motion.InCubic)
            drawText(tx.oldTitles[row], alpha = 0.72f * alpha * (1f - out), topLeft = Offset(PLATE_X + 24f - out * 20f, plateY + 44f))
        } else {
            val inn = eased(t, ru + StatsUpTimeline.FLIP_HALF, 340f, Motion.OutCubic)
            drawText(tx.newTitles[row], alpha = alpha * inn, topLeft = Offset(PLATE_X + 24f + (1f - inn) * 30f, plateY + 44f))
        }

        // point pips: outlined for each point this activity gives, filled as each one lands
        val n = tl.event.hits(s)
        val landed = tl.landed(s, t)
        for (p in 0 until n) {
            val px = W - 34f - (n - 1 - p) * 22f
            val box = skewBox(px, cy - 30f, 14f, 22f)
            drawPath(box, color.copy(alpha = alpha), style = Stroke(2f))
            if (p < landed) {
                val hit = tl.hits.first { it.stat == s && it.index == p }
                val f = eased(t, hit.impact, 200f, Motion.Back)
                scale(f, f, pivot = Offset(px + 9f, cy - 19f)) { drawPath(box, color.copy(alpha = alpha)) }
            }
        }

        // RANK UP chip stamps onto the plate
        if (ru != null && t >= ru + 250f) {
            val st = eased(t, ru + 250f, 280f, Motion.Back)
            val sc = lerp(1.8f, 1f, st)
            val cw = tx.chip.size.width + 18f
            val cx = W - cw - 18f
            val chipY = plateY + 46f
            scale(sc, sc, pivot = Offset(cx + cw / 2f, chipY + 11f)) {
                drawPath(skewBox(cx, chipY, cw, 22f), Palette.Gold.copy(alpha = fade * st.coerceAtMost(1f)))
                drawText(tx.chip, alpha = fade * st.coerceAtMost(1f), topLeft = Offset(cx + 10f, chipY + (22f - tx.chip.size.height) / 2f))
            }
        }

        drawGauge(t, tl, s, cy, color, alpha, row)
    }
}

private fun DrawScope.drawGauge(t: Float, tl: StatsUpTimeline, s: Stat, cy: Float, color: Color, alpha: Float, row: Int) {
    val c = Offset(GAUGE_X, cy)
    val pop = eased(t, StatsUpTimeline.ROWS_IN + row * StatsUpTimeline.ROW_STAGGER + 80f, 420f, Motion.Back)
    val ru = tl.rankUpAt[s]
    val r0 = gaugeRadius(app.p3rl.model.rankOf(tl.event.before[s]))
    val r1 = gaugeRadius(app.p3rl.model.rankOf(tl.event.after[s]))
    val r = if (ru == null) r0 else lerp(r0, r1, eased(t, ru + 150f, 380f, Motion.Back))

    scale(pop, pop, pivot = c) {
        // rotating tick ring
        rotate(t / 1000f * 14f + row * 20f, pivot = c) {
            for (i in 0 until 36) {
                val a = i * 10f * Motion.DEG
                val r2 = r + 14f
                val len = if (i % 3 == 0) 6f else 3f
                drawLine(
                    Color.White.copy(alpha = 0.22f * alpha),
                    Offset(c.x + cos(a) * r2, c.y + sin(a) * r2), Offset(c.x + cos(a) * (r2 + len), c.y + sin(a) * (r2 + len)),
                    strokeWidth = 1.6f,
                )
            }
        }
        drawCircle(Palette.Disc.copy(alpha = alpha), r, c)
        drawCircle(Color.White.copy(alpha = 0.12f * alpha), r, c, style = Stroke(9f))
        val fill = tl.fillAt(s, t)
        if (fill > 0f) {
            drawArc(
                color.copy(alpha = alpha), -90f, 360f * fill, false,
                topLeft = Offset(c.x - r, c.y - r), size = Size(r * 2, r * 2), style = Stroke(9f, cap = StrokeCap.Round),
            )
        }
        // shockwave on each landing point
        for (h in tl.hits) {
            if (h.stat != s || t < h.impact) continue
            val p = seg(t, h.impact, 420f)
            if (p >= 1f) continue
            val e = Motion.OutCubic.transform(p)
            drawCircle(color.copy(alpha = (1f - p) * alpha), r + 4f + e * 34f, c, style = Stroke(lerp(6f, 0.5f, e)))
        }
    }
    if (ru != null) drawRankBurst(t, ru, c, r, alpha)
}

/** Rank-up: white flash that turns gold, then rays shoot out from the gauge and a gold ring expands and fades. */
private fun DrawScope.drawRankBurst(t: Float, at: Float, c: Offset, r: Float, alpha: Float) {
    if (t < at || t > at + 900f) return
    val p = t - at
    val col = when {
        p < 40f -> Color.White
        else -> lerpColor(Palette.PaleGold, Palette.Gold, Motion.OutCubic.transform(seg(p, 40f, 200f)))
    }
    // flash ring on the gauge edge
    val ringA = 1f - seg(p, 420f, 360f)
    val grow = eased(p, 260f, 520f, Motion.OutCubic)
    drawCircle(col.copy(alpha = ringA * alpha), r + grow * 26f, c, style = Stroke(lerp(14f, 2f, grow)))
    // rays
    val rayP = eased(p, 60f, 340f, Motion.OutCubic)
    val rayA = 1f - seg(p, 360f, 380f)
    val rot = p / 900f * 24f
    val path = Path()
    for (i in 0 until 14) {
        val a = (i * (360f / 14f) + rot) * Motion.DEG
        val inner = r + 10f + rayP * 8f
        val len = (if (i % 2 == 0) 44f else 28f) * rayP
        val w = 4.5f * Motion.DEG
        path.reset()
        path.moveTo(c.x + cos(a - w) * inner, c.y + sin(a - w) * inner)
        path.lineTo(c.x + cos(a) * (inner + len), c.y + sin(a) * (inner + len))
        path.lineTo(c.x + cos(a + w) * inner, c.y + sin(a + w) * inner)
        path.close()
        drawPath(path, col.copy(alpha = rayA * alpha))
    }
    // the first frames light the whole disc
    if (p < 240f) drawCircle(col.copy(alpha = (1f - seg(p, 60f, 180f)) * 0.85f * alpha), r, c)
}

private fun lerpColor(a: Color, b: Color, f: Float) =
    Color(lerp(a.red, b.red, f), lerp(a.green, b.green, f), lerp(a.blue, b.blue, f), lerp(a.alpha, b.alpha, f))

/** Each point is a spark that arcs from the title slab into its stat's gauge, leaving a short trail. */
private fun DrawScope.drawSparks(t: Float, tl: StatsUpTimeline, fade: Float) {
    for (h in tl.hits) {
        if (t < h.launch || t > h.impact) continue
        val row = h.stat.ordinal
        val color = Palette.of(h.stat)
        val r = gaugeRadius(app.p3rl.model.rankOf(tl.event.before[h.stat]))
        val to = Offset(GAUGE_X, ROW_Y[row] - r)
        val ctrl = Offset(330f, (SPARK_FROM.y + to.y) / 2f + 20f)
        fun at(u: Float): Offset {
            val e = Motion.InQuad.transform(u.coerceIn(0f, 1f))
            val m = 1f - e
            return Offset(
                m * m * SPARK_FROM.x + 2 * m * e * ctrl.x + e * e * to.x,
                m * m * SPARK_FROM.y + 2 * m * e * ctrl.y + e * e * to.y,
            )
        }
        val u = seg(t, h.launch, StatsUpTimeline.TRAVEL)
        for (k in 7 downTo 1) {
            val q = at(u - k * 0.035f)
            drawCircle(color.copy(alpha = (1f - k / 8f) * 0.5f * fade), 6f - k * 0.55f, q)
        }
        val pos = at(u)
        drawCircle(color.copy(alpha = 0.35f * fade), 15f, pos)
        rotate(45f + u * 180f, pivot = pos) {
            drawRect(Color.White.copy(alpha = fade), Offset(pos.x - 5f, pos.y - 5f), Size(10f, 10f))
        }
    }
}

private fun DrawScope.drawTap(t: Float, tl: StatsUpTimeline, tx: Texts, fade: Float) {
    if (t < tl.end) return
    val inA = eased(t, tl.end, 300f, Motion.OutCubic)
    val pulse = 0.55f + 0.45f * cos(((t - tl.end) / 1600f) * 2f * PI.toFloat())
    drawText(tx.tap, alpha = inA * pulse * fade, topLeft = Offset((W - tx.tap.size.width) / 2f, 770f))
}
