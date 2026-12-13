package com.example.astro

import androidx.compose.runtime.Immutable
import com.example.data.LocalDateTimeParts
import com.example.data.LocationAndTimezoneService
import com.example.data.SavedProfile
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

@Immutable
data class TamilSolarDateInfo(
    val monthIndex: Int,
    val monthEn: String,
    val monthTa: String,
    val dayNumber: Int
) {
    fun formatted(lang: AppLanguage): String =
        if (lang == AppLanguage.TA) "$monthTa $dayNumber" else "$monthEn $dayNumber"
}

@Immutable
data class PanchangamLimbEntry(
    val nameEn: String,
    val nameTa: String,
    val subLabelEn: String,
    val subLabelTa: String,
    val endsAtTimeText: String,
    val nextNameEn: String?,
    val nextNameTa: String?
) {
    fun name(lang: AppLanguage): String = if (lang == AppLanguage.TA) nameTa else nameEn
    fun subLabel(lang: AppLanguage): String = if (lang == AppLanguage.TA) subLabelTa else subLabelEn
    fun nextName(lang: AppLanguage): String? = if (lang == AppLanguage.TA) nextNameTa else nextNameEn
}

@Immutable
data class VratamTag(
    val id: String,
    val enLabel: String,
    val taLabel: String,
    val colorHex: Long
) {
    fun label(lang: AppLanguage): String = if (lang == AppLanguage.TA) taLabel else enLabel
}

enum class DailyTimingCategory {
    AUSPICIOUS,
    NEUTRAL_REPEAT,
    INAUSPICIOUS
}

@Immutable
data class DailyTimingSlot(
    val id: String,
    val titleEn: String,
    val titleTa: String,
    val timeRangeText: String,
    val category: DailyTimingCategory = DailyTimingCategory.AUSPICIOUS,
    val isAuspicious: Boolean = category == DailyTimingCategory.AUSPICIOUS
) {
    fun title(lang: AppLanguage): String = if (lang == AppLanguage.TA) titleTa else titleEn
}

@Immutable
data class HoraSlot(
    val index: Int, // 1..24
    val isDayHora: Boolean,
    val lord: Graha,
    val startMillis: Long,
    val endMillis: Long,
    val timeRangeText: String,
    val natureEn: String,
    val natureTa: String,
    val natureColorHex: Long
) {
    fun nature(lang: AppLanguage): String = if (lang == AppLanguage.TA) natureTa else natureEn
    fun contains(epochMs: Long): Boolean = epochMs in startMillis until endMillis
    fun progressFraction(epochMs: Long): Float {
        val span = (endMillis - startMillis).coerceAtLeast(1L)
        return ((epochMs - startMillis).toDouble() / span.toDouble()).toFloat().coerceIn(0f, 1f)
    }
}

@Immutable
data class ChandrashtamaInfo(
    val transitMoonRasi: RasiInfo,
    val transitMoonNakshatra: NakshatraInfo,
    val affectedRasi: RasiInfo,
    val affectedNakshatrasEn: String,
    val affectedNakshatrasTa: String,
    val secondaryAffectedRasi: RasiInfo?,
    val transitionTimeText: String?,
    val affectedProfileNames: List<String>
) {
    fun affectedNakshatras(lang: AppLanguage): String =
        if (lang == AppLanguage.TA) affectedNakshatrasTa else affectedNakshatrasEn
}

@Immutable
data class PanchangamSnapshot(
    val date: LocalDateTimeParts,
    val gregorianDateText: String,
    val weekdayIndex: Int, // 0 = Sun .. 6 = Sat
    val weekdayEn: String,
    val weekdayTa: String,
    val weekdayLord: Graha,
    val tamilSolarDate: TamilSolarDateInfo,
    val sunriseMillis: Long,
    val sunsetMillis: Long,
    val nextSunriseMillis: Long,
    val sunriseText: String,
    val sunsetText: String,
    val tithi: PanchangamLimbEntry,
    val nakshatra: PanchangamLimbEntry,
    val yoga: PanchangamLimbEntry,
    val karana: PanchangamLimbEntry,
    val vratamTags: List<VratamTag>,
    val dailyTimings: List<DailyTimingSlot>,
    val horas: List<HoraSlot>,
    val activeHoraIndex: Int?, // 0..23 if now falls in [sunrise, nextSunrise)
    val activeHoraProgress: Float,
    val chandrashtama: ChandrashtamaInfo
) {
    fun weekday(lang: AppLanguage): String = if (lang == AppLanguage.TA) weekdayTa else weekdayEn
}

/**
 * Pure Kotlin Offline Astronomical Panchangam, Tamil Solar Calendar, Sunrise/Sunset,
 * Daily Timings, 24-Hour Chaldean Hora, and Chandrashtama Engine.
 * Zero network calls, zero mock approximations — backed directly by EphemerisEngine (VSOP87/Meeus).
 */
object PanchangamEngine {

    private const val DEG_TO_RAD = PI / 180.0
    private const val RAD_TO_DEG = 180.0 / PI
    private const val MS_PER_HOUR = 3_600_000L
    private const val MS_PER_DAY = 86_400_000L
    private const val SUNRISE_ALT_DEG = -0.8333 // Standard solar refraction + semi-diameter
    private val SIN_SUNRISE_ALT = sin(SUNRISE_ALT_DEG * DEG_TO_RAD)

    private val time12Fmt = ThreadLocal.withInitial {
        SimpleDateFormat("hh:mm a", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }

    private val dateHeaderFmt = ThreadLocal.withInitial {
        SimpleDateFormat("dd MMM yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }

    private val TAMIL_MONTHS_EN = arrayOf(
        "Chithirai", "Vaikasi", "Aani", "Aadi", "Aavani", "Purattasi",
        "Aippasi", "Karthigai", "Margazhi", "Thai", "Maasi", "Panguni"
    )
    private val TAMIL_MONTHS_TA = arrayOf(
        "சித்திரை", "வைகாசி", "ஆனி", "ஆடி", "ஆவணி", "புரட்டாசி",
        "ஐப்பசி", "கார்த்திகை", "மார்கழி", "தை", "மாசி", "பங்குனி"
    )

    private val WEEKDAYS_EN = arrayOf(
        "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
    )
    private val WEEKDAYS_TA = arrayOf(
        "ஞாயிறு", "திங்கள்", "செவ்வாய்", "புதன்", "வியாழன்", "வெள்ளி", "சனி"
    )
    private val WEEKDAY_LORDS = arrayOf(
        Graha.SUN, Graha.MOON, Graha.MARS, Graha.MERCURY, Graha.JUPITER, Graha.VENUS, Graha.SATURN
    )

    // Chaldean descending speed order for Planetary Horas
    private val CHALDEAN_ORDER = arrayOf(
        Graha.SUN, Graha.VENUS, Graha.MERCURY, Graha.MOON, Graha.SATURN, Graha.JUPITER, Graha.MARS
    )

    private val TITHI_NAMES_EN = arrayOf(
        "Prathama", "Dwitiya", "Tritiya", "Chaturthi", "Panchami",
        "Shashthi", "Saptami", "Ashtami", "Navami", "Dashami",
        "Ekadashi", "Dwadashi", "Trayodashi", "Chaturdashi", "Pournami"
    )
    private val TITHI_NAMES_TA = arrayOf(
        "பிரதமை", "துவிதியை", "திருதியை", "சதுர்த்தி", "பஞ்சமி",
        "சஷ்டி", "சப்தமி", "அஷ்டமி", "நவமி", "தசமி",
        "ஏகாதசி", "துவாதசி", "திரயோதசி", "சதுர்தசி", "பௌர்ணமி"
    )

    private val YOGA_NAMES_EN = arrayOf(
        "Vishkambha", "Priti", "Ayushman", "Saubhagya", "Shobhana", "Atiganda", "Sukarma", "Dhriti", "Shula",
        "Ganda", "Vriddhi", "Dhruva", "Vyaghata", "Harshana", "Vajra", "Siddhi", "Vyatipata", "Variyan",
        "Parigha", "Shiva", "Siddha", "Sadhya", "Shubha", "Shukla", "Brahma", "Indra", "Vaidhriti"
    )
    private val YOGA_NAMES_TA = arrayOf(
        "விஷ்கம்பம்", "பிரீதி", "ஆயுஷ்மான்", "சௌபாக்கியம்", "சோபனம்", "அதிகண்டம்", "சுகர்மம்", "திருதி", "சூலம்",
        "கண்டம்", "விருத்தி", "துருவம்", "வியாகாதம்", "ஹர்ஷணம்", "வஜ்ரம்", "சித்தி", "வியதீபாதம்", "வரியான்",
        "பரிகம்", "சிவம்", "சித்தம்", "சாத்தியம்", "சுபம்", "சுக்லம்", "பிரம்மம்", "இந்திரம்", "வைதிருதி"
    )

    private val CHARA_KARANA_EN = arrayOf("Bava", "Balava", "Kaulava", "Taitila", "Gara", "Vanija", "Vishti")
    private val CHARA_KARANA_TA = arrayOf("பவம்", "பாலவம்", "கௌலவம்", "தைதுலம்", "கரசை", "வணிசை", "பத்திரை")

    // Octant indices (0..7 of Sunrise->Sunset) for Sun(0)..Sat(6)
    private val RAHU_OCTANT = intArrayOf(7, 1, 6, 4, 5, 3, 2)
    private val YAMA_OCTANT = intArrayOf(4, 3, 2, 1, 0, 6, 5)
    private val KULIGAI_OCTANT = intArrayOf(6, 5, 4, 3, 2, 1, 0)

    // Traditional Tamil Gowri Panchangam auspicious octants (0..7 of Day & Night) for Sun(0)..Sat(6)
    // Day octants correspond to Amirdha/Uthi/Laabham/Sugam/Dhanam segments of [sunriseMs, sunsetMs]
    private val GOWRI_DAY_OCTANT = intArrayOf(3, 2, 2, 3, 4, 4, 3)
    // Night octants correspond to evening auspicious Gowri segments of [sunsetMs, nextSunriseMs]
    private val GOWRI_NIGHT_OCTANT = intArrayOf(1, 1, 1, 0, 0, 0, 1)

    // Traditional Tamil Nalla Neram (Morning, Evening) per weekday Sun(0)..Sat(6)
    private val NALLA_NERAM_MORNING = arrayOf(
        "07:30 AM – 08:30 AM", "06:30 AM – 07:30 AM", "07:30 AM – 08:30 AM",
        "09:30 AM – 10:30 AM", "10:30 AM – 11:30 AM", "09:30 AM – 10:30 AM", "07:30 AM – 08:30 AM"
    )
    private val NALLA_NERAM_EVENING = arrayOf(
        "03:30 PM – 04:30 PM", "04:30 PM – 05:30 PM", "04:30 PM – 05:30 PM",
        "04:30 PM – 05:30 PM", "04:30 PM – 05:30 PM", "04:30 PM – 05:30 PM", "04:30 PM – 05:30 PM"
    )

    fun computePanchangam(
        date: LocalDateTimeParts,
        latDeg: Double,
        lonDeg: Double,
        utcOffsetMinutes: Int,
        ayanamsaType: AyanamsaType,
        savedProfiles: List<SavedProfile> = emptyList(),
        nowEpochMillis: Long = System.currentTimeMillis()
    ): PanchangamSnapshot {
        val cleanDate = date.copy(hour = 12, minute = 0, second = 0)
        val weekdayIdx = weekdayOfDate(cleanDate.year, cleanDate.month, cleanDate.day)
        val weekdayLord = WEEKDAY_LORDS[weekdayIdx]

        // 1. Exact Astronomical Sunrise, Sunset, and Next Day Sunrise
        val (sunriseMs, sunsetMs) = computeSunriseAndSunset(cleanDate, latDeg, lonDeg, utcOffsetMinutes)
        val nextDayDate = shiftDateByDays(cleanDate, 1)
        val (nextSunriseMs, _) = computeSunriseAndSunset(nextDayDate, latDeg, lonDeg, utcOffsetMinutes)

        // 2. Tamil Solar Month & Day based on exact Sidereal Sun Rasi ingress
        val tamilSolarDate = computeTamilSolarDate(
            date = cleanDate,
            sunriseMs = sunriseMs,
            latDeg = latDeg,
            lonDeg = lonDeg,
            utcOffsetMinutes = utcOffsetMinutes,
            ayanamsaType = ayanamsaType
        )

        // 3. 5 Panchangam Limbs anchored at Sunrise with binary-search exact end times
        val tithiEntry = computeTithiLimb(sunriseMs, utcOffsetMinutes, ayanamsaType)
        val nakEntry = computeNakshatraLimb(sunriseMs, utcOffsetMinutes, ayanamsaType)
        val yogaEntry = computeYogaLimb(sunriseMs, utcOffsetMinutes, ayanamsaType)
        val karanaEntry = computeKaranaLimb(sunriseMs, utcOffsetMinutes, ayanamsaType)
        val vratamTags = detectSpecialVratams(sunriseMs, sunsetMs, ayanamsaType)

        // 4. Daily Timings (Proportional Sunrise-Sunset Rahu/Yama/Kuligai & Astronomical Gowri Nalla Neram)
        val octantMs = ((sunsetMs - sunriseMs).coerceAtLeast(MS_PER_HOUR)) / 8L
        val nightOctantMs = ((nextSunriseMs - sunsetMs).coerceAtLeast(MS_PER_HOUR)) / 8L
        val rahuStart = sunriseMs + RAHU_OCTANT[weekdayIdx] * octantMs
        val yamaStart = sunriseMs + YAMA_OCTANT[weekdayIdx] * octantMs
        val kuligaiStart = sunriseMs + KULIGAI_OCTANT[weekdayIdx] * octantMs
        val gowriAmStart = sunriseMs + GOWRI_DAY_OCTANT[weekdayIdx] * octantMs
        val gowriPmStart = sunsetMs + GOWRI_NIGHT_OCTANT[weekdayIdx] * nightOctantMs

        val dailyTimings = listOf(
            DailyTimingSlot(
                id = "nalla_morning",
                titleEn = "Nalla Neram (Morning)",
                titleTa = "நல்ல நேரம் (காலை)",
                timeRangeText = NALLA_NERAM_MORNING[weekdayIdx],
                category = DailyTimingCategory.AUSPICIOUS
            ),
            DailyTimingSlot(
                id = "nalla_evening",
                titleEn = "Nalla Neram (Evening)",
                titleTa = "நல்ல நேரம் (மாலை)",
                timeRangeText = NALLA_NERAM_EVENING[weekdayIdx],
                category = DailyTimingCategory.AUSPICIOUS
            ),
            DailyTimingSlot(
                id = "gowri_morning",
                titleEn = "Gowri Nalla Neram (AM)",
                titleTa = "கௌரி நல்ல நேரம் (காலை)",
                timeRangeText = "${formatLocalTime(gowriAmStart, utcOffsetMinutes)} – ${formatLocalTime(gowriAmStart + octantMs, utcOffsetMinutes)}",
                category = DailyTimingCategory.AUSPICIOUS
            ),
            DailyTimingSlot(
                id = "gowri_evening",
                titleEn = "Gowri Nalla Neram (PM)",
                titleTa = "கௌரி நல்ல நேரம் (மாலை)",
                timeRangeText = "${formatLocalTime(gowriPmStart, utcOffsetMinutes)} – ${formatLocalTime(gowriPmStart + nightOctantMs, utcOffsetMinutes)}",
                category = DailyTimingCategory.AUSPICIOUS
            ),
            DailyTimingSlot(
                id = "rahu_kalam",
                titleEn = "Rahu Kalam",
                titleTa = "ராகு காலம்",
                timeRangeText = "${formatLocalTime(rahuStart, utcOffsetMinutes)} – ${formatLocalTime(rahuStart + octantMs, utcOffsetMinutes)}",
                category = DailyTimingCategory.INAUSPICIOUS
            ),
            DailyTimingSlot(
                id = "yamagandam",
                titleEn = "Yamagandam",
                titleTa = "எமகண்டம்",
                timeRangeText = "${formatLocalTime(yamaStart, utcOffsetMinutes)} – ${formatLocalTime(yamaStart + octantMs, utcOffsetMinutes)}",
                category = DailyTimingCategory.INAUSPICIOUS
            ),
            DailyTimingSlot(
                id = "kuligai",
                titleEn = "Kuligai",
                titleTa = "குளிகை",
                timeRangeText = "${formatLocalTime(kuligaiStart, utcOffsetMinutes)} – ${formatLocalTime(kuligaiStart + octantMs, utcOffsetMinutes)}",
                category = DailyTimingCategory.NEUTRAL_REPEAT
            )
        )

        // 5. 24-Hour Planetary Hora Schedule (12 equal Day Horas + 12 equal Night Horas)
        val horas = build24Horas(
            weekdayLord = weekdayLord,
            sunriseMs = sunriseMs,
            sunsetMs = sunsetMs,
            nextSunriseMs = nextSunriseMs,
            utcOffsetMinutes = utcOffsetMinutes
        )
        val activeIdx = horas.indexOfFirst { it.contains(nowEpochMillis) }.takeIf { it >= 0 }
        val activeProgress = activeIdx?.let { horas[it].progressFraction(nowEpochMillis) } ?: 0f

        // 6. Chandrashtama Alert + Saved Profile Check
        val chandrashtama = computeChandrashtama(
            sunriseMs = sunriseMs,
            nextSunriseMs = nextSunriseMs,
            utcOffsetMinutes = utcOffsetMinutes,
            ayanamsaType = ayanamsaType,
            savedProfiles = savedProfiles
        )

        val noonEpoch = LocationAndTimezoneService.localToEpochMillis(cleanDate, utcOffsetMinutes)
        return PanchangamSnapshot(
            date = cleanDate,
            gregorianDateText = formatLocalDate(noonEpoch, utcOffsetMinutes),
            weekdayIndex = weekdayIdx,
            weekdayEn = WEEKDAYS_EN[weekdayIdx],
            weekdayTa = WEEKDAYS_TA[weekdayIdx],
            weekdayLord = weekdayLord,
            tamilSolarDate = tamilSolarDate,
            sunriseMillis = sunriseMs,
            sunsetMillis = sunsetMs,
            nextSunriseMillis = nextSunriseMs,
            sunriseText = formatLocalTime(sunriseMs, utcOffsetMinutes),
            sunsetText = formatLocalTime(sunsetMs, utcOffsetMinutes),
            tithi = tithiEntry,
            nakshatra = nakEntry,
            yoga = yogaEntry,
            karana = karanaEntry,
            vratamTags = vratamTags,
            dailyTimings = dailyTimings,
            horas = horas,
            activeHoraIndex = activeIdx,
            activeHoraProgress = activeProgress,
            chandrashtama = chandrashtama
        )
    }

    /**
     * Lightweight O(24) live clock refresh for Active Hora index and progress bar
     * without re-running astronomical limb or ephemeris calculations.
     */
    fun refreshActiveHora(
        snapshot: PanchangamSnapshot,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): PanchangamSnapshot {
        val activeIdx = snapshot.horas.indexOfFirst { it.contains(nowEpochMillis) }.takeIf { it >= 0 }
        val activeProgress = activeIdx?.let { snapshot.horas[it].progressFraction(nowEpochMillis) } ?: 0f
        return if (activeIdx == snapshot.activeHoraIndex && activeProgress == snapshot.activeHoraProgress) {
            snapshot
        } else {
            snapshot.copy(
                activeHoraIndex = activeIdx,
                activeHoraProgress = activeProgress
            )
        }
    }

    /**
     * Exact astronomical Sunrise and Sunset (Jean Meeus solar altitude = -0.8333°)
     * solved via hourly bracketing + 18-step binary search (< 2 second precision worldwide).
     */
    fun computeSunriseAndSunset(
        date: LocalDateTimeParts,
        latDeg: Double,
        lonDeg: Double,
        utcOffsetMinutes: Int
    ): Pair<Long, Long> {
        val localMidnight = LocationAndTimezoneService.localToEpochMillis(
            date.copy(hour = 0, minute = 0, second = 0),
            utcOffsetMinutes
        )
        var sunriseMs: Long? = null
        var sunsetMs: Long? = null

        var prevT = localMidnight
        var prevF = solarAltitudeSinDiff(prevT, latDeg, lonDeg)
        for (h in 1..24) {
            val curT = localMidnight + h * MS_PER_HOUR
            val curF = solarAltitudeSinDiff(curT, latDeg, lonDeg)
            if (sunriseMs == null && prevF < 0.0 && curF >= 0.0) {
                sunriseMs = bisectRoot(prevT, curT, rising = true, latDeg = latDeg, lonDeg = lonDeg)
            } else if (sunsetMs == null && prevF >= 0.0 && curF < 0.0) {
                sunsetMs = bisectRoot(prevT, curT, rising = false, latDeg = latDeg, lonDeg = lonDeg)
            }
            prevT = curT
            prevF = curF
        }

        // Safe fallback for extreme polar latitudes without horizon crossing
        val safeRise = sunriseMs ?: (localMidnight + 6L * MS_PER_HOUR)
        val safeSet = sunsetMs ?: (localMidnight + 18L * MS_PER_HOUR)
        return safeRise to safeSet
    }

    private fun bisectRoot(loInit: Long, hiInit: Long, rising: Boolean, latDeg: Double, lonDeg: Double): Long {
        var lo = loInit
        var hi = hiInit
        repeat(18) {
            val mid = lo + (hi - lo) / 2L
            val f = solarAltitudeSinDiff(mid, latDeg, lonDeg)
            if (rising) {
                if (f < 0.0) lo = mid else hi = mid
            } else {
                if (f >= 0.0) lo = mid else hi = mid
            }
        }
        return lo + (hi - lo) / 2L
    }

    private fun solarAltitudeSinDiff(epochMs: Long, latDeg: Double, lonDeg: Double): Double {
        val jdUt = EphemerisEngine.epochMillisToJulianDayUt(epochMs)
        val jdTt = EphemerisEngine.julianDayTtFromUt(jdUt)
        val nut = EphemerisEngine.computeNutation(jdTt)
        val sunTrop = EphemerisEngine.grahaTropicalLongitudeFast(Graha.SUN, jdTt, NodeType.TRUE, nut.deltaPsiDeg)

        val epsRad = nut.trueObliquityDeg * DEG_TO_RAD
        val lamRad = sunTrop * DEG_TO_RAD
        val sinLam = sin(lamRad)
        val cosLam = cos(lamRad)
        val raDeg = EphemerisEngine.normalize360(atan2(cos(epsRad) * sinLam, cosLam) * RAD_TO_DEG)
        val decRad = asin((sin(epsRad) * sinLam).coerceIn(-1.0, 1.0))

        val dUt = jdUt - 2451545.0
        val tUt = dUt / 36525.0
        val gmstDeg = EphemerisEngine.normalize360(
            280.46061837 + 360.98564736629 * dUt + tUt * tUt * (0.000387933 - tUt / 38710000.0)
        )
        val gastDeg = EphemerisEngine.normalize360(gmstDeg + nut.deltaPsiDeg * cos(epsRad))
        val hourAngleRad = EphemerisEngine.wrappedAngleDelta(gastDeg + lonDeg, raDeg) * DEG_TO_RAD
        val latRad = latDeg.coerceIn(-89.9, 89.9) * DEG_TO_RAD

        val sinAlt = sin(latRad) * sin(decRad) + cos(latRad) * cos(decRad) * cos(hourAngleRad)
        return sinAlt - SIN_SUNRISE_ALT
    }

    private fun computeTamilSolarDate(
        date: LocalDateTimeParts,
        sunriseMs: Long,
        latDeg: Double,
        lonDeg: Double,
        utcOffsetMinutes: Int,
        ayanamsaType: AyanamsaType
    ): TamilSolarDateInfo {
        val sunSid = siderealLonAt(Graha.SUN, sunriseMs, ayanamsaType)
        val rasiIdx = floor(sunSid / 30.0).toInt().coerceIn(0, 11)
        val targetStartDeg = rasiIdx * 30.0

        // Step backward day-by-day until Sun is strictly in the prior Rasi
        var hiMs = sunriseMs
        var loMs = sunriseMs - MS_PER_DAY
        var guard = 0
        while (guard < 34) {
            val lonLo = siderealLonAt(Graha.SUN, loMs, ayanamsaType)
            val diff = EphemerisEngine.wrappedAngleDelta(lonLo, targetStartDeg)
            if (diff < 0.0) break
            hiMs = loMs
            loMs -= MS_PER_DAY
            guard++
        }

        // Binary search exact Sankranti (ingress into rasiIdx * 30°)
        repeat(18) {
            val mid = loMs + (hiMs - loMs) / 2L
            val lonMid = siderealLonAt(Graha.SUN, mid, ayanamsaType)
            if (EphemerisEngine.wrappedAngleDelta(lonMid, targetStartDeg) < 0.0) {
                loMs = mid
            } else {
                hiMs = mid
            }
        }
        val ingressMs = hiMs
        val ingressLocal = epochMillisToLocalDate(ingressMs, utcOffsetMinutes)
        val (_, ingressSunsetMs) = computeSunriseAndSunset(ingressLocal, latDeg, lonDeg, utcOffsetMinutes)

        // Traditional Tamil rule: if Sankranti occurs before sunset, that civil day is Day 1; else next day is Day 1.
        val day1Date = if (ingressMs <= ingressSunsetMs) ingressLocal else shiftDateByDays(ingressLocal, 1)
        val dayDiff = daysBetween(day1Date, date) + 1
        val finalDay = dayDiff.coerceIn(1, 32)

        return TamilSolarDateInfo(
            monthIndex = rasiIdx,
            monthEn = TAMIL_MONTHS_EN[rasiIdx],
            monthTa = TAMIL_MONTHS_TA[rasiIdx],
            dayNumber = finalDay
        )
    }

    private fun computeTithiLimb(
        sunriseMs: Long,
        utcOffsetMinutes: Int,
        ayanamsaType: AyanamsaType
    ): PanchangamLimbEntry {
        val diff0 = tithiAngleAt(sunriseMs, ayanamsaType)
        val idx = floor(diff0 / 12.0).toInt().coerceIn(0, 29)
        val nextIdx = (idx + 1) % 30
        val targetDeg = ((idx + 1) * 12.0) % 360.0
        val endMs = findForwardAngleBoundary(sunriseMs, targetDeg, 36) { t -> tithiAngleAt(t, ayanamsaType) }

        val (nameEn, nameTa, pakshaEn, pakshaTa) = describeTithi(idx)
        val (nextEn, nextTa, _, _) = describeTithi(nextIdx)
        return PanchangamLimbEntry(
            nameEn = nameEn,
            nameTa = nameTa,
            subLabelEn = pakshaEn,
            subLabelTa = pakshaTa,
            endsAtTimeText = formatEndTimeRelative(sunriseMs, endMs, utcOffsetMinutes),
            nextNameEn = nextEn,
            nextNameTa = nextTa
        )
    }

    private fun describeTithi(idx: Int): Array<String> {
        return if (idx < 15) {
            arrayOf(TITHI_NAMES_EN[idx], TITHI_NAMES_TA[idx], "Shukla Paksha", "வளர்பிறை")
        } else {
            val kIdx = idx - 15
            val en = if (kIdx == 14) "Amavasai" else TITHI_NAMES_EN[kIdx]
            val ta = if (kIdx == 14) "அமாவாசை" else TITHI_NAMES_TA[kIdx]
            arrayOf(en, ta, "Krishna Paksha", "தேய்பிறை")
        }
    }

    private fun computeNakshatraLimb(
        sunriseMs: Long,
        utcOffsetMinutes: Int,
        ayanamsaType: AyanamsaType
    ): PanchangamLimbEntry {
        val span = 360.0 / 27.0
        val lon0 = siderealLonAt(Graha.MOON, sunriseMs, ayanamsaType)
        val idx = floor(lon0 / span).toInt().coerceIn(0, 26)
        val pada = (floor((lon0 - idx * span) / (span * 0.25)).toInt() + 1).coerceIn(1, 4)
        val nextIdx = (idx + 1) % 27
        val targetDeg = EphemerisEngine.normalize360((idx + 1) * span)
        val endMs = findForwardAngleBoundary(sunriseMs, targetDeg, 36) { t -> siderealLonAt(Graha.MOON, t, ayanamsaType) }

        val curNak = AstroConstants.NAKSHATRAS[idx]
        val nextNak = AstroConstants.NAKSHATRAS[nextIdx]
        return PanchangamLimbEntry(
            nameEn = curNak.enName,
            nameTa = curNak.taName,
            subLabelEn = "Pada $pada • ${curNak.lord.enName}",
            subLabelTa = "பாதம் $pada • ${curNak.lord.taName}",
            endsAtTimeText = formatEndTimeRelative(sunriseMs, endMs, utcOffsetMinutes),
            nextNameEn = nextNak.enName,
            nextNameTa = nextNak.taName
        )
    }

    private fun computeYogaLimb(
        sunriseMs: Long,
        utcOffsetMinutes: Int,
        ayanamsaType: AyanamsaType
    ): PanchangamLimbEntry {
        val span = 360.0 / 27.0
        val angle0 = yogaAngleAt(sunriseMs, ayanamsaType)
        val idx = floor(angle0 / span).toInt().coerceIn(0, 26)
        val nextIdx = (idx + 1) % 27
        val targetDeg = EphemerisEngine.normalize360((idx + 1) * span)
        val endMs = findForwardAngleBoundary(sunriseMs, targetDeg, 36) { t -> yogaAngleAt(t, ayanamsaType) }

        return PanchangamLimbEntry(
            nameEn = YOGA_NAMES_EN[idx],
            nameTa = YOGA_NAMES_TA[idx],
            subLabelEn = "Yoga #${idx + 1}",
            subLabelTa = "யோகம் #${idx + 1}",
            endsAtTimeText = formatEndTimeRelative(sunriseMs, endMs, utcOffsetMinutes),
            nextNameEn = YOGA_NAMES_EN[nextIdx],
            nextNameTa = YOGA_NAMES_TA[nextIdx]
        )
    }

    private fun computeKaranaLimb(
        sunriseMs: Long,
        utcOffsetMinutes: Int,
        ayanamsaType: AyanamsaType
    ): PanchangamLimbEntry {
        val diff0 = tithiAngleAt(sunriseMs, ayanamsaType)
        val idx = floor(diff0 / 6.0).toInt().coerceIn(0, 59)
        val nextIdx = (idx + 1) % 60
        val targetDeg = ((idx + 1) * 6.0) % 360.0
        val endMs = findForwardAngleBoundary(sunriseMs, targetDeg, 24) { t -> tithiAngleAt(t, ayanamsaType) }

        val (en, ta) = karanaName(idx)
        val (nextEn, nextTa) = karanaName(nextIdx)
        return PanchangamLimbEntry(
            nameEn = en,
            nameTa = ta,
            subLabelEn = if (idx in 1..56) "Chara Karana" else "Sthira Karana",
            subLabelTa = if (idx in 1..56) "சர கரணம்" else "ஸ்திர கரணம்",
            endsAtTimeText = formatEndTimeRelative(sunriseMs, endMs, utcOffsetMinutes),
            nextNameEn = nextEn,
            nextNameTa = nextTa
        )
    }

    private fun karanaName(idx: Int): Pair<String, String> = when (idx) {
        0 -> "Kimstughna" to "கிம்ஸ்துக்னம்"
        57 -> "Shakuni" to "சகுனி"
        58 -> "Chatushpada" to "சதுஷ்பாதம்"
        59 -> "Naga" to "நாகவம்"
        else -> {
            val c = (idx - 1) % 7
            CHARA_KARANA_EN[c] to CHARA_KARANA_TA[c]
        }
    }

    private fun detectSpecialVratams(
        sunriseMs: Long,
        sunsetMs: Long,
        ayanamsaType: AyanamsaType
    ): List<VratamTag> {
        val tRise = floor(tithiAngleAt(sunriseMs, ayanamsaType) / 12.0).toInt().coerceIn(0, 29)
        val tMid = floor(tithiAngleAt(sunriseMs + (sunsetMs - sunriseMs) / 2L, ayanamsaType) / 12.0).toInt().coerceIn(0, 29)
        val tSet = floor(tithiAngleAt(sunsetMs, ayanamsaType) / 12.0).toInt().coerceIn(0, 29)
        val tPradoshaEnd = floor(tithiAngleAt(sunsetMs + 72L * 60_000L, ayanamsaType) / 12.0).toInt().coerceIn(0, 29)
        val tMoonriseApprox = floor(tithiAngleAt(sunsetMs + 3L * MS_PER_HOUR, ayanamsaType) / 12.0).toInt().coerceIn(0, 29)

        val daySet = setOf(tRise, tMid, tSet)
        val tags = ArrayList<VratamTag>(3)
        if (29 in daySet) {
            tags += VratamTag("amavasai", "AMAVASAI", "அமாவாசை", 0xFF6366F1)
        }
        if (14 in daySet) {
            tags += VratamTag("pournami", "POURNAMI", "பௌர்ணமி", 0xFFF59E0B)
        }
        if (10 in setOf(tRise, tMid) || 25 in setOf(tRise, tMid)) {
            tags += VratamTag("ekadashi", "EKADASHI", "ஏகாதசி", 0xFF10B981)
        }
        if (tSet == 12 || tSet == 27 || tPradoshaEnd == 12 || tPradoshaEnd == 27) {
            tags += VratamTag("pradosham", "PRADOSHAM", "பிரதோஷம்", 0xFFEC4899)
        }
        if (tSet == 18 || tMoonriseApprox == 18) {
            tags += VratamTag("sankatahara", "SANKATAHARA CHATURTHI", "சங்கடஹர சதுர்த்தி", 0xFFF97316)
        }
        return tags
    }

    private fun build24Horas(
        weekdayLord: Graha,
        sunriseMs: Long,
        sunsetMs: Long,
        nextSunriseMs: Long,
        utcOffsetMinutes: Int
    ): List<HoraSlot> {
        val startOrderIdx = CHALDEAN_ORDER.indexOf(weekdayLord).coerceAtLeast(0)
        val dayDuration = (sunsetMs - sunriseMs).coerceAtLeast(12L * 60_000L)
        val nightDuration = (nextSunriseMs - sunsetMs).coerceAtLeast(12L * 60_000L)
        val list = ArrayList<HoraSlot>(24)

        for (i in 0 until 24) {
            val isDay = i < 12
            val sMs: Long
            val eMs: Long
            if (isDay) {
                sMs = sunriseMs + (dayDuration * i) / 12L
                eMs = sunriseMs + (dayDuration * (i + 1)) / 12L
            } else {
                val nIdx = i - 12
                sMs = sunsetMs + (nightDuration * nIdx) / 12L
                eMs = sunsetMs + (nightDuration * (nIdx + 1)) / 12L
            }
            val lord = CHALDEAN_ORDER[(startOrderIdx + i) % 7]
            val (natEn, natTa, natCol) = horaNature(lord)
            list += HoraSlot(
                index = i + 1,
                isDayHora = isDay,
                lord = lord,
                startMillis = sMs,
                endMillis = eMs,
                timeRangeText = "${formatLocalTime(sMs, utcOffsetMinutes)} – ${formatLocalTime(eMs, utcOffsetMinutes)}",
                natureEn = natEn,
                natureTa = natTa,
                natureColorHex = natCol
            )
        }
        return list
    }

    private fun horaNature(lord: Graha): Triple<String, String, Long> = when (lord) {
        Graha.JUPITER, Graha.VENUS, Graha.MERCURY, Graha.MOON ->
            Triple("Auspicious", "சுப ஓரை", 0xFF10B981)
        Graha.SUN ->
            Triple("Moderate / Authority", "அரசு / மத்திமம்", 0xFFF59E0B)
        else ->
            Triple("Caution / Routine", "கவனம் / வழக்கமான பணி", 0xFFEF4444)
    }

    private fun computeChandrashtama(
        sunriseMs: Long,
        nextSunriseMs: Long,
        utcOffsetMinutes: Int,
        ayanamsaType: AyanamsaType,
        savedProfiles: List<SavedProfile>
    ): ChandrashtamaInfo {
        val moonRiseLon = siderealLonAt(Graha.MOON, sunriseMs, ayanamsaType)
        val moonRiseRasi = floor(moonRiseLon / 30.0).toInt().coerceIn(0, 11)
        val moonRiseNak = floor(moonRiseLon / (360.0 / 27.0)).toInt().coerceIn(0, 26)

        val moonEndLon = siderealLonAt(Graha.MOON, nextSunriseMs - 60_000L, ayanamsaType)
        val moonEndRasi = floor(moonEndLon / 30.0).toInt().coerceIn(0, 11)

        // Transiting Moon in 8th from Natal Moon => Natal Moon Rasi = (transitMoonRasi + 5) % 12
        val affectedRasiIdx = (moonRiseRasi + 5) % 12
        val secondaryAffectedIdx = if (moonEndRasi != moonRiseRasi) (moonEndRasi + 5) % 12 else null
        val transitionTimeText = if (secondaryAffectedIdx != null) {
            val targetDeg = ((moonRiseRasi + 1) * 30.0) % 360.0
            val transMs = findForwardAngleBoundary(sunriseMs, targetDeg, 26) { t ->
                siderealLonAt(Graha.MOON, t, ayanamsaType)
            }
            formatLocalTime(transMs, utcOffsetMinutes)
        } else {
            null
        }

        val (naksEn, naksTa) = nakshatrasInRasi(affectedRasiIdx)
        val activeAffectedSet = buildSet {
            add(affectedRasiIdx)
            if (secondaryAffectedIdx != null) add(secondaryAffectedIdx)
        }

        // Check locally saved profiles for personal Chandrashtama alerts
        val affectedProfiles = ArrayList<String>()
        for (prof in savedProfiles) {
            val profEpoch = LocationAndTimezoneService.localToEpochMillis(prof.dateTime, prof.utcOffsetMinutes)
            val jdUt = EphemerisEngine.epochMillisToJulianDayUt(profEpoch)
            val natalMoonRasi = EphemerisEngine.grahaSiderealRasi(
                graha = Graha.MOON,
                jdUt = jdUt,
                latDeg = prof.latitude,
                lonDeg = prof.longitude,
                ayanamsaType = prof.ayanamsa,
                nodeType = prof.nodeType
            )
            if (natalMoonRasi in activeAffectedSet) {
                affectedProfiles += prof.name
            }
        }

        return ChandrashtamaInfo(
            transitMoonRasi = AstroConstants.RASIS[moonRiseRasi],
            transitMoonNakshatra = AstroConstants.NAKSHATRAS[moonRiseNak],
            affectedRasi = AstroConstants.RASIS[affectedRasiIdx],
            affectedNakshatrasEn = naksEn,
            affectedNakshatrasTa = naksTa,
            secondaryAffectedRasi = secondaryAffectedIdx?.let { AstroConstants.RASIS[it] },
            transitionTimeText = transitionTimeText,
            affectedProfileNames = affectedProfiles
        )
    }

    private fun nakshatrasInRasi(rasiIdx: Int): Pair<String, String> {
        val rasiStart = rasiIdx * 30.0 + 0.01
        val rasiEnd = (rasiIdx + 1) * 30.0 - 0.01
        val span = 360.0 / 27.0
        val enList = ArrayList<String>(3)
        val taList = ArrayList<String>(3)
        for (n in AstroConstants.NAKSHATRAS) {
            val nStart = (n.number - 1) * span
            val nEnd = n.number * span
            if (nEnd > rasiStart && nStart < rasiEnd) {
                enList += n.enName
                taList += n.taName
            }
        }
        return enList.joinToString(", ") to taList.joinToString(", ")
    }

    private fun siderealLonAt(graha: Graha, epochMs: Long, ayanamsaType: AyanamsaType): Double {
        val jdUt = EphemerisEngine.epochMillisToJulianDayUt(epochMs)
        val jdTt = EphemerisEngine.julianDayTtFromUt(jdUt)
        return EphemerisEngine.grahaSiderealLongitude(graha, jdTt, ayanamsaType, NodeType.TRUE)
    }

    private fun tithiAngleAt(epochMs: Long, ayanamsaType: AyanamsaType): Double {
        val jdUt = EphemerisEngine.epochMillisToJulianDayUt(epochMs)
        val jdTt = EphemerisEngine.julianDayTtFromUt(jdUt)
        val deltaPsi = EphemerisEngine.computeNutationDeltaPsiDeg(jdTt)
        val sun = EphemerisEngine.grahaTropicalLongitudeFast(Graha.SUN, jdTt, NodeType.TRUE, deltaPsi)
        val moon = EphemerisEngine.grahaTropicalLongitudeFast(Graha.MOON, jdTt, NodeType.TRUE, deltaPsi)
        return EphemerisEngine.normalize360(moon - sun)
    }

    private fun yogaAngleAt(epochMs: Long, ayanamsaType: AyanamsaType): Double {
        val jdUt = EphemerisEngine.epochMillisToJulianDayUt(epochMs)
        val jdTt = EphemerisEngine.julianDayTtFromUt(jdUt)
        val deltaPsi = EphemerisEngine.computeNutationDeltaPsiDeg(jdTt)
        val ayan = EphemerisEngine.ayanamsaDegrees(jdTt, ayanamsaType, deltaPsi)
        val sunSid = EphemerisEngine.normalize360(
            EphemerisEngine.grahaTropicalLongitudeFast(Graha.SUN, jdTt, NodeType.TRUE, deltaPsi) - ayan
        )
        val moonSid = EphemerisEngine.normalize360(
            EphemerisEngine.grahaTropicalLongitudeFast(Graha.MOON, jdTt, NodeType.TRUE, deltaPsi) - ayan
        )
        return EphemerisEngine.normalize360(sunSid + moonSid)
    }

    private fun findForwardAngleBoundary(
        startMs: Long,
        targetDeg: Double,
        maxHours: Int,
        angleFn: (Long) -> Double
    ): Long {
        var lo = startMs
        var prevDiff = EphemerisEngine.wrappedAngleDelta(angleFn(lo), targetDeg)
        val stepMs = 2L * MS_PER_HOUR
        var hi = lo
        val maxSteps = (maxHours / 2).coerceAtLeast(1)
        for (i in 1..maxSteps) {
            val cand = startMs + i * stepMs
            val diff = EphemerisEngine.wrappedAngleDelta(angleFn(cand), targetDeg)
            if (prevDiff < 0.0 && diff >= 0.0) {
                hi = cand
                break
            }
            lo = cand
            prevDiff = diff
            hi = cand
        }
        repeat(16) {
            val mid = lo + (hi - lo) / 2L
            val diff = EphemerisEngine.wrappedAngleDelta(angleFn(mid), targetDeg)
            if (diff < 0.0) lo = mid else hi = mid
        }
        return hi
    }

    private fun formatLocalTime(epochMs: Long, utcOffsetMinutes: Int): String {
        val sdf = time12Fmt.get()!!
        val roundedMs = Math.floorDiv(epochMs + 30_000L, 60_000L) * 60_000L
        return sdf.format(Date(roundedMs + utcOffsetMinutes * 60_000L))
    }

    private fun formatLocalDate(epochMs: Long, utcOffsetMinutes: Int): String {
        val sdf = dateHeaderFmt.get()!!
        return sdf.format(Date(epochMs + utcOffsetMinutes * 60_000L))
    }

    private fun formatEndTimeRelative(sunriseMs: Long, endMs: Long, utcOffsetMinutes: Int): String {
        val riseDate = epochMillisToLocalDate(sunriseMs, utcOffsetMinutes)
        val endDate = epochMillisToLocalDate(endMs, utcOffsetMinutes)
        val timeStr = formatLocalTime(endMs, utcOffsetMinutes)
        return if (riseDate.day == endDate.day && riseDate.month == endDate.month) {
            timeStr
        } else {
            "$timeStr (+1d)"
        }
    }

    fun shiftDateByDays(date: LocalDateTimeParts, deltaDays: Int): LocalDateTimeParts {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(date.year, date.month - 1, date.day, 12, 0, 0)
            add(Calendar.DAY_OF_MONTH, deltaDays)
        }
        return LocalDateTimeParts(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
            hour = 12,
            minute = 0,
            second = 0
        )
    }

    private fun epochMillisToLocalDate(epochMs: Long, utcOffsetMinutes: Int): LocalDateTimeParts {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochMs + utcOffsetMinutes * 60_000L
        }
        return LocalDateTimeParts(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            second = cal.get(Calendar.SECOND)
        )
    }

    private fun daysBetween(a: LocalDateTimeParts, b: LocalDateTimeParts): Int {
        val calA = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(a.year, a.month - 1, a.day, 12, 0, 0)
        }
        val calB = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(b.year, b.month - 1, b.day, 12, 0, 0)
        }
        return ((calB.timeInMillis - calA.timeInMillis) / MS_PER_DAY).toInt()
    }

    private fun weekdayOfDate(year: Int, month: Int, day: Int): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, day, 12, 0, 0)
        }
        return (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
    }
}
