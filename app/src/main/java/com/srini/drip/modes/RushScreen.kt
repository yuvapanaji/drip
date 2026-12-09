package com.srini.drip.modes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.srini.drip.DripApp
import com.srini.drip.game.AnimatedScore
import com.srini.drip.game.FinalScoreCard
import com.srini.drip.game.GameFeel
import com.srini.drip.game.GameStage
import com.srini.drip.game.GameTopBar
import com.srini.drip.game.Outcome
import com.srini.drip.game.RollingTitle
import com.srini.drip.ui.rememberReduceMotion
import com.srini.drip.ui.theme.Fredoka
import com.srini.drip.ui.theme.toColor
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun RushScreen(onHome: () -> Unit, viewModel: RushViewModel = viewModel(factory = RushViewModel.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sound = (LocalContext.current.applicationContext as DripApp).container.sound
    val reduceMotion = rememberReduceMotion()
    BackHandler(onBack = onHome)
    LifecycleResumeEffect(Unit) {
        viewModel.resume()
        onPauseOrDispose { viewModel.pause() }
    }

    val game = state.game
    GameStage(
        target = game.target,
        drops = state.drops,
        change = state.change,
        pigments = game.pigments,
        mixing = state.running,
        outcome = state.last?.let { Outcome(state.lastKey, it.match, it.passed) },
        assist = state.settings.assist,
        feel = GameFeel(state.settings.sound, state.settings.haptics, state.settings.slosh),
        sound = sound,
        onDrop = viewModel::addDrop,
        onUndo = viewModel::undo,
        onEmpty = viewModel::empty,
        onDone = viewModel::done,
        quickFire = true,
        topBar = { content ->
            GameTopBar(
                content = content,
                onBack = onHome,
                title = {
                    RollingTitle(game.target.name, content)
                    Text("Rush · ${game.cleared} colors", style = MaterialTheme.typography.bodySmall, color = content)
                },
                trailing = {
                    Clock(state.remainingMs, content)
                    AnimatedScore(game.score, content)
                },
            )
        },
        card = { },
        extraOverlay = { content ->
            // +93 · +3s floating up from the glass after each pour.
            state.last?.let { r -> FloatingFeedback(state.lastKey, r.points, r.bonusMillis, r.passed, content, Modifier.align(Alignment.Center)) }

            // Ready… 3, 2, 1!
            AnimatedContent(
                targetState = state.countdown,
                transitionSpec = { (scaleIn(spring(dampingRatio = 0.4f), initialScale = 2f) + fadeIn()) togetherWith (scaleOut(targetScale = 0.5f) + fadeOut()) },
                modifier = Modifier.align(Alignment.Center),
                label = "countdown",
            ) { n ->
                if (n > 0) {
                    Text(
                        "$n",
                        fontFamily = Fredoka,
                        fontWeight = FontWeight.Bold,
                        fontSize = 140.sp,
                        color = content,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
                    )
                }
            }

            AnimatedVisibility(visible = state.over, enter = fadeIn(tween(400)), exit = fadeOut(tween(200))) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)))
            }
            AnimatedVisibility(
                visible = state.over,
                enter = slideInVertically(spring(dampingRatio = 0.7f, stiffness = 300f)) { it / 2 } + fadeIn(),
                exit = fadeOut(tween(200)),
                modifier = Modifier.align(Alignment.Center).windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                FinalScoreCard(
                    title = "Time's up!",
                    scoreLabel = "Rush score",
                    score = game.score,
                    best = maxOf(state.best, game.score),
                    isNewBest = state.isNewBest,
                    detail = if (game.cleared == 1) "1 color matched in time" else "${game.cleared} colors matched in time",
                    buddyColor = game.target.color.toColor(),
                    reduceMotion = reduceMotion,
                    onPlayAgain = viewModel::playAgain,
                    onHome = onHome,
                    factSeed = game.seed,
                )
            }
        },
    )
}

/** Seconds left; turns into a pulsing red pill in the last 10 seconds. */
@Composable
private fun Clock(remainingMs: Long, content: Color) {
    val secs = ((remainingMs + 999) / 1000).toInt()
    val urgent = secs in 1..10
    val pulse = remember { Animatable(1f) }
    LaunchedEffect(secs) {
        if (urgent) {
            pulse.snapTo(1.25f)
            pulse.animateTo(1f, spring(dampingRatio = 0.4f))
        }
    }
    Text(
        String.format(Locale.ROOT, "%d:%02d", secs / 60, secs % 60),
        style = MaterialTheme.typography.titleLarge,
        color = if (urgent) Color.White else content,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier
            .semantics { contentDescription = "$secs seconds left" }
            .graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }
            .clip(RoundedCornerShape(50))
            .background(if (urgent) Color(0xFFE5484D) else Color.Transparent)
            .padding(horizontal = 10.dp, vertical = 2.dp),
    )
}

/** Points (and bonus time) rising and fading above the glass. */
@Composable
private fun FloatingFeedback(key: Int, points: Int, bonusMs: Long, passed: Boolean, content: Color, modifier: Modifier) {
    val t = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { t.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
    if (t.value >= 1f) return
    Column(
        modifier
            .fillMaxWidth()
            .padding(bottom = 160.dp)
            .graphicsLayer {
                translationY = -t.value * 120f * density
                alpha = 1f - t.value
                val s = 0.8f + 0.4f * (1f - (t.value - 0.15f).coerceAtLeast(0f))
                scaleX = s; scaleY = s
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            if (passed) "+$points" else "Miss!",
            fontFamily = Fredoka,
            fontWeight = FontWeight.Bold,
            fontSize = 44.sp,
            color = content,
        )
        if (bonusMs > 0) {
            Text("+${(bonusMs / 1000.0).roundToInt()}s", fontFamily = Fredoka, fontSize = 26.sp, color = content)
        }
    }
}
