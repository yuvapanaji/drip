package com.srini.drip.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.srini.drip.engine.ColorScience
import com.srini.drip.engine.Pigment
import com.srini.drip.engine.Scoring
import com.srini.drip.game.rememberPop
import com.srini.drip.DripApp
import com.srini.drip.ui.components.DripIcons
import com.srini.drip.ui.components.UpdateCard
import com.srini.drip.ui.components.DripPill
import com.srini.drip.ui.components.MenuScaffold
import com.srini.drip.ui.components.PigmentDrop
import com.srini.drip.ui.components.RoundIconButton
import com.srini.drip.ui.components.shareText
import com.srini.drip.ui.LocalWindowSizeClass
import com.srini.drip.ui.rememberReduceMotion
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import com.srini.drip.ui.theme.DripColors
import com.srini.drip.ui.theme.toColor
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HomeScreen(
    onDaily: () -> Unit,
    onEndless: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
    onDebug: (() -> Unit)?,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val reduceMotion = rememberReduceMotion()
    val ink = MaterialTheme.colorScheme.onBackground

    // Center vertically only on big screens (tablets, unfolded foldables), not on tall phones.
    val size = LocalWindowSizeClass.current
    val tall = size?.heightSizeClass == WindowHeightSizeClass.Expanded &&
        size.widthSizeClass != WindowWidthSizeClass.Compact
    MenuScaffold(title = null, onBack = null, centerVertically = tall) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) { heading() }
                    .pointerInput(onDebug) { if (onDebug != null) detectTapGestures(onLongPress = { onDebug() }) },
            ) {
                PigmentDrop(state.todayColor.toColor(), 34.dp, ink)
                Spacer(Modifier.width(6.dp))
                Text("Drip", style = MaterialTheme.typography.displaySmall, color = ink)
            }
            RoundIconButton(DripIcons.Calendar, "History and stats", ink, onHistory, size = 48.dp, outlined = false)
            RoundIconButton(DripIcons.Sliders, "Settings", ink, onSettings, size = 48.dp, outlined = false)
        }
        Spacer(Modifier.height(18.dp))

        // Beta build only: quietly look for a new version and offer it here.
        val updater = (LocalContext.current.applicationContext as DripApp).container.updater
        if (updater != null) {
            LaunchedEffect(Unit) { updater.check() }
            UpdateCard(updater)
        }

        val a = rememberPop(60, reduceMotion, damping = 0.7f)
        Box(Modifier.graphicsLayer { alpha = a.value; translationY = (1 - a.value) * 60f * density }) {
            DailyCard(state, reduceMotion, onDaily)
        }
        Spacer(Modifier.height(16.dp))
        val b = rememberPop(160, reduceMotion, damping = 0.7f)
        Box(Modifier.graphicsLayer { alpha = b.value; translationY = (1 - b.value) * 60f * density }) {
            EndlessCard(state, onEndless)
        }
        Spacer(Modifier.height(20.dp))
        Text(
            "A fresh Daily 8 arrives every midnight.",
            style = MaterialTheme.typography.bodySmall,
            color = ink.copy(alpha = 0.55f),
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun DailyCard(state: HomeUiState, reduceMotion: Boolean, onPlay: () -> Unit) {
    val context = LocalContext.current
    val bg = state.todayColor.toColor()
    val content = if (ColorScience.prefersDarkContent(state.todayColor)) DripColors.Ink else Color.White
    val date = state.today.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault()))
    val record = state.record
    val progress = state.inProgress

    // Slowly drifting paint blobs in lighter and darker shades of today's color.
    val drift by rememberInfiniteTransition(label = "drift").animateFloat(
        0f, 6.2832f, infiniteRepeatable(tween(14_000, easing = LinearEasing), RepeatMode.Restart), label = "drift",
    )
    val t = if (reduceMotion) 0.8f else drift

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(36.dp))
            .background(bg)
            .drawBehind {
                val w = size.width
                val h = size.height
                drawCircle(lerp(bg, Color.White, 0.22f), radius = w * 0.32f, center = Offset(w * (0.88f + 0.03f * cos(t)), h * (0.12f + 0.04f * sin(t))))
                drawCircle(lerp(bg, Color.Black, 0.10f), radius = w * 0.22f, center = Offset(w * (0.98f + 0.03f * sin(t)), h * (0.55f + 0.05f * cos(t))))
                drawCircle(lerp(bg, Color.White, 0.12f), radius = w * 0.14f, center = Offset(w * (0.72f + 0.04f * sin(t * 2)), h * (0.38f + 0.03f * cos(t))))
            }
            .padding(24.dp),
    ) {
        Text("DAILY 8", style = MaterialTheme.typography.labelMedium, color = content.copy(alpha = 0.75f))
        Text(date, style = MaterialTheme.typography.titleMedium, color = content)
        Spacer(Modifier.height(18.dp))

        when {
            record?.completed == true -> {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        "${record.bestScore}",
                        style = MaterialTheme.typography.displayLarge,
                        color = content,
                        modifier = Modifier.semantics { contentDescription = "Today's best ${record.bestScore} out of 880" },
                    )
                    Text(
                        " /${Scoring.MAX_DAILY_SCORE}" + if (record.assisted) " · assist" else "",
                        style = MaterialTheme.typography.titleSmall,
                        color = content.copy(alpha = 0.7f),
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
                Text(
                    record.matches.joinToString("") { Scoring.shareSquare(it) },
                    fontSize = 18.sp,
                    modifier = Modifier.semantics { contentDescription = "Results of today's colors" },
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Done today · ${record.attempts} ${if (record.attempts == 1) "attempt" else "attempts"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = content.copy(alpha = 0.8f),
                )
            }
            progress != null -> {
                Text("Color ${progress.index + 1} of 8", style = MaterialTheme.typography.headlineLarge, color = content)
                Text("Your run is saved. Pick up where you left off.", style = MaterialTheme.typography.bodyMedium, color = content.copy(alpha = 0.8f))
            }
            else -> {
                Text("8 new colors", style = MaterialTheme.typography.headlineLarge, color = content)
                Text("Same colors for everyone today.", style = MaterialTheme.typography.bodyMedium, color = content.copy(alpha = 0.8f))
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(DripIcons.Drop, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                when {
                    state.streak.current > 1 -> "${state.streak.current}-day streak"
                    state.streak.current == 1 -> "1-day streak. Come back tomorrow!"
                    else -> "Finish today to start a streak"
                },
                style = MaterialTheme.typography.titleSmall,
                color = content,
            )
        }
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DripPill(
                text = when {
                    record?.completed == true -> "Play again"
                    progress != null -> "Continue"
                    else -> "Play"
                },
                icon = DripIcons.Play,
                container = content,
                content = bg,
                onClick = onPlay,
                modifier = Modifier.weight(1f),
            )
            state.shareText?.let { text ->
                RoundIconButton(DripIcons.Share, "Share today's score", content, { shareText(context, text) })
            }
        }
    }
}

@Composable
private fun EndlessCard(state: HomeUiState, onPlay: () -> Unit) {
    val container = MaterialTheme.colorScheme.onBackground
    val content = MaterialTheme.colorScheme.background
    val fmt = NumberFormat.getIntegerInstance()
    val game = state.endlessGame

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(container)
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        Text("Endless", style = MaterialTheme.typography.headlineMedium, color = content)
        Text(
            when {
                game != null -> "Round ${game.round} in progress · ${fmt.format(game.score)} pts"
                state.endlessBest > 0 -> "Best ${fmt.format(state.endlessBest)}"
                else -> "How far can you pour?"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = content.copy(alpha = 0.75f),
        )
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                Pigment.BASIC.forEach { PigmentDrop(it, 18.dp, content) }
            }
            DripPill(
                text = if (game != null) "Continue" else "Play",
                icon = DripIcons.Play,
                container = content,
                content = container,
                onClick = onPlay,
            )
        }
    }
}
