package com.oledmono.app.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.oledmono.app.data.icons.AppEntry
import com.oledmono.app.theme.Mono
import com.oledmono.app.ui.MainViewModel
import com.oledmono.app.ui.components.MonoButton
import com.oledmono.app.ui.components.MonoCard
import com.oledmono.app.ui.components.SectionLabel

/** Icon-pack generator: pick apps, preview tiles, pin shortcuts, export. */
@Composable
fun IconsScreen(vm: MainViewModel) {
    LaunchedEffect(Unit) { vm.ensureAppsLoaded() }

    val apps by vm.visibleApps.collectAsStateWithLifecycle()
    val loading by vm.appsLoading.collectAsStateWithLifecycle()
    val selectedKeys by vm.selectedKeys.collectAsStateWithLifecycle()
    val border by vm.iconBorder.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionLabel("Icon pack")
                    Text("Icons", style = MaterialTheme.typography.displayMedium, color = Mono.White)
                    MonoCard {
                        Text(
                            "Android can\u2019t restyle other apps\u2019 icons system-wide. This generates black tiles with white " +
                                "glyphs that you can (1) pin as shortcuts, or (2) export for an icon-pack launcher. " +
                                "See the Guide tab for what works where.",
                            color = Mono.TextMuted, style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Hairline border", color = Mono.White, modifier = Modifier.weight(1f))
                        Switch(
                            checked = border, onCheckedChange = vm::setIconBorder,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Mono.Black, checkedTrackColor = Mono.White, checkedBorderColor = Mono.White,
                                uncheckedThumbColor = Mono.TextMuted, uncheckedTrackColor = Mono.Black,
                                uncheckedBorderColor = Mono.TextFaint,
                            ),
                        )
                    }
                    OutlinedTextField(
                        value = query, onValueChange = vm::setQuery, singleLine = true,
                        placeholder = { Text("Search apps", color = Mono.TextFaint) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Mono.White, unfocusedTextColor = Mono.White,
                            focusedBorderColor = Mono.White, unfocusedBorderColor = Mono.Hairline,
                            cursorColor = Mono.White,
                        ),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        MonoButton("Select all", vm::selectAllVisible, filled = false)
                        MonoButton("Clear", vm::clearSelection, filled = false)
                    }
                }
            }
            if (loading) item { Text("Loading apps\u2026", color = Mono.TextMuted) }
            items(apps, key = { it.key }) { app ->
                AppRow(vm, app, app.key in selectedKeys, border)
            }
        }

        // Action bar
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionLabel("${selectedKeys.size} selected")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MonoButton("Export ZIP", vm::exportZip, modifier = Modifier.weight(1f))
                MonoButton("Save PNGs", vm::savePngs, filled = false, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AppRow(vm: MainViewModel, app: AppEntry, checked: Boolean, border: Boolean) {
    val tile by produceState<Bitmap?>(null, app.key, border) { value = vm.tile(app, 144, border) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = checked, onCheckedChange = { vm.toggleApp(app.key) },
            colors = CheckboxDefaults.colors(
                checkedColor = Mono.White, checkmarkColor = Mono.Black,
                uncheckedColor = Mono.TextFaint,
            ),
        )
        Box(Modifier.size(48.dp)) {
            tile?.let { Image(it.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize()) }
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(app.label, color = Mono.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium)
            Text(app.packageName, color = Mono.TextFaint, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall)
        }
        MonoButton("Pin", onClick = { vm.pinShortcut(app) }, filled = false)
    }
}
