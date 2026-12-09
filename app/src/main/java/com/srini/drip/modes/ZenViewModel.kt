package com.srini.drip.modes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.srini.drip.AppContainer
import com.srini.drip.DripApp
import com.srini.drip.data.Settings
import com.srini.drip.engine.ColorScience
import com.srini.drip.engine.PaintMixer
import com.srini.drip.engine.Pigment
import com.srini.drip.engine.Rgb
import com.srini.drip.engine.Target
import com.srini.drip.engine.ZenTargets
import com.srini.drip.game.glass.DropChange
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ZenResult(val key: Int, val target: Target, val mix: Rgb, val match: Double, val dropsUsed: Int)

data class ZenUiState(
    val seed: Long,
    val index: Int,
    val target: Target,
    val drops: List<Pigment> = emptyList(),
    val change: DropChange = DropChange(0, null),
    val result: ZenResult? = null,
    val mixedThisSession: Int = 0,
    val settings: Settings = Settings(),
) {
    val isMixing: Boolean get() = result == null
}

/** Zen: endless relaxed mixing. No score, no lives, hints always on, skip any color you don't like. */
class ZenViewModel(private val app: AppContainer) : ViewModel() {

    private val seed = System.currentTimeMillis()
    private val _state = MutableStateFlow(ZenUiState(seed, 0, ZenTargets.target(seed, 0, null)))
    val state: StateFlow<ZenUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { app.settings.settings.collect { s -> _state.update { it.copy(settings = s) } } }
    }

    fun addDrop(p: Pigment) = _state.update { s ->
        if (!s.isMixing || s.drops.size >= PaintMixer.MAX_DROPS || p !in s.target.palette.paints) s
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
        if (!s.isMixing || s.drops.isEmpty()) return
        val mix = PaintMixer.mix(s.drops)
        val match = ColorScience.matchPercent(mix, s.target.color)
        _state.value = s.copy(result = ZenResult(s.index + 1, s.target, mix, match, s.drops.size), mixedThisSession = s.mixedThisSession + 1)
        viewModelScope.launch { app.stats.recordZen(s.drops.size) }
    }

    /** Next color (after a result, or to skip the current one). */
    fun next() = _state.update { s ->
        val i = s.index + 1
        s.copy(
            index = i,
            target = ZenTargets.target(s.seed, i, s.target.lab),
            drops = emptyList(),
            change = DropChange(s.change.serial + 1, null),
            result = null,
        )
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { ZenViewModel((this[APPLICATION_KEY] as DripApp).container) }
        }
    }
}
