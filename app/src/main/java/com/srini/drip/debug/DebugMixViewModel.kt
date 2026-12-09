package com.srini.drip.debug

import androidx.lifecycle.ViewModel
import com.srini.drip.engine.ColorScience
import com.srini.drip.engine.DailyTargets
import com.srini.drip.engine.EndlessTargets
import com.srini.drip.engine.Lab
import com.srini.drip.engine.PaintMixer
import com.srini.drip.engine.Pigment
import com.srini.drip.engine.Rgb
import com.srini.drip.engine.Target
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate

/** Everything the debug screen shows. Computed from drops + target; never edited by the UI. */
data class DebugUiState(
    val drops: List<Pigment>,
    val target: Target,
    val targetLabel: String,
    val showRecipe: Boolean,
) {
    val mix: Rgb = PaintMixer.mix(drops)
    val mixLab: Lab = ColorScience.rgbToLab(mix)
    val deltaE: Double = ColorScience.deltaE2000(mix, target.color)
    val match: Double = ColorScience.matchPercent(deltaE)
    val isFull: Boolean get() = drops.size >= PaintMixer.MAX_DROPS
    val isEmpty: Boolean get() = drops.isEmpty()
}

/** Developer screen: tap drops, see the mix and the match against daily or endless targets. */
class DebugMixViewModel : ViewModel() {

    private val today: LocalDate = LocalDate.now()
    private val daily: List<Target> = DailyTargets.forDate(today)
    private var dailyIndex = 0

    private val endlessSeed = System.currentTimeMillis()
    private var previousEndless: Lab? = null
    private var endlessRound = 0

    private val _state = MutableStateFlow(
        DebugUiState(emptyList(), daily[0], dailyLabel(), showRecipe = false),
    )
    val state: StateFlow<DebugUiState> = _state.asStateFlow()

    fun addDrop(p: Pigment) = _state.update { if (it.isFull) it else it.copy(drops = it.drops + p) }

    fun undo() = _state.update { if (it.isEmpty) it else it.copy(drops = it.drops.dropLast(1)) }

    fun empty() = _state.update { it.copy(drops = emptyList()) }

    fun toggleRecipe() = _state.update { it.copy(showRecipe = !it.showRecipe) }

    fun nextDaily() {
        dailyIndex = (dailyIndex + 1) % daily.size
        _state.update { it.copy(drops = emptyList(), target = daily[dailyIndex], targetLabel = dailyLabel(), showRecipe = false) }
    }

    fun nextEndless() {
        endlessRound++
        val target = EndlessTargets.target(endlessSeed, endlessRound - 1, endlessRound, previousEndless)
        previousEndless = target.lab
        _state.update {
            it.copy(drops = emptyList(), target = target, targetLabel = "Endless · round $endlessRound · ${target.palette.displayName}", showRecipe = false)
        }
    }

    private fun dailyLabel() = "Daily $today · ${dailyIndex + 1}/${daily.size}"
}
