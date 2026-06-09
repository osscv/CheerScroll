package net.dkly.cheerscroll

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

private val DiscoPalette = listOf(
    Color(0xFFFF1744), Color(0xFFFFEA00), Color(0xFF00E676), Color(0xFF00B0FF),
    Color(0xFFD500F9), Color(0xFFFF9100), Color(0xFF1DE9B6), Color(0xFFFF4081),
)

/**
 * Renders the live sign: an (optionally animated) background, the baked text [Stamp] on top
 * (static / scrolling horizontally or vertically / bouncing, optionally as an LED dot-matrix,
 * mirrored, or colour-cycling), and an optional particle overlay.
 *
 * One [withFrameNanos] loop drives everything, delta-timed for 60/90/120 Hz. A single `clock`
 * float (seconds) is the per-frame signal read in the draw lambda, so animation invalidates the
 * draw phase only — the tree never recomposes at frame rate.
 */
@Composable
fun SignDisplay(config: SignConfig, customTypeface: Typeface?, beatPeriod: Float = 0.5f, modifier: Modifier = Modifier) {
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    // Call-and-response: flip between text and altText every 2.5 s.
    var showAlt by remember { mutableStateOf(false) }
    LaunchedEffect(config.alternate, config.altText) {
        showAlt = false
        if (config.alternate && config.altText.isNotBlank()) {
            while (true) {
                kotlinx.coroutines.delay(2500)
                showAlt = !showAlt
            }
        }
    }
    val effectiveText = if (showAlt && config.alternate && config.altText.isNotBlank()) config.altText else config.text

    val stamp: Stamp? = remember(
        effectiveText, config.textStyle, config.verticalText, config.panelCount, config.panelIndex, config.font, config.bold,
        config.allCaps, config.letterSpacing, config.sizeFraction, config.motion, config.scrollDir,
        config.textAlign, config.fillMode, config.gradientDir, config.color1, config.color2, config.glow,
        config.glowStrength, config.outline, config.outlineColor, config.outlineWidth, config.outlineDots,
        config.highlight, config.highlightColor, config.highlightGlow, config.emboss3d, config.wavy,
        config.led, canvasSize, customTypeface,
    ) {
        runCatching { buildStamp(config.copy(text = effectiveText), canvasSize.width, canvasSize.height, customTypeface) }.getOrNull()
    }
    DisposableEffect(stamp) { onDispose { stamp?.recycle() } }

    val particles = remember(config.effect, config.effectEmoji, config.effectAmount, config.effectSpeed, config.effectDir, config.particleTrails, canvasSize) {
        if (config.effect == SignEffect.NONE || canvasSize == IntSize.Zero) null
        else ParticleField(config.effect, config.effectEmoji, config.effectAmount, config.effectSpeed, config.effectDir, config.particleTrails, canvasSize.width, canvasSize.height)
    }

    // Cycle = the modulo length for the active motion (the marquee/bounce/vertical period).
    val cycle = remember(stamp, canvasSize, config.motion, config.scrollDir) {
        val cw = stamp?.contentWidth ?: 0f
        val ch = stamp?.contentHeight ?: 0f
        when (config.motion) {
            MotionMode.SCROLL -> if (config.scrollDir.isVertical) {
                (ch + maxOf(canvasSize.height * 0.3f, ch * 0.5f)).coerceAtLeast(1f)
            } else {
                (cw + maxOf(canvasSize.width * 0.25f, cw * 0.5f)).coerceAtLeast(1f)
            }
            MotionMode.BOUNCE -> (2f * abs(canvasSize.width - cw)).coerceAtLeast(1f)
            MotionMode.STATIC -> 1f
        }
    }

    val offset = remember { mutableFloatStateOf(0f) }
    val flashAlpha = remember { mutableFloatStateOf(1f) }
    val clock = remember { mutableFloatStateOf(0f) }

    val cycleState = rememberUpdatedState(cycle)
    val speedState = rememberUpdatedState(config.scrollSpeed)
    val motionState = rememberUpdatedState(config.motion)
    val dirState = rememberUpdatedState(config.scrollDir)
    val flashOnState = rememberUpdatedState(config.flash)
    val widthState = rememberUpdatedState(canvasSize.width)
    val particlesState = rememberUpdatedState(particles)
    val dwellState = rememberUpdatedState(
        config.highlightDwell && config.highlight.isNotBlank() && stamp?.highlightCenter != null,
    )
    val hCenterState = rememberUpdatedState(stamp?.highlightCenter ?: 0f)
    val cwState = rememberUpdatedState(stamp?.contentWidth ?: 0f)

    LaunchedEffect(config.isAnimated) {
        if (!config.isAnimated) return@LaunchedEffect
        var last = 0L
        var flashClock = 0f
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = ((now - last) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
                    clock.floatValue = (clock.floatValue + dt) % 100_000f
                    if (motionState.value != MotionMode.STATIC) {
                        val p = cycleState.value
                        var adv = widthState.value * lerp01(0.08f, 0.6f, speedState.value) * dt
                        if (dwellState.value && motionState.value == MotionMode.SCROLL && !dirState.value.isVertical) {
                            adv *= dwellSlow(offset.floatValue, p, widthState.value.toFloat(), cwState.value, hCenterState.value, dirState.value)
                        }
                        offset.floatValue = (offset.floatValue + adv) % p
                    }
                    flashAlpha.floatValue = if (flashOnState.value) {
                        flashClock += dt
                        lerp01(0.18f, 1f, (sin(flashClock * 1.4f * 2f * PI.toFloat()) + 1f) / 2f)
                    } else 1f
                    particlesState.value?.update(dt)
                }
                last = now
            }
        }
    }
    LaunchedEffect(config.flash) { if (!config.flash) flashAlpha.floatValue = 1f }

    val blitPaint = remember { android.graphics.Paint().apply { isFilterBitmap = true; isAntiAlias = true } }
    val particlePaint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }
    val sheenPaint = remember {
        android.graphics.Paint().apply {
            isFilterBitmap = true; isAntiAlias = true; alpha = 130
            colorFilter = android.graphics.PorterDuffColorFilter(0xFFFFFFFF.toInt(), android.graphics.PorterDuff.Mode.SRC_IN)
        }
    }
    val sheenPath = remember { android.graphics.Path() }
    val decorList = remember(config.decorEmoji) { splitEmojis(config.decorEmoji).ifEmpty { listOf("❤️") } }
    val decorPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textAlign = android.graphics.Paint.Align.CENTER }
    }

    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize().onSizeChanged { canvasSize = it }) {
            val t = clock.floatValue
            drawSignBackground(config, t)

            val s = stamp
            // Breathing "lightstick at rest" — gentle 0.3 Hz glow + scale, well under the 3 Hz limit.
            val pulse = if (config.idlePulse) (sin(t * 2f * PI.toFloat() * 0.3f) + 1f) / 2f else 1f
            // Tap-the-beat pump — a quick pop that decays each beat, at the tapped tempo.
            val beatPump = if (config.beat && beatPeriod > 0f) exp(-((t % beatPeriod) / beatPeriod) * 5f) else 0f
            blitPaint.alpha = (flashAlpha.floatValue * (0.6f + 0.4f * pulse) * (1f + 0.18f * beatPump))
                .coerceIn(0f, 1f).let { (it * 255f).toInt() }
            blitPaint.colorFilter =
                if (config.colorCycle) ColorMatrixColorFilter(hueRotate((t * 60f) % 360f)) else null

            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                // Neon corner stickers (static, not mirrored/scaled with the text).
                if (config.decor) {
                    val sz = minOf(size.width, size.height) * 0.12f
                    decorPaint.textSize = sz
                    val m = sz * 0.75f
                    val baseY = sz * 0.34f
                    nc.drawText(decorList[0], m, m + baseY, decorPaint)
                    nc.drawText(decorList[1 % decorList.size], size.width - m, m + baseY, decorPaint)
                    nc.drawText(decorList[2 % decorList.size], m, size.height - m + baseY, decorPaint)
                    nc.drawText(decorList[3 % decorList.size], size.width - m, size.height - m + baseY, decorPaint)
                }
                val pf = particlesState.value
                val layer = config.effectLayer
                nc.save()
                if (config.mirror) nc.scale(-1f, 1f, size.width / 2f, size.height / 2f)
                if (config.idlePulse || config.beat) {
                    val sc = (if (config.idlePulse) 0.97f + 0.05f * pulse else 1f) * (1f + 0.07f * beatPump)
                    nc.scale(sc, sc, size.width / 2f, size.height / 2f)
                }

                if (pf != null && (layer == ParticleLayer.BEHIND || layer == ParticleLayer.BOTH)) {
                    pf.draw(nc, particlePaint, 0, if (layer == ParticleLayer.BOTH) pf.n / 2 else pf.n)
                }

                if (s != null) {
                    val bmp = s.bitmap
                    val pad = s.pad
                    val cw = s.contentWidth
                    val ch = s.contentHeight
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    // Sheen sweep — re-blit the glyphs as a white streak clipped to a moving band.
                    val sheenW = bmp.height * 0.3f
                    val sheenPhase = (t % 2.6f) / 2.6f
                    fun blit(left: Float, top: Float) {
                        nc.drawBitmap(bmp, left, top, blitPaint)
                        if (config.sheen && sheenPhase < 0.42f) {
                            val bx = left + lerp01(-sheenW, bmp.width + sheenW, sheenPhase / 0.42f)
                            val skew = bmp.height * 0.35f
                            sheenPath.rewind()
                            sheenPath.moveTo(bx, top)
                            sheenPath.lineTo(bx + sheenW, top)
                            sheenPath.lineTo(bx + sheenW - skew, top + bmp.height)
                            sheenPath.lineTo(bx - skew, top + bmp.height)
                            sheenPath.close()
                            nc.save()
                            nc.clipPath(sheenPath)
                            nc.drawBitmap(bmp, left, top, sheenPaint)
                            nc.restore()
                        }
                    }
                    when (config.motion) {
                        MotionMode.STATIC -> blit(cx - bmp.width / 2f, cy - bmp.height / 2f)
                        MotionMode.SCROLL -> {
                            val p = cycleState.value
                            val off = offset.floatValue % p
                            if (config.scrollDir.isVertical) {
                                val left = cx - bmp.width / 2f
                                val copies = (size.height / p).toInt() + 3
                                for (k in -2..copies) {
                                    val contentTop = if (config.scrollDir == ScrollDir.UP) size.height - off + k * p else -ch + off + k * p
                                    val top = contentTop - pad
                                    if (top + bmp.height >= 0f && top <= size.height) blit(left, top)
                                }
                            } else {
                                val top = cy - bmp.height / 2f
                                val copies = (size.width / p).toInt() + 3
                                for (k in -2..copies) {
                                    val contentLeft = if (config.scrollDir == ScrollDir.LEFT) size.width - off + k * p else -cw + off + k * p
                                    val left = contentLeft - pad
                                    if (left + bmp.width >= 0f && left <= size.width) blit(left, top)
                                }
                            }
                        }
                        MotionMode.BOUNCE -> {
                            val top = cy - bmp.height / 2f
                            val span = abs(size.width - cw)
                            val full = (2f * span).coerceAtLeast(1f)
                            val off = offset.floatValue % full
                            val tri = if (off <= span) off else full - off
                            blit(minOf(0f, size.width - cw) + tri - pad, top)
                        }
                    }
                }

                if (pf != null && (layer == ParticleLayer.FRONT || layer == ParticleLayer.BOTH)) {
                    pf.draw(nc, particlePaint, if (layer == ParticleLayer.BOTH) pf.n / 2 else 0, pf.n)
                }
                nc.restore()
            }
        }
    }
}

/** Speed multiplier (≤1) that eases to ~0.15 as the highlighted phrase nears screen centre. */
private fun dwellSlow(offset: Float, period: Float, screenW: Float, cw: Float, hCenter: Float, dir: ScrollDir): Float {
    val offDwell = if (dir == ScrollDir.LEFT) {
        ((screenW / 2f + hCenter) % period + period) % period
    } else {
        ((screenW / 2f + cw - hCenter) % period + period) % period
    }
    val cur = ((offset % period) + period) % period
    val raw = abs(cur - offDwell)
    val d = minOf(raw, period - raw)
    val window = period * 0.10f + 1f
    return 1f - 0.85f * exp(-(d / window) * (d / window))
}

/** Luminance-preserving hue rotation matrix, in degrees. */
private fun hueRotate(deg: Float): ColorMatrix {
    val r = deg * (PI / 180f).toFloat()
    val c = cos(r)
    val s = sin(r)
    val lr = 0.213f; val lg = 0.715f; val lb = 0.072f
    return ColorMatrix(
        floatArrayOf(
            lr + c * (1 - lr) + s * (-lr), lg + c * (-lg) + s * (-lg), lb + c * (-lb) + s * (1 - lb), 0f, 0f,
            lr + c * (-lr) + s * (0.143f), lg + c * (1 - lg) + s * (0.140f), lb + c * (-lb) + s * (-0.283f), 0f, 0f,
            lr + c * (-lr) + s * (-(1 - lr)), lg + c * (-lg) + s * (lg), lb + c * (1 - lb) + s * (lb), 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        ),
    )
}

/** Paint the background — solid/gradient, or an animated rainbow / disco / pulse using [t] seconds. */
private fun DrawScope.drawSignBackground(config: SignConfig, t: Float) {
    when (config.bgMode) {
        BgMode.SOLID -> drawRect(Color(config.bgColor1))
        BgMode.GRADIENT -> drawRect(Brush.linearGradient(listOf(Color(config.bgColor1), Color(config.bgColor2))))
        BgMode.RAINBOW -> drawRect(Color.hsv((t * lerp01(20f, 120f, config.bgSpeed)) % 360f, 0.82f, 0.55f))
        BgMode.DISCO -> {
            val pos = t * lerp01(0.8f, 3.0f, config.bgSpeed)
            val i = pos.toInt()
            drawRect(lerp(DiscoPalette[i % DiscoPalette.size], DiscoPalette[(i + 1) % DiscoPalette.size], pos - i))
        }
        BgMode.PULSE -> {
            val p = (sin(t * 2f * PI.toFloat() * lerp01(0.2f, 1.0f, config.bgSpeed)) + 1f) / 2f
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Color(config.bgColor2), Color(config.bgColor1)),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = lerp01(0.28f, 1.15f, p) * maxOf(size.width, size.height),
                ),
            )
        }
    }
}

private fun lerp01(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)
