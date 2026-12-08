package com.srini.drip.engine

import kotlin.math.abs

/** Assist-mode hints: a gentle nudge toward the target. */
sealed interface Hint {
    data class StartWith(val pigment: Pigment) : Hint
    data class MoreOf(val pigment: Pigment) : Hint
    data class TooMuch(val pigment: Pigment) : Hint
    data object TooLight : Hint
    data object TooDark : Hint
    data object SoClose : Hint
}

object Hints {
    private const val USEFUL = 0.8 // ΔE improvement worth suggesting

    fun hint(drops: List<Pigment>, target: Target, available: List<Pigment>): Hint {
        val recipe = Recipe.of(drops)
        if (recipe.isEmpty) {
            val first = available.filter { it != Pigment.WHITE && it != Pigment.BLACK }
                .minBy { ColorScience.deltaE2000(PaintMixer.mix(Recipe().plus(it)), target.color) }
            return Hint.StartWith(first)
        }

        val mix = PaintMixer.mix(recipe)
        val now = ColorScience.deltaE2000(mix, target.color)
        if (ColorScience.matchPercent(now) >= 97.0) return Hint.SoClose

        val add = if (recipe.totalDrops < PaintMixer.MAX_DROPS) {
            available.map { p -> p to ColorScience.deltaE2000(PaintMixer.mix(recipe.plus(p)), target.color) }
                .minBy { it.second }
        } else null
        val remove = recipe.colors.filter { recipe.totalDrops > 1 }
            .map { p -> p to ColorScience.deltaE2000(PaintMixer.mix(recipe.plus(p, -1)), target.color) }
            .minByOrNull { it.second }

        val addGain = add?.let { now - it.second } ?: 0.0
        val removeGain = remove?.let { now - it.second } ?: 0.0
        val dL = target.lab.l - ColorScience.rgbToLab(mix).l

        return when {
            add != null && addGain >= USEFUL && addGain >= removeGain -> when {
                add.first == Pigment.WHITE && dL > 8 -> Hint.TooDark
                add.first == Pigment.BLACK && dL < -8 -> Hint.TooLight
                else -> Hint.MoreOf(add.first)
            }
            remove != null && removeGain >= USEFUL -> when {
                remove.first == Pigment.WHITE && dL < -8 -> Hint.TooLight
                else -> Hint.TooMuch(remove.first)
            }
            abs(dL) > 8 -> if (dL > 0) Hint.TooDark else Hint.TooLight
            else -> Hint.SoClose
        }
    }
}
