package com.example.ui

import android.os.Build
import com.example.astro.AppLanguage
import com.example.data.LocalDateTimeParts
import com.example.data.LocationAndTimezoneService
import java.time.LocalDate
import java.time.Period
import java.util.Calendar

/**
 * Pure dynamic Age calculation relative to Today using java.time.Period.between on API 26+
 * with an identical exact Gregorian calendar fallback for API 24–25.
 */
object AgeFormatter {

    data class AgeParts(
        val isFuture: Boolean,
        val years: Int,
        val months: Int,
        val days: Int
    )

    fun computeAgeParts(
        dob: LocalDateTimeParts,
        todayOverride: Triple<Int, Int, Int>? = null
    ): AgeParts {
        val safeMonth = dob.month.coerceIn(1, 12)
        val safeDay = dob.day.coerceIn(1, LocationAndTimezoneService.maxDaysInMonth(dob.year, safeMonth))

        if (todayOverride == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val birthDate = LocalDate.of(dob.year, safeMonth, safeDay)
            val today = LocalDate.now()
            if (birthDate.isAfter(today)) {
                return AgeParts(isFuture = true, years = 0, months = 0, days = 0)
            }
            val p = Period.between(birthDate, today)
            return AgeParts(isFuture = false, years = p.years, months = p.months, days = p.days)
        }

        val (tYear, tMonth, tDay) = todayOverride ?: run {
            val cal = Calendar.getInstance()
            Triple(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        if (dob.year > tYear ||
            (dob.year == tYear && safeMonth > tMonth) ||
            (dob.year == tYear && safeMonth == tMonth && safeDay > tDay)
        ) {
            return AgeParts(isFuture = true, years = 0, months = 0, days = 0)
        }

        var years = tYear - dob.year
        var months = tMonth - safeMonth
        var days = tDay - safeDay

        if (days < 0) {
            months -= 1
            val prevMonth = if (tMonth == 1) 12 else tMonth - 1
            val prevYear = if (tMonth == 1) tYear - 1 else tYear
            days += LocationAndTimezoneService.maxDaysInMonth(prevYear, prevMonth)
        }
        if (months < 0) {
            years -= 1
            months += 12
        }

        return AgeParts(
            isFuture = false,
            years = years.coerceAtLeast(0),
            months = months.coerceAtLeast(0),
            days = days.coerceAtLeast(0)
        )
    }

    fun formatAgeBadge(
        dob: LocalDateTimeParts,
        lang: AppLanguage,
        todayOverride: Triple<Int, Int, Int>? = null
    ): String {
        val parts = computeAgeParts(dob, todayOverride)
        if (parts.isFuture) {
            return if (lang == AppLanguage.TA) "எதிர்காலத் தேதி" else "Future Date"
        }
        return if (lang == AppLanguage.TA) {
            when {
                parts.years > 0 && parts.months > 0 ->
                    "வயது: ${parts.years} வருடம், ${parts.months} மாதம்"
                parts.years > 0 ->
                    "வயது: ${parts.years} வருடம்"
                parts.months > 0 && parts.days > 0 ->
                    "வயது: ${parts.months} மாதம், ${parts.days} நாள்"
                parts.months > 0 ->
                    "வயது: ${parts.months} மாதம்"
                else ->
                    "வயது: ${parts.days} நாள்"
            }
        } else {
            val yUnit = if (parts.years == 1) "yr" else "yrs"
            val mUnit = if (parts.months == 1) "mo" else "mos"
            val dUnit = if (parts.days == 1) "day" else "days"
            when {
                parts.years > 0 && parts.months > 0 ->
                    "Age: ${parts.years} $yUnit, ${parts.months} $mUnit"
                parts.years > 0 ->
                    "Age: ${parts.years} $yUnit"
                parts.months > 0 && parts.days > 0 ->
                    "Age: ${parts.months} $mUnit, ${parts.days} $dUnit"
                parts.months > 0 ->
                    "Age: ${parts.months} $mUnit"
                else ->
                    "Age: ${parts.days} $dUnit"
            }
        }
    }
}
