package com.srini.drip.engine

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/** One finished target in a Daily Run. */
data class DailyTargetResult(
    val index: Int,
    val target: Target,
    val mix: Rgb,
    val dropsUsed: Int,
    val match: Double,
    val assisted: Boolean,
) {
    val recipeDrops: Int get() = target.recipe.totalDrops
    val bonus: Boolean get() = dropsUsed in 1..recipeDrops
    val score: Double get() = Scoring.dailyTargetScore(match, dropsUsed, recipeDrops)
}

/**
 * One attempt at the Daily Run: 8 fixed targets for [date]. Immutable; [submit] returns the next state.
 * Score per target = match % + 10 if the player used no more drops than the hidden recipe. Max 880.
 */
data class DailyRun(
    val date: LocalDate,
    val attempt: Int,
    val targets: List<Target>,
    val results: List<DailyTargetResult> = emptyList(),
) {
    val index: Int get() = results.size
    val isComplete: Boolean get() = results.size >= targets.size
    val currentTarget: Target get() = targets[index.coerceAtMost(targets.lastIndex)]
    val totalScore: Double get() = results.sumOf { it.score }
    val displayScore: Int get() = totalScore.roundToInt()
    val assisted: Boolean get() = results.any { it.assisted }

    /** The single best-matching mix of this run (used as the day's calendar swatch). */
    val bestMix: Rgb? get() = results.maxByOrNull { it.match }?.mix

    fun submit(drops: List<Pigment>, assisted: Boolean): Pair<DailyTargetResult, DailyRun> {
        require(!isComplete) { "Run already complete" }
        require(drops.isNotEmpty() && drops.size <= PaintMixer.MAX_DROPS)
        require(drops.none { it == Pigment.BLACK }) { "Daily has no black" }
        val target = currentTarget
        val mix = PaintMixer.mix(drops)
        val result = DailyTargetResult(
            index = index,
            target = target,
            mix = mix,
            dropsUsed = drops.size,
            match = ColorScience.matchPercent(mix, target.color),
            assisted = assisted,
        )
        return result to copy(results = results + result)
    }

    companion object {
        fun start(date: LocalDate, attempt: Int): DailyRun =
            DailyRun(date = date, attempt = attempt, targets = DailyTargets.forDate(date))
    }
}

/** Text for the Android share sheet, e.g. "Drip 08 Dec 2026 · 842 · 🟩🟩🟨🟩🟧🟩🟩🟩". */
object ShareText {
    private val DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)

    fun daily(date: LocalDate, score: Int, matches: List<Double>, assisted: Boolean): String {
        val squares = matches.joinToString("") { Scoring.shareSquare(it) }
        val tail = if (assisted) " · assist mode" else ""
        return "Drip ${date.format(DATE)} · $score · $squares$tail"
    }
}
