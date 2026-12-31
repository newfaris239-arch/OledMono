package com.oledmono.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.oledmono.app.LauncherActivity
import com.oledmono.app.theme.Mono
import com.oledmono.app.ui.MainViewModel
import com.oledmono.app.ui.components.MonoButton
import com.oledmono.app.ui.components.MonoCard
import com.oledmono.app.ui.components.SectionLabel

/** Entry point for the built-in launcher: status, set-as-default and preview. */
@Composable
fun LauncherTabScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val setup by vm.setup.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshSetup() }

    val isDefault = setup.launcherPackage == context.packageName

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionLabel("Launcher")
        Text("Home", style = MaterialTheme.typography.displayMedium, color = Mono.White)

        MonoCard {
            Text(
                "OLED Mono is also a full home-screen launcher. Every app icon on the home screen, dock and " +
                    "app drawer is drawn as a black tile with a white glyph, over the wallpaper you set here.",
                color = Mono.TextMuted, style = MaterialTheme.typography.bodyMedium,
            )
        }

        MonoCard {
            Text(
                if (isDefault) "OLED Mono is your home app." else
                    "Current home app: ${setup.launcherLabel ?: "none chosen"}",
                color = Mono.White, style = MaterialTheme.typography.titleMedium,
            )
        }

        MonoButton(
            "Open launcher",
            { context.startActivity(Intent(context, LauncherActivity::class.java)) },
            modifier = Modifier.fillMaxWidth(),
        )
        if (!isDefault) {
            MonoButton(
                "Set as default home app", vm::openLauncherSettings,
                filled = false, modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "In the list that opens, choose OLED Mono. Pressing Home afterwards will open it.",
                color = Mono.TextFaint, style = MaterialTheme.typography.bodySmall,
            )
        }

        SectionLabel("What you get")
        MonoCard {
            Text(
                "\u2022 Home pages with a free grid and a dock\n" +
                    "\u2022 Swipe up for the app drawer with A\u2013Z sections and search\n" +
                    "\u2022 Long-press an app: move, dock, app info, uninstall, hide\n" +
                    "\u2022 Long-press empty space: settings and the wallpaper studio\n" +
                    "\u2022 Switch between mono tiles and original icons, border, labels, clock",
                color = Mono.TextMuted, style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
