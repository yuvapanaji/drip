package com.srini.drip.engine

/** How many drops of each paint are in a glass. Immutable. */
class Recipe internal constructor(private val counts: IntArray) {

    init {
        require(counts.size == Pigment.entries.size) { "Bad recipe size" }
        require(counts.all { it >= 0 }) { "Negative drop count" }
    }

    fun count(p: Pigment): Int = counts[p.ordinal]

    val red: Int get() = count(Pigment.RED)
    val yellow: Int get() = count(Pigment.YELLOW)
    val blue: Int get() = count(Pigment.BLUE)
    val white: Int get() = count(Pigment.WHITE)
    val black: Int get() = count(Pigment.BLACK)

    val totalDrops: Int get() = counts.sum()

    /** Paints present, in display order. */
    val colors: List<Pigment> get() = Pigment.entries.filter { count(it) > 0 }

    val colorCount: Int get() = colors.size

    val isEmpty: Boolean get() = totalDrops == 0

    fun plus(p: Pigment, n: Int = 1): Recipe {
        val c = counts.copyOf()
        c[p.ordinal] += n
        return Recipe(c)
    }

    /**
     * Smallest recipe with the same ratios (same color). 2R+2Y -> 1R+1Y.
     * Hidden recipes are always stored reduced so the "efficiency bonus" is fair.
     */
    fun reduced(): Recipe {
        val g = counts.filter { it > 0 }.fold(0) { acc, v -> gcd(acc, v) }
        if (g <= 1) return this
        return Recipe(IntArray(counts.size) { counts[it] / g })
    }

    /** One entry per drop, grouped in display order (for drawing drop icons). */
    fun toDrops(): List<Pigment> = Pigment.entries.flatMap { p -> List(count(p)) { p } }

    /**
     * Compact text form for storage: the five base paints always ("R2Y1B0W3K0"), then any other paint
     * that is used ("O2S1"). Old saves (base paints only) still decode.
     */
    fun encode(): String {
        val base = Pigment.entries.take(5).joinToString("") { "${it.code}${count(it)}" }
        val extra = Pigment.entries.drop(5).filter { count(it) > 0 }.joinToString("") { "${it.code}${count(it)}" }
        return base + extra
    }

    override fun equals(other: Any?): Boolean = other is Recipe && counts.contentEquals(other.counts)

    override fun hashCode(): Int = counts.contentHashCode()

    override fun toString(): String =
        if (isEmpty) "empty" else colors.joinToString(" ") { "${count(it)}${it.code}" }

    companion object {
        val EMPTY = Recipe(IntArray(Pigment.entries.size))

        fun of(drops: Iterable<Pigment>): Recipe {
            val c = IntArray(Pigment.entries.size)
            drops.forEach { c[it.ordinal]++ }
            return Recipe(c)
        }

        fun of(vararg pairs: Pair<Pigment, Int>): Recipe {
            val c = IntArray(Pigment.entries.size)
            pairs.forEach { (p, n) -> c[p.ordinal] += n }
            return Recipe(c)
        }

        fun decode(s: String): Recipe {
            var r = EMPTY
            Regex("([A-Z])(\\d+)").findAll(s).forEach { m ->
                r = r.plus(Pigment.fromCode(m.groupValues[1][0]), m.groupValues[2].toInt())
            }
            return r
        }

        private tailrec fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
    }
}

/** Convenience builder for the five base paints: `Recipe(red = 1, yellow = 4)`. */
fun Recipe(red: Int = 0, yellow: Int = 0, blue: Int = 0, white: Int = 0, black: Int = 0): Recipe =
    Recipe.of(
        Pigment.RED to red,
        Pigment.YELLOW to yellow,
        Pigment.BLUE to blue,
        Pigment.WHITE to white,
        Pigment.BLACK to black,
    )
