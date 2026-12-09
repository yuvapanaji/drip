package com.srini.drip.onboarding

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.srini.drip.engine.ColorScience
import com.srini.drip.engine.PaintMixer
import com.srini.drip.engine.Pigment
import com.srini.drip.engine.Recipe
import com.srini.drip.game.glass.DropChange
import com.srini.drip.game.glass.Glass
import com.srini.drip.ui.SystemBarsAppearance
import com.srini.drip.ui.components.DripPill
import com.srini.drip.ui.components.PaintBlob
import com.srini.drip.ui.rememberReduceMotion
import com.srini.drip.ui.theme.DripColors
import com.srini.drip.ui.theme.toColor
import kotlinx.coroutines.launch
import kotlin.math.abs

private data class Page(val title: String, val body: String, val bg: Recipe)

private val PAGES = listOf(
    Page("Match the color", "The whole screen is your target. Fill the glass until it matches.", Recipe(blue = 2, yellow = 1, white = 2)),
    Page("Drop by drop", "Paints mix like the real thing: blue and yellow make green! Every color comes with its own set of 4 paints.", Recipe(red = 2, yellow = 3, white = 1)),
    Page("Make it vanish", "Nail the color and your glass disappears. Play the Daily 5, beat the clock in Rush, or just relax in Zen.", Recipe(red = 1, blue = 1, white = 2)),
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pager = rememberPagerState { PAGES.size }
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberReduceMotion()

    // Background blends between page colors as you swipe.
    val pos = pager.currentPage + pager.currentPageOffsetFraction
    val i = pos.toInt().coerceIn(0, PAGES.lastIndex)
    val j = (i + 1).coerceAtMost(PAGES.lastIndex)
    val bgRgb = PaintMixer.mix(PAGES[i].bg).lerp(PaintMixer.mix(PAGES[j].bg), (pos - i).toDouble().coerceIn(0.0, 1.0))
    val bg = bgRgb.toColor()
    val dark = ColorScience.prefersDarkContent(bgRgb)
    val content = if (dark) DripColors.Ink else Color.White
    SystemBarsAppearance(darkIcons = dark)

    Box(Modifier.fillMaxSize().background(bg).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.End) {
                Text(
                    "Skip",
                    style = MaterialTheme.typography.labelLarge,
                    color = content,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(content.copy(alpha = 0.1f))
                        .clickable(role = Role.Button, onClick = onFinish)
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                )
            }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
                val offset = abs((pager.currentPage - page) + pager.currentPageOffsetFraction)
                Column(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = 1f - (offset * 0.6f).coerceIn(0f, 0.6f)
                            val s = 1f - (offset * 0.08f).coerceIn(0f, 0.08f)
                            scaleX = s
                            scaleY = s
                        }
                        .padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        when (page) {
                            0 -> MatchIllustration(content, reduceMotion)
                            1 -> MixIllustration(content, reduceMotion)
                            else -> VanishIllustration(PAGES[2].bg, content, reduceMotion)
                        }
                    }
                    Column(Modifier.widthIn(max = 440.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            PAGES[page].title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = content,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.semantics { heading() },
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(PAGES[page].body, style = MaterialTheme.typography.bodyLarge, color = content.copy(alpha = 0.85f), textAlign = TextAlign.Center)
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
            Row(
                Modifier.padding(8.dp).semantics(mergeDescendants = true) {
                    contentDescription = "Page ${pager.currentPage + 1} of ${PAGES.size}"
                },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PAGES.indices.forEach { k ->
                    val w = 8f + 16f * (1f - abs(pos - k)).coerceIn(0f, 1f)
                    Box(Modifier.size(width = w.dp, height = 8.dp).clip(CircleShape).background(content.copy(alpha = if (k == pager.currentPage) 1f else 0.4f)))
                }
            }
            Spacer(Modifier.height(12.dp))
            val last = pager.currentPage == PAGES.lastIndex
            DripPill(
                text = if (last) "Let's mix!" else "Next",
                container = content,
                content = bg,
                onClick = { if (last) onFinish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                modifier = Modifier.widthIn(min = 220.dp).padding(bottom = 20.dp),
            )
        }
    }
}

/** Page 1: a glass partly full of a near-match, gently sloshing. */
@Composable
private fun MatchIllustration(outline: Color, reduceMotion: Boolean) {
    val mix = PaintMixer.mix(Recipe(blue = 2, yellow = 1)).toColor()
    Glass(
        dropCount = 7,
        mixColor = mix,
        change = DropChange(0, null),
        outline = outline,
        vanish = 0f,
        reduceMotion = reduceMotion,
        sloshEnabled = false,
        onDropLanded = {},
        modifier = Modifier.size(220.dp, 260.dp),
    )
}

/** Page 2: yellow + blue = green, with bouncing blobs. */
@Composable
private fun MixIllustration(content: Color, reduceMotion: Boolean) {
    val bounce by rememberInfiniteTransition(label = "mix").animateFloat(
        0f, 1f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b",
    )
    val b = if (reduceMotion) 0f else bounce
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        Box(Modifier.graphicsLayer { translationY = -10f * b * density }) {
            PaintBlob(Pigment.YELLOW, 72.dp, enabled = true, outline = content, onClick = {})
        }
        Text(" + ", style = MaterialTheme.typography.displaySmall, color = content)
        Box(Modifier.graphicsLayer { translationY = -10f * (1 - b) * density }) {
            PaintBlob(Pigment.BLUE, 72.dp, enabled = true, outline = content, onClick = {})
        }
        Text(" = ", style = MaterialTheme.typography.displaySmall, color = content)
        val green = PaintMixer.mix(Recipe(yellow = 1, blue = 1)).toColor()
        Box(
            Modifier
                .size(80.dp)
                .graphicsLayer { val s = 1f + 0.08f * b; scaleX = s; scaleY = s }
                .clip(CircleShape)
                .background(green)
                .semantics { contentDescription = "Green" },
        )
    }
}

/** Page 3: a glass whose liquid exactly matches the background; the outline breathes in and out. */
@Composable
private fun VanishIllustration(target: Recipe, outline: Color, reduceMotion: Boolean) {
    val pulse by rememberInfiniteTransition(label = "vanish").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "v",
    )
    Glass(
        dropCount = 9,
        mixColor = PaintMixer.mix(target).toColor(),
        change = DropChange(0, null),
        outline = outline,
        vanish = if (reduceMotion) 0.5f else pulse,
        reduceMotion = reduceMotion,
        sloshEnabled = false,
        onDropLanded = {},
        modifier = Modifier.size(220.dp, 260.dp),
    )
}
