package com.example.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

data class ColorPreset(
    val name: String,
    val hex: String
)

object NoxColors {
    val defaultHex = "#FFFFFF"

    val presets: List<ColorPreset> = listOf(
        ColorPreset("Pure White", "#FFFFFF"),
        ColorPreset("Nothing Red", "#FF3030"),
        ColorPreset("Orange", "#FF9F43"),
        ColorPreset("Green", "#54DB87"),
        ColorPreset("Blue", "#62A9FF"),
        ColorPreset("Purple", "#C59AFF"),
        ColorPreset("Cyan", "#00E5FF"),
        ColorPreset("Pink", "#FF69B4")
    )

    fun parseHex(hex: String, fallback: Color = Color.White): Color {
        val cleaned = hex.trim().removePrefix("#").uppercase()
        if (cleaned.length != 6 && cleaned.length != 8) return fallback
        return try {
            val value = cleaned.toLong(16)
            if (cleaned.length == 6) {
                Color((0xFF000000L or value).toInt())
            } else {
                Color(value.toInt())
            }
        } catch (_: NumberFormatException) {
            fallback
        }
    }

    fun isValidHex(hex: String): Boolean {
        val cleaned = hex.trim().removePrefix("#")
        return cleaned.length == 6 && cleaned.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
    }

    fun toHex(color: Color): String {
        val rgb = color.toArgb() and 0xFFFFFF
        return String.format("#%06X", rgb)
    }

    fun fromRgb(r: Int, g: Int, b: Int): Color =
        Color(red = r.coerceIn(0, 255), green = g.coerceIn(0, 255), blue = b.coerceIn(0, 255))

    fun applyNightTint(color: Color, nightMode: Boolean, redMonochrome: Boolean, dimFactor: Float): Color {
        val effective = if (nightMode && redMonochrome) Color(0xFFFF2424) else color
        return if (nightMode) {
            effective.copy(alpha = (effective.alpha * dimFactor.coerceIn(0.18f, 1f)))
        } else {
            effective
        }
    }
}
