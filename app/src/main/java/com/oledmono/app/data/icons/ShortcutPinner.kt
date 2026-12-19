package com.oledmono.app.data.icons

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat

/**
 * Launcher-agnostic workaround: pins a *new* home-screen shortcut that launches the target app
 * but shows our monochrome tile. This adds an icon; it can never replace or hide the original app icon.
 */
object ShortcutPinner {

    fun isSupported(context: Context): Boolean =
        ShortcutManagerCompat.isRequestPinShortcutSupported(context)

    /** @return true if the launcher accepted the request (the user still confirms in a system dialog). */
    fun pin(context: Context, app: AppEntry, tile: Bitmap): Boolean {
        val launch = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(app.component)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        val info = ShortcutInfoCompat.Builder(context, "mono_${app.key}")
            .setShortLabel(app.label)
            .setLongLabel(app.label)
            .setIcon(IconCompat.createWithBitmap(tile))
            .setIntent(launch)
            .build()

        return ShortcutManagerCompat.requestPinShortcut(context, info, null)
    }
}
