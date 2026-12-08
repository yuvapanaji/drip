package com.srini.drip.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorScienceTest {

    @Test fun srgbToLabReferenceValues() {
        fun check(rgb: Rgb, l: Double, a: Double, b: Double) {
            val lab = ColorScience.rgbToLab(rgb)
            assertEquals("L of $rgb", l, lab.l, 0.05)
            assertEquals("a of $rgb", a, lab.a, 0.05)
            assertEquals("b of $rgb", b, lab.b, 0.05)
        }
        check(Rgb.WHITE, 100.0, 0.0, 0.0)
        check(Rgb.BLACK, 0.0, 0.0, 0.0)
        check(Rgb(1.0, 0.0, 0.0), 53.24, 80.09, 67.20)
        check(Rgb(0.0, 1.0, 0.0), 87.73, -86.18, 83.18)
        check(Rgb(0.0, 0.0, 1.0), 32.30, 79.19, -107.86)
    }

    /** Reference pairs from Sharma, Wu & Dalal (2005), "The CIEDE2000 Color-Difference Formula". */
    @Test fun ciede2000SharmaReferencePairs() {
        val pairs = listOf(
            doubleArrayOf(50.0, 2.6772, -79.7751, 50.0, 0.0, -82.7485, 2.0425),
            doubleArrayOf(50.0, 3.1571, -77.2803, 50.0, 0.0, -82.7485, 2.8615),
            doubleArrayOf(50.0, 2.8361, -74.0200, 50.0, 0.0, -82.7485, 3.4412),
            doubleArrayOf(50.0, 0.0, 0.0, 50.0, -1.0, 2.0, 2.3669),
            doubleArrayOf(50.0, -1.0, 2.0, 50.0, 0.0, 0.0, 2.3669),
            doubleArrayOf(50.0, 2.5, 0.0, 50.0, 0.0, -2.5, 4.3065),
            doubleArrayOf(50.0, 2.5, 0.0, 73.0, 25.0, -18.0, 27.1492),
            doubleArrayOf(50.0, 2.5, 0.0, 61.0, -5.0, 29.0, 22.8977),
            doubleArrayOf(50.0, 2.5, 0.0, 56.0, -27.0, -3.0, 31.9030),
            doubleArrayOf(50.0, 2.5, 0.0, 58.0, 24.0, 15.0, 19.4535),
            doubleArrayOf(50.0, 2.5, 0.0, 50.0, 3.1736, 0.5854, 1.0000),
            doubleArrayOf(50.0, 2.5, 0.0, 50.0, 3.2972, 0.0, 1.0000),
            doubleArrayOf(50.0, 2.5, 0.0, 50.0, 1.8634, 0.5757, 1.0000),
            doubleArrayOf(50.0, 2.5, 0.0, 50.0, 3.2592, 0.3350, 1.0000),
            doubleArrayOf(60.2574, -34.0099, 36.2677, 60.4626, -34.1751, 39.4387, 1.2644),
            doubleArrayOf(63.0109, -31.0961, -5.8663, 62.8187, -29.7946, -4.0864, 1.2630),
            doubleArrayOf(61.2901, 3.7196, -5.3901, 61.4292, 2.2480, -4.9620, 1.8731),
            doubleArrayOf(35.0831, -44.1164, 3.7933, 35.0232, -40.0716, 1.5901, 1.8645),
            doubleArrayOf(22.7233, 20.0904, -46.6940, 23.0331, 14.9730, -42.5619, 2.0373),
            doubleArrayOf(36.4612, 47.8580, 18.3852, 36.2715, 50.5065, 21.2231, 1.4146),
            doubleArrayOf(90.8027, -2.0831, 1.4410, 91.1528, -1.6435, 0.0447, 1.4441),
            doubleArrayOf(90.9257, -0.5406, -0.9208, 88.6381, -0.8985, -0.7239, 1.5381),
            doubleArrayOf(6.7747, -0.2908, -2.4247, 5.8714, -0.0985, -2.2286, 0.6377),
            doubleArrayOf(2.0776, 0.0795, -1.1350, 0.9033, -0.0636, -0.5514, 0.9082),
        )
        pairs.forEachIndexed { i, p ->
            val lab1 = Lab(p[0], p[1], p[2])
            val lab2 = Lab(p[3], p[4], p[5])
            assertEquals("pair #$i", p[6], ColorScience.deltaE2000(lab1, lab2), 1e-4)
            // ΔE is symmetric.
            assertEquals("pair #$i reversed", p[6], ColorScience.deltaE2000(lab2, lab1), 1e-4)
        }
    }

    @Test fun identicalColorsHaveZeroDifference() {
        val c = Rgb(0.3, 0.6, 0.2)
        assertEquals(0.0, ColorScience.deltaE2000(c, c), 1e-12)
        assertEquals(100.0, ColorScience.matchPercent(c, c), 0.0)
    }

    @Test fun matchPercentFormula() {
        assertEquals(100.0, ColorScience.matchPercent(0.0), 0.0)
        assertEquals(95.0, ColorScience.matchPercent(2.0), 0.0)
        assertEquals(80.0, ColorScience.matchPercent(8.0), 0.0)
        assertEquals(0.0, ColorScience.matchPercent(40.0), 0.0)
        assertEquals(0.0, ColorScience.matchPercent(75.0), 0.0) // clamped
        assertEquals(91.8, ColorScience.matchPercent(3.27), 0.0) // 91.825 -> 1 decimal
    }

    @Test fun readableContentColor() {
        assertTrue(ColorScience.prefersDarkContent(Rgb.WHITE))
        assertTrue(ColorScience.prefersDarkContent(Rgb(1.0, 1.0, 0.0)))
        assertFalse(ColorScience.prefersDarkContent(Rgb.BLACK))
        assertFalse(ColorScience.prefersDarkContent(Rgb(0.5, 0.0, 0.5)))
    }
}
