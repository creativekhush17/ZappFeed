package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.example.data.local.ThemeMode

private val LightColors = lightColorScheme(
    primary = InkBlack,
    onPrimary = PureWhite,
    primaryContainer = AcidVolt,
    onPrimaryContainer = InkBlack,
    secondary = HyperCobalt,
    onSecondary = PureWhite,
    secondaryContainer = AcidVoltSoftLight,
    onSecondaryContainer = InkBlack,
    tertiary = PopCoral,
    onTertiary = PureWhite,
    tertiaryContainer = PopCoralSoftLight,
    onTertiaryContainer = InkBlack,
    background = ZineCream,
    onBackground = InkBlack,
    surface = ZinePaper,
    onSurface = InkBlack,
    surfaceVariant = ZineWash,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = ZinePaper,
    surfaceContainerLow = ZinePaper,
    surfaceContainer = ZineWash,
    surfaceContainerHigh = ZineWashDeep,
    outline = ColorTokens.LightOutline,
    outlineVariant = ColorTokens.LightOutlineSoft
)

private val DarkColors = darkColorScheme(
    primary = AcidVolt,
    onPrimary = InkBlack,
    primaryContainer = HyperCobalt,
    onPrimaryContainer = PureWhite,
    secondary = MintSoda,
    onSecondary = InkBlack,
    secondaryContainer = AcidVoltSoftDark,
    onSecondaryContainer = AcidVolt,
    tertiary = PopCoral,
    onTertiary = PureWhite,
    tertiaryContainer = PopCoralSoftDark,
    onTertiaryContainer = PopCoralBright,
    background = OledBlack,
    onBackground = OledTextPrimary,
    surface = OledSurface,
    onSurface = OledTextPrimary,
    surfaceVariant = OledElevated,
    onSurfaceVariant = OledTextMuted,
    surfaceContainerLowest = OledBlack,
    surfaceContainerLow = OledSurface,
    surfaceContainer = OledElevated,
    surfaceContainerHigh = OledHigh,
    outline = OledBorder,
    outlineVariant = OledBorder
)

private object ColorTokens {
    val LightOutline = InkBlack.copy(alpha = 0.88f)
    val LightOutlineSoft = InkBlack.copy(alpha = 0.16f)
}

@Composable
fun FocusLiteTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colors = if (darkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colors,
        typography = FocusLiteTypography,
        content = content
    )
}
