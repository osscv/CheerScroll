package net.dkly.cheerscroll

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

private val DiscoPalette = listOf(
    Color(0xFFFF1744), Color(0xFFFFEA00), Color(0xFF00E676), Color(0xFF00B0FF),
    Color(0xFFD500F9), Color(0xFFFF9100), Color(0xFF1DE9B6), Color(0xFFFF4081),
)

private const val TAU = (2.0 * PI).toFloat()
private const val STAR_COUNT = 110

/** Star field as (x, y, radius, phase) quads in 0..1, fixed so the sky never jumps. */
private val Stars: FloatArray = java.util.Random(11).let { rng -> FloatArray(STAR_COUNT * 4) { rng.nextFloat() } }

/**
 * Paint the background of [config] at [t] seconds. Movement is deliberately slow and nothing
 * here strobes: every pattern drifts, rotates or breathes well under the 3 Hz safety limit.
 */
internal fun DrawScope.drawSignBackground(config: SignConfig, t: Float) {
    val c1 = Color(config.bgColor1)
    val c2 = Color(config.bgColor2)
    val speed = config.bgSpeed
    when (config.bgMode) {
        BgMode.SOLID -> drawRect(c1)
        BgMode.GRADIENT -> drawRect(Brush.linearGradient(listOf(c1, c2)))
        BgMode.STARS -> drawStars(c1, t * lerp(0.6f, 3f, speed))
        BgMode.AURORA -> drawAurora(c1, c2, t * lerp(0.08f, 0.5f, speed))
        BgMode.SUNBURST -> drawSunburst(c1, c2, t * lerp(3f, 24f, speed))
        BgMode.STRIPES -> drawStripes(c1, c2, t * lerp(0.04f, 0.35f, speed))
        BgMode.DOTS -> drawDots(c1, c2, t * lerp(0.4f, 2.4f, speed))
        BgMode.GRID -> drawGrid(c1, c2, t * lerp(0.1f, 0.9f, speed))
        BgMode.RAINBOW -> drawRect(Color.hsv((t * lerp(20f, 120f, speed)) % 360f, 0.82f, 0.55f))
        BgMode.DISCO -> {
            val pos = t * lerp(0.8f, 3.0f, speed)
            val i = pos.toInt()
            drawRect(lerp(DiscoPalette[i % DiscoPalette.size], DiscoPalette[(i + 1) % DiscoPalette.size], pos - i))
        }
        BgMode.PULSE -> {
            val p = (sin(t * TAU * lerp(0.2f, 1.0f, speed)) + 1f) / 2f
            drawRect(
                Brush.radialGradient(
                    colors = listOf(c2, c1),
                    center = center,
                    radius = lerp(0.28f, 1.15f, p) * maxOf(size.width, size.height),
                ),
            )
        }
    }
}

/** Twinkling stars on a flat sky. */
private fun DrawScope.drawStars(sky: Color, phase: Float) {
    drawRect(sky)
    val unit = minOf(size.width, size.height)
    for (i in 0 until STAR_COUNT) {
        val k = i * 4
        val twinkle = (sin(phase + Stars[k + 3] * TAU) + 1f) / 2f
        val radius = unit * lerp(0.0012f, 0.0055f, Stars[k + 2] * Stars[k + 2])
        drawCircle(
            Color.White,
            radius = radius,
            center = Offset(Stars[k] * size.width, Stars[k + 1] * size.height),
            alpha = lerp(0.2f, 0.95f, twinkle),
        )
    }
}

/** Three soft lights drifting slowly over the base colour. */
private fun DrawScope.drawAurora(base: Color, light: Color, phase: Float) {
    drawRect(base)
    val r = maxOf(size.width, size.height) * 0.45f
    for (i in 0 until 3) {
        val a = phase * TAU * (0.5f + i * 0.17f) + i * 2.1f
        val at = Offset(size.width * (0.5f + 0.42f * cos(a)), size.height * (0.5f + 0.5f * sin(a * 0.8f + i)))
        drawRect(Brush.radialGradient(listOf(light.copy(alpha = 0.75f - i * 0.15f), light.copy(alpha = 0f)), center = at, radius = r))
    }
}

/** Slowly turning rays from the centre. */
private fun DrawScope.drawSunburst(base: Color, ray: Color, degrees: Float) {
    drawRect(base)
    val rays = 12
    val step = 360f / rays
    val r = hypot(size.width, size.height)
    val box = Offset(center.x - r, center.y - r)
    for (i in 0 until rays) {
        drawArc(ray, degrees % 360f + i * step, step / 2f, useCenter = true, topLeft = box, size = Size(r * 2f, r * 2f))
    }
}

/** Diagonal bands sliding sideways. */
private fun DrawScope.drawStripes(base: Color, band: Color, phase: Float) {
    drawRect(base)
    val span = hypot(size.width, size.height)
    val pitch = minOf(size.width, size.height) * 0.42f
    val shift = (phase % 1f) * pitch
    rotate(-30f) {
        var x = center.x - span / 2f - pitch + shift
        while (x < center.x + span / 2f) {
            drawRect(band, topLeft = Offset(x, center.y - span / 2f), size = Size(pitch / 2f, span))
            x += pitch
        }
    }
}

/** A halftone field whose dots swell in a wave from the centre. */
private fun DrawScope.drawDots(base: Color, dot: Color, phase: Float) {
    drawRect(base)
    val pitch = minOf(size.width, size.height) / 7f
    val cols = (size.width / pitch).toInt() + 2
    val rows = (size.height / pitch).toInt() + 2
    for (row in 0 until rows) {
        for (col in 0 until cols) {
            val x = (col + if (row % 2 == 0) 0f else 0.5f) * pitch
            val y = row * pitch
            val d = hypot(x - center.x, y - center.y) / pitch
            drawCircle(dot, radius = pitch * (0.24f + 0.08f * sin(d * 0.9f - phase)), center = Offset(x, y))
        }
    }
}

/** A retro perspective grid rolling towards the viewer under a glowing horizon. */
private fun DrawScope.drawGrid(sky: Color, line: Color, phase: Float) {
    val horizon = size.height * 0.55f
    drawRect(sky)
    drawRect(
        Brush.verticalGradient(listOf(line.copy(alpha = 0f), line.copy(alpha = 0.45f)), startY = horizon * 0.35f, endY = horizon),
        size = Size(size.width, horizon),
    )
    val floor = size.height - horizon
    val stroke = maxOf(size.minDimension * 0.004f, 1f)
    for (i in -14..14) {
        drawLine(
            line, Offset(center.x + i * size.width * 0.035f, horizon),
            Offset(center.x + i * size.width * 0.22f, size.height), strokeWidth = stroke, alpha = 0.7f,
        )
    }
    val rows = 9
    for (i in 0 until rows) {
        val depth = ((i + phase % 1f) / rows).pow(2.4f)
        drawLine(
            line, Offset(0f, horizon + floor * depth), Offset(size.width, horizon + floor * depth),
            strokeWidth = stroke * (0.6f + depth), alpha = 0.3f + 0.6f * depth,
        )
    }
    drawLine(line, Offset(0f, horizon), Offset(size.width, horizon), strokeWidth = stroke * 1.6f)
}
