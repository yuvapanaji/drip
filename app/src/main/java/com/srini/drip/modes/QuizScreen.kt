package com.srini.drip.modes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.srini.drip.DripApp
import com.srini.drip.engine.ColorScience
import com.srini.drip.engine.PaintMixer
import com.srini.drip.engine.RecipeQuiz
import com.srini.drip.engine.Recipe
import com.srini.drip.game.FinalScoreCard
import com.srini.drip.game.GameTopBar
import com.srini.drip.game.RollingTitle
import com.srini.drip.ui.LocalWindowSizeClass
import com.srini.drip.ui.SystemBarsAppearance
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import com.srini.drip.ui.components.BuddyMood
import com.srini.drip.ui.components.DripBuddy
import com.srini.drip.ui.components.DripIcons
import com.srini.drip.ui.components.PaintBurst
import com.srini.drip.ui.components.PigmentDrop
import com.srini.drip.ui.rememberHaptics
import com.srini.drip.ui.rememberReduceMotion
import com.srini.drip.ui.theme.DripColors
import com.srini.drip.ui.theme.pigmentColor
import com.srini.drip.ui.theme.pigmentName
import com.srini.drip.ui.theme.toColor
import androidx.compose.ui.geometry.Offset

@Composable
fun QuizScreen(onHome: () -> Unit, viewModel: QuizViewModel = viewModel(factory = QuizViewModel.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val app = (LocalContext.current.applicationContext as DripApp).container
    val sound = app.sound.also { it.enabled = state.settings.sound }
    val haptics = rememberHaptics().also { it.enabled = state.settings.haptics }
    val reduceMotion = rememberReduceMotion()
    BackHandler(onBack = onHome)

    val q = state.question
    val bg by animateColorAsState(q.target.color.toColor(), tween(if (reduceMotion) 0 else 600), label = "bg")
    val dark = ColorScience.prefersDarkContent(q.target.color)
    val content = if (dark) DripColors.OnColorDark else Color.White
    SystemBarsAppearance(darkIcons = dark)

    // Sounds, buzz and confetti for each answer.
    LaunchedEffect(state.index, state.picked) {
        if (state.picked == null) return@LaunchedEffect
        if (state.correct) { sound.great(); haptics.success() } else { sound.miss(); haptics.miss() }
    }

    // Phone held sideways: question on the left, answers on the right, so everything fits without scrolling.
    val sideways = LocalWindowSizeClass.current?.heightSizeClass == WindowHeightSizeClass.Compact

    val prompt: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            DripBuddy(
                color = bg,
                mood = when {
                    !state.answered -> BuddyMood.CURIOUS
                    state.correct -> BuddyMood.ECSTATIC
                    else -> BuddyMood.SAD
                },
                size = 84.dp,
                reduceMotion = reduceMotion,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                when {
                    !state.answered -> "Which recipe made this color?"
                    state.correct -> if (state.streak >= 3) "${state.streak} in a row!" else "You got it!"
                    else -> if (sideways) "Not this time. See the colors." else "Not this time. See the colors below."
                },
                style = MaterialTheme.typography.headlineSmall,
                color = content,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp).semantics { heading() },
            )
            Text("“${q.target.name}”", style = MaterialTheme.typography.bodyMedium, color = content)
        }
    }
    val options: @Composable () -> Unit = {
        AnimatedContent(
            targetState = state.index to q,
            contentKey = { it.first },
            transitionSpec = {
                (slideInHorizontally(spring(dampingRatio = 0.8f, stiffness = 380f)) { it / 2 } + fadeIn()) togetherWith
                    (slideOutHorizontally { -it / 2 } + fadeOut())
            },
            label = "question",
        ) { (shownIndex, shown) ->
            Column(
                Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                shown.options.forEachIndexed { i, recipe ->
                    OptionCard(
                        recipe = recipe,
                        index = i,
                        picked = if (shownIndex == state.index) state.picked else null,
                        correct = shown.correct,
                        reduceMotion = reduceMotion,
                        onPick = { viewModel.pick(i) },
                    )
                }
            }
        }
    }

    Box(Modifier.fillMaxSize().background(bg)) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .then(if (sideways) Modifier else Modifier.verticalScroll(rememberScrollState())),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            GameTopBar(
                content = content,
                onBack = onHome,
                title = {
                    RollingTitle("Recipe Quiz", content)
                    Text(
                        "Question ${state.index + 1} of ${RecipeQuiz.QUESTIONS}",
                        style = MaterialTheme.typography.bodySmall,
                        color = content,
                    )
                },
                trailing = {
                    Text("${state.score}", style = MaterialTheme.typography.headlineMedium, color = content)
                    Text("correct", style = MaterialTheme.typography.bodySmall, color = content)
                },
            )
            if (sideways) {
                Row(
                    Modifier.fillMaxWidth().weight(1f).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { prompt() }
                    Box(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) { options() }
                }
            } else {
                Spacer(Modifier.height(12.dp))
                prompt()
                Spacer(Modifier.height(20.dp))
                options()
                Spacer(Modifier.height(24.dp))
            }
        }

        PaintBurst(
            trigger = if (state.answered && state.correct && !reduceMotion) state.index + 1 else 0,
            count = 24,
            colors = listOf(q.target.color.toColor(), Color.White) + q.target.palette.paints.map { pigmentColor(it) },
            origin = Offset(0.5f, 0.25f),
            modifier = Modifier.fillMaxSize(),
        )

        AnimatedVisibility(visible = state.finished, enter = fadeIn(tween(400)), exit = fadeOut(tween(200))) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)))
        }
        AnimatedVisibility(
            visible = state.finished,
            enter = slideInVertically(spring(dampingRatio = 0.7f, stiffness = 300f)) { it / 2 } + fadeIn(),
            exit = fadeOut(tween(200)),
            modifier = Modifier.align(Alignment.Center).windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            FinalScoreCard(
                title = when {
                    state.score == RecipeQuiz.QUESTIONS -> "Color genius!"
                    state.score >= RecipeQuiz.QUESTIONS - 2 -> "Sharp eye!"
                    else -> "Good practice!"
                },
                scoreLabel = "Correct",
                score = state.score,
                best = maxOf(state.best, state.score),
                isNewBest = state.isNewBest,
                detail = "${state.score} of ${RecipeQuiz.QUESTIONS} recipes spotted",
                buddyColor = q.target.color.toColor(),
                reduceMotion = reduceMotion,
                onPlayAgain = viewModel::playAgain,
                onHome = onHome,
                factSeed = state.seed,
            )
        }
    }
}

/** One recipe to pick. After answering it shows its real color, so you learn either way. */
@Composable
private fun OptionCard(recipe: Recipe, index: Int, picked: Int?, correct: Int, reduceMotion: Boolean, onPick: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onSurface
    val answered = picked != null
    val isRight = index == correct
    val isPicked = index == picked
    val shake = remember(index, picked) { Animatable(0f) }
    LaunchedEffect(picked) {
        if (isPicked && !isRight && !reduceMotion) {
            shake.animateTo(0f, keyframes {
                durationMillis = 420
                -14f at 60
                12f at 140
                -8f at 220
                5f at 300
                0f at 420
            })
        }
    }
    val pop = remember(index, picked) { Animatable(1f) }
    LaunchedEffect(picked) {
        if (answered && isRight && !reduceMotion) {
            pop.snapTo(1.08f)
            pop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 300f))
        }
    }
    val drops = recipe.toDrops()
    val description = recipe.colors.joinToString(" + ") { "${recipe.count(it)} ${pigmentName(it).lowercase()}" }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .graphicsLayer {
                translationX = shake.value * density
                scaleX = pop.value
                scaleY = pop.value
                alpha = if (answered && !isRight && !isPicked) 0.6f else 1f
            }
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface)
            .then(if (answered && isRight) Modifier.border(3.dp, ink, RoundedCornerShape(24.dp)) else Modifier)
            .clickable(enabled = !answered, role = Role.Button, onClick = onPick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clearAndSetSemantics {
                contentDescription = "Option ${index + 1}: $description" +
                    if (answered) (if (isRight) ", correct" else if (isPicked) ", your pick, wrong" else "") else ""
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                drops.forEach { PigmentDrop(it, 22.dp, ink) }
            }
            Spacer(Modifier.height(4.dp))
            Text(description, style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.65f))
        }
        if (answered) {
            Spacer(Modifier.width(10.dp))
            // Reveal what this recipe really makes.
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(PaintMixer.mix(recipe).toColor()).border(2.dp, ink.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (isRight) Icon(DripIcons.Check, contentDescription = null, tint = if (ColorScience.prefersDarkContent(PaintMixer.mix(recipe))) DripColors.OnColorDark else Color.White, modifier = Modifier.size(22.dp))
            }
        }
    }
}
