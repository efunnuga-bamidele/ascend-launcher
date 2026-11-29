package com.dele.ascend.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

/**
 * A theme is a set of colours plus a style.
 * `pro = true` gives the clean professional look (normal font, no grid, soft borders).
 * `pro = false` gives the sci-fi "System" look (mono font, grid, glowing borders).
 * To add your own, copy one line in [Themes.all], change the id, name and colours, and push.
 * `icons` are the top/bottom colours of the icon tiles.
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
    val pro: Boolean = false,
)

private fun c(hex: Long) = Color(0xFF000000 or hex)
private fun g(top: Long, bottom: Long) = c(top) to c(bottom)

object Themes {
    val all = listOf(
        // ── Professional ──
        AscendTheme("graphite", "Graphite", c(0x0F1115), c(0x1B1F27), c(0x6EA8FE), c(0x9BB4D6), c(0xECEFF4), c(0x8B94A3),
            listOf(g(0x5B8DEF, 0x3A63C8), g(0x4FB3A5, 0x2E8377), g(0x8F7BE8, 0x6450C4), g(0xE0916B, 0xBD6A45), g(0x6E7A8C, 0x4A5568)), pro = true),
        AscendTheme("navy", "Executive Navy", c(0x0A1224), c(0x14213D), c(0xE5B769), c(0x7FA3D9), c(0xF4EFE6), c(0x96A3B8),
            listOf(g(0xE9C27A, 0xB88A3A), g(0x5E86C4, 0x34558F), g(0x4FA5A0, 0x2C736F), g(0xC97B63, 0x9A5140)), pro = true),
        AscendTheme("sage", "Slate & Sage", c(0x111614), c(0x1D2622), c(0x8FBFA0), c(0xD9C9A3), c(0xEEF2EE), c(0x93A198),
            listOf(g(0x8FBFA0, 0x5E8F70), g(0xD9BE86, 0xA98C52), g(0x7DA3B8, 0x4F7488), g(0xB58FA6, 0x865F77)), pro = true),
        AscendTheme("carbon", "Carbon", c(0x0C0C0D), c(0x19191B), c(0xFF7A45), c(0xC9C9CF), c(0xF2F2F3), c(0x8E8E93),
            listOf(g(0x48484D, 0x2A2A2E), g(0xFF8A5B, 0xD95B2A), g(0x6C6C72, 0x3E3E43)), pro = true),
        AscendTheme("ocean", "Deep Ocean", c(0x071A1F), c(0x0F2A32), c(0x4FD1C5), c(0x7CC4F0), c(0xE6F4F4), c(0x86A6AB),
            listOf(g(0x4FD1C5, 0x2A9D94), g(0x63B3ED, 0x3478B8), g(0x7F9CF5, 0x4C63C4), g(0x68D391, 0x3A9D5F)), pro = true),
        AscendTheme("rosewood", "Rosewood", c(0x160C10), c(0x26151B), c(0xE8A0A8), c(0xD9B38C), c(0xF7ECEE), c(0xA8939A),
            listOf(g(0xD98A94, 0xA85763), g(0xD9B38C, 0xA67F55), g(0x9A8FC9, 0x675C99), g(0x7FB0A3, 0x4F8073)), pro = true),
        AscendTheme("ivory", "Ivory", c(0xF6F3EE), c(0xFFFFFF), c(0x2F5D8A), c(0xB5803A), c(0x1F2328), c(0x6B7078),
            listOf(g(0x4F7FB0, 0x2F5D8A), g(0xC99A55, 0x9C7030), g(0x5E9E8C, 0x3B7566), g(0xB5697A, 0x8A4455)), light = true, pro = true),
        AscendTheme("titanium", "Titanium", c(0xECEEF1), c(0xFFFFFF), c(0x3B5BDB), c(0x0CA678), c(0x15181D), c(0x646B75),
            listOf(g(0x5C7CFA, 0x3B5BDB), g(0x20C997, 0x0CA678), g(0xFF922B, 0xE8590C), g(0x868E96, 0x495057)), light = true, pro = true),
        AscendTheme("aurora", "Aurora", c(0x07101C), c(0x10202E), c(0x5EEAD4), c(0xA78BFA), c(0xE8F6F5), c(0x8CA3AD),
            listOf(g(0x5EEAD4, 0x2A9D8F), g(0xA78BFA, 0x6D4FD6), g(0x60A5FA, 0x2F6BD0), g(0xF0ABFC, 0xB45FCB)), pro = true),
        AscendTheme("sunset", "Sunset", c(0x1A0F1E), c(0x2A1830), c(0xFF8A5C), c(0xF06292), c(0xFFF0EA), c(0xB79CA8),
            listOf(g(0xFF9A6C, 0xE0603A), g(0xF06292, 0xB83A66), g(0xFFC46B, 0xD9902A), g(0x9C7BEA, 0x6A48C4)), pro = true),
        AscendTheme("forest", "Forest", c(0x0B1410), c(0x15241C), c(0x7BC47F), c(0xE0C06A), c(0xEDF5EE), c(0x8FA396),
            listOf(g(0x7BC47F, 0x3F8A4A), g(0xE0C06A, 0xAD8B36), g(0x5FB3A3, 0x2F7F72), g(0xC98B5E, 0x96603A)), pro = true),
        AscendTheme("mocha", "Mocha", c(0x16110E), c(0x261D18), c(0xD9A066), c(0xA7C4A0), c(0xF5EDE6), c(0xA39488),
            listOf(g(0xD9A066, 0xA66F3A), g(0xA7C4A0, 0x6E9468), g(0xC97F6B, 0x965040), g(0x8FA7C4, 0x5C7699)), pro = true),
        AscendTheme("cobalt", "Cobalt", c(0x081226), c(0x0F1E3D), c(0x5B9BFF), c(0xC8DCFF), c(0xEEF4FF), c(0x8EA3C7),
            listOf(g(0x5B9BFF, 0x2C62D6), g(0x7DD3FC, 0x2E90C8), g(0x818CF8, 0x4B52C9), g(0x34D399, 0x12916A)), pro = true),
        AscendTheme("blossom", "Blossom", c(0xFBF1F3), c(0xFFFFFF), c(0xD6457A), c(0x7C5CD6), c(0x2A1820), c(0x7C6770),
            listOf(g(0xF06292, 0xC2356B), g(0x9C7BEA, 0x6A48C4), g(0xFFA66B, 0xE06A2A), g(0x5EC4B8, 0x2A9488)), light = true, pro = true),
        // ── Sci-fi "System" ──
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
        AscendTheme("steam", "STEAMWORKS", c(0x0B0D0E), c(0x1E2628), c(0xE8935A), c(0x3DD6C6), c(0xF2E9E1), c(0xA39A92),
            listOf(g(0xF2A973, 0xA8531E), g(0x57E4D4, 0x157F78), g(0xC9CED6, 0x6F7885))),
    )

    fun byId(id: String): AscendTheme = all.firstOrNull { it.id == id } ?: all[0]
}

/** The live palette. Everything on screen reads its colours and font from here. */
object Sys {
    var theme by mutableStateOf(Themes.all[0])

    /** Icon size in dp, chosen in settings. */
    var iconSize by mutableIntStateOf(56)
    /** Small icons fit five to a row. */
    val columns: Int get() = if (iconSize <= 48) 5 else 4

    val Bg get() = theme.bg
    val Panel get() = theme.panel
    val Cyan get() = theme.accent
    val CyanDim get() = theme.accent.copy(alpha = 0.35f)
    val Violet get() = theme.accent2
    val Text get() = theme.text
    val Dim get() = theme.dim
    val Ok get() = if (theme.light) Color(0xFF0E9F6E) else Color(0xFF34E3A1)
    val Warn get() = if (theme.light) Color(0xFFC96A00) else Color(0xFFFFB454)
    val Mono: FontFamily get() = if (theme.pro) FontFamily.Default else FontFamily.Monospace
    /** Section headings: "◆ TITLE" in sci-fi themes, plain "Title" in professional ones. */
    fun heading(s: String): String = if (theme.pro) s else "◆ $s"
}
