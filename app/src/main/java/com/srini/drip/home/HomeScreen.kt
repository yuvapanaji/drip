package com.srini.drip.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.srini.drip.DripApp
import com.srini.drip.engine.ColorScience
import com.srini.drip.engine.DailyTargets
import com.srini.drip.engine.PaintFacts
import com.srini.drip.engine.Pigment
import com.srini.drip.engine.StreakTitles
import com.srini.drip.game.rememberPop
import com.srini.drip.ui.LocalWindowSizeClass
import com.srini.drip.ui.components.BuddyMood
import com.srini.drip.ui.components.DripBuddy
import com.srini.drip.ui.components.DripIcons
import com.srini.drip.ui.components.DripPill
import com.srini.drip.ui.components.MatchDrops
import com.srini.drip.ui.components.MenuScaffold
import com.srini.drip.ui.components.PigmentDrop
import com.srini.drip.ui.components.RoundIconButton
import com.srini.drip.ui.components.StreakBadge
import com.srini.drip.ui.components.UpdateCard
import com.srini.drip.ui.components.WeekDay
import com.srini.drip.ui.components.WeekStrip
import com.srini.drip.ui.components.shareText
import com.srini.drip.ui.rememberReduceMotion
import com.srini.drip.ui.theme.DripColors
import com.srini.drip.ui.theme.Fredoka
import com.srini.drip.ui.theme.pigmentColor
import com.srini.drip.ui.theme.toColor
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun HomeScreen(
    onDaily: () -> Unit,
    onEndless: () -> Unit,
    onRush: () -> Unit,
    onZen: () -> Unit,
    onQuiz: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
    onDebug: (() -> Unit)?,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val reduceMotion = rememberReduceMotion()
    val ink = MaterialTheme.colorScheme.onBackground
    var fact by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(fact) {
        if (fact != null) {
            delay(7000)
            fact = null
        }
    }

    // Center vertically only on big screens (tablets, unfolded foldables), not on tall phones.
    val size = LocalWindowSizeClass.current
    val tall = size?.heightSizeClass == WindowHeightSizeClass.Expanded && size.widthSizeClass != WindowWidthSizeClass.Compact
    // Phone held sideways: Daily card on the left, everything else on the right, so Play is visible right away.
    val sideways = size?.heightSizeClass == WindowHeightSizeClass.Compact && size.widthSizeClass != WindowWidthSizeClass.Compact

    val header: @Composable ColumnScope.() -> Unit = {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            // Dot: tap for a paint fact.
            DripBuddy(
                color = state.todayColor.toColor(),
                mood = if (state.completedToday) BuddyMood.HAPPY else BuddyMood.CURIOUS,
                size = 46.dp,
                reduceMotion = reduceMotion,
                onTap = { fact = PaintFacts.pick(Random.nextLong()) },
            )
            Spacer(Modifier.width(4.dp))
            Text(
                "Drip",
                style = MaterialTheme.typography.displaySmall,
                color = ink,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() }
                    .pointerInput(onDebug) { if (onDebug != null) detectTapGestures(onLongPress = { onDebug() }) },
            )
            RoundIconButton(DripIcons.Calendar, "History and stats", ink, onHistory, size = 48.dp, outlined = false)
            RoundIconButton(DripIcons.Sliders, "Settings", ink, onSettings, size = 48.dp, outlined = false)
        }
        AnimatedVisibility(
            visible = fact != null,
            enter = expandVertically(spring(dampingRatio = 0.7f)) + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            SpeechBubble(fact.orEmpty(), ink) { fact = null }
        }
        Spacer(Modifier.height(14.dp))

        // Beta build only: quietly look for a new version and offer it here.
        val updater = (LocalContext.current.applicationContext as DripApp).container.updater
        if (updater != null) {
            LaunchedEffect(Unit) { updater.check() }
            UpdateCard(updater)
        }
    }
    val daily: @Composable () -> Unit = {
        if (!state.loaded) {
            // Hold the card's place until today's data is in, so it never flashes "0 new colors".
            Spacer(Modifier.fillMaxWidth().height(if (sideways) 300.dp else 360.dp))
        } else {
            val a = rememberPop(60, reduceMotion, damping = 0.7f)
            Box(Modifier.graphicsLayer { alpha = a.value; translationY = (1 - a.value) * 60f * density }) {
                DailyCard(state, reduceMotion, onDaily, compact = sideways)
            }
        }
    }
    val more: @Composable ColumnScope.() -> Unit = {
        Text("MORE WAYS TO PLAY", style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = 0.7f))
        Spacer(Modifier.height(10.dp))
        ModesGrid(state, reduceMotion, onEndless, onRush, onZen, onQuiz)
        Spacer(Modifier.height(18.dp))
        Text(
            "A fresh Daily ${DailyTargets.COUNT} arrives every midnight.",
            style = MaterialTheme.typography.bodySmall,
            color = ink.copy(alpha = 0.7f),
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(12.dp))
    }

    if (sideways) {
        MenuScaffold(title = null, onBack = null, maxWidth = 1000.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.Top) {
                Box(Modifier.weight(1f).padding(top = 8.dp)) { daily() }
                Column(Modifier.weight(1f)) {
                    header()
                    more()
                }
            }
        }
    } else {
        MenuScaffold(title = null, onBack = null, centerVertically = tall) {
            header()
            daily()
            Spacer(Modifier.height(20.dp))
            more()
        }
    }
}

/** Dot's speech bubble with a paint fact. */
@Composable
private fun SpeechBubble(text: String, ink: Color, onClose: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = ink,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 22.dp, bottomEnd = 22.dp, bottomStart = 22.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(onClick = onClose)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun DailyCard(state: HomeUiState, reduceMotion: Boolean, onPlay: () -> Unit, compact: Boolean = false) {
    val gap = if (compact) 8.dp else 14.dp
    val context = LocalContext.current
    val bg = state.todayColor.toColor()
    val content = if (ColorScience.prefersDarkContent(state.todayColor)) DripColors.OnColorDark else Color.White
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
                drawCircle(lerp(bg, Color.White, 0.22f), radius = w * 0.32f, center = Offset(w * (0.88f + 0.03f * cos(t)), h * (0.1f + 0.04f * sin(t))))
                drawCircle(lerp(bg, Color.Black, 0.10f), radius = w * 0.22f, center = Offset(w * (0.98f + 0.03f * sin(t)), h * (0.45f + 0.05f * cos(t))))
                drawCircle(lerp(bg, Color.White, 0.12f), radius = w * 0.14f, center = Offset(w * (0.72f + 0.04f * sin(t * 2)), h * (0.3f + 0.03f * cos(t))))
            }
            .padding(if (compact) 18.dp else 22.dp),
    ) {
        Text("DAILY ${state.todayTargets.size.takeIf { it > 0 } ?: DailyTargets.COUNT}", style = MaterialTheme.typography.labelMedium, color = content)
        Text(date, style = MaterialTheme.typography.titleMedium, color = content)
        Spacer(Modifier.height(gap))

        when {
            record?.completed == true -> {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        "${record.bestScore}",
                        style = MaterialTheme.typography.displayLarge,
                        color = content,
                        modifier = Modifier.semantics { contentDescription = "Today's best ${record.bestScore} out of ${state.dailyMax}" },
                    )
                    Text(
                        " /${state.dailyMax}" + if (record.assisted) " · assist" else "",
                        style = MaterialTheme.typography.titleSmall,
                        color = content,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
                MatchDrops(
                    items = record.matches.mapIndexed { i, m -> (state.todayTargets.getOrNull(i)?.color?.toColor() ?: content) to m },
                    outline = content,
                    dropSize = 28.dp,
                    reduceMotion = reduceMotion,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Done today · ${record.attempts} ${if (record.attempts == 1) "attempt" else "attempts"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = content,
                )
            }
            progress != null -> {
                Text("Color ${progress.index + 1} of ${progress.targets.size}", style = MaterialTheme.typography.headlineLarge, color = content)
                Text("Your run is saved. Pick up where you left off.", style = MaterialTheme.typography.bodyMedium, color = content)
            }
            else -> {
                Text("${state.todayTargets.size} new colors", style = MaterialTheme.typography.headlineLarge, color = content)
                val sets = state.todayTargets.map { it.palette.displayName }.distinct()
                Text(
                    "Today's paints: " + when (sets.size) {
                        0 -> "classic"
                        1 -> sets[0]
                        else -> sets.dropLast(1).joinToString(", ") + " & " + sets.last()
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = content,
                )
            }
        }

        Spacer(Modifier.height(gap))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StreakBadge(state.streak.current, size = 38.dp, reduceMotion = reduceMotion)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    when (state.streak.current) {
                        0 -> "No streak yet"
                        1 -> "1-day streak"
                        else -> "${state.streak.current}-day streak"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = content,
                )
                Text(
                    if (state.streak.current == 0) "Finish today's Daily to start one" else StreakTitles.title(state.streak.current),
                    style = MaterialTheme.typography.bodySmall,
                    color = content,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        WeekStrip(
            days = state.week.map { WeekDay(it.date, it.swatch?.toColor(), it.isToday) },
            ink = content,
            reduceMotion = reduceMotion,
        )
        Spacer(Modifier.height(if (compact) 10.dp else 16.dp))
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
                RoundIconButton(DripIcons.Share, "Share today's result", content, { shareText(context, text) })
            }
        }
    }
}

@Composable
private fun ModesGrid(
    state: HomeUiState,
    reduceMotion: Boolean,
    onEndless: () -> Unit,
    onRush: () -> Unit,
    onZen: () -> Unit,
    onQuiz: () -> Unit,
) {
    val fmt = NumberFormat.getIntegerInstance()
    val ink = MaterialTheme.colorScheme.onBackground
    val paper = MaterialTheme.colorScheme.background
    val game = state.endlessGame
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ModeTile(
                title = "Endless",
                subtitle = when {
                    game != null -> "Round ${game.round} · tap to continue"
                    state.endlessBest > 0 -> "Best ${fmt.format(state.endlessBest)}"
                    else -> "How far can you go?"
                },
                bg = ink,
                fg = paper,
                delay = 120,
                reduceMotion = reduceMotion,
                onClick = onEndless,
                modifier = Modifier.weight(1f),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Pigment.BASIC.forEach { PigmentDrop(it, 16.dp, paper) }
                }
            }
            ModeTile(
                title = "Rush",
                subtitle = if (state.rushBest > 0) "Best ${fmt.format(state.rushBest)}" else "Beat the clock",
                bg = pigmentColor(Pigment.TANGERINE),
                fg = DripColors.Ink,
                delay = 180,
                reduceMotion = reduceMotion,
                onClick = onRush,
                modifier = Modifier.weight(1f),
            ) {
                Text("60s", fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = DripColors.Ink)
            }
        }
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ModeTile(
                title = "Zen",
                subtitle = "No score. Just paint.",
                bg = pigmentColor(Pigment.SKY),
                fg = DripColors.Ink,
                delay = 240,
                reduceMotion = reduceMotion,
                onClick = onZen,
                modifier = Modifier.weight(1f),
            ) {
                Icon(DripIcons.Wave, contentDescription = null, tint = DripColors.Ink, modifier = Modifier.size(24.dp))
            }
            ModeTile(
                title = "Quiz",
                subtitle = if (state.quizBest > 0) "Best ${state.quizBest}/6" else "Guess the recipe",
                bg = pigmentColor(Pigment.BUBBLEGUM),
                fg = DripColors.Ink,
                delay = 300,
                reduceMotion = reduceMotion,
                onClick = onQuiz,
                modifier = Modifier.weight(1f),
            ) {
                Text("?", fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = DripColors.Ink)
            }
        }
    }
}

/** A colorful, squishy tile for a game mode. */
@Composable
private fun ModeTile(
    title: String,
    subtitle: String,
    bg: Color,
    fg: Color,
    delay: Int,
    reduceMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val squish by animateFloatAsState(if (pressed) 1f else 0f, spring(dampingRatio = 0.35f, stiffness = 600f), label = "tile")
    val pop = rememberPop(delay, reduceMotion, damping = 0.55f)
    Column(
        modifier
            .fillMaxHeight()
            .heightIn(min = 118.dp)
            .graphicsLayer {
                val s = pop.value * (1f - 0.05f * squish)
                scaleX = s
                scaleY = s
                alpha = pop.value.coerceIn(0f, 1f)
            }
            .clip(RoundedCornerShape(28.dp))
            .background(bg)
            .clickable(interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(16.dp)
            .clearAndSetSemantics { contentDescription = "$title. $subtitle" },
    ) {
        badge()
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, color = fg)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = fg, maxLines = 2)
    }
}
