package com.oledmono.app.ui.preview

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.oledmono.app.theme.Mono
import kotlinx.coroutines.delay
import java.time.LocalDateTime

/** Live clock that ticks every 30 s (enough for an HH:mm display). */
@Composable
fun rememberNow(): State<LocalDateTime> = produceState(LocalDateTime.now()) {
    while (true) {
        value = LocalDateTime.now()
        delay(30_000)
    }
}

data class BatteryInfo(val percent: Int, val tempC: Float?, val charging: Boolean)

private fun readBattery(i: Intent?): BatteryInfo {
    val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val pct = if (level >= 0 && scale > 0) level * 100 / scale else 0
    val rawTemp = i?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
    val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    return BatteryInfo(
        percent = pct,
        tempC = if (rawTemp == Int.MIN_VALUE) null else rawTemp / 10f,   // reported in tenths of °C
        charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL,
    )
}

/**
 * Real device battery level and battery temperature from the ACTION_BATTERY_CHANGED broadcast.
 * No permission needed. (Android has no public API for ambient weather temperature.)
 */
@Composable
fun rememberBattery(): State<BatteryInfo> {
    val context = LocalContext.current
    val state = remember {
        mutableStateOf(readBattery(context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))))
    }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) { state.value = readBattery(intent) }
        }
        ContextCompat.registerReceiver(
            context, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose { context.unregisterReceiver(receiver) }
    }
    return state
}

/**
 * Phone mock. [content] receives a scale unit `u` (1.0 at a 360dp-wide frame) so every overlay
 * can size text and tiles proportionally with plain `(n * u).dp / .sp`.
 */
@Composable
fun PhoneFrame(
    wallpaper: android.graphics.Bitmap?,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(u: Float) -> Unit,
) {
    BoxWithConstraints(modifier.aspectRatio(9f / 19.5f)) {
        val u = maxWidth.value / 360f
        val shape = RoundedCornerShape((34 * u).dp)
        Box(
            Modifier
                .fillMaxSize()
                .clip(shape)
                .background(Color.Black)
                .border((1.5f * u).dp, Mono.TextFaint, shape)
        ) {
            val image = remember(wallpaper) { wallpaper?.asImageBitmap() }
            if (image != null) {
                Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            // Punch-hole camera
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = (12 * u).dp)
                    .size((9 * u).dp)
                    .background(Color.Black, CircleShape)
                    .border((0.8f * u).dp, Mono.Hairline, CircleShape)
            )
            content(u)
        }
    }
}
