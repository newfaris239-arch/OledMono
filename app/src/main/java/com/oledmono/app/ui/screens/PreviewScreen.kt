package com.oledmono.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.oledmono.app.system.ApplyTarget
import com.oledmono.app.theme.Mono
import com.oledmono.app.ui.MainViewModel
import com.oledmono.app.ui.components.MonoButton
import com.oledmono.app.ui.components.MonoChip
import com.oledmono.app.ui.components.SectionLabel
import com.oledmono.app.ui.preview.HomeLayout
import com.oledmono.app.ui.preview.HomeOverlay
import com.oledmono.app.ui.preview.LockOverlay
import com.oledmono.app.ui.preview.PhoneFrame
import com.oledmono.app.ui.preview.rememberBattery
import com.oledmono.app.ui.preview.rememberNow

private enum class PreviewMode { LOCK, HOME }

/** Inspect the selected wallpaper with lock/home widgets and icon layouts, then apply it. */
@Composable
fun PreviewScreen(vm: MainViewModel) {
    val spec by vm.selected.collectAsStateWithLifecycle()
    val bmp by vm.previewBitmap.collectAsStateWithLifecycle()
    val target by vm.target.collectAsStateWithLifecycle()
    val applying by vm.applying.collectAsStateWithLifecycle()
    val now by rememberNow()
    val battery by rememberBattery()

    var mode by rememberSaveable { mutableStateOf(PreviewMode.LOCK) }
    var layout by rememberSaveable { mutableStateOf(HomeLayout.DIAGONAL) }

    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.fillMaxWidth()) {
            SectionLabel("Theme preview")
            Text(spec.title, style = MaterialTheme.typography.displayMedium, color = Mono.White)
        }

        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MonoChip("Lock", mode == PreviewMode.LOCK, { mode = PreviewMode.LOCK })
            MonoChip("Home", mode == PreviewMode.HOME, { mode = PreviewMode.HOME })
            if (mode == PreviewMode.HOME) {
                HomeLayout.entries.forEach { l -> MonoChip(l.label, layout == l, { layout = l }) }
            }
        }

        PhoneFrame(bmp, Modifier.fillMaxWidth(0.72f)) { u ->
            when (mode) {
                PreviewMode.LOCK -> LockOverlay(u, spec, now, battery)
                PreviewMode.HOME -> HomeOverlay(u, spec, layout, now)
            }
        }

        Text(
            "Clock, date and widgets are drawn by your launcher or a widget app. This is a design reference " +
                "for pairing them with the wallpaper. Battery and temperature are live readings from this device.",
            color = Mono.TextFaint, style = MaterialTheme.typography.bodySmall,
        )

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("Apply to")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ApplyTarget.entries.forEach { t -> MonoChip(t.label, target == t, { vm.setTarget(t) }) }
            }
            MonoButton(
                if (applying) "Applying\u2026" else "Apply wallpaper",
                onClick = vm::applyWallpaper, enabled = !applying, modifier = Modifier.fillMaxWidth(),
            )
            MonoButton(
                "Use system picker", onClick = vm::openSystemSetAs, filled = false,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
