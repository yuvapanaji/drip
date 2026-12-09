package com.srini.drip.engine

import kotlin.math.roundToInt

/** Result of one color in Rush. */
data class RushResult(
    val target: Target,
    val match: Double,
    val passed: Boolean,
    val points: Int,
    /** Extra time earned, in milliseconds. */
    val bonusMillis: Long,
    val streak: Int,
)

/**
 * Rush: 60 seconds on the clock. Match as many colors as you can. Every submit serves the next color
 * straight away (no result card), so it stays fast. 80%+ counts; great matches add time.
 * The clock itself lives in the ViewModel; this class only keeps score.
 */
data class RushGame(
    val seed: Long,
    val index: Int,
    val target: Target,
    val score: Int,
    val cleared: Int,
    val streak: Int,
) {
    val pigments: List<Pigment> get() = target.palette.paints

    fun submit(drops: List<Pigment>): Pair<RushResult, RushGame> {
        require(drops.isNotEmpty() && drops.size <= PaintMixer.MAX_DROPS)
        val match = ColorScience.matchPercent(PaintMixer.mix(drops), target.color)
        val passed = match >= PASS
        val great = match >= Scoring.GREAT_MATCH
        val newStreak = if (passed) streak + 1 else 0
        val points = if (passed) match.roundToInt() + 5 * (newStreak - 1).coerceAtMost(10) else 0
        val bonus = when {
            great -> GREAT_BONUS_MS
            passed -> PASS_BONUS_MS
            else -> 0L
        }
        val result = RushResult(target, match, passed, points, bonus, newStreak)
        return result to copy(
            index = index + 1,
            target = RushTargets.target(seed, index + 1, target.lab),
            score = score + points,
            cleared = cleared + if (passed) 1 else 0,
            streak = newStreak,
        )
    }

    companion object {
        const val DURATION_MS = 60_000L
        const val PASS = 80.0
        const val GREAT_BONUS_MS = 3_000L
        const val PASS_BONUS_MS = 1_000L

        fun start(seed: Long) = RushGame(seed, 0, RushTargets.target(seed, 0, null), 0, 0, 0)
    }
}

/** One Recipe Quiz question: which of these recipes makes the color on screen? */
data class QuizQuestion(val target: Target, val options: List<Recipe>, val correct: Int)

/**
 * Recipe Quiz: no mixing, just reading color. A target fills the screen; pick the recipe that made it from
 * three. Wrong options are close cousins of the real recipe (one paint more, one less, or swapped), so it
 * teaches how each paint pulls the color.
 */
object RecipeQuiz {
    const val QUESTIONS = 6

    fun question(seed: Long, index: Int, previous: Lab?): QuizQuestion {
        val rng = SeededRandom(seed * 49_979_687L + index * 1_299_709L)
        val palette = Palette.DAILY[rng.nextInt(Palette.DAILY.size)]
        val target = TargetGenerator.generate(rng, TargetRules(palette.paints, 2, 5), previous, palette)
        val decoys = decoysFor(target, palette, rng)
        val options = rng.shuffled(decoys + target.recipe)
        return QuizQuestion(target, options, options.indexOf(target.recipe))
    }

    private fun decoysFor(target: Target, palette: Palette, rng: SeededRandom): List<Recipe> {
        val real = target.recipe
        val picked = mutableListOf<Recipe>()
        fun distinctEnough(r: Recipe): Boolean {
            if (r.isEmpty || r.totalDrops > PaintMixer.MAX_DROPS || r.totalDrops < 2) return false
            val reduced = r.reduced()
            if (reduced == real || picked.any { it.reduced() == reduced }) return false
            val c = ColorScience.rgbToLab(PaintMixer.mix(r))
            if (ColorScience.deltaE2000(c, target.lab) < 8.0) return false
            return picked.none { ColorScience.deltaE2000(ColorScience.rgbToLab(PaintMixer.mix(it)), c) < 6.0 }
        }
        repeat(200) {
            if (picked.size >= 2) return picked
            val used = real.colors
            val candidate = when (rng.nextInt(3)) {
                0 -> real.plus(palette.paints[rng.nextInt(palette.paints.size)], 1 + rng.nextInt(2))
                1 -> used[rng.nextInt(used.size)].let { p -> if (real.count(p) > 1) real.plus(p, -1) else real }
                else -> {
                    val from = used[rng.nextInt(used.size)]
                    val to = palette.paints[rng.nextInt(palette.paints.size)]
                    real.plus(from, -1).plus(to, 1)
                }
            }
            if (distinctEnough(candidate)) picked += candidate
        }
        // Fallback: any two different small recipes from the same paints.
        while (picked.size < 2) {
            val p1 = palette.paints[rng.nextInt(palette.paints.size)]
            val p2 = palette.paints[rng.nextInt(palette.paints.size)]
            val r = Recipe.of(p1 to 1 + rng.nextInt(3), p2 to 1 + rng.nextInt(3))
            if (r.reduced() != real && picked.none { it.reduced() == r.reduced() }) picked += r
        }
        return picked
    }
}
