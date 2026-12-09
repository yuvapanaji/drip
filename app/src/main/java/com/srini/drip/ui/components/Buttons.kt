package com.srini.drip.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.srini.drip.engine.Pigment
import com.srini.drip.ui.theme.pigmentColor
import com.srini.drip.ui.theme.pigmentName
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Squash-and-stretch while pressed: everything tappable in Drip feels soft. */
@Composable
private fun Modifier.squish(interaction: MutableInteractionSource, extra: Float = 0f, strength: Float = 1f): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val p by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.35f, stiffness = 700f),
        label = "squish",
    )
    val v = max(p, extra) * strength
    return graphicsLayer {
        scaleX = 1f + 0.10f * v
        scaleY = 1f - 0.13f * v
        transformOrigin = TransformOrigin(0.5f, 0.85f)
    }
}

/** One big round paint blob. One tap = one drop. */
@Composable
fun PaintBlob(
    pigment: Pigment,
    size: Dp,
    enabled: Boolean,
    outline: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val bounce = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val color = pigmentColor(pigment)
    val seed = pigment.ordinal * 1.7f

    Canvas(
        modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.35f)
            .squish(interaction, extra = bounce.value)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    scope.launch {
                        bounce.snapTo(1f)
                        bounce.animateTo(0f, spring(dampingRatio = 0.3f, stiffness = 500f))
                    }
                    onClick()
                },
            )
            .semantics { contentDescription = pigmentName(pigment).lowercase().let { n -> "Add ${if (n.first() in "aeiou") "an" else "a"} $n drop" } },
    ) {
        val r = this.size.minDimension * 0.42f
        val c = Offset(this.size.width / 2f, this.size.height / 2f - r * 0.04f)

        // Soft shadow.
        drawOval(
            color = Color.Black.copy(alpha = 0.14f),
            topLeft = Offset(c.x - r * 0.85f, c.y + r * 0.78f),
            size = Size(r * 1.7f, r * 0.34f),
        )

        // Wobbly blob outline so it reads as paint, not a UI circle.
        val path = Path()
        val steps = 72
        for (i in 0..steps) {
            val a = (i.toFloat() / steps) * 2f * PI.toFloat()
            val rr = r * (1f + 0.035f * sin(3f * a + seed) + 0.02f * sin(5f * a + seed * 2f))
            val x = c.x + rr * cos(a)
            val y = c.y + rr * sin(a)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        // Soft 3D shading: lighter top-left, deeper bottom-right (button only; the paint itself stays exact).
        drawPath(
            path,
            Brush.radialGradient(
                0f to lerp(color, Color.White, 0.28f),
                0.55f to color,
                1f to lerp(color, Color.Black, 0.22f),
                center = Offset(c.x - r * 0.35f, c.y - r * 0.4f),
                radius = r * 1.75f,
            ),
        )
        drawPath(path, outline.copy(alpha = 0.22f), style = Stroke(width = 1.5.dp.toPx()))

        // Glossy highlight.
        val gloss = if (pigment == Pigment.BLACK || pigment == Pigment.BLUE) 0.35f else 0.6f
        rotate(-35f, pivot = Offset(c.x - r * 0.38f, c.y - r * 0.4f)) {
            drawOval(
                color = Color.White.copy(alpha = gloss),
                topLeft = Offset(c.x - r * 0.58f, c.y - r * 0.52f),
                size = Size(r * 0.42f, r * 0.24f),
            )
        }
        drawCircle(Color.White.copy(alpha = gloss * 0.8f), radius = r * 0.06f, center = Offset(c.x - r * 0.05f, c.y - r * 0.62f))
    }
}

/** Big filled pill: the main action on a screen (Done, Next, Play again). */
@Composable
fun DripPill(
    text: String,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier
            .heightIn(min = 56.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .squish(interaction, strength = 0.6f)
            .clip(RoundedCornerShape(50))
            .background(container)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 28.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = content, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
    }
}

/** Small round outline button with an icon (Undo, Empty). */
@Composable
fun RoundIconButton(
    icon: ImageVector,
    description: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 56.dp,
    outlined: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.35f)
            .squish(interaction, strength = 0.7f)
            .clip(CircleShape)
            .border(1.5.dp, color.copy(alpha = if (outlined) 0.45f else 0f), CircleShape)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
    }
}

/** A drop icon in a pigment's color (recipes, lives). */
@Composable
fun PigmentDrop(color: Color, size: Dp, outline: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val r = w * 0.36f
        val cx = w / 2f
        val cy = h - r - h * 0.06f
        val path = Path().apply {
            moveTo(cx, h * 0.06f)
            cubicTo(cx + r * 0.25f, cy - r * 1.2f, cx + r, cy - r * 0.7f, cx + r, cy)
            cubicTo(cx + r, cy + r * 0.56f, cx + r * 0.56f, cy + r, cx, cy + r)
            cubicTo(cx - r * 0.56f, cy + r, cx - r, cy + r * 0.56f, cx - r, cy)
            cubicTo(cx - r, cy - r * 0.7f, cx - r * 0.25f, cy - r * 1.2f, cx, h * 0.06f)
            close()
        }
        drawPath(path, color)
        drawPath(path, outline.copy(alpha = 0.3f), style = Stroke(width = 1.dp.toPx()))
        drawCircle(Color.White.copy(alpha = 0.45f), radius = r * 0.22f, center = Offset(cx - r * 0.38f, cy - r * 0.2f))
    }
}

@Composable
fun PigmentDrop(pigment: Pigment, size: Dp, outline: Color, modifier: Modifier = Modifier) =
    PigmentDrop(pigmentColor(pigment), size, outline, modifier)

/** Lives as little drops: filled = still have it. */
@Composable
fun LivesRow(lives: Int, max: Int, color: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Row(
        modifier.semantics(mergeDescendants = true) { contentDescription = "$lives of $max lives left" },
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        repeat(max) { i ->
            Icon(
                imageVector = if (i < lives) DripIcons.Drop else DripIcons.DropOutline,
                contentDescription = null,
                tint = color.copy(alpha = if (i < lives) 1f else 0.45f),
                modifier = Modifier.size(size),
            )
        }
    }
}
