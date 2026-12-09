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
    val bonus: Boolean get() = Scoring.earnsThriftyBonus(match, dropsUsed, recipeDrops)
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
    val maxScore: Int get() = Scoring.maxDailyScore(targets.size)
    val assisted: Boolean get() = results.any { it.assisted }

    /** The single best-matching mix of this run (used as the day's calendar swatch). */
    val bestMix: Rgb? get() = results.maxByOrNull { it.match }?.mix

    fun submit(drops: List<Pigment>, assisted: Boolean): Pair<DailyTargetResult, DailyRun> {
        require(!isComplete) { "Run already complete" }
        require(drops.isNotEmpty() && drops.size <= PaintMixer.MAX_DROPS)
        val target = currentTarget
        require(drops.all { it in target.palette.paints }) { "Paint not in this color's set" }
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

/**
 * Text for the Android share sheet. Each of the day's colors appears as a colored circle, followed by
 * ✨ if the glass vanished (95%+) or 💧 if it was close (85%+). No grading squares:
 *
 *   Drip · 09 Dec 2026
 *   🟠✨ 🩷💧 🔵 🟢✨ 🟣✨
 *   512/550 · 4-day streak
 */
object ShareText {
    private val DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)

    fun daily(
        date: LocalDate,
        score: Int,
        maxScore: Int,
        targets: List<Target>,
        matches: List<Double>,
        assisted: Boolean,
        streak: Int = 0,
    ): String {
        val colors = matches.mapIndexed { i, m ->
            val dot = targets.getOrNull(i)?.let { ColorNames.emoji(it.lab) } ?: "⚪"
            dot + Scoring.shareMark(m)
        }.joinToString(" ")
        val tail = buildList {
            if (streak >= 2) add("$streak-day streak")
            if (assisted) add("assist mode")
        }.joinToString("") { " · $it" }
        return "Drip · ${date.format(DATE)}\n$colors\n$score/$maxScore$tail"
    }
}
