package com.srini.drip

import android.app.Application
import android.content.Context
import com.srini.drip.audio.SoundFx
import com.srini.drip.data.DailyRepository
import com.srini.drip.data.ProgressStore
import com.srini.drip.data.SettingsStore
import com.srini.drip.data.StatsStore
import com.srini.drip.data.db.DripDatabase
import com.srini.drip.update.AppUpdater
import com.srini.drip.update.createUpdater
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.time.LocalDate

/** Application: owns the app-wide singletons (simple manual dependency injection). */
class DripApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

class AppContainer(context: Context) {
    private val app = context.applicationContext
    private val database: DripDatabase by lazy { DripDatabase.create(app) }

    val daily: DailyRepository by lazy { DailyRepository(database.dailyDao()) }
    val stats = StatsStore(app)
    val progress = ProgressStore(app)
    val settings = SettingsStore(app)
    val sound: SoundFx by lazy { SoundFx() }

    /** Over-the-air updater: present only in the Beta build (null in the Play build). */
    val updater: AppUpdater? by lazy { createUpdater(app) }

    /** Today's local date, re-checked every 20 s so screens roll over at midnight and after time-zone changes. */
    val today: Flow<LocalDate> = flow {
        while (true) {
            emit(LocalDate.now())
            delay(20_000)
        }
    }.distinctUntilChanged()

    private val _resets = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Fires after "Reset all data" so open games start over too. */
    val resets: SharedFlow<Unit> = _resets

    suspend fun resetAllData() {
        daily.deleteAll()
        stats.clear()
        progress.clearAll()
        _resets.emit(Unit)
    }
}
