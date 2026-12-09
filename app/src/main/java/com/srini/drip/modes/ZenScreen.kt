package com.srini.drip.modes

import androidx.activity.compose.BackHandler
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.srini.drip.DripApp
import com.srini.drip.engine.Scoring
import com.srini.drip.game.GameFeel
import com.srini.drip.game.GameStage
import com.srini.drip.game.GameTopBar
import com.srini.drip.game.Outcome
import com.srini.drip.game.ResultCard
import com.srini.drip.game.RollingTitle
import com.srini.drip.game.dailyWord
import com.srini.drip.game.moodFor
import com.srini.drip.ui.components.DripIcons
import com.srini.drip.ui.components.RoundIconButton

@Composable
fun ZenScreen(onHome: () -> Unit, viewModel: ZenViewModel = viewModel(factory = ZenViewModel.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sound = (LocalContext.current.applicationContext as DripApp).container.sound
    BackHandler(onBack = onHome)

    val result = state.result
    val lastResult = remember { mutableStateOf<ZenResult?>(null) }
    if (result != null) lastResult.value = result

    GameStage(
        target = result?.target ?: state.target,
        drops = state.drops,
        change = state.change,
        pigments = state.target.palette.paints,
        mixing = state.isMixing,
        outcome = result?.let { Outcome(it.key, it.match, it.match >= 80.0) },
        assist = true, // Zen always shows the live match and hints.
        feel = GameFeel(state.settings.sound, state.settings.haptics, state.settings.slosh),
        sound = sound,
        onDrop = viewModel::addDrop,
        onUndo = viewModel::undo,
        onEmpty = viewModel::empty,
        onDone = viewModel::done,
        topBar = { content ->
            GameTopBar(
                content = content,
                onBack = onHome,
                title = {
                    RollingTitle(state.target.name, content)
                    Text(
                        "Zen · ${state.mixedThisSession} mixed · no score, no rush",
                        style = MaterialTheme.typography.bodySmall,
                        color = content,
                    )
                },
                trailing = {
                    RoundIconButton(DripIcons.ChevronRight, "Skip to another color", content, viewModel::next, size = 48.dp, enabled = state.isMixing)
                },
            )
        },
        card = { rm ->
            (result ?: lastResult.value)?.let { r ->
                ResultCard(
                    headline = dailyWord(r.match),
                    mix = r.mix,
                    target = r.target,
                    match = r.match,
                    chips = emptyList(),
                    note = null,
                    dropsUsed = r.dropsUsed,
                    thrifty = Scoring.earnsThriftyBonus(r.match, r.dropsUsed, r.target.recipe.totalDrops),
                    buttonText = "Next color",
                    reduceMotion = rm,
                    onContinue = viewModel::next,
                    mood = moodFor(r.match, r.match >= 80.0),
                    autoAdvanceMillis = null, // Zen never hurries you: tap to go on
                )
            }
        },
    )
}
