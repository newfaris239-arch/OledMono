package com.oledmono.app.system

import android.Manifest
import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.oledmono.app.data.icons.ShortcutPinner

data class SetupStatus(
    /** SET_WALLPAPER is an install-time permission; this is true unless something is badly wrong. */
    val setWallpaperPermission: Boolean,
    /** Device supports wallpapers and policy (work profile / MDM) does not forbid changing them. */
    val wallpaperAllowed: Boolean,
    val pinShortcutSupported: Boolean,
    val launcherLabel: String?,
    val launcherPackage: String?,
    /** Current launcher is known to support third-party icon packs. */
    val launcherSupportsIconPacks: Boolean,
)

/** Central place for every capability check the onboarding screen displays. */
class PermissionManager(private val context: Context) {

    fun check(): SetupStatus {
        val wm = WallpaperManager.getInstance(context)
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.SET_WALLPAPER) ==
            PackageManager.PERMISSION_GRANTED

        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = context.packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
        val pkg = resolved?.activityInfo?.packageName?.takeIf { it != "android" } // "android" = chooser, no default set
        val label = if (pkg != null) resolved?.loadLabel(context.packageManager)?.toString() else null

        return SetupStatus(
            setWallpaperPermission = granted,
            wallpaperAllowed = wm.isWallpaperSupported && wm.isSetWallpaperAllowed,
            pinShortcutSupported = ShortcutPinner.isSupported(context),
            launcherLabel = label,
            launcherPackage = pkg,
            launcherSupportsIconPacks = pkg != null && ICON_PACK_LAUNCHERS.any { pkg.startsWith(it) },
        )
    }

    /** Opens the system "Default home app" screen so the user can switch launcher. */
    fun homeSettingsIntent(): Intent = Intent(Settings.ACTION_HOME_SETTINGS)

    private companion object {
        /** Launchers that load third-party icon packs. Pixel Launcher and stock One UI Home do not. */
        val ICON_PACK_LAUNCHERS = listOf(
            "com.teslacoilsw.launcher",        // Nova
            "app.lawnchair",                   // Lawnchair
            "bitpit.launcher",                 // Niagara
            "ginlemon.flowerfree",             // Smart Launcher
            "ginlemon.flowerpro",
            "com.actionlauncher.playstore",    // Action Launcher
            "com.microsoft.launcher",          // Microsoft Launcher
            "org.lineageos.trebuchet",
        )
    }
}
