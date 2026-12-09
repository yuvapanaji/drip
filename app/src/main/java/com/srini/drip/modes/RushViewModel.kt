package com.srini.drip.modes

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.srini.drip.AppContainer
import com.srini.drip.DripApp
import com.srini.drip.data.Settings
import com.srini.drip.engine.PaintMixer
import com.srini.drip.engine.Pigment
import com.srini.drip.engine.RushGame
import com.srini.drip.engine.RushResult
import com.srini.drip.game.glass.DropChange
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RushUiState(
    val game: RushGame,
    val drops: List<Pigment> = emptyList(),
    val change: DropChange = DropChange(0, null),
    /** 3, 2, 1 before the clock starts; 0 once running. */
    val countdown: Int = 3,
    val remainingMs: Long = RushGame.DURATION_MS,
    val last: RushResult? = null,
    val lastKey: Int = 0,
    val over: Boolean = false,
    val best: Int = 0,
    val isNewBest: Boolean = false,
    val dropsUsed: Int = 0,
    val settings: Settings = Settings(),
) {
    val running: Boolean get() = countdown == 0 && !over
}

/** Rush: 60 seconds, as many colors as you can. Great matches add time. */
class RushViewModel(private val app: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(RushUiState(RushGame.start(System.currentTimeMillis())))
    val state: StateFlow<RushUiState> = _state.asStateFlow()

    private var endAt = 0L
    private var pausedLeft: Long? = null
    private var clock: Job? = null

    init {
        viewModelScope.launch { app.settings.settings.collect { s -> _state.update { it.copy(settings = s) } } }
        viewModelScope.launch { app.stats.rushBest.collect { b -> _state.update { it.copy(best = b) } } }
        startCountdown()
    }

    private fun startCountdown() {
        clock?.cancel()
        clock = viewModelScope.launch {
            for (n in 3 downTo 1) {
                _state.update { it.copy(countdown = n) }
                delay(650)
            }
            endAt = SystemClock.elapsedRealtime() + RushGame.DURATION_MS
            _state.update { it.copy(countdown = 0, remainingMs = RushGame.DURATION_MS) }
            tick()
        }
    }

    private suspend fun tick() {
        while (true) {
            val left = (endAt - SystemClock.elapsedRealtime()).coerceAtLeast(0)
            _state.update { it.copy(remainingMs = left) }
            if (left == 0L) {
                finish()
                return
            }
            delay(50)
        }
    }

    private fun finish() {
        val s = _state.value
        if (s.over) return
        _state.update { it.copy(over = true) }
        viewModelScope.launch {
            val newBest = app.stats.recordRush(s.game.score, s.dropsUsed)
            _state.update { it.copy(isNewBest = newBest && s.game.score > 0) }
        }
    }

    /** The clock stops while the app is in the background. */
    fun pause() {
        if (!_state.value.running) return
        pausedLeft = (endAt - SystemClock.elapsedRealtime()).coerceAtLeast(0)
        clock?.cancel()
    }

    fun resume() {
        val left = pausedLeft ?: return
        pausedLeft = null
        if (!_state.value.running) return
        endAt = SystemClock.elapsedRealtime() + left
        clock = viewModelScope.launch { tick() }
    }

    fun addDrop(p: Pigment) = _state.update { s ->
        if (!s.running || s.drops.size >= PaintMixer.MAX_DROPS || p !in s.game.pigments) s
        else s.copy(drops = s.drops + p, change = DropChange(s.change.serial + 1, p))
    }

    fun undo() = _state.update { s ->
        if (!s.running || s.drops.isEmpty()) s
        else s.copy(drops = s.drops.dropLast(1), change = DropChange(s.change.serial + 1, null))
    }

    fun empty() = _state.update { s ->
        if (!s.running || s.drops.isEmpty()) s
        else s.copy(drops = emptyList(), change = DropChange(s.change.serial + 1, null))
    }

    fun done() {
        val s = _state.value
        if (!s.running || s.drops.isEmpty()) return
        val (result, next) = s.game.submit(s.drops)
        endAt += result.bonusMillis
        _state.value = s.copy(
            game = next,
            drops = emptyList(),
            change = DropChange(s.change.serial + 1, null),
            last = result,
            lastKey = s.lastKey + 1,
            dropsUsed = s.dropsUsed + s.drops.size,
        )
    }

    fun playAgain() {
        _state.update {
            RushUiState(
                game = RushGame.start(System.currentTimeMillis()),
                change = DropChange(it.change.serial + 1, null),
                best = it.best,
                settings = it.settings,
            )
        }
        startCountdown()
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { RushViewModel((this[APPLICATION_KEY] as DripApp).container) }
        }
    }
}
