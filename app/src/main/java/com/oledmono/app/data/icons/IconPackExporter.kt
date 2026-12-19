package com.oledmono.app.data.icons

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Exports generated tiles two ways:
 *
 *  1. A ZIP laid out like an icon-pack project (`res/drawable-nodpi/NAME.png` + `appfilter.xml`).
 *     NOTE: Nova/Lawnchair/etc. install icon packs as APKs. The ZIP is the *source* for such a pack
 *     (drop it into any open-source icon-pack template and build), it is not directly installable.
 *  2. Loose PNGs saved to Pictures/OLED Mono (Android 10+), which any launcher can use through its
 *     per-icon "choose from gallery" option.
 */
class IconPackExporter(
    private val context: Context,
    private val repo: IconRepository,
) {
    data class ZipResult(val file: File, val count: Int)

    suspend fun exportZip(apps: List<AppEntry>, style: IconStyle, sizePx: Int = 192): ZipResult =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "OLED-Mono-IconPack.zip")
            val names = drawableNames(apps)

            ZipOutputStream(file.outputStream().buffered()).use { zip ->
                val filter = buildAppFilter(apps, names)
                zip.putNextEntry(ZipEntry("res/xml/appfilter.xml")); zip.write(filter.toByteArray()); zip.closeEntry()
                zip.putNextEntry(ZipEntry("assets/appfilter.xml")); zip.write(filter.toByteArray()); zip.closeEntry()
                zip.putNextEntry(ZipEntry("README.txt")); zip.write(README.toByteArray()); zip.closeEntry()

                for (app in apps) {
                    val bmp = repo.tile(app, sizePx, style)
                    zip.putNextEntry(ZipEntry("res/drawable-nodpi/${names.getValue(app)}.png"))
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, zip)
                    zip.closeEntry()
                }
            }
            ZipResult(file, apps.size)
        }

    fun shareIntent(file: File): Intent {
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(send, "Export icon pack").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    /** @return number saved, or -1 when the device is older than Android 10 (needs legacy storage). */
    suspend fun saveToPictures(apps: List<AppEntry>, style: IconStyle, sizePx: Int = 256): Int =
        withContext(Dispatchers.IO) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext -1
            val resolver = context.contentResolver
            var saved = 0
            for (app in apps) {
                val bmp = repo.tile(app, sizePx, style)
                val safe = app.label.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').ifEmpty { "app" }
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "OLEDMono_$safe.png")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/OLED Mono")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: continue
                val ok = resolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } == true
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                if (ok) saved++
            }
            saved
        }

    // ---- helpers ----

    private fun drawableNames(apps: List<AppEntry>): Map<AppEntry, String> {
        val used = HashSet<String>()
        return apps.associateWith { app ->
            val base = "ic_" + app.packageName.lowercase().replace(Regex("[^a-z0-9]+"), "_")
            var name = base
            var i = 2
            while (!used.add(name)) name = "${base}_${i++}"
            name
        }
    }

    private fun buildAppFilter(apps: List<AppEntry>, names: Map<AppEntry, String>): String = buildString {
        appendLine("""<?xml version="1.0" encoding="utf-8"?>""")
        appendLine("<resources>")
        for (app in apps) {
            val component = "ComponentInfo{${app.packageName}/${app.activityName}}".xmlEscape()
            appendLine("""    <item component="$component" drawable="${names.getValue(app)}" />""")
        }
        appendLine("</resources>")
    }

    private fun String.xmlEscape() =
        replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private companion object {
        val README = """
            OLED Mono icon pack (source layout)
            ===================================
            res/drawable-nodpi/NAME.png   192px monochrome tiles
            res/xml/appfilter.xml      component -> drawable mapping (ADW/Nova format)
            assets/appfilter.xml       same file, for templates that read from assets

            Android launchers install icon packs as APKs. To use this as a pack, copy these files into an
            open-source icon-pack template project, build the APK, install it, then pick it in your
            launcher (Nova, Lawnchair, Niagara, Smart Launcher, ...).

            No build step wanted? Use "Save PNGs to Pictures" in the app and set icons one by one from
            your launcher's "Edit icon -> Gallery" option, or pin per-app shortcuts from the app.
        """.trimIndent()
    }
}
