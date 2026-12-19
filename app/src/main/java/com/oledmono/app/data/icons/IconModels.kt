package com.oledmono.app.data.icons

import android.content.ComponentName

/** A launchable activity of an installed app. */
data class AppEntry(
    val label: String,
    val packageName: String,
    val activityName: String,
) {
    val component: ComponentName get() = ComponentName(packageName, activityName)
    val key: String get() = "$packageName/$activityName"
}

/** Visual options for generated tiles. */
data class IconStyle(
    val showBorder: Boolean = true,
    /** Corner radius as a fraction of tile size. */
    val cornerFraction: Float = 0.24f,
)
