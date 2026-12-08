package com.srini.drip.update

import android.content.Context
import com.srini.drip.BuildConfig

/** The Beta build updates itself from the latest GitHub Release of yuvapanaji/drip. */
fun createUpdater(context: Context): AppUpdater? =
    if (BuildConfig.UPDATE_BASE_URL.isBlank()) null else GithubUpdater(context.applicationContext, BuildConfig.UPDATE_BASE_URL)
