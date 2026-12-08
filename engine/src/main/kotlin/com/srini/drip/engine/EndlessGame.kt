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
) {
    val isGameOver: Boolean get() = livesLeft <= 0
}

/**
 * Endless mode rules as an immutable value. The ViewModel only calls [start] and [submit].
 *
 * - Pass a round by reaching [requiredMatch] (80% at round 1, +1 per round, max 96%).
 * - Missing costs a life and serves a new color at the same round. 0 lives = game over.
 * - Points for a passed round = match % rounded.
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
) {
    val requiredMatch: Double get() = Scoring.endlessRequiredMatch(round)
    val blackUnlocked: Boolean get() = round >= EndlessTargets.BLACK_UNLOCK_ROUND
    val isOver: Boolean get() = lives <= 0
    val pigments: List<Pigment> get() = if (blackUnlocked) Pigment.ALL else Pigment.BASIC

    fun submit(drops: List<Pigment>): Pair<EndlessRoundResult, EndlessGame> {
        require(!isOver) { "Game is over" }
        require(drops.isNotEmpty() && drops.size <= PaintMixer.MAX_DROPS) { "Bad drop count ${drops.size}" }

        val mix = PaintMixer.mix(drops)
        val match = ColorScience.matchPercent(mix, target.color)
        val passed = match >= requiredMatch
        val points = if (passed) Scoring.endlessPoints(match) else 0
        val livesLeft = if (passed) lives else lives - 1
        val newScore = score + points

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
        )
        val base = copy(
            lives = livesLeft,
            score = newScore,
            roundsCleared = roundsCleared + if (passed) 1 else 0,
            dropsUsed = dropsUsed + drops.size,
        )
        if (livesLeft <= 0) return result to base

        val nextRound = if (passed) round + 1 else round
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
