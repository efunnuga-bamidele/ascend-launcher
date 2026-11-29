package com.dele.ascend.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

/**
 * A theme is just a set of colours. To add your own, copy one block in [Themes.all],
 * change the id, name and colours, and push to GitHub.
 * `icons` are the top/bottom colours of the glossy icon tiles.
 */
data class AscendTheme(
    val id: String,
    val name: String,
    val bg: Color,
    val panel: Color,
    val accent: Color,
    val accent2: Color,
    val text: Color,
    val dim: Color,
    val icons: List<Pair<Color, Color>>,
    val light: Boolean = false,
)

private fun c(hex: Long) = Color(0xFF000000 or hex)
private fun g(top: Long, bottom: Long) = c(top) to c(bottom)

object Themes {
    val all = listOf(
        AscendTheme("monarch", "MONARCH BLUE", c(0x02060F), c(0x0A1A36), c(0x4FC3FF), c(0x8B5CF6), c(0xE4F0FF), c(0x8CA6C8),
            listOf(g(0x5CCBFF, 0x1E5FD0), g(0xA78BFA, 0x5B2FD0), g(0x3DE6CE, 0x0E8F8A), g(0x7FB2FF, 0x2B4FB8))),
        AscendTheme("ember", "EMBER GLASS", c(0x15171C), c(0x2A2F3B), c(0xFF6B6B), c(0xF6C568), c(0xFFF1EC), c(0xBFAFAC),
            listOf(g(0xF8CC72, 0xB8782E), g(0x62BBF7, 0x2B5FB0), g(0x74E6A6, 0x2FA868), g(0xA9B6C7, 0x56627A))),
        AscendTheme("reactor", "REACTOR GOLD", c(0x120406), c(0x2E0B10), c(0xFFC447), c(0xFF4B4B), c(0xFFF3D6), c(0xC9A27A),
            listOf(g(0xFFD564, 0xC7861A), g(0xFF6557, 0xA81818), g(0xFFA654, 0xC2500E))),
        AscendTheme("neon", "NEON CITY", c(0x0A0314), c(0x1E0D36), c(0xFF3DCB), c(0x2DE2FF), c(0xF8E8FF), c(0xB79AD0),
            listOf(g(0xFF66DA, 0xB0178F), g(0x57EAFF, 0x1687C2), g(0xAD75FF, 0x5A22C9), g(0xFFDB57, 0xE08A00))),
        AscendTheme("emerald", "EMERALD GRID", c(0x020B06), c(0x08281A), c(0x3DFF8B), c(0xB6FF3D), c(0xDFFFE9), c(0x7FB894),
            listOf(g(0x66FFA5, 0x128F4A), g(0xCCFF66, 0x5E9E0E), g(0x47E6C6, 0x0E7F72))),
        AscendTheme("solar", "SOLAR FLARE", c(0x100701), c(0x2E1705), c(0xFF9A2E), c(0xFFE14D), c(0xFFF0DC), c(0xC9A583),
            listOf(g(0xFFB757, 0xD9600A), g(0xFFE875, 0xD9A20A), g(0xFF8266, 0xB8301A))),
        AscendTheme("arctic", "ARCTIC LIGHT", c(0xF2F7FC), c(0xFFFFFF), c(0x0A84FF), c(0x5E5CE6), c(0x0E1A2B), c(0x5B6B80),
            listOf(g(0x74C8FF, 0x0A6FE0), g(0x9694FF, 0x4A3FD0), g(0x66E4C6, 0x0E9F8A), g(0xFFB975, 0xE0660A)), light = true),
        AscendTheme("amethyst", "ROYAL AMETHYST", c(0x0B0514), c(0x21133A), c(0xC77DFF), c(0xFF7AB6), c(0xF3E8FF), c(0xA892C4),
            listOf(g(0xD08FFF, 0x7A2FD0), g(0xFF8CC0, 0xC22A72), g(0x8FA2FF, 0x3A48C9))),
        AscendTheme("steam", "STEAMWORKS", c(0x0B0D0E), c(0x1E2628), c(0xE8935A), c(0x3DD6C6), c(0xF2E9E1), c(0xA39A92),
            listOf(g(0xF2A973, 0xA8531E), g(0x57E4D4, 0x157F78), g(0xC9CED6, 0x6F7885))),
        AscendTheme("mono", "MIDNIGHT MONO", c(0x000000), c(0x161616), c(0xFFFFFF), c(0x9A9A9A), c(0xF5F5F5), c(0x8A8A8A),
            listOf(g(0x666666, 0x1E1E1E), g(0x858585, 0x333333))),
    )

    fun byId(id: String): AscendTheme = all.firstOrNull { it.id == id } ?: all[0]
}

/** The live palette. Everything on screen reads its colours from here. */
object Sys {
    var theme by mutableStateOf(Themes.all[0])

    val Bg get() = theme.bg
    val Panel get() = theme.panel
    val Cyan get() = theme.accent
    val CyanDim get() = theme.accent.copy(alpha = 0.35f)
    val Violet get() = theme.accent2
    val Text get() = theme.text
    val Dim get() = theme.dim
    val Ok get() = if (theme.light) Color(0xFF0E9F6E) else Color(0xFF34E3A1)
    val Warn get() = if (theme.light) Color(0xFFC96A00) else Color(0xFFFFB454)
    val Mono = FontFamily.Monospace
}
