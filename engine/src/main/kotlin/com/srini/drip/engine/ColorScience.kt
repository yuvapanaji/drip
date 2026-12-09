package com.srini.drip.engine

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

/** CIELAB color (D65 white). L is 0..100. */
data class Lab(val l: Double, val a: Double, val b: Double) {
    /** Colorfulness: 0 for greys. */
    val chroma: Double get() = hypot(a, b)
}

/** Color conversions and the CIEDE2000 color difference. */
object ColorScience {

    // D65 reference white (2° observer), Y normalised to 1.
    private const val XN = 0.95047
    private const val YN = 1.0
    private const val ZN = 1.08883

    fun srgbToLinear(c: Double): Double =
        if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    fun rgbToLab(rgb: Rgb): Lab {
        val r = srgbToLinear(rgb.r.coerceIn(0.0, 1.0))
        val g = srgbToLinear(rgb.g.coerceIn(0.0, 1.0))
        val b = srgbToLinear(rgb.b.coerceIn(0.0, 1.0))

        val x = 0.4124564 * r + 0.3575761 * g + 0.1804375 * b
        val y = 0.2126729 * r + 0.7151522 * g + 0.0721750 * b
        val z = 0.0193339 * r + 0.1191920 * g + 0.9503041 * b

        val fx = f(x / XN)
        val fy = f(y / YN)
        val fz = f(z / ZN)
        return Lab(116.0 * fy - 16.0, 500.0 * (fx - fy), 200.0 * (fy - fz))
    }

    private const val EPS = 216.0 / 24389.0   // (6/29)^3
    private const val KAPPA = 24389.0 / 27.0
    private fun f(t: Double): Double = if (t > EPS) cbrt(t) else (KAPPA * t + 16.0) / 116.0

    /**
     * CIEDE2000 color difference (Sharma, Wu & Dalal 2005), with kL = kC = kH = 1.
     * About 1 = barely noticeable, 2-3 = close, 10+ = clearly different.
     */
    fun deltaE2000(lab1: Lab, lab2: Lab): Double {
        val (l1, a1, b1) = lab1
        val (l2, a2, b2) = lab2

        val c1 = hypot(a1, b1)
        val c2 = hypot(a2, b2)
        val cBar = (c1 + c2) / 2.0
        val cBar7 = cBar.pow(7)
        val g = 0.5 * (1.0 - sqrt(cBar7 / (cBar7 + POW25_7)))

        val a1p = (1.0 + g) * a1
        val a2p = (1.0 + g) * a2
        val c1p = hypot(a1p, b1)
        val c2p = hypot(a2p, b2)
        val h1p = hueDegrees(b1, a1p)
        val h2p = hueDegrees(b2, a2p)

        val dLp = l2 - l1
        val dCp = c2p - c1p
        val cProduct = c1p * c2p
        val dhp = when {
            cProduct == 0.0 -> 0.0
            h2p - h1p > 180.0 -> h2p - h1p - 360.0
            h2p - h1p < -180.0 -> h2p - h1p + 360.0
            else -> h2p - h1p
        }
        val dHp = 2.0 * sqrt(cProduct) * sin(Math.toRadians(dhp / 2.0))

        val lBarP = (l1 + l2) / 2.0
        val cBarP = (c1p + c2p) / 2.0
        val hBarP = when {
            cProduct == 0.0 -> h1p + h2p
            abs(h1p - h2p) <= 180.0 -> (h1p + h2p) / 2.0
            h1p + h2p < 360.0 -> (h1p + h2p + 360.0) / 2.0
            else -> (h1p + h2p - 360.0) / 2.0
        }

        val t = 1.0 -
            0.17 * cos(Math.toRadians(hBarP - 30.0)) +
            0.24 * cos(Math.toRadians(2.0 * hBarP)) +
            0.32 * cos(Math.toRadians(3.0 * hBarP + 6.0)) -
            0.20 * cos(Math.toRadians(4.0 * hBarP - 63.0))
        val dTheta = 30.0 * exp(-((hBarP - 275.0) / 25.0).pow(2))
        val cBarP7 = cBarP.pow(7)
        val rc = 2.0 * sqrt(cBarP7 / (cBarP7 + POW25_7))
        val lMinus50Sq = (lBarP - 50.0).pow(2)
        val sl = 1.0 + 0.015 * lMinus50Sq / sqrt(20.0 + lMinus50Sq)
        val sc = 1.0 + 0.045 * cBarP
        val sh = 1.0 + 0.015 * cBarP * t
        val rt = -sin(Math.toRadians(2.0 * dTheta)) * rc

        val lTerm = dLp / sl
        val cTerm = dCp / sc
        val hTerm = dHp / sh
        return sqrt(lTerm * lTerm + cTerm * cTerm + hTerm * hTerm + rt * cTerm * hTerm)
    }

    fun deltaE2000(rgb1: Rgb, rgb2: Rgb): Double = deltaE2000(rgbToLab(rgb1), rgbToLab(rgb2))

    /** Match % = clamp(100 − ΔE × 2.5, 0, 100), rounded to 1 decimal place. */
    fun matchPercent(deltaE: Double): Double {
        val raw = (100.0 - deltaE * 2.5).coerceIn(0.0, 100.0)
        return (raw * 10.0).roundToLong() / 10.0
    }

    fun matchPercent(mix: Rgb, target: Rgb): Double = matchPercent(deltaE2000(mix, target))

    /** Relative luminance (WCAG), used to pick readable text on top of a color. */
    fun relativeLuminance(rgb: Rgb): Double =
        0.2126 * srgbToLinear(rgb.r) + 0.7152 * srgbToLinear(rgb.g) + 0.0722 * srgbToLinear(rgb.b)

    /** True when dark text reads better than light text on [background]. */
    fun prefersDarkContent(background: Rgb): Boolean {
        val lum = relativeLuminance(background)
        // Contrast vs black text (lum 0) and vs white (lum 1.0). With black the worst mid-tone still gets 4.58:1.
        val contrastDark = (lum + 0.05) / 0.05
        val contrastLight = (1.0 + 0.05) / (lum + 0.05)
        return contrastDark >= contrastLight
    }

    private const val POW25_7 = 6103515625.0 // 25^7

    private fun hueDegrees(b: Double, aPrime: Double): Double {
        if (b == 0.0 && aPrime == 0.0) return 0.0
        val h = Math.toDegrees(atan2(b, aPrime))
        return if (h < 0) h + 360.0 else h
    }
}
