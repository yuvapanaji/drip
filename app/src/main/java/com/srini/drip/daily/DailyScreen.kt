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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.srini.drip.DripApp
import com.srini.drip.engine.DailyTargetResult
import com.srini.drip.engine.StreakTitles
import com.srini.drip.game.AnimatedScore
import com.srini.drip.game.FactBubble
import com.srini.drip.game.GameFeel
import com.srini.drip.game.GameStage
import com.srini.drip.game.GameTopBar
import com.srini.drip.game.Outcome
import com.srini.drip.game.ResultCard
import com.srini.drip.game.RollingTitle
import com.srini.drip.game.WiggleBadge
import com.srini.drip.game.dailyWord
import com.srini.drip.game.moodFor
import com.srini.drip.game.rememberCountUp
import com.srini.drip.game.rememberPop
import com.srini.drip.engine.PaintFacts
import com.srini.drip.ui.components.BuddyMood
import com.srini.drip.ui.components.DripBuddy
import com.srini.drip.ui.components.DripIcons
import com.srini.drip.ui.components.DripPill
import com.srini.drip.ui.components.LocalToaster
import com.srini.drip.ui.components.MatchDrops
import com.srini.drip.ui.components.MenuScaffold
import com.srini.drip.ui.components.SplitSwatch
import com.srini.drip.ui.components.StreakBadge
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
    val count = run.targets.size

    GameStage(
        target = shownTarget,
        drops = state.drops,
        change = state.change,
        pigments = run.currentTarget.palette.paints,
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
                    RollingTitle(shownTarget.name, content)
                    Text(
                        "Daily ${shownIndex + 1} of $count · attempt ${run.attempt}",
                        style = MaterialTheme.typography.bodySmall,
                        color = content,
                    )
                },
                trailing = {
                    AnimatedScore(run.displayScore, content)
                    ProgressDots(count = count, done = run.results.size, current = shownIndex, color = content)
                },
            )
        },
        card = { rm ->
            (result ?: lastResult.value)?.let { r ->
                val last = r.index == count - 1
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
                    buttonText = if (last) "See my results" else "Next color",
                    reduceMotion = rm,
                    onContinue = viewModel::continueAfterResult,
                    mood = moodFor(r.match, r.match >= 80.0),
                    autoAdvanceMillis = if (r.match >= 80.0) 3000L else null,
                )
            }
        },
    )
}

/** One dot per color: finished, current, still to come. */
@Composable
private fun ProgressDots(count: Int, done: Int, current: Int, color: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .padding(top = 4.dp)
            .clearAndSetSemantics { contentDescription = "$done of $count colors done" },
    ) {
        repeat(count) { i ->
            val scale by animateFloatAsState(if (i == current) 1.4f else 1f, spring(dampingRatio = 0.4f), label = "dot")
            Box(
                Modifier
                    .size(8.dp)
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .clip(CircleShape)
                    .background(if (i < done) color else Color.Transparent)
                    .border(1.2.dp, color.copy(alpha = if (i < done) 1f else 0.5f), CircleShape),
            )
        }
    }
}

/** End of a Daily Run: total, every mix against its target, streak, a paint fact, Share and Play again. */
@Composable
fun RunSummaryScreen(summary: RunSummary, onPlayAgain: () -> Unit, onHome: () -> Unit) {
    val context = LocalContext.current
    val toaster = LocalToaster.current
    val reduceMotion = rememberReduceMotion()
    val ink = MaterialTheme.colorScheme.onBackground
    val paper = MaterialTheme.colorScheme.background
    val run = summary.run
    val shown = rememberCountUp(run.displayScore.toFloat(), 1100, 200, reduceMotion)
    val date = run.date.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault()))
    val ratio = run.displayScore.toFloat() / run.maxScore
    val mood = when {
        ratio >= 0.9f -> BuddyMood.ECSTATIC
        ratio >= 0.7f -> BuddyMood.HAPPY
        else -> BuddyMood.CURIOUS
    }
    val bestMix = run.bestMix?.toColor() ?: run.targets.first().color.toColor()

    // Celebrate the streak the first time today's Daily is done.
    LaunchedEffect(summary) {
        if (summary.firstFinishToday && summary.streak >= 1) {
            val milestone = StreakTitles.milestone(summary.streak)
            toaster.show(
                if (summary.streak == 1) "Streak started!" else "${summary.streak}-day streak!",
                milestone ?: StreakTitles.title(summary.streak),
                BuddyMood.ECSTATIC,
                Color(0xFFFF8A3D),
            )
        }
    }

    MenuScaffold(title = null, onBack = onHome) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            DripBuddy(bestMix, mood, 76.dp, reduceMotion = reduceMotion)
            Text("DAILY · ${date.uppercase()}", style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = 0.7f))
            Text(
                "${shown.toInt()}",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 88.sp, lineHeight = 92.sp),
                color = ink,
                modifier = Modifier.semantics { contentDescription = "Score ${run.displayScore} out of ${run.maxScore}" },
            )
            Text("out of ${run.maxScore}", style = MaterialTheme.typography.titleSmall, color = ink.copy(alpha = 0.7f))
            Spacer(Modifier.height(10.dp))
            if (summary.isNewBest) {
                WiggleBadge(if (run.attempt == 1) "Today's score!" else "New best today!", reduceMotion, delayMillis = 1200)
            } else {
                Text("Today's best: ${summary.bestToday}", style = MaterialTheme.typography.titleMedium, color = ink)
            }
            Spacer(Modifier.height(16.dp))

            // Every mix against its target, popping in one by one.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                run.results.forEach { r ->
                    val pop = rememberPop(400 + r.index * 110, reduceMotion, damping = 0.45f)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                            .clearAndSetSemantics {
                                contentDescription = String.format(Locale.getDefault(), "%s: %.0f percent", r.target.name, r.match)
                            },
                    ) {
                        SplitSwatch(r.mix.toColor(), r.target.color.toColor(), 56.dp, ink)
                        Spacer(Modifier.height(4.dp))
                        Text(String.format(Locale.getDefault(), "%.0f%%", r.match), style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.75f))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            MatchDrops(run.results.map { it.target.color.toColor() to it.match }, ink, dropSize = 30.dp, reduceMotion = reduceMotion)
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                StreakBadge(summary.streak, size = 40.dp, reduceMotion = reduceMotion)
                Spacer(Modifier.size(10.dp))
                Column {
                    Text(
                        if (summary.streak == 1) "1-day streak" else "${summary.streak}-day streak",
                        style = MaterialTheme.typography.titleMedium,
                        color = ink,
                    )
                    Text(StreakTitles.title(summary.streak), style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.7f))
                }
            }
            Spacer(Modifier.height(16.dp))
            FactBubble(PaintFacts.pick(run.date.toEpochDay() + run.attempt), ink)
            Spacer(Modifier.height(18.dp))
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
            Text(
                "Only your best run of the day counts.",
                style = MaterialTheme.typography.bodySmall,
                color = ink.copy(alpha = 0.7f),
                modifier = Modifier.padding(10.dp),
            )
        }
    }
}
