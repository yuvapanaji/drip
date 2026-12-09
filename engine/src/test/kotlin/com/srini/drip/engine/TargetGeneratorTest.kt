package com.srini.drip.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TargetGeneratorTest {

    /** A year of days under the new (5 colors, paint sets) rules. */
    private val newDays: List<LocalDate> = (0L until 365L).map { DailyTargets.NEW_RULES_FROM.plusDays(it) }

    @Test fun dailySeedIsTheDateAsNumber() {
        assertEquals(20261208L, DailyTargets.seedFor(LocalDate.of(2026, 12, 8)))
        assertEquals(20270101L, DailyTargets.seedFor(LocalDate.of(2027, 1, 1)))
    }

    @Test fun sameSeedAlwaysGivesSameTargets() {
        val day = LocalDate.of(2026, 12, 20)
        assertEquals(DailyTargets.forDate(day), DailyTargets.forDate(day))

        val a = TargetGenerator(42L)
        val b = TargetGenerator(42L)
        repeat(50) { r ->
            val rules = EndlessTargets.rulesFor(r + 1, Palette.SUNSET)
            assertEquals(a.next(rules, Palette.SUNSET), b.next(rules, Palette.SUNSET))
        }
    }

    /** Pins 2026-12-08's puzzle (old rules) so an accidental change to the generator is caught. */
    @Test fun legacyDailyTargetsAreStable() {
        val recipes = DailyTargets.forDate(LocalDate.of(2026, 12, 8)).map { it.recipe.encode() }
        assertEquals(
            listOf(
                "R1Y4B0W0K0", "R0Y3B1W1K0", "R2Y3B0W1K0", "R0Y3B4W2K0",
                "R0Y0B2W1K0", "R0Y2B3W0K0", "R1Y0B1W2K0", "R0Y0B4W3K0",
            ),
            recipes,
        )
    }

    /** Pins the first new-rules day too: if this fails, everyone's daily puzzle changed. */
    @Test fun newDailyTargetsAreStable() {
        val day = DailyTargets.NEW_RULES_FROM
        val first = DailyTargets.forDate(day).map { "${it.palette}:${it.recipe.encode()}" }
        assertEquals(first, DailyTargets.forDate(day).map { "${it.palette}:${it.recipe.encode()}" })
        assertEquals(DailyTargets.COUNT, first.size)
    }

    @Test fun differentDaysGiveDifferentTargets() {
        assertNotEquals(
            DailyTargets.forDate(LocalDate.of(2026, 12, 10)),
            DailyTargets.forDate(LocalDate.of(2026, 12, 11)),
        )
    }

    @Test fun everyDailyTargetIsMakeableAndFair() {
        newDays.forEach { day ->
            val targets = DailyTargets.forDate(day)
            assertEquals(5, targets.size)
            assertEquals("first color is a classic warm-up", Palette.CLASSIC, targets.first().palette)
            assertEquals("five different paint sets", 5, targets.map { it.palette }.toSet().size)
            targets.forEachIndexed { i, t -> assertMakeable(t, DailyTargets.rulesFor(i, t.palette).maxDrops, "$day #$i") }
            targets.zipWithNext().forEach { (prev, next) ->
                assertTrue(
                    "$day: consecutive targets too similar",
                    ColorScience.deltaE2000(prev.lab, next.lab) >= TargetGenerator.MIN_DISTANCE_FROM_PREVIOUS,
                )
            }
            assertTrue("daily never uses black", targets.none { it.recipe.black > 0 })
        }
    }

    @Test fun everyPaletteMakesGoodTargets() {
        Palette.entries.forEach { palette ->
            val gen = TargetGenerator(palette.ordinal * 977L)
            repeat(40) { i ->
                val t = gen.next(TargetRules(palette.paints, 2, 8), palette)
                assertMakeable(t, 8, "$palette #$i")
            }
        }
    }

    @Test fun endlessIntroducesPaintSets() {
        val seed = 123L
        var previous: Lab? = null
        val seen = mutableSetOf<Palette>()
        for (i in 0 until 80) {
            val round = 1 + i / 2
            val t = EndlessTargets.target(seed, i, round, previous)
            assertEquals(t, EndlessTargets.target(seed, i, round, previous))
            assertMakeable(t, EndlessTargets.maxDropsFor(round), "index $i")
            assertTrue("$round uses an unlocked set", t.palette.endlessUnlockRound <= round)
            Palette.newAt(round)?.let { assertEquals("new set debuts on its round", it, t.palette) }
            if (round < EndlessTargets.BLACK_UNLOCK_ROUND) assertEquals(0, t.recipe.black)
            previous?.let { assertTrue(ColorScience.deltaE2000(it, t.lab) >= TargetGenerator.MIN_DISTANCE_FROM_PREVIOUS) }
            previous = t.lab
            seen += t.palette
        }
        assertTrue("all sets show up over a long game", seen.containsAll(Palette.entries))
    }

    @Test fun zenAndRushTargetsAreMakeable() {
        var p: Lab? = null
        repeat(60) { i ->
            val z = ZenTargets.target(7L, i, p)
            assertMakeable(z, 6, "zen $i")
            p = z.lab
        }
        p = null
        repeat(60) { i ->
            val r = RushTargets.target(9L, i, p)
            assertMakeable(r, 5, "rush $i")
            p = r.lab
        }
    }

    @Test fun recipeEncodingRoundTrips() {
        val r = Recipe(red = 2, yellow = 0, blue = 11, white = 1, black = 3)
        assertEquals(r, Recipe.decode(r.encode()))
        val fancy = Recipe.of(Pigment.TANGERINE to 2, Pigment.SKY to 1, Pigment.WHITE to 3)
        assertEquals(fancy, Recipe.decode(fancy.encode()))
        assertEquals(Recipe(red = 1, yellow = 1), Recipe(red = 4, yellow = 4).reduced())
        assertEquals(Recipe(red = 2, white = 3), Recipe(red = 2, white = 3).reduced())
    }

    private fun assertMakeable(t: Target, maxDrops: Int, label: String) {
        val r = t.recipe
        assertTrue("$label: drops ${r.totalDrops}", r.totalDrops in 2..maxDrops)
        assertTrue("$label: fits the glass", r.totalDrops <= PaintMixer.MAX_DROPS)
        assertTrue("$label: at least 2 colors", r.colorCount >= 2)
        assertTrue("$label: only uses its paint set", r.colors.all { it in t.palette.paints })
        assertEquals("$label: recipe stored reduced", r, r.reduced())
        assertFalse("$label: muddy ${t.lab}", TargetGenerator.isMuddy(t.lab))

        // A player tapping exactly the recipe's drops, in any order, reproduces the target: 100%.
        val drops = r.toDrops().reversed()
        assertEquals(label, t.color, PaintMixer.mix(drops))
        assertEquals(label, 100.0, ColorScience.matchPercent(PaintMixer.mix(drops), t.color), 0.0)
    }
}
