package com.srini.drip.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat

/** Makes the status/navigation bar icons dark or light so they stay readable over the current background. */
@Composable
fun SystemBarsAppearance(darkIcons: Boolean) {
    val activity = LocalActivity.current ?: return
    SideEffect {
        val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        controller.isAppearanceLightStatusBars = darkIcons
        controller.isAppearanceLightNavigationBars = darkIcons
    }
}
