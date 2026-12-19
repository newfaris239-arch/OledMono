# OLED Mono: Black & White Theme Suite

Kotlin + Jetpack Compose (Material 3). minSdk 26, target/compile 35.

## Build
Open the folder in Android Studio (Ladybug or newer) and let it sync, or run `gradle wrapper --gradle-version 8.9`
once and then `./gradlew assembleDebug`. The wrapper JAR is not included.

## Structure
```
app/src/main/java/com/oledmono/app/
  MainActivity.kt                 edge-to-edge host
  theme/        Color.kt Type.kt Theme.kt        M3 OLED tokens (#000000 surfaces, white text)
  data/
    Prefs.kt
    wallpaper/  WallpaperModels / WallpaperRenderer / WallpaperRepository   procedural pure-black + torn-paper
    icons/      IconRenderer / IconRepository / IconPackExporter / ShortcutPinner
  system/       WallpaperApplier.kt  PermissionManager.kt
  ui/
    MainViewModel.kt  OledMonoApp.kt
    components/ MonoComponents.kt
    preview/    PhoneFrame / Overlays (lock + home mocks) / MockGlyphs
    screens/    Onboarding, Gallery, Preview, Icons, Guide
```

## What works natively vs. what doesn't
| Feature | Status |
|---|---|
| Home / lock / both wallpapers (`WallpaperManager.setBitmap` with FLAG_SYSTEM / FLAG_LOCK) | Native. Needs only the install-time `SET_WALLPAPER` permission. |
| "Set as" fallback (`ACTION_ATTACH_DATA`) | Native, for OEM skins that ignore FLAG_LOCK. |
| Themed icons (Android 13+) | OS feature. Only apps shipping a monochrome layer; tint comes from wallpaper colours. |
| Icon packs | Only in launchers that support them (Nova, Lawnchair, Niagara, Smart Launcher...). Export ZIP is pack *source*, not an installable APK. |
| Pinned shortcuts with the mono tile | Launcher workaround. Adds an icon, does not replace the original. |
| System-wide icon replacement, lock-screen clock/widgets | Not possible for a normal app. The Preview tab is a design reference. |

## Notes
- Temperature in the preview is battery temperature (`ACTION_BATTERY_CHANGED`). Android has no public ambient-weather API.
- Glyph extraction uses each app's monochrome layer, then the adaptive foreground silhouette, and falls back to the app's initial when the art is full-bleed.
- This project was written without an Android SDK available, so it has not been compiled. Expect to fix small issues on first sync.
