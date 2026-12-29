package com.lucasrech.thebill.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lucasrech.thebill.R

// Atkinson Hyperlegible Next (SIL OFL 1.1, licença em assets/licencas).
private val Atkinson = FontFamily(
    Font(R.font.atkinson_regular, FontWeight.Normal),
    Font(R.font.atkinson_medium, FontWeight.Medium),
    Font(R.font.atkinson_semibold, FontWeight.SemiBold),
    Font(R.font.atkinson_bold, FontWeight.Bold),
)

private val base = Typography().let {
    it.copy(
        displayLarge = it.displayLarge.copy(fontFamily = Atkinson),
        displayMedium = it.displayMedium.copy(fontFamily = Atkinson),
        displaySmall = it.displaySmall.copy(fontFamily = Atkinson),
        headlineLarge = it.headlineLarge.copy(fontFamily = Atkinson),
        headlineMedium = it.headlineMedium.copy(fontFamily = Atkinson),
        headlineSmall = it.headlineSmall.copy(fontFamily = Atkinson),
        titleLarge = it.titleLarge.copy(fontFamily = Atkinson),
        titleMedium = it.titleMedium.copy(fontFamily = Atkinson),
        titleSmall = it.titleSmall.copy(fontFamily = Atkinson),
        bodyLarge = it.bodyLarge.copy(fontFamily = Atkinson),
        bodyMedium = it.bodyMedium.copy(fontFamily = Atkinson),
        bodySmall = it.bodySmall.copy(fontFamily = Atkinson),
        labelLarge = it.labelLarge.copy(fontFamily = Atkinson),
        labelMedium = it.labelMedium.copy(fontFamily = Atkinson),
        labelSmall = it.labelSmall.copy(fontFamily = Atkinson),
    )
}

// "tnum" alinha os algarismos dos valores.
internal val AppTypography = base.copy(
    displaySmall = base.displaySmall.copy(
        fontSize = 36.sp, lineHeight = 44.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum",
    ),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = base.titleLarge.copy(
        fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold,
    ),
    titleMedium = base.titleMedium.copy(
        fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum",
    ),
    bodyLarge = base.bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp, fontFeatureSettings = "tnum"),
    bodyMedium = base.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp, fontFeatureSettings = "tnum"),
    // Nada abaixo de 14sp, exceto a barra inferior (labelMedium).
    bodySmall = base.bodySmall.copy(fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = base.labelMedium.copy(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold),
)
