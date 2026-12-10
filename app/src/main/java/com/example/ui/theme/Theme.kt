package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.util.ColorUtils

val CampusGridShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun CampusGridTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    brandPrimaryHex: String? = null,
    brandSecondaryHex: String? = null,
    content: @Composable () -> Unit,
) {
    val resolvedPrimary = ColorUtils.parseColorOrDefault(brandPrimaryHex, RoyalBlue)
    val resolvedSecondary = ColorUtils.parseColorOrDefault(brandSecondaryHex, TealAccent)

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = resolvedPrimary,
            onPrimary = ColorUtils.onBrandColor(resolvedPrimary),
            primaryContainer = resolvedPrimary.copy(alpha = 0.24f),
            onPrimaryContainer = Color.White,
            secondary = resolvedSecondary,
            onSecondary = ColorUtils.onBrandColor(resolvedSecondary),
            secondaryContainer = resolvedSecondary.copy(alpha = 0.22f),
            onSecondaryContainer = Color.White,
            background = SurfaceDark,
            onBackground = TextPrimaryDark,
            surface = CardDark,
            onSurface = TextPrimaryDark,
            surfaceVariant = SurfaceVariantDark,
            onSurfaceVariant = TextSecondaryDark,
            outline = OutlineDark,
            error = ErrorCrimson,
            onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = resolvedPrimary,
            onPrimary = ColorUtils.onBrandColor(resolvedPrimary),
            primaryContainer = resolvedPrimary.copy(alpha = 0.12f),
            onPrimaryContainer = resolvedPrimary,
            secondary = resolvedSecondary,
            onSecondary = ColorUtils.onBrandColor(resolvedSecondary),
            secondaryContainer = resolvedSecondary.copy(alpha = 0.14f),
            onSecondaryContainer = resolvedSecondary,
            background = SurfaceLight,
            onBackground = TextPrimaryLight,
            surface = CardLight,
            onSurface = TextPrimaryLight,
            surfaceVariant = SurfaceVariantLight,
            onSurfaceVariant = TextSecondaryLight,
            outline = OutlineLight,
            error = ErrorCrimson,
            onError = Color.White,
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = CampusGridShapes,
        content = content,
    )
}
