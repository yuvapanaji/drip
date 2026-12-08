package com.srini.drip.engine

import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min

/** A color to match, plus the hidden recipe that makes it exactly (shown after the round). */
data class Target(val recipe: Recipe, val color: Rgb) {
    val lab: Lab = ColorScience.rgbToLab(color)
}

/** What kinds of recipe a target may use. */
data class TargetRules(
    val allowBlack: Boolean,
    val minDrops: Int = 2,
    val maxDrops: Int = 10,
) {
    init {
        require(minDrops >= 2 && maxDrops <= PaintMixer.MAX_DROPS && minDrops <= maxDrops)
    }
}

/**
 * Makes an endless stream of targets from a seed. Every target is built by mixing a random
 * hidden recipe, so it is always possible to make. Same seed -> same sequence.
 */
class TargetGenerator(seed: Long) {

    private val rng = SeededRandom(seed)
    private var previous: Lab? = null

    fun next(rules: TargetRules): Target {
        val target = generate(rng, rules, previous)
        previous = target.lab
        return target
    }

    companion object {
        /** Consecutive targets must differ by at least this ΔE00. */
        const val MIN_DISTANCE_FROM_PREVIOUS = 15.0
        private const val MAX_ATTEMPTS = 400
        private const val MAX_BLACK = 2

        /**
         * "Muddy grey" filter: too little color, or too close to black/white to be a fun target.
         */
        fun isMuddy(lab: Lab): Boolean = lab.chroma < 15.0 || lab.l < 20.0 || lab.l > 96.0

        /** One target from [rng], at least ΔE 15 away from [previous] and never muddy. */
        fun generate(rng: SeededRandom, rules: TargetRules, previous: Lab?): Target {
            var fallback: Target? = null
            var fallbackDistance = -1.0
            repeat(MAX_ATTEMPTS) {
                val recipe = randomRecipe(rng, rules)
                val target = Target(recipe, PaintMixer.mix(recipe))
                if (isMuddy(target.lab)) return@repeat
                val distance = previous?.let { ColorScience.deltaE2000(it, target.lab) } ?: Double.MAX_VALUE
                if (distance >= MIN_DISTANCE_FROM_PREVIOUS) return target
                if (distance > fallbackDistance) {
                    fallback = target
                    fallbackDistance = distance
                }
            }
            // Practically unreachable; keeps generation guaranteed to finish.
            return fallback ?: Target(Recipe(red = 1, yellow = 1), PaintMixer.mix(Recipe(red = 1, yellow = 1)))
        }

        private fun randomRecipe(rng: SeededRandom, rules: TargetRules): Recipe {
            val palette = if (rules.allowBlack) Pigment.ALL else Pigment.BASIC
            val roll = rng.nextDouble()
            val wantedColors = when {
                roll < 0.45 -> 2
                roll < 0.85 -> 3
                else -> 4
            }
            val colorCount = min(wantedColors, min(palette.size, rules.maxDrops))
            val colors = rng.shuffled(palette).take(colorCount)

            val total = rng.nextIntInclusive(max(rules.minDrops, colorCount), rules.maxDrops)
            val counts = IntArray(Pigment.entries.size)
            colors.forEach { counts[it.ordinal] = 1 }
            repeat(total - colorCount) {
                // Black is very strong: never more than 2 black drops in a hidden recipe.
                val candidates = colors.filter { it != Pigment.BLACK || counts[it.ordinal] < MAX_BLACK }
                counts[candidates[rng.nextInt(candidates.size)].ordinal]++
            }
            return Recipe(
                red = counts[Pigment.RED.ordinal],
                yellow = counts[Pigment.YELLOW.ordinal],
                blue = counts[Pigment.BLUE.ordinal],
                white = counts[Pigment.WHITE.ordinal],
                black = counts[Pigment.BLACK.ordinal],
            ).reduced()
        }
    }
}

/** Daily Run targets: identical for everyone on the same local date. */
object DailyTargets {
    const val COUNT = 8
    val RULES = TargetRules(allowBlack = false, minDrops = 2, maxDrops = 10)

    /** Seed = the local date as the number yyyyMMdd, e.g. 20261208. */
    fun seedFor(date: LocalDate): Long =
        date.year * 10_000L + date.monthValue * 100L + date.dayOfMonth

    fun forDate(date: LocalDate): List<Target> {
        val gen = TargetGenerator(seedFor(date))
        return List(COUNT) { gen.next(RULES) }
    }
}

/** Endless mode: targets get a little richer as rounds go on; black joins at round 15. */
object EndlessTargets {
    const val BLACK_UNLOCK_ROUND = 15

    /** [round] is 1-based. */
    fun rulesFor(round: Int): TargetRules = TargetRules(
        allowBlack = round >= BLACK_UNLOCK_ROUND,
        minDrops = 2,
        maxDrops = min(10, 4 + (round - 1) / 2),
    )

    /**
     * The [index]-th target (0-based) served in a game started with [seed]. Each target has its own
     * RNG stream, so a saved game can be resumed from just (seed, index, round, previous target).
     */
    fun target(seed: Long, index: Int, round: Int, previous: Lab?): Target {
        val rng = SeededRandom(seed * 1_000_003L + index * 7_919L)
        return TargetGenerator.generate(rng, rulesFor(round), previous)
    }
}
