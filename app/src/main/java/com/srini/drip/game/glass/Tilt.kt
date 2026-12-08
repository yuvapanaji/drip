package com.srini.drip.game.glass

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/**
 * How much the liquid surface should slope on screen because the phone is tilted (≈ sin of the roll angle,
 * already smoothed). 0 when disabled or when the phone has no motion sensor.
 */
@Composable
fun rememberTilt(enabled: Boolean): State<Float> {
    val context = LocalContext.current
    val tilt = remember { mutableFloatStateOf(0f) }
    DisposableEffect(enabled, context) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (!enabled || sm == null || sensor == null) {
            tilt.floatValue = 0f
            return@DisposableEffect onDispose { }
        }
        val display = ContextCompat.getDisplayOrDefault(context)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val x = e.values[0]
                val y = e.values[1]
                // Map device axes to screen axes for the current rotation.
                val screenX = when (display.rotation) {
                    Surface.ROTATION_90 -> -y
                    Surface.ROTATION_180 -> -x
                    Surface.ROTATION_270 -> y
                    else -> x
                }
                val slope = (screenX / SensorManager.GRAVITY_EARTH).coerceIn(-0.5f, 0.5f)
                tilt.floatValue += (slope - tilt.floatValue) * 0.18f
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sm.unregisterListener(listener) }
    }
    return tilt
}
