package com.srini.drip.game

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.srini.drip.AppContainer
import com.srini.drip.BuildConfig
import com.srini.drip.DripApp
import com.srini.drip.data.Settings
import com.srini.drip.engine.EndlessGame
import com.srini.drip.engine.EndlessRoundResult
import com.srini.drip.engine.Pigment
import com.srini.drip.game.glass.DropChange
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Everything the Endless screen draws. The screen never changes it directly; it calls the ViewModel. */
data class EndlessUiState(
    /** Null until the saved game (if any) has loaded. */
    val game: EndlessGame? = null,
    val drops: List<Pigment> = emptyList(),
    val change: DropChange = DropChange(0, null),
    /** Non-null while the round result card is showing. [game] has already moved on. */
    val result: EndlessRoundResult? = null,
    val showGameOver: Boolean = false,
    val best: Int = 0,
    val bestBeforeGame: Int = -1,
    val settings: Settings = Settings(),
) {
    val isMixing: Boolean get() = game != null && result == null && !showGameOver
    val isNewBest: Boolean get() = (game?.score ?: 0) > 0 && (game?.score ?: 0) > bestBeforeGame
}

class EndlessViewModel(private val app: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(EndlessUiState())
    val state: StateFlow<EndlessUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { app.settings.settings.collect { s -> _state.update { it.copy(settings = s) } } }
        viewModelScope.launch {
            val saved = app.progress.loadEndless()
            val game = saved?.first ?: EndlessGame.start(newSeed())
            logTarget(game)
            _state.update { it.copy(game = game, drops = saved?.second.orEmpty()) }
        }
        viewModelScope.launch {
            app.stats.endlessBest.collect { best ->
                _state.update { s -> s.copy(best = best, bestBeforeGame = if (s.bestBeforeGame < 0) best else s.bestBeforeGame) }
            }
        }
        viewModelScope.launch {
            app.resets.collect {
                val game = EndlessGame.start(newSeed())
                _state.update { s ->
                    EndlessUiState(game = game, change = DropChange(s.change.serial + 1, null), best = 0, bestBeforeGame = 0, settings = s.settings)
                }
            }
        }
        // Save the game in progress shortly after every change.
        viewModelScope.launch {
            _state.map { s -> Triple(s.game, if (s.result == null) s.drops else emptyList(), s.showGameOver) }
                .distinctUntilChanged()
                .collectLatest { (game, drops, _) ->
                    if (game == null) return@collectLatest
                    delay(150)
                    if (game.isOver) app.progress.clearEndless() else app.progress.saveEndless(game, drops)
                }
        }
    }

    fun addDrop(p: Pigment) = _state.update { s ->
        val g = s.game
        if (!s.isMixing || g == null || s.drops.size >= com.srini.drip.engine.PaintMixer.MAX_DROPS || p !in g.pigments) s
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
        val game = s.game ?: return
        if (!s.isMixing || s.drops.isEmpty()) return
        val (result, next) = game.submit(s.drops)
        _state.value = s.copy(game = next, result = result)
        logTarget(next)
        viewModelScope.launch { app.stats.recordEndlessRound(next.score, s.drops.size) }
    }

    /** Close the result card: next color, or the game-over card. */
    fun continueAfterResult() = _state.update { s ->
        when {
            s.result == null -> s
            s.game?.isOver == true -> s.copy(result = null, showGameOver = true)
            else -> s.copy(result = null, drops = emptyList(), change = DropChange(s.change.serial + 1, null))
        }
    }

    fun playAgain() = _state.update { s ->
        val game = EndlessGame.start(newSeed())
        logTarget(game)
        s.copy(
            game = game,
            drops = emptyList(),
            change = DropChange(s.change.serial + 1, null),
            result = null,
            showGameOver = false,
            bestBeforeGame = s.best,
        )
    }

    /** Leaving after game over: start fresh next time. */
    fun onLeave() {
        if (_state.value.showGameOver) playAgain()
    }

    private fun newSeed(): Long = System.currentTimeMillis()

    /** Debug builds only: print the hidden recipe so the developer can test perfect matches. */
    private fun logTarget(game: EndlessGame) {
        if (BuildConfig.DEBUG) Log.d("Drip", "Endless round ${game.round} recipe: ${game.target.recipe}")
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { EndlessViewModel((this[APPLICATION_KEY] as DripApp).container) }
        }
    }
}
