package net.dkly.cheerscroll

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A small sun icon (core disc + 8 rays), drawn with Canvas so we need no icon dependency. */
@Composable
fun SunGlyph(tint: Color, modifier: Modifier) {
    Canvas(modifier) {
        val r = size.minDimension / 2f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(tint, radius = r * 0.42f, center = c)
        val stroke = r * 0.13f
        for (i in 0 until 8) {
            val a = (i * 45f) * (PI / 180f).toFloat()
            val s = Offset(c.x + cos(a) * r * 0.62f, c.y + sin(a) * r * 0.62f)
            val e = Offset(c.x + cos(a) * r * 0.95f, c.y + sin(a) * r * 0.95f)
            drawLine(tint, s, e, strokeWidth = stroke, cap = StrokeCap.Round)
        }
    }
}

/** A small padlock icon (rounded body + arc shackle). */
@Composable
fun LockGlyph(tint: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.26f, h * 0.46f),
            size = Size(w * 0.48f, h * 0.40f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
        )
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.34f, h * 0.20f),
            size = Size(w * 0.32f, h * 0.40f),
            style = Stroke(width = w * 0.09f),
        )
    }
}
