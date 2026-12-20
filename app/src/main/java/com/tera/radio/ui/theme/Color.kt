package com.tera.radio.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

data class TeraPalette(
    val ink: Color,
    val inkDim: Color,
    val inkMuted: Color,
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val border: Color,
    val accent: Color,
    val accentDim: Color,
    val onAccent: Color,
    val danger: Color,
    val favorite: Color,
) {
    fun toColorScheme() = if (bg.luminance() > 0.5f) {
        androidx.compose.material3.lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = accent,
            onSecondary = onAccent,
            background = bg,
            onBackground = ink,
            surface = surface,
            onSurface = ink,
            surfaceVariant = surface2,
            onSurfaceVariant = inkDim,
            outline = border,
            outlineVariant = border,
            error = danger,
        )
    } else {
        androidx.compose.material3.darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = accent,
            onSecondary = onAccent,
            background = bg,
            onBackground = ink,
            surface = surface,
            onSurface = ink,
            surfaceVariant = surface2,
            onSurfaceVariant = inkDim,
            outline = border,
            outlineVariant = border,
            error = danger,
        )
    }
}

val DarkPalette = TeraPalette(
    ink = Color(0xFFEAF2FF),
    inkDim = Color(0xFF9FB2CC),
    inkMuted = Color(0xFF8094AF),
    bg = Color(0xFF0B1220),
    surface = Color(0xFF121B2E),
    surface2 = Color(0xFF18233A),
    border = Color(0xFF24324D),
    accent = Color(0xFF3DD6B3),
    accentDim = Color(0xFF1E6F60),
    onAccent = Color(0xFF062A22),
    danger = Color(0xFFFF6B6B),
    favorite = Color(0xFFFFC857),
)

val AmoledPalette = DarkPalette.copy(
    bg = Color(0xFF000000),
    surface = Color(0xFF0A0D10),
    surface2 = Color(0xFF12161A),
    border = Color(0xFF1E2938),
)

val LightPalette = TeraPalette(
    ink = Color(0xFF18201D),
    inkDim = Color(0xFF4C5B55),
    inkMuted = Color(0xFF65756E),
    bg = Color(0xFFF6F8F7),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFEAF0EC),
    border = Color(0xFFD3DDD8),
    accent = Color(0xFF1E8A61),
    accentDim = Color(0xFF1E8A61),
    onAccent = Color.White,
    danger = Color(0xFFB83A3A),
    favorite = Color(0xFFB8860B),
).copy()

val LocalTeraPalette = staticCompositionLocalOf { DarkPalette }

val Ink: Color @Composable get() = LocalTeraPalette.current.ink
val InkDim: Color @Composable get() = LocalTeraPalette.current.inkDim
val InkMuted: Color @Composable get() = LocalTeraPalette.current.inkMuted

val Bg: Color @Composable get() = LocalTeraPalette.current.bg
val Surface: Color @Composable get() = LocalTeraPalette.current.surface
val Surface2: Color @Composable get() = LocalTeraPalette.current.surface2
val Border: Color @Composable get() = LocalTeraPalette.current.border

val Accent: Color @Composable get() = LocalTeraPalette.current.accent
val AccentDim: Color @Composable get() = LocalTeraPalette.current.accentDim
val OnAccent: Color @Composable get() = LocalTeraPalette.current.onAccent

val Danger: Color @Composable get() = LocalTeraPalette.current.danger
val Favorite: Color @Composable get() = LocalTeraPalette.current.favorite
