package com.srini.drip.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HintsTest {
    private fun target(r: Recipe) = Target(r, PaintMixer.mix(r))
    private val basic = Pigment.BASIC

    @Test fun suggestsAStartingColor() =
        assertEquals(Hint.StartWith(Pigment.BLUE), Hints.hint(emptyList(), target(Recipe(blue = 3, white = 1)), basic))

    @Test fun greenNeedsBlue() =
        assertEquals(Hint.MoreOf(Pigment.BLUE), Hints.hint(listOf(Pigment.YELLOW, Pigment.YELLOW), target(Recipe(yellow = 1, blue = 1)), basic))

    @Test fun pastelIsTooDark() =
        assertEquals(Hint.TooDark, Hints.hint(listOf(Pigment.RED), target(Recipe(red = 1, white = 3)), basic))

    @Test fun tooMuchOfSomething() {
        val h = Hints.hint(listOf(Pigment.RED, Pigment.YELLOW, Pigment.YELLOW, Pigment.YELLOW), target(Recipe(red = 1, yellow = 1)), basic)
        assertTrue("$h", h == Hint.MoreOf(Pigment.RED) || h == Hint.TooMuch(Pigment.YELLOW))
    }

    @Test fun exactIsClose() =
        assertEquals(Hint.SoClose, Hints.hint(listOf(Pigment.RED, Pigment.YELLOW), target(Recipe(red = 1, yellow = 1)), basic))

    @Test fun hintNeverSuggestsUnavailableBlack() {
        val t = target(Recipe(blue = 2, black = 1))
        val h = Hints.hint(listOf(Pigment.BLUE), t, basic)
        assertTrue("$h", h != Hint.MoreOf(Pigment.BLACK))
    }
}
