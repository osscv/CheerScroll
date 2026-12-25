package net.dkly.cheerscroll.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val base = Typography()

val Typography = Typography(
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Black, fontSize = 20.sp),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
    bodyMedium = base.bodyMedium.copy(letterSpacing = 0.1.sp),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    labelSmall = base.labelSmall.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
)
