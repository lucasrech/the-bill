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

// Paleta "Porto Sereno". Valores e contraste: docs/design.md, seção 3.
// tertiary (madeira) é só identidade: nunca indica situação.
internal val LightColors = lightColorScheme(
    primary = Color(0xFF165E72),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC5E8F4),
    onPrimaryContainer = Color(0xFF022B37),
    inversePrimary = Color(0xFF93CFE2),
    secondary = Color(0xFF425A5F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD6E4E7),
    onSecondaryContainer = Color(0xFF1A292D),
    tertiary = Color(0xFF714C29),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF5DCC6),
    onTertiaryContainer = Color(0xFF37200A),
    background = Color(0xFFFAF7F1),
    onBackground = Color(0xFF1F1D17),
    surface = Color(0xFFFAF7F1),
    onSurface = Color(0xFF1F1D17),
    surfaceVariant = Color(0xFFEAE6DB),
    onSurfaceVariant = Color(0xFF4B473F),
    surfaceTint = Color(0xFF165E72),
    inverseSurface = Color(0xFF33302A),
    inverseOnSurface = Color(0xFFF3F0EA),
    error = Color(0xFFBA3537),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFED9D2),
    onErrorContainer = Color(0xFF530104),
    outline = Color(0xFF78746B),
    outlineVariant = Color(0xFFCBC7BC),
    surfaceBright = Color(0xFFFAF7F1),
    surfaceDim = Color(0xFFE0DED7),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFEFBF5),
    surfaceContainer = Color(0xFFF3F0EA),
    surfaceContainerHigh = Color(0xFFECEAE4),
    surfaceContainerHighest = Color(0xFFE6E4DD),
    scrim = Color(0xFF000000),
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFF96CEE1),
    onPrimary = Color(0xFF022E3A),
    primaryContainer = Color(0xFF1A4957),
    onPrimaryContainer = Color(0xFFCBEBF5),
    inversePrimary = Color(0xFF165E72),
    secondary = Color(0xFFB2C9CD),
    onSecondary = Color(0xFF1D2C2F),
    secondaryContainer = Color(0xFF354649),
    onSecondaryContainer = Color(0xFFDAE7E9),
    tertiary = Color(0xFFE1BC9C),
    onTertiary = Color(0xFF3A230C),
    tertiaryContainer = Color(0xFF573C24),
    onTertiaryContainer = Color(0xFFF6E0CC),
    background = Color(0xFF15120E),
    onBackground = Color(0xFFE5E3DC),
    surface = Color(0xFF15120E),
    onSurface = Color(0xFFE5E3DC),
    surfaceVariant = Color(0xFF3B372F),
    onSurfaceVariant = Color(0xFFC8C4B9),
    surfaceTint = Color(0xFF96CEE1),
    inverseSurface = Color(0xFFE5E3DC),
    inverseOnSurface = Color(0xFF33302A),
    error = Color(0xFFED7569),
    onError = Color(0xFF3F0002),
    errorContainer = Color(0xFF781111),
    onErrorContainer = Color(0xFFFEE0DA),
    outline = Color(0xFF969288),
    outlineVariant = Color(0xFF4B473F),
    surfaceBright = Color(0xFF3D3A35),
    surfaceDim = Color(0xFF15120E),
    surfaceContainerLowest = Color(0xFF0E0C08),
    surfaceContainerLow = Color(0xFF1C1A15),
    surfaceContainer = Color(0xFF22201B),
    surfaceContainerHigh = Color(0xFF2C2A25),
    surfaceContainerHighest = Color(0xFF373530),
    scrim = Color(0xFF000000),
)

internal val LightExtraColors = ExtraColors(
    success = Color(0xFF27713C),
    successContainer = Color(0xFFCCEDD2),
    onSuccessContainer = Color(0xFF013315),
    warning = Color(0xFF724303),
    warningContainer = Color(0xFFF8DEBE),
    onWarningContainer = Color(0xFF3A2300),
)

internal val DarkExtraColors = ExtraColors(
    success = Color(0xFF7FD2A9),
    successContainer = Color(0xFF0F4C27),
    onSuccessContainer = Color(0xFFD6F0DA),
    warning = Color(0xFFFFDA72),
    warningContainer = Color(0xFF593801),
    onWarningContainer = Color(0xFFF8E4CB),
)
