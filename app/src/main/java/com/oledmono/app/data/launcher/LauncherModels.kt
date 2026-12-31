package com.oledmono.app.data.launcher

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.oledmono.app.data.icons.AppEntry

const val HOME_COLS = 4
const val HOME_ROWS = 5
const val DOCK_SLOTS = 4

/** One app placed on a home page. [cell] = row * HOME_COLS + column. */
data class HomeItem(val key: String, val page: Int, val cell: Int)

data class LauncherSettings(
    val monoIcons: Boolean = true,
    val iconBorder: Boolean = true,
    val labels: Boolean = true,
    val clock: Boolean = true,
    /** Black clock text, for light wallpapers such as the torn-paper ones. */
    val darkClock: Boolean = false,
)

/**
 * Immutable description of the home screen: freely positioned apps on pages plus a dock.
 * Every edit returns a new layout, which keeps the view-model logic trivial.
 */
data class HomeLayout(
    val items: List<HomeItem> = emptyList(),
    val dock: List<String> = emptyList(),
) {
    /** Number of pages that hold something (at least 1). */
    val pageCount: Int get() = (items.maxOfOrNull { it.page } ?: 0) + 1

    fun itemAt(page: Int, cell: Int): HomeItem? = items.firstOrNull { it.page == page && it.cell == cell }
    fun isOnHome(key: String): Boolean = items.any { it.key == key }
    fun isDocked(key: String): Boolean = key in dock
    fun contains(key: String): Boolean = isOnHome(key) || isDocked(key)

    fun pruned(valid: Set<String>): HomeLayout =
        HomeLayout(items.filter { it.key in valid }, dock.filter { it in valid }).compacted()

    fun without(key: String): HomeLayout =
        HomeLayout(items.filterNot { it.key == key }, dock.filterNot { it == key }).compacted()

    /** Puts [key] on the first free cell, starting at [preferredPage]. */
    fun placed(key: String, preferredPage: Int = 0): HomeLayout {
        if (contains(key)) return this
        val total = HOME_COLS * HOME_ROWS
        val first = preferredPage.coerceIn(0, pageCount)
        val order = listOf(first) + (0..pageCount).filter { it != first }
        for (p in order) {
            val taken = items.filter { it.page == p }.map { it.cell }.toSet()
            val free = (0 until total).firstOrNull { it !in taken }
            if (free != null) return copy(items = items + HomeItem(key, p, free))
        }
        return this
    }

    /** Moves an app to a grid cell; if the cell is occupied the two apps swap places. */
    fun moved(key: String, page: Int, cell: Int): HomeLayout {
        val occupant = itemAt(page, cell)
        if (occupant?.key == key) return this
        val src = items.firstOrNull { it.key == key }
        val dockIdx = dock.indexOf(key)
        var out = HomeLayout(
            items = items.filterNot { it.key == key || it.key == occupant?.key },
            dock = dock.filterNot { it == key },
        )
        out = out.copy(items = out.items + HomeItem(key, page, cell))
        if (occupant != null) {
            out = when {
                src != null -> out.copy(items = out.items + HomeItem(occupant.key, src.page, src.cell))
                dockIdx >= 0 -> out.copy(
                    dock = out.dock.toMutableList().also { it.add(dockIdx.coerceAtMost(it.size), occupant.key) }
                )
                else -> out.placed(occupant.key, page)
            }
        }
        return out.compacted()
    }

    /** Moves an app (from the grid or within the dock) into a dock slot, swapping if occupied. */
    fun movedToDock(key: String, slot: Int): HomeLayout {
        val s = slot.coerceIn(0, DOCK_SLOTS - 1)
        val src = items.firstOrNull { it.key == key }
        val dockIdx = dock.indexOf(key)
        val newDock = dock.toMutableList()
        val newItems = items.filterNot { it.key == key }
        var displaced: String? = null
        val occ = newDock.getOrNull(s)
        if (dockIdx >= 0) {
            if (occ != null && occ != key) {
                newDock[dockIdx] = occ
                newDock[s] = key
            } else if (occ == null) {
                newDock.removeAt(dockIdx)
                newDock.add(key)
            }
        } else if (occ != null) {
            newDock[s] = key
            displaced = occ
        } else {
            if (newDock.size >= DOCK_SLOTS) return this
            newDock.add(key)
        }
        var out = HomeLayout(newItems, newDock)
        if (displaced != null) {
            out = if (src != null) out.copy(items = out.items + HomeItem(displaced, src.page, src.cell))
            else out.placed(displaced, 0)
        }
        return out.compacted()
    }

    fun docked(key: String): HomeLayout =
        if (isDocked(key) || dock.size >= DOCK_SLOTS) this
        else HomeLayout(items.filterNot { it.key == key }, dock + key).compacted()

    fun undocked(key: String, page: Int): HomeLayout =
        if (!isDocked(key)) this else copy(dock = dock.filterNot { it == key }).placed(key, page)

    /** Renumbers pages so there are no empty pages in between. */
    private fun compacted(): HomeLayout {
        val used = items.map { it.page }.distinct().sorted()
        if (used.isEmpty()) return this
        val map = used.withIndex().associate { (i, p) -> p to i }
        return copy(items = items.map { it.copy(page = map.getValue(it.page)) })
    }
}

/** Intents the launcher fires for an app. */
object LauncherIntents {
    fun launch(app: AppEntry): Intent = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_LAUNCHER)
        .setComponent(app.component)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)

    fun appInfo(packageName: String): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))

    fun uninstall(packageName: String): Intent =
        Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName"))
}
