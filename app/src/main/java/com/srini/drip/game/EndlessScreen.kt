package com.srini.drip.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.srini.drip.DripApp
import com.srini.drip.engine.EndlessRoundResult
import com.srini.drip.engine.EndlessTargets
import com.srini.drip.engine.Scoring
import com.srini.drip.ui.rememberReduceMotion

@Composable
fun EndlessScreen(
    onHome: () -> Unit,
    viewModel: EndlessViewModel = viewModel(factory = EndlessViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sound = (LocalContext.current.applicationContext as DripApp).container.sound
    val game = state.game
    val goHome = {
        viewModel.onLeave()
        onHome()
    }
    BackHandler(onBack = goHome)

    if (game == null) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return
    }
    val result = state.result
    // Keep the last result so the card can slide away after the state clears it.
    val lastResult = remember { mutableStateOf<EndlessRoundResult?>(null) }
    if (result != null) lastResult.value = result
    val shownTarget = result?.target ?: game.target
    val reduceMotion = rememberReduceMotion()

    GameStage(
        target = shownTarget,
        drops = state.drops,
        change = state.change,
        pigments = game.pigments,
        mixing = state.isMixing,
        outcome = result?.let { Outcome(key = game.targetIndex, match = it.match, good = it.passed) },
        assist = state.settings.assist,
        feel = GameFeel(state.settings.sound, state.settings.haptics, state.settings.slosh),
        sound = sound,
        onDrop = viewModel::addDrop,
        onUndo = viewModel::undo,
        onEmpty = viewModel::empty,
        onDone = viewModel::done,
        topBar = { content ->
            GameTopBar(
                content = content,
                onBack = goHome,
                title = {
                    RollingTitle("Round ${result?.round ?: game.round}", content)
                    Text(
                        "aim for ${(result?.required ?: game.requiredMatch).toInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = content.copy(alpha = 0.75f),
                    )
                },
                trailing = {
                    AnimatedScore(game.score, content)
                    ShakyLives(game.lives, Scoring.ENDLESS_LIVES, content)
                },
            )
        },
        card = { rm ->
            (result ?: lastResult.value)?.let { r ->
                ResultCard(
                    headline = matchWord(r.match, r.passed, r.required),
                    mix = r.mix,
                    target = r.target,
                    match = r.match,
                    chips = if (r.passed) listOf("+${r.points} points") else emptyList(),
                    note = if (r.passed) null else "You needed ${r.required.toInt()}% · lost a life",
                    dropsUsed = r.dropsUsed,
                    thrifty = r.passed,
                    buttonText = if (r.isGameOver) "See my score" else "Next color",
                    reduceMotion = rm,
                    onContinue = viewModel::continueAfterResult,
                    extra = if (r.passed && r.round + 1 == EndlessTargets.BLACK_UNLOCK_ROUND) {
                        { UnlockBanner(MaterialTheme.colorScheme.onSurface, rm) }
                    } else null,
                )
            }
        },
        extraOverlay = {
            // Soft backdrop so the game-over card stands apart from the game.
            AnimatedVisibility(visible = state.showGameOver, enter = fadeIn(tween(400)), exit = fadeOut(tween(200))) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)))
            }
            AnimatedVisibility(
                visible = state.showGameOver,
                enter = slideInVertically(spring(dampingRatio = 0.7f, stiffness = 300f)) { it / 2 } + fadeIn(),
                exit = fadeOut(tween(200)),
                modifier = Modifier.align(Alignment.Center).windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                GameOverCard(
                    score = game.score,
                    best = maxOf(state.best, game.score),
                    isNewBest = state.isNewBest,
                    roundsCleared = game.roundsCleared,
                    reduceMotion = reduceMotion,
                    onPlayAgain = viewModel::playAgain,
                    onHome = goHome,
                )
            }
        },
    )
}
