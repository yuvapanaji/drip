package com.srini.drip.engine

/** What happened when the player pressed Done in Endless. */
data class EndlessRoundResult(
    val round: Int,
    val target: Target,
    val mix: Rgb,
    val dropsUsed: Int,
    val match: Double,
    val required: Double,
    val passed: Boolean,
    val points: Int,
    val livesLeft: Int,
    val scoreAfter: Int,
    /** Great matches in a row, including this one (0 if this wasn't great). */
    val combo: Int = 0,
    val comboBonus: Int = 0,
    /** A combo gave a lost life back. */
    val lifeRestored: Boolean = false,
    /** A brand-new paint set arrives with the next round. */
    val newPaletteNext: Palette? = null,
) {
    val isGameOver: Boolean get() = livesLeft <= 0
}

/**
 * Endless mode rules as an immutable value. The ViewModel only calls [start] and [submit].
 *
 * - Pass a round by reaching [requiredMatch] (80% at round 1, +1 per round, max 96%).
 * - Missing costs a life and serves a new color at the same round. 0 lives = game over.
 * - Points for a passed round = match % rounded, plus a combo bonus for great matches (95%+) in a row.
 *   Every 3rd great match in a row gives back a lost life.
 * - Each target brings its own 4-paint set; new sets unlock as rounds go by.
 */
data class EndlessGame(
    val seed: Long,
    val round: Int,
    val targetIndex: Int,
    val target: Target,
    val lives: Int,
    val score: Int,
    val roundsCleared: Int,
    val dropsUsed: Int,
    val combo: Int = 0,
) {
    val requiredMatch: Double get() = Scoring.endlessRequiredMatch(round)
    val isOver: Boolean get() = lives <= 0

    /** The four paints for the current color. */
    val pigments: List<Pigment> get() = target.palette.paints

    fun submit(drops: List<Pigment>): Pair<EndlessRoundResult, EndlessGame> {
        require(!isOver) { "Game is over" }
        require(drops.isNotEmpty() && drops.size <= PaintMixer.MAX_DROPS) { "Bad drop count ${drops.size}" }

        val mix = PaintMixer.mix(drops)
        val match = ColorScience.matchPercent(mix, target.color)
        val passed = match >= requiredMatch
        val great = passed && match >= Scoring.GREAT_MATCH
        val newCombo = if (great) combo + 1 else 0
        val bonus = if (passed) Scoring.comboBonus(newCombo) else 0
        val points = if (passed) Scoring.endlessPoints(match) + bonus else 0
        var livesLeft = if (passed) lives else lives - 1
        val restore = great && newCombo % Scoring.COMBO_LIFE_EVERY == 0 && livesLeft < Scoring.ENDLESS_LIVES
        if (restore) livesLeft++
        val newScore = score + points
        val nextRound = if (passed) round + 1 else round

        val result = EndlessRoundResult(
            round = round,
            target = target,
            mix = mix,
            dropsUsed = drops.size,
            match = match,
            required = requiredMatch,
            passed = passed,
            points = points,
            livesLeft = livesLeft,
            scoreAfter = newScore,
            combo = newCombo,
            comboBonus = bonus,
            lifeRestored = restore,
            newPaletteNext = if (passed) Palette.newAt(nextRound) else null,
        )
        val base = copy(
            lives = livesLeft,
            score = newScore,
            roundsCleared = roundsCleared + if (passed) 1 else 0,
            dropsUsed = dropsUsed + drops.size,
            combo = newCombo,
        )
        if (livesLeft <= 0) return result to base

        val nextIndex = targetIndex + 1
        return result to base.copy(
            round = nextRound,
            targetIndex = nextIndex,
            target = EndlessTargets.target(seed, nextIndex, nextRound, target.lab),
        )
    }

    companion object {
        fun start(seed: Long): EndlessGame = EndlessGame(
            seed = seed,
            round = 1,
            targetIndex = 0,
            target = EndlessTargets.target(seed, 0, 1, null),
            lives = Scoring.ENDLESS_LIVES,
            score = 0,
            roundsCleared = 0,
            dropsUsed = 0,
        )
    }
}
