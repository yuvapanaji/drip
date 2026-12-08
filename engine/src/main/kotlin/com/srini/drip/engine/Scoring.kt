package com.srini.drip.engine

import kotlin.math.min
import kotlin.math.roundToInt

/** Score and progression numbers for both modes. */
object Scoring {
    const val EFFICIENCY_BONUS = 10.0
    const val MAX_DAILY_SCORE = 880 // 8 targets × (100 + 10)

    /** Daily: match % plus a 10-point bonus when the player used no more drops than the hidden recipe. */
    fun dailyTargetScore(matchPercent: Double, dropsUsed: Int, recipeDrops: Int): Double =
        matchPercent + if (dropsUsed in 1..recipeDrops) EFFICIENCY_BONUS else 0.0

    const val ENDLESS_LIVES = 3
    const val ENDLESS_START_REQUIRED = 80.0
    const val ENDLESS_MAX_REQUIRED = 96.0

    /** Required match % to pass endless [round] (1-based): 80, 81, 82 … capped at 96. */
    fun endlessRequiredMatch(round: Int): Double =
        min(ENDLESS_MAX_REQUIRED, ENDLESS_START_REQUIRED + (round - 1))

    /** Endless points for a passed round: the match % rounded (e.g. 92.4% -> 92). */
    fun endlessPoints(matchPercent: Double): Int = matchPercent.roundToInt()

    /** One share square per target. */
    fun shareSquare(matchPercent: Double): String = when {
        matchPercent >= 95.0 -> "🟩" // 🟩
        matchPercent >= 85.0 -> "🟨" // 🟨
        matchPercent >= 70.0 -> "🟧" // 🟧
        else -> "🟥" // 🟥
    }
}
