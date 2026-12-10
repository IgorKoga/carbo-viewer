package com.IgorKoga.carboviewer.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * Tokens extras do sistema visual (além do Material 3 padrão) para bordas de refração,
 * superfícies elevadas e divisórias ultrafinas.
 */
@Immutable
data class CarboExtendedColors(
    val panelSurface: Color,
    val recessedSurface: Color,
    val hairlineBorder: Color,
    val innerGlassHighlight: Color,
    val dockSurface: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val isDark: Boolean
)

val LocalCarboColors = staticCompositionLocalOf {
    CarboExtendedColors(
        panelSurface = ZincLightSurface,
        recessedSurface = ZincLightSurfaceLow,
        hairlineBorder = ZincLightHairline,
        innerGlassHighlight = GlassHighlightLight,
        dockSurface = ZincLightSurface.copy(alpha = 0.94f),
        warning = AmberLightWarning,
        warningContainer = AmberLightWarningContainer,
        onWarningContainer = AmberLightOnWarningContainer,
        isDark = false
    )
}

private val LightColorScheme = lightColorScheme(
    primary = EmeraldLightAccent,
    onPrimary = EmeraldLightOnAccent,
    primaryContainer = EmeraldLightTint,
    onPrimaryContainer = EmeraldLightOnTint,
    secondary = CharcoalLightSecondary,
    onSecondary = CharcoalLightOnSecondary,
    secondaryContainer = CharcoalLightSecondaryContainer,
    onSecondaryContainer = CharcoalLightOnSecondaryContainer,
    tertiary = EmeraldLightAccent,
    onTertiary = EmeraldLightOnAccent,
    tertiaryContainer = EmeraldLightTint,
    onTertiaryContainer = EmeraldLightOnTint,
    background = ZincLightCanvas,
    onBackground = ZincLightInk,
    surface = ZincLightCanvas,
    onSurface = ZincLightInk,
    surfaceVariant = ZincLightSurfaceContainer,
    onSurfaceVariant = ZincLightInkMuted,
    surfaceContainerLowest = ZincLightSurface,
    surfaceContainerLow = ZincLightSurfaceLow,
    surfaceContainer = ZincLightSurfaceContainer,
    surfaceContainerHigh = ZincLightSurfaceHigh,
    surfaceContainerHighest = ZincLightSurfaceHigh,
    outline = ZincLightOutline,
    outlineVariant = ZincLightHairline,
    error = CrimsonLightError,
    onError = CrimsonLightOnError,
    errorContainer = CrimsonLightErrorContainer,
    onErrorContainer = CrimsonLightOnErrorContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldDarkAccent,
    onPrimary = EmeraldDarkOnAccent,
    primaryContainer = EmeraldDarkTint,
    onPrimaryContainer = EmeraldDarkOnTint,
    secondary = CharcoalDarkSecondary,
    onSecondary = CharcoalDarkOnSecondary,
    secondaryContainer = CharcoalDarkSecondaryContainer,
    onSecondaryContainer = CharcoalDarkOnSecondaryContainer,
    tertiary = EmeraldDarkAccent,
    onTertiary = EmeraldDarkOnAccent,
    tertiaryContainer = EmeraldDarkTint,
    onTertiaryContainer = EmeraldDarkOnTint,
    background = ZincDarkCanvas,
    onBackground = ZincDarkInk,
    surface = ZincDarkCanvas,
    onSurface = ZincDarkInk,
    surfaceVariant = ZincDarkSurfaceContainer,
    onSurfaceVariant = ZincDarkInkMuted,
    surfaceContainerLowest = ZincDarkSurfaceLow,
    surfaceContainerLow = ZincDarkSurface,
    surfaceContainer = ZincDarkSurfaceContainer,
    surfaceContainerHigh = ZincDarkSurfaceHigh,
    surfaceContainerHighest = ZincDarkSurfaceHigh,
    outline = ZincDarkOutline,
    outlineVariant = ZincDarkHairline,
    error = CrimsonDarkError,
    onError = CrimsonDarkOnError,
    errorContainer = CrimsonDarkErrorContainer,
    onErrorContainer = CrimsonDarkOnErrorContainer
)

private val LightExtendedColors = CarboExtendedColors(
    panelSurface = ZincLightSurface,
    recessedSurface = ZincLightSurfaceLow,
    hairlineBorder = ZincLightHairline,
    innerGlassHighlight = GlassHighlightLight,
    dockSurface = ZincLightSurface.copy(alpha = 0.94f),
    warning = AmberLightWarning,
    warningContainer = AmberLightWarningContainer,
    onWarningContainer = AmberLightOnWarningContainer,
    isDark = false
)

private val DarkExtendedColors = CarboExtendedColors(
    panelSurface = ZincDarkSurface,
    recessedSurface = ZincDarkSurfaceContainer,
    hairlineBorder = ZincDarkHairline,
    innerGlassHighlight = GlassHighlightDark,
    dockSurface = ZincDarkSurface.copy(alpha = 0.94f),
    warning = AmberDarkWarning,
    warningContainer = AmberDarkWarningContainer,
    onWarningContainer = AmberDarkOnWarningContainer,
    isDark = true
)

/**
 * Tema principal do CarboViewer.
 *
 * Mantém `dynamicColor = false` para preservar a calibração cromática rigorosa
 * (Mineral Zinc + Esmeralda Botânico único) em qualquer versão do Android.
 */
@Composable
fun CarboViewerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalCarboColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CarboTypography,
            shapes = CarboShapes,
            content = content
        )
    }
}

object CarboTheme {
    val colors: CarboExtendedColors
        @Composable
        get() = LocalCarboColors.current
}
