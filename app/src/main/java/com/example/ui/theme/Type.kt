package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.astro.AppLanguage

// Bundled static 400-weight TTF fonts declared at FontWeight.Normal so Compose + Android Skia
// properly apply FontSynthesis.Weight for Bold, ExtraBold, and Black text styles.
val MontserratFontFamily: FontFamily = FontFamily(Font(R.font.montserrat, FontWeight.Normal))
val PlusJakartaSansFontFamily: FontFamily = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
val NotoSansTamilFontFamily: FontFamily = FontFamily(Font(R.font.noto_sans_tamil, FontWeight.Normal))

fun buildJyotishTypography(language: AppLanguage): Typography {
    val headingFamily = if (language == AppLanguage.TA) NotoSansTamilFontFamily else MontserratFontFamily
    val bodyFamily = if (language == AppLanguage.TA) NotoSansTamilFontFamily else PlusJakartaSansFontFamily
    val headerTracking = if (language == AppLanguage.TA) 0.sp else 0.9.sp

    return Typography(
        headlineMedium = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSynthesis = FontSynthesis.Weight,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = if (language == AppLanguage.TA) 0.sp else (-0.2).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSynthesis = FontSynthesis.Weight,
            fontSize = 17.sp,
            lineHeight = 23.sp
        ),
        titleLarge = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSynthesis = FontSynthesis.Weight,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            letterSpacing = if (language == AppLanguage.TA) 0.sp else 0.2.sp
        ),
        titleMedium = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSynthesis = FontSynthesis.Weight,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            letterSpacing = headerTracking
        ),
        titleSmall = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSynthesis = FontSynthesis.Weight,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = if (language == AppLanguage.TA) 0.sp else 0.5.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 20.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = 18.sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.5.sp,
            lineHeight = 16.sp
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
            lineHeight = 17.sp,
            letterSpacing = if (language == AppLanguage.TA) 0.sp else 0.6.sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            letterSpacing = if (language == AppLanguage.TA) 0.sp else 0.5.sp
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            lineHeight = 13.sp,
            letterSpacing = if (language == AppLanguage.TA) 0.sp else 0.85.sp
        )
    )
}
