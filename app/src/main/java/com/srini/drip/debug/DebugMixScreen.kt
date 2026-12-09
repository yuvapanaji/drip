package com.srini.drip.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.srini.drip.engine.ColorScience
import com.srini.drip.engine.PaintMixer
import com.srini.drip.engine.Pigment
import com.srini.drip.ui.SystemBarsAppearance
import com.srini.drip.ui.theme.contentColorOn
import com.srini.drip.ui.theme.pigmentColor
import com.srini.drip.ui.theme.pigmentName
import com.srini.drip.ui.theme.toColor
import java.util.Locale

@Composable
fun DebugMixScreen(viewModel: DebugMixViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    DebugMixContent(
        state = state,
        onDrop = viewModel::addDrop,
        onUndo = viewModel::undo,
        onEmpty = viewModel::empty,
        onNextDaily = viewModel::nextDaily,
        onNextEndless = viewModel::nextEndless,
        onToggleRecipe = viewModel::toggleRecipe,
    )
}

@Composable
private fun DebugMixContent(
    state: DebugUiState,
    onDrop: (Pigment) -> Unit,
    onUndo: () -> Unit,
    onEmpty: () -> Unit,
    onNextDaily: () -> Unit,
    onNextEndless: () -> Unit,
    onToggleRecipe: () -> Unit,
) {
    val content = contentColorOn(state.target.color)
    SystemBarsAppearance(darkIcons = ColorScience.prefersDarkContent(state.target.color))

    Box(
        Modifier
            .fillMaxSize()
            .background(state.target.color.toColor()),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("DEBUG MIXER", color = content.copy(alpha = 0.6f), fontSize = 12.sp, letterSpacing = 2.sp)
            Text(state.targetLabel, color = content, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)

            Spacer(Modifier.height(24.dp))
            Glass(state, content)
            Spacer(Modifier.height(20.dp))

            Text(
                text = String.format(Locale.getDefault(), "%.1f%%", state.match),
                color = content,
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = String.format(Locale.ROOT, "ΔE00 %.2f", state.deltaE),
                color = content.copy(alpha = 0.8f),
                fontSize = 14.sp,
            )
            Spacer(Modifier.height(8.dp))
            val lab = state.mixLab
            val tLab = state.target.lab
            InfoLine("Mix", "${state.mix.toHex()}  L%.0f a%.0f b%.0f".format(Locale.ROOT, lab.l, lab.a, lab.b), content)
            InfoLine("Target", "${state.target.color.toHex()}  L%.0f a%.0f b%.0f".format(Locale.ROOT, tLab.l, tLab.a, tLab.b), content)
            InfoLine("Drops", "${state.drops.size}/${PaintMixer.MAX_DROPS}  (recipe uses ${state.target.recipe.totalDrops})", content)

            Spacer(Modifier.height(12.dp))
            if (state.showRecipe) {
                RecipeRow(state, content)
                Spacer(Modifier.height(12.dp))
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                Pigment.ALL.forEach { p ->
                    DropButton(
                        pigment = p,
                        count = state.drops.count { it == p },
                        enabled = !state.isFull,
                        contentColor = content,
                        onClick = { onDrop(p) },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton("Undo", content, enabled = !state.isEmpty, onClick = onUndo)
                PillButton("Empty", content, enabled = !state.isEmpty, onClick = onEmpty)
                PillButton(if (state.showRecipe) "Hide recipe" else "Recipe", content, onClick = onToggleRecipe)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton("Next daily", content, onClick = onNextDaily)
                PillButton("Next endless", content, onClick = onNextEndless)
            }
        }
    }
}

/** The glass: a thin outline with the mix filling it from the bottom, one level per drop. */
@Composable
private fun Glass(state: DebugUiState, outline: Color) {
    val shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 36.dp, bottomEnd = 36.dp)
    val fill = state.drops.size.toFloat() / PaintMixer.MAX_DROPS
    Box(
        Modifier
            .size(width = 150.dp, height = 190.dp)
            .clip(shape)
            .border(1.dp, outline.copy(alpha = 0.35f), shape)
            .semantics { contentDescription = "Glass with ${state.drops.size} drops" },
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (fill > 0f) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(fill.coerceAtLeast(0.08f))
                    .background(state.mix.toColor()),
            )
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String, color: Color) {
    Row {
        Text("$label  ", color = color.copy(alpha = 0.6f), fontSize = 13.sp)
        Text(value, color = color, fontSize = 13.sp)
    }
}

@Composable
private fun RecipeRow(state: DebugUiState, content: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Hidden recipe: ${state.target.recipe}", color = content, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            state.target.recipe.toDrops().forEach { p ->
                Box(
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(pigmentColor(p))
                        .border(1.dp, content.copy(alpha = 0.4f), CircleShape),
                )
            }
        }
    }
}

@Composable
private fun DropButton(pigment: Pigment, count: Int, enabled: Boolean, contentColor: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(52.dp)
                .alpha(if (enabled) 1f else 0.4f)
                .clip(CircleShape)
                .background(pigmentColor(pigment))
                .border(1.5.dp, contentColor.copy(alpha = 0.5f), CircleShape)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = "Add ${pigmentName(pigment).lowercase()} drop, $count in glass" },
        )
        Text("$count", color = contentColor, fontSize = 13.sp)
    }
}

@Composable
private fun PillButton(text: String, contentColor: Color, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .sizeIn(minHeight = 48.dp, minWidth = 48.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(shape)
            .border(1.dp, contentColor.copy(alpha = 0.6f), shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = contentColor, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}
