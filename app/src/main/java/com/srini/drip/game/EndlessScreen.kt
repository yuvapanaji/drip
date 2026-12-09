package com.srini.drip.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.srini.drip.DripApp
import com.srini.drip.engine.EndlessRoundResult
import com.srini.drip.engine.Scoring
import com.srini.drip.ui.components.BuddyMood
import com.srini.drip.ui.components.LocalToaster
import com.srini.drip.ui.rememberReduceMotion
import com.srini.drip.ui.theme.toColor

@Composable
fun EndlessScreen(
    onHome: () -> Unit,
    viewModel: EndlessViewModel = viewModel(factory = EndlessViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sound = (LocalContext.current.applicationContext as DripApp).container.sound
    val toaster = LocalToaster.current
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

    // Fun pop-ups: combos, lives coming back, beating your best.
    val announcedBest = remember(game.seed) { mutableStateOf(false) }
    LaunchedEffect(result) {
        val r = result ?: return@LaunchedEffect
        if (r.combo >= 2) toaster.show("Combo x${r.combo}!", "+${r.comboBonus} bonus points", BuddyMood.ECSTATIC, r.target.color.toColor())
        if (r.lifeRestored) toaster.show("Life restored!", "3 great pours in a row", BuddyMood.HAPPY, Color(0xFFFF7A9C))
        if (!announcedBest.value && state.bestBeforeGame > 0 && r.scoreAfter > state.bestBeforeGame) {
            announcedBest.value = true
            toaster.show("New best score!", "Beat your old best of ${state.bestBeforeGame}", BuddyMood.ECSTATIC)
        }
    }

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
                    RollingTitle(shownTarget.name, content)
                    Text(
                        "Round ${result?.round ?: game.round} · aim for ${(result?.required ?: game.requiredMatch).toInt()}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = content.copy(alpha = 0.75f),
                    )
                },
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ComboBadge(game.combo, content)
                        AnimatedScore(game.score, content)
                    }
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
                    chips = buildList {
                        if (r.passed) add("+${r.points - r.comboBonus}")
                        if (r.comboBonus > 0) add("Combo x${r.combo} +${r.comboBonus}")
                        if (r.lifeRestored) add("+1 life")
                    },
                    note = if (r.passed) null else "You needed ${r.required.toInt()}% · lost a life",
                    dropsUsed = r.dropsUsed,
                    thrifty = r.passed,
                    buttonText = if (r.isGameOver) "See my score" else "Next color",
                    reduceMotion = rm,
                    onContinue = viewModel::continueAfterResult,
                    mood = moodFor(r.match, r.passed),
                    autoAdvanceMillis = if (r.passed && !r.isGameOver) 3200L else null,
                    extra = r.newPaletteNext?.let { p -> { PaletteBanner(p, MaterialTheme.colorScheme.onSurface, rm) } },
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
                FinalScoreCard(
                    title = "Out of drops!",
                    scoreLabel = "Final score",
                    score = game.score,
                    best = maxOf(state.best, game.score),
                    isNewBest = state.isNewBest,
                    detail = if (game.roundsCleared == 1) "1 round cleared" else "${game.roundsCleared} rounds cleared",
                    buddyColor = shownTarget.color.toColor(),
                    reduceMotion = reduceMotion,
                    onPlayAgain = viewModel::playAgain,
                    onHome = goHome,
                    factSeed = game.seed,
                )
            }
        },
    )
}

/** "x3" pill next to the score while great matches keep coming. */
@Composable
fun ComboBadge(combo: Int, content: Color) {
    AnimatedVisibility(
        visible = combo >= 2,
        enter = scaleIn(spring(dampingRatio = 0.35f, stiffness = 400f)) + fadeIn(),
        exit = scaleOut() + fadeOut(),
    ) {
        Row {
            Text(
                "x$combo",
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                modifier = Modifier
                    .semantics { contentDescription = "Combo times $combo" }
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFFF6B3D))
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
    }
}
