package com.example.ui

import com.example.astro.AppLanguage
import java.util.Locale

/**
 * Centralized bilingual English <-> Tamil string helpers with strategic English ALL CAPS
 * for structural headers, table columns, micro-labels, and status pills (keeping Tamil natural).
 */
object BilingualStrings {

    fun t(lang: AppLanguage, en: String, ta: String): String =
        if (lang == AppLanguage.TA) ta else en

    fun caps(lang: AppLanguage, en: String, ta: String): String =
        if (lang == AppLanguage.TA) ta else en.uppercase(Locale.US)

    fun capsIfEn(lang: AppLanguage, text: String): String =
        if (lang == AppLanguage.TA) text else text.uppercase(Locale.US)

    fun houseFromMoon(lang: AppLanguage, house: Int): String {
        return if (lang == AppLanguage.TA) {
            "ராசிக்கு $house-ல்"
        } else {
            val suffix = when (house) {
                1 -> "st"
                2 -> "nd"
                3 -> "rd"
                else -> "th"
            }
            "$house$suffix from Moon"
        }
    }

    fun dashaLevelName(lang: AppLanguage, level: Int): String = when (level) {
        1 -> t(lang, "Mahadasha", "மகா தசை")
        2 -> t(lang, "Bhukti", "புத்தி")
        3 -> t(lang, "Antaram", "அந்தரம்")
        4 -> t(lang, "Sookshma", "சூட்சுமம்")
        else -> t(lang, "Prana", "பிராணன்")
    }

    fun retroBadge(lang: AppLanguage): String = if (lang == AppLanguage.TA) "[வ]" else "[R]"
    fun retroShort(lang: AppLanguage): String = if (lang == AppLanguage.TA) "(வ)" else "(R)"
}
