package com.oledmono.app.data.launcher

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

/** Persists the home layout, hidden apps and launcher settings. */
class LauncherStore(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("oled_mono_launcher", Context.MODE_PRIVATE)

    var seeded: Boolean
        get() = sp.getBoolean("seeded", false)
        set(v) = sp.edit { putBoolean("seeded", v) }

    fun loadLayout(): HomeLayout? {
        val raw = sp.getString("layout", null) ?: return null
        return try {
            val o = JSONObject(raw)
            val arr = o.getJSONArray("items")
            val items = (0 until arr.length()).map { i ->
                val e = arr.getJSONObject(i)
                HomeItem(e.getString("k"), e.getInt("p"), e.getInt("c"))
            }
            val d = o.getJSONArray("dock")
            val dock = (0 until d.length()).map { d.getString(it) }
            HomeLayout(items, dock)
        } catch (e: Exception) {
            null
        }
    }

    fun saveLayout(layout: HomeLayout) {
        val items = JSONArray()
        layout.items.forEach {
            items.put(JSONObject().put("k", it.key).put("p", it.page).put("c", it.cell))
        }
        val dock = JSONArray()
        layout.dock.forEach { dock.put(it) }
        val json = JSONObject().put("items", items).put("dock", dock).toString()
        sp.edit { putString("layout", json) }
    }

    fun hidden(): Set<String> = (sp.getStringSet("hidden", emptySet()) ?: emptySet()).toSet()

    fun saveHidden(keys: Set<String>) = sp.edit { putStringSet("hidden", keys.toSet()) }

    /** App key -> file name (inside filesDir/custom_icons) of a user-chosen icon. */
    fun customIcons(): Map<String, String> {
        val raw = sp.getString("custom_icons", null) ?: return emptyMap()
        return try {
            val o = JSONObject(raw)
            o.keys().asSequence().associateWith { o.getString(it) }
        } catch (e: Exception) {
            emptyMap()
        }
    }

    fun saveCustomIcons(map: Map<String, String>) {
        val o = JSONObject()
        map.forEach { (k, v) -> o.put(k, v) }
        sp.edit { putString("custom_icons", o.toString()) }
    }

    fun loadSettings(): LauncherSettings = LauncherSettings(
        monoIcons = sp.getBoolean("mono_icons", true),
        iconBorder = sp.getBoolean("icon_border", true),
        labels = sp.getBoolean("labels", true),
        clock = sp.getBoolean("clock", true),
        darkClock = sp.getBoolean("dark_clock", false),
    )

    fun saveSettings(s: LauncherSettings) = sp.edit {
        putBoolean("mono_icons", s.monoIcons)
        putBoolean("icon_border", s.iconBorder)
        putBoolean("labels", s.labels)
        putBoolean("clock", s.clock)
        putBoolean("dark_clock", s.darkClock)
    }
}
