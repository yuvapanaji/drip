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
        listOf(Pigment.maxBy { ColorScience.deltaE2000(PaintMixer.mix(listOf(it)), game.target.color) })

    private fun Pigment.Companion.maxBy(sel: (Pigment) -> Double) = BASIC.maxBy(sel)

    @Test fun startsAtRoundOneWithThreeLives() {
        val g = EndlessGame.start(7L)
        assertEquals(1, g.round)
        assertEquals(3, g.lives)
        assertEquals(0, g.score)
        assertEquals(80.0, g.requiredMatch, 0.0)
        assertFalse(g.blackUnlocked)
        assertEquals(4, g.pigments.size)
    }

    @Test fun perfectMixPassesAndAdvances() {
        val g = EndlessGame.start(7L)
        val (result, next) = g.submit(perfectDrops(g))
        assertTrue(result.passed)
        assertEquals(100.0, result.match, 0.0)
        assertEquals(100, result.points)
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

    @Test fun blackUnlocksAtRound15() {
        var g = EndlessGame.start(5L)
        while (g.round < 15) g = g.submit(perfectDrops(g)).second
        assertTrue(g.blackUnlocked)
        assertEquals(5, g.pigments.size)
        assertEquals(94.0, g.requiredMatch, 0.0)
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
