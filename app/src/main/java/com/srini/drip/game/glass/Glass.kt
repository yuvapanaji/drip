package com.srini.drip.game.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.srini.drip.engine.PaintMixer
import com.srini.drip.engine.Pigment
import com.srini.drip.ui.theme.pigmentColor
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/** Tells the glass that the drops changed. [serial] increases on every change; [added] is null for undo/empty. */
data class DropChange(val serial: Int, val added: Pigment?)

/** How full the glass looks with 12 drops (leaves a little rim). */
private const val MAX_FILL = 0.88f

private class FallingDrop(val color: Color) {
    val progress = Animatable(0f)
}

private class Splash(val color: Color) {
    val progress = Animatable(0f)
}

private class GlassFx(initialColor: Color, initialLevel: Float) {
    val falling = mutableStateListOf<FallingDrop>()
    val splashes = mutableStateListOf<Splash>()
    var fromColor by mutableStateOf(initialColor)
    var toColor by mutableStateOf(initialColor)
    val swirl = Animatable(1f)
    val level = Animatable(initialLevel)
    var time by mutableFloatStateOf(0f)
    var tilt by mutableFloatStateOf(0f)
    var wave by mutableFloatStateOf(0f)

    fun shownColor(): Color = lerp(fromColor, toColor, swirl.value.coerceIn(0f, 1f))
}

/**
 * The glass in the middle of the screen. It is drawn with a thin outline only, so when the mix matches
 * the background the liquid seems to vanish. Drops fall in from the top, splash, and swirl their color in.
 *
 * @param vanish 0..1 fades the outline away (used to celebrate a near-perfect match).
 */
@Composable
fun Glass(
    dropCount: Int,
    mixColor: Color,
    change: DropChange,
    outline: Color,
    vanish: Float,
    reduceMotion: Boolean,
    sloshEnabled: Boolean,
    onDropLanded: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val fx = remember { GlassFx(mixColor, dropCount.toFloat() / PaintMixer.MAX_DROPS) }
    val swirlBrushes = remember { SwirlBrushFactory() }
    val latestMix by rememberUpdatedState(mixColor)
    val latestCount by rememberUpdatedState(dropCount)
    val latestOnLanded by rememberUpdatedState(onDropLanded)
    val tiltTarget = rememberTilt(enabled = sloshEnabled && !reduceMotion)
    val handledSerial = remember { intArrayOf(change.serial) }

    fun settle(splashColor: Color?) {
        val count = latestCount
        val targetLevel = count.toFloat() / PaintMixer.MAX_DROPS
        val wasEmpty = fx.level.value < 0.02f && fx.level.targetValue < 0.02f
        when {
            count == 0 -> Unit // draining: keep the color while the level drops
            wasEmpty || reduceMotion -> {
                fx.fromColor = latestMix
                fx.toColor = latestMix
                scope.launch { fx.swirl.snapTo(1f) }
            }
            else -> {
                fx.fromColor = fx.shownColor()
                fx.toColor = latestMix
                scope.launch {
                    fx.swirl.snapTo(0f)
                    fx.swirl.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
                }
            }
        }
        scope.launch {
            if (reduceMotion) fx.level.snapTo(targetLevel)
            else fx.level.animateTo(targetLevel, spring(dampingRatio = 0.55f, stiffness = 260f))
        }
        if (splashColor != null && !reduceMotion) {
            val s = Splash(splashColor)
            fx.splashes.add(s)
            fx.wave = (fx.wave + 0.9f).coerceAtMost(1.6f)
            scope.launch {
                s.progress.animateTo(1f, tween(durationMillis = 380))
                fx.splashes.remove(s)
            }
        }
    }

    LaunchedEffect(change.serial) {
        if (change.serial == handledSerial[0]) return@LaunchedEffect
        handledSerial[0] = change.serial
        val added = change.added
        if (added != null && !reduceMotion) {
            val drop = FallingDrop(pigmentColor(added))
            fx.falling.add(drop)
            scope.launch {
                drop.progress.animateTo(1f, tween(durationMillis = 300, easing = CubicBezierEasing(0.55f, 0f, 1f, 0.7f)))
                fx.falling.remove(drop)
                latestOnLanded()
                settle(drop.color)
            }
        } else {
            if (added != null) latestOnLanded()
            settle(null)
        }
    }

    // Gentle life: tilt follows the phone smoothly, waves decay after splashes.
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0.016f else ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                last = now
                fx.time += dt
                val prev = fx.tilt
                fx.tilt += (tiltTarget.value * 0.45f - fx.tilt) * min(1f, dt * 5f)
                fx.wave = (fx.wave * exp(-dt * 2.4f) + abs(fx.tilt - prev) * 6f).coerceAtMost(1.6f)
            }
        }
    }

    Spacer(
        modifier
            .semantics { contentDescription = "Glass with $dropCount of ${PaintMixer.MAX_DROPS} drops" }
            .drawWithCache {
                val g = GlassGeometry(size, maxWidthPx = 380.dp.toPx())
                val liquid = Path()
                onDrawBehind {
                    drawGlass(g, liquid, fx, swirlBrushes, outline, vanish, reduceMotion)
                }
            },
    )
}

/** Glass shape for a given canvas size: a slightly tapered tumbler, bottom-centered. */
private class GlassGeometry(size: Size, maxWidthPx: Float) {
    val width: Float = minOf(size.width * 0.6f, size.height * 0.74f * 0.76f, maxWidthPx)
    val height: Float = width / 0.76f
    val cx: Float = size.width / 2f
    val bottom: Float = size.height - (size.height - height) * 0.35f
    val top: Float = bottom - height
    val left: Float = cx - width / 2f
    val right: Float = cx + width / 2f
    private val bottomHalf = width * 0.41f
    private val corner = width * 0.2f

    /** Closed shape used to clip the liquid. */
    val body: Path = Path().apply {
        moveTo(left, top)
        lineTo(right, top)
        lineTo(cx + bottomHalf, bottom - corner)
        quadraticTo(cx + bottomHalf, bottom, cx + bottomHalf - corner, bottom)
        lineTo(cx - bottomHalf + corner, bottom)
        quadraticTo(cx - bottomHalf, bottom, cx - bottomHalf, bottom - corner)
        close()
    }

    /** Open outline (no line across the top). */
    val outline: Path = Path().apply {
        moveTo(left, top)
        lineTo(cx - bottomHalf, bottom - corner)
        quadraticTo(cx - bottomHalf, bottom, cx - bottomHalf + corner, bottom)
        lineTo(cx + bottomHalf - corner, bottom)
        quadraticTo(cx + bottomHalf, bottom, cx + bottomHalf, bottom - corner)
        lineTo(right, top)
    }

    val rim: Rect = Rect(left, top - width * 0.05f, right, top + width * 0.05f)

    fun levelY(level: Float): Float = bottom - level * height * MAX_FILL
}

private fun DrawScope.drawGlass(
    g: GlassGeometry,
    liquid: Path,
    fx: GlassFx,
    swirlBrushes: SwirlBrushFactory,
    outline: Color,
    vanish: Float,
    reduceMotion: Boolean,
) {
    val level = fx.level.value.coerceIn(0f, 1f)
    val levelY = g.levelY(level)
    val slope = fx.tilt
    val waveAmp = if (reduceMotion) 0f else g.width * (0.004f + 0.02f * fx.wave)
    val time = fx.time
    val show = 1f - vanish

    fun surfaceY(x: Float): Float =
        levelY + slope * (x - g.cx) + waveAmp * sin((x - g.left) / g.width * 2f * PI.toFloat() * 1.2f + time * 4.5f)

    val impact = Offset(g.cx, surfaceY(g.cx))

    // 1. Liquid (clipped to the glass).
    if (level > 0.003f) {
        liquid.rewind()
        val step = g.width / 24f
        var x = g.left - step
        liquid.moveTo(x, surfaceY(x))
        while (x < g.right + step) {
            x += step
            liquid.lineTo(x, surfaceY(x))
        }
        liquid.lineTo(g.right + step, g.bottom + 4f)
        liquid.lineTo(g.left - step, g.bottom + 4f)
        liquid.close()

        clipPath(g.body) {
            val p = fx.swirl.value
            if (p >= 0.999f) {
                drawPath(liquid, fx.toColor)
            } else {
                val brush: Brush? = swirlBrushes.brush(impact, g.width * 0.75f, p, time, fx.fromColor, fx.toColor)
                if (brush != null) {
                    drawPath(liquid, brush)
                } else {
                    drawSwirlFallback(liquid, impact, g.width, p, fx.fromColor, fx.toColor)
                }
            }
            // A few lazy bubbles rising through the paint (hidden when the glass vanishes).
            if (!reduceMotion && show > 0.5f) {
                val depth = g.bottom - levelY
                if (depth > g.height * 0.08f) {
                    for (i in 0 until 5) {
                        val speed = 0.12f + 0.05f * i
                        val phase = ((time * speed + i * 0.37f) % 1f)
                        val bx = g.left + g.width * (0.25f + 0.12f * i) + sin(time * 1.3f + i) * g.width * 0.02f
                        val by = g.bottom - depth * phase
                        val br = g.width * (0.008f + 0.004f * (i % 3)) * (0.6f + 0.4f * phase)
                        drawCircle(Color.White.copy(alpha = 0.22f * show * (1f - phase * 0.6f)), radius = br, center = Offset(bx, by))
                    }
                }
            }
            // Thin bright meniscus line.
            drawPath(
                Path().apply {
                    moveTo(g.left, surfaceY(g.left))
                    var sx = g.left
                    while (sx < g.right) { sx += g.width / 24f; lineTo(sx, surfaceY(sx)) }
                },
                Color.White.copy(alpha = 0.28f * show),
                style = Stroke(width = 2f),
            )
            // Splash ripples on the surface.
            fx.splashes.forEach { s ->
                val sp = s.progress.value
                val w = g.width * (0.15f + 0.75f * sp)
                drawOval(
                    color = Color.White.copy(alpha = 0.45f * (1f - sp)),
                    topLeft = Offset(impact.x - w / 2f, impact.y - w * 0.07f),
                    size = Size(w, w * 0.14f),
                    style = Stroke(width = 2.5f),
                )
            }
        }
    }

    // 2. The glass itself: thin and subtle so it can disappear.
    if (show > 0.01f) {
        val stroke = Stroke(width = 1.6f * density, cap = StrokeCap.Round)
        drawPath(g.outline, outline.copy(alpha = 0.32f * show), style = stroke)
        drawOval(outline.copy(alpha = 0.22f * show), g.rim.topLeft, g.rim.size, style = Stroke(width = 1.2f * density))
        // Soft vertical gloss on the left wall.
        drawLine(
            Color.White.copy(alpha = 0.16f * show),
            start = Offset(g.left + g.width * 0.1f, g.top + g.height * 0.16f),
            end = Offset(g.left + g.width * 0.135f, g.top + g.height * 0.5f),
            strokeWidth = g.width * 0.025f,
            cap = StrokeCap.Round,
        )
    }

    // 3. Falling drops.
    val dropR = g.width * 0.055f
    fx.falling.forEach { d ->
        val t = d.progress.value
        val startY = -dropR * 3f
        val y = startY + (impact.y - dropR - startY) * t
        drawDrop(Offset(g.cx, y), dropR, stretch = 1f + 0.35f * t, color = d.color, outline = outline)
    }

    // 4. Splash droplets flying up out of the liquid.
    fx.splashes.forEach { s ->
        val p = s.progress.value
        for (i in 0 until 7) {
            val a = (-150f + i * 20f) * (PI.toFloat() / 180f)
            val speed = g.width * (0.28f + 0.06f * (i % 3))
            val x = impact.x + cos(a) * speed * p
            val y = impact.y + sin(a) * speed * p + g.width * 0.55f * p * p
            val r = dropR * 0.42f * (1f - p)
            // Droplets that fall back below the surface rejoin the liquid.
            if (r > 0.5f && y < impact.y) drawCircle(s.color.copy(alpha = 1f - p * 0.6f), radius = r, center = Offset(x, y))
        }
    }
}

/** Older phones: the new color blooms out from the impact point with curly arms. */
private fun DrawScope.drawSwirlFallback(liquid: Path, center: Offset, width: Float, p: Float, from: Color, to: Color) {
    drawPath(liquid, from)
    clipPath(liquid) {
        val radius = width * (0.1f + 1.1f * p)
        drawCircle(
            brush = Brush.radialGradient(
                0f to to, 0.7f to to, 1f to to.copy(alpha = 0f),
                center = center, radius = radius,
            ),
            radius = radius,
            center = center,
        )
        val armWidth = width * 0.12f * (1f - p)
        if (armWidth > 0.5f) {
            for (i in 0 until 3) {
                val r = radius * (0.9f + 0.25f * i)
                drawArc(
                    color = to,
                    startAngle = i * 120f + p * 300f,
                    sweepAngle = 80f,
                    useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = armWidth, cap = StrokeCap.Round),
                )
            }
        }
    }
}

private fun DrawScope.drawDrop(center: Offset, r: Float, stretch: Float, color: Color, outline: Color) {
    val cx = center.x
    val cy = center.y
    val tipY = cy - r * 2.1f * stretch
    val path = Path().apply {
        moveTo(cx, tipY)
        cubicTo(cx + r * 0.3f, cy - r * 1.3f * stretch, cx + r, cy - r * 0.75f, cx + r, cy)
        cubicTo(cx + r, cy + r * 0.56f, cx + r * 0.56f, cy + r, cx, cy + r)
        cubicTo(cx - r * 0.56f, cy + r, cx - r, cy + r * 0.56f, cx - r, cy)
        cubicTo(cx - r, cy - r * 0.75f, cx - r * 0.3f, cy - r * 1.3f * stretch, cx, tipY)
        close()
    }
    drawPath(path, color)
    drawPath(path, outline.copy(alpha = 0.25f), style = Stroke(width = 1.2f * density))
    drawCircle(Color.White.copy(alpha = 0.5f), radius = r * 0.22f, center = Offset(cx - r * 0.35f, cy - r * 0.2f))
}
