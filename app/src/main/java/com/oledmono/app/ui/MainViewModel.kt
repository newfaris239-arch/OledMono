package com.oledmono.app.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.oledmono.app.data.Prefs
import com.oledmono.app.data.icons.AppEntry
import com.oledmono.app.data.icons.IconPackExporter
import com.oledmono.app.data.icons.IconRepository
import com.oledmono.app.data.icons.IconStyle
import com.oledmono.app.data.icons.ShortcutPinner
import com.oledmono.app.data.wallpaper.WallpaperRepository
import com.oledmono.app.data.wallpaper.WallpaperSpec
import com.oledmono.app.system.ApplyResult
import com.oledmono.app.system.ApplyTarget
import com.oledmono.app.system.PermissionManager
import com.oledmono.app.system.SetupStatus
import com.oledmono.app.system.WallpaperApplier
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One-shot effects for the UI layer (snackbars, launching system intents). */
sealed interface UiEvent {
    data class Message(val text: String) : UiEvent
    data class Launch(val intent: Intent) : UiEvent
}

/** Single ViewModel shared by all screens; it owns the repositories and system managers. */
class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = Prefs(app)
    private val wallpaperRepo = WallpaperRepository()
    private val iconRepo = IconRepository(app)
    private val applier = WallpaperApplier(app)
    private val exporter = IconPackExporter(app, iconRepo)
    private val permissions = PermissionManager(app)

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()
    private fun say(text: String) { _events.trySend(UiEvent.Message(text)) }

    // ---------------- Onboarding / permissions ----------------

    private val _onboardingDone = MutableStateFlow(prefs.onboardingDone)
    val onboardingDone: StateFlow<Boolean> = _onboardingDone.asStateFlow()

    private val _setup = MutableStateFlow(permissions.check())
    val setup: StateFlow<SetupStatus> = _setup.asStateFlow()

    fun refreshSetup() { _setup.value = permissions.check() }

    fun completeOnboarding() {
        prefs.onboardingDone = true
        _onboardingDone.value = true
    }

    fun openLauncherSettings() { _events.trySend(UiEvent.Launch(permissions.homeSettingsIntent())) }

    // ---------------- Wallpapers ----------------

    val wallpapers: List<WallpaperSpec> = wallpaperRepo.all
    val pureBlack get() = wallpaperRepo.pureBlack
    val torn get() = wallpaperRepo.torn

    private val _selectedId = MutableStateFlow(
        prefs.lastWallpaperId?.takeIf { wallpaperRepo.byId(it) != null } ?: wallpapers.first().id
    )
    val selected: StateFlow<WallpaperSpec> = _selectedId
        .map { wallpaperRepo.byId(it) ?: wallpapers.first() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, wallpaperRepo.byId(_selectedId.value) ?: wallpapers.first())

    private val _preview = MutableStateFlow<Bitmap?>(null)
    val previewBitmap: StateFlow<Bitmap?> = _preview.asStateFlow()

    private val _target = MutableStateFlow(ApplyTarget.BOTH)
    val target: StateFlow<ApplyTarget> = _target.asStateFlow()

    private val _applying = MutableStateFlow(false)
    val applying: StateFlow<Boolean> = _applying.asStateFlow()

    init {
        // Re-render the preview whenever the selection changes (cancels stale renders).
        viewModelScope.launch {
            selected.collectLatest { spec -> _preview.value = wallpaperRepo.render(spec, 540, 1170) }
        }
    }

    fun select(id: String) {
        _selectedId.value = id
        prefs.lastWallpaperId = id
    }

    fun setTarget(t: ApplyTarget) { _target.value = t }

    suspend fun thumbnail(spec: WallpaperSpec): Bitmap = wallpaperRepo.thumbnail(spec)

    fun applyWallpaper() {
        if (_applying.value) return
        val spec = selected.value
        val target = _target.value
        viewModelScope.launch {
            _applying.value = true
            val (w, h) = applier.targetSize()
            val bmp = wallpaperRepo.render(spec, w, h)
            val result = applier.apply(bmp, target)
            _applying.value = false
            say(
                when (result) {
                    ApplyResult.Success -> "“${spec.title}” applied to ${target.phrase}."
                    is ApplyResult.Failure -> result.reason + " Try “Use system picker”."
                }
            )
        }
    }

    /** Fallback for skins that ignore FLAG_LOCK or block direct setting. */
    fun openSystemSetAs() {
        val spec = selected.value
        viewModelScope.launch {
            val (w, h) = applier.targetSize()
            val bmp = wallpaperRepo.render(spec, w, h)
            _events.trySend(UiEvent.Launch(applier.buildSetAsIntent(bmp)))
        }
    }

    // ---------------- Icons ----------------

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    private val _appsLoading = MutableStateFlow(false)
    val appsLoading: StateFlow<Boolean> = _appsLoading.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()
    fun setQuery(q: String) { _query.value = q }

    val visibleApps: StateFlow<List<AppEntry>> = combine(_apps, _query) { apps, q ->
        if (q.isBlank()) apps
        else apps.filter { it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _selectedKeys = MutableStateFlow<Set<String>>(emptySet())
    val selectedKeys: StateFlow<Set<String>> = _selectedKeys.asStateFlow()

    private val _iconBorder = MutableStateFlow(prefs.iconBorder)
    val iconBorder: StateFlow<Boolean> = _iconBorder.asStateFlow()
    fun setIconBorder(v: Boolean) { _iconBorder.value = v; prefs.iconBorder = v }

    private val style get() = IconStyle(showBorder = _iconBorder.value)

    fun ensureAppsLoaded() {
        if (_apps.value.isNotEmpty() || _appsLoading.value) return
        viewModelScope.launch {
            _appsLoading.value = true
            _apps.value = iconRepo.loadApps()
            _appsLoading.value = false
        }
    }

    suspend fun tile(app: AppEntry, sizePx: Int, border: Boolean): Bitmap =
        iconRepo.tile(app, sizePx, IconStyle(showBorder = border))

    fun toggleApp(key: String) {
        _selectedKeys.value = _selectedKeys.value.let { if (key in it) it - key else it + key }
    }

    fun selectAllVisible() { _selectedKeys.value = _selectedKeys.value + visibleApps.value.map { it.key } }
    fun clearSelection() { _selectedKeys.value = emptySet() }

    private fun selectedApps(): List<AppEntry> = _apps.value.filter { it.key in _selectedKeys.value }

    fun pinShortcut(app: AppEntry) {
        val ctx = getApplication<Application>()
        if (!ShortcutPinner.isSupported(ctx)) {
            say("Your launcher doesn't support pinned shortcuts.")
            return
        }
        viewModelScope.launch {
            val tile = iconRepo.tile(app, 192, style)
            val ok = ShortcutPinner.pin(ctx, app, tile)
            say(if (ok) "Confirm the shortcut for ${app.label} in the system dialog." else "Launcher refused the shortcut.")
        }
    }

    fun exportZip() {
        val apps = selectedApps()
        if (apps.isEmpty()) { say("Select at least one app first."); return }
        viewModelScope.launch {
            val result = exporter.exportZip(apps, style)
            _events.trySend(UiEvent.Launch(exporter.shareIntent(result.file)))
        }
    }

    fun savePngs() {
        val apps = selectedApps()
        if (apps.isEmpty()) { say("Select at least one app first."); return }
        viewModelScope.launch {
            val n = exporter.saveToPictures(apps, style)
            say(if (n < 0) "Saving PNGs needs Android 10+. Use the ZIP export instead." else "Saved $n icons to Pictures/OLED Mono.")
        }
    }
}
