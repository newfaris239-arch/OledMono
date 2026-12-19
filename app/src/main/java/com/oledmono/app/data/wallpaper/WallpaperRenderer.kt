package com.oledmono.app.data.wallpaper

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RectF
import java.util.Random
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Procedural renderer for the wallpaper catalog.
 *
 * - PURE_BLACK fills with exactly #000000 (pixels fully off on OLED).
 * - TORN_PAPER draws a jagged diagonal tear: a black sheet over a white sheet, a light fibre rim
 *   along the torn edge, and a soft drop shadow cast onto the lower sheet.
 *
 * Rendering is deterministic per [WallpaperSpec.seed].
 */
object WallpaperRenderer {

    private const val FIBRE_LIGHT = 0xFFEFEFEF.toInt()
    private const val FIBRE_DARK = 0xFF2A2A2A.toInt()

    fun render(spec: WallpaperSpec, width: Int, height: Int): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        when (spec.kind) {
            WallpaperKind.PURE_BLACK -> {
                canvas.drawColor(Color.BLACK)
                drawDecor(canvas, spec.decor, width.toFloat(), height.toFloat())
            }
            WallpaperKind.TORN_PAPER -> drawTorn(canvas, spec, width.toFloat(), height.toFloat())
        }
        return bmp
    }

    private fun drawDecor(c: Canvas, decor: Decor, w: Float, h: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(150, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        when (decor) {
            Decor.NONE -> Unit
            Decor.HAIRLINE_FRAME -> {
                p.strokeWidth = w * 0.003f
                val inset = w * 0.035f
                c.drawRoundRect(RectF(inset, inset, w - inset, h - inset), w * 0.08f, w * 0.08f, p)
            }
            Decor.CROSS_MARKS -> {
                p.strokeWidth = w * 0.004f
                val cy = h * 0.94f
                val r = w * 0.012f
                for (cx in listOf(w * 0.47f, w * 0.53f)) {
                    c.drawLine(cx - r, cy - r, cx + r, cy + r, p)
                    c.drawLine(cx - r, cy + r, cx + r, cy - r, p)
                }
            }
        }
    }

    private fun drawTorn(c: Canvas, spec: WallpaperSpec, w: Float, h: Float) {
        val rnd = Random(spec.seed)
        val topColor = if (spec.inverted) Color.WHITE else Color.BLACK
        val bottomColor = if (spec.inverted) Color.BLACK else Color.WHITE
        val fibreColor = if (spec.inverted) FIBRE_DARK else FIBRE_LIGHT

        c.drawColor(bottomColor)

        val pad = w * 0.05f
        val ax = -pad
        val ay = h * spec.tearStartY
        val bx = w + pad
        val by = h * spec.tearEndY
        val amp = w * 0.012f * spec.roughness
        val tear = tearPoints(ax, ay, bx, by, amp, rnd)

        // Upper sheet polygon (everything above the tear line).
        val upper = Path().apply {
            moveTo(tear.first().x, tear.first().y)
            for (i in 1 until tear.size) lineTo(tear[i].x, tear[i].y)
            lineTo(bx, -pad)
            lineTo(ax, -pad)
            close()
        }
        val upperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = topColor
            // A black shadow on a black lower sheet would be invisible, so only cast it for the
            // black-over-white variant.
            if (!spec.inverted) setShadowLayer(w * 0.022f, 0f, w * 0.012f, Color.argb(150, 0, 0, 0))
        }
        c.drawPath(upper, upperPaint)

        // Fibre rim: a jagged strip hugging the tear on the upper sheet's side.
        val dx = bx - ax
        val dy = by - ay
        val len = hypot(dx, dy)
        val upX = dy / len   // unit normal pointing toward smaller y (the upper sheet)
        val upY = -dx / len
        val fw = w * 0.010f
        val rim = tear.map { pt ->
            val d = fw * (0.4f + rnd.nextFloat() * 1.2f)
            PointF(pt.x + upX * d, pt.y + upY * d)
        }
        val fibre = Path().apply {
            moveTo(tear.first().x, tear.first().y)
            for (i in 1 until tear.size) lineTo(tear[i].x, tear[i].y)
            for (i in rim.indices.reversed()) lineTo(rim[i].x, rim[i].y)
            close()
        }
        c.drawPath(fibre, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fibreColor })
    }

    /** Straight line from A to B displaced along its normal by layered sines + random jitter. */
    private fun tearPoints(
        ax: Float, ay: Float, bx: Float, by: Float,
        amp: Float, rnd: Random, segments: Int = 160,
    ): List<PointF> {
        val dx = bx - ax
        val dy = by - ay
        val len = hypot(dx, dy)
        val nx = dy / len
        val ny = -dx / len
        val p1 = rnd.nextFloat() * 6.2831f
        val p2 = rnd.nextFloat() * 6.2831f
        val p3 = rnd.nextFloat() * 6.2831f
        return List(segments + 1) { i ->
            val t = i / segments.toFloat()
            val wobble = sin(t * 9f + p1) * amp * 1.6f +
                sin(t * 23f + p2) * amp * 0.9f +
                sin(t * 61f + p3) * amp * 0.45f
            val jag = (rnd.nextFloat() - 0.5f) * amp * 1.1f
            val off = wobble + jag
            PointF(ax + dx * t + nx * off, ay + dy * t + ny * off)
        }
    }
}
