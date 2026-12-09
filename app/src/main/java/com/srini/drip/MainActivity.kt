package com.srini.drip

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.srini.drip.data.Settings
import com.srini.drip.data.ThemeMode
import com.srini.drip.nav.DripNav
import com.srini.drip.ui.LocalWindowSizeClass
import com.srini.drip.ui.components.LocalToaster
import com.srini.drip.ui.components.ToastHost
import com.srini.drip.ui.components.Toaster
import com.srini.drip.ui.theme.DripTheme

/** The only activity. Everything on screen is Jetpack Compose. */
class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as DripApp).container
        setContent {
            val settings: Settings? by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
            val s = settings
            val dark = when (s?.theme) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                else -> isSystemInDarkTheme()
            }
            DripTheme(darkTheme = dark) {
                val toaster = remember { Toaster() }
                CompositionLocalProvider(
                    LocalWindowSizeClass provides calculateWindowSizeClass(this),
                    LocalToaster provides toaster,
                ) {
                    Box(Modifier.fillMaxSize()) {
                        if (s == null) {
                            // Settings load in a few milliseconds; show plain paper meanwhile (no onboarding flash).
                            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                        } else {
                            DripNav(startWithOnboarding = !s.onboardingDone)
                        }
                        // Fun pop-ups (streaks, combos, new bests) float above every screen.
                        ToastHost(toaster)
                    }
                }
            }
        }
    }
}
