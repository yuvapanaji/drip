package com.srini.drip.ui

import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The window size class of the current activity (phone, foldable, tablet; portrait or landscape). */
val LocalWindowSizeClass = compositionLocalOf<WindowSizeClass?> { null }

/** Menus never stretch wider than this, so they stay readable on tablets and unfolded foldables. */
val MenuMaxWidth: Dp = 560.dp

/**
 * Side-by-side game layout (glass left, controls right) when the window is wider than tall and either short
 * (phone in landscape) or wide (tablet/foldable in landscape).
 */
fun useSideBySide(size: WindowSizeClass?, widthDp: Dp, heightDp: Dp): Boolean {
    if (widthDp <= heightDp) return false
    if (size == null) return true
    return size.heightSizeClass == WindowHeightSizeClass.Compact ||
        size.widthSizeClass != WindowWidthSizeClass.Compact
}
