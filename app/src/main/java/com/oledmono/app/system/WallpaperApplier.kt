package com.oledmono.app.system

import android.app.WallpaperManager
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.math.max

enum class ApplyTarget(val label: String, val phrase: String) {
    HOME("Home", "home screen"),
    LOCK("Lock", "lock screen"),
    BOTH("Both", "home & lock screens"),
}

sealed interface ApplyResult {
    data object Success : ApplyResult
    data class Failure(val reason: String) : ApplyResult
}

/** Sets wallpapers through the public [WallpaperManager] API (needs only the SET_WALLPAPER normal permission). */
class WallpaperApplier(private val context: Context) {

    private val wm: WallpaperManager = WallpaperManager.getInstance(context)

    /** Render size: at least the screen, and at least what the system asks for. */
    fun targetSize(): Pair<Int, Int> {
        val dm = context.resources.displayMetrics
        return max(dm.widthPixels, wm.desiredMinimumWidth) to max(dm.heightPixels, wm.desiredMinimumHeight)
    }

    suspend fun apply(bitmap: Bitmap, target: ApplyTarget): ApplyResult = withContext(Dispatchers.IO) {
        if (!wm.isWallpaperSupported) return@withContext ApplyResult.Failure("This device does not support wallpapers.")
        if (!wm.isSetWallpaperAllowed) return@withContext ApplyResult.Failure("Wallpaper changes are blocked by device policy.")

        val flags = when (target) {
            ApplyTarget.HOME -> WallpaperManager.FLAG_SYSTEM
            ApplyTarget.LOCK -> WallpaperManager.FLAG_LOCK
            ApplyTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
        }
        try {
            wm.setBitmap(bitmap, null, true, flags)
            ApplyResult.Success
        } catch (e: SecurityException) {
            ApplyResult.Failure("Permission denied by the system.")
        } catch (e: IOException) {
            ApplyResult.Failure("Could not write the wallpaper: ${e.message}")
        }
    }

    /**
     * Fallback for OEM skins (e.g. MIUI/HyperOS, some One UI builds) that ignore FLAG_LOCK:
     * hands the image to the system "Set as…" flow, where the user picks Home/Lock themselves.
     */
    suspend fun buildSetAsIntent(bitmap: Bitmap): Intent = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "wallpaper_pick.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)

        val attach = Intent(Intent.ACTION_ATTACH_DATA).apply {
            addCategory(Intent.CATEGORY_DEFAULT)
            setDataAndType(uri, "image/png")
            clipData = ClipData.newRawUri("wallpaper", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        Intent.createChooser(attach, "Set as…").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
