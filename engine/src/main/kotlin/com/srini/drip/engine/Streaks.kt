package com.srini.drip.engine

import java.time.LocalDate

/** Daily streaks, from the local dates on which a Daily Run was finished. */
object Streaks {

    data class Result(val current: Int, val longest: Int)

    /**
     * [current] counts back from today (or from yesterday if today isn't finished yet, so the streak stays
     * alive until the day ends). [longest] is the longest run of consecutive dates ever.
     */
    fun compute(finishedDates: Collection<LocalDate>, today: LocalDate): Result {
        if (finishedDates.isEmpty()) return Result(0, 0)
        val days = finishedDates.toSortedSet()

        var longest = 0
        var run = 0
        var prev: LocalDate? = null
        for (d in days) {
            run = if (prev != null && prev.plusDays(1) == d) run + 1 else 1
            if (run > longest) longest = run
            prev = d
        }

        var cursor = if (today in days) today else today.minusDays(1)
        var current = 0
        while (cursor in days) {
            current++
            cursor = cursor.minusDays(1)
        }
        return Result(current, longest)
    }
}
