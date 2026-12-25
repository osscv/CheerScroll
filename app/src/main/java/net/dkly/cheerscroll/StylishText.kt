package net.dkly.cheerscroll

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint

/**
 * "Stylish text" — maps ASCII letters/digits to decorative Unicode look-alikes (math bold,
 * script, fraktur, double-struck, monospace, full-width, circled…), like the stylish-text
 * generators. Pure string transform, so it composes with every render mode (scroll, LED,
 * particles). Non-ASCII (中文, emoji) passes through untouched; styles the device can't render
 * are filtered out / fall back to plain text, so a missing-glyph box is never shown.
 */
enum class TextStyleFx { NORMAL, BOLD, ITALIC, BOLD_ITALIC, SCRIPT, FRAKTUR, DOUBLE_STRUCK, MONO, WIDE, CIRCLED }

object StylishText {

    private class Spec(
        val upper: Int,
        val lower: Int,
        val digit: Int,          // base for 0-9, or 0 to leave digits unchanged
        val circledDigit: Boolean = false,
        val exceptions: Map<Char, Int> = emptyMap(),
    )

    private val specs: Map<TextStyleFx, Spec> = mapOf(
        TextStyleFx.BOLD to Spec(0x1D400, 0x1D41A, 0x1D7CE),
        TextStyleFx.ITALIC to Spec(0x1D434, 0x1D44E, 0, exceptions = mapOf('h' to 0x210E)),
        TextStyleFx.BOLD_ITALIC to Spec(0x1D468, 0x1D482, 0),
        TextStyleFx.SCRIPT to Spec(
            0x1D49C, 0x1D4B6, 0,
            exceptions = mapOf(
                'B' to 0x212C, 'E' to 0x2130, 'F' to 0x2131, 'H' to 0x210B, 'I' to 0x2110,
                'L' to 0x2112, 'M' to 0x2133, 'R' to 0x211B, 'e' to 0x212F, 'g' to 0x210A, 'o' to 0x2134,
            ),
        ),
        TextStyleFx.FRAKTUR to Spec(
            0x1D504, 0x1D51E, 0,
            exceptions = mapOf('C' to 0x212D, 'H' to 0x210C, 'I' to 0x2111, 'R' to 0x211C, 'Z' to 0x2128),
        ),
        TextStyleFx.DOUBLE_STRUCK to Spec(
            0x1D538, 0x1D552, 0x1D7D8,
            exceptions = mapOf(
                'C' to 0x2102, 'H' to 0x210D, 'N' to 0x2115, 'P' to 0x2119,
                'Q' to 0x211A, 'R' to 0x211D, 'Z' to 0x2124,
            ),
        ),
        TextStyleFx.MONO to Spec(0x1D670, 0x1D68A, 0x1D7F6),
        TextStyleFx.WIDE to Spec(0xFF21, 0xFF41, 0xFF10),
        TextStyleFx.CIRCLED to Spec(0x24B6, 0x24D0, 0, circledDigit = true),
    )

    fun apply(text: String, style: TextStyleFx): String {
        val spec = specs[style] ?: return text
        val sb = StringBuilder(text.length)
        for (ch in text) sb.appendCodePoint(mapChar(ch, spec))
        return sb.toString()
    }

    private fun mapChar(ch: Char, spec: Spec): Int {
        spec.exceptions[ch]?.let { return it }
        return when {
            ch in 'A'..'Z' -> spec.upper + (ch - 'A')
            ch in 'a'..'z' -> spec.lower + (ch - 'a')
            ch in '0'..'9' -> when {
                spec.circledDigit -> if (ch == '0') 0x24EA else 0x2460 + (ch - '1')
                spec.digit != 0 -> spec.digit + (ch - '0')
                else -> ch.code
            }
            else -> ch.code
        }
    }

    /** Styles backed by fonts present on every Android device (no missing-glyph risk). */
    val safeStyles = listOf(TextStyleFx.NORMAL, TextStyleFx.CIRCLED, TextStyleFx.WIDE)

    private val supportCache = java.util.concurrent.ConcurrentHashMap<TextStyleFx, Boolean>()

    /**
     * True if the device's fonts actually *render* this style (not just claim coverage).
     * Some fonts report hasGlyph = true yet draw a .notdef box, so we render the styled 'A'
     * and 'B': if they are non-empty and not identical, real distinct glyphs exist (if both
     * were the missing-glyph box they would be pixel-identical). Cached per style.
     */
    fun isSupported(style: TextStyleFx): Boolean {
        if (style == TextStyleFx.NORMAL) return true
        return supportCache.getOrPut(style) { rendersRealGlyph(style) }
    }

    private fun rendersRealGlyph(style: TextStyleFx): Boolean = try {
        val sz = 24
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 18f; textAlign = Paint.Align.CENTER }
        fun inkMask(str: String): BooleanArray {
            val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
            Canvas(bmp).drawText(str, sz / 2f, sz * 0.75f, paint)
            val px = IntArray(sz * sz)
            bmp.getPixels(px, 0, sz, 0, 0, sz, sz)
            bmp.recycle()
            return BooleanArray(px.size) { (px[it] ushr 24) and 0xFF > 32 }
        }
        // Compare the styled 'A' against the device's missing-glyph box (a guaranteed-unassigned
        // codepoint). If their ink overlaps heavily, the style is just rendering as boxes (tofu).
        val a = inkMask(apply("A", style))
        if (a.none { it }) return false
        val box = inkMask(String(Character.toChars(0xF0000)))
        val inter = a.indices.count { a[it] && box[it] }
        val union = a.count { it } + box.count { it } - inter
        val jaccard = if (union == 0) 0f else inter.toFloat() / union
        jaccard < 0.6f
    } catch (e: Exception) {
        false
    }
}
