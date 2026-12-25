package net.dkly.cheerscroll

import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/** Split a string into individual emoji/grapheme clusters (handles multi-codepoint emoji). */
fun splitEmojis(spec: String): List<String> = graphemes(spec).map { it.trim() }.filter { it.isNotEmpty() }

/**
 * A lightweight particle overlay: emoji rain/rising, confetti, sparkles, hearts, petals, bubbles,
 * drifting snow, or bursting fireworks — flowing in any direction (down/up/sideways), exploding out, imploding in, a
 * random mix, or swirling around the centre. Parallel primitive arrays + one reused [Paint]
 * keep per-frame allocation at zero.
 */
class ParticleField(
    private val effect: SignEffect,
    emojiSpec: String,
    amount: Float,
    speed: Float,
    private val dir: ParticleDir,
    private val trails: Boolean,
    private val width: Int,
    private val height: Int,
) {
    private val rng = java.util.Random(7)
    private val emojis = splitEmojis(emojiSpec).ifEmpty { listOf("🎉") }
    private val speedMul = 0.35f + 2.15f * speed.coerceIn(0f, 1f)
    private val fallsByDefault = when (effect) {
        SignEffect.EMOJI_FLOAT, SignEffect.HEARTS, SignEffect.BUBBLES, SignEffect.SPARKLES -> false
        else -> true
    }
    private val drifts = effect == SignEffect.SNOW || effect == SignEffect.PETALS || effect == SignEffect.BUBBLES
    private val cx = width / 2f
    private val cy = height / 2f

    val n = if (effect == SignEffect.FIREWORKS) {
        lerp(70f, 260f, amount).roundToInt().coerceIn(40, 360)
    } else {
        (lerp(14f, 92f, amount) * (width / 1280f).coerceIn(0.7f, 1.8f)).roundToInt().coerceIn(6, 160)
    }

    private val x = FloatArray(n)
    private val y = FloatArray(n)
    private val vx = FloatArray(n)
    private val vy = FloatArray(n)
    private val size = FloatArray(n)
    private val rot = FloatArray(n)
    private val vrot = FloatArray(n)
    private val color = IntArray(n)
    private val age = FloatArray(n)
    private val life = FloatArray(n)
    private val active = BooleanArray(n)
    private val emojiIdx = IntArray(n)

    private val palette = intArrayOf(
        0xFFFF1744.toInt(), 0xFFFFEA00.toInt(), 0xFF00E676.toInt(), 0xFF00B0FF.toInt(),
        0xFFD500F9.toInt(), 0xFFFF9100.toInt(), 0xFF1DE9B6.toInt(), 0xFFFF4081.toInt(),
    )
    private val pinks = intArrayOf(
        0xFFFF1744.toInt(), 0xFFFF4081.toInt(), 0xFFFF80AB.toInt(), 0xFFF50057.toInt(), 0xFFFFC1D9.toInt(),
    )
    private val petals = intArrayOf(0xFFFFD6E5.toInt(), 0xFFFFB3CC.toInt(), 0xFFFFE9F0.toInt(), 0xFFF8A5C2.toInt())
    private val sparks = intArrayOf(0xFFFFFFFF.toInt(), 0xFFFFF3C4.toInt(), 0xFFFFE082.toInt(), 0xFFE1F5FE.toInt())
    private val shape: android.graphics.Path? = when (effect) {
        SignEffect.HEARTS -> heartPath()
        SignEffect.PETALS -> petalPath()
        SignEffect.SPARKLES -> sparklePath()
        else -> null
    }

    private val snowMin = height * 0.006f
    private val snowMax = height * 0.024f

    private val burstSize = lerp(16f, 46f, amount).roundToInt().coerceAtLeast(8)
    private var nextIdx = 0
    private var burstTimer = 0.4f

    init {
        if (effect == SignEffect.FIREWORKS) {
            for (i in 0 until n) active[i] = false
        } else {
            for (i in 0 until n) spawn(i, initial = true)
        }
    }

    private fun rand(a: Float, b: Float) = a + (b - a) * rng.nextFloat()

    private fun magnitude() = when (effect) {
        SignEffect.SNOW -> height * rand(0.05f, 0.16f)
        SignEffect.SPARKLES -> height * rand(0.02f, 0.08f)
        SignEffect.PETALS, SignEffect.BUBBLES -> height * rand(0.08f, 0.22f)
        else -> height * rand(0.10f, 0.40f)
    }

    private fun setLook(i: Int) {
        emojiIdx[i] = rng.nextInt(emojis.size)
        val colors = when (effect) {
            SignEffect.HEARTS -> pinks
            SignEffect.PETALS -> petals
            SignEffect.SPARKLES -> sparks
            else -> palette
        }
        color[i] = colors[rng.nextInt(colors.size)]
        // Hearts and sparkles stay upright; everything else tumbles.
        val upright = effect == SignEffect.HEARTS || effect == SignEffect.SPARKLES
        rot[i] = if (upright) (rng.nextFloat() - 0.5f) * 40f else rng.nextFloat() * 360f
        vrot[i] = if (upright) 0f else (rng.nextFloat() - 0.5f) * 260f
        age[i] = rng.nextFloat() * 6f
        size[i] = when (effect) {
            SignEffect.CONFETTI -> rand(height * 0.012f, height * 0.03f)
            SignEffect.SNOW -> rand(snowMin, snowMax)
            SignEffect.HEARTS -> rand(height * 0.02f, height * 0.05f)
            SignEffect.PETALS -> rand(height * 0.015f, height * 0.032f)
            SignEffect.SPARKLES -> rand(height * 0.012f, height * 0.045f)
            SignEffect.BUBBLES -> rand(height * 0.015f, height * 0.06f)
            else -> rand(height * 0.05f, height * 0.11f)
        }
    }

    /** Place particle [i] just off the edge its velocity points away from. */
    private fun placeUpstream(i: Int, initial: Boolean) {
        if (initial) {
            x[i] = rng.nextFloat() * width
            y[i] = rng.nextFloat() * height
            return
        }
        if (abs(vx[i]) >= abs(vy[i])) {
            x[i] = if (vx[i] >= 0f) -size[i] else width + size[i]
            y[i] = rng.nextFloat() * height
        } else {
            y[i] = if (vy[i] >= 0f) -size[i] else height + size[i]
            x[i] = rng.nextFloat() * width
        }
    }

    private fun spawn(i: Int, initial: Boolean) {
        setLook(i)
        active[i] = true
        val spd = magnitude()
        val sway = (rng.nextFloat() - 0.5f) * width * if (effect == SignEffect.SNOW) 0.015f else 0.05f
        when (dir) {
            ParticleDir.DEFAULT -> { vx[i] = sway; vy[i] = if (fallsByDefault) spd else -spd; placeUpstream(i, initial) }
            ParticleDir.DOWN -> { vx[i] = sway; vy[i] = spd; placeUpstream(i, initial) }
            ParticleDir.UP -> { vx[i] = sway; vy[i] = -spd; placeUpstream(i, initial) }
            ParticleDir.LEFT -> { vx[i] = -spd; vy[i] = sway; placeUpstream(i, initial) }
            ParticleDir.RIGHT -> { vx[i] = spd; vy[i] = sway; placeUpstream(i, initial) }
            ParticleDir.MIXED -> {
                val a = rand(0f, (2.0 * PI).toFloat())
                vx[i] = cos(a) * spd; vy[i] = sin(a) * spd; placeUpstream(i, initial)
            }
            ParticleDir.OUT -> {
                val a = rand(0f, (2.0 * PI).toFloat())
                vx[i] = cos(a) * spd; vy[i] = sin(a) * spd
                if (initial) placeUpstream(i, true) else { x[i] = cx + rand(-width * 0.03f, width * 0.03f); y[i] = cy + rand(-width * 0.03f, width * 0.03f) }
            }
            ParticleDir.IN -> {
                placeEdge(i)
                val dx = cx - x[i]; val dy = cy - y[i]; val r = max(hypot(dx, dy), 1f)
                vx[i] = dx / r * spd; vy[i] = dy / r * spd
            }
            ParticleDir.SWIRL -> {
                val a = rand(0f, (2.0 * PI).toFloat())
                val r = rand(height * 0.08f, max(width, height) * 0.55f)
                x[i] = cx + cos(a) * r; y[i] = cy + sin(a) * r
                vx[i] = spd * 0.6f; vy[i] = 0f // magnitude reused; velocity is computed per-frame
            }
        }
    }

    private fun placeEdge(i: Int) {
        when (rng.nextInt(4)) {
            0 -> { x[i] = rng.nextFloat() * width; y[i] = -size[i] }
            1 -> { x[i] = rng.nextFloat() * width; y[i] = height + size[i] }
            2 -> { x[i] = -size[i]; y[i] = rng.nextFloat() * height }
            else -> { x[i] = width + size[i]; y[i] = rng.nextFloat() * height }
        }
    }

    private fun offscreen(i: Int): Boolean {
        val m = size[i] * 2f + 4f
        return x[i] < -m || x[i] > width + m || y[i] < -m || y[i] > height + m
    }

    private fun spawnBurst() {
        val bx = rand(width * 0.15f, width * 0.85f)
        val by = rand(height * 0.12f, height * 0.5f)
        val base = palette[rng.nextInt(palette.size)]
        for (k in 0 until burstSize) {
            val i = nextIdx
            nextIdx = (nextIdx + 1) % n
            x[i] = bx; y[i] = by
            val ang = rng.nextFloat() * (2.0 * PI).toFloat()
            val sp = rand(height * 0.12f, height * 0.5f)
            vx[i] = cos(ang) * sp; vy[i] = sin(ang) * sp
            size[i] = rand(height * 0.004f, height * 0.013f)
            color[i] = base; age[i] = 0f; life[i] = rand(0.7f, 1.5f); active[i] = true
        }
    }

    fun update(dt: Float) {
        if (effect == SignEffect.FIREWORKS) {
            burstTimer -= dt
            if (burstTimer <= 0f) {
                spawnBurst()
                burstTimer = lerp(1.5f, 0.4f, (burstSize - 8f) / 40f) / speedMul.coerceAtLeast(0.2f)
            }
            val g = height * 0.5f
            for (i in 0 until n) {
                if (!active[i]) continue
                age[i] += dt
                vy[i] += g * dt
                x[i] += vx[i] * speedMul * dt
                y[i] += vy[i] * speedMul * dt
                if (age[i] >= life[i]) active[i] = false
            }
            return
        }
        for (i in 0 until n) {
            age[i] += dt
            rot[i] += vrot[i] * dt
            when (dir) {
                ParticleDir.SWIRL -> {
                    val dx = x[i] - cx; val dy = y[i] - cy; val r = max(hypot(dx, dy), 1f)
                    val tang = vx[i] // reused as orbital speed
                    x[i] += (-dy / r * tang + dx / r * tang * 0.12f) * speedMul * dt
                    y[i] += (dx / r * tang + dy / r * tang * 0.12f) * speedMul * dt
                    if (offscreen(i)) spawn(i, initial = false)
                }
                ParticleDir.IN -> {
                    x[i] += vx[i] * speedMul * dt; y[i] += vy[i] * speedMul * dt
                    if (hypot(x[i] - cx, y[i] - cy) < height * 0.04f) spawn(i, initial = false)
                }
                ParticleDir.OUT -> {
                    x[i] += vx[i] * speedMul * dt; y[i] += vy[i] * speedMul * dt
                    if (offscreen(i)) spawn(i, initial = false)
                }
                else -> {
                    val sway = if (drifts) sin(age[i] * 1.5f) * width * 0.02f else 0f
                    x[i] += (vx[i] + sway) * speedMul * dt
                    y[i] += vy[i] * speedMul * dt
                    if (offscreen(i)) spawn(i, initial = false)
                }
            }
        }
    }

    fun draw(canvas: Canvas, paint: Paint) = draw(canvas, paint, 0, n)

    /** Draw particles with index in [from, to) — used to split the field around the text. */
    fun draw(canvas: Canvas, paint: Paint, from: Int, to: Int) {
        val lo = from.coerceIn(0, n)
        val hi = to.coerceIn(0, n)
        if (trails) {
            paint.style = Paint.Style.STROKE
            paint.strokeCap = Paint.Cap.ROUND
            val tlen = 0.09f * speedMul
            for (i in lo until hi) {
                if (effect == SignEffect.FIREWORKS && !active[i]) continue
                paint.strokeWidth = max(size[i] * if (effect == SignEffect.CONFETTI || effect == SignEffect.SNOW) 1.3f else 0.45f, 2f)
                val tint = if (effect == SignEffect.SNOW) 0xFFFFFFFF.toInt() else color[i]
                paint.color = withAlpha(tint, 0.3f)
                canvas.drawLine(x[i] - vx[i] * tlen, y[i] - vy[i] * tlen, x[i], y[i], paint)
            }
        }
        when (effect) {
            SignEffect.CONFETTI -> {
                paint.style = Paint.Style.FILL
                for (i in lo until hi) {
                    canvas.save()
                    canvas.rotate(rot[i], x[i], y[i])
                    paint.color = color[i]
                    canvas.drawRect(x[i] - size[i], y[i] - size[i] * 0.55f, x[i] + size[i], y[i] + size[i] * 0.55f, paint)
                    canvas.restore()
                }
            }
            SignEffect.SNOW -> {
                paint.style = Paint.Style.FILL
                for (i in lo until hi) {
                    val frac = ((size[i] - snowMin) / (snowMax - snowMin)).coerceIn(0f, 1f)
                    paint.color = withAlpha(0xFFFFFFFF.toInt(), lerp(0.35f, 0.95f, frac))
                    canvas.drawCircle(x[i], y[i], size[i], paint)
                }
            }
            SignEffect.FIREWORKS -> {
                paint.style = Paint.Style.FILL
                for (i in lo until hi) {
                    if (!active[i]) continue
                    val a = (1f - age[i] / life[i]).coerceIn(0f, 1f)
                    paint.color = withAlpha(color[i], a)
                    canvas.drawCircle(x[i], y[i], size[i], paint)
                }
            }
            SignEffect.HEARTS, SignEffect.PETALS, SignEffect.SPARKLES -> {
                paint.style = Paint.Style.FILL
                for (i in lo until hi) {
                    // Sparkles twinkle: each breathes in size and brightness on its own slow phase.
                    val twinkle = if (effect == SignEffect.SPARKLES) (sin(age[i] * 2.4f) + 1f) / 2f else 1f
                    val scale = size[i] * lerp(0.35f, 1f, twinkle)
                    paint.color = withAlpha(color[i], lerp(0.25f, 0.95f, twinkle))
                    canvas.save()
                    canvas.translate(x[i], y[i])
                    canvas.rotate(rot[i])
                    canvas.scale(scale, scale)
                    shape?.let { canvas.drawPath(it, paint) }
                    canvas.restore()
                }
            }
            SignEffect.BUBBLES -> {
                for (i in lo until hi) {
                    paint.style = Paint.Style.FILL
                    paint.color = 0x24FFFFFF
                    canvas.drawCircle(x[i], y[i], size[i], paint)
                    paint.color = 0xCCFFFFFF.toInt()
                    canvas.drawCircle(x[i] - size[i] * 0.38f, y[i] - size[i] * 0.4f, size[i] * 0.16f, paint)
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = max(size[i] * 0.07f, 1.5f)
                    paint.color = withAlpha(color[i], 0.8f)
                    canvas.drawCircle(x[i], y[i], size[i], paint)
                }
            }
            SignEffect.NONE -> {}
            SignEffect.EMOJI_RAIN, SignEffect.EMOJI_FLOAT -> {
                paint.style = Paint.Style.FILL
                paint.color = 0xFFFFFFFF.toInt()   // a trail's faint tint would otherwise wash the emoji out
                paint.textAlign = Paint.Align.CENTER
                for (i in lo until hi) {
                    paint.textSize = size[i]
                    canvas.drawText(emojis[emojiIdx[i]], x[i], y[i], paint)
                }
                paint.textAlign = Paint.Align.LEFT
            }
        }
    }

    private fun withAlpha(argb: Int, a: Float): Int =
        (argb and 0x00FFFFFF) or ((a.coerceIn(0f, 1f) * 255f).toInt() shl 24)
}

// Unit shapes (radius about 1, centred on the origin), scaled per particle.

private fun heartPath() = android.graphics.Path().apply {
    moveTo(0f, 0.95f)
    cubicTo(-1.5f, -0.05f, -0.85f, -1.15f, 0f, -0.42f)
    cubicTo(0.85f, -1.15f, 1.5f, -0.05f, 0f, 0.95f)
    close()
}

private fun petalPath() = android.graphics.Path().apply {
    moveTo(0f, 1.1f)
    cubicTo(-1.1f, 0.3f, -0.7f, -0.9f, -0.18f, -1f)
    lineTo(0f, -0.72f)
    lineTo(0.18f, -1f)
    cubicTo(0.7f, -0.9f, 1.1f, 0.3f, 0f, 1.1f)
    close()
}

private fun sparklePath() = android.graphics.Path().apply {
    moveTo(0f, -1f)
    quadTo(0.1f, -0.1f, 1f, 0f)
    quadTo(0.1f, 0.1f, 0f, 1f)
    quadTo(-0.1f, 0.1f, -1f, 0f)
    quadTo(-0.1f, -0.1f, 0f, -1f)
    close()
}
