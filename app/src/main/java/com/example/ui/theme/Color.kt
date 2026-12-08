package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.astro.Graha
import com.example.data.ThemePalette

@Immutable
data class PaletteSpec(
    val background: Color,
    val card: Color,
    val elevated: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val onAccentPrimary: Color,
    val lagnaStroke: Color
)

fun resolvePaletteSpec(palette: ThemePalette, isDark: Boolean): PaletteSpec = when (palette) {
    ThemePalette.CELESTIAL_GOLD -> if (isDark) {
        PaletteSpec(
            background = Color(0xFF0B0F19),
            card = Color(0xFF111827),
            elevated = Color(0xFF161F33),
            border = Color(0xFF1F2937),
            textPrimary = Color(0xFFF8FAFC),
            textSecondary = Color(0xFF94A3B8),
            accentPrimary = Color(0xFFF59E0B),
            accentSecondary = Color(0xFF818CF8),
            onAccentPrimary = Color(0xFF0B0F19),
            lagnaStroke = Color(0xFF22D3EE)
        )
    } else {
        PaletteSpec(
            background = Color(0xFFF8FAFC),
            card = Color(0xFFFFFFFF),
            elevated = Color(0xFFF1F5F9),
            border = Color(0xFFCBD5E1),
            textPrimary = Color(0xFF0F172A),
            textSecondary = Color(0xFF475569),
            accentPrimary = Color(0xFFD97706),
            accentSecondary = Color(0xFF4338CA),
            onAccentPrimary = Color.White,
            lagnaStroke = Color(0xFF0891B2)
        )
    }

    ThemePalette.VEDIC_SAFFRON -> if (isDark) {
        PaletteSpec(
            background = Color(0xFF140C0B),
            card = Color(0xFF1E1311),
            elevated = Color(0xFF281917),
            border = Color(0xFF3A2420),
            textPrimary = Color(0xFFFFF7ED),
            textSecondary = Color(0xFFCBB2A6),
            accentPrimary = Color(0xFFFB923C),
            accentSecondary = Color(0xFFF87171),
            onAccentPrimary = Color(0xFF140C0B),
            lagnaStroke = Color(0xFFFBBF24)
        )
    } else {
        PaletteSpec(
            background = Color(0xFFFFFDF9),
            card = Color(0xFFFFFFFF),
            elevated = Color(0xFFFFF4E8),
            border = Color(0xFFF0D6C2),
            textPrimary = Color(0xFF23130F),
            textSecondary = Color(0xFF6B4E44),
            accentPrimary = Color(0xFFEA580C),
            accentSecondary = Color(0xFFDC2626),
            onAccentPrimary = Color.White,
            lagnaStroke = Color(0xFFC2410C)
        )
    }

    ThemePalette.EMERALD_PANCHANGAM -> if (isDark) {
        PaletteSpec(
            background = Color(0xFF071310),
            card = Color(0xFF0D1E1A),
            elevated = Color(0xFF132A24),
            border = Color(0xFF1E3E35),
            textPrimary = Color(0xFFECFDF5),
            textSecondary = Color(0xFF94BEB2),
            accentPrimary = Color(0xFF10B981),
            accentSecondary = Color(0xFF2DD4BF),
            onAccentPrimary = Color(0xFF051A13),
            lagnaStroke = Color(0xFF34D399)
        )
    } else {
        PaletteSpec(
            background = Color(0xFFF4FBF8),
            card = Color(0xFFFFFFFF),
            elevated = Color(0xFFE6F6EF),
            border = Color(0xFFBEE3D4),
            textPrimary = Color(0xFF09221B),
            textSecondary = Color(0xFF3D6459),
            accentPrimary = Color(0xFF059669),
            accentSecondary = Color(0xFF0D9488),
            onAccentPrimary = Color.White,
            lagnaStroke = Color(0xFF0F766E)
        )
    }

    ThemePalette.NAVARATNA_SAPPHIRE -> if (isDark) {
        PaletteSpec(
            background = Color(0xFF080E1E),
            card = Color(0xFF0F182F),
            elevated = Color(0xFF162240),
            border = Color(0xFF233459),
            textPrimary = Color(0xFFF0F6FF),
            textSecondary = Color(0xFF93ACCF),
            accentPrimary = Color(0xFF3B82F6),
            accentSecondary = Color(0xFF22D3EE),
            onAccentPrimary = Color.White,
            lagnaStroke = Color(0xFF38BDF8)
        )
    } else {
        PaletteSpec(
            background = Color(0xFFF5F8FF),
            card = Color(0xFFFFFFFF),
            elevated = Color(0xFFE9F0FF),
            border = Color(0xFFC5D6F5),
            textPrimary = Color(0xFF0B1633),
            textSecondary = Color(0xFF425882),
            accentPrimary = Color(0xFF2563EB),
            accentSecondary = Color(0xFF0891B2),
            onAccentPrimary = Color.White,
            lagnaStroke = Color(0xFF0284C7)
        )
    }

    ThemePalette.MYSTIC_AMETHYST -> if (isDark) {
        PaletteSpec(
            background = Color(0xFF110B1A),
            card = Color(0xFF1A1128),
            elevated = Color(0xFF241838),
            border = Color(0xFF362452),
            textPrimary = Color(0xFFFAF5FF),
            textSecondary = Color(0xFFB5A0D0),
            accentPrimary = Color(0xFFA855F7),
            accentSecondary = Color(0xFFF472B6),
            onAccentPrimary = Color.White,
            lagnaStroke = Color(0xFFE879F9)
        )
    } else {
        PaletteSpec(
            background = Color(0xFFFAF7FF),
            card = Color(0xFFFFFFFF),
            elevated = Color(0xFFF1E9FE),
            border = Color(0xFFD8C6F7),
            textPrimary = Color(0xFF1F1033),
            textSecondary = Color(0xFF5D477A),
            accentPrimary = Color(0xFF7C3AED),
            accentSecondary = Color(0xFFDB2777),
            onAccentPrimary = Color.White,
            lagnaStroke = Color(0xFF9333EA)
        )
    }
}

@Immutable
data class GrahaPillPalette(
    val container: Color,
    val border: Color,
    val content: Color
)

fun grahaPillPalette(graha: Graha, isDark: Boolean): GrahaPillPalette {
    val base = Color(graha.badgeColorHex)
    return if (isDark) {
        GrahaPillPalette(
            container = base.copy(alpha = 0.22f),
            border = base.copy(alpha = 0.74f),
            content = blendWithWhite(base, 0.46f)
        )
    } else {
        GrahaPillPalette(
            container = base.copy(alpha = 0.13f),
            border = base.copy(alpha = 0.64f),
            content = blendWithBlack(base, 0.36f)
        )
    }
}

fun dignityPillPalette(colorHex: Long, isDark: Boolean): GrahaPillPalette {
    val base = Color(colorHex)
    return if (isDark) {
        GrahaPillPalette(
            container = base.copy(alpha = 0.20f),
            border = base.copy(alpha = 0.56f),
            content = blendWithWhite(base, 0.44f)
        )
    } else {
        GrahaPillPalette(
            container = base.copy(alpha = 0.12f),
            border = base.copy(alpha = 0.50f),
            content = blendWithBlack(base, 0.34f)
        )
    }
}

private fun blendWithWhite(c: Color, ratio: Float): Color = Color(
    red = c.red + (1f - c.red) * ratio,
    green = c.green + (1f - c.green) * ratio,
    blue = c.blue + (1f - c.blue) * ratio,
    alpha = 1f
)

private fun blendWithBlack(c: Color, ratio: Float): Color = Color(
    red = c.red * (1f - ratio),
    green = c.green * (1f - ratio),
    blue = c.blue * (1f - ratio),
    alpha = 1f
)
