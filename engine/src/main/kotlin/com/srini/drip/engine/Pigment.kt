package com.srini.drip.engine

/**
 * Every paint a player can pour. Each paint is defined by how much red, yellow, blue, white and black it
 * contains (fractions adding up to 1), so all paints mix with the same real-paint model:
 * Tangerine behaves exactly like half red + half yellow, Bubblegum like half red + half white, and so on.
 *
 * Order matters: the first five keep their positions (saved games and recipes depend on it).
 */
enum class Pigment(
    val code: Char,
    val displayName: String,
    val r: Double,
    val y: Double,
    val b: Double,
    val w: Double,
    val k: Double,
) {
    RED('R', "Red", 1.0, 0.0, 0.0, 0.0, 0.0),
    YELLOW('Y', "Yellow", 0.0, 1.0, 0.0, 0.0, 0.0),
    BLUE('B', "Blue", 0.0, 0.0, 1.0, 0.0, 0.0),
    WHITE('W', "White", 0.0, 0.0, 0.0, 1.0, 0.0),
    BLACK('K', "Black", 0.0, 0.0, 0.0, 0.0, 1.0),
    TANGERINE('O', "Tangerine", 0.5, 0.5, 0.0, 0.0, 0.0),
    LEAF('G', "Leaf", 0.0, 0.5, 0.5, 0.0, 0.0),
    PLUM('P', "Plum", 0.5, 0.0, 0.5, 0.0, 0.0),
    BUBBLEGUM('N', "Bubblegum", 0.5, 0.0, 0.0, 0.5, 0.0),
    SKY('S', "Sky", 0.0, 0.0, 0.5, 0.5, 0.0),
    BUTTER('U', "Butter", 0.0, 0.6, 0.0, 0.4, 0.0),
    TEAL('T', "Teal", 0.0, 0.25, 0.75, 0.0, 0.0),
    LIME('L', "Lime", 0.0, 0.75, 0.25, 0.0, 0.0),
    BERRY('M', "Berry", 0.7, 0.0, 0.3, 0.0, 0.0),
    COCOA('C', "Cocoa", 0.4, 0.4, 0.2, 0.0, 0.0),
    ASH('A', "Ash", 0.0, 0.0, 0.0, 0.6, 0.4);

    /** No color of its own (white, black, grey). */
    val isNeutral: Boolean get() = r + y + b == 0.0

    /** Contains black: kept to at most 2 drops in hidden recipes because black is so strong. */
    val isDark: Boolean get() = k > 0.0

    companion object {
        /** The original four paints. */
        val BASIC: List<Pigment> = listOf(RED, YELLOW, BLUE, WHITE)
        val ALL: List<Pigment> = entries.toList()

        fun fromCode(c: Char): Pigment =
            entries.firstOrNull { it.code == c } ?: throw IllegalArgumentException("Unknown pigment '$c'")
    }
}

/**
 * A set of exactly four paints. Each target comes with its own set, so rounds feel different:
 * one color is made from the classic primaries, the next from Sunset or Ocean paints.
 */
enum class Palette(
    val displayName: String,
    val paints: List<Pigment>,
    /** Endless round where this set first appears. */
    val endlessUnlockRound: Int,
    /** Can appear in the Daily Run (sets with black stay Endless-only, as a late-game twist). */
    val inDaily: Boolean,
) {
    CLASSIC("Classic", listOf(Pigment.RED, Pigment.YELLOW, Pigment.BLUE, Pigment.WHITE), 1, true),
    SUNSET("Sunset", listOf(Pigment.TANGERINE, Pigment.BUBBLEGUM, Pigment.PLUM, Pigment.BUTTER), 3, true),
    OCEAN("Ocean", listOf(Pigment.TEAL, Pigment.SKY, Pigment.LIME, Pigment.WHITE), 5, true),
    GARDEN("Garden", listOf(Pigment.LEAF, Pigment.BUTTER, Pigment.BERRY, Pigment.SKY), 7, true),
    CANDY("Candy", listOf(Pigment.BERRY, Pigment.LIME, Pigment.SKY, Pigment.BUBBLEGUM), 9, true),
    DESERT("Desert", listOf(Pigment.COCOA, Pigment.TANGERINE, Pigment.SKY, Pigment.WHITE), 11, true),
    MIDNIGHT("Midnight", listOf(Pigment.BERRY, Pigment.TEAL, Pigment.YELLOW, Pigment.BLACK), 15, false),
    STORM("Storm", listOf(Pigment.BLUE, Pigment.ASH, Pigment.LIME, Pigment.BUBBLEGUM), 18, false);

    companion object {
        val DAILY: List<Palette> = entries.filter { it.inDaily }

        fun unlockedAt(round: Int): List<Palette> = entries.filter { it.endlessUnlockRound <= round }

        /** The set that is brand new at this Endless round (introduced with a banner), if any. */
        fun newAt(round: Int): Palette? = entries.firstOrNull { it.endlessUnlockRound == round && round > 1 }

        fun fromName(name: String): Palette? = entries.firstOrNull { it.name == name }
    }
}
