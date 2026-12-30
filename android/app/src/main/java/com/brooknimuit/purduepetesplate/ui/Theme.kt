package com.brooknimuit.purduepetesplate.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val PurdueGold = Color(0xFFCFB991)
val PurdueGoldStrong = Color(0xFFCEB888)
val PurdueBlack = Color(0xFF1E1E1E)

private val PurdueLightColors = lightColorScheme(
    primary = PurdueGoldStrong,
    onPrimary = PurdueBlack,
    secondary = PurdueBlack,
    onSecondary = Color.White,
    background = Color.White,
    onBackground = PurdueBlack,
    surface = Color.White,
    onSurface = PurdueBlack,
    surfaceVariant = Color(0xFFF3F1EB),
    onSurfaceVariant = PurdueBlack,
    outline = Color(0xFF8A8174)
)

@Composable
fun PurduePlateTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PurdueLightColors,
        typography = MaterialTheme.typography,
        shapes = Shapes(extraSmall = RoundedCornerShape(8), small = RoundedCornerShape(12),
            medium = RoundedCornerShape(16), large = RoundedCornerShape(20)),
        content = content
    )
}
