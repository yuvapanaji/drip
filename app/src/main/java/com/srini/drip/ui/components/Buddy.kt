package com.srini.drip.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.srini.drip.ui.theme.DripColors
import kotlinx.coroutines.launch

/** How Dot, the Drip mascot, feels right now. */
enum class BuddyMood { HAPPY, ECSTATIC, SAD, CURIOUS }

/**
 * Dot: a little paint drop with a face. Blinks, looks around, bounces when thrilled, droops when sad.
 * Tap it for a squish (and whatever [onTap] does).
 */
@Composable
fun DripBuddy(
    color: Color,
    mood: BuddyMood,
    size: Dp,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false,
    onTap: (() -> Unit)? = null,
) {
    val t = rememberInfiniteTransition(label = "buddy")
    // Blink: eyes open most of the time, a quick blink every few seconds.
    val blink by t.animateFloat(
        initialValue = 1f, targetValue = 1f,
        animationSpec = infiniteRepeatable(keyframes {
            durationMillis = 4200
            1f at 3800
            0.1f at 3900
            1f at 4000
        }),
        label = "blink",
    )
    // Eyes drift left and right, curious.
    val look by t.animateFloat(
        initialValue = -1f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "look",
    )
    // Idle breathing, or a hop when thrilled.
    val bob by t.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(if (mood == BuddyMood.ECSTATIC) 520 else 1800, easing = if (mood == BuddyMood.ECSTATIC) LinearEasing else FastOutSlowInEasing),
            RepeatMode.Reverse,
        ),
        label = "bob",
    )
    val squish = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val still = reduceMotion

    Canvas(
        modifier
            .size(size)
            .graphicsLayer {
                val b = if (still) 0f else bob
                val s = squish.value
                val breathe = when (mood) {
                    BuddyMood.SAD -> 0.96f
                    BuddyMood.ECSTATIC -> 1f
                    else -> 1f + 0.03f * b
                }
                translationY = if (mood == BuddyMood.ECSTATIC) -b * this.size.height * 0.12f else 0f
                scaleX = 1f + 0.12f * s
                scaleY = breathe * (1f - 0.14f * s)
                rotationZ = if (mood == BuddyMood.HAPPY) (b - 0.5f) * 6f else 0f
                transformOrigin = TransformOrigin(0.5f, 1f)
            }
            .then(
                if (onTap != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClickLabel = "show a paint fact",
                    ) {
                        scope.launch {
                            squish.snapTo(1f)
                            squish.animateTo(0f, spring(dampingRatio = 0.3f, stiffness = 400f))
                        }
                        onTap()
                    }
                } else Modifier,
            )
            .semantics { contentDescription = "Dot, the Drip mascot, looking ${mood.name.lowercase()}" },
    ) {
        drawBuddy(color, mood, if (still) 1f else blink, if (still) 0f else look)
    }
}

private fun DrawScope.drawBuddy(body: Color, mood: BuddyMood, blink: Float, look: Float) {
    val w = size.width
    val h = size.height
    val r = minOf(w * 0.4f, h * 0.33f)
    val cx = w / 2f
    val cy = h - r - h * 0.04f
    val top = h * 0.04f

    // Body: a fat drop.
    val drop = Path().apply {
        moveTo(cx, top)
        cubicTo(cx + r * 0.3f, cy - r * 1.25f, cx + r, cy - r * 0.75f, cx + r, cy)
        cubicTo(cx + r, cy + r * 0.56f, cx + r * 0.56f, cy + r, cx, cy + r)
        cubicTo(cx - r * 0.56f, cy + r, cx - r, cy + r * 0.56f, cx - r, cy)
        cubicTo(cx - r, cy - r * 0.75f, cx - r * 0.3f, cy - r * 1.25f, cx, top)
        close()
    }
    drawPath(drop, body)
    drawPath(drop, DripColors.Ink.copy(alpha = 0.18f), style = Stroke(width = r * 0.06f))
    drawCircle(Color.White.copy(alpha = 0.45f), radius = r * 0.16f, center = Offset(cx - r * 0.5f, cy - r * 0.35f))

    val face = if (body.luminance() > 0.35f) DripColors.Ink else Color.White
    val eyeY = cy - r * 0.05f
    val eyeDx = r * 0.36f
    val eyeR = r * 0.2f

    when (mood) {
        BuddyMood.ECSTATIC -> {
            // Happy closed eyes: ^ ^
            for (sx in listOf(-1f, 1f)) {
                val ex = cx + sx * eyeDx
                drawArc(
                    face, 200f, 140f, false,
                    topLeft = Offset(ex - eyeR, eyeY - eyeR * 0.6f), size = Size(eyeR * 2, eyeR * 1.6f),
                    style = Stroke(width = r * 0.09f, cap = StrokeCap.Round),
                )
            }
        }
        else -> {
            for (sx in listOf(-1f, 1f)) {
                val ex = cx + sx * eyeDx
                val eh = eyeR * 2 * blink.coerceIn(0.1f, 1f)
                drawOval(Color.White, topLeft = Offset(ex - eyeR, eyeY - eh / 2), size = Size(eyeR * 2, eh))
                if (blink > 0.3f) {
                    val py = if (mood == BuddyMood.SAD) eyeY + eyeR * 0.3f else eyeY
                    drawCircle(DripColors.Ink, radius = eyeR * 0.55f, center = Offset(ex + look * eyeR * 0.35f, py))
                    drawCircle(Color.White, radius = eyeR * 0.18f, center = Offset(ex + look * eyeR * 0.35f - eyeR * 0.2f, py - eyeR * 0.2f))
                }
            }
        }
    }

    // Blush on happy faces.
    if (mood == BuddyMood.HAPPY || mood == BuddyMood.ECSTATIC) {
        for (sx in listOf(-1f, 1f)) {
            drawOval(
                Color(0xFFFF7A9C).copy(alpha = 0.45f),
                topLeft = Offset(cx + sx * r * 0.62f - r * 0.14f, eyeY + r * 0.22f),
                size = Size(r * 0.28f, r * 0.14f),
            )
        }
    }

    val mouthY = cy + r * 0.38f
    val mouthStroke = Stroke(width = r * 0.08f, cap = StrokeCap.Round)
    when (mood) {
        BuddyMood.HAPPY -> drawArc(face, 20f, 140f, false, Offset(cx - r * 0.28f, mouthY - r * 0.22f), Size(r * 0.56f, r * 0.36f), style = mouthStroke)
        BuddyMood.ECSTATIC -> {
            val m = Path().apply {
                moveTo(cx - r * 0.32f, mouthY - r * 0.08f)
                quadraticTo(cx, mouthY + r * 0.42f, cx + r * 0.32f, mouthY - r * 0.08f)
                close()
            }
            drawPath(m, face)
            drawCircle(Color(0xFFFF7A9C), radius = r * 0.09f, center = Offset(cx, mouthY + r * 0.13f))
        }
        BuddyMood.SAD -> {
            drawArc(face, 200f, 140f, false, Offset(cx - r * 0.24f, mouthY - r * 0.02f), Size(r * 0.48f, r * 0.3f), style = mouthStroke)
            // A single tiny tear.
            drawCircle(Color(0xFF7FC4FF), radius = r * 0.07f, center = Offset(cx + eyeDx + r * 0.05f, eyeY + eyeR * 1.4f))
        }
        BuddyMood.CURIOUS -> drawOval(face, topLeft = Offset(cx - r * 0.09f, mouthY - r * 0.06f), size = Size(r * 0.18f, r * 0.2f))
    }
}
