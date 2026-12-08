package com.srini.drip.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.srini.drip.engine.DailyRun
import com.srini.drip.engine.EndlessGame
import com.srini.drip.engine.Pigment
import com.srini.drip.engine.SaveCodec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.progressDataStore: DataStore<Preferences> by preferencesDataStore(name = "progress")

/** Games in progress, saved after every change so closing the app never loses a run. */
class ProgressStore(private val context: Context) {

    private object Keys {
        val DAILY = stringPreferencesKey("daily_run")
        val ENDLESS = stringPreferencesKey("endless_game")
    }

    private val data: Flow<Preferences> = context.progressDataStore.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val daily: Flow<Pair<DailyRun, List<Pigment>>?> = data.map { p -> p[Keys.DAILY]?.let(SaveCodec::decodeDaily) }
    val endless: Flow<Pair<EndlessGame, List<Pigment>>?> = data.map { p -> p[Keys.ENDLESS]?.let(SaveCodec::decodeEndless) }

    suspend fun loadDaily() = daily.first()
    suspend fun loadEndless() = endless.first()

    suspend fun saveDaily(run: DailyRun, drops: List<Pigment>) {
        val s = SaveCodec.encodeDaily(run, drops)
        context.progressDataStore.edit { it[Keys.DAILY] = s }
    }

    suspend fun saveEndless(game: EndlessGame, drops: List<Pigment>) {
        val s = SaveCodec.encodeEndless(game, drops)
        context.progressDataStore.edit { it[Keys.ENDLESS] = s }
    }

    suspend fun clearDaily() = context.progressDataStore.edit { it.remove(Keys.DAILY) }
    suspend fun clearEndless() = context.progressDataStore.edit { it.remove(Keys.ENDLESS) }
    suspend fun clearAll() = context.progressDataStore.edit { it.clear() }
}
