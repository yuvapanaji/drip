package com.srini.drip.history

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.srini.drip.data.db.DailyRecord
import com.srini.drip.engine.DailyTargets
import com.srini.drip.engine.Rgb
import com.srini.drip.engine.Scoring
import com.srini.drip.ui.components.DripIcons
import com.srini.drip.ui.components.MatchDrops
import com.srini.drip.ui.components.MenuScaffold
import com.srini.drip.ui.components.RoundIconButton
import com.srini.drip.ui.theme.contentColorOn
import com.srini.drip.ui.theme.toColor
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
fun HistoryScreen(onBack: () -> Unit, viewModel: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val ink = MaterialTheme.colorScheme.onBackground
    var selected by remember { mutableStateOf<LocalDate?>(null) }

    MenuScaffold(title = "History", onBack = onBack) {
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BigStat("Current streak", state.stats.currentStreak, if (state.stats.currentStreak == 1) "day" else "days", Modifier.weight(1f))
            BigStat("Longest streak", state.stats.longestStreak, if (state.stats.longestStreak == 1) "day" else "days", Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))
        if (state.loaded) {
            PaletteCalendar(state, selected, onSelect = { selected = if (selected == it) null else it })
        }
        Spacer(Modifier.height(12.dp))
        AnimatedContent(
            targetState = selected?.let { d -> d to state.records[d] },
            transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.92f)) togetherWith fadeOut() },
            label = "day",
        ) { pick ->
            if (pick != null) DayDetail(pick.first, pick.second) else {
                Text(
                    "Each finished day becomes a paint swatch in the color of your best mix. Tap one to see it.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ink.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Text("STATS", style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = 0.7f))
        Spacer(Modifier.height(10.dp))
        val fmt = NumberFormat.getIntegerInstance()
        val tiles = listOf(
            "Days played" to fmt.format(state.stats.daysPlayed),
            "Average daily" to fmt.format(state.stats.averageDaily),
            "Best daily" to fmt.format(state.stats.bestDaily),
            "Best Endless" to fmt.format(state.stats.bestEndless),
            "Drops poured" to fmt.format(state.stats.totalDrops),
            "Daily attempts" to fmt.format(state.stats.totalAttempts),
        )
        tiles.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                row.forEach { (label, value) -> StatTile(label, value, Modifier.weight(1f)) }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun BigStat(label: String, value: Int, unit: String, modifier: Modifier) {
    val ink = MaterialTheme.colorScheme.onBackground
    Column(
        modifier
            .clip(RoundedCornerShape(28.dp))
            .background(ink)
            .padding(18.dp)
            .semantics(mergeDescendants = true) { },
    ) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.background.copy(alpha = 0.7f))
        Row(verticalAlignment = Alignment.Bottom) {
            Text("$value", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.background)
            Text(" $unit", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.background.copy(alpha = 0.7f), modifier = Modifier.padding(bottom = 6.dp))
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier) {
    val ink = MaterialTheme.colorScheme.onBackground
    Column(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(16.dp)
            .semantics(mergeDescendants = true) { },
    ) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = ink)
        Text(label, style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = 0.65f))
    }
}

@Composable
private fun PaletteCalendar(state: HistoryUiState, selected: LocalDate?, onSelect: (LocalDate) -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    val pager = rememberPagerState(initialPage = state.months.lastIndex) { state.months.size }
    val scope = rememberCoroutineScope()
    LaunchedEffect(state.months.size) { pager.scrollToPage(state.months.lastIndex) }
    val locale = Locale.getDefault()
    val firstDay = WeekFields.of(locale).firstDayOfWeek
    val month = state.months.getOrElse(pager.currentPage) { state.months.last() }

    Column(
        Modifier
            .clip(RoundedCornerShape(32.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundIconButton(
                DripIcons.ChevronLeft, "Previous month", ink,
                { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                enabled = pager.currentPage > 0, size = 48.dp, outlined = false,
            )
            Text(
                month.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale)),
                style = MaterialTheme.typography.titleLarge,
                color = ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            RoundIconButton(
                DripIcons.ChevronRight, "Next month", ink,
                { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                enabled = pager.currentPage < state.months.lastIndex, size = 48.dp, outlined = false,
            )
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            (0 until 7).forEach { i ->
                Text(
                    firstDay.plus(i.toLong()).getDisplayName(TextStyle.NARROW, locale),
                    style = MaterialTheme.typography.labelSmall,
                    color = ink.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cell = maxWidth / 7
            HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth().height(cell * 6)) { page ->
                MonthGrid(state.months[page], firstDay, state, selected, onSelect)
            }
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    firstDay: DayOfWeek,
    state: HistoryUiState,
    selected: LocalDate?,
    onSelect: (LocalDate) -> Unit,
) {
    val lead = (month.atDay(1).dayOfWeek.value - firstDay.value + 7) % 7
    val days = month.lengthOfMonth()
    Column {
        for (week in 0 until 6) {
            Row(Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val dayNum = week * 7 + col - lead + 1
                    Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        if (dayNum in 1..days) {
                            val date = month.atDay(dayNum)
                            DayCell(date, state.records[date], date == state.today, date == selected, date.isAfter(state.today), onSelect)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    record: DailyRecord?,
    isToday: Boolean,
    isSelected: Boolean,
    isFuture: Boolean,
    onSelect: (LocalDate) -> Unit,
) {
    val ink = MaterialTheme.colorScheme.onBackground
    val played = record?.completed == true
    val scale by animateFloatAsState(if (isSelected) 1.12f else 1f, spring(dampingRatio = 0.4f, stiffness = 400f), label = "cell")
    val swatch = record?.takeIf { it.completed }?.let { Rgb.fromArgb(it.bestMixColor) }
    val description = buildString {
        append(date.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault())))
        if (played) append(", score ${record?.bestScore}") else if (!isFuture) append(", not played")
        if (record?.assisted == true) append(", assist mode")
    }
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            // The whole cell is the tap target (48dp+); the 3dp gap between circles is only visual.
            .clip(CircleShape)
            .clickable(enabled = !isFuture, role = Role.Button) { onSelect(date) }
            .clearAndSetSemantics { contentDescription = description }
            .padding(3.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .then(if (swatch != null) Modifier.background(swatch.toColor()) else Modifier)
            .then(if (isToday || isSelected) Modifier.border(2.dp, ink, CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "${date.dayOfMonth}",
            fontSize = 13.sp,
            style = MaterialTheme.typography.bodySmall,
            color = when {
                swatch != null -> contentColorOn(swatch)
                isFuture -> ink.copy(alpha = 0.25f)
                else -> ink.copy(alpha = 0.7f)
            },
        )
        if (record?.assisted == true) {
            // Small assist marker.
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(swatch?.let { contentColorOn(it) } ?: ink),
            )
        }
    }
}

@Composable
private fun DayDetail(date: LocalDate, record: DailyRecord?) {
    val ink = MaterialTheme.colorScheme.onBackground
    val swatch = record?.takeIf { it.completed }?.let { Rgb.fromArgb(it.bestMixColor) }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(swatch?.toColor() ?: MaterialTheme.colorScheme.surfaceVariant)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val content = swatch?.let { contentColorOn(it) } ?: ink
        Column(Modifier.weight(1f)) {
            Text(
                date.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.getDefault())),
                style = MaterialTheme.typography.titleMedium,
                color = content,
            )
            if (record?.completed == true) {
                // That day's colors, filled to how well each was matched (no squares).
                val targets = remember(date) { DailyTargets.forDate(date) }
                MatchDrops(
                    items = record.matches.mapIndexed { i, m -> (targets.getOrNull(i)?.color?.toColor() ?: content) to m },
                    outline = content,
                    dropSize = 24.dp,
                )
                Text(
                    "${record.attempts} ${if (record.attempts == 1) "attempt" else "attempts"}" + if (record.assisted) " · assist mode" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = content,
                )
            } else {
                Text(
                    if ((record?.attempts ?: 0) > 0) "Started but not finished" else "No Daily that day",
                    style = MaterialTheme.typography.bodyMedium,
                    color = content,
                )
            }
        }
        if (record?.completed == true) {
            Text("${record.bestScore}", style = MaterialTheme.typography.displaySmall, color = content)
        }
    }
}
