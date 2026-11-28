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
import com.example.data.AppThemeMode

private val ColorOsDarkColorScheme = darkColorScheme(
    primary = ColorOsBlue,
    onPrimary = Color.White,
    primaryContainer = ColorOsBlueContainerDark,
    onPrimaryContainer = ColorOsOnBlueContainerDark,
    secondary = ColorOsBlueBright,
    onSecondary = Color.White,
    secondaryContainer = ColorOsControlDark,
    onSecondaryContainer = ColorOsTextPrimaryDark,
    tertiary = ColorOsGreen,
    onTertiary = Color.Black,
    background = ColorOsPitchBlack,
    onBackground = ColorOsTextPrimaryDark,
    surface = ColorOsPitchBlack,
    onSurface = ColorOsTextPrimaryDark,
    surfaceVariant = ColorOsCardElevatedDark,
    onSurfaceVariant = ColorOsTextSecondaryDark,
    surfaceContainerLowest = ColorOsCardDark,
    surfaceContainerLow = ColorOsCardDark,
    surfaceContainer = ColorOsCardElevatedDark,
    surfaceContainerHigh = ColorOsControlDark,
    outline = ColorOsTextMutedDark,
    outlineVariant = ColorOsDividerDark,
    error = ColorOsErrorDark,
    errorContainer = ColorOsErrorContainerDark,
    onErrorContainer = ColorOsErrorDark
)

private val ColorOsLightColorScheme = lightColorScheme(
    primary = ColorOsBlue,
    onPrimary = Color.White,
    primaryContainer = ColorOsBlueContainerLight,
    onPrimaryContainer = ColorOsOnBlueContainerLight,
    secondary = ColorOsBlueBright,
    onSecondary = Color.White,
    secondaryContainer = ColorOsControlLight,
    onSecondaryContainer = ColorOsTextPrimaryLight,
    tertiary = ColorOsGreen,
    onTertiary = Color.White,
    background = ColorOsBgLight,
    onBackground = ColorOsTextPrimaryLight,
    surface = ColorOsBgLight,
    onSurface = ColorOsTextPrimaryLight,
    surfaceVariant = ColorOsCardElevatedLight,
    onSurfaceVariant = ColorOsTextSecondaryLight,
    surfaceContainerLowest = ColorOsCardLight,
    surfaceContainerLow = ColorOsCardLight,
    surfaceContainer = ColorOsCardElevatedLight,
    surfaceContainerHigh = ColorOsControlLight,
    outline = ColorOsTextMutedLight,
    outlineVariant = ColorOsDividerLight,
    error = ColorOsErrorLight,
    errorContainer = ColorOsErrorContainerLight,
    onErrorContainer = ColorOsErrorLight
)

val PinBoxShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PinBoxTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) ColorOsDarkColorScheme else ColorOsLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = PinBoxTypography,
        shapes = PinBoxShapes,
        content = content
    )
}
