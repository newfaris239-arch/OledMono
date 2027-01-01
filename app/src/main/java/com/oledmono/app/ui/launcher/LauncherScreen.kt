@file:OptIn(ExperimentalFoundationApi::class)

package com.oledmono.app.ui.launcher

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.oledmono.app.data.icons.AppEntry
import com.oledmono.app.data.launcher.DOCK_SLOTS
import com.oledmono.app.data.launcher.HOME_COLS
import com.oledmono.app.data.launcher.HOME_ROWS
import com.oledmono.app.data.launcher.HomeLayout
import com.oledmono.app.data.launcher.LauncherIntents
import com.oledmono.app.data.launcher.LauncherSettings
import com.oledmono.app.theme.Mono
import com.oledmono.app.ui.components.MonoButton
import com.oledmono.app.ui.components.SectionLabel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val ICON_DP = 56

private enum class Where { HOME, DOCK, DRAWER }

private class ItemActions(
    val open: (AppEntry) -> Unit,
    val move: (String) -> Unit,
    val removeFromHome: (String) -> Unit,
    val addToHome: (String) -> Unit,
    val addToDock: (String) -> Unit,
    val removeFromDock: (String) -> Unit,
    val hide: (String) -> Unit,
    val info: (AppEntry) -> Unit,
    val uninstall: (AppEntry) -> Unit,
    val changeIcon: (AppEntry) -> Unit,
    val resetIcon: (String) -> Unit,
)

private fun Context.safeStart(intent: Intent) {
    try {
        startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(this, "Can\u2019t open that.", Toast.LENGTH_SHORT).show()
    }
}

// =====================================================================================
// Root
// =====================================================================================

@Composable
fun LauncherScreen(
    vm: LauncherViewModel,
    onOpenStudio: () -> Unit,
    onOpenHomeSettings: () -> Unit,
) {
    val context = LocalContext.current
    val layout by vm.layout.collectAsStateWithLifecycle()
    val appsByKey by vm.appsByKey.collectAsStateWithLifecycle()
    val drawerApps by vm.drawerApps.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val hidden by vm.hidden.collectAsStateWithLifecycle()
    val homeTick by vm.homeTick.collectAsStateWithLifecycle()

    var drawerOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var moving by remember { mutableStateOf<String?>(null) }

    val pageCount = layout.pageCount + if (moving != null) 1 else 0
    val pagerState = rememberPagerState(pageCount = { pageCount })

    LaunchedEffect(homeTick) {
        if (homeTick > 0) {
            drawerOpen = false
            settingsOpen = false
            moving = null
            pagerState.animateScrollToPage(0)
        }
    }

    // A launcher must never finish itself on Back.
    BackHandler(enabled = true) {
        when {
            settingsOpen -> settingsOpen = false
            drawerOpen -> drawerOpen = false
            moving != null -> moving = null
            else -> Unit
        }
    }

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    var pickTarget by remember { mutableStateOf<AppEntry?>(null) }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedUri = uri else pickTarget = null
    }

    val actions = remember(vm, context, picker) {
        ItemActions(
            open = { context.safeStart(LauncherIntents.launch(it)) },
            move = { moving = it },
            removeFromHome = { vm.removeFromHome(it) },
            addToHome = { vm.addToHome(it, pagerState.currentPage); toast("Added to home") },
            addToDock = { vm.addToDock(it); toast("Added to dock") },
            removeFromDock = { vm.removeFromDock(it, pagerState.currentPage) },
            hide = { vm.hide(it); toast("Hidden. Restore it in launcher settings.") },
            info = { context.safeStart(LauncherIntents.appInfo(it.packageName)) },
            uninstall = { context.safeStart(LauncherIntents.uninstall(it.packageName)) },
            changeIcon = {
                pickTarget = it
                pickedUri = null
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            resetIcon = { vm.resetCustomIcon(it); toast("Icon reset") },
        )
    }

    val target = pickTarget
    val uri = pickedUri
    if (target != null && uri != null) {
        val finish = { pickTarget = null; pickedUri = null }
        AlertDialog(
            onDismissRequest = { finish() },
            containerColor = Mono.Ink900,
            titleContentColor = Mono.White,
            textContentColor = Mono.TextMuted,
            title = { Text("Icon for ${target.label}") },
            text = { Text("Make the picture black & white to match the theme, or keep its colors.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.setCustomIcon(target, uri, true) { ok -> toast(if (ok) "Icon changed" else "Couldn\u2019t use that image") }
                    finish()
                }) { Text("BLACK & WHITE", color = Mono.White) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        vm.setCustomIcon(target, uri, false) { ok -> toast(if (ok) "Icon changed" else "Couldn\u2019t use that image") }
                        finish()
                    }) { Text("ORIGINAL", color = Mono.White) }
                    TextButton(onClick = { finish() }) { Text("CANCEL", color = Mono.TextMuted) }
                }
            },
        )
    }

    fun onCellTap(page: Int, cell: Int) {
        val k = moving ?: return
        if (layout.itemAt(page, cell)?.key != k) vm.moveTo(k, page, cell)
        moving = null
    }

    fun onDockTap(slot: Int) {
        val k = moving ?: return
        vm.moveToDock(k, slot)
        moving = null
    }

    Box(Modifier.fillMaxSize()) {
        HomeLayer(
            vm = vm,
            layout = layout,
            appsByKey = appsByKey,
            settings = settings,
            actions = actions,
            moving = moving,
            pagerState = pagerState,
            onCellTap = ::onCellTap,
            onDockTap = ::onDockTap,
            onOpenDrawer = { drawerOpen = true },
            onOpenStudio = onOpenStudio,
            onOpenSettings = { settingsOpen = true },
            onCancelMove = { moving = null },
        )

        AnimatedVisibility(
            visible = drawerOpen,
            enter = slideInVertically(initialOffsetY = { it / 3 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 3 }) + fadeOut(),
        ) {
            Drawer(
                apps = drawerApps,
                vm = vm,
                settings = settings,
                layout = layout,
                actions = actions,
                onClose = { drawerOpen = false },
            )
        }

        if (settingsOpen) {
            SettingsSheet(
                vm = vm,
                settings = settings,
                hiddenApps = hidden.mapNotNull { appsByKey[it] },
                onClose = { settingsOpen = false },
                onOpenStudio = onOpenStudio,
                onOpenHomeSettings = onOpenHomeSettings,
            )
        }
    }
}

// =====================================================================================
// Home
// =====================================================================================

@Composable
private fun HomeLayer(
    vm: LauncherViewModel,
    layout: HomeLayout,
    appsByKey: Map<String, AppEntry>,
    settings: LauncherSettings,
    actions: ItemActions,
    moving: String?,
    pagerState: PagerState,
    onCellTap: (Int, Int) -> Unit,
    onDockTap: (Int) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenSettings: () -> Unit,
    onCancelMove: () -> Unit,
) {
    var bgMenu by remember { mutableStateOf(false) }

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(moving) {
                var total = 0f
                val threshold = 64.dp.toPx()
                detectVerticalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        if (moving == null && total < -threshold) onOpenDrawer()
                        total = 0f
                    },
                    onDragCancel = { total = 0f },
                    onVerticalDrag = { change, dy ->
                        total += dy
                        change.consume()
                    },
                )
            }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
                onLongClick = { if (moving == null) bgMenu = true },
            )
    ) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
            if (settings.clock) ClockHeader(settings.darkClock) else Spacer(Modifier.height(24.dp))
            if (moving != null) MoveBanner(onCancelMove)

            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
                HomePage(page, layout, appsByKey, vm, settings, actions, moving, onCellTap)
            }

            PageDots(pagerState.pageCount, pagerState.currentPage)
            Dock(vm, layout, appsByKey, settings, actions, moving, onDockTap)
            Spacer(Modifier.height(8.dp))
        }

        Box(Modifier.align(Alignment.Center)) {
            DropdownMenu(expanded = bgMenu, onDismissRequest = { bgMenu = false }) {
                DropdownMenuItem(text = { Text("App drawer") }, onClick = { bgMenu = false; onOpenDrawer() })
                DropdownMenuItem(text = { Text("Wallpapers & icon studio") }, onClick = { bgMenu = false; onOpenStudio() })
                DropdownMenuItem(text = { Text("Launcher settings") }, onClick = { bgMenu = false; onOpenSettings() })
            }
        }
    }
}

@Composable
private fun HomePage(
    page: Int,
    layout: HomeLayout,
    appsByKey: Map<String, AppEntry>,
    vm: LauncherViewModel,
    settings: LauncherSettings,
    actions: ItemActions,
    moving: String?,
    onCellTap: (Int, Int) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val cellW = maxWidth / HOME_COLS
        val cellH = maxHeight / HOME_ROWS

        if (moving != null) {
            for (cell in 0 until HOME_COLS * HOME_ROWS) {
                Box(
                    Modifier
                        .offset(cellW * (cell % HOME_COLS), cellH * (cell / HOME_COLS))
                        .size(cellW, cellH)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, Mono.Hairline, RoundedCornerShape(16.dp))
                        .clickable { onCellTap(page, cell) }
                )
            }
        }

        for (item in layout.items) {
            if (item.page != page) continue
            val app = appsByKey[item.key] ?: continue
            key(item.key) {
                Box(
                    Modifier
                        .offset(cellW * (item.cell % HOME_COLS), cellH * (item.cell / HOME_COLS))
                        .size(cellW, cellH),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIconCell(
                        app = app,
                        where = Where.HOME,
                        vm = vm,
                        settings = settings,
                        layout = layout,
                        actions = actions,
                        movingThis = moving == app.key,
                        clickOverride = if (moving != null) ({ onCellTap(page, item.cell) }) else null,
                    )
                }
            }
        }
    }
}

@Composable
private fun Dock(
    vm: LauncherViewModel,
    layout: HomeLayout,
    appsByKey: Map<String, AppEntry>,
    settings: LauncherSettings,
    actions: ItemActions,
    moving: String?,
    onDockTap: (Int) -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.55f))
            .border(1.dp, Mono.Hairline, shape)
            .padding(vertical = 6.dp),
    ) {
        for (slot in 0 until DOCK_SLOTS) {
            val app = layout.dock.getOrNull(slot)?.let { appsByKey[it] }
            Box(
                Modifier.weight(1f).height(if (settings.labels) 84.dp else 68.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (moving != null) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, Mono.Hairline, RoundedCornerShape(16.dp))
                            .clickable { onDockTap(slot) }
                    )
                }
                if (app != null) {
                    AppIconCell(
                        app = app,
                        where = Where.DOCK,
                        vm = vm,
                        settings = settings,
                        layout = layout,
                        actions = actions,
                        movingThis = moving == app.key,
                        clickOverride = if (moving != null) ({ onDockTap(slot) }) else null,
                    )
                }
            }
        }
    }
}

@Composable
private fun PageDots(count: Int, current: Int) {
    if (count <= 1) {
        Spacer(Modifier.height(22.dp))
        return
    }
    Box(Modifier.fillMaxWidth().height(22.dp), contentAlignment = Alignment.Center) {
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.5f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(count) { i ->
                Box(
                    Modifier
                        .padding(horizontal = 3.dp)
                        .size(if (i == current) 7.dp else 5.dp)
                        .clip(CircleShape)
                        .background(if (i == current) Color.White else Color.White.copy(alpha = 0.4f))
                )
            }
        }
    }
}

@Composable
private fun MoveBanner(onCancel: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.8f))
            .border(1.dp, Mono.Hairline, shape)
            .padding(start = 18.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "Tap a spot to place it. Swipe for other pages.",
            color = Mono.White, fontSize = 13.sp, modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onCancel) { Text("CANCEL", color = Mono.White) }
    }
}

@Composable
private fun ClockHeader(dark: Boolean) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(10_000)
        }
    }
    val is24 = remember { DateFormat.is24HourFormat(context) }
    val timeFmt = remember(is24) { DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm", Locale.getDefault()) }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()) }
    val color = if (dark) Color.Black else Color.White
    val shadow = if (dark) null else Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 2f), 10f)

    Column(Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 12.dp)) {
        Text(
            now.format(timeFmt),
            style = TextStyle(
                fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 60.sp,
                color = color, shadow = shadow,
            ),
        )
        Text(
            now.format(dateFmt),
            style = TextStyle(
                fontSize = 16.sp, letterSpacing = 1.sp,
                color = color.copy(alpha = 0.85f), shadow = shadow,
            ),
        )
    }
}

// =====================================================================================
// One app icon (shared by home, dock and drawer)
// =====================================================================================

@Composable
private fun MenuRow(label: String, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(label) }, onClick = onClick)
}

@Composable
private fun AppIconCell(
    app: AppEntry,
    where: Where,
    vm: LauncherViewModel,
    settings: LauncherSettings,
    layout: HomeLayout,
    actions: ItemActions,
    modifier: Modifier = Modifier,
    movingThis: Boolean = false,
    clickOverride: (() -> Unit)? = null,
    onAfterOpen: () -> Unit = {},
) {
    var menu by remember { mutableStateOf(false) }
    val px = with(LocalDensity.current) { ICON_DP.dp.roundToPx() }
    val custom by vm.customIcons.collectAsStateWithLifecycle()
    val bmp by produceState<Bitmap?>(null, app.key, settings.monoIcons, settings.iconBorder, px, custom[app.key]) {
        value = vm.icon(app, px)
    }

    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = {
                    if (clickOverride != null) clickOverride()
                    else {
                        actions.open(app)
                        onAfterOpen()
                    }
                },
                onLongClick = { if (clickOverride == null) menu = true },
            )
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(ICON_DP.dp)
                .then(
                    if (movingThis) Modifier.border(2.dp, Color.White, RoundedCornerShape(14.dp))
                    else Modifier
                ),
        ) {
            bmp?.let {
                Image(it.asImageBitmap(), contentDescription = app.label, modifier = Modifier.fillMaxSize())
            }
        }
        if (settings.labels) {
            Spacer(Modifier.height(4.dp))
            Text(
                app.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = Mono.White,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            )
        }

        val onHome = layout.isOnHome(app.key)
        val onDock = layout.isDocked(app.key)
        val dockFull = layout.dock.size >= DOCK_SLOTS
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            when (where) {
                Where.HOME -> {
                    MenuRow("Move") { menu = false; actions.move(app.key) }
                    if (!dockFull) MenuRow("Add to dock") { menu = false; actions.addToDock(app.key) }
                    MenuRow("Remove from home") { menu = false; actions.removeFromHome(app.key) }
                }
                Where.DOCK -> {
                    MenuRow("Move") { menu = false; actions.move(app.key) }
                    MenuRow("Remove from dock") { menu = false; actions.removeFromDock(app.key) }
                }
                Where.DRAWER -> {
                    if (!onHome && !onDock) MenuRow("Add to home") { menu = false; actions.addToHome(app.key) }
                    if (!onDock && !dockFull) MenuRow("Add to dock") { menu = false; actions.addToDock(app.key) }
                }
            }
            MenuRow("Change icon") { menu = false; actions.changeIcon(app) }
            if (custom.containsKey(app.key)) MenuRow("Reset icon") { menu = false; actions.resetIcon(app.key) }
            MenuRow("App info") { menu = false; actions.info(app) }
            MenuRow("Uninstall") { menu = false; actions.uninstall(app) }
            if (where != Where.DOCK) MenuRow("Hide") { menu = false; actions.hide(app.key) }
        }
    }
}

// =====================================================================================
// App drawer
// =====================================================================================

private fun initialOf(label: String): String =
    label.trim().firstOrNull()?.uppercaseChar()?.takeIf { it.isLetter() }?.toString() ?: "#"

@Composable
private fun Drawer(
    apps: List<AppEntry>,
    vm: LauncherViewModel,
    settings: LauncherSettings,
    layout: HomeLayout,
    actions: ItemActions,
    onClose: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val q = query.trim()
        if (q.isEmpty()) apps else apps.filter { it.label.contains(q, ignoreCase = true) }
    }
    val grouped = remember(filtered, query) {
        if (query.isBlank()) filtered.groupBy { initialOf(it.label) }.toSortedMap() else emptyMap()
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Mono.Black)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .windowInsetsPadding(WindowInsets.systemBars)
            .imePadding(),
    ) {
        // Grab handle: drag down to close.
        Box(
            Modifier
                .fillMaxWidth()
                .height(28.dp)
                .pointerInput(Unit) {
                    var total = 0f
                    val threshold = 48.dp.toPx()
                    detectVerticalDragGestures(
                        onDragStart = { total = 0f },
                        onDragEnd = { if (total > threshold) onClose(); total = 0f },
                        onDragCancel = { total = 0f },
                        onVerticalDrag = { change, dy ->
                            total += dy
                            change.consume()
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.width(36.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Mono.TextFaint)
            )
        }

        val pill = RoundedCornerShape(50)
        BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            textStyle = TextStyle(color = Mono.White, fontSize = 16.sp),
            cursorBrush = SolidColor(Mono.White),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = {
                filtered.firstOrNull()?.let {
                    actions.open(it)
                    onClose()
                }
            }),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            decorationBox = { inner ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(pill)
                        .border(1.dp, Mono.Hairline, pill)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                ) {
                    if (query.isEmpty()) Text("Search apps", color = Mono.TextFaint, fontSize = 16.sp)
                    inner()
                }
            },
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(HOME_COLS),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
        ) {
            if (query.isBlank()) {
                grouped.forEach { (letter, list) ->
                    item(key = "header_$letter", span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            letter,
                            color = Mono.TextFaint,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(start = 12.dp, top = 14.dp, bottom = 4.dp),
                        )
                    }
                    items(list, key = { it.key }) { app ->
                        AppIconCell(
                            app, Where.DRAWER, vm, settings, layout, actions,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            onAfterOpen = onClose,
                        )
                    }
                }
            } else {
                items(filtered, key = { it.key }) { app ->
                    AppIconCell(
                        app, Where.DRAWER, vm, settings, layout, actions,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        onAfterOpen = onClose,
                    )
                }
            }
        }
    }
}

// =====================================================================================
// Settings sheet
// =====================================================================================

@Composable
private fun SettingRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Mono.White, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Mono.Black, checkedTrackColor = Mono.White, checkedBorderColor = Mono.White,
                uncheckedThumbColor = Mono.TextMuted, uncheckedTrackColor = Mono.Black,
                uncheckedBorderColor = Mono.TextFaint,
            ),
        )
    }
}

@Composable
private fun SettingsSheet(
    vm: LauncherViewModel,
    settings: LauncherSettings,
    hiddenApps: List<AppEntry>,
    onClose: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenHomeSettings: () -> Unit,
) {
    val noRipple = remember { MutableInteractionSource() }
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f))
            .clickable(interactionSource = noRipple, indication = null, onClick = onClose),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .clip(sheetShape)
                .background(Mono.Black)
                .border(1.dp, Mono.Hairline, sheetShape)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SectionLabel("Launcher")
            Text("Settings", style = MaterialTheme.typography.headlineMedium, color = Mono.White)
            Spacer(Modifier.height(6.dp))

            SettingRow("Black & white icons", settings.monoIcons) { v -> vm.updateSettings { it.copy(monoIcons = v) } }
            SettingRow("Hairline icon border", settings.iconBorder) { v -> vm.updateSettings { it.copy(iconBorder = v) } }
            SettingRow("App labels", settings.labels) { v -> vm.updateSettings { it.copy(labels = v) } }
            SettingRow("Clock", settings.clock) { v -> vm.updateSettings { it.copy(clock = v) } }
            SettingRow("Dark clock text (light wallpapers)", settings.darkClock) { v ->
                vm.updateSettings { it.copy(darkClock = v) }
            }

            Spacer(Modifier.height(8.dp))
            MonoButton("Wallpapers & icon studio", onOpenStudio, modifier = Modifier.fillMaxWidth())
            MonoButton("Default home app", onOpenHomeSettings, filled = false, modifier = Modifier.fillMaxWidth())
            MonoButton("Reset home layout", { vm.resetLayout(); onClose() }, filled = false, modifier = Modifier.fillMaxWidth())

            if (hiddenApps.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                SectionLabel("Hidden apps")
                hiddenApps.forEach { app ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(app.label, color = Mono.White, modifier = Modifier.weight(1f), maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                        TextButton(onClick = { vm.unhide(app.key) }) { Text("SHOW", color = Mono.White) }
                    }
                }
            }
        }
    }
}
