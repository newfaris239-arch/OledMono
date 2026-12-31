package com.oledmono.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.oledmono.app.theme.Mono
import com.oledmono.app.ui.components.MonoCard
import com.oledmono.app.ui.components.SectionLabel

private data class GuideItem(val tag: String, val title: String, val body: String)

private val GUIDE = listOf(
    GuideItem(
        "Native", "Wallpapers",
        "Home and lock wallpapers are set through the public WallpaperManager API. Works on stock Android. " +
            "Some skins (MIUI/HyperOS, One UI) route the lock screen through their own theme engine; use " +
            "\u201CUse system picker\u201D there."
    ),
    GuideItem(
        "Native", "Themed icons (Android 13+)",
        "Apps that ship a monochrome icon layer can be tinted by the OS under Settings \u203A Wallpaper & style " +
            "\u203A Themed icons. The tint comes from your wallpaper colors, not a fixed black/white, and apps without " +
            "that layer are not changed. OLED Mono\u2019s own icon includes one."
    ),
    GuideItem(
        "Native", "OLED Mono launcher",
        "The Launcher tab turns this app into a real home screen. Once you pick it as the default home app, " +
            "every icon on the home screen, dock and drawer is a black tile with a white glyph, over your wallpaper."
    ),
    GuideItem(
        "Launcher", "Icon packs",
        "Nova, Lawnchair, Niagara, Smart Launcher and similar launchers apply icon packs to every app. Pixel " +
            "Launcher and stock One UI Home do not. The exported ZIP is the source for a pack, so it must be built into an APK " +
            "first. Or save PNGs and set icons one by one from the launcher\u2019s \u201CEdit icon\u201D menu."
    ),
    GuideItem(
        "Workaround", "Pinned shortcuts",
        "The Pin button adds a new home-screen shortcut with a black tile that opens the app. It sits beside " +
            "the original icon, which stays in the app drawer. Some launchers add a small app badge to shortcuts."
    ),
    GuideItem(
        "Not possible", "System-wide icon replacement",
        "No public Android API lets a normal app replace other apps\u2019 icons, the status bar, or the lock-screen " +
            "clock. OEM theme stores (Samsung Theme Park, Xiaomi Themes) use their own formats. This app does not " +
            "claim to do any of that."
    ),
    GuideItem(
        "Tip", "Matching the reference look",
        "Use a torn-paper wallpaper, a launcher with icon-pack support, and a widget app (such as KWGT) for the " +
            "serif day, month and battery widgets. The Preview tab shows the intended layout."
    ),
)

@Composable
fun GuideScreen() {
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionLabel("What works where")
        Text("Guide", style = MaterialTheme.typography.displayMedium, color = Mono.White)
        GUIDE.forEach { g ->
            MonoCard(Modifier.fillMaxWidth()) {
                SectionLabel(g.tag)
                Text(g.title, style = MaterialTheme.typography.titleMedium, color = Mono.White,
                    modifier = Modifier.padding(top = 4.dp))
                Text(g.body, color = Mono.TextMuted, style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}
