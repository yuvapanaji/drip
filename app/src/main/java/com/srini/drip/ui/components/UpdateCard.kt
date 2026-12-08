package com.srini.drip.ui.components

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.srini.drip.update.AppUpdater
import com.srini.drip.update.UpdateState

/** Friendly "new version ready" card on Home (Beta build only). Slides in when there is something to do. */
@Composable
fun UpdateCard(updater: AppUpdater, modifier: Modifier = Modifier) {
    val state by updater.state.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val visible = state is UpdateState.Available || state is UpdateState.Downloading ||
        state is UpdateState.NeedsPermission || state is UpdateState.Failed
    val ink = MaterialTheme.colorScheme.onBackground
    val paper = MaterialTheme.colorScheme.background

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(spring(dampingRatio = 0.8f, stiffness = 300f)) + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(18.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(DripIcons.Sparkle, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        when (val s = state) {
                            is UpdateState.Failed -> "Update didn't finish"
                            is UpdateState.Downloading -> "Downloading ${s.versionName}"
                            else -> "New version ready"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = ink,
                    )
                    Text(
                        when (val s = state) {
                            is UpdateState.Available -> s.notes.ifBlank { s.versionName }
                            is UpdateState.NeedsPermission -> "Allow Drip Beta to install updates, then tap Update again."
                            is UpdateState.Failed -> s.message
                            is UpdateState.Downloading -> "${(s.progress * 100).toInt()}%"
                            else -> ""
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ink.copy(alpha = 0.7f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            when (val s = state) {
                is UpdateState.Downloading -> ProgressBar(s.progress)
                is UpdateState.Failed -> DripPill(
                    "Try again", container = ink, content = paper,
                    onClick = { updater.check(force = true) }, modifier = Modifier.fillMaxWidth(),
                )
                else -> DripPill(
                    "Update", icon = DripIcons.Sparkle, container = ink, content = paper,
                    onClick = { activity?.let { updater.install(it) } }, modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun ProgressBar(progress: Float) {
    val ink = MaterialTheme.colorScheme.onBackground
    val shown by animateFloatAsState(progress.coerceIn(0f, 1f), spring(stiffness = 200f), label = "progress")
    Box(
        Modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(50))
            .background(ink.copy(alpha = 0.12f)),
    ) {
        Box(
            Modifier
                .fillMaxWidth(shown.coerceAtLeast(0.03f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(ink),
        )
    }
}

/** Short status line for the Settings "Updates" row. */
fun updateStatusText(state: UpdateState, currentVersion: String): String = when (state) {
    UpdateState.Idle -> "Version $currentVersion · tap to check"
    UpdateState.Checking -> "Checking for updates…"
    UpdateState.UpToDate -> "Version $currentVersion · you're up to date"
    is UpdateState.Available -> "New version ready: ${state.versionName}. Tap to update."
    is UpdateState.Downloading -> "Downloading ${(state.progress * 100).toInt()}%"
    is UpdateState.NeedsPermission -> "Allow installs for Drip Beta, then tap again"
    is UpdateState.Failed -> state.message
}
