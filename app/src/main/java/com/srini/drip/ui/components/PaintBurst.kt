package com.srini.drip.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private class Particle(
    val angle: Float,
    val speed: Float,
    val size: Float,
    val color: Color,
    val spin: Float,
    val stretch: Float,
)

/**
 * A celebratory burst of paint blobs flying out of a point and falling with gravity.
 * Fires each time [trigger] changes to a new positive value.
 *
 * @param origin where the burst starts, as fractions of the overlay size.
 */
@Composable
fun PaintBurst(
    trigger: Int,
    count: Int,
    colors: List<Color>,
    origin: Offset,
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(1f) }
    val particles = remember(trigger) {
        val rnd = Random(trigger * 31 + 7)
        List(count) {
            Particle(
                angle = (-90f + (rnd.nextFloat() - 0.5f) * 220f) * (PI.toFloat() / 180f),
                speed = 0.35f + rnd.nextFloat() * 0.55f,
                size = 0.012f + rnd.nextFloat() * 0.018f,
                color = colors[rnd.nextInt(colors.size)],
                spin = (rnd.nextFloat() - 0.5f) * 720f,
                stretch = 1f + rnd.nextFloat() * 0.8f,
            )
        }
    }
    LaunchedEffect(trigger) {
        if (trigger <= 0) return@LaunchedEffect
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 1500, easing = LinearEasing))
    }
    Spacer(
        modifier.drawBehind {
            val p = progress.value
            if (p >= 1f) return@drawBehind
            val unit = size.minDimension
            val o = Offset(size.width * origin.x, size.height * origin.y)
            val t = p * 1.5f
            particles.forEach { q ->
                val x = o.x + cos(q.angle) * q.speed * unit * t
                val y = o.y + sin(q.angle) * q.speed * unit * t + 0.9f * unit * t * t
                val r = q.size * unit * (1f - p * 0.5f)
                val alpha = (1f - p * p).coerceIn(0f, 1f)
                rotate(q.spin * p, pivot = Offset(x, y)) {
                    drawOval(
                        color = q.color.copy(alpha = alpha),
                        topLeft = Offset(x - r * q.stretch, y - r),
                        size = Size(r * 2f * q.stretch, r * 2f),
                    )
                }
            }
        },
    )
}
