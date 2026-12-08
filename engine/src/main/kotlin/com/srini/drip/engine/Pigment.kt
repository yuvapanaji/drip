package com.srini.drip.engine

/** The paint drops a player can add. Order matters: it is the display order everywhere. */
enum class Pigment(val code: Char) {
    RED('R'),
    YELLOW('Y'),
    BLUE('B'),
    WHITE('W'),
    BLACK('K');

    companion object {
        val BASIC: List<Pigment> = listOf(RED, YELLOW, BLUE, WHITE)
        val ALL: List<Pigment> = entries.toList()

        fun fromCode(c: Char): Pigment =
            entries.firstOrNull { it.code == c } ?: throw IllegalArgumentException("Unknown pigment '$c'")
    }
}
