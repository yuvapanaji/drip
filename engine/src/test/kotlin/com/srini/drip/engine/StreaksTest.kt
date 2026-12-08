package com.srini.drip.engine

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StreaksTest {
    private val today = LocalDate.of(2026, 12, 8)
    private fun days(vararg back: Long) = back.map { today.minusDays(it) }

    @Test fun empty() = assertEquals(Streaks.Result(0, 0), Streaks.compute(emptyList(), today))

    @Test fun includesToday() = assertEquals(Streaks.Result(3, 3), Streaks.compute(days(0, 1, 2), today))

    @Test fun aliveUntilTodayEnds() = assertEquals(Streaks.Result(2, 2), Streaks.compute(days(1, 2), today))

    @Test fun brokenStreak() = assertEquals(Streaks.Result(0, 4), Streaks.compute(days(2, 3, 4, 5, 9), today))

    @Test fun longestInThePast() = assertEquals(Streaks.Result(1, 5), Streaks.compute(days(0, 10, 11, 12, 13, 14), today))

    @Test fun acrossMonthAndYear() {
        val d = listOf(LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 2))
        assertEquals(Streaks.Result(3, 3), Streaks.compute(d, LocalDate.of(2027, 1, 2)))
    }

    @Test fun duplicatesIgnored() = assertEquals(Streaks.Result(2, 2), Streaks.compute(days(0, 0, 1), today))
}
