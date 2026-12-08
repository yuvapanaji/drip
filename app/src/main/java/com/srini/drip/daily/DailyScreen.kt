package com.srini.drip.daily

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.srini.drip.DripApp
import com.srini.drip.engine.DailyTargetResult
import com.srini.drip.engine.DailyTargets
import com.srini.drip.engine.Pigment
import com.srini.drip.engine.Scoring
import com.srini.drip.game.AnimatedScore
import com.srini.drip.game.GameFeel
import com.srini.drip.game.GameStage
import com.srini.drip.game.GameTopBar
import com.srini.drip.game.Outcome
import com.srini.drip.game.ResultCard
import com.srini.drip.game.RollingTitle
import com.srini.drip.game.WiggleBadge
import com.srini.drip.game.dailyWord
import com.srini.drip.game.rememberCountUp
import com.srini.drip.game.rememberPop
import com.srini.drip.ui.components.DripIcons
import com.srini.drip.ui.components.DripPill
import com.srini.drip.ui.components.MenuScaffold
import com.srini.drip.ui.components.SplitSwatch
import com.srini.drip.ui.components.shareText
import com.srini.drip.ui.rememberReduceMotion
import com.srini.drip.ui.theme.toColor
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DailyScreen(
    onHome: () -> Unit,
    viewModel: DailyViewModel = viewModel(factory = DailyViewModel.Factory),
) {
    LaunchedEffect(Unit) { viewModel.onEnter() }
    BackHandler(onBack = onHome)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sound = (LocalContext.current.applicationContext as DripApp).container.sound
    val run = state.run
    if (run == null) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return
    }
    state.summary?.let { summary ->
        RunSummaryScreen(summary, onPlayAgain = viewModel::playAgain, onHome = onHome)
        return
    }

    val result = state.result
    // Keep the last result so the card can slide away after the state clears it.
    val lastResult = remember { mutableStateOf<DailyTargetResult?>(null) }
    if (result != null) lastResult.value = result
    val shownIndex = result?.index ?: run.index
    val shownTarget = result?.target ?: run.currentTarget

    GameStage(
        target = shownTarget,
        drops = state.drops,
        change = state.change,
        pigments = Pigment.BASIC,
        mixing = state.isMixing,
        outcome = result?.let { Outcome(key = it.index + 1 + run.attempt * 100, match = it.match, good = it.match >= 80.0) },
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
                onBack = onHome,
                title = {
                    RollingTitle("Color ${shownIndex + 1} of ${DailyTargets.COUNT}", content)
                    Text(
                        "Daily · attempt ${run.attempt}",
                        style = MaterialTheme.typography.bodySmall,
                        color = content.copy(alpha = 0.75f),
                    )
                },
                trailing = {
                    AnimatedScore(run.displayScore, content)
                    ProgressDots(done = run.results.size, current = shownIndex, color = content)
                },
            )
        },
        card = { rm ->
            (result ?: lastResult.value)?.let { r ->
                ResultCard(
                    headline = dailyWord(r.match),
                    mix = r.mix,
                    target = r.target,
                    match = r.match,
                    chips = listOfNotNull(
                        String.format(Locale.getDefault(), "+%.1f", r.match),
                        if (r.bonus) "+10 thrifty" else null,
                    ),
                    note = null,
                    dropsUsed = r.dropsUsed,
                    thrifty = r.bonus,
                    buttonText = if (r.index == DailyTargets.COUNT - 1) "See my results" else "Next color",
                    reduceMotion = rm,
                    onContinue = viewModel::continueAfterResult,
                )
            }
        },
    )
}

/** Eight little dots: finished, current, still to come. */
@Composable
private fun ProgressDots(done: Int, current: Int, color: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .padding(top = 4.dp)
            .semantics(mergeDescendants = true) { contentDescription = "$done of ${DailyTargets.COUNT} colors done" },
    ) {
        repeat(DailyTargets.COUNT) { i ->
            val scale by animateFloatAsState(if (i == current) 1.35f else 1f, spring(dampingRatio = 0.4f), label = "dot")
            Box(
                Modifier
                    .size(7.dp)
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .clip(CircleShape)
                    .background(if (i < done) color else Color.Transparent)
                    .border(1.2.dp, color.copy(alpha = if (i < done) 1f else 0.5f), CircleShape),
            )
        }
    }
}

/** End of a Daily Run: total, every mix against its target, Share and Play again. */
@Composable
fun RunSummaryScreen(summary: RunSummary, onPlayAgain: () -> Unit, onHome: () -> Unit) {
    val context = LocalContext.current
    val reduceMotion = rememberReduceMotion()
    val ink = MaterialTheme.colorScheme.onBackground
    val paper = MaterialTheme.colorScheme.background
    val run = summary.run
    val shown = rememberCountUp(run.displayScore.toFloat(), 1300, 200, reduceMotion)
    val date = run.date.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault()))

    MenuScaffold(title = null, onBack = onHome) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("DAILY 8 · ${date.uppercase()}", style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = 0.6f))
            Spacer(Modifier.height(6.dp))
            Text(
                "${shown.toInt()}",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 96.sp, lineHeight = 100.sp),
                color = ink,
                modifier = Modifier.semantics { contentDescription = "Score ${run.displayScore} out of ${Scoring.MAX_DAILY_SCORE}" },
            )
            Text("out of ${Scoring.MAX_DAILY_SCORE}", style = MaterialTheme.typography.titleSmall, color = ink.copy(alpha = 0.6f))
            Spacer(Modifier.height(12.dp))
            if (summary.isNewBest) {
                WiggleBadge(if (run.attempt == 1) "Today's score!" else "New best today!", reduceMotion, delayMillis = 1400)
            } else {
                Text("Today's best: ${summary.bestToday}", style = MaterialTheme.typography.titleMedium, color = ink)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Attempt ${run.attempt}" + if (run.assisted) " · assist mode" else "",
                style = MaterialTheme.typography.bodySmall,
                color = ink.copy(alpha = 0.6f),
            )

            Spacer(Modifier.height(22.dp))
            // Every mix against its target, popping in one by one.
            run.results.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    row.forEach { r ->
                        val pop = rememberPop(500 + r.index * 110, reduceMotion, damping = 0.45f)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .padding(vertical = 8.dp)
                                .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                                .semantics(mergeDescendants = true) {
                                    contentDescription = String.format(Locale.getDefault(), "Color %d: %.0f percent", r.index + 1, r.match)
                                },
                        ) {
                            SplitSwatch(r.mix.toColor(), r.target.color.toColor(), 64.dp, ink)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                String.format(Locale.getDefault(), "%.0f%%", r.match) + if (r.bonus) " +10" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = ink.copy(alpha = 0.75f),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                run.results.joinToString("") { Scoring.shareSquare(it.match) },
                fontSize = 22.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { contentDescription = "Share preview" },
            )
            Spacer(Modifier.height(22.dp))
            DripPill(
                text = "Share",
                icon = DripIcons.Share,
                container = ink,
                content = paper,
                onClick = { shareText(context, summary.shareText) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            DripPill(
                text = "Play again",
                icon = DripIcons.Drop,
                container = ink.copy(alpha = 0.08f),
                content = ink,
                onClick = onPlayAgain,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Only your best run of the day counts.",
                style = MaterialTheme.typography.bodySmall,
                color = ink.copy(alpha = 0.55f),
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).padding(8.dp),
            )
        }
    }
}
