package com.oledmono.app.data.wallpaper

enum class WallpaperKind { PURE_BLACK, TORN_PAPER }

/** Minimal decoration for pure-black wallpapers. Few lit pixels = OLED friendly. */
enum class Decor { NONE, HAIRLINE_FRAME, CROSS_MARKS }

/**
 * Describes a procedurally generated wallpaper. Nothing is bundled as a bitmap: wallpapers are
 * rendered at the exact device resolution, so they are crisp and the APK stays tiny.
 *
 * Tear geometry is expressed as screen fractions: the tear runs from (0, tearStartY) to (1, tearEndY).
 */
data class WallpaperSpec(
    val id: String,
    val title: String,
    val kind: WallpaperKind,
    val seed: Long = 0L,
    val tearStartY: Float = 0.62f,
    val tearEndY: Float = 0.38f,
    val roughness: Float = 1f,
    /** false = black on top / white below (like the reference). true = flipped. */
    val inverted: Boolean = false,
    val decor: Decor = Decor.NONE,
) {
    /** Y (0..1) of the tear line at horizontal position x (0..1). */
    fun tearYAt(x: Float): Float = tearStartY + (tearEndY - tearStartY) * x

    val isTorn: Boolean get() = kind == WallpaperKind.TORN_PAPER
}
