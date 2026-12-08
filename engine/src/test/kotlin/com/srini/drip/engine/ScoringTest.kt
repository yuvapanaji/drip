package com.srini.drip.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class ScoringTest {

    @Test fun dailyBonusOnlyWhenEfficient() {
        assertEquals(110.0, Scoring.dailyTargetScore(100.0, dropsUsed = 3, recipeDrops = 3), 0.0)
        assertEquals(102.5, Scoring.dailyTargetScore(92.5, dropsUsed = 2, recipeDrops = 3), 0.0)
        assertEquals(92.5, Scoring.dailyTargetScore(92.5, dropsUsed = 4, recipeDrops = 3), 0.0)
        assertEquals(880, Scoring.MAX_DAILY_SCORE)
    }

    @Test fun endlessRequirementRisesAndCaps() {
        assertEquals(80.0, Scoring.endlessRequiredMatch(1), 0.0)
        assertEquals(81.0, Scoring.endlessRequiredMatch(2), 0.0)
        assertEquals(95.0, Scoring.endlessRequiredMatch(16), 0.0)
        assertEquals(96.0, Scoring.endlessRequiredMatch(17), 0.0)
        assertEquals(96.0, Scoring.endlessRequiredMatch(500), 0.0)
    }

    @Test fun shareSquares() {
        assertEquals("🟩", Scoring.shareSquare(95.0))
        assertEquals("🟨", Scoring.shareSquare(94.9))
        assertEquals("🟨", Scoring.shareSquare(85.0))
        assertEquals("🟧", Scoring.shareSquare(70.0))
        assertEquals("🟥", Scoring.shareSquare(69.9))
    }
}
