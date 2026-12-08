package com.srini.drip.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DailyRunTest {
    private val day = LocalDate.of(2026, 12, 8)

    @Test fun perfectRunScores880() {
        var run = DailyRun.start(day, attempt = 1)
        assertEquals(8, run.targets.size)
        repeat(8) {
            val (result, next) = run.submit(run.currentTarget.recipe.toDrops(), assisted = false)
            assertEquals(100.0, result.match, 0.0)
            assertTrue(result.bonus)
            assertEquals(110.0, result.score, 0.0)
            run = next
        }
        assertTrue(run.isComplete)
        assertEquals(Scoring.MAX_DAILY_SCORE, run.displayScore)
        assertFalse(run.assisted)
    }

    @Test fun tooManyDropsLosesBonus() {
        val run = DailyRun.start(day, 1)
        val drops = run.currentTarget.recipe.toDrops() + run.currentTarget.recipe.toDrops() // same color, 2x drops
        val (result, _) = run.submit(drops, assisted = true)
        assertEquals(100.0, result.match, 0.0)
        assertFalse(result.bonus)
        assertEquals(100.0, result.score, 0.0)
        assertTrue(result.assisted)
    }

    @Test fun shareTextFormat() {
        val text = ShareText.daily(day, 842, listOf(96.0, 95.0, 90.0, 99.0, 75.0, 97.0, 98.0, 100.0), assisted = false)
        assertEquals("Drip 08 Dec 2026 · 842 · 🟩🟩🟨🟩🟧🟩🟩🟩", text)
        assertTrue(ShareText.daily(day, 10, listOf(10.0), assisted = true).endsWith("🟥 · assist mode"))
    }

    @Test fun dailySaveRoundTrips() {
        var run = DailyRun.start(day, attempt = 3)
        run = run.submit(listOf(Pigment.RED, Pigment.WHITE), assisted = false).second
        run = run.submit(run.currentTarget.recipe.toDrops(), assisted = true).second
        val drops = listOf(Pigment.BLUE, Pigment.YELLOW)
        val (back, backDrops) = SaveCodec.decodeDaily(SaveCodec.encodeDaily(run, drops))!!
        assertEquals(run.date, back.date)
        assertEquals(3, back.attempt)
        assertEquals(run.results.map { it.match }, back.results.map { it.match })
        assertEquals(run.results.map { it.assisted }, back.results.map { it.assisted })
        assertEquals(run.displayScore, back.displayScore)
        assertEquals(drops, backDrops)
        assertNull(SaveCodec.decodeDaily("garbage"))
    }

    @Test fun endlessSaveRoundTrips() {
        var game = EndlessGame.start(42L)
        game = game.submit(game.target.recipe.toDrops()).second
        val drops = listOf(Pigment.WHITE)
        val (back, backDrops) = SaveCodec.decodeEndless(SaveCodec.encodeEndless(game, drops))!!
        assertEquals(game, back)
        assertEquals(drops, backDrops)
        // The resumed game continues exactly like the original.
        assertEquals(game.submit(drops).second, back.submit(drops).second)
        assertNull(SaveCodec.decodeEndless("v1|nope"))
    }
}
