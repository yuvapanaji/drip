package com.srini.drip.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle as UiTextStyle
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/** A drop shape that fills a [w]×[h] box. */
internal fun dropPath(w: Float, h: Float, inset: Float = 0f): Path {
    val r = minOf(w, h * 0.8f) * 0.4f - inset
    val cx = w / 2f
    val cy = h - r - h * 0.06f - inset
    val top = h * 0.06f + inset
    return Path().apply {
        moveTo(cx, top)
        cubicTo(cx + r * 0.25f, cy - r * 1.2f, cx + r, cy - r * 0.7f, cx + r, cy)
        cubicTo(cx + r, cy + r * 0.56f, cx + r * 0.56f, cy + r, cx, cy + r)
        cubicTo(cx - r * 0.56f, cy + r, cx - r, cy + r * 0.56f, cx - r, cy)
        cubicTo(cx - r, cy - r * 0.7f, cx - r * 0.25f, cy - r * 1.2f, cx, top)
        close()
    }
}

/**
 * One drop per color of a run, each filled with that color up to the match %, with a sparkle on
 * vanished (95%+) ones. Drip's own result row: no grading squares.
 */
@Composable
fun MatchDrops(
    items: List<Pair<Color, Double>>,
    outline: Color,
    modifier: Modifier = Modifier,
    dropSize: Dp = 26.dp,
    reduceMotion: Boolean = false,
) {
    val vanished = items.count { it.second >= 95.0 }
    Row(
        modifier.clearAndSetSemantics {
            contentDescription = "${items.size} colors: " + items.joinToString(", ") { "${it.second.roundToInt()}%" } +
                if (vanished > 0) ". $vanished vanished" else ""
        },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items.forEachIndexed { i, (color, match) ->
            val fill = remember { Animatable(if (reduceMotion) 1f else 0f) }
            LaunchedEffect(match) {
                if (!reduceMotion) {
                    delay(120L * i)
                    fill.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
                }
            }
            Canvas(Modifier.size(dropSize * 0.82f, dropSize)) {
                val path = dropPath(size.width, size.height)
                val level = (match / 100.0).toFloat().coerceIn(0.08f, 1f) * fill.value
                clipPath(path) {
                    drawRect(outline.copy(alpha = 0.08f))
                    val top = size.height * (1f - level)
                    drawRect(color, topLeft = Offset(0f, top), size = Size(size.width, size.height - top))
                }
                drawPath(path, outline.copy(alpha = 0.35f), style = Stroke(width = 1.4.dp.toPx()))
                if (match >= 95.0 && fill.value > 0.95f) {
                    drawSparkle(Offset(size.width * 0.86f, size.height * 0.16f), size.width * 0.26f, outline)
                }
            }
        }
    }
}

/** A four-pointed sparkle. */
internal fun DrawScope.drawSparkle(c: Offset, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y - r)
        quadraticTo(c.x, c.y, c.x + r, c.y)
        quadraticTo(c.x, c.y, c.x, c.y + r)
        quadraticTo(c.x, c.y, c.x - r, c.y)
        quadraticTo(c.x, c.y, c.x, c.y - r)
        close()
    }
    drawPath(p, color)
}

/** One day in the week strip. */
data class WeekDay(val date: LocalDate, val swatch: Color?, val isToday: Boolean)

/**
 * The last 7 days as paint dots: finished days show that day's best mix, today has a ring,
 * missed days stay empty. A colorful streak tracker instead of squares.
 */
@Composable
fun WeekStrip(days: List<WeekDay>, ink: Color, modifier: Modifier = Modifier, reduceMotion: Boolean = false) {
    Row(
        modifier.clearAndSetSemantics {
            contentDescription = "This week: ${days.count { it.swatch != null }} of ${days.size} days played"
        },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        days.forEachIndexed { i, d ->
            val pop = remember { Animatable(if (reduceMotion) 1f else 0f) }
            LaunchedEffect(d.swatch) {
                if (!reduceMotion) {
                    delay(60L * i)
                    pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 300f))
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(Modifier.size(22.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value }) {
                    val r = size.minDimension / 2f
                    if (d.swatch != null) {
                        drawCircle(d.swatch, radius = r * 0.9f)
                        drawCircle(Color.White.copy(alpha = 0.4f), radius = r * 0.22f, center = Offset(r * 0.7f, r * 0.7f))
                    } else {
                        drawCircle(ink.copy(alpha = 0.22f), radius = r * 0.8f, style = Stroke(width = 1.5.dp.toPx()))
                    }
                    if (d.isToday) drawCircle(ink, radius = r, style = Stroke(width = 2.dp.toPx()))
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    d.date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    fontSize = 10.sp,
                    fontWeight = if (d.isToday) FontWeight.ExtraBold else FontWeight.Normal,
                    color = ink.copy(alpha = if (d.isToday) 1f else 0.6f),
                )
            }
        }
    }
}

/**
 * The streak counter: a warm, flickering paint drop with the number inside. Grows a little with
 * longer streaks; grey and still when there's no streak.
 */
@Composable
fun StreakBadge(days: Int, modifier: Modifier = Modifier, size: Dp = 40.dp, reduceMotion: Boolean = false) {
    val flicker by rememberInfiniteTransition(label = "flame").animateFloat(
        initialValue = -1f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "flicker",
    )
    val f = if (reduceMotion || days == 0) 0f else flicker
    val grow = when {
        days >= 30 -> 1.25f
        days >= 7 -> 1.12f
        else -> 1f
    }
    Box(
        modifier
            .size(size * grow)
            .graphicsLayer {
                rotationZ = f * 4f
                scaleY = 1f + f * 0.04f
            }
            .clearAndSetSemantics { }, // decorative: the text beside it always says the streak
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.matchParentSize()) {
            val path = dropPath(this.size.width, this.size.height)
            val colors = if (days > 0) listOf(Color(0xFFFFB020), Color(0xFFE8533A), Color(0xFFC81E5B)) else
                listOf(Color(0xFFB9B3A8), Color(0xFF8A8479), Color(0xFF6B665D))
            drawPath(path, Brush.verticalGradient(colors, startY = 0f, endY = this.size.height))
            drawPath(path, Color.Black.copy(alpha = 0.12f), style = Stroke(width = 1.dp.toPx()))
            drawCircle(Color.White.copy(alpha = 0.5f), radius = this.size.width * 0.07f, center = Offset(this.size.width * 0.36f, this.size.height * 0.55f))
        }
        Text(
            "$days",
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (size.value * grow * 0.36f).sp,
            style = UiTextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.35f), Offset(0f, 2f), 4f)),
            modifier = Modifier.padding(top = size * grow * 0.18f),
        )
    }
}
