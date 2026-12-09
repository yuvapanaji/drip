package com.srini.drip.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FunAndModesTest {

    @Test fun mixedPaintsBehaveLikeTheirParts() {
        assertEquals(PaintMixer.mix(Recipe(red = 1, yellow = 1)), PaintMixer.mix(listOf(Pigment.TANGERINE)))
        assertEquals(PaintMixer.mix(Recipe(red = 1, white = 1)), PaintMixer.mix(listOf(Pigment.BUBBLEGUM)))
        assertEquals(PaintMixer.mix(Recipe(yellow = 1, blue = 1)), PaintMixer.mix(listOf(Pigment.LEAF)))
        // Tangerine + Sky (orange + light blue) heads toward brown, like real paint.
        val mix = ColorScience.rgbToLab(PaintMixer.mix(listOf(Pigment.TANGERINE, Pigment.SKY)))
        assertTrue(mix.chroma < ColorScience.rgbToLab(PaintMixer.mix(listOf(Pigment.TANGERINE))).chroma)
    }

    @Test fun everyPaletteHasFourPaints() {
        Palette.entries.forEach { assertEquals(it.name, 4, it.paints.toSet().size) }
        assertTrue(Palette.DAILY.none { p -> p.paints.any { it.isDark } })
    }

    @Test fun colorNamesAreStableAndFun() {
        val lab = ColorScience.rgbToLab(Rgb(1.0, 0.55, 0.1))
        val name = ColorNames.nameFor(lab)
        assertEquals(name, ColorNames.nameFor(lab))
        assertEquals(2, name.split(" ").size)
        assertEquals("orange", ColorNames.family(lab))
        assertEquals("green", ColorNames.family(ColorScience.rgbToLab(Rgb(0.0, 0.66, 0.2))))
        assertEquals("blue", ColorNames.family(ColorScience.rgbToLab(Rgb(0.163, 0.373, 0.6))))
    }

    @Test fun streakTitlesAndMilestones() {
        assertEquals("On a roll", StreakTitles.title(4))
        assertEquals("A whole week of color!", StreakTitles.milestone(7))
        assertEquals(null, StreakTitles.milestone(8))
        assertTrue(PaintFacts.all.isNotEmpty())
        assertEquals(PaintFacts.pick(3), PaintFacts.pick(3))
    }

    @Test fun rushScoresAndAddsTime() {
        var g = RushGame.start(4L)
        val (r1, g1) = g.submit(g.target.recipe.toDrops())
        assertTrue(r1.passed)
        assertEquals(RushGame.GREAT_BONUS_MS, r1.bonusMillis)
        assertEquals(1, g1.cleared)
        assertNotEquals(g.target, g1.target)
        g = g1
        val bad = listOf(g.pigments.maxBy { ColorScience.deltaE2000(PaintMixer.mix(listOf(it)), g.target.color) })
        val (r2, g2) = g.submit(bad)
        if (!r2.passed) {
            assertEquals(0, r2.points)
            assertEquals(0, g2.streak)
        }
    }

    @Test fun quizHasOneRightAnswerAndCloseDecoys() {
        var prev: Lab? = null
        repeat(40) { i ->
            val q = RecipeQuiz.question(11L, i, prev)
            assertEquals(3, q.options.size)
            assertEquals(q.target.recipe, q.options[q.correct])
            assertEquals("decoys differ", 3, q.options.map { it.reduced() }.toSet().size)
            q.options.forEachIndexed { j, r ->
                assertTrue(r.colors.all { it in q.target.palette.paints })
                if (j != q.correct) {
                    val d = ColorScience.deltaE2000(PaintMixer.mix(r), q.target.color)
                    assertTrue("decoy $j of question $i is distinguishable (ΔE $d)", d > 1.0)
                }
            }
            assertEquals(q, RecipeQuiz.question(11L, i, prev))
            prev = q.target.lab
        }
    }
}
