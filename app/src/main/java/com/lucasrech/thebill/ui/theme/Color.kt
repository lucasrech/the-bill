package com.lucasrech.thebill.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Cores de situação que o Material 3 não tem. */
@Immutable
data class ExtraColors(
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
)

// Valores e contraste: docs/design.md, seção 3.
internal val LightColors = lightColorScheme(
    primary = Color(0xFF0B6B50),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFBDEFD9),
    onPrimaryContainer = Color(0xFF002117),
    inversePrimary = Color(0xFF6FDBB4),
    secondary = Color(0xFF4C6358),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD3E8DD),
    onSecondaryContainer = Color(0xFF0E1F18),
    tertiary = Color(0xFF0B6B50),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD3E8DD),
    onTertiaryContainer = Color(0xFF0E1F18),
    background = Color(0xFFF7FAF8),
    onBackground = Color(0xFF171D1A),
    surface = Color(0xFFF7FAF8),
    onSurface = Color(0xFF171D1A),
    surfaceVariant = Color(0xFFE5ECE8),
    onSurfaceVariant = Color(0xFF404944),
    surfaceTint = Color(0xFF0B6B50),
    inverseSurface = Color(0xFF2C3230),
    inverseOnSurface = Color(0xFFECF2EE),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF6F7973),
    outlineVariant = Color(0xFFBFC9C3),
    surfaceBright = Color(0xFFF7FAF8),
    surfaceDim = Color(0xFFDFE6E2),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFECF2EE),
    surfaceContainerHigh = Color(0xFFE5ECE8),
    surfaceContainerHighest = Color(0xFFDFE6E2),
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFF6FDBB4),
    onPrimary = Color(0xFF003829),
    primaryContainer = Color(0xFF00513C),
    onPrimaryContainer = Color(0xFFBDEFD9),
    inversePrimary = Color(0xFF0B6B50),
    secondary = Color(0xFFB3CCBF),
    onSecondary = Color(0xFF1F352B),
    secondaryContainer = Color(0xFF354B42),
    onSecondaryContainer = Color(0xFFD3E8DD),
    tertiary = Color(0xFF6FDBB4),
    onTertiary = Color(0xFF003829),
    tertiaryContainer = Color(0xFF354B42),
    onTertiaryContainer = Color(0xFFD3E8DD),
    background = Color(0xFF101412),
    onBackground = Color(0xFFE0E4E1),
    surface = Color(0xFF101412),
    onSurface = Color(0xFFE0E4E1),
    surfaceVariant = Color(0xFF272D2A),
    onSurfaceVariant = Color(0xFFBFC9C3),
    surfaceTint = Color(0xFF6FDBB4),
    inverseSurface = Color(0xFFE0E4E1),
    inverseOnSurface = Color(0xFF2C3230),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF89938D),
    outlineVariant = Color(0xFF404944),
    surfaceBright = Color(0xFF323835),
    surfaceDim = Color(0xFF101412),
    surfaceContainerLowest = Color(0xFF0B0F0D),
    surfaceContainerLow = Color(0xFF181D1A),
    surfaceContainer = Color(0xFF1D2320),
    surfaceContainerHigh = Color(0xFF272D2A),
    surfaceContainerHighest = Color(0xFF323835),
)

internal val LightExtraColors = ExtraColors(
    success = Color(0xFF1B6E2A),
    successContainer = Color(0xFFC6EFC4),
    onSuccessContainer = Color(0xFF002106),
    warning = Color(0xFF805600),
    warningContainer = Color(0xFFFFDEA6),
    onWarningContainer = Color(0xFF281900),
)

internal val DarkExtraColors = ExtraColors(
    success = Color(0xFF86D98B),
    successContainer = Color(0xFF0F5220),
    onSuccessContainer = Color(0xFFC6EFC4),
    warning = Color(0xFFF5BD48),
    warningContainer = Color(0xFF5F4100),
    onWarningContainer = Color(0xFFFFDEA6),
)
