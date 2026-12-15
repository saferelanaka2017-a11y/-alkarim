package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.example.data.model.ColorStylePreset

// Royal Emerald & Gold
private val EmeraldGoldDark = darkColorScheme(
    primary = Color(0xFFE6B84D),
    onPrimary = Color(0xFF1F1600),
    primaryContainer = Color(0xFF154B3E),
    onPrimaryContainer = Color(0xFFFBE6B2),
    secondary = Color(0xFF4CD4B0),
    onSecondary = Color(0xFF00382B),
    secondaryContainer = Color(0xFF0C382E),
    onSecondaryContainer = Color(0xFF9CF2D8),
    tertiary = Color(0xFFD8B878),
    onTertiary = Color(0xFF281D06),
    background = Color(0xFF071915),
    onBackground = Color(0xFFF1F5F2),
    surface = Color(0xFF0C221D),
    onSurface = Color(0xFFF1F5F2),
    surfaceVariant = Color(0xFF15322B),
    onSurfaceVariant = Color(0xFFB5C7C0),
    outline = Color(0xFF2B5247),
    outlineVariant = Color(0xFF1A3A32),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF330000)
)

private val EmeraldGoldLight = lightColorScheme(
    primary = Color(0xFF0F6B54),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD0F2E6),
    onPrimaryContainer = Color(0xFF032D22),
    secondary = Color(0xFFB8861B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFBE9BE),
    onSecondaryContainer = Color(0xFF362500),
    tertiary = Color(0xFF2B5B4E),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF7F4EC),
    onBackground = Color(0xFF14211D),
    surface = Color(0xFFFFFCF5),
    onSurface = Color(0xFF14211D),
    surfaceVariant = Color(0xFFE9E4D8),
    onSurfaceVariant = Color(0xFF4A5A54),
    outline = Color(0xFFC5BEB0),
    outlineVariant = Color(0xFFDFD9CB),
    error = Color(0xFFC62828),
    onError = Color(0xFFFFFFFF)
)

// Midnight Sapphire
private val MidnightSapphireDark = darkColorScheme(
    primary = Color(0xFF7CB8FF),
    onPrimary = Color(0xFF00244A),
    primaryContainer = Color(0xFF13335A),
    onPrimaryContainer = Color(0xFFD2E4FF),
    secondary = Color(0xFFE7C26B),
    onSecondary = Color(0xFF281C00),
    secondaryContainer = Color(0xFF23324D),
    onSecondaryContainer = Color(0xFFF7E2AE),
    background = Color(0xFF091220),
    onBackground = Color(0xFFEFF4FA),
    surface = Color(0xFF0F1C30),
    onSurface = Color(0xFFEFF4FA),
    surfaceVariant = Color(0xFF192B45),
    onSurfaceVariant = Color(0xFFB1C2DA),
    outline = Color(0xFF2E476C),
    outlineVariant = Color(0xFF1C2F4B)
)

private val MidnightSapphireLight = lightColorScheme(
    primary = Color(0xFF1A569B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD5E6FF),
    onPrimaryContainer = Color(0xFF001C3B),
    secondary = Color(0xFFA67C1E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFBE9BE),
    onSecondaryContainer = Color(0xFF332300),
    background = Color(0xFFF4F7FB),
    onBackground = Color(0xFF111C2B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111C2B),
    surfaceVariant = Color(0xFFE3EAF3),
    onSurfaceVariant = Color(0xFF445368),
    outline = Color(0xFFBCC8D8),
    outlineVariant = Color(0xFFD8E0EC)
)

// Desert Amber
private val DesertAmberDark = darkColorScheme(
    primary = Color(0xFFF2B66D),
    onPrimary = Color(0xFF2E1800),
    primaryContainer = Color(0xFF4E3012),
    onPrimaryContainer = Color(0xFFFFDFB8),
    secondary = Color(0xFFE08B67),
    onSecondary = Color(0xFF2F1205),
    secondaryContainer = Color(0xFF3A251B),
    onSecondaryContainer = Color(0xFFFFD6C4),
    background = Color(0xFF18110B),
    onBackground = Color(0xFFF8F0E8),
    surface = Color(0xFF231911),
    onSurface = Color(0xFFF8F0E8),
    surfaceVariant = Color(0xFF33251B),
    onSurfaceVariant = Color(0xFFD2C0B0),
    outline = Color(0xFF564030),
    outlineVariant = Color(0xFF3D2C20)
)

private val DesertAmberLight = lightColorScheme(
    primary = Color(0xFF9E5A14),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFE2C4),
    onPrimaryContainer = Color(0xFF341B00),
    secondary = Color(0xFF7B4B2A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF6DFCF),
    onSecondaryContainer = Color(0xFF2C1606),
    background = Color(0xFFFAF5EE),
    onBackground = Color(0xFF241A12),
    surface = Color(0xFFFFFBF6),
    onSurface = Color(0xFF241A12),
    surfaceVariant = Color(0xFFEDE2D5),
    onSurfaceVariant = Color(0xFF5B4D40),
    outline = Color(0xFFCBBBA9),
    outlineVariant = Color(0xFFE2D6C8)
)

// Obsidian OLED
private val ObsidianDark = darkColorScheme(
    primary = Color(0xFF5CE1B8),
    onPrimary = Color(0xFF00291E),
    primaryContainer = Color(0xFF0E392E),
    onPrimaryContainer = Color(0xFFB5F7E1),
    secondary = Color(0xFFE8C56E),
    onSecondary = Color(0xFF271D00),
    secondaryContainer = Color(0xFF1F2227),
    onSecondaryContainer = Color(0xFFF8E5AF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF2F4F7),
    surface = Color(0xFF0B0D10),
    onSurface = Color(0xFFF2F4F7),
    surfaceVariant = Color(0xFF16191F),
    onSurfaceVariant = Color(0xFFAEB6C2),
    outline = Color(0xFF2B303A),
    outlineVariant = Color(0xFF1A1E25)
)

private val ObsidianLight = lightColorScheme(
    primary = Color(0xFF0C7B5E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCFF4E7),
    onPrimaryContainer = Color(0xFF00291D),
    secondary = Color(0xFF8C6D1F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF5E6B8),
    onSecondaryContainer = Color(0xFF2A1E00),
    background = Color(0xFFF5F6F8),
    onBackground = Color(0xFF101318),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF101318),
    surfaceVariant = Color(0xFFE5E8EE),
    onSurfaceVariant = Color(0xFF4A505C),
    outline = Color(0xFFC2C8D2),
    outlineVariant = Color(0xFFDCE0E8)
)

fun colorSchemeFor(style: ColorStylePreset, darkTheme: Boolean): ColorScheme = when (style) {
    ColorStylePreset.EMERALD_GOLD -> if (darkTheme) EmeraldGoldDark else EmeraldGoldLight
    ColorStylePreset.MIDNIGHT_SAPPHIRE -> if (darkTheme) MidnightSapphireDark else MidnightSapphireLight
    ColorStylePreset.DESERT_AMBER -> if (darkTheme) DesertAmberDark else DesertAmberLight
    ColorStylePreset.OBSIDIAN_NIGHT -> if (darkTheme) ObsidianDark else ObsidianLight
}
