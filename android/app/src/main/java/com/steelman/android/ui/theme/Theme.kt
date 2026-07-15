package com.steelman.android.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.steelman.android.data.ArgumentSide

val SteelmanBlue = Color(0xFF3973B8)
val SteelmanOrange = Color(0xFFD97338)
val SteelmanDanger = Color(0xFFBF4048)

private val LightColors = lightColorScheme(
    primary = SteelmanBlue,
    secondary = SteelmanOrange,
    error = SteelmanDanger,
    background = Color(0xFFFFFDFC),
    surface = Color(0xFFFFFDFC),
    surfaceVariant = Color(0xFFF1F3F6),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF91BFF5),
    secondary = Color(0xFFFFB68C),
    error = Color(0xFFFFB3B7),
    background = Color(0xFF111318),
    surface = Color(0xFF111318),
    surfaceVariant = Color(0xFF252930),
)

@Composable
fun SteelmanTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val colors = if (dark) DarkColors else LightColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colors.background.toArgb()
            window.navigationBarColor = colors.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !dark
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !dark
        }
    }
    MaterialTheme(colorScheme = colors, content = content)
}

fun sideColor(side: ArgumentSide): Color = if (side == ArgumentSide.A) SteelmanBlue else SteelmanOrange

fun categoryColor(category: String): Color {
    val palette = listOf(
        SteelmanBlue,
        SteelmanOrange,
        Color(0xFF4C8F66),
        Color(0xFF8C5CAD),
        Color(0xFFC78C33),
        Color(0xFF3D8C9E),
    )
    var hash = 5381L
    category.lowercase().encodeToByteArray().forEach { byte -> hash = hash * 33 + byte.toUByte().toLong() }
    return palette[(hash and Long.MAX_VALUE).rem(palette.size).toInt()]
}
