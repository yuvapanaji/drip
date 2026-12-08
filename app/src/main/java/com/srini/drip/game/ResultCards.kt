package com.srini.drip.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.srini.drip.engine.Pigment
import com.srini.drip.engine.Rgb
import com.srini.drip.engine.Target
import com.srini.drip.ui.components.DripIcons
import com.srini.drip.ui.components.DripPill
import com.srini.drip.ui.components.PigmentDrop
import com.srini.drip.ui.theme.pigmentName
import com.srini.drip.ui.theme.toColor
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale

/** A fun word for how close the mix was (Endless: pass/fail against [required]). */
fun matchWord(match: Double, passed: Boolean, required: Double): String = when {
    match >= 98.0 -> "Vanished!"
    match >= 95.0 -> "Perfect pour!"
    passed && match >= 90.0 -> "Lovely mix!"
    passed -> "Nice one!"
    match >= required - 4.0 -> "So close!"
    else -> "Not quite…"
}

/** Daily has no pass/fail: just encouragement. */
fun dailyWord(match: Double): String = when {
    match >= 98.0 -> "Vanished!"
    match >= 95.0 -> "Perfect pour!"
    match >= 90.0 -> "Lovely mix!"
    match >= 80.0 -> "Nice one!"
    match >= 65.0 -> "Getting there"
    else -> "Tricky one!"
}

/** Card shape shared by the result and game-over cards (paper in light mode, ink in dark). Scrolls with huge fonts. */
@Composable
fun DripCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.88f).dp
    Box(
        modifier
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .padding(12.dp)
            .heightIn(max = maxHeight)
            .clip(RoundedCornerShape(36.dp))
            .background(MaterialTheme.colorScheme.surface)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 26.dp),
    ) { content() }
}

/** Springs from 0 to 1 after [delayMillis]. */
@Composable
fun rememberPop(delayMillis: Int, reduceMotion: Boolean, damping: Float = 0.5f): Animatable<Float, *> {
    val a = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (reduceMotion) return@LaunchedEffect
        delay(delayMillis.toLong())
        a.animateTo(1f, spring(dampingRatio = damping, stiffness = 260f))
    }
    return a
}

/** Counts a number up from 0 for a satisfying reveal. */
@Composable
fun rememberCountUp(value: Float, durationMillis: Int, delayMillis: Int, reduceMotion: Boolean): Float {
    val a = remember { Animatable(if (reduceMotion) value else 0f) }
    LaunchedEffect(value) {
        if (reduceMotion) {
            a.snapTo(value)
            return@LaunchedEffect
        }
        delay(delayMillis.toLong())
        a.animateTo(value, tween(durationMillis, easing = FastOutSlowInEasing))
    }
    return a.value
}

/**
 * Result of one target: headline, your mix next to the target, match %, chips, and the secret recipe.
 */
@Composable
fun ResultCard(
    headline: String,
    mix: Rgb,
    target: Target,
    match: Double,
    chips: List<String>,
    note: String?,
    dropsUsed: Int,
    thrifty: Boolean,
    buttonText: String,
    reduceMotion: Boolean,
    onContinue: () -> Unit,
    extra: (@Composable () -> Unit)? = null,
) {
    val ink = MaterialTheme.colorScheme.onSurface
    val paper = MaterialTheme.colorScheme.surface
    val title = rememberPop(80, reduceMotion, damping = 0.4f)
    val swatches = rememberPop(150, reduceMotion, damping = 0.55f)
    val shownMatch = rememberCountUp(match.toFloat(), 800, 200, reduceMotion)

    DripCard(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(
                headline,
                style = MaterialTheme.typography.headlineLarge,
                color = ink,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .semantics { heading() }
                    .graphicsLayer {
                        val s = 0.4f + 0.6f * title.value
                        scaleX = s
                        scaleY = s
                        alpha = title.value.coerceIn(0f, 1f)
                    },
            )
            Spacer(Modifier.height(16.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.semantics(mergeDescendants = true) {
                    contentDescription = "Your mix next to the target color"
                },
            ) {
                // They start apart and spring together.
                Swatch(mix.toColor(), "you", ink, Modifier.offset(x = (-36 * (1 - swatches.value)).dp))
                Spacer(Modifier.size(14.dp))
                Swatch(target.color.toColor(), "target", ink, Modifier.offset(x = (36 * (1 - swatches.value)).dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(
                String.format(Locale.getDefault(), "%.1f%%", shownMatch),
                style = MaterialTheme.typography.displayMedium,
                color = ink,
                modifier = Modifier.semantics {
                    contentDescription = String.format(Locale.getDefault(), "%.1f percent match", match)
                },
            )
            if (chips.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    chips.forEachIndexed { i, c ->
                        val pop = rememberPop(500 + i * 220, reduceMotion, damping = 0.4f)
                        Chip(c, ink, paper, Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value })
                    }
                }
            }
            if (note != null) {
                Spacer(Modifier.height(6.dp))
                Text(note, style = MaterialTheme.typography.titleSmall, color = ink.copy(alpha = 0.75f), textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(20.dp))
            RecipeReveal(target.recipe.toDrops(), dropsUsed, thrifty, ink, reduceMotion)
            if (extra != null) {
                Spacer(Modifier.height(16.dp))
                extra()
            }
            Spacer(Modifier.height(22.dp))
            DripPill(text = buttonText, container = ink, content = paper, onClick = onContinue, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun Swatch(color: Color, label: String, ink: Color, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Box(
            Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(color)
                .border(2.dp, ink.copy(alpha = 0.12f), CircleShape),
        )
        Spacer(Modifier.height(6.dp))
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.6f))
    }
}

@Composable
fun Chip(text: String, ink: Color, paper: Color, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = paper,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(ink)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    )
}

/** The hidden recipe: drops tumble in one by one, so players learn how the color was made. */
@Composable
private fun RecipeReveal(drops: List<Pigment>, used: Int, thrifty: Boolean, ink: Color, reduceMotion: Boolean) {
    val counts = Pigment.ALL.filter { p -> drops.any { it == p } }
        .joinToString(", ") { p -> "${drops.count { it == p }} ${pigmentName(p).lowercase()}" }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "Secret recipe: $counts" },
    ) {
        Text("SECRET RECIPE", style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = 0.55f))
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            drops.forEachIndexed { i, p ->
                val fall = rememberPop(450 + i * 90, reduceMotion, damping = 0.42f)
                PigmentDrop(
                    pigment = p,
                    size = 26.dp,
                    outline = ink,
                    modifier = Modifier.graphicsLayer {
                        translationY = (1f - fall.value) * -40f * density
                        alpha = fall.value.coerceIn(0f, 1f)
                    },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        val diff = used - drops.size
        Text(
            when {
                thrifty && diff < 0 -> "Only $used drops. Thriftier than the recipe!"
                thrifty && diff == 0 -> "$used drops, same as the recipe"
                else -> "You used $used drops · recipe used ${drops.size}"
            },
            style = MaterialTheme.typography.bodySmall,
            color = ink.copy(alpha = 0.6f),
        )
    }
}

@Composable
fun UnlockBanner(ink: Color, reduceMotion: Boolean) {
    val pop = rememberPop(900, reduceMotion, damping = 0.35f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
            .clip(RoundedCornerShape(18.dp))
            .border(1.5.dp, ink.copy(alpha = 0.2f), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        PigmentDrop(Pigment.BLACK, 24.dp, ink)
        Spacer(Modifier.size(10.dp))
        Text("New paint unlocked: Black!", style = MaterialTheme.typography.titleSmall, color = ink)
    }
}

/** A badge that pops in and wiggles (New best!). */
@Composable
fun WiggleBadge(text: String, reduceMotion: Boolean, delayMillis: Int = 1300) {
    val ink = MaterialTheme.colorScheme.onSurface
    val paper = MaterialTheme.colorScheme.surface
    val badge = rememberPop(delayMillis, reduceMotion, damping = 0.35f)
    val wiggle by rememberInfiniteTransition(label = "wiggle").animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "wiggle",
    )
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = paper,
        modifier = Modifier
            .graphicsLayer {
                scaleX = badge.value
                scaleY = badge.value
                rotationZ = if (reduceMotion) 0f else wiggle
            }
            .clip(RoundedCornerShape(50))
            .background(ink)
            .padding(horizontal = 16.dp, vertical = 6.dp),
    )
}

@Composable
fun GameOverCard(
    score: Int,
    best: Int,
    isNewBest: Boolean,
    roundsCleared: Int,
    reduceMotion: Boolean,
    onPlayAgain: () -> Unit,
    onHome: () -> Unit,
) {
    val ink = MaterialTheme.colorScheme.onSurface
    val paper = MaterialTheme.colorScheme.surface
    val shownScore = rememberCountUp(score.toFloat(), 1100, 250, reduceMotion)
    val fmt = NumberFormat.getIntegerInstance()

    DripCard {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text("Out of drops!", style = MaterialTheme.typography.headlineLarge, color = ink, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(4.dp))
            Text("FINAL SCORE", style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = 0.55f))
            Text(
                fmt.format(shownScore.toInt()),
                style = MaterialTheme.typography.displayLarge,
                color = ink,
                modifier = Modifier.semantics { contentDescription = "Final score ${fmt.format(score)}" },
            )
            Spacer(Modifier.height(6.dp))
            if (isNewBest) {
                WiggleBadge("New best!", reduceMotion)
            } else {
                Text("Best ${fmt.format(best)}", style = MaterialTheme.typography.titleMedium, color = ink.copy(alpha = 0.7f))
            }
            Spacer(Modifier.height(10.dp))
            Text(
                if (roundsCleared == 1) "1 round cleared" else "$roundsCleared rounds cleared",
                style = MaterialTheme.typography.bodyMedium,
                color = ink.copy(alpha = 0.65f),
            )
            Spacer(Modifier.height(22.dp))
            DripPill(
                text = "Play again",
                icon = DripIcons.Drop,
                container = ink,
                content = paper,
                onClick = onPlayAgain,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            DripPill(
                text = "Home",
                icon = DripIcons.Home,
                container = ink.copy(alpha = 0.08f),
                content = ink,
                onClick = onHome,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
