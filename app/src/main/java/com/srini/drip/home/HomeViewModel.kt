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
import com.srini.drip.engine.ShareText
import com.srini.drip.engine.Streaks
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class HomeUiState(
    val loaded: Boolean = false,
    val today: LocalDate = LocalDate.now(),
    /** Today's first target: the Daily card wears it. */
    val todayColor: Rgb = Rgb(0.95, 0.85, 0.55),
    val record: DailyRecord? = null,
    /** Today's run in progress (at least one color done), if any. */
    val inProgress: DailyRun? = null,
    val streak: Streaks.Result = Streaks.Result(0, 0),
    val endlessBest: Int = 0,
    val endlessGame: EndlessGame? = null,
) {
    val completedToday: Boolean get() = record?.completed == true
    val shareText: String?
        get() = record?.takeIf { it.completed }?.let { ShareText.daily(today, it.bestScore, it.matches, it.assisted) }
}

class HomeViewModel(app: AppContainer) : ViewModel() {

    private var cachedColor: Pair<LocalDate, Rgb>? = null

    private fun colorFor(date: LocalDate): Rgb {
        cachedColor?.let { if (it.first == date) return it.second }
        val c = DailyTargets.forDate(date).first().color
        cachedColor = date to c
        return c
    }

    val state: StateFlow<HomeUiState> = combine(
        app.today,
        app.daily.observeAll(),
        app.progress.daily,
        app.progress.endless,
        app.stats.endlessBest,
    ) { today, records, daily, endless, best ->
        val record = records.firstOrNull { it.date == today.toString() }
        val finished = records.filter { it.completed }.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
        HomeUiState(
            loaded = true,
            today = today,
            todayColor = colorFor(today),
            record = record,
            inProgress = daily?.first?.takeIf { it.date == today && it.results.isNotEmpty() && !it.isComplete },
            streak = Streaks.compute(finished, today),
            endlessBest = best,
            // Only call it "in progress" once the player has actually poured or finished a round.
            endlessGame = endless?.takeIf { (game, drops) -> game.targetIndex > 0 || drops.isNotEmpty() }?.first,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    companion object {
        val Factory = viewModelFactory {
            initializer { HomeViewModel((this[APPLICATION_KEY] as DripApp).container) }
        }
    }
}
