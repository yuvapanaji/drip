package com.srini.drip.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.srini.drip.AppContainer
import com.srini.drip.DripApp
import com.srini.drip.data.db.DailyRecord
import com.srini.drip.engine.Streaks
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

data class HistoryStats(
    val daysPlayed: Int = 0,
    val averageDaily: Int = 0,
    val bestDaily: Int = 0,
    val bestEndless: Int = 0,
    val totalDrops: Long = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val totalAttempts: Int = 0,
)

data class HistoryUiState(
    val loaded: Boolean = false,
    val today: LocalDate = LocalDate.now(),
    val records: Map<LocalDate, DailyRecord> = emptyMap(),
    /** Oldest first; always ends with the current month. */
    val months: List<YearMonth> = listOf(YearMonth.now()),
    val stats: HistoryStats = HistoryStats(),
)

class HistoryViewModel(app: AppContainer) : ViewModel() {

    val state: StateFlow<HistoryUiState> = combine(
        app.today,
        app.daily.observeAll(),
        app.stats.endlessBest,
        app.stats.totalDrops,
    ) { today, list, endlessBest, drops ->
        val records = list.mapNotNull { r -> runCatching { LocalDate.parse(r.date) }.getOrNull()?.let { it to r } }.toMap()
        val completed = records.filterValues { it.completed }
        val streak = Streaks.compute(completed.keys, today)
        val first = records.keys.minOrNull()?.let { YearMonth.from(it) } ?: YearMonth.from(today)
        val last = YearMonth.from(today)
        val months = generateSequence(minOf(first, last)) { it.plusMonths(1) }.takeWhile { it <= last }.toList()
        HistoryUiState(
            loaded = true,
            today = today,
            records = records,
            months = months,
            stats = HistoryStats(
                daysPlayed = completed.size,
                averageDaily = if (completed.isEmpty()) 0 else completed.values.map { it.bestScore }.average().roundToInt(),
                bestDaily = completed.values.maxOfOrNull { it.bestScore } ?: 0,
                bestEndless = endlessBest,
                totalDrops = drops,
                currentStreak = streak.current,
                longestStreak = streak.longest,
                totalAttempts = records.values.sumOf { it.attempts },
            ),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    companion object {
        val Factory = viewModelFactory {
            initializer { HistoryViewModel((this[APPLICATION_KEY] as DripApp).container) }
        }
    }
}
