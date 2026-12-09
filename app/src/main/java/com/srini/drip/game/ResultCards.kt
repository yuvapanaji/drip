package com.srini.drip.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import com.srini.drip.ui.LocalWindowSizeClass
import com.srini.drip.engine.Palette
import com.srini.drip.engine.PaintFacts
import com.srini.drip.engine.Pigment
import com.srini.drip.engine.Rgb
import com.srini.drip.engine.Target
import com.srini.drip.ui.components.BuddyMood
import com.srini.drip.ui.components.DripBuddy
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

/** Daily / Zen have no pass/fail: just encouragement. */
fun dailyWord(match: Double): String = when {
    match >= 98.0 -> "Vanished!"
    match >= 95.0 -> "Perfect pour!"
    match >= 90.0 -> "Lovely mix!"
    match >= 80.0 -> "Nice one!"
    match >= 65.0 -> "Getting there"
    else -> "Tricky one!"
}

fun moodFor(match: Double, good: Boolean): BuddyMood = when {
    match >= 95.0 -> BuddyMood.ECSTATIC
    good -> BuddyMood.HAPPY
    match >= 65.0 -> BuddyMood.CURIOUS
    else -> BuddyMood.SAD
}

/** Card shape shared by the result and end-of-game cards (paper in light mode, ink in dark). Scrolls with huge fonts. */
@Composable
fun DripCard(
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)? = null,
    maxWidth: Dp = 480.dp,
    content: @Composable () -> Unit,
) {
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.88f).dp
    Box(
        modifier
            .widthIn(max = maxWidth)
            .fillMaxWidth()
            .padding(12.dp)
            .heightIn(max = maxHeight)
            .clip(RoundedCornerShape(36.dp))
            .background(MaterialTheme.colorScheme.surface)
            .then(
                if (onTap != null) {
                    Modifier.clickable(remember { MutableInteractionSource() }, indication = null, onClick = onTap)
                } else Modifier,
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 22.dp),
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
 * Result of one color, kept short: Dot's reaction + the color's name, your mix vs the target with the
 * match in between, a few chips, the one-line secret recipe and a button that can fill up and continue
 * by itself ([autoAdvanceMillis]). Tapping anywhere on the card continues too.
 */
@OptIn(ExperimentalLayoutApi::class)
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
    mood: BuddyMood = moodFor(match, true),
    autoAdvanceMillis: Long? = null,
    extra: (@Composable () -> Unit)? = null,
) {
    val ink = MaterialTheme.colorScheme.onSurface
    val paper = MaterialTheme.colorScheme.surface
    val title = rememberPop(60, reduceMotion, damping = 0.4f)
    val swatches = rememberPop(120, reduceMotion, damping = 0.55f)
    val shownMatch = rememberCountUp(match.toFloat(), 650, 150, reduceMotion)

    DripCard(Modifier.semantics { liveRegion = LiveRegionMode.Polite }, onTap = onContinue) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DripBuddy(mix.toColor(), mood, 54.dp, reduceMotion = reduceMotion)
                Spacer(Modifier.width(10.dp))
                Column(
                    Modifier.graphicsLayer {
                        val s = 0.5f + 0.5f * title.value
                        scaleX = s; scaleY = s; alpha = title.value.coerceIn(0f, 1f)
                    },
                ) {
                    Text(headline, style = MaterialTheme.typography.headlineMedium, color = ink, modifier = Modifier.semantics { heading() })
                    Text("“${target.name}”", style = MaterialTheme.typography.bodyMedium, color = ink.copy(alpha = 0.65f))
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription = String.format(Locale.getDefault(), "Your mix next to the target: %.1f percent match", match)
                },
            ) {
                Swatch(mix.toColor(), "you", ink, Modifier.offset(x = (-28 * (1 - swatches.value)).dp))
                Text(
                    String.format(Locale.getDefault(), "%.1f%%", shownMatch),
                    style = MaterialTheme.typography.displaySmall,
                    color = ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                Swatch(target.color.toColor(), "target", ink, Modifier.offset(x = (28 * (1 - swatches.value)).dp))
            }
            if (chips.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    chips.forEachIndexed { i, c ->
                        val pop = rememberPop(350 + i * 180, reduceMotion, damping = 0.4f)
                        Chip(c, ink, paper, Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value })
                    }
                }
            }
            if (note != null) {
                Spacer(Modifier.height(6.dp))
                Text(note, style = MaterialTheme.typography.titleSmall, color = ink.copy(alpha = 0.75f), textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(14.dp))
            RecipeReveal(target.recipe.toDrops(), dropsUsed, thrifty, ink, reduceMotion)
            if (extra != null) {
                Spacer(Modifier.height(12.dp))
                extra()
            }
            Spacer(Modifier.height(16.dp))
            AutoPill(buttonText, ink, paper, autoAdvanceMillis, reduceMotion, onContinue)
        }
    }
}

/** A pill button that can fill up like a timer and press itself when full. */
@Composable
fun AutoPill(text: String, ink: Color, paper: Color, autoMillis: Long?, reduceMotion: Boolean, onClick: () -> Unit) {
    val latest by rememberUpdatedState(onClick)
    val fill = remember { Animatable(0f) }
    LaunchedEffect(autoMillis) {
        if (autoMillis == null) return@LaunchedEffect
        fill.animateTo(1f, tween(autoMillis.toInt(), easing = LinearEasing))
        latest()
    }
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(50))) {
        DripPill(text = text, container = ink, content = paper, onClick = onClick, modifier = Modifier.fillMaxWidth())
        if (autoMillis != null && !reduceMotion) {
            // The pill slowly fills with a lighter shade, like a timer.
            Box(
                Modifier
                    .matchParentSize()
                    .drawBehind { drawRect(paper.copy(alpha = 0.18f), size = Size(size.width * fill.value, size.height)) },
            )
        }
    }
}

@Composable
private fun Swatch(color: Color, label: String, ink: Color, modifier: Modifier = Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Box(
            Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(color)
                .border(2.dp, ink.copy(alpha = 0.12f), CircleShape),
        )
        Spacer(Modifier.height(4.dp))
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.7f))
    }
}

@Composable
fun Chip(text: String, ink: Color, paper: Color, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = paper,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(ink)
            .padding(horizontal = 12.dp, vertical = 5.dp),
    )
}

/** The hidden recipe on one line: drops tumble in one by one, so players learn how the color was made. */
@Composable
private fun RecipeReveal(drops: List<Pigment>, used: Int, thrifty: Boolean, ink: Color, reduceMotion: Boolean) {
    val counts = Pigment.ALL.filter { p -> drops.any { it == p } }
        .joinToString(", ") { p -> "${drops.count { it == p }} ${pigmentName(p).lowercase()}" }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clearAndSetSemantics { contentDescription = "Secret recipe: $counts" },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("RECIPE", style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.7f))
            Spacer(Modifier.width(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                drops.forEachIndexed { i, p ->
                    val fall = rememberPop(380 + i * 70, reduceMotion, damping = 0.42f)
                    PigmentDrop(
                        pigment = p,
                        size = 22.dp,
                        outline = ink,
                        modifier = Modifier.graphicsLayer {
                            translationY = (1f - fall.value) * -30f * density
                            alpha = fall.value.coerceIn(0f, 1f)
                        },
                    )
                }
            }
        }
        val diff = used - drops.size
        Text(
            when {
                thrifty && diff < 0 -> "Only $used ${if (used == 1) "drop" else "drops"}: thriftier than the recipe!"
                thrifty && diff == 0 -> "$used drops, same as the recipe"
                else -> "You used $used · the recipe used ${drops.size}"
            },
            style = MaterialTheme.typography.bodySmall,
            color = ink.copy(alpha = 0.7f),
        )
    }
}

/** "New paints next: Ocean" with the four paints popping in. */
@Composable
fun PaletteBanner(palette: Palette, ink: Color, reduceMotion: Boolean) {
    val pop = rememberPop(700, reduceMotion, damping = 0.35f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
            .clip(RoundedCornerShape(18.dp))
            .border(1.5.dp, ink.copy(alpha = 0.2f), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .semantics(mergeDescendants = true) { },
    ) {
        Column {
            Text("NEW PAINTS NEXT", style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.7f))
            Text(palette.displayName, style = MaterialTheme.typography.titleMedium, color = ink)
        }
        Spacer(Modifier.width(12.dp))
        palette.paints.forEach { PigmentDrop(it, 22.dp, ink) }
    }
}

/** A badge that pops in and wiggles (New best!). */
@Composable
fun WiggleBadge(text: String, reduceMotion: Boolean, delayMillis: Int = 1100) {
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

/** A short paint tidbit in a soft bubble. */
@Composable
fun FactBubble(fact: String, ink: Color, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ink.copy(alpha = 0.06f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(DripIcons.Sparkle, contentDescription = null, tint = ink.copy(alpha = 0.7f), modifier = Modifier.size(16.dp).padding(top = 2.dp))
        Spacer(Modifier.width(8.dp))
        Text(fact, style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.8f))
    }
}

/** End card for score-chasing modes (Endless, Rush, Quiz). */
@Composable
fun FinalScoreCard(
    title: String,
    scoreLabel: String,
    score: Int,
    best: Int,
    isNewBest: Boolean,
    detail: String,
    buddyColor: Color,
    reduceMotion: Boolean,
    onPlayAgain: () -> Unit,
    onHome: () -> Unit,
    factSeed: Long,
) {
    val ink = MaterialTheme.colorScheme.onSurface
    val paper = MaterialTheme.colorScheme.surface
    val shownScore = rememberCountUp(score.toFloat(), 1000, 200, reduceMotion)
    val fmt = NumberFormat.getIntegerInstance()

    // Phone held sideways: score on the left, fact and buttons on the right, so it all fits on screen.
    val sideways = LocalWindowSizeClass.current?.heightSizeClass == WindowHeightSizeClass.Compact

    val scoreBlock: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            DripBuddy(buddyColor, if (isNewBest) BuddyMood.ECSTATIC else BuddyMood.HAPPY, if (sideways) 56.dp else 72.dp, reduceMotion = reduceMotion)
            Text(title, style = MaterialTheme.typography.headlineLarge, color = ink, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(2.dp))
            Text(scoreLabel.uppercase(), style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = 0.7f))
            Text(
                fmt.format(shownScore.toInt()),
                style = MaterialTheme.typography.displayLarge,
                color = ink,
                modifier = Modifier.semantics { contentDescription = "$scoreLabel ${fmt.format(score)}" },
            )
            if (isNewBest) {
                WiggleBadge("New best!", reduceMotion)
            } else {
                Text("Best ${fmt.format(best)}", style = MaterialTheme.typography.titleMedium, color = ink.copy(alpha = 0.7f))
            }
        }
    }
    val actionBlock: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = ink.copy(alpha = 0.65f), textAlign = TextAlign.Center)
            Spacer(Modifier.height(14.dp))
            FactBubble(PaintFacts.pick(factSeed), ink)
            Spacer(Modifier.height(16.dp))
            DripPill(text = "Play again", icon = DripIcons.Drop, container = ink, content = paper, onClick = onPlayAgain, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            DripPill(text = "Home", icon = DripIcons.Home, container = ink.copy(alpha = 0.08f), content = ink, onClick = onHome, modifier = Modifier.fillMaxWidth())
        }
    }

    if (sideways) {
        DripCard(maxWidth = 760.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Box(Modifier.weight(1f)) { scoreBlock() }
                Box(Modifier.weight(1f)) { actionBlock() }
            }
        }
    } else {
        DripCard {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                scoreBlock()
                Spacer(Modifier.height(8.dp))
                actionBlock()
            }
        }
    }
}
