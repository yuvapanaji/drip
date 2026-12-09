package com.srini.drip.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.srini.drip.AppContainer
import com.srini.drip.DripApp
import com.srini.drip.data.db.DailyRecord
import com.srini.drip.engine.DailyRun
import com.srini.drip.engine.DailyTargets
import com.srini.drip.engine.EndlessGame
import com.srini.drip.engine.Rgb
import com.srini.drip.engine.Scoring
import com.srini.drip.engine.ShareText
import com.srini.drip.engine.Streaks
import com.srini.drip.engine.Target
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

/** One dot in the week strip: a finished day shows its best mix. */
data class WeekDot(val date: LocalDate, val swatch: Rgb?, val isToday: Boolean)

data class HomeUiState(
    val loaded: Boolean = false,
    val today: LocalDate = LocalDate.now(),
    val todayTargets: List<Target> = emptyList(),
    val record: DailyRecord? = null,
    /** Today's run in progress (at least one color done), if any. */
    val inProgress: DailyRun? = null,
    val streak: Streaks.Result = Streaks.Result(0, 0),
    val week: List<WeekDot> = emptyList(),
    val endlessBest: Int = 0,
    val endlessGame: EndlessGame? = null,
    val rushBest: Int = 0,
    val quizBest: Int = 0,
) {
    /** Today's first target: the Daily card wears it. */
    val todayColor: Rgb get() = todayTargets.firstOrNull()?.color ?: Rgb(0.95, 0.85, 0.55)
    val completedToday: Boolean get() = record?.completed == true
    val dailyMax: Int get() = Scoring.maxDailyScore(record?.matches?.size?.takeIf { it > 0 } ?: todayTargets.size)
    val shareText: String?
        get() = record?.takeIf { it.completed }?.let {
            ShareText.daily(today, it.bestScore, dailyMax, todayTargets, it.matches, it.assisted, streak.current)
        }
}

private data class Base(
    val today: LocalDate,
    val records: List<DailyRecord>,
    val daily: DailyRun?,
    val endless: EndlessGame?,
    val endlessBest: Int,
)

class HomeViewModel(app: AppContainer) : ViewModel() {

    private var cachedTargets: Pair<LocalDate, List<Target>>? = null

    private fun targetsFor(date: LocalDate): List<Target> {
        cachedTargets?.let { if (it.first == date) return it.second }
        val t = DailyTargets.forDate(date)
        cachedTargets = date to t
        return t
    }

    private val base = combine(
        app.today,
        app.daily.observeAll(),
        app.progress.daily,
        app.progress.endless,
        app.stats.endlessBest,
    ) { today, records, daily, endless, best ->
        Base(
            today = today,
            records = records,
            daily = daily?.first?.takeIf { it.date == today && it.results.isNotEmpty() && !it.isComplete },
            // Only "in progress" once the player has poured something or finished a round.
            endless = endless?.takeIf { (game, drops) -> game.targetIndex > 0 || drops.isNotEmpty() }?.first,
            endlessBest = best,
        )
    }

    val state: StateFlow<HomeUiState> = combine(base, app.stats.rushBest, app.stats.quizBest) { b, rush, quiz ->
        val byDate = b.records.associateBy { it.date }
        val record = byDate[b.today.toString()]
        val finished = b.records.filter { it.completed }.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
        val week = (6 downTo 0).map { back ->
            val d = b.today.minusDays(back.toLong())
            val r = byDate[d.toString()]?.takeIf { it.completed }
            WeekDot(d, r?.let { Rgb.fromArgb(it.bestMixColor) }, back == 0)
        }
        HomeUiState(
            loaded = true,
            today = b.today,
            todayTargets = targetsFor(b.today),
            record = record,
            inProgress = b.daily,
            streak = Streaks.compute(finished, b.today),
            week = week,
            endlessBest = b.endlessBest,
            endlessGame = b.endless,
            rushBest = rush,
            quizBest = quiz,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    companion object {
        val Factory = viewModelFactory {
            initializer { HomeViewModel((this[APPLICATION_KEY] as DripApp).container) }
        }
    }
}
