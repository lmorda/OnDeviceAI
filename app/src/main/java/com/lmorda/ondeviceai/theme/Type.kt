package com.lmorda.ondeviceai.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val GoogleSans = FontFamily(
    Font(DeviceFontFamilyName("google-sans-text"), FontWeight.Normal),
    Font(DeviceFontFamilyName("google-sans-text-medium"), FontWeight.Medium),
    Font(DeviceFontFamilyName("google-sans-medium"), FontWeight.SemiBold),
    Font(DeviceFontFamilyName("google-sans-bold"), FontWeight.Bold),
)

private val Default = Typography()

val Typography = Typography(
    headlineSmall = Default.headlineSmall.copy(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
    ),
    titleMedium = Default.titleMedium.copy(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 24.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = GoogleSans,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.15.sp,
    ),
    bodyMedium = Default.bodyMedium.copy(fontFamily = GoogleSans),
    labelLarge = Default.labelLarge.copy(fontFamily = GoogleSans, fontWeight = FontWeight.Medium),
    labelMedium = Default.labelMedium.copy(fontFamily = GoogleSans, fontWeight = FontWeight.Medium),
)
