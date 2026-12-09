package com.srini.drip.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.srini.drip.engine.ColorScience
import com.srini.drip.engine.Pigment
import com.srini.drip.engine.PaintMixer
import com.srini.drip.engine.Recipe
import com.srini.drip.engine.Rgb

/** Drip's own palette. Material 3 is only a base; these colors define the look. */
object DripColors {
    val Paper = Color(0xFFF6F1E7)   // warm off-white for light menus
    val PaperDeep = Color(0xFFEAE2D3)
    val Ink = Color(0xFF15161C)     // deep ink for dark menus and dark text
    val InkSoft = Color(0xFF262833)
    val Accent = Color(0xFF2A4FD6)
    /** Dark text on target/paint colors: pure black keeps every mid-tone color at 4.5:1 or better. */
    val OnColorDark = Color(0xFF000000)
}

private val LightScheme = lightColorScheme(
    primary = DripColors.Ink,
    onPrimary = DripColors.Paper,
    secondary = DripColors.Accent,
    background = DripColors.Paper,
    onBackground = DripColors.Ink,
    surface = DripColors.Paper,
    onSurface = DripColors.Ink,
    surfaceVariant = DripColors.PaperDeep,
)

private val DarkScheme = darkColorScheme(
    primary = DripColors.Paper,
    onPrimary = DripColors.Ink,
    secondary = Color(0xFF8FA6FF),
    background = DripColors.Ink,
    onBackground = DripColors.Paper,
    surface = DripColors.Ink,
    onSurface = DripColors.Paper,
    surfaceVariant = DripColors.InkSoft,
)

@Composable
fun DripTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = DripTypography,
        content = content,
    )
}

fun Rgb.toColor(): Color = Color(toArgb())

/** Text/icon color that stays readable on top of [background] (a target or mix color). */
fun contentColorOn(background: Rgb): Color =
    if (ColorScience.prefersDarkContent(background)) DripColors.OnColorDark else Color.White

/** The color a single drop of [pigment] shows on its button (exactly the paint's pure color). */
fun pigmentColor(pigment: Pigment): Color = PaintMixer.mix(Recipe().plus(pigment)).toColor()

fun pigmentName(pigment: Pigment): String = pigment.displayName
