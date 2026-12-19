package com.oledmono.app.data

import android.content.Context
import androidx.core.content.edit

/** Tiny SharedPreferences wrapper for the few settings we persist. */
class Prefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("oled_mono", Context.MODE_PRIVATE)

    var onboardingDone: Boolean
        get() = sp.getBoolean("onboarding_done", false)
        set(v) = sp.edit { putBoolean("onboarding_done", v) }

    var lastWallpaperId: String?
        get() = sp.getString("last_wallpaper", null)
        set(v) = sp.edit { putString("last_wallpaper", v) }

    var iconBorder: Boolean
        get() = sp.getBoolean("icon_border", true)
        set(v) = sp.edit { putBoolean("icon_border", v) }
}
