package com.oledmono.app.theme

import androidx.compose.ui.graphics.Color

/**
 * Design tokens for the monochrome OLED system.
 *
 * Rule of thumb: every large surface is #000000 so OLED pixels are fully off.
 * Raised surfaces step up only a few percent (Ink900..Ink700) and are used sparingly.
 */
object Mono {
    val Black = Color(0xFF000000)
    val White = Color(0xFFFFFFFF)

    val Ink900 = Color(0xFF0A0A0A)   // cards
    val Ink800 = Color(0xFF121212)   // inputs / pressed
    val Ink700 = Color(0xFF1C1C1C)   // highest container

    val Hairline = Color(0x33FFFFFF)   // 20% white borders
    val TextMuted = Color(0xB3FFFFFF)  // 70% white
    val TextFaint = Color(0x66FFFFFF)  // 40% white
}
