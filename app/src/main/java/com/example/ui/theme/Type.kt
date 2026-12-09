package com.example.ui.theme

import android.os.Build
import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.astro.AppLanguage

@OptIn(ExperimentalTextApi::class)
private fun buildOpticalFontFamily(resId: Int): FontFamily {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        FontFamily(
            Font(resId, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
            Font(resId, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
            Font(resId, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
            Font(resId, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
            Font(resId, FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
            Font(resId, FontWeight.Black, variationSettings = FontVariation.Settings(FontVariation.weight(900)))
        )
    } else {
        FontFamily(Font(resId, FontWeight.Normal))
    }
}

val MontserratFontFamily: FontFamily = buildOpticalFontFamily(R.font.montserrat)
val PlusJakartaSansFontFamily: FontFamily = buildOpticalFontFamily(R.font.plus_jakarta_sans)
val NotoSansTamilFontFamily: FontFamily = buildOpticalFontFamily(R.font.noto_sans_tamil)

fun buildJyotishTypography(language: AppLanguage): Typography {
    val headingFamily = if (language == AppLanguage.TA) NotoSansTamilFontFamily else MontserratFontFamily
    val bodyFamily = if (language == AppLanguage.TA) NotoSansTamilFontFamily else PlusJakartaSansFontFamily
    val headerTracking = if (language == AppLanguage.TA) 0.sp else 0.9.sp

    return Typography(
        headlineMedium = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = if (language == AppLanguage.TA) 0.sp else (-0.2).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 17.sp,
            lineHeight = 23.sp
        ),
        titleLarge = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            letterSpacing = if (language == AppLanguage.TA) 0.sp else 0.2.sp
        ),
        titleMedium = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            letterSpacing = headerTracking
        ),
        titleSmall = TextStyle(
            fontFamily = headingFamily,
            fontWeight = FontWeight.Bold,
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
