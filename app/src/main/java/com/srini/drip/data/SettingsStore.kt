package com.srini.drip.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class Settings(
    val sound: Boolean = true,
    val haptics: Boolean = true,
    val slosh: Boolean = true,
    val assist: Boolean = false,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val onboardingDone: Boolean = false,
    /** Daily reminder notification (off until the player turns it on). */
    val reminders: Boolean = false,
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val SOUND = booleanPreferencesKey("sound")
        val HAPTICS = booleanPreferencesKey("haptics")
        val SLOSH = booleanPreferencesKey("slosh")
        val ASSIST = booleanPreferencesKey("assist")
        val THEME = stringPreferencesKey("theme")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val REMINDERS = booleanPreferencesKey("reminders")
    }

    val settings: Flow<Settings> = context.settingsDataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p ->
            Settings(
                sound = p[Keys.SOUND] ?: true,
                haptics = p[Keys.HAPTICS] ?: true,
                slosh = p[Keys.SLOSH] ?: true,
                assist = p[Keys.ASSIST] ?: false,
                theme = p[Keys.THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
                onboardingDone = p[Keys.ONBOARDING_DONE] ?: false,
                reminders = p[Keys.REMINDERS] ?: false,
            )
        }

    suspend fun setSound(on: Boolean) = context.settingsDataStore.edit { it[Keys.SOUND] = on }
    suspend fun setHaptics(on: Boolean) = context.settingsDataStore.edit { it[Keys.HAPTICS] = on }
    suspend fun setSlosh(on: Boolean) = context.settingsDataStore.edit { it[Keys.SLOSH] = on }
    suspend fun setAssist(on: Boolean) = context.settingsDataStore.edit { it[Keys.ASSIST] = on }
    suspend fun setTheme(mode: ThemeMode) = context.settingsDataStore.edit { it[Keys.THEME] = mode.name }
    suspend fun setReminders(on: Boolean) = context.settingsDataStore.edit { it[Keys.REMINDERS] = on }
    suspend fun setOnboardingDone(done: Boolean) = context.settingsDataStore.edit { it[Keys.ONBOARDING_DONE] = done }
}
