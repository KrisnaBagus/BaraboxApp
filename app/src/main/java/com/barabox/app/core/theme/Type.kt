package com.barabox.app.core.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val BaraboxFontFamily = FontFamily.SansSerif

val BaraboxTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = BaraboxFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.25).sp,
        color = CharcoalBlack
    ),
    headlineMedium = TextStyle(
        fontFamily = BaraboxFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        color = CharcoalBlack
    ),
    headlineSmall = TextStyle(
        fontFamily = BaraboxFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        color = CharcoalBlack
    ),
    titleLarge = TextStyle(
        fontFamily = BaraboxFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        color = CharcoalBlack
    ),
    titleMedium = TextStyle(
        fontFamily = BaraboxFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        color = CharcoalBlack
    ),
    titleSmall = TextStyle(
        fontFamily = BaraboxFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = CharcoalBlack
    ),
    bodyLarge = TextStyle(
        fontFamily = BaraboxFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = CharcoalBlack
    ),
    bodyMedium = TextStyle(
        fontFamily = BaraboxFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = MutedText
    ),
    bodySmall = TextStyle(
        fontFamily = BaraboxFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = MutedText
    ),
    labelLarge = TextStyle(
        fontFamily = BaraboxFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = BaraboxFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = BaraboxFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)
