package com.srini.drip.modes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.srini.drip.AppContainer
import com.srini.drip.DripApp
import com.srini.drip.data.Settings
import com.srini.drip.engine.QuizQuestion
import com.srini.drip.engine.RecipeQuiz
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuizUiState(
    val seed: Long,
    val index: Int,
    val question: QuizQuestion,
    val picked: Int? = null,
    val score: Int = 0,
    val streak: Int = 0,
    val finished: Boolean = false,
    val best: Int = 0,
    val isNewBest: Boolean = false,
    val settings: Settings = Settings(),
) {
    val answered: Boolean get() = picked != null
    val correct: Boolean get() = picked == question.correct
}

/** Recipe Quiz: 6 quick questions, "which recipe made this color?" */
class QuizViewModel(private val app: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(newGame(System.currentTimeMillis(), best = 0))
    val state: StateFlow<QuizUiState> = _state.asStateFlow()
    private var advance: Job? = null

    init {
        viewModelScope.launch { app.settings.settings.collect { s -> _state.update { it.copy(settings = s) } } }
        viewModelScope.launch { app.stats.quizBest.collect { b -> _state.update { it.copy(best = b) } } }
    }

    private fun newGame(seed: Long, best: Int) = QuizUiState(seed, 0, RecipeQuiz.question(seed, 0, null), best = best)

    fun pick(option: Int) {
        val s = _state.value
        if (s.answered || s.finished) return
        val right = option == s.question.correct
        _state.value = s.copy(
            picked = option,
            score = s.score + if (right) 1 else 0,
            streak = if (right) s.streak + 1 else 0,
        )
        advance?.cancel()
        advance = viewModelScope.launch {
            delay(if (right) 1400 else 2400) // a little longer on a miss, to study the answer
            next()
        }
    }

    fun next() {
        advance?.cancel()
        val s = _state.value
        if (!s.answered) return
        if (s.index + 1 >= RecipeQuiz.QUESTIONS) {
            _state.update { it.copy(finished = true) }
            viewModelScope.launch {
                val newBest = app.stats.recordQuiz(s.score)
                _state.update { it.copy(isNewBest = newBest && s.score > 0) }
            }
            return
        }
        val i = s.index + 1
        _state.update {
            it.copy(index = i, question = RecipeQuiz.question(it.seed, i, it.question.target.lab), picked = null)
        }
    }

    fun playAgain() {
        advance?.cancel()
        _state.update { newGame(System.currentTimeMillis(), it.best).copy(settings = it.settings) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { QuizViewModel((this[APPLICATION_KEY] as DripApp).container) }
        }
    }
}
