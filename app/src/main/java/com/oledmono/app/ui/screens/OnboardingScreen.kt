package com.oledmono.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.oledmono.app.theme.Mono
import com.oledmono.app.ui.MainViewModel
import com.oledmono.app.ui.components.MonoButton
import com.oledmono.app.ui.components.MonoCard
import com.oledmono.app.ui.components.SectionLabel
import com.oledmono.app.ui.components.StatusDot

/**
 * Guided setup. Everything here is a *check*, not a runtime prompt: SET_WALLPAPER is an install-time
 * permission, and no Android permission exists for "replace icons", so the optional rows explain
 * launcher capabilities instead.
 */
@Composable
fun OnboardingScreen(vm: MainViewModel) {
    val status by vm.setup.collectAsStateWithLifecycle()

    // Re-check when the user returns from system settings (e.g. after changing the default launcher).
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshSetup() }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionLabel("Setup")
        Text("OLED\nMono.", style = MaterialTheme.typography.displayLarge, color = Mono.White)
        Text(
            "Pure black. Pure white. Let\u2019s make sure your phone can wear it.",
            color = Mono.TextMuted, style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(4.dp))

        CheckRow(
            ok = status.setWallpaperPermission, tag = "Required",
            title = "Wallpaper permission",
            body = "SET_WALLPAPER is granted automatically at install. No pop-up needed.",
        )
        CheckRow(
            ok = status.wallpaperAllowed, tag = "Required",
            title = "Device allows wallpaper changes",
            body = if (status.wallpaperAllowed) "Home and lock screen wallpapers can be set directly."
            else "Policy or the OEM blocks direct setting. Use \u201CUse system picker\u201D on the Preview tab.",
        )
        CheckRow(
            ok = status.pinShortcutSupported, tag = "Optional",
            title = "Pinned shortcuts",
            body = "Lets the Icons tab add monochrome shortcuts to your home screen.",
        )
        MonoCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatusDot(status.launcherSupportsIconPacks)
                Column(Modifier.weight(1f)) {
                    SectionLabel("Optional")
                    Text("Icon-pack launcher", style = MaterialTheme.typography.titleMedium, color = Mono.White)
                }
            }
            Text(
                buildString {
                    append("Current launcher: ${status.launcherLabel ?: "none selected"}. ")
                    append(
                        if (status.launcherSupportsIconPacks) "It can load icon packs."
                        else "It likely can\u2019t load icon packs. Nova, Lawnchair, Niagara or Smart Launcher can."
                    )
                },
                color = Mono.TextMuted, style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
            )
            MonoButton("Launcher settings", onClick = vm::openLauncherSettings, filled = false)
        }

        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MonoButton("Re-check", onClick = vm::refreshSetup, filled = false, modifier = Modifier.weight(1f))
            MonoButton("Continue", onClick = vm::completeOnboarding, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun CheckRow(ok: Boolean, tag: String, title: String, body: String) {
    MonoCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatusDot(ok)
            Column(Modifier.weight(1f)) {
                SectionLabel(tag)
                Text(title, style = MaterialTheme.typography.titleMedium, color = Mono.White)
            }
        }
        Text(body, color = Mono.TextMuted, style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 8.dp))
    }
}
