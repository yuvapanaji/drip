package com.srini.drip.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EndlessGameTest {

    private fun perfectDrops(game: EndlessGame) = game.target.recipe.toDrops()

    /** A deliberately bad mix: the color furthest from the target among single pigments. */
    private fun badDrops(game: EndlessGame): List<Pigment> =
        listOf(game.pigments.maxBy { ColorScience.deltaE2000(PaintMixer.mix(listOf(it)), game.target.color) })

    @Test fun startsAtRoundOneWithThreeLives() {
        val g = EndlessGame.start(7L)
        assertEquals(1, g.round)
        assertEquals(3, g.lives)
        assertEquals(0, g.score)
        assertEquals(80.0, g.requiredMatch, 0.0)
        assertEquals(Palette.CLASSIC, g.target.palette)
        assertEquals(4, g.pigments.size)
    }

    @Test fun perfectMixPassesAndAdvances() {
        val g = EndlessGame.start(7L)
        val (result, next) = g.submit(perfectDrops(g))
        assertTrue(result.passed)
        assertEquals(100.0, result.match, 0.0)
        assertEquals(100, result.points)
        assertEquals(1, result.combo)
        assertEquals(2, next.round)
        assertEquals(3, next.lives)
        assertEquals(100, next.score)
        assertEquals(1, next.roundsCleared)
        assertNotEquals(g.target, next.target)
    }

    @Test fun missCostsALifeAndKeepsTheRound() {
        val g = EndlessGame.start(7L)
        val (result, next) = g.submit(badDrops(g))
        assertFalse(result.passed)
        assertEquals(0, result.points)
        assertEquals(1, next.round)
        assertEquals(2, next.lives)
        assertNotEquals("a new color is served", g.target, next.target)
    }

    @Test fun threeMissesEndTheGame() {
        var g = EndlessGame.start(11L)
        repeat(3) { g = g.submit(badDrops(g)).second }
        assertTrue(g.isOver)
        assertEquals(0, g.lives)
    }

    @Test fun paintSetsUnlockAsYouGo() {
        var g = EndlessGame.start(5L)
        val seen = mutableSetOf<Palette>()
        while (g.round < 19) {
            seen += g.target.palette
            assertEquals(4, g.pigments.size)
            val (r, next) = g.submit(perfectDrops(g))
            Palette.newAt(r.round + 1)?.let { assertEquals("announced before it arrives", it, r.newPaletteNext) }
            g = next
        }
        assertTrue(seen.containsAll(listOf(Palette.CLASSIC, Palette.SUNSET, Palette.OCEAN, Palette.MIDNIGHT)))
        assertEquals(96.0, g.requiredMatch, 0.0)
    }

    @Test fun combosGiveBonusAndBringLivesBack() {
        var g = EndlessGame.start(21L)
        g = g.submit(badDrops(g)).second // lose a life first
        assertEquals(2, g.lives)
        val (r1, g1) = g.submit(perfectDrops(g))
        assertEquals(1, r1.combo); assertEquals(0, r1.comboBonus)
        val (r2, g2) = g1.submit(perfectDrops(g1))
        assertEquals(2, r2.combo); assertEquals(10, r2.comboBonus); assertEquals(110, r2.points)
        val (r3, g3) = g2.submit(perfectDrops(g2))
        assertEquals(3, r3.combo); assertEquals(20, r3.comboBonus)
        assertTrue("3 in a row restores a life", r3.lifeRestored)
        assertEquals(3, g3.lives)
        val (r4, _) = g3.submit(badDrops(g3))
        assertEquals("a miss resets the combo", 0, r4.combo)
    }

    @Test fun sameSeedSameGame() {
        var a = EndlessGame.start(99L)
        var b = EndlessGame.start(99L)
        repeat(20) {
            a = a.submit(perfectDrops(a)).second
            b = b.submit(perfectDrops(b)).second
            assertEquals(a, b)
        }
    }
}
