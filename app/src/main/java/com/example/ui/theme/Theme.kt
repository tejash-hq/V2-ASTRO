package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.example.astro.AppLanguage
import com.example.data.ThemePalette
import com.example.data.ThemePreference

@Immutable
data class JyotishColors(
    val isDark: Boolean,
    val background: Color,
    val card: Color,
    val elevated: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accentGold: Color,       // Active palette primary accent
    val accentIndigo: Color,     // Active palette secondary accent
    val onAccentPrimary: Color,  // High-contrast ink on accentPrimary fills
    val lagnaStroke: Color
)

private val DefaultDarkSpec = resolvePaletteSpec(ThemePalette.CELESTIAL_GOLD, isDark = true)

val LocalJyotishColors = staticCompositionLocalOf {
    JyotishColors(
        isDark = true,
        background = DefaultDarkSpec.background,
        card = DefaultDarkSpec.card,
        elevated = DefaultDarkSpec.elevated,
        border = DefaultDarkSpec.border,
        textPrimary = DefaultDarkSpec.textPrimary,
        textSecondary = DefaultDarkSpec.textSecondary,
        accentGold = DefaultDarkSpec.accentPrimary,
        accentIndigo = DefaultDarkSpec.accentSecondary,
        onAccentPrimary = DefaultDarkSpec.onAccentPrimary,
        lagnaStroke = DefaultDarkSpec.lagnaStroke
    )
}

@Composable
fun ThirukanidhaTheme(
    themePreference: ThemePreference,
    themePalette: ThemePalette,
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themePreference) {
        ThemePreference.SYSTEM -> systemDark
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
    }

    val target = remember(themePalette, isDark) { resolvePaletteSpec(themePalette, isDark) }
    val animSpec = tween<Color>(durationMillis = 220)

    val bg by animateColorAsState(target.background, animSpec, label = "bg")
    val card by animateColorAsState(target.card, animSpec, label = "card")
    val elevated by animateColorAsState(target.elevated, animSpec, label = "elevated")
    val border by animateColorAsState(target.border, animSpec, label = "border")
    val textPrimary by animateColorAsState(target.textPrimary, animSpec, label = "textP")
    val textSecondary by animateColorAsState(target.textSecondary, animSpec, label = "textS")
    val accentPrimary by animateColorAsState(target.accentPrimary, animSpec, label = "accentP")
    val accentSecondary by animateColorAsState(target.accentSecondary, animSpec, label = "accentS")
    val onAccentPrimary by animateColorAsState(target.onAccentPrimary, animSpec, label = "onAccentP")
    val lagnaStroke by animateColorAsState(target.lagnaStroke, animSpec, label = "lagna")

    val extended = JyotishColors(
        isDark = isDark,
        background = bg,
        card = card,
        elevated = elevated,
        border = border,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        accentGold = accentPrimary,
        accentIndigo = accentSecondary,
        onAccentPrimary = onAccentPrimary,
        lagnaStroke = lagnaStroke
    )

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = accentPrimary,
            onPrimary = onAccentPrimary,
            secondary = accentSecondary,
            onSecondary = bg,
            background = bg,
            onBackground = textPrimary,
            surface = card,
            onSurface = textPrimary,
            surfaceVariant = elevated,
            onSurfaceVariant = textSecondary,
            outline = border
        )
    } else {
        lightColorScheme(
            primary = accentPrimary,
            onPrimary = onAccentPrimary,
            secondary = accentSecondary,
            onSecondary = Color.White,
            background = bg,
            onBackground = textPrimary,
            surface = card,
            onSurface = textPrimary,
            surfaceVariant = elevated,
            onSurfaceVariant = textSecondary,
            outline = border
        )
    }

    val typography = remember(language) { buildJyotishTypography(language) }
    val currentDensity = LocalDensity.current
    val clampedDensity = remember(currentDensity) {
        Density(
            density = currentDensity.density,
            fontScale = currentDensity.fontScale.coerceIn(0.85f, 1.10f)
        )
    }

    CompositionLocalProvider(
        LocalJyotishColors provides extended,
        LocalDensity provides clampedDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
