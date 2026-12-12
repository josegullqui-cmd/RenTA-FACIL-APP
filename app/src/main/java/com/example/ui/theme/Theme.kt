package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val RentaFacilLightColorScheme = lightColorScheme(
    primary = OrganicLightTerracotta,
    onPrimary = OrganicLightOnTerracotta,
    primaryContainer = OrganicLightTerracottaContainer,
    onPrimaryContainer = OrganicLightTerracotta,
    secondary = OrganicLightOlive,
    onSecondary = Color.White,
    secondaryContainer = OrganicLightOliveContainer,
    onSecondaryContainer = OrganicLightOliveSoft,
    tertiary = OrganicLightWarning,
    onTertiary = Color.White,
    tertiaryContainer = OrganicLightWarningContainer,
    onTertiaryContainer = OrganicLightWarningSoft,
    background = OrganicLightBackground,
    onBackground = OrganicLightTextPrimary,
    surface = OrganicLightSurface,
    onSurface = OrganicLightTextPrimary,
    surfaceVariant = OrganicLightSurfaceElevated,
    onSurfaceVariant = OrganicLightTextSecondary,
    outline = OrganicLightBorder,
    outlineVariant = OrganicLightBorderSubtle,
    error = OrganicLightDanger,
    onError = Color.White,
    errorContainer = OrganicLightDangerContainer,
    onErrorContainer = OrganicLightDangerSoft
)

private val RentaFacilDarkColorScheme = darkColorScheme(
    primary = OrganicDarkTerracotta,
    onPrimary = OrganicDarkOnTerracotta,
    primaryContainer = OrganicDarkTerracottaContainer,
    onPrimaryContainer = OrganicDarkTerracottaSoft,
    secondary = OrganicDarkOlive,
    onSecondary = Color(0xFF1A2210),
    secondaryContainer = OrganicDarkOliveContainer,
    onSecondaryContainer = OrganicDarkOliveSoft,
    tertiary = OrganicDarkWarning,
    onTertiary = Color(0xFF281A06),
    tertiaryContainer = OrganicDarkWarningContainer,
    onTertiaryContainer = OrganicDarkWarningSoft,
    background = OrganicDarkBackground,
    onBackground = OrganicDarkTextPrimary,
    surface = OrganicDarkSurface,
    onSurface = OrganicDarkTextPrimary,
    surfaceVariant = OrganicDarkSurfaceElevated,
    onSurfaceVariant = OrganicDarkTextSecondary,
    outline = OrganicDarkBorder,
    outlineVariant = OrganicDarkBorderSubtle,
    error = OrganicDarkDanger,
    onError = Color(0xFF2B0E0E),
    errorContainer = OrganicDarkDangerContainer,
    onErrorContainer = OrganicDarkDangerSoft
)

val RentaFacilShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RentaFacilTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) RentaFacilDarkColorScheme else RentaFacilLightColorScheme
    val customColors = if (darkTheme) DarkRentaFacilColors else LightRentaFacilColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalRentaFacilColors provides customColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RentaFacilTypography,
            shapes = RentaFacilShapes,
            content = content
        )
    }
}
