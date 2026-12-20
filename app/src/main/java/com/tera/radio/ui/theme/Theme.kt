package com.tera.radio.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

enum class ThemeMode(val label: String) { DARK("Dark"), AMOLED("AMOLED"), LIGHT("Light") }

private val TeraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun TeraTheme(mode: ThemeMode = ThemeMode.DARK, content: @Composable () -> Unit) {
    val palette = when (mode) {
        ThemeMode.DARK -> DarkPalette
        ThemeMode.AMOLED -> AmoledPalette
        ThemeMode.LIGHT -> LightPalette
    }
    CompositionLocalProvider(LocalTeraPalette provides palette) {
        MaterialTheme(
            colorScheme = palette.toColorScheme(),
            typography = TeraType,
            shapes = TeraShapes,
            content = content,
        )
    }
}
