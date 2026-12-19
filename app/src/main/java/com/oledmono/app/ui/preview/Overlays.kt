package com.oledmono.app.ui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oledmono.app.data.wallpaper.WallpaperSpec
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class HomeLayout(val label: String) { DIAGONAL("Diagonal"), GRID("Grid"), LIST("List") }

/** Text colour that stays legible: black on the white sheet, white on the black sheet. */
private fun inkAt(spec: WallpaperSpec, x: Float, y: Float): Color {
    if (!spec.isTorn) return Color.White
    val aboveTear = y < spec.tearYAt(x)
    val topIsWhite = spec.inverted
    return if (aboveTear == topIsWhite) Color.Black else Color.White
}

/** Lock-screen mock: clock, date, "It's Wednesday." block, temperature + battery, big day number. */
@Composable
fun BoxScope.LockOverlay(u: Float, spec: WallpaperSpec, now: LocalDateTime, battery: BatteryInfo) {
    val loc = Locale.getDefault()
    val topInk = inkAt(spec, 0.5f, 0.08f)
    val blockInk = inkAt(spec, 0.2f, 0.45f.coerceAtMost(spec.tearYAt(0.3f) - 0.05f))

    // Clock block (top centre)
    Column(
        Modifier.align(Alignment.TopCenter).padding(top = (44 * u).dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(now.format(DateTimeFormatter.ofPattern("HH:mm", loc)), color = topInk,
            fontSize = (34 * u).sp, fontWeight = FontWeight.Bold)
        Text(now.format(DateTimeFormatter.ofPattern("EEE MMM d", loc)), color = topInk,
            fontSize = (11 * u).sp)
        Text("\u00D7 \u00D7", color = topInk, fontSize = (12 * u).sp, fontWeight = FontWeight.Bold)
    }

    // Widget block, anchored just above the tear so it always sits on the correct sheet.
    val topDp = ((spec.tearYAt(0.3f) * 780f - 185f).coerceAtLeast(120f) * u).dp
    Column(Modifier.align(Alignment.TopStart).padding(start = (26 * u).dp, top = topDp)) {
        Text("It\u2019s ${now.format(DateTimeFormatter.ofPattern("EEEE", loc))}.", color = blockInk,
            fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = (20 * u).sp)
        Text(now.format(DateTimeFormatter.ofPattern("MMMM", loc)).uppercase(loc), color = blockInk,
            fontWeight = FontWeight.Bold, fontSize = (15 * u).sp,
            modifier = Modifier.padding(top = (6 * u).dp))

        Column(Modifier.padding(top = (14 * u).dp)) {
            val temp = battery.tempC?.let { "%.0f\u00B0C".format(it) } ?: "\u2014"
            Text("\u2022 BATTERY TEMP \u2022 $temp", color = blockInk, fontSize = (8 * u).sp)
            Text("\u2022 BATTERY \u2022 ${battery.percent}%${if (battery.charging) " \u26A1" else ""}",
                color = blockInk, fontSize = (8 * u).sp, modifier = Modifier.padding(top = (4 * u).dp))
        }

        // OLED battery bar: unlit track at 30% ink, lit fill = charge level
        Box(Modifier.padding(top = (8 * u).dp).width((90 * u).dp).height((3 * u).dp)
            .background(blockInk.copy(alpha = 0.3f))) {
            Box(Modifier.fillMaxWidth(battery.percent / 100f).height((3 * u).dp).background(blockInk))
        }

        Text(now.dayOfMonth.toString(), color = blockInk, fontSize = (54 * u).sp,
            fontWeight = FontWeight.Light, modifier = Modifier.padding(top = (6 * u).dp))
    }
}

private val GLYPHS = Glyph.entries

/** Home-screen mock with three icon layouts. Tiles are generic glyphs, not real app artwork. */
@Composable
fun BoxScope.HomeOverlay(u: Float, spec: WallpaperSpec, layout: HomeLayout, now: LocalDateTime) {
    val frameW = 360f
    val frameH = 780f
    val tile = 54f

    when (layout) {
        HomeLayout.DIAGONAL -> {
            // Tiles follow the tear: a two-row zig-zag just below it (above it if the sheet is inverted).
            val side = if (spec.inverted) -1f else 1f
            GLYPHS.forEachIndexed { k, glyph ->
                val xf = 0.20f + 0.095f * k
                val off = 0.075f + (k % 2) * 0.10f
                val yf = (spec.tearYAt(xf) + side * off).coerceIn(0.08f, 0.92f)
                MockTile(
                    glyph, (tile * u).dp,
                    Modifier.align(Alignment.TopStart)
                        .offset(x = ((xf * frameW - tile / 2) * u).dp, y = ((yf * frameH - tile / 2) * u).dp)
                )
            }
        }

        HomeLayout.GRID -> Column(
            Modifier.align(Alignment.BottomCenter).padding(bottom = (34 * u).dp),
            verticalArrangement = Arrangement.spacedBy((16 * u).dp),
        ) {
            for (row in 0 until 2) {
                Row(horizontalArrangement = Arrangement.spacedBy((16 * u).dp)) {
                    for (col in 0 until 4) MockTile(GLYPHS[row * 4 + col], (tile * u).dp)
                }
            }
        }

        HomeLayout.LIST -> {
            val names = listOf("Browser", "Video", "Analytics", "Store", "Player", "Streaming", "Settings", "Chat")
            Column(
                Modifier.align(Alignment.TopStart).padding(start = (26 * u).dp, top = (190 * u).dp),
                verticalArrangement = Arrangement.spacedBy((8 * u).dp),
            ) {
                Text(now.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())),
                    color = inkAt(spec, 0.2f, 0.2f), fontSize = (9 * u).sp,
                    modifier = Modifier.padding(bottom = (4 * u).dp))
                GLYPHS.forEachIndexed { i, glyph ->
                    val yf = (190f + 24f + i * 42f) / frameH
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MockTile(glyph, (30 * u).dp)
                        Text(names[i], color = inkAt(spec, 0.3f, yf), fontSize = (10 * u).sp,
                            modifier = Modifier.padding(start = (10 * u).dp))
                    }
                }
            }
        }
    }
}
