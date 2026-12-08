package com.srini.drip.engine

/** How many drops of each pigment are in a glass. Immutable. */
data class Recipe(
    val red: Int = 0,
    val yellow: Int = 0,
    val blue: Int = 0,
    val white: Int = 0,
    val black: Int = 0,
) {
    init {
        require(red >= 0 && yellow >= 0 && blue >= 0 && white >= 0 && black >= 0) { "Negative drop count" }
    }

    fun count(p: Pigment): Int = when (p) {
        Pigment.RED -> red
        Pigment.YELLOW -> yellow
        Pigment.BLUE -> blue
        Pigment.WHITE -> white
        Pigment.BLACK -> black
    }

    val totalDrops: Int get() = red + yellow + blue + white + black

    /** Pigments present, in display order. */
    val colors: List<Pigment> get() = Pigment.ALL.filter { count(it) > 0 }

    val colorCount: Int get() = colors.size

    val isEmpty: Boolean get() = totalDrops == 0

    fun plus(p: Pigment, n: Int = 1): Recipe = when (p) {
        Pigment.RED -> copy(red = red + n)
        Pigment.YELLOW -> copy(yellow = yellow + n)
        Pigment.BLUE -> copy(blue = blue + n)
        Pigment.WHITE -> copy(white = white + n)
        Pigment.BLACK -> copy(black = black + n)
    }

    /**
     * Smallest recipe with the same ratios (same color). 2R+2Y -> 1R+1Y.
     * Hidden recipes are always stored reduced so the "efficiency bonus" is fair.
     */
    fun reduced(): Recipe {
        val g = listOf(red, yellow, blue, white, black).filter { it > 0 }.fold(0) { acc, v -> gcd(acc, v) }
        if (g <= 1) return this
        return Recipe(red / g, yellow / g, blue / g, white / g, black / g)
    }

    /** One entry per drop, grouped in display order (for drawing drop icons). */
    fun toDrops(): List<Pigment> = Pigment.ALL.flatMap { p -> List(count(p)) { p } }

    /** Compact text form for storage, e.g. "R2Y1B0W3K0". */
    fun encode(): String = Pigment.ALL.joinToString("") { "${it.code}${count(it)}" }

    override fun toString(): String =
        if (isEmpty) "empty" else colors.joinToString(" ") { "${count(it)}${it.code}" }

    companion object {
        val EMPTY = Recipe()

        fun of(drops: Iterable<Pigment>): Recipe = drops.fold(EMPTY) { r, p -> r.plus(p) }

        fun decode(s: String): Recipe {
            var r = EMPTY
            Regex("([RYBWK])(\\d+)").findAll(s).forEach { m ->
                r = r.plus(Pigment.fromCode(m.groupValues[1][0]), m.groupValues[2].toInt())
            }
            return r
        }

        private tailrec fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
    }
}
