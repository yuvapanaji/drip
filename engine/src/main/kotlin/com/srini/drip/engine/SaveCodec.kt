package com.srini.drip.engine

import java.time.LocalDate
import java.util.Locale

/**
 * Turns games in progress into short strings (and back) so closing the app never loses a run.
 * Format is versioned ("v1|…"); anything unreadable decodes to null and the game simply starts fresh.
 */
object SaveCodec {

    private fun dropsToString(drops: List<Pigment>) = drops.joinToString("") { it.code.toString() }
    private fun dropsFromString(s: String) = s.map { Pigment.fromCode(it) }

    // Daily: v1|date|attempt|drops|match,used,argb,assisted;…
    fun encodeDaily(run: DailyRun, drops: List<Pigment>): String {
        val results = run.results.joinToString(";") { r ->
            String.format(Locale.ROOT, "%.1f,%d,%d,%d", r.match, r.dropsUsed, r.mix.toArgb(), if (r.assisted) 1 else 0)
        }
        return "v1|${run.date}|${run.attempt}|${dropsToString(drops)}|$results"
    }

    fun decodeDaily(s: String): Pair<DailyRun, List<Pigment>>? = runCatching {
        val parts = s.split("|")
        require(parts.size == 5 && parts[0] == "v1")
        val date = LocalDate.parse(parts[1])
        val base = DailyRun.start(date, parts[2].toInt())
        val results = if (parts[4].isEmpty()) emptyList() else parts[4].split(";").mapIndexed { i, r ->
            val f = r.split(",")
            DailyTargetResult(
                index = i,
                target = base.targets[i],
                mix = Rgb.fromArgb(f[2].toInt()),
                dropsUsed = f[1].toInt(),
                match = f[0].toDouble(),
                assisted = f[3] == "1",
            )
        }
        require(results.size <= base.targets.size)
        base.copy(results = results) to dropsFromString(parts[3])
    }.getOrNull()

    // Endless: v1|seed|round|index|lives|score|cleared|dropsUsed|targetRecipe|drops
    fun encodeEndless(game: EndlessGame, drops: List<Pigment>): String = listOf(
        "v1", game.seed, game.round, game.targetIndex, game.lives, game.score, game.roundsCleared,
        game.dropsUsed, game.target.recipe.encode(), dropsToString(drops),
    ).joinToString("|")

    fun decodeEndless(s: String): Pair<EndlessGame, List<Pigment>>? = runCatching {
        val p = s.split("|")
        require(p.size == 10 && p[0] == "v1")
        val recipe = Recipe.decode(p[8])
        require(!recipe.isEmpty)
        val game = EndlessGame(
            seed = p[1].toLong(),
            round = p[2].toInt(),
            targetIndex = p[3].toInt(),
            target = Target(recipe, PaintMixer.mix(recipe)),
            lives = p[4].toInt(),
            score = p[5].toInt(),
            roundsCleared = p[6].toInt(),
            dropsUsed = p[7].toInt(),
        )
        require(!game.isOver)
        game to dropsFromString(p[9])
    }.getOrNull()
}
