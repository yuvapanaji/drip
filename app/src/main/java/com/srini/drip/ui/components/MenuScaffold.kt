package com.srini.drip.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.srini.drip.BuildConfig
import com.srini.drip.ui.MenuMaxWidth
import com.srini.drip.ui.SystemBarsAppearance

/** True when the menus are currently in dark (ink) mode. */
@Composable
fun menuIsDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/**
 * Paper/ink page used by every menu screen: safe-area padding, centered column with a max width
 * (tablets, foldables), vertical scrolling (small phones, huge fonts), and an optional back + title bar.
 */
@Composable
fun MenuScaffold(
    title: String?,
    onBack: (() -> Unit)?,
    actions: @Composable () -> Unit = {},
    centerVertically: Boolean = false,
    maxWidth: Dp = MenuMaxWidth,
    content: @Composable ColumnScope.() -> Unit,
) {
    val ink = MaterialTheme.colorScheme.onBackground
    SystemBarsAppearance(darkIcons = !menuIsDark())
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        val screenHeight = maxHeight
        Column(
            Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                // On tall screens (tablets) the content sits in the middle instead of hugging the top.
                .heightIn(min = if (centerVertically) screenHeight else 0.dp)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = if (centerVertically) Arrangement.Center else Arrangement.Top,
        ) {
            if (title != null || onBack != null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (onBack != null) {
                        RoundIconButton(DripIcons.Back, "Back", ink, onBack, size = 48.dp, outlined = false)
                        Spacer(Modifier.width(4.dp))
                    }
                    if (title != null) {
                        Text(
                            title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = ink,
                            modifier = Modifier.weight(1f).semantics { heading() },
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    actions()
                }
            }
            content()
        }
    }
}

/** Circle split diagonally: your mix (top-left) against the target (bottom-right). */
@Composable
fun SplitSwatch(mix: Color, target: Color, size: Dp, outline: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val d = this.size.minDimension
        val tl = Offset((this.size.width - d) / 2f, (this.size.height - d) / 2f)
        drawArc(mix, startAngle = 135f, sweepAngle = 180f, useCenter = true, topLeft = tl, size = Size(d, d))
        drawArc(target, startAngle = 315f, sweepAngle = 180f, useCenter = true, topLeft = tl, size = Size(d, d))
        drawCircle(outline.copy(alpha = 0.15f), radius = d / 2f, style = Stroke(width = 1.5f * density))
    }
}

/** Opens the Android share sheet with plain text. */
fun shareText(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        // The Play build adds the store link so friends can find the game.
        val full = if (BuildConfig.SHARE_URL.isEmpty()) text else "$text\n${BuildConfig.SHARE_URL}"
        putExtra(Intent.EXTRA_TEXT, full)
    }
    context.startActivity(Intent.createChooser(send, "Share your Drip"))
}
