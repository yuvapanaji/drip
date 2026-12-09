package com.srini.drip.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class ScoringTest {

    @Test fun dailyBonusOnlyWhenEfficient() {
        assertEquals(110.0, Scoring.dailyTargetScore(100.0, dropsUsed = 3, recipeDrops = 3), 0.0)
        assertEquals(102.5, Scoring.dailyTargetScore(92.5, dropsUsed = 2, recipeDrops = 3), 0.0)
        assertEquals(92.5, Scoring.dailyTargetScore(92.5, dropsUsed = 4, recipeDrops = 3), 0.0)
        // A poor mix gets no thrifty bonus, however few drops it used.
        assertEquals(30.0, Scoring.dailyTargetScore(30.0, dropsUsed = 1, recipeDrops = 3), 0.0)
        assertEquals(60.0, Scoring.dailyTargetScore(50.0, dropsUsed = 3, recipeDrops = 3), 0.0)
        assertEquals(550, Scoring.MAX_DAILY_SCORE)
        assertEquals(880, Scoring.maxDailyScore(8))
    }

    @Test fun endlessRequirementRisesAndCaps() {
        assertEquals(80.0, Scoring.endlessRequiredMatch(1), 0.0)
        assertEquals(81.0, Scoring.endlessRequiredMatch(2), 0.0)
        assertEquals(95.0, Scoring.endlessRequiredMatch(16), 0.0)
        assertEquals(96.0, Scoring.endlessRequiredMatch(17), 0.0)
        assertEquals(96.0, Scoring.endlessRequiredMatch(500), 0.0)
    }

    @Test fun shareMarks() {
        assertEquals("\u2728", Scoring.shareMark(95.0))
        assertEquals("\uD83D\uDCA7", Scoring.shareMark(94.9))
        assertEquals("\uD83D\uDCA7", Scoring.shareMark(85.0))
        assertEquals("", Scoring.shareMark(84.9))
    }

    @Test fun comboBonus() {
        assertEquals(0, Scoring.comboBonus(1))
        assertEquals(10, Scoring.comboBonus(2))
        assertEquals(30, Scoring.comboBonus(4))
        assertEquals(50, Scoring.comboBonus(20))
    }
}
