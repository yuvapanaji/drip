package com.srini.drip.nav

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.srini.drip.BuildConfig
import com.srini.drip.DripApp
import com.srini.drip.daily.DailyScreen
import com.srini.drip.debug.DebugMixScreen
import com.srini.drip.game.EndlessScreen
import com.srini.drip.history.HistoryScreen
import com.srini.drip.modes.QuizScreen
import com.srini.drip.modes.RushScreen
import com.srini.drip.modes.ZenScreen
import com.srini.drip.home.HomeScreen
import com.srini.drip.onboarding.OnboardingScreen
import com.srini.drip.settings.SettingsScreen
import kotlinx.coroutines.launch

enum class Screen { Onboarding, Home, Daily, Endless, Rush, Zen, Quiz, History, Settings, Debug }

private val GAMES = setOf(Screen.Daily, Screen.Endless, Screen.Rush, Screen.Zen, Screen.Quiz)

/**
 * A tiny back stack (no extra library): a list of screens kept across rotation and process death.
 * Games zoom in from Home; menus slide sideways.
 */
@Composable
fun DripNav(startWithOnboarding: Boolean) {
    val container = (LocalContext.current.applicationContext as DripApp).container
    val scope = rememberCoroutineScope()
    val stackState: MutableState<List<Screen>> = rememberSaveable(
        saver = Saver(save = { st -> st.value.map { it.name } }, restore = { names -> mutableStateOf(names.map(Screen::valueOf)) }),
    ) { mutableStateOf(listOf(if (startWithOnboarding) Screen.Onboarding else Screen.Home)) }
    var stack by stackState
    var forward by remember { mutableStateOf(true) }

    fun push(s: Screen) {
        forward = true
        stack = stack + s
    }
    fun pop() {
        if (stack.size > 1) {
            forward = false
            stack = stack.dropLast(1)
        }
    }
    fun replaceAll(s: Screen) {
        forward = true
        stack = listOf(s)
    }

    BackHandler(enabled = stack.size > 1) { pop() }

    AnimatedContent(
        targetState = stack.last(),
        transitionSpec = {
            val intoGame = targetState in GAMES
            val outOfGame = initialState in GAMES
            when {
                intoGame && forward -> (scaleIn(spring(dampingRatio = 0.8f, stiffness = 380f), initialScale = 0.9f) + fadeIn(tween(220))) togetherWith fadeOut(tween(180))
                outOfGame && !forward -> fadeIn(tween(260)) togetherWith (scaleOut(tween(220), targetScale = 0.92f) + fadeOut(tween(200)))
                forward -> (slideInHorizontally(spring(dampingRatio = 0.85f, stiffness = 400f)) { it / 3 } + fadeIn(tween(220))) togetherWith
                    (slideOutHorizontally(tween(220)) { -it / 6 } + fadeOut(tween(180)))
                else -> (slideInHorizontally(spring(dampingRatio = 0.85f, stiffness = 400f)) { -it / 3 } + fadeIn(tween(220))) togetherWith
                    (slideOutHorizontally(tween(220)) { it / 6 } + fadeOut(tween(180)))
            }
        },
        label = "nav",
    ) { screen ->
        when (screen) {
            Screen.Onboarding -> OnboardingScreen(onFinish = {
                scope.launch { container.settings.setOnboardingDone(true) }
                if (stack.size > 1) pop() else replaceAll(Screen.Home)
            })
            Screen.Home -> HomeScreen(
                onDaily = { push(Screen.Daily) },
                onEndless = { push(Screen.Endless) },
                onRush = { push(Screen.Rush) },
                onZen = { push(Screen.Zen) },
                onQuiz = { push(Screen.Quiz) },
                onHistory = { push(Screen.History) },
                onSettings = { push(Screen.Settings) },
                onDebug = if (BuildConfig.DEBUG) ({ push(Screen.Debug) }) else null,
            )
            Screen.Daily -> DailyScreen(onHome = ::pop)
            Screen.Endless -> EndlessScreen(onHome = ::pop)
            Screen.Rush -> RushScreen(onHome = ::pop)
            Screen.Zen -> ZenScreen(onHome = ::pop)
            Screen.Quiz -> QuizScreen(onHome = ::pop)
            Screen.History -> HistoryScreen(onBack = ::pop)
            Screen.Settings -> SettingsScreen(onBack = ::pop, onReplayIntro = { push(Screen.Onboarding) })
            Screen.Debug -> DebugMixScreen()
        }
    }
}
