package net.dkly.cheerscroll

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private const val BURST_SECONDS = 3.6f
private const val PIECES = 150

private val ConfettiColors = listOf(
    Color(0xFFFF1744), Color(0xFFFFEA00), Color(0xFF00E676), Color(0xFF00B0FF),
    Color(0xFFD500F9), Color(0xFFFF9100), Color(0xFFFF4081), Color(0xFFFFFFFF),
)

/**
 * One confetti cannon blast from both bottom corners each time [trigger] changes to a new
 * non-zero value. The flight is a pure function of elapsed time, so nothing is allocated per frame.
 */
@Composable
fun ConfettiBurst(trigger: Int, modifier: Modifier = Modifier) {
    var elapsed by remember { mutableFloatStateOf(BURST_SECONDS) }
    // angle, power, spin, shade per piece
    val pieces = remember(trigger) { java.util.Random(trigger * 31L).let { r -> FloatArray(PIECES * 4) { r.nextFloat() } } }

    LaunchedEffect(trigger) {
        if (trigger == 0) return@LaunchedEffect
        elapsed = 0f
        val start = withFrameNanos { it }
        while (elapsed < BURST_SECONDS) {
            withFrameNanos { elapsed = ((it - start) / 1_000_000_000.0).toFloat() }
        }
    }

    Canvas(modifier) {
        val t = elapsed
        if (t >= BURST_SECONDS) return@Canvas
        val fade = ((BURST_SECONDS - t) / 0.8f).coerceIn(0f, 1f)
        val unit = size.minDimension
        for (i in 0 until PIECES) {
            val k = i * 4
            val fromLeft = i % 2 == 0
            val angle = lerp(0.24f, 0.46f, pieces[k]) * PI.toFloat()
            val power = lerp(0.7f, 1.9f, pieces[k + 1])
            // Air drag eases the launch out; gravity then takes over.
            val travel = power * (1f - 1f / (1f + 2.2f * t)) * 1.25f
            val dx = cos(angle) * travel * size.width * 0.75f
            val x = if (fromLeft) dx else size.width - dx
            val y = size.height - sin(angle) * travel * size.height * 1.15f + 0.16f * t * t * size.height
            val w = unit * lerp(0.012f, 0.026f, pieces[k + 3])
            rotate(pieces[k + 2] * 360f + t * lerp(-420f, 420f, pieces[k + 2]), pivot = Offset(x, y)) {
                drawRect(
                    ConfettiColors[i % ConfettiColors.size],
                    topLeft = Offset(x - w, y - w * 0.5f), size = Size(w * 2f, w), alpha = fade,
                )
            }
        }
    }
}

/** Call [onShake] when the phone is shaken firmly, at most once a second, while [enabled]. */
@Composable
fun ShakeListener(enabled: Boolean, onShake: () -> Unit) {
    val context = LocalContext.current
    val callback by rememberUpdatedState(onShake)
    DisposableEffect(enabled, context) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            private var last = 0L
            override fun onSensorChanged(e: SensorEvent) {
                val (x, y, z) = e.values
                val g = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
                val now = System.currentTimeMillis()
                if (g > SHAKE_G && now - last > 1000L) { last = now; callback() }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        val listening = enabled && sensor != null &&
            manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { if (listening) manager.unregisterListener(listener) }
    }
}

private const val SHAKE_G = 2.4f
