package com.oledmono.app.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.oledmono.app.data.wallpaper.WallpaperSpec
import com.oledmono.app.theme.Mono
import com.oledmono.app.ui.MainViewModel
import com.oledmono.app.ui.components.SectionLabel

/** Two-column wallpaper grid. Tapping selects and jumps to the Preview tab. */
@Composable
fun GalleryScreen(vm: MainViewModel, onOpenPreview: () -> Unit) {
    val selected by vm.selected.collectAsStateWithLifecycle()

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.padding(bottom = 4.dp)) {
                SectionLabel("OLED Mono")
                Text("Wallpapers", style = MaterialTheme.typography.displayMedium, color = Mono.White)
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) { SectionLabel("Pure OLED black \u00B7 pixels fully off") }
        items(vm.pureBlack, key = { it.id }) { spec ->
            Thumb(vm, spec, spec.id == selected.id) { vm.select(spec.id); onOpenPreview() }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            SectionLabel("Torn paper \u00B7 split monochrome", Modifier.padding(top = 10.dp))
        }
        items(vm.torn, key = { it.id }) { spec ->
            Thumb(vm, spec, spec.id == selected.id) { vm.select(spec.id); onOpenPreview() }
        }
    }
}

@Composable
private fun Thumb(vm: MainViewModel, spec: WallpaperSpec, selected: Boolean, onClick: () -> Unit) {
    val bmp by produceState<Bitmap?>(null, spec.id) { value = vm.thumbnail(spec) }
    val shape = RoundedCornerShape(18.dp)
    Column {
        // The Box reserves the cell's size immediately; the bitmap fades in once rendered.
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(9f / 19.5f)
                .clip(shape)
                .border(if (selected) 2.dp else 1.dp, if (selected) Mono.White else Mono.Hairline, shape)
                .clickable(onClick = onClick),
        ) {
            bmp?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = spec.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Text(
            spec.title.uppercase(),
            color = if (selected) Mono.White else Mono.TextMuted,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(top = 8.dp, start = 4.dp),
        )
    }
}
