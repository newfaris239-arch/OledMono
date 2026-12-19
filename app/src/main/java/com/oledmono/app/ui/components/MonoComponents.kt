package com.oledmono.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.oledmono.app.theme.Mono

/** Pill button. filled = white fill/black text; otherwise hairline outline/white text. */
@Composable
fun MonoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    filled: Boolean = true,
) {
    val shape = RoundedCornerShape(50)
    val fg = if (filled) Mono.Black else Mono.White
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.4f)
            .clip(shape)
            .then(
                if (filled) Modifier.background(Mono.White)
                else Modifier.border(BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)), shape)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text.uppercase(), color = fg, style = MaterialTheme.typography.labelLarge)
    }
}

/** Selectable chip used for Home/Lock/Both and layout pickers. */
@Composable
fun MonoChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .clip(shape)
            .then(
                if (selected) Modifier.background(Mono.White)
                else Modifier.border(1.dp, Mono.Hairline, shape)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text.uppercase(),
            color = if (selected) Mono.Black else Mono.White,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier = modifier,
        color = Mono.TextFaint,
        style = MaterialTheme.typography.labelSmall,
    )
}

/** Bordered near-black card. */
@Composable
fun MonoCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Mono.Ink900)
            .border(1.dp, Mono.Hairline, shape)
            .padding(16.dp)
    ) { content() }
}

/** Bottom tab bar with letter-spaced labels and a short white indicator on the active tab. */
@Composable
fun MonoTabBar(labels: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Mono.Black)
            .navigationBarsPadding()
    ) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Mono.Hairline))
        Row(Modifier.fillMaxWidth().height(56.dp)) {
            labels.forEachIndexed { i, label ->
                val active = i == selectedIndex
                Column(
                    Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clickable { onSelect(i) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                ) {
                    Text(
                        label.uppercase(),
                        color = if (active) Mono.White else Mono.TextFaint,
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Box(
                        Modifier
                            .padding(top = 6.dp)
                            .width(16.dp)
                            .height(2.dp)
                            .background(if (active) Mono.White else Color.Transparent)
                    )
                }
            }
        }
    }
}

/** Filled dot = satisfied, hollow ring = not. */
@Composable
fun StatusDot(ok: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(14.dp)
            .clip(CircleShape)
            .then(
                if (ok) Modifier.background(Mono.White)
                else Modifier.border(1.5.dp, Mono.TextFaint, CircleShape)
            )
    )
}
