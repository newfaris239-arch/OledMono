package com.oledmono.app.data.icons

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import kotlin.math.roundToInt

/**
 * Turns any app's launcher icon into a "black rounded square + white glyph" tile.
 *
 * Glyph source, best to worst:
 *  1. The app's own monochrome layer (Android 13+ themed-icon layer).
 *  2. The adaptive-icon foreground, flattened to a white silhouette.
 *  3. A legacy icon, flattened the same way (only if it has real transparency).
 *  4. The app's first letter, if the artwork is a full-bleed image that would become a blob.
 */
object IconRenderer {

    /** Forces every sufficiently opaque pixel to pure white; soft shadows are thresholded away. */
    private val WHITE_MASK = ColorMatrixColorFilter(
        ColorMatrix(
            floatArrayOf(
                0f, 0f, 0f, 0f, 255f,
                0f, 0f, 0f, 0f, 255f,
                0f, 0f, 0f, 0f, 255f,
                0f, 0f, 0f, 4f, -300f,
            )
        )
    )

    fun render(context: Context, app: AppEntry, sizePx: Int, style: IconStyle): Bitmap {
        val s = sizePx.toFloat()
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val radius = s * style.cornerFraction

        canvas.drawRoundRect(
            RectF(0f, 0f, s, s), radius, radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK },
        )

        val glyph = silhouette(context, app, sizePx)
        if (glyph != null) {
            canvas.drawBitmap(glyph, 0f, 0f, null)
            glyph.recycle()
        } else {
            drawInitial(canvas, app.label, s)
        }

        if (style.showBorder) {
            val sw = maxOf(2f, s * 0.022f)
            val half = sw / 2f
            canvas.drawRoundRect(
                RectF(half, half, s - half, s - half), radius - half, radius - half,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(150, 255, 255, 255)
                    this.style = Paint.Style.STROKE
                    strokeWidth = sw
                },
            )
        }
        return out
    }

    private fun silhouette(context: Context, app: AppEntry, sizePx: Int): Bitmap? {
        val source: Drawable = try {
            context.packageManager.getActivityIcon(app.component)
        } catch (e: Exception) {
            return null
        }

        val layer: Drawable
        val inset: Float
        val maxCoverage: Float
        if (source is AdaptiveIconDrawable) {
            val mono = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) source.monochrome else null
            layer = mono ?: source.foreground ?: return null
            inset = 0f            // adaptive layers already carry their own safe-zone padding
            maxCoverage = 0.70f
        } else {
            layer = source
            inset = 0.20f         // legacy art fills its bounds, so shrink it into the tile
            maxCoverage = 0.55f
        }

        val raw = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val pad = (sizePx * inset).roundToInt()
        val d = layer.mutate()
        d.setBounds(pad, pad, sizePx - pad, sizePx - pad)
        d.draw(Canvas(raw))

        // Coverage heuristic: a real glyph leaves lots of transparency; a photo/gradient does not.
        val pixels = IntArray(sizePx * sizePx)
        raw.getPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        val opaque = pixels.count { (it ushr 24) > 128 }
        val area = ((sizePx - 2 * pad).toFloat()).let { it * it }
        if (opaque < 20 || opaque / area > maxCoverage) {
            raw.recycle()
            return null
        }

        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(
            raw, 0f, 0f,
            Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = WHITE_MASK },
        )
        raw.recycle()
        return out
    }

    private fun drawInitial(canvas: Canvas, label: String, s: Float) {
        val letter = label.trim().firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "\u2022"
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = s * 0.46f
        }
        val y = s / 2f - (p.fontMetrics.ascent + p.fontMetrics.descent) / 2f
        canvas.drawText(letter, s / 2f, y, p)
    }
}
