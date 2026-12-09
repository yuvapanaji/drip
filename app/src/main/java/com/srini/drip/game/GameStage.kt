package com.srini.drip.game

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import com.srini.drip.engine.Palette
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.srini.drip.audio.SoundFx
import com.srini.drip.engine.ColorScience
import com.srini.drip.engine.Hint
import com.srini.drip.engine.Hints
import com.srini.drip.engine.PaintMixer
import com.srini.drip.engine.Pigment
import com.srini.drip.engine.Target
import com.srini.drip.game.glass.DropChange
import com.srini.drip.game.glass.Glass
import com.srini.drip.ui.LocalWindowSizeClass
import com.srini.drip.ui.SystemBarsAppearance
import com.srini.drip.ui.components.DripIcons
import com.srini.drip.ui.components.DripPill
import com.srini.drip.ui.components.LivesRow
import com.srini.drip.ui.components.PaintBlob
import com.srini.drip.ui.components.PaintBurst
import com.srini.drip.ui.components.RoundIconButton
import com.srini.drip.ui.rememberHaptics
import com.srini.drip.ui.rememberReduceMotion
import com.srini.drip.ui.theme.DripColors
import com.srini.drip.ui.theme.pigmentColor
import com.srini.drip.ui.theme.pigmentName
import com.srini.drip.ui.theme.toColor
import com.srini.drip.ui.useSideBySide
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale

/** Player-chosen feel settings. */
data class GameFeel(val sound: Boolean = true, val haptics: Boolean = true, val slosh: Boolean = true)

/** A submitted mix waiting for its result card. [key] must change for every submission. */
data class Outcome(val key: Int, val match: Double, val good: Boolean)

const val GREAT_MATCH = 95.0

/**
 * The shared game screen: target color background, glass, paint blobs, Undo/Empty/Done, celebrations,
 * assist bar. Daily and Endless provide their own top bar and result card through [topBar] and [card].
 */
@Composable
fun GameStage(
    target: Target,
    drops: List<Pigment>,
    change: DropChange,
    pigments: List<Pigment>,
    mixing: Boolean,
    outcome: Outcome?,
    assist: Boolean,
    feel: GameFeel,
    sound: SoundFx,
    onDrop: (Pigment) -> Unit,
    onUndo: () -> Unit,
    onEmpty: () -> Unit,
    onDone: () -> Unit,
    topBar: @Composable (content: Color) -> Unit,
    card: @Composable (reduceMotion: Boolean) -> Unit,
    extraOverlay: @Composable BoxScope.(content: Color) -> Unit = {},
    /** Rush: no result card and no vanish pause; the next color arrives straight away. */
    quickFire: Boolean = false,
) {
    val haptics = rememberHaptics().also { it.enabled = feel.haptics }
    sound.enabled = feel.sound
    val reduceMotion = rememberReduceMotion()

    val darkContent = ColorScience.prefersDarkContent(target.color)
    val content by animateColorAsState(if (darkContent) DripColors.OnColorDark else Color.White, tween(400), label = "content")

    // Each new color splashes in from the glass as a wobbly paint circle.
    val newColor = target.color.toColor()
    val reveal = remember { Animatable(1f) }
    var fromColor by remember { mutableStateOf(newColor) }
    var toColor by remember { mutableStateOf(newColor) }
    LaunchedEffect(newColor) {
        if (newColor == toColor) return@LaunchedEffect
        fromColor = lerp(fromColor, toColor, reveal.value)
        toColor = newColor
        if (reduceMotion) {
            fromColor = newColor
            reveal.snapTo(1f)
            return@LaunchedEffect
        }
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(if (quickFire) 450 else 750, easing = FastOutSlowInEasing))
        fromColor = newColor
    }
    val background = toColor

    // A little "New paints!" moment whenever the paint set changes.
    var paletteIntro by remember { mutableStateOf<Palette?>(null) }
    LaunchedEffect(target.palette) {
        paletteIntro = target.palette
        delay(2200)
        paletteIntro = null
    }
    SystemBarsAppearance(darkIcons = darkContent)

    var cardVisible by remember { mutableStateOf(false) }
    var burst by remember { mutableIntStateOf(0) }
    var burstCount by remember { mutableIntStateOf(0) }
    val great = (outcome?.match ?: 0.0) >= GREAT_MATCH

    LaunchedEffect(outcome?.key) {
        val o = outcome
        if (o == null || quickFire) {
            cardVisible = false
            if (o == null) return@LaunchedEffect
        }
        when {
            o.match >= GREAT_MATCH -> { haptics.success(); sound.great() }
            o.good -> sound.pass()
            else -> { haptics.miss(); sound.miss() }
        }
        if (o.good && !reduceMotion) {
            burstCount = if (o.match >= GREAT_MATCH) 40 else 16
            burst++
        }
        if (quickFire) return@LaunchedEffect
        // Let the player see their glass against the target for a beat before the card arrives.
        delay(if (reduceMotion) 0 else if (o.match >= GREAT_MATCH) 750 else 350)
        cardVisible = true
    }

    // The glass outline fades away on a great match: the mix "disappears" into the background.
    val vanish by animateFloatAsState(if (great && !quickFire) 1f else 0f, tween(if (reduceMotion) 0 else 700), label = "vanish")

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(fromColor)
                val p = reveal.value
                if (p >= 0.999f) {
                    drawRect(toColor)
                } else {
                    val c = Offset(size.width / 2f, size.height * 0.42f)
                    val maxR = kotlin.math.hypot(size.width, size.height)
                    val r = maxR * p
                    val splat = Path()
                    val steps = 48
                    for (i in 0..steps) {
                        val a = i.toFloat() / steps * 2f * kotlin.math.PI.toFloat()
                        val rr = r * (1f + 0.06f * kotlin.math.sin(5f * a + p * 6f) + 0.03f * kotlin.math.sin(9f * a))
                        val x = c.x + rr * kotlin.math.cos(a)
                        val y = c.y + rr * kotlin.math.sin(a)
                        if (i == 0) splat.moveTo(x, y) else splat.lineTo(x, y)
                    }
                    splat.close()
                    drawPath(splat, toColor)
                }
            },
    ) {
        val sideBySide = useSideBySide(LocalWindowSizeClass.current, maxWidth, maxHeight)
        val glass: @Composable (Modifier) -> Unit = { m ->
            Glass(
                dropCount = drops.size,
                mixColor = PaintMixer.mix(drops).toColor(),
                change = change,
                outline = content,
                vanish = vanish,
                reduceMotion = reduceMotion,
                sloshEnabled = feel.slosh,
                onDropLanded = {
                    haptics.tick()
                    sound.drip()
                },
                modifier = m,
            )
        }
        val controls: @Composable (Modifier) -> Unit = { m ->
            Column(m, horizontalAlignment = Alignment.CenterHorizontally) {
                StatusBar(drops, target, pigments, assist && mixing, content, paletteIntro)
                Spacer(Modifier.height(10.dp))
                Controls(
                    pigments = pigments,
                    canAdd = mixing && drops.size < PaintMixer.MAX_DROPS,
                    hasDrops = mixing && drops.isNotEmpty(),
                    content = content,
                    background = background,
                    onDrop = onDrop,
                    onUndo = { sound.pop(); onUndo() },
                    onEmpty = { sound.pop(); onEmpty() },
                    onDone = onDone,
                )
            }
        }

        if (!sideBySide) {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                topBar(content)
                glass(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 32.dp, vertical = 4.dp))
                controls(Modifier.fillMaxWidth().padding(bottom = 16.dp, top = 4.dp))
            }
        } else {
            Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    topBar(content)
                    glass(Modifier.weight(1f).fillMaxWidth().padding(16.dp))
                }
                controls(Modifier.weight(1f).align(Alignment.CenterVertically).padding(16.dp))
            }
        }

        PaintBurst(
            trigger = burst,
            count = burstCount,
            colors = listOf(target.color.toColor(), Color.White) + pigments.map { pigmentColor(it) },
            origin = if (sideBySide) Offset(0.25f, 0.5f) else Offset(0.5f, 0.42f),
            modifier = Modifier.fillMaxSize(),
        )

        AnimatedVisibility(
            visible = cardVisible,
            enter = slideInVertically(spring(dampingRatio = 0.72f, stiffness = 320f)) { it } + fadeIn(tween(200)),
            exit = slideOutVertically(tween(260)) { it } + fadeOut(tween(200)),
            modifier = Modifier
                .align(if (sideBySide) Alignment.CenterEnd else Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            card(reduceMotion)
        }

        extraOverlay(content)
    }
}

/** Live match %, hint (assist mode) or a "glass is full" note, sitting just above the blobs. */
@Composable
private fun StatusBar(
    drops: List<Pigment>,
    target: Target,
    pigments: List<Pigment>,
    assist: Boolean,
    content: Color,
    paletteIntro: Palette?,
) {
    val full = drops.size >= PaintMixer.MAX_DROPS
    val text: String? = when {
        paletteIntro != null -> "${paletteIntro.displayName} paints"
        assist -> {
            val hint = remember(drops, target) { Hints.hint(drops, target, pigments) }
            val match = remember(drops, target) {
                if (drops.isEmpty()) null else ColorScience.matchPercent(PaintMixer.mix(drops), target.color)
            }
            val h = hintText(hint)
            if (match == null) h else String.format(Locale.getDefault(), "%.1f%% · %s", match, h)
        }
        full -> "The glass is full"
        else -> null
    }
    Box(Modifier.heightIn(min = 34.dp), contentAlignment = Alignment.Center) {
        AnimatedContent(
            targetState = text,
            transitionSpec = { (fadeIn(tween(180)) + scaleIn(initialScale = 0.9f)) togetherWith fadeOut(tween(120)) },
            label = "status",
        ) { t ->
            if (t != null) {
                Text(
                    t,
                    style = MaterialTheme.typography.titleSmall,
                    color = content,
                    modifier = Modifier
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .clip(RoundedCornerShape(50))
                        .background(content.copy(alpha = 0.12f))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }
    }
}

fun hintText(h: Hint): String = when (h) {
    is Hint.StartWith -> "Try starting with ${pigmentName(h.pigment).lowercase()}"
    is Hint.MoreOf -> "Needs more ${pigmentName(h.pigment).lowercase()}"
    is Hint.TooMuch -> "A bit too much ${pigmentName(h.pigment).lowercase()}"
    Hint.TooLight -> "Too light"
    Hint.TooDark -> "Too dark"
    Hint.SoClose -> "So close!"
}

@Composable
private fun Controls(
    pigments: List<Pigment>,
    canAdd: Boolean,
    hasDrops: Boolean,
    content: Color,
    background: Color,
    onDrop: (Pigment) -> Unit,
    onUndo: () -> Unit,
    onEmpty: () -> Unit,
    onDone: () -> Unit,
) {
    Column(Modifier.widthIn(max = 520.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val gap = 14.dp
            val blob: Dp = ((maxWidth - 40.dp - gap * (pigments.size - 1)) / pigments.size).coerceIn(56.dp, 76.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                pigments.forEachIndexed { i, p ->
                    key(p) { BouncyEntrance(delayMillis = i * 70) { PaintBlob(p, blob, canAdd, content, { onDrop(p) }) } }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            RoundIconButton(DripIcons.Undo, "Undo last drop", content, onUndo, enabled = hasDrops)
            DripPill(
                text = "Done",
                icon = DripIcons.Check,
                container = content,
                content = background,
                onClick = onDone,
                enabled = hasDrops,
                modifier = Modifier.widthIn(min = 150.dp),
            )
            RoundIconButton(DripIcons.Empty, "Empty the glass", content, onEmpty, enabled = hasDrops)
        }
    }
}

/** Pops its content in with a springy scale the first time it appears (e.g. the black blob at round 15). */
@Composable
fun BouncyEntrance(delayMillis: Int, content: @Composable () -> Unit) {
    // Starts at 40% (not 0) so a very quick first tap still lands on the blob.
    val scale = remember { Animatable(0.4f) }
    LaunchedEffect(Unit) {
        delay(delayMillis.toLong())
        scale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 280f))
    }
    Box(Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value }) { content() }
}

/** Common top bar: back button, a title block and a trailing block. */
@Composable
fun GameTopBar(
    content: Color,
    onBack: () -> Unit,
    title: @Composable () -> Unit,
    trailing: @Composable () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 12.dp, end = 24.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundIconButton(DripIcons.Back, "Back to home", content, onBack, size = 48.dp, outlined = false)
        Spacer(Modifier.width(6.dp))
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) { heading() }) { title() }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) { trailing() }
    }
}

/** A title that slides up whenever its text changes ("Round 3" → "Round 4"). */
@Composable
fun RollingTitle(text: String, color: Color) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (slideInVertically(spring(dampingRatio = 0.6f, stiffness = 400f)) { it } + fadeIn()) togetherWith
                (slideOutVertically { -it } + fadeOut())
        },
        label = "title",
    ) { t -> Text(t, style = MaterialTheme.typography.headlineSmall, color = color) }
}

/** Score that rolls up to its new value and gives a little hop. */
@Composable
fun AnimatedScore(score: Int, color: Color, label: String = "Score") {
    val shown by animateIntAsState(score, tween(900), label = "score")
    val hop = remember { Animatable(0f) }
    LaunchedEffect(score) {
        if (score > 0) {
            hop.snapTo(1f)
            hop.animateTo(0f, spring(dampingRatio = 0.3f, stiffness = 300f))
        }
    }
    Text(
        NumberFormat.getIntegerInstance().format(shown),
        style = MaterialTheme.typography.headlineMedium,
        color = color,
        modifier = Modifier
            .semantics { this.contentDescription = "$label ${NumberFormat.getIntegerInstance().format(score)}" }
            .graphicsLayer {
                val s = 1f + 0.18f * hop.value
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(1f, 0.5f)
            },
    )
}

/** Lives that wobble when one is lost. */
@Composable
fun ShakyLives(lives: Int, max: Int, color: Color) {
    val shake = remember { Animatable(0f) }
    var previous by remember { mutableIntStateOf(lives) }
    LaunchedEffect(lives) {
        if (lives < previous) {
            shake.animateTo(0f, keyframes {
                durationMillis = 450
                -10f at 60
                9f at 140
                -6f at 220
                4f at 300
                0f at 450
            })
        }
        previous = lives
    }
    LivesRow(
        lives = lives,
        max = max,
        color = color,
        modifier = Modifier.graphicsLayer { translationX = shake.value * density },
    )
}
