package com.srini.drip.engine

import kotlin.math.max

/**
 * Mixes drops like real paint (subtractive), not like light.
 *
 * Colored drops form an RYB vector that is scaled so its largest part is 1, then converted to
 * RGB by trilinear interpolation over the RYB color cube of Gosset & Chen ("Paint Inspired Color
 * Compositing"). White and black drops then tint/shade the result by their share of the glass.
 * Only ratios matter: 2 blue + 2 yellow looks the same as 1 blue + 1 yellow.
 */
object PaintMixer {

    /** The glass holds at most this many drops. */
    const val MAX_DROPS = 12

    // Corners of the RYB cube, indexed as (r, y, b).
    private val C000 = Rgb(1.0, 1.0, 1.0)     // white (no pigment)
    private val C100 = Rgb(1.0, 0.0, 0.0)     // red
    private val C010 = Rgb(1.0, 1.0, 0.0)     // yellow
    private val C001 = Rgb(0.163, 0.373, 0.6) // blue
    private val C110 = Rgb(1.0, 0.5, 0.0)     // orange
    private val C101 = Rgb(0.5, 0.0, 0.5)     // purple
    private val C011 = Rgb(0.0, 0.66, 0.2)    // green
    private val C111 = Rgb(0.2, 0.094, 0.0)   // black (all three pigments)

    /** Trilinear interpolation of the RYB cube. Inputs are 0..1. */
    fun rybToRgb(r: Double, y: Double, b: Double): Rgb {
        fun channel(sel: (Rgb) -> Double): Double {
            // Along red first...
            val y0b0 = sel(C000) * (1 - r) + sel(C100) * r
            val y0b1 = sel(C001) * (1 - r) + sel(C101) * r
            val y1b0 = sel(C010) * (1 - r) + sel(C110) * r
            val y1b1 = sel(C011) * (1 - r) + sel(C111) * r
            // ...then yellow...
            val b0 = y0b0 * (1 - y) + y1b0 * y
            val b1 = y0b1 * (1 - y) + y1b1 * y
            // ...then blue.
            return b0 * (1 - b) + b1 * b
        }
        return Rgb(channel { it.r }, channel { it.g }, channel { it.b })
    }

    /**
     * The color of a glass containing [recipe]. An empty glass reads as white.
     * Each paint adds its own red/yellow/blue/white/black parts (see [Pigment]); for the classic paints this is
     * exactly "count the drops of each color".
     */
    fun mix(recipe: Recipe): Rgb {
        val total = recipe.totalDrops
        if (total == 0) return Rgb.WHITE

        var r = 0.0
        var y = 0.0
        var b = 0.0
        var w = 0.0
        var k = 0.0
        for (p in Pigment.entries) {
            val n = recipe.count(p)
            if (n == 0) continue
            r += n * p.r
            y += n * p.y
            b += n * p.b
            w += n * p.w
            k += n * p.k
        }
        val largest = max(r, max(y, b))
        val base = if (largest == 0.0) Rgb.WHITE else rybToRgb(r / largest, y / largest, b / largest)

        val whiteShare = w / total
        val blackShare = k / total
        return base.lerp(Rgb.WHITE, whiteShare).lerp(Rgb.BLACK, blackShare)
    }

    fun mix(drops: List<Pigment>): Rgb = mix(Recipe.of(drops))
}
