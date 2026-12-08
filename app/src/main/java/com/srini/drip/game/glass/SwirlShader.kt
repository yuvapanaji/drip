package com.srini.drip.game.glass

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.toArgb

/**
 * AGSL shader (Android 13+) that swirls a newly added color into the liquid: a curly front spreads
 * out from where the drop landed until the whole glass is the new color.
 */
private const val SWIRL_AGSL = """
uniform float2 uCenter;
uniform float uRadius;
uniform float uProgress;
uniform float uTime;
layout(color) uniform half4 uFrom;
layout(color) uniform half4 uTo;

half4 main(float2 p) {
    float2 d = p - uCenter;
    float r = length(d) / uRadius;
    float a = atan(d.y, d.x);
    // Spiral arms that wind as the swirl progresses.
    float arms = sin(a * 3.0 + r * 10.0 - uProgress * 9.0 - uTime * 2.0);
    float front = uProgress * 1.45;
    float edge = r + 0.16 * arms * (1.0 - uProgress);
    float t = 1.0 - smoothstep(front - 0.3, front, edge);
    t = clamp(t + smoothstep(0.75, 1.0, uProgress), 0.0, 1.0);
    return mix(uFrom, uTo, t);
}
"""

/** Builds the swirl brush; returns null where AGSL is unavailable (Android 12 and older). */
class SwirlBrushFactory {
    private val shader: Any? = if (Build.VERSION.SDK_INT >= 33) createShader() else null

    val isSupported: Boolean get() = shader != null

    @RequiresApi(33)
    private fun createShader(): RuntimeShader? = runCatching { RuntimeShader(SWIRL_AGSL) }.getOrNull()

    fun brush(center: Offset, radius: Float, progress: Float, time: Float, from: Color, to: Color): Brush? {
        if (Build.VERSION.SDK_INT < 33) return null
        val s = shader as? RuntimeShader ?: return null
        s.setFloatUniform("uCenter", center.x, center.y)
        s.setFloatUniform("uRadius", radius)
        s.setFloatUniform("uProgress", progress)
        s.setFloatUniform("uTime", time)
        s.setColorUniform("uFrom", from.toArgb())
        s.setColorUniform("uTo", to.toArgb())
        return ShaderBrush(s)
    }
}
