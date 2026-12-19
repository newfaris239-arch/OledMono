package com.oledmono.app.ui.preview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp

/** Simple vector stand-ins for app glyphs in the layout preview (no real app artwork is used). */
enum class Glyph { BOLT, PLAY, GEAR, SPARK, CROSS, COMPASS, CHAT, RING }

fun DrawScope.drawGlyph(glyph: Glyph, color: Color) {
    val s = size.minDimension
    val sw = s * 0.07f
    fun p(x: Float, y: Float) = Offset(x * s, y * s)
    val stroke = Stroke(width = sw, cap = StrokeCap.Round)

    when (glyph) {
        Glyph.BOLT -> drawPath(Path().apply {
            moveTo(p(0.55f, 0.15f).x, p(0.55f, 0.15f).y)
            lineTo(0.30f * s, 0.55f * s); lineTo(0.48f * s, 0.55f * s)
            lineTo(0.42f * s, 0.85f * s); lineTo(0.72f * s, 0.42f * s)
            lineTo(0.53f * s, 0.42f * s); close()
        }, color)

        Glyph.PLAY -> drawPath(Path().apply {
            moveTo(0.38f * s, 0.28f * s); lineTo(0.38f * s, 0.72f * s); lineTo(0.74f * s, 0.50f * s); close()
        }, color)

        Glyph.GEAR -> {
            drawCircle(color, radius = s * 0.21f, center = center, style = stroke)
            drawCircle(color, radius = s * 0.06f, center = center)
            for (i in 0 until 8) {
                rotate(i * 45f, pivot = center) {
                    drawLine(color, p(0.5f, 0.18f), p(0.5f, 0.10f), strokeWidth = sw * 1.4f, cap = StrokeCap.Round)
                }
            }
        }

        Glyph.SPARK -> drawPath(Path().apply {
            moveTo(0.5f * s, 0.16f * s)
            quadraticBezierTo(0.5f * s, 0.5f * s, 0.84f * s, 0.5f * s)
            quadraticBezierTo(0.5f * s, 0.5f * s, 0.5f * s, 0.84f * s)
            quadraticBezierTo(0.5f * s, 0.5f * s, 0.16f * s, 0.5f * s)
            quadraticBezierTo(0.5f * s, 0.5f * s, 0.5f * s, 0.16f * s)
            close()
        }, color)

        Glyph.CROSS -> {
            drawLine(color, p(0.3f, 0.3f), p(0.7f, 0.7f), strokeWidth = sw * 1.6f, cap = StrokeCap.Round)
            drawLine(color, p(0.7f, 0.3f), p(0.3f, 0.7f), strokeWidth = sw * 1.6f, cap = StrokeCap.Round)
        }

        Glyph.COMPASS -> {
            drawCircle(color, radius = s * 0.26f, center = center, style = stroke)
            drawLine(color, p(0.28f, 0.72f), p(0.72f, 0.28f), strokeWidth = sw, cap = StrokeCap.Round)
        }

        Glyph.CHAT -> {
            drawRoundRect(
                color, topLeft = p(0.26f, 0.28f), size = Size(0.48f * s, 0.36f * s),
                cornerRadius = CornerRadius(s * 0.10f), style = stroke,
            )
            drawLine(color, p(0.36f, 0.64f), p(0.34f, 0.76f), strokeWidth = sw, cap = StrokeCap.Round)
        }

        Glyph.RING -> {
            drawCircle(color, radius = s * 0.24f, center = center, style = stroke)
            drawCircle(color, radius = s * 0.06f, center = center)
        }
    }
}

/** Black rounded tile with optional hairline border and a white glyph. */
@Composable
fun MockTile(glyph: Glyph, tile: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(tile)) {
        val r = CornerRadius(this.size.minDimension * 0.24f)
        drawRoundRect(Color.Black, cornerRadius = r)
        drawRoundRect(
            Color.White.copy(alpha = 0.35f), cornerRadius = r,
            style = Stroke(width = this.size.minDimension * 0.025f),
        )
        drawGlyph(glyph, Color.White)
    }
}
