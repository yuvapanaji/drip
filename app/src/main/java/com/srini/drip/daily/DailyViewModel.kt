package com.srini.drip.daily

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.srini.drip.AppContainer
import com.srini.drip.DripApp
import com.srini.drip.data.Settings
import com.srini.drip.engine.DailyRun
import com.srini.drip.engine.DailyTargetResult
import com.srini.drip.engine.PaintMixer
import com.srini.drip.engine.Pigment
import com.srini.drip.engine.ShareText
import com.srini.drip.engine.Streaks
import com.srini.drip.game.glass.DropChange
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Shown after the last color of a run. */
data class RunSummary(
    val run: DailyRun,
    val isNewBest: Boolean,
    val bestToday: Int,
    val shareText: String,
    /** Current streak after this run. */
    val streak: Int = 0,
    /** True the first time today's Daily is finished (the streak just grew). */
    val firstFinishToday: Boolean = false,
)

data class DailyUiState(
    /** Null while loading. */
    val run: DailyRun? = null,
    val drops: List<Pigment> = emptyList(),
    val change: DropChange = DropChange(0, null),
    val result: DailyTargetResult? = null,
    val summary: RunSummary? = null,
    val settings: Settings = Settings(),
) {
    val isMixing: Boolean get() = run != null && result == null && summary == null && !run.isComplete
}

class DailyViewModel(private val app: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(DailyUiState())
    val state: StateFlow<DailyUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { app.settings.settings.collect { s -> _state.update { it.copy(settings = s) } } }
        viewModelScope.launch {
            val today = LocalDate.now()
            val saved = app.progress.loadDaily()
            if (saved != null && saved.first.date == today && !saved.first.isComplete) {
                _state.update { it.copy(run = saved.first, drops = saved.second) }
            } else {
                startNewRun(today)
            }
        }
        viewModelScope.launch { app.resets.collect { pendingSummary = null; startNewRun(LocalDate.now()) } }
        // Save the run in progress shortly after every change.
        viewModelScope.launch {
            _state.map { s -> s.run to (if (s.result == null) s.drops else emptyList()) }
                .distinctUntilChanged()
                .collectLatest { (run, drops) ->
                    if (run == null) return@collectLatest
                    delay(150)
                    if (run.isComplete || run.results.isEmpty() && drops.isEmpty()) app.progress.clearDaily()
                    else app.progress.saveDaily(run, drops)
                }
        }
    }

    private suspend fun startNewRun(date: LocalDate) {
        val attempts = app.daily.get(date)?.attempts ?: 0
        val run = DailyRun.start(date, attempts + 1)
        _state.update {
            it.copy(
                run = run,
                drops = emptyList(),
                change = DropChange(it.change.serial + 1, null),
                result = null,
                summary = null,
            )
        }
    }

    /** Called whenever the Daily screen is opened: yesterday's unfinished run gives way to today's puzzle. */
    fun onEnter() {
        val s = _state.value
        val run = s.run ?: return
        val today = LocalDate.now()
        if (run.date != today && s.result == null) {
            viewModelScope.launch { startNewRun(today) }
        }
    }

    fun addDrop(p: Pigment) = _state.update { s ->
        if (!s.isMixing || s.drops.size >= PaintMixer.MAX_DROPS || p !in (s.run?.currentTarget?.palette?.paints ?: emptyList())) s
        else s.copy(drops = s.drops + p, change = DropChange(s.change.serial + 1, p))
    }

    fun undo() = _state.update { s ->
        if (!s.isMixing || s.drops.isEmpty()) s
        else s.copy(drops = s.drops.dropLast(1), change = DropChange(s.change.serial + 1, null))
    }

    fun empty() = _state.update { s ->
        if (!s.isMixing || s.drops.isEmpty()) s
        else s.copy(drops = emptyList(), change = DropChange(s.change.serial + 1, null))
    }

    fun done() {
        val s = _state.value
        val run = s.run ?: return
        if (!s.isMixing || s.drops.isEmpty()) return
        val first = run.results.isEmpty()
        val (result, next) = run.submit(s.drops, assisted = s.settings.assist)
        _state.value = s.copy(run = next, result = result)
        viewModelScope.launch {
            if (first) app.daily.countAttempt(next.date)
            app.stats.addDrops(s.drops.size)
            if (next.isComplete) {
                val wasDone = app.daily.get(next.date)?.completed == true
                val isBest = app.daily.recordFinishedRun(next)
                val record = app.daily.get(next.date)
                val best = record?.bestScore ?: next.displayScore
                val finished = app.daily.observeAll().first()
                    .filter { it.completed }
                    .mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
                val streak = Streaks.compute(finished, LocalDate.now()).current
                // Share the day's best run (its matches), with the day's colors.
                val share = if (record != null && record.completed) {
                    ShareText.daily(next.date, record.bestScore, next.maxScore, next.targets, record.matches, record.assisted, streak)
                } else {
                    ShareText.daily(next.date, next.displayScore, next.maxScore, next.targets, next.results.map { it.match }, next.assisted, streak)
                }
                pendingSummary = RunSummary(next, isBest, best, share, streak, firstFinishToday = !wasDone)
            }
        }
    }

    private var pendingSummary: RunSummary? = null

    fun continueAfterResult() {
        val s = _state.value
        val run = s.run ?: return
        if (s.result == null) return
        if (run.isComplete) {
            viewModelScope.launch {
                // The summary is prepared right after Done; wait briefly if storage is still busy,
                // and fall back to this run's own numbers if it never arrives.
                var waited = 0
                while (pendingSummary == null && waited < 3_000) {
                    delay(30)
                    waited += 30
                }
                val summary = pendingSummary ?: RunSummary(
                    run = run,
                    isNewBest = false,
                    bestToday = run.displayScore,
                    shareText = ShareText.daily(run.date, run.displayScore, run.maxScore, run.targets, run.results.map { it.match }, run.assisted),
                )
                _state.update { it.copy(result = null, summary = summary) }
                pendingSummary = null
            }
        } else {
            _state.update { it.copy(result = null, drops = emptyList(), change = DropChange(it.change.serial + 1, null)) }
        }
    }

    fun playAgain() {
        viewModelScope.launch { startNewRun(LocalDate.now()) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { DailyViewModel((this[APPLICATION_KEY] as DripApp).container) }
        }
    }
}
