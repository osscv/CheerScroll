package net.dkly.cheerscroll

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.FileProvider
import java.io.File

/**
 * Render [cfg] as one still frame — the gallery thumbnails and the shared picture. Uses the same
 * background, text and particle code as the live sign, so what you see is what you get. Safe to
 * call off the main thread.
 */
fun renderStill(cfg: SignConfig, width: Int, height: Int, customTypeface: Typeface? = null): Bitmap {
    val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    CanvasDrawScope().draw(
        Density(1f), LayoutDirection.Ltr, Canvas(out.asImageBitmap()), Size(width.toFloat(), height.toFloat()),
    ) { drawSignBackground(cfg, STILL_TIME) }

    val canvas = android.graphics.Canvas(out)
    val particles = if (cfg.effect == SignEffect.NONE) null else {
        ParticleField(cfg.effect, cfg.effectEmoji, cfg.effectAmount, cfg.effectSpeed, cfg.effectDir, cfg.particleTrails, width, height)
            .apply { repeat(40) { update(0.03f) } }   // let bursts and swirls take shape
    }
    val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG)   // its alpha ends up as faint as the last particle
    val behind = when (cfg.effectLayer) {
        ParticleLayer.FRONT -> 0
        ParticleLayer.BOTH -> (particles?.n ?: 0) / 2
        ParticleLayer.BEHIND -> particles?.n ?: 0
    }
    particles?.draw(canvas, particlePaint, 0, behind)
    // Hold the text still so the whole message fits in the frame.
    buildStamp(cfg.copy(motion = MotionMode.STATIC), width, height, customTypeface)?.let { stamp ->
        val save = canvas.save()
        if (cfg.mirror) canvas.scale(-1f, 1f, width / 2f, height / 2f)
        canvas.drawBitmap(stamp.bitmap, (width - stamp.bitmap.width) / 2f, (height - stamp.bitmap.height) / 2f, null)
        canvas.restoreToCount(save)
        stamp.recycle()
    }
    particles?.let { it.draw(canvas, particlePaint, behind, it.n) }
    if (cfg.decor) drawCornerStickers(canvas, splitEmojis(cfg.decorEmoji), width.toFloat(), height.toFloat())
    return out
}

/** Decorative emoji in the four corners, cycling through [stickers]. */
internal fun drawCornerStickers(canvas: android.graphics.Canvas, stickers: List<String>, width: Float, height: Float, paint: Paint = Paint(Paint.ANTI_ALIAS_FLAG)) {
    if (stickers.isEmpty()) return
    val size = minOf(width, height) * 0.12f
    val margin = size * 0.75f
    val baseline = size * 0.34f
    paint.textSize = size
    paint.textAlign = Paint.Align.CENTER
    canvas.drawText(stickers[0], margin, margin + baseline, paint)
    canvas.drawText(stickers[1 % stickers.size], width - margin, margin + baseline, paint)
    canvas.drawText(stickers[2 % stickers.size], margin, height - margin + baseline, paint)
    canvas.drawText(stickers[3 % stickers.size], width - margin, height - margin + baseline, paint)
}

/** Save [cfg] as a PNG in the app's cache and return the share sheet intent for it. Blocking. */
fun pictureShareIntent(context: Context, cfg: SignConfig, customTypeface: Typeface?): Intent {
    val portrait = cfg.orientation == SignOrientation.PORTRAIT
    val bitmap = renderStill(cfg, if (portrait) 1080 else 1920, if (portrait) 1920 else 1080, customTypeface)
    val file = File(File(context.cacheDir, "shared").apply { mkdirs() }, "cheerscroll-sign.png")
    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    bitmap.recycle()
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newUri(context.contentResolver, "CheerScroll", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return Intent.createChooser(send, context.getString(R.string.share_subject)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

private const val STILL_TIME = 1.7f
