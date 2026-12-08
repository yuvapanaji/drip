package com.srini.drip.engine

import java.util.Locale
import kotlin.math.roundToInt

/** An sRGB color with channels in 0..1 (gamma-encoded, i.e. what a screen shows). */
data class Rgb(val r: Double, val g: Double, val b: Double) {

    /** Linear blend from this color toward [to] by [t] (0 = this, 1 = to). */
    fun lerp(to: Rgb, t: Double): Rgb = Rgb(
        r + (to.r - r) * t,
        g + (to.g - g) * t,
        b + (to.b - b) * t,
    )

    /** Packed 0xAARRGGBB with full alpha, ready for Android/Compose and for storage. */
    fun toArgb(): Int {
        fun ch(v: Double) = (v.coerceIn(0.0, 1.0) * 255.0).roundToInt()
        return (0xFF shl 24) or (ch(r) shl 16) or (ch(g) shl 8) or ch(b)
    }

    fun toHex(): String {
        val argb = toArgb()
        return String.format(Locale.ROOT, "#%06X", argb and 0xFFFFFF)
    }

    companion object {
        val WHITE = Rgb(1.0, 1.0, 1.0)
        val BLACK = Rgb(0.0, 0.0, 0.0)

        fun fromArgb(argb: Int): Rgb = Rgb(
            ((argb shr 16) and 0xFF) / 255.0,
            ((argb shr 8) and 0xFF) / 255.0,
            (argb and 0xFF) / 255.0,
        )
    }
}
