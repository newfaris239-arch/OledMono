package com.oledmono.app.ui.launcher

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.provider.MediaStore
import android.provider.Settings
import android.util.LruCache
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.oledmono.app.data.icons.AppEntry
import com.oledmono.app.data.icons.IconRenderer
import com.oledmono.app.data.icons.IconRepository
import com.oledmono.app.data.icons.IconStyle
import com.oledmono.app.data.launcher.HomeLayout
import com.oledmono.app.data.launcher.LauncherSettings
import com.oledmono.app.data.launcher.LauncherStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LauncherViewModel(app: Application) : AndroidViewModel(app) {

    private val store = LauncherStore(app)
    private val iconRepo = IconRepository(app)
    private val originals = LruCache<String, Bitmap>(96)

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val _layout = MutableStateFlow(store.loadLayout() ?: HomeLayout())
    val layout: StateFlow<HomeLayout> = _layout.asStateFlow()

    private val _hidden = MutableStateFlow(store.hidden())
    val hidden: StateFlow<Set<String>> = _hidden.asStateFlow()

    private val _settings = MutableStateFlow(store.loadSettings())
    val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    /** Incremented whenever the Home button is pressed while the launcher is already open. */
    private val _homeTick = MutableStateFlow(0)
    val homeTick: StateFlow<Int> = _homeTick.asStateFlow()

    val appsByKey: StateFlow<Map<String, AppEntry>> = _apps
        .map { list -> list.associateBy { it.key } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val drawerApps: StateFlow<List<AppEntry>> = combine(_apps, _hidden) { list, hidden ->
        list.filter { it.key !in hidden }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun goHome() { _homeTick.value = _homeTick.value + 1 }

    // ---------------- Loading ----------------

    fun reload() {
        viewModelScope.launch {
            val list = iconRepo.loadApps()
            if (list.isEmpty()) return@launch
            _apps.value = list
            val next = if (!store.seeded) {
                store.seeded = true
                seed(list)
            } else {
                _layout.value.pruned(list.map { it.key }.toSet())
            }
            commit(next)
        }
    }

    private fun commit(layout: HomeLayout) {
        _layout.value = layout
        store.saveLayout(layout)
    }

    /** First-run layout: common apps in the dock and on page one. */
    @Suppress("DEPRECATION")
    private fun seed(apps: List<AppEntry>): HomeLayout {
        val ctx = getApplication<Application>()
        val pm = ctx.packageManager

        fun byIntent(intent: Intent): AppEntry? {
            val ri = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) ?: return null
            val pkg = ri.activityInfo?.packageName ?: return null
            if (pkg == "android") return null
            return apps.firstOrNull { it.packageName == pkg }
        }

        fun category(c: String): AppEntry? = byIntent(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, c))

        val dockApps = listOfNotNull(
            byIntent(Intent(Intent.ACTION_DIAL)),
            category(Intent.CATEGORY_APP_MESSAGING),
            category(Intent.CATEGORY_APP_BROWSER),
            byIntent(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)),
        ).distinctBy { it.key }.toMutableList()

        val homeApps = listOfNotNull(
            apps.firstOrNull { it.packageName == ctx.packageName },
            byIntent(Intent(Settings.ACTION_SETTINGS)),
            category(Intent.CATEGORY_APP_GALLERY),
            category(Intent.CATEGORY_APP_MAPS),
            category(Intent.CATEGORY_APP_EMAIL),
            category(Intent.CATEGORY_APP_CALENDAR),
            category(Intent.CATEGORY_APP_CALCULATOR),
            category(Intent.CATEGORY_APP_MUSIC),
            category(Intent.CATEGORY_APP_CONTACTS),
            category(Intent.CATEGORY_APP_MARKET),
        ).distinctBy { it.key }.filter { h -> dockApps.none { it.key == h.key } }.toMutableList()

        // Emulators / unusual devices: fall back to the first apps alphabetically.
        if (dockApps.size < 4) {
            apps.filter { a -> dockApps.none { it.key == a.key } && homeApps.none { it.key == a.key } }
                .take(4 - dockApps.size).forEach { dockApps.add(it) }
        }
        if (homeApps.size < 4) {
            apps.filter { a -> dockApps.none { it.key == a.key } && homeApps.none { it.key == a.key } }
                .take(8 - homeApps.size).forEach { homeApps.add(it) }
        }

        var layout = HomeLayout(dock = dockApps.map { it.key })
        homeApps.forEach { layout = layout.placed(it.key, 0) }
        return layout
    }

    // ---------------- Icons ----------------

    suspend fun icon(app: AppEntry, px: Int): Bitmap {
        val s = _settings.value
        if (s.monoIcons) return iconRepo.tile(app, px, IconStyle(showBorder = s.iconBorder))
        val key = "${app.key}@$px"
        originals.get(key)?.let { return it }
        val ctx = getApplication<Application>()
        return withContext(Dispatchers.IO) {
            try {
                ctx.packageManager.getActivityIcon(app.component).toBitmap(px, px)
            } catch (e: Exception) {
                IconRenderer.render(ctx, app, px, IconStyle())
            }
        }.also { originals.put(key, it) }
    }

    // ---------------- Layout edits ----------------

    fun moveTo(key: String, page: Int, cell: Int) = commit(_layout.value.moved(key, page, cell))
    fun moveToDock(key: String, slot: Int) = commit(_layout.value.movedToDock(key, slot))
    fun removeFromHome(key: String) = commit(_layout.value.without(key))
    fun addToHome(key: String, page: Int) = commit(_layout.value.placed(key, page))
    fun addToDock(key: String) = commit(_layout.value.docked(key))
    fun removeFromDock(key: String, page: Int) = commit(_layout.value.undocked(key, page))

    fun hide(key: String) {
        val next = _hidden.value + key
        _hidden.value = next
        store.saveHidden(next)
        commit(_layout.value.without(key))
    }

    fun unhide(key: String) {
        val next = _hidden.value - key
        _hidden.value = next
        store.saveHidden(next)
    }

    fun updateSettings(f: (LauncherSettings) -> LauncherSettings) {
        val next = f(_settings.value)
        _settings.value = next
        store.saveSettings(next)
    }

    fun resetLayout() {
        store.seeded = false
        _layout.value = HomeLayout()
        reload()
    }
}
