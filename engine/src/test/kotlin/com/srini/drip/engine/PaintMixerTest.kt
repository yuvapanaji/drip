package com.srini.drip.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaintMixerTest {

    private fun assertRgb(expected: Rgb, actual: Rgb, tol: Double = 1e-9) {
        assertEquals("r", expected.r, actual.r, tol)
        assertEquals("g", expected.g, actual.g, tol)
        assertEquals("b", expected.b, actual.b, tol)
    }

    @Test fun singlePrimariesMatchCubeCorners() {
        assertRgb(Rgb(1.0, 0.0, 0.0), PaintMixer.mix(Recipe(red = 1)))
        assertRgb(Rgb(1.0, 1.0, 0.0), PaintMixer.mix(Recipe(yellow = 3)))
        assertRgb(Rgb(0.163, 0.373, 0.6), PaintMixer.mix(Recipe(blue = 2)))
    }

    @Test fun blueAndYellowMakeGreenNotGrey() {
        val green = PaintMixer.mix(Recipe(blue = 1, yellow = 1))
        assertRgb(Rgb(0.0, 0.66, 0.2), green)
        assertTrue("green channel dominates", green.g > green.r && green.g > green.b)
        assertTrue("clearly colorful", ColorScience.rgbToLab(green).chroma > 40)

        // Plain RGB averaging of the same two paints gives a duller olive instead.
        val yellow = PaintMixer.mix(Recipe(yellow = 1))
        val blue = PaintMixer.mix(Recipe(blue = 1))
        val rgbAverage = yellow.lerp(blue, 0.5)
        assertTrue(ColorScience.deltaE2000(green, rgbAverage) > 10)
        assertTrue(ColorScience.rgbToLab(green).chroma > ColorScience.rgbToLab(rgbAverage).chroma + 15)
    }

    @Test fun redAndYellowMakeOrange() =
        assertRgb(Rgb(1.0, 0.5, 0.0), PaintMixer.mix(Recipe(red = 1, yellow = 1)))

    @Test fun redAndBlueMakePurple() =
        assertRgb(Rgb(0.5, 0.0, 0.5), PaintMixer.mix(Recipe(red = 1, blue = 1)))

    @Test fun allThreePrimariesMakeDarkBrown() {
        val mix = PaintMixer.mix(Recipe(red = 1, yellow = 1, blue = 1))
        assertRgb(Rgb(0.2, 0.094, 0.0), mix)
        assertTrue(ColorScience.rgbToLab(mix).l < 20)
    }

    @Test fun twoYellowOneBlueIsYellowGreen() {
        val mix = PaintMixer.mix(Recipe(yellow = 2, blue = 1))
        assertRgb(Rgb(0.5, 0.83, 0.1), mix)
    }

    @Test fun onlyRatiosMatter() {
        assertEquals(PaintMixer.mix(Recipe(blue = 1, yellow = 1)), PaintMixer.mix(Recipe(blue = 3, yellow = 3)))
        assertEquals(PaintMixer.mix(Recipe(red = 1, white = 2)), PaintMixer.mix(Recipe(red = 2, white = 4)))
    }

    @Test fun whiteTintsTowardWhite() {
        assertRgb(Rgb(1.0, 0.5, 0.5), PaintMixer.mix(Recipe(red = 1, white = 1)))
        val pale = PaintMixer.mix(Recipe(red = 1, white = 3))
        val stronger = PaintMixer.mix(Recipe(red = 1, white = 1))
        assertTrue(ColorScience.rgbToLab(pale).l > ColorScience.rgbToLab(stronger).l)
    }

    @Test fun blackShadesTowardBlack() {
        assertRgb(Rgb(0.5, 0.0, 0.0), PaintMixer.mix(Recipe(red = 1, black = 1)))
        val dark = ColorScience.rgbToLab(PaintMixer.mix(Recipe(blue = 2, yellow = 2, black = 1)))
        val light = ColorScience.rgbToLab(PaintMixer.mix(Recipe(blue = 2, yellow = 2)))
        assertTrue(dark.l < light.l)
    }

    @Test fun whiteAndBlackAloneMakeGrey() {
        assertRgb(Rgb.WHITE, PaintMixer.mix(Recipe(white = 5)))
        assertRgb(Rgb(0.5, 0.5, 0.5), PaintMixer.mix(Recipe(white = 1, black = 1)))
    }

    @Test fun emptyGlassIsWhite() = assertRgb(Rgb.WHITE, PaintMixer.mix(Recipe.EMPTY))

    @Test fun dropOrderDoesNotMatter() {
        val a = PaintMixer.mix(listOf(Pigment.RED, Pigment.BLUE, Pigment.WHITE, Pigment.BLUE))
        val b = PaintMixer.mix(listOf(Pigment.BLUE, Pigment.WHITE, Pigment.BLUE, Pigment.RED))
        assertEquals(a, b)
        assertNotEquals(a, PaintMixer.mix(listOf(Pigment.RED, Pigment.BLUE)))
    }

    @Test fun mixStaysInGamut() {
        for (r in 0..4) for (y in 0..4) for (b in 0..4) for (w in 0..2) for (k in 0..2) {
            val recipe = Recipe(r, y, b, w, k)
            val c = PaintMixer.mix(recipe)
            listOf(c.r, c.g, c.b).forEach { assertTrue("$recipe -> $c", it in -1e-9..1.0 + 1e-9) }
        }
    }
}
