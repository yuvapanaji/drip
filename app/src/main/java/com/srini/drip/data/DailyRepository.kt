package com.srini.drip.data

import com.srini.drip.data.db.DailyDao
import com.srini.drip.data.db.DailyRecord
import com.srini.drip.engine.DailyRun
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.Locale

/** Daily Run history. Only the best finished run of each day counts. */
class DailyRepository(private val dao: DailyDao) {

    fun observeAll(): Flow<List<DailyRecord>> = dao.observeAll()

    fun observe(date: LocalDate): Flow<DailyRecord?> = dao.observe(date.toString())

    suspend fun get(date: LocalDate): DailyRecord? = dao.get(date.toString())

    /** Called when a new attempt submits its first target. */
    suspend fun countAttempt(date: LocalDate) {
        val r = dao.get(date.toString()) ?: DailyRecord(date = date.toString())
        dao.upsert(r.copy(attempts = r.attempts + 1))
    }

    /** Called when a run is finished. Returns true if it is the new best for that day. */
    suspend fun recordFinishedRun(run: DailyRun): Boolean {
        val key = run.date.toString()
        val r = dao.get(key) ?: DailyRecord(date = key, attempts = 1)
        val isBest = !r.completed || run.displayScore > r.bestScore
        if (isBest) {
            dao.upsert(
                r.copy(
                    bestScore = run.displayScore,
                    bestMixColor = run.bestMix?.toArgb() ?: 0,
                    perTargetMatches = run.results.joinToString(",") { String.format(Locale.ROOT, "%.1f", it.match) },
                    completed = true,
                    assisted = run.assisted,
                    attempts = maxOf(r.attempts, 1),
                ),
            )
        }
        return isBest
    }

    suspend fun deleteAll() = dao.deleteAll()
}
