package com.oledmono.app.data.icons

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Lists launchable apps and renders (and caches) their monochrome tiles. */
class IconRepository(private val context: Context) {

    private val cache = LruCache<String, Bitmap>(96)

    /** Requires the <queries> LAUNCHER intent in the manifest on Android 11+. */
    suspend fun loadApps(): List<AppEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        @Suppress("DEPRECATION")
        val resolved = pm.queryIntentActivities(intent, 0)
        resolved
            .map { AppEntry(it.loadLabel(pm).toString(), it.activityInfo.packageName, it.activityInfo.name) }
            .distinctBy { it.key }
            .sortedBy { it.label.lowercase() }
    }

    suspend fun tile(app: AppEntry, sizePx: Int, style: IconStyle): Bitmap {
        val key = "${app.key}@$sizePx@${style.showBorder}@${style.cornerFraction}"
        cache.get(key)?.let { return it }
        return withContext(Dispatchers.Default) {
            IconRenderer.render(context, app, sizePx, style)
        }.also { cache.put(key, it) }
    }
}
