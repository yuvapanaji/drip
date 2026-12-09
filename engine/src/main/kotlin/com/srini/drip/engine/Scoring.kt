package com.srini.drip.engine

import kotlin.math.min
import kotlin.math.roundToInt

/** Score and progression numbers for all modes. */
object Scoring {
    const val EFFICIENCY_BONUS = 10.0

    /** Best possible Daily score: each color is worth 100 + the 10-point thrifty bonus (5 colors → 550). */
    fun maxDailyScore(colors: Int): Int = colors * 110
    val MAX_DAILY_SCORE: Int get() = maxDailyScore(DailyTargets.COUNT)

    /** A "great" match: the glass vanishes, combos grow. */
    const val GREAT_MATCH = 95.0

    /** Daily: match % plus a 10-point bonus when the player used no more drops than the hidden recipe. */
    fun dailyTargetScore(matchPercent: Double, dropsUsed: Int, recipeDrops: Int): Double =
        matchPercent + if (earnsThriftyBonus(matchPercent, dropsUsed, recipeDrops)) EFFICIENCY_BONUS else 0.0

    /** The thrifty bonus needs a decent mix too: no prize for a few random drops. */
    const val THRIFTY_MIN_MATCH = 50.0

    fun earnsThriftyBonus(matchPercent: Double, dropsUsed: Int, recipeDrops: Int): Boolean =
        dropsUsed in 1..recipeDrops && matchPercent >= THRIFTY_MIN_MATCH

    const val ENDLESS_LIVES = 3
    const val ENDLESS_START_REQUIRED = 80.0
    const val ENDLESS_MAX_REQUIRED = 96.0

    /** Required match % to pass endless [round] (1-based): 80, 81, 82 … capped at 96. */
    fun endlessRequiredMatch(round: Int): Double =
        min(ENDLESS_MAX_REQUIRED, ENDLESS_START_REQUIRED + (round - 1))

    /** Endless points for a passed round: the match % rounded (e.g. 92.4% -> 92). */
    fun endlessPoints(matchPercent: Double): Int = matchPercent.roundToInt()

    /** Endless combo bonus: great matches in a row. x2 → +10, x3 → +20 … capped at +50. */
    fun comboBonus(combo: Int): Int = if (combo >= 2) min(50, 10 * (combo - 1)) else 0

    /** Every 3rd great match in a row gives back a lost life. */
    const val COMBO_LIFE_EVERY = 3

    /** Share rating mark after each color: ✨ vanished (95%+), 💧 close (85%+), nothing otherwise. */
    fun shareMark(matchPercent: Double): String = when {
        matchPercent >= 95.0 -> "✨"
        matchPercent >= 85.0 -> "💧"
        else -> ""
    }
}
