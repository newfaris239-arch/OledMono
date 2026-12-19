package com.oledmono.app.data.wallpaper

import android.graphics.Bitmap
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Curated catalog + off-main-thread rendering with a small thumbnail cache. */
class WallpaperRepository {

    val all: List<WallpaperSpec> = listOf(
        // ---- Pure OLED black ----
        WallpaperSpec("void", "Void", WallpaperKind.PURE_BLACK),
        WallpaperSpec("frame", "Hairline", WallpaperKind.PURE_BLACK, decor = Decor.HAIRLINE_FRAME),
        WallpaperSpec("marks", "Marks", WallpaperKind.PURE_BLACK, decor = Decor.CROSS_MARKS),
        // ---- Torn paper ----
        WallpaperSpec("tear_classic", "Classic Tear", WallpaperKind.TORN_PAPER, seed = 24, tearStartY = 0.64f, tearEndY = 0.36f),
        WallpaperSpec("tear_steep", "Steep Rip", WallpaperKind.TORN_PAPER, seed = 7, tearStartY = 0.80f, tearEndY = 0.30f, roughness = 1.3f),
        WallpaperSpec("tear_gentle", "Gentle Rip", WallpaperKind.TORN_PAPER, seed = 3, tearStartY = 0.55f, tearEndY = 0.45f, roughness = 0.8f),
        WallpaperSpec("tear_low", "Low Horizon", WallpaperKind.TORN_PAPER, seed = 19, tearStartY = 0.78f, tearEndY = 0.70f, roughness = 1.1f),
        WallpaperSpec("tear_inverted", "Inverted Tear", WallpaperKind.TORN_PAPER, seed = 11, tearStartY = 0.66f, tearEndY = 0.34f, inverted = true),
        WallpaperSpec("tear_inv_steep", "Inverted Steep", WallpaperKind.TORN_PAPER, seed = 31, tearStartY = 0.32f, tearEndY = 0.72f, roughness = 1.2f, inverted = true),
    )

    val pureBlack: List<WallpaperSpec> get() = all.filter { it.kind == WallpaperKind.PURE_BLACK }
    val torn: List<WallpaperSpec> get() = all.filter { it.kind == WallpaperKind.TORN_PAPER }

    fun byId(id: String): WallpaperSpec? = all.firstOrNull { it.id == id }

    private val thumbs = LruCache<String, Bitmap>(24)

    suspend fun render(spec: WallpaperSpec, width: Int, height: Int): Bitmap =
        withContext(Dispatchers.Default) { WallpaperRenderer.render(spec, width, height) }

    suspend fun thumbnail(spec: WallpaperSpec): Bitmap {
        thumbs.get(spec.id)?.let { return it }
        return render(spec, 270, 585).also { thumbs.put(spec.id, it) }
    }
}
