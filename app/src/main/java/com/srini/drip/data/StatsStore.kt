package com.srini.drip.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.statsDataStore: DataStore<Preferences> by preferencesDataStore(name = "stats")

/** Lifetime stats kept in DataStore (file: files/datastore/stats.preferences_pb). */
class StatsStore(private val context: Context) {

    private object Keys {
        val ENDLESS_BEST = intPreferencesKey("endless_best")
        val TOTAL_DROPS = longPreferencesKey("total_drops")
        val RUSH_BEST = intPreferencesKey("rush_best")
        val QUIZ_BEST = intPreferencesKey("quiz_best")
        val ZEN_MIXED = intPreferencesKey("zen_mixed")
    }

    private val data: Flow<Preferences> = context.statsDataStore.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val endlessBest: Flow<Int> = data.map { it[Keys.ENDLESS_BEST] ?: 0 }
    val totalDrops: Flow<Long> = data.map { it[Keys.TOTAL_DROPS] ?: 0L }
    val rushBest: Flow<Int> = data.map { it[Keys.RUSH_BEST] ?: 0 }
    val quizBest: Flow<Int> = data.map { it[Keys.QUIZ_BEST] ?: 0 }
    val zenMixed: Flow<Int> = data.map { it[Keys.ZEN_MIXED] ?: 0 }

    /** Saves a Rush score; returns true if it beat the old best. */
    suspend fun recordRush(score: Int, dropsUsed: Int): Boolean {
        var best = false
        context.statsDataStore.edit { p ->
            if (score > (p[Keys.RUSH_BEST] ?: 0)) { p[Keys.RUSH_BEST] = score; best = true }
            p[Keys.TOTAL_DROPS] = (p[Keys.TOTAL_DROPS] ?: 0L) + dropsUsed
        }
        return best
    }

    /** Saves a Quiz score (correct answers); returns true if it beat the old best. */
    suspend fun recordQuiz(score: Int): Boolean {
        var best = false
        context.statsDataStore.edit { p ->
            if (score > (p[Keys.QUIZ_BEST] ?: 0)) { p[Keys.QUIZ_BEST] = score; best = true }
        }
        return best
    }

    suspend fun recordZen(dropsUsed: Int) {
        context.statsDataStore.edit { p ->
            p[Keys.ZEN_MIXED] = (p[Keys.ZEN_MIXED] ?: 0) + 1
            p[Keys.TOTAL_DROPS] = (p[Keys.TOTAL_DROPS] ?: 0L) + dropsUsed
        }
    }

    /** Called after every Endless round, so nothing is lost if the app is closed mid-game. */
    suspend fun recordEndlessRound(scoreSoFar: Int, dropsUsed: Int) {
        context.statsDataStore.edit { p ->
            if (scoreSoFar > (p[Keys.ENDLESS_BEST] ?: 0)) p[Keys.ENDLESS_BEST] = scoreSoFar
            p[Keys.TOTAL_DROPS] = (p[Keys.TOTAL_DROPS] ?: 0L) + dropsUsed
        }
    }

    suspend fun addDrops(dropsUsed: Int) {
        context.statsDataStore.edit { p -> p[Keys.TOTAL_DROPS] = (p[Keys.TOTAL_DROPS] ?: 0L) + dropsUsed }
    }

    suspend fun clear() = context.statsDataStore.edit { it.clear() }
}
