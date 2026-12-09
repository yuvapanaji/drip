package com.srini.drip.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** A fun little pop-up: "Combo x3!", "5-day streak!", "New paints: Ocean". */
data class FunToast(
    val id: Long,
    val title: String,
    val subtitle: String? = null,
    val mood: BuddyMood = BuddyMood.HAPPY,
    val color: Color = Color(0xFFFFC83D),
)

/** Queue of fun pop-ups, shown one at a time at the top of the screen. */
@Stable
class Toaster {
    private val queue = mutableStateListOf<FunToast>()
    var current by mutableStateOf<FunToast?>(null)
        private set
    private var nextId = 1L

    fun show(title: String, subtitle: String? = null, mood: BuddyMood = BuddyMood.HAPPY, color: Color = Color(0xFFFFC83D)) {
        val t = FunToast(nextId++, title, subtitle, mood, color)
        if (current == null) current = t else if (queue.size < 4) queue += t
    }

    fun dismiss() {
        current = if (queue.isEmpty()) null else queue.removeAt(0)
    }
}

val LocalToaster = staticCompositionLocalOf { Toaster() }

/** Draws the current pop-up. Place once, on top of everything. */
@Composable
fun BoxScope.ToastHost(toaster: Toaster) {
    val toast = toaster.current
    LaunchedEffect(toast?.id) {
        if (toast != null) {
            delay(2600)
            toaster.dismiss()
        }
    }
    AnimatedVisibility(
        visible = toast != null,
        enter = slideInVertically(spring(dampingRatio = 0.6f, stiffness = 380f)) { -it * 2 } + fadeIn() +
            scaleIn(spring(dampingRatio = 0.5f), initialScale = 0.8f),
        exit = slideOutVertically(tween(220)) { -it * 2 } + fadeOut(tween(200)),
        modifier = Modifier
            .align(Alignment.TopCenter)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(top = 10.dp, start = 16.dp, end = 16.dp),
    ) {
        val shown = toaster.current ?: return@AnimatedVisibility
        Row(
            Modifier
                .widthIn(max = 460.dp)
                .shadow(14.dp, RoundedCornerShape(50))
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surface)
                .clickable { toaster.dismiss() }
                .padding(start = 8.dp, end = 22.dp, top = 8.dp, bottom = 8.dp)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DripBuddy(shown.color, shown.mood, 44.dp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(shown.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                shown.subtitle?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                }
            }
        }
    }
}
