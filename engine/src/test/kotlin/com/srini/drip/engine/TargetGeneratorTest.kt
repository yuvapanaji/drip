package com.srini.drip.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TargetGeneratorTest {

    private val someDays: List<LocalDate> =
        (0L until 400L).map { LocalDate.of(2026, 1, 1).plusDays(it) }

    @Test fun dailySeedIsTheDateAsNumber() {
        assertEquals(20261208L, DailyTargets.seedFor(LocalDate.of(2026, 12, 8)))
        assertEquals(20270101L, DailyTargets.seedFor(LocalDate.of(2027, 1, 1)))
    }

    @Test fun sameSeedAlwaysGivesSameTargets() {
        val day = LocalDate.of(2026, 12, 8)
        assertEquals(DailyTargets.forDate(day), DailyTargets.forDate(day))

        val a = TargetGenerator(42L)
        val b = TargetGenerator(42L)
        repeat(50) { r ->
            val rules = EndlessTargets.rulesFor(r + 1)
            assertEquals(a.next(rules), b.next(rules))
        }
    }

    /** Pins today's puzzle so an accidental change to the generator is caught. */
    @Test fun dailyTargetsAreStableAcrossVersions() {
        val recipes = DailyTargets.forDate(LocalDate.of(2026, 12, 8)).map { it.recipe.encode() }
        assertEquals(
            listOf(
                "R1Y4B0W0K0", "R0Y3B1W1K0", "R2Y3B0W1K0", "R0Y3B4W2K0",
                "R0Y0B2W1K0", "R0Y2B3W0K0", "R1Y0B1W2K0", "R0Y0B4W3K0",
            ),
            recipes,
        )
    }

    @Test fun differentDaysGiveDifferentTargets() {
        assertNotEquals(
            DailyTargets.forDate(LocalDate.of(2026, 12, 8)),
            DailyTargets.forDate(LocalDate.of(2026, 12, 9)),
        )
    }

    @Test fun everyDailyTargetIsMakeableAndFair() {
        someDays.forEach { day ->
            val targets = DailyTargets.forDate(day)
            assertEquals(8, targets.size)
            targets.forEachIndexed { i, t -> assertMakeable(t, DailyTargets.RULES, "$day #$i") }
            targets.zipWithNext().forEach { (prev, next) ->
                assertTrue(
                    "$day: consecutive targets too similar",
                    ColorScience.deltaE2000(prev.lab, next.lab) >= TargetGenerator.MIN_DISTANCE_FROM_PREVIOUS,
                )
            }
            assertTrue("daily never uses black", targets.none { it.recipe.black > 0 })
        }
    }

    @Test fun everyEndlessTargetIsMakeable() {
        for (seed in 1L..60L) {
            val gen = TargetGenerator(seed * 7919)
            for (round in 1..40) {
                val rules = EndlessTargets.rulesFor(round)
                val t = gen.next(rules)
                assertMakeable(t, rules, "seed $seed round $round")
                if (round < EndlessTargets.BLACK_UNLOCK_ROUND) assertEquals(0, t.recipe.black)
            }
        }
    }

    @Test fun blackAppearsAfterUnlock() {
        var sawBlack = false
        for (seed in 1L..30L) {
            val gen = TargetGenerator(seed)
            for (round in 1..40) if (gen.next(EndlessTargets.rulesFor(round)).recipe.black > 0) sawBlack = true
        }
        assertTrue(sawBlack)
    }

    @Test fun endlessTargetsAreDeterministicAndFair() {
        var previous: Lab? = null
        for (i in 0 until 60) {
            val round = 1 + i / 2
            val t = EndlessTargets.target(seed = 123L, index = i, round = round, previous = previous)
            assertEquals(t, EndlessTargets.target(123L, i, round, previous))
            assertMakeable(t, EndlessTargets.rulesFor(round), "index $i")
            previous?.let { assertTrue(ColorScience.deltaE2000(it, t.lab) >= TargetGenerator.MIN_DISTANCE_FROM_PREVIOUS) }
            previous = t.lab
        }
    }

    @Test fun recipeEncodingRoundTrips() {
        val r = Recipe(red = 2, yellow = 0, blue = 11, white = 1, black = 3)
        assertEquals(r, Recipe.decode(r.encode()))
        assertEquals(Recipe(red = 1, yellow = 1), Recipe(red = 4, yellow = 4).reduced())
        assertEquals(Recipe(red = 2, white = 3), Recipe(red = 2, white = 3).reduced())
    }

    private fun assertMakeable(t: Target, rules: TargetRules, label: String) {
        val r = t.recipe
        assertTrue("$label: drops ${r.totalDrops}", r.totalDrops in 2..rules.maxDrops)
        assertTrue("$label: fits the glass", r.totalDrops <= PaintMixer.MAX_DROPS)
        assertTrue("$label: at least 2 colors", r.colorCount >= 2)
        assertEquals("$label: recipe stored reduced", r, r.reduced())
        assertFalse("$label: muddy ${t.lab}", TargetGenerator.isMuddy(t.lab))

        // A player tapping exactly the recipe's drops, in any order, reproduces the target: 100%.
        val drops = r.toDrops().reversed()
        assertEquals(label, t.color, PaintMixer.mix(drops))
        assertEquals(label, 100.0, ColorScience.matchPercent(PaintMixer.mix(drops), t.color), 0.0)
    }
}
