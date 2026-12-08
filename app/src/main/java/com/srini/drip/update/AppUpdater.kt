package com.srini.drip.update

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

/** What the in-app updater is doing. Only the Beta build has an updater; the Play build has none. */
sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val versionName: String, val notes: String) : UpdateState
    data class Downloading(val versionName: String, val progress: Float) : UpdateState
    /** Android asks once: "Allow Drip Beta to install apps?" */
    data class NeedsPermission(val versionName: String) : UpdateState
    data class Failed(val message: String) : UpdateState
}

/** Over-the-air updates (Beta build only). */
interface AppUpdater {
    val state: StateFlow<UpdateState>

    /** Looks for a newer version. Without [force] it checks at most every 30 minutes. */
    fun check(force: Boolean = false)

    /** Downloads the new version (if needed), checks it, and opens Android's install screen. */
    fun install(activity: Activity)
}

/** Description of a published update, from update.json next to the APK in the latest GitHub Release. */
data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val notes: String,
    val apkUrl: String,
    val sha256: String,
) {
    fun isNewerThan(installedVersionCode: Int): Boolean = versionCode > installedVersionCode
}
