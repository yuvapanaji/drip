package com.srini.drip.engine

import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min

/**
 * A color to match, the hidden recipe that makes it exactly (shown after the round), and the paint set the
 * player gets for it. The recipe only ever uses paints from [palette], so every target can be made.
 */
data class Target(val recipe: Recipe, val color: Rgb, val palette: Palette = Palette.CLASSIC) {
    val lab: Lab = ColorScience.rgbToLab(color)

    /** A playful name for the color, like "Juicy Mango". */
    val name: String get() = ColorNames.nameFor(lab)
}

/** Which paints a hidden recipe may use, and how many drops. */
data class TargetRules(
    val paints: List<Pigment>,
    val minDrops: Int = 2,
    val maxDrops: Int = 10,
) {
    init {
        require(paints.size >= 2) { "Need at least two paints" }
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

    fun next(rules: TargetRules, palette: Palette = Palette.CLASSIC): Target {
        val target = generate(rng, rules, previous, palette)
        previous = target.lab
        return target
    }

    companion object {
        /** Consecutive targets must differ by at least this ΔE00. */
        const val MIN_DISTANCE_FROM_PREVIOUS = 15.0
        private const val MAX_ATTEMPTS = 400
        private const val MAX_DARK = 2

        /**
         * "Muddy grey" filter: too little color, or too close to black/white to be a fun target.
         */
        fun isMuddy(lab: Lab): Boolean = lab.chroma < 15.0 || lab.l < 20.0 || lab.l > 96.0

        /** One target from [rng], at least ΔE 15 away from [previous] and never muddy. */
        fun generate(rng: SeededRandom, rules: TargetRules, previous: Lab?, palette: Palette = Palette.CLASSIC): Target {
            var fallback: Target? = null
            var fallbackDistance = -1.0
            repeat(MAX_ATTEMPTS) {
                val recipe = randomRecipe(rng, rules)
                val target = Target(recipe, PaintMixer.mix(recipe), palette)
                if (isMuddy(target.lab)) return@repeat
                val distance = previous?.let { ColorScience.deltaE2000(it, target.lab) } ?: Double.MAX_VALUE
                if (distance >= MIN_DISTANCE_FROM_PREVIOUS) return target
                if (distance > fallbackDistance) {
                    fallback = target
                    fallbackDistance = distance
                }
            }
            // Practically unreachable; keeps generation guaranteed to finish (still made from this set's paints).
            return fallback ?: run {
                val r = Recipe.of(rules.paints[0] to 1, rules.paints[1] to 1)
                Target(r, PaintMixer.mix(r), palette)
            }
        }

        private fun randomRecipe(rng: SeededRandom, rules: TargetRules): Recipe {
            val paints = rules.paints
            val roll = rng.nextDouble()
            val wantedColors = when {
                roll < 0.45 -> 2
                roll < 0.85 -> 3
                else -> 4
            }
            val colorCount = min(wantedColors, min(paints.size, rules.maxDrops))
            val colors = rng.shuffled(paints).take(colorCount)

            val total = rng.nextIntInclusive(max(rules.minDrops, colorCount), rules.maxDrops)
            val counts = IntArray(Pigment.entries.size)
            colors.forEach { counts[it.ordinal] = 1 }
            repeat(total - colorCount) {
                // Black is very strong: never more than 2 drops of a dark paint in a hidden recipe.
                val candidates = colors.filter { !it.isDark || counts[it.ordinal] < MAX_DARK }
                counts[candidates[rng.nextInt(candidates.size)].ordinal]++
            }
            return Recipe(counts).reduced()
        }
    }
}

/** Daily Run targets: identical for everyone on the same local date. */
object DailyTargets {
    /** Colors in a Daily Run (it used to be 8; 5 keeps a run short and sweet). */
    const val COUNT = 5
    private const val LEGACY_COUNT = 8

    /** From this date on, each daily color has its own paint set and difficulty ramps up. */
    val NEW_RULES_FROM: LocalDate = LocalDate.of(2026, 12, 9)

    /** The original rules (classic paints, 2–10 drops), still used for dates before [NEW_RULES_FROM]. */
    val LEGACY_RULES = TargetRules(Pigment.BASIC, minDrops = 2, maxDrops = 10)

    /** Seed = the local date as the number yyyyMMdd, e.g. 20261208. */
    fun seedFor(date: LocalDate): Long =
        date.year * 10_000L + date.monthValue * 100L + date.dayOfMonth

    fun forDate(date: LocalDate): List<Target> {
        if (date.isBefore(NEW_RULES_FROM)) {
            val gen = TargetGenerator(seedFor(date))
            return List(LEGACY_COUNT) { gen.next(LEGACY_RULES) }
        }
        val palettes = palettesFor(date)
        val rng = SeededRandom(seedFor(date))
        var previous: Lab? = null
        return palettes.mapIndexed { i, palette ->
            TargetGenerator.generate(rng, rulesFor(i, palette), previous, palette).also { previous = it.lab }
        }
    }

    /** Easy first color (up to 4 drops), a little richer each time: 4, 5, 6, 7, 8 drops at most. */
    fun rulesFor(index: Int, palette: Palette): TargetRules =
        TargetRules(palette.paints, minDrops = 2, maxDrops = min(10, 4 + index))

    /** Classic first (a warm-up), then four different sets, shuffled by the date. */
    fun palettesFor(date: LocalDate): List<Palette> {
        val rng = SeededRandom(seedFor(date) * 31 + 17)
        val others = rng.shuffled(Palette.DAILY - Palette.CLASSIC)
        return (listOf(Palette.CLASSIC) + others).take(COUNT)
    }
}

/** Endless: new paint sets join as you go; sets with black arrive from round 15. */
object EndlessTargets {
    const val BLACK_UNLOCK_ROUND = 15

    fun maxDropsFor(round: Int): Int = min(10, 4 + (round - 1) / 2)

    /** [round] is 1-based. */
    fun rulesFor(round: Int, palette: Palette): TargetRules =
        TargetRules(palette.paints, minDrops = 2, maxDrops = maxDropsFor(round))

    /** A brand-new set is always used on its first round; otherwise a random unlocked one. */
    fun paletteFor(round: Int, rng: SeededRandom): Palette {
        Palette.newAt(round)?.let { return it }
        if (round <= 2) return Palette.CLASSIC
        val unlocked = Palette.unlockedAt(round)
        return unlocked[rng.nextInt(unlocked.size)]
    }

    /**
     * The [index]-th target (0-based) served in a game started with [seed]. Each target has its own
     * RNG stream, so a saved game can be resumed from just (seed, index, round, previous target).
     */
    fun target(seed: Long, index: Int, round: Int, previous: Lab?): Target {
        val rng = SeededRandom(seed * 1_000_003L + index * 7_919L)
        val palette = paletteFor(round, rng)
        return TargetGenerator.generate(rng, rulesFor(round, palette), previous, palette)
    }
}

/** Zen: any paint set, gentle recipes. */
object ZenTargets {
    fun target(seed: Long, index: Int, previous: Lab?): Target {
        val rng = SeededRandom(seed * 7_368_787L + index * 104_729L)
        val palette = Palette.entries[rng.nextInt(Palette.entries.size)]
        return TargetGenerator.generate(rng, TargetRules(palette.paints, 2, 6), previous, palette)
    }
}

/** Rush: small, quick recipes from the bright sets. */
object RushTargets {
    fun target(seed: Long, index: Int, previous: Lab?): Target {
        val rng = SeededRandom(seed * 15_485_863L + index * 3_571L)
        val palette = if (index == 0) Palette.CLASSIC else Palette.DAILY[rng.nextInt(Palette.DAILY.size)]
        return TargetGenerator.generate(rng, TargetRules(palette.paints, 2, min(5, 3 + index / 4)), previous, palette)
    }
}
