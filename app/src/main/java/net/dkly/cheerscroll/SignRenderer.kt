package net.dkly.cheerscroll

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import java.text.BreakIterator
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.sin

/**
 * A fully-styled, pre-rendered text image plus the metrics the marquee needs.
 *
 * Baked once per config change: stylish-unicode transform, 3D extrude, neon glow, dotted/solid
 * outline, per-phrase highlight colour, wavy baseline, gradient/rainbow shaders, and the LED
 * dot-matrix conversion. The 60/120fps loop then just blits this bitmap.
 *
 * @param highlightCenter x (px, within the content) of the highlighted phrase's centre, or null.
 */
class Stamp(
    val bitmap: Bitmap,
    val pad: Int,
    val contentWidth: Float,
    val contentHeight: Float,
    val highlightCenter: Float? = null,
) {
    fun recycle() {
        if (!bitmap.isRecycled) bitmap.recycle()
    }
}

private const val MAX_STAMP_W = 4096
private const val MAX_STAMP_H = 2048
private const val REF_SIZE = 160f

private val RAINBOW_COLORS = intArrayOf(
    0xFFFF1744.toInt(), 0xFFFF9100.toInt(), 0xFFFFEA00.toInt(), 0xFF00E676.toInt(),
    0xFF00B0FF.toInt(), 0xFF2979FF.toInt(), 0xFFD500F9.toInt(), 0xFFFF1744.toInt(),
)
private val CHROME_COLORS = intArrayOf(
    0xFFFFFFFF.toInt(), 0xFFAEB9C4.toInt(), 0xFFFFFFFF.toInt(), 0xFF5B6670.toInt(), 0xFFE8EEF2.toInt(),
)
private val CHROME_POS = floatArrayOf(0f, 0.44f, 0.5f, 0.56f, 1f)
private val FIRE_COLORS = intArrayOf(
    0xFFFFF59D.toInt(), 0xFFFFD54F.toInt(), 0xFFFF9100.toInt(), 0xFFFF3D00.toInt(), 0xFFC62828.toInt(),
)
private val GOLD_COLORS = intArrayOf(
    0xFFFFF8DC.toInt(), 0xFFFFD54F.toInt(), 0xFFC98A12.toInt(), 0xFFFFE9A3.toInt(), 0xFFB87708.toInt(),
)
private val GOLD_POS = floatArrayOf(0f, 0.36f, 0.52f, 0.64f, 1f)
private val ICE_COLORS = intArrayOf(
    0xFFFFFFFF.toInt(), 0xFFB3ECFF.toInt(), 0xFF4FC3F7.toInt(), 0xFFE1F5FE.toInt(), 0xFF29A8E0.toInt(),
)
private val HOLO_COLORS = intArrayOf(
    0xFFFF9AE0.toInt(), 0xFFB39DFF.toInt(), 0xFF8CF4FF.toInt(), 0xFFB9FFCB.toInt(), 0xFFFFF3A6.toInt(), 0xFFFF9AE0.toInt(),
)
private val LETTER_COLORS = longArrayOf(
    0xFFFF5252, 0xFFFFAB40, 0xFFFFEE58, 0xFF69F0AE, 0xFF40C4FF, 0xFFB388FF, 0xFFFF80AB,
)

private fun argb(color: Long): Int = color.toInt()

/** The single colour that best stands for a fill — used for its glow. */
private fun glowColor(cfg: SignConfig): Int = when (cfg.fillMode) {
    FillMode.RAINBOW, FillMode.CHROME -> 0xFFFFFFFF.toInt()
    FillMode.FIRE -> 0xFFFF6D00.toInt()
    FillMode.GOLD -> 0xFFFFB300.toInt()
    FillMode.ICE -> 0xFF4FC3F7.toInt()
    FillMode.HOLO -> 0xFFC9A6FF.toInt()
    FillMode.SOLID, FillMode.GRADIENT, FillMode.STRIPES, FillMode.NEON, FillMode.LETTERS -> argb(cfg.color1)
}

/** The colour the 3D sides are shaded from. */
private fun sideColor(cfg: SignConfig): Long = when (cfg.fillMode) {
    FillMode.GOLD -> 0xFFC98A12
    FillMode.ICE -> 0xFF29A8E0
    FillMode.HOLO -> 0xFFB39DFF
    else -> cfg.color1
}

/** Blend [color] towards white — the hot core of a neon tube. */
private fun lighten(color: Long, f: Float): Int {
    val i = color.toInt()
    fun ch(shift: Int): Int = ((i ushr shift) and 0xFF).let { (it + (255 - it) * f).toInt() }
    return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
}

private fun darken(color: Long, f: Float): Int {
    val i = color.toInt()
    val r = (((i ushr 16) and 0xFF) * f).toInt()
    val g = (((i ushr 8) and 0xFF) * f).toInt()
    val b = ((i and 0xFF) * f).toInt()
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}

/** Resolve a [SignFont] (+ bold) to a platform [Typeface]; [custom] is the imported font. */
fun signTypeface(font: SignFont, bold: Boolean, custom: Typeface?): Typeface {
    val style = if (bold) Typeface.BOLD else Typeface.NORMAL
    return when (font) {
        SignFont.SANS -> Typeface.create("sans-serif", style)
        SignFont.CONDENSED -> Typeface.create("sans-serif-condensed", style)
        SignFont.SERIF -> Typeface.create("serif", style)
        SignFont.MONO -> Typeface.create("monospace", style)
        SignFont.ROUNDED -> Typeface.create("casual", style)
        SignFont.HAND -> Typeface.create(Typeface.create("cursive", Typeface.NORMAL), style)
        SignFont.CUSTOM -> when {
            custom == null -> Typeface.create("sans-serif", style)
            bold -> Typeface.create(custom, Typeface.BOLD)
            else -> custom
        }
    }
}

private fun baseConfigure(paint: Paint, cfg: SignConfig, sizePx: Float, custom: Typeface?) {
    paint.typeface = signTypeface(cfg.font, cfg.bold, custom)
    paint.textSize = sizePx
    paint.letterSpacing = cfg.letterSpacing
    paint.isAntiAlias = true
}

/** Split [text] into user-perceived characters, so an emoji or accent is never cut in half. */
internal fun graphemes(text: String): List<String> {
    val bi = BreakIterator.getCharacterInstance()
    bi.setText(text)
    val out = ArrayList<String>()
    var start = bi.first()
    var end = bi.next()
    while (end != BreakIterator.DONE) {
        out.add(text.substring(start, end))
        start = end
        end = bi.next()
    }
    return out
}

/** Stack [text] vertically: one grapheme per line, top to bottom (a vertical banner). */
private fun stackVertical(text: String): String = graphemes(text).filter { it != "\n" }.joinToString("\n")

/** Return panel [index] of [count] — [text] split into contiguous grapheme-equal chunks. */
private fun panelSlice(text: String, count: Int, index: Int): String {
    if (count <= 1) return text
    val parts = graphemes(text)
    if (parts.isEmpty()) return text
    // Exact integer partition so the last panel always reaches the end (no float rounding drop).
    val i = index.coerceIn(0, count - 1)
    val start = (i.toLong() * parts.size / count).toInt()
    val end = ((i + 1).toLong() * parts.size / count).toInt()
    return parts.subList(start, end).joinToString("")
}

/** Split [line] into alternating (text, isHighlight) runs around occurrences of [hl]. */
private fun splitSegments(line: String, hl: String): List<Pair<String, Boolean>> {
    if (hl.isBlank()) return listOf(line to false)
    val out = ArrayList<Pair<String, Boolean>>()
    var i = 0
    while (i < line.length) {
        val idx = line.indexOf(hl, i)
        if (idx < 0) {
            out.add(line.substring(i) to false)
            break
        }
        if (idx > i) out.add(line.substring(i, idx) to false)
        out.add(line.substring(idx, idx + hl.length) to true)
        i = idx + hl.length
    }
    return out
}

private const val NEON_TUBE = 0.085f    // fractions of the text size
private const val NEON_CORE = 0.03f

private fun Paint.asTube(width: Float, tubeColor: Int) {
    style = Paint.Style.STROKE
    strokeWidth = width
    strokeJoin = Paint.Join.ROUND
    strokeCap = Paint.Cap.ROUND
    color = tubeColor
}

private const val EXTRUDE_STEP = 0.014f
private const val WAVE_AMP = 0.14f

private fun normalGlowRadius(cfg: SignConfig, sizePx: Float): Float =
    if (cfg.glow) lerp(sizePx * 0.05f, sizePx * 0.26f, cfg.glowStrength) else 0f

private fun highlightGlowRadius(cfg: SignConfig, sizePx: Float): Float =
    if (cfg.highlight.isNotBlank() && cfg.highlightGlow) sizePx * 0.22f else 0f

private fun extrudeDepth(cfg: SignConfig, sizePx: Float): Float =
    if (cfg.emboss3d) 8 * EXTRUDE_STEP * sizePx else 0f

/** Margin around the text that glow, outline, 3D sides and the wave can spill into. */
private fun stampPad(cfg: SignConfig, sizePx: Float): Float =
    maxOf(normalGlowRadius(cfg, sizePx), highlightGlowRadius(cfg, sizePx)) * 2f +
        (if (cfg.outline) cfg.outlineWidth * sizePx else 0f) +
        extrudeDepth(cfg, sizePx) +
        (if (cfg.wavy) WAVE_AMP * sizePx else 0f) +
        sizePx * 0.06f + 2f

/** Bake [cfg] into a [Stamp] for a [screenW] x [screenH] viewport, or null if blank. Pure. */
fun buildStamp(
    cfg: SignConfig,
    screenW: Int,
    screenH: Int,
    customTypeface: Typeface? = null,
): Stamp? {
    if (screenW <= 0 || screenH <= 0) return null

    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    baseConfigure(paint, cfg, REF_SIZE, customTypeface)

    // Apply the stylish-unicode transform only if the device's fonts can render it —
    // otherwise fall back to plain text so we never show missing-glyph boxes.
    val source = panelSlice(cfg.text, cfg.panelCount, cfg.panelIndex)
    val cased = if (cfg.allCaps) source.uppercase(Locale.ROOT) else source
    val useStyle = cfg.textStyle != TextStyleFx.NORMAL && StylishText.isSupported(cfg.textStyle)
    val styled = if (useStyle) StylishText.apply(cased, cfg.textStyle) else cased
    val lines = (if (cfg.verticalText) stackVertical(styled) else styled).split('\n')
    if (lines.all { it.isBlank() }) return null
    val hlCased = if (cfg.allCaps) cfg.highlight.uppercase(Locale.ROOT) else cfg.highlight
    val hl = if (useStyle) StylishText.apply(hlCased, cfg.textStyle) else hlCased

    val fmRef = paint.fontMetrics
    val lineHeightFactor = 1.04f
    val lineHeightRef = (fmRef.descent - fmRef.ascent) * lineHeightFactor
    val blockHeightRef = lineHeightRef * lines.size
    val widthRef = lines.maxOf { paint.measureText(it) }.coerceAtLeast(1f)

    val fitWidthToo = cfg.motion == MotionMode.STATIC ||
        (cfg.motion == MotionMode.SCROLL && cfg.scrollDir.isVertical)
    val heightFraction = lerp(0.16f, 0.92f, cfg.sizeFraction)
    val targetH = screenH * heightFraction
    val sizeForHeight = REF_SIZE * targetH / blockHeightRef
    val sizeForWidth = REF_SIZE * (screenW * 0.96f) / widthRef
    var sizePx = if (fitWidthToo) minOf(sizeForHeight, sizeForWidth) else sizeForHeight
    sizePx = sizePx.coerceIn(10f, screenH.toFloat())
    // The bitmap also holds the glow / outline / 3D margin, and that margin scales with the text.
    // Fit text *plus* margin into the bitmap, or long messages lose their last letters.
    val fullWidth = widthRef * sizePx / REF_SIZE + stampPad(cfg, sizePx) * 2f + extrudeDepth(cfg, sizePx)
    val maxWidth = MAX_STAMP_W - 8f
    if (fullWidth > maxWidth) sizePx *= maxWidth / fullWidth

    paint.textSize = sizePx
    val fm = paint.fontMetrics
    val lineHeight = (fm.descent - fm.ascent) * lineHeightFactor
    val blockHeight = lineHeight * lines.size
    val lineWidths = FloatArray(lines.size) { paint.measureText(lines[it]) }
    val maxLineWidth = (lineWidths.maxOrNull() ?: 1f).coerceAtLeast(1f)

    val normalGlowR = normalGlowRadius(cfg, sizePx)
    val hlGlowR = highlightGlowRadius(cfg, sizePx)
    val outlineWidthPx = if (cfg.outline) cfg.outlineWidth * sizePx else 0f
    val extrudeStep = sizePx * EXTRUDE_STEP
    val extrudeDepth = extrudeDepth(cfg, sizePx)
    val waveAmp = if (cfg.wavy) sizePx * WAVE_AMP else 0f
    val pad = ceil(stampPad(cfg, sizePx)).toInt()

    val bmpW = (ceil(maxLineWidth + extrudeDepth).toInt() + pad * 2).coerceIn(1, MAX_STAMP_W)
    val bmpH = (ceil(blockHeight).toInt() + pad * 2).coerceIn(1, MAX_STAMP_H)

    val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).also { baseConfigure(it, cfg, sizePx, customTypeface); it.style = Paint.Style.FILL }
    when (cfg.fillMode) {
        FillMode.SOLID -> fillPaint.color = argb(cfg.color1)
        FillMode.GRADIENT -> {
            val (x0, y0, x1, y1) = when (cfg.gradientDir) {
                GradientDir.VERTICAL -> listOf(0f, pad.toFloat(), 0f, pad + blockHeight)
                GradientDir.HORIZONTAL -> listOf(pad.toFloat(), 0f, pad + maxLineWidth, 0f)
                GradientDir.DIAGONAL -> listOf(pad.toFloat(), pad.toFloat(), pad + maxLineWidth, pad + blockHeight)
            }
            fillPaint.shader = LinearGradient(x0, y0, x1, y1, argb(cfg.color1), argb(cfg.color2), Shader.TileMode.CLAMP)
        }
        FillMode.RAINBOW -> fillPaint.shader =
            LinearGradient(pad.toFloat(), 0f, pad + maxLineWidth, 0f, RAINBOW_COLORS, null, Shader.TileMode.CLAMP)
        FillMode.CHROME -> fillPaint.shader =
            LinearGradient(0f, pad.toFloat(), 0f, pad + blockHeight, CHROME_COLORS, CHROME_POS, Shader.TileMode.CLAMP)
        FillMode.FIRE -> fillPaint.shader =
            LinearGradient(0f, pad.toFloat(), 0f, pad + blockHeight, FIRE_COLORS, null, Shader.TileMode.CLAMP)
        FillMode.GOLD -> fillPaint.shader =
            LinearGradient(0f, pad.toFloat(), 0f, pad + blockHeight, GOLD_COLORS, GOLD_POS, Shader.TileMode.CLAMP)
        FillMode.ICE -> fillPaint.shader =
            LinearGradient(0f, pad.toFloat(), 0f, pad + blockHeight, ICE_COLORS, null, Shader.TileMode.CLAMP)
        FillMode.HOLO -> fillPaint.shader =
            LinearGradient(pad.toFloat(), pad.toFloat(), pad + maxLineWidth, pad + blockHeight, HOLO_COLORS, null, Shader.TileMode.CLAMP)
        FillMode.STRIPES -> {
            val s = sizePx * 0.13f
            val colors = intArrayOf(argb(cfg.color1), argb(cfg.color1), argb(cfg.color2), argb(cfg.color2))
            fillPaint.shader = LinearGradient(0f, 0f, s, s, colors, floatArrayOf(0f, 0.5f, 0.5f, 1f), Shader.TileMode.REPEAT)
        }
        FillMode.LETTERS -> fillPaint.color = argb(LETTER_COLORS[0])   // recoloured per letter below
        FillMode.NEON -> fillPaint.asTube(sizePx * NEON_CORE, lighten(cfg.color1, 0.78f))
    }
    val neon = cfg.fillMode == FillMode.NEON

    val hlFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).also {
        baseConfigure(it, cfg, sizePx, customTypeface); it.style = Paint.Style.FILL; it.color = argb(cfg.highlightColor)
        if (neon) it.asTube(sizePx * NEON_CORE, lighten(cfg.highlightColor, 0.78f))
    }
    // The coloured glass around the bright core of a neon tube.
    val tubePaint = if (neon) Paint(Paint.ANTI_ALIAS_FLAG).also {
        baseConfigure(it, cfg, sizePx, customTypeface); it.asTube(sizePx * NEON_TUBE, argb(cfg.color1))
    } else null

    val outlinePaint = if (cfg.outline) Paint(Paint.ANTI_ALIAS_FLAG).also {
        baseConfigure(it, cfg, sizePx, customTypeface)
        it.style = Paint.Style.STROKE; it.strokeWidth = outlineWidthPx; it.strokeJoin = Paint.Join.ROUND; it.color = argb(cfg.outlineColor)
        if (cfg.outlineDots) {
            it.strokeCap = Paint.Cap.ROUND
            it.pathEffect = DashPathEffect(floatArrayOf(0.1f, outlineWidthPx * 1.9f + 1f), 0f)
        }
    } else null

    val glowPaint = if (normalGlowR > 0f) Paint(Paint.ANTI_ALIAS_FLAG).also {
        baseConfigure(it, cfg, sizePx, customTypeface); it.style = Paint.Style.FILL
        it.color = glowColor(cfg)
        if (neon) it.asTube(sizePx * NEON_TUBE, argb(cfg.color1))
        it.maskFilter = BlurMaskFilter(normalGlowR, BlurMaskFilter.Blur.NORMAL)
    } else null

    val hlGlowPaint = if (hlGlowR > 0f) Paint(Paint.ANTI_ALIAS_FLAG).also {
        baseConfigure(it, cfg, sizePx, customTypeface); it.style = Paint.Style.FILL; it.color = argb(cfg.highlightColor)
        if (neon) it.asTube(sizePx * NEON_TUBE, argb(cfg.highlightColor))
        it.maskFilter = BlurMaskFilter(hlGlowR, BlurMaskFilter.Blur.NORMAL)
    } else null

    val extrudePaint = if (cfg.emboss3d) Paint(Paint.ANTI_ALIAS_FLAG).also {
        baseConfigure(it, cfg, sizePx, customTypeface); it.style = Paint.Style.FILL
    } else null

    fun drawPiece(text: String, x: Float, y: Float, fillP: Paint, glowP: Paint?, segColor: Long) {
        if (extrudePaint != null) {
            extrudePaint.color = darken(segColor, 0.45f)
            for (i in 8 downTo 1) canvas.drawText(text, x + i * extrudeStep, y + i * extrudeStep, extrudePaint)
        }
        glowP?.let { canvas.drawText(text, x, y, it); canvas.drawText(text, x, y, it) }
        outlinePaint?.let { canvas.drawText(text, x, y, it) }
        tubePaint?.let { it.color = argb(segColor); canvas.drawText(text, x, y, it) }
        canvas.drawText(text, x, y, fillP)
    }

    var highlightCenter: Float? = null
    var colorIdx = 0
    for (i in lines.indices) {
        val baseline = pad - fm.ascent + i * lineHeight
        var x = when (cfg.textAlign) {
            TextAlignH.START -> pad.toFloat()
            TextAlignH.CENTER -> (maxLineWidth - lineWidths[i]) / 2f + pad
            TextAlignH.END -> (maxLineWidth - lineWidths[i]) + pad
        }
        var charIdx = 0
        for ((segText, isHl) in splitSegments(lines[i], hl)) {
            val segW = fillPaint.measureText(segText)
            if (isHl && highlightCenter == null) highlightCenter = (x - pad) + segW / 2f
            val fillP = if (isHl) hlFillPaint else fillPaint
            val glowP = if (isHl) hlGlowPaint ?: glowPaint else glowPaint
            val segColor = if (isHl) cfg.highlightColor else sideColor(cfg)
            val perLetterColor = cfg.fillMode == FillMode.LETTERS && !isHl
            if (cfg.wavy || perLetterColor) {
                var cx = x
                for (g in graphemes(segText)) {
                    var color = segColor
                    if (perLetterColor) {
                        color = LETTER_COLORS[colorIdx % LETTER_COLORS.size]
                        if (g.isNotBlank()) colorIdx++
                        fillPaint.color = argb(color)
                        glowPaint?.color = argb(color)
                    }
                    drawPiece(g, cx, baseline + sin(charIdx * 0.9f) * waveAmp, fillP, glowP, color)
                    cx += fillPaint.measureText(g)
                    charIdx++
                }
            } else {
                drawPiece(segText, x, baseline, fillP, glowP, segColor)
                charIdx += segText.length
            }
            x += segW
        }
    }

    val finalBitmap = if (cfg.led) toLedBitmap(bitmap, lineHeight) else bitmap
    return Stamp(finalBitmap, pad, maxLineWidth, blockHeight, highlightCenter)
}

/** Convert a styled text bitmap into a glowing LED dot-matrix, about 24 dots to a line of text. */
private fun toLedBitmap(src: Bitmap, lineHeight: Float): Bitmap {
    val pitch = (lineHeight / 24f).coerceIn(3f, 40f)
    val radius = pitch * 0.42f
    val w = src.width
    val h = src.height
    val dst = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(dst)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    var gy = pitch / 2f
    while (gy < h) {
        var gx = pitch / 2f
        while (gx < w) {
            val px = src.getPixel(gx.toInt(), gy.toInt())
            if ((px ushr 24) and 0xFF > 30) {
                p.color = px
                c.drawCircle(gx, gy, radius, p)
            }
            gx += pitch
        }
        gy += pitch
    }
    src.recycle()
    return dst
}

internal fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)
