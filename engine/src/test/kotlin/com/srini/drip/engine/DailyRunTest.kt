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
        assertEquals(8, run.targets.size) // 2026-12-08 still uses the old 8-color rules
        repeat(8) {
            val (result, next) = run.submit(run.currentTarget.recipe.toDrops(), assisted = false)
            assertEquals(100.0, result.match, 0.0)
            assertTrue(result.bonus)
            assertEquals(110.0, result.score, 0.0)
            run = next
        }
        assertTrue(run.isComplete)
        assertEquals(880, run.displayScore)
        assertEquals(880, run.maxScore)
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

    @Test fun newDailyIsFiveColorsWithPaintSets() {
        var run = DailyRun.start(DailyTargets.NEW_RULES_FROM, 1)
        assertEquals(5, run.targets.size)
        assertEquals(550, run.maxScore)
        repeat(5) { run = run.submit(run.currentTarget.recipe.toDrops(), assisted = false).second }
        assertEquals(550, run.displayScore)
    }

    @Test fun shareTextUsesColorsNotSquares() {
        val targets = DailyTargets.forDate(DailyTargets.NEW_RULES_FROM)
        val text = ShareText.daily(DailyTargets.NEW_RULES_FROM, 512, 550, targets, listOf(99.0, 90.0, 60.0, 96.0, 97.0), false, streak = 4)
        val lines = text.lines()
        assertEquals("Drip · 09 Dec 2026", lines[0])
        assertEquals(3, lines.size)
        assertEquals("512/550 · 4-day streak", lines[2])
        assertEquals(3, Regex("\u2728").findAll(lines[1]).count()) // three vanished
        assertEquals(1, Regex("\uD83D\uDCA7").findAll(lines[1]).count()) // one close
        assertTrue("no grading squares", listOf("\uD83D\uDFE9", "\uD83D\uDFE8", "\uD83D\uDFE5").none { lines[1].contains(it) })
        assertTrue(ShareText.daily(day, 10, 880, emptyList(), listOf(10.0), assisted = true).endsWith("10/880 · assist mode"))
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
