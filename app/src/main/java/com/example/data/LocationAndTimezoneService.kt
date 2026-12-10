package com.example.data

import android.os.Build
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
data class CityLocation(
    val name: String,
    val admin1: String = "",
    val country: String = "",
    val latitude: Double,
    val longitude: Double,
    val ianaTimezone: String,
    val isIndianPreset: Boolean = false
) {
    val displayTitle: String
        get() = listOf(name, admin1, country).filter { it.isNotBlank() }.joinToString(", ")

    val compactLabel: String
        get() = if (country.isNotBlank() && !name.contains(",")) "$name, $country" else name
}

@Immutable
data class LocalDateTimeParts(
    val year: Int,
    val month: Int, // 1..12
    val day: Int,   // 1..31
    val hour: Int,  // 0..23
    val minute: Int, // 0..59
    val second: Int  // 0..59
)

@Immutable
data class ResolvedTimezoneOffset(
    val ianaTimezone: String,
    val offsetMinutes: Int,
    val zoneAbbreviation: String
)

object LocationAndTimezoneService {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    val CHENNAI_DEFAULT = CityLocation(
        name = "Chennai",
        admin1 = "Tamil Nadu",
        country = "India",
        latitude = 13.0827,
        longitude = 80.2707,
        ianaTimezone = "Asia/Kolkata",
        isIndianPreset = true
    )

    val INDIAN_PRESETS: List<CityLocation> = listOf(
        CHENNAI_DEFAULT,
        CityLocation("Coimbatore", "Tamil Nadu", "India", 11.0168, 76.9558, "Asia/Kolkata", true),
        CityLocation("Madurai", "Tamil Nadu", "India", 9.9252, 78.1198, "Asia/Kolkata", true),
        CityLocation("Tiruchirappalli", "Tamil Nadu", "India", 10.7905, 78.7047, "Asia/Kolkata", true),
        CityLocation("Bengaluru", "Karnataka", "India", 12.9716, 77.5946, "Asia/Kolkata", true),
        CityLocation("Hyderabad", "Telangana", "India", 17.3850, 78.4867, "Asia/Kolkata", true),
        CityLocation("Mumbai", "Maharashtra", "India", 19.0760, 72.8777, "Asia/Kolkata", true),
        CityLocation("New Delhi", "Delhi", "India", 28.6139, 77.2090, "Asia/Kolkata", true)
    )

    val GLOBAL_HUBS: List<CityLocation> = listOf(
        CityLocation("Dubai", "Dubai", "UAE", 25.2048, 55.2708, "Asia/Dubai", false),
        CityLocation("London", "England", "United Kingdom", 51.5074, -0.1278, "Europe/London", false),
        CityLocation("New York", "New York", "USA", 40.7128, -74.0060, "America/New_York", false),
        CityLocation("Chicago", "Illinois", "USA", 41.8781, -87.6298, "America/Chicago", false),
        CityLocation("Los Angeles", "California", "USA", 34.0522, -118.2437, "America/Los_Angeles", false),
        CityLocation("Toronto", "Ontario", "Canada", 43.6532, -79.3832, "America/Toronto", false),
        CityLocation("Singapore", "Central", "Singapore", 1.3521, 103.8198, "Asia/Singapore", false),
        CityLocation("Sydney", "New South Wales", "Australia", -33.8688, 151.2093, "Australia/Sydney", false)
    )

    val ALL_PRESETS: List<CityLocation> = INDIAN_PRESETS + GLOBAL_HUBS

    val STANDARD_UTC_OFFSETS_MINUTES: List<Int> = listOf(
        -720, -660, -600, -570, -540, -480, -420, -360, -300, -240, -210, -180, -120, -60,
        0, 60, 120, 180, 210, 240, 270, 300, 330, 345, 360, 390, 420, 480, 525, 540, 570,
        600, 630, 660, 720, 765, 780, 840
    )

    fun formatUtcOffset(offsetMinutes: Int): String {
        val sign = if (offsetMinutes >= 0) "+" else "-"
        val absMin = abs(offsetMinutes)
        val hh = absMin / 60
        val mm = absMin % 60
        return "UTC%s%02d:%02d".format(Locale.US, sign, hh, mm)
    }

    fun formatUtcOffsetShort(offsetMinutes: Int): String {
        val sign = if (offsetMinutes >= 0) "+" else "-"
        val absMin = abs(offsetMinutes)
        val hh = absMin / 60
        val mm = absMin % 60
        return "%s%02d:%02d".format(Locale.US, sign, hh, mm)
    }

    fun parseUtcOffsetMinutes(raw: String?): Int? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim().uppercase().removePrefix("UTC").removePrefix("GMT").trim()
        val match = Regex("^([+-]?)(\\d{1,2}):(\\d{2})$").matchEntire(cleaned) ?: return null
        val sign = if (match.groupValues[1] == "-") -1 else 1
        val hh = match.groupValues[2].toIntOrNull() ?: return null
        val mm = match.groupValues[3].toIntOrNull() ?: return null
        if (hh > 14 || mm > 59) return null
        return sign * (hh * 60 + mm)
    }

    /**
     * Queries Open-Meteo Geocoding v1 API on Dispatchers.IO.
     * Falls back gracefully to matching presets if offline or API fails.
     */
    suspend fun searchCities(query: String): List<CityLocation> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext ALL_PRESETS

        val presetMatches = ALL_PRESETS.filter {
            it.name.contains(trimmed, ignoreCase = true) ||
                it.country.contains(trimmed, ignoreCase = true) ||
                it.admin1.contains(trimmed, ignoreCase = true)
        }

        try {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=8&language=en&format=json"
            val req = Request.Builder().url(url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext presetMatches
                val body = resp.body?.string() ?: return@withContext presetMatches
                val root = JSONObject(body)
                val results = root.optJSONArray("results") ?: return@withContext presetMatches
                val list = ArrayList<CityLocation>(results.length())
                for (i in 0 until results.length()) {
                    val obj = results.getJSONObject(i)
                    val lat = obj.optDouble("latitude", Double.NaN)
                    val lon = obj.optDouble("longitude", Double.NaN)
                    if (lat.isNaN() || lon.isNaN()) continue
                    val tz = obj.optString("timezone", "").ifBlank {
                        offlineTimezoneForCoordinates(lat, lon)
                    }
                    list += CityLocation(
                        name = obj.optString("name", trimmed),
                        admin1 = obj.optString("admin1", ""),
                        country = obj.optString("country", ""),
                        latitude = lat,
                        longitude = lon,
                        ianaTimezone = tz,
                        isIndianPreset = false
                    )
                }
                if (list.isNotEmpty()) list else presetMatches
            }
        } catch (_: Throwable) {
            presetMatches
        }
    }

    /**
     * Resolves IANA timezone for arbitrary (lat, lon) via Open-Meteo Forecast API with offline fallback.
     */
    suspend fun lookupTimezoneForCoordinates(lat: Double, lon: Double): String = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m&timezone=auto"
            val req = Request.Builder().url(url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string()
                    if (!body.isNullOrBlank()) {
                        val tz = JSONObject(body).optString("timezone", "")
                        if (tz.isNotBlank() && tz != "GMT") {
                            return@withContext tz
                        }
                    }
                }
            }
        } catch (_: Throwable) {
            // Fall through to offline resolver
        }
        offlineTimezoneForCoordinates(lat, lon)
    }

    /**
     * Pure-Kotlin offline bounding-box & longitude fallback for IANA timezone resolution.
     */
    fun offlineTimezoneForCoordinates(lat: Double, lon: Double): String {
        return when {
            // India
            lat in 6.5..35.8 && lon in 68.0..97.5 -> "Asia/Kolkata"
            // Sri Lanka
            lat in 5.8..9.9 && lon in 79.5..82.0 -> "Asia/Colombo"
            // Nepal
            lat in 26.3..30.5 && lon in 80.0..88.3 -> "Asia/Kathmandu"
            // UAE / Oman
            lat in 22.5..26.5 && lon in 51.5..56.5 -> "Asia/Dubai"
            // Singapore / Malaysia
            lat in 1.0..7.0 && lon in 99.5..105.0 -> "Asia/Singapore"
            // United Kingdom & Ireland
            lat in 49.5..61.0 && lon in -10.5..2.0 -> "Europe/London"
            // Continental US East / Toronto
            lat in 24.5..50.0 && lon in -85.0..-67.0 -> "America/New_York"
            // US Central
            lat in 25.0..50.0 && lon in -102.0..-85.0 -> "America/Chicago"
            // US Mountain
            lat in 31.0..50.0 && lon in -115.0..-102.0 -> "America/Denver"
            // US Pacific
            lat in 32.0..50.0 && lon in -125.0..-115.0 -> "America/Los_Angeles"
            // Eastern Australia (Sydney / Melbourne)
            lat in -39.0..-26.0 && lon in 141.0..154.0 -> "Australia/Sydney"
            // Japan
            lat in 30.0..46.0 && lon in 129.0..146.0 -> "Asia/Tokyo"
            // Central Europe
            lat in 45.0..55.0 && lon in 2.0..16.0 -> "Europe/Berlin"
            else -> {
                val hours = (lon / 15.0).roundToInt().coerceIn(-12, 14)
                // POSIX Etc/GMT sign is inverted!
                when {
                    hours == 0 -> "UTC"
                    hours > 0 -> "Etc/GMT-$hours"
                    else -> "Etc/GMT+${abs(hours)}"
                }
            }
        }
    }

    /**
     * Computes exact historical UTC offset in minutes valid at the local birth date/time
     * in [ianaTimezone], automatically handling historical DST transitions (GMT/BST, EST/EDT, etc.).
     */
    fun computeHistoricalOffset(
        ianaTimezone: String,
        dt: LocalDateTimeParts
    ): ResolvedTimezoneOffset {
        val safeTz = ianaTimezone.ifBlank { "Asia/Kolkata" }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val zoneId = ZoneId.of(safeTz)
                val localDt = LocalDateTime.of(
                    dt.year.coerceIn(1800, 2200),
                    dt.month.coerceIn(1, 12),
                    dt.day.coerceIn(1, maxDaysInMonth(dt.year, dt.month)),
                    dt.hour.coerceIn(0, 23),
                    dt.minute.coerceIn(0, 59),
                    dt.second.coerceIn(0, 59)
                )
                val zoned = ZonedDateTime.of(localDt, zoneId)
                val offsetMin = zoned.offset.totalSeconds / 60
                val tz = TimeZone.getTimeZone(safeTz)
                val abbr = tz.getDisplayName(
                    tz.inDaylightTime(java.util.Date(zoned.toInstant().toEpochMilli())),
                    TimeZone.SHORT,
                    Locale.US
                )
                return ResolvedTimezoneOffset(safeTz, offsetMin, abbr)
            } catch (_: Throwable) {
                // Fall through to legacy TimeZone
            }
        }
        val tz = TimeZone.getTimeZone(safeTz)
        val cal = Calendar.getInstance(tz)
        cal.set(
            dt.year.coerceIn(1800, 2200),
            dt.month.coerceIn(1, 12) - 1,
            dt.day.coerceIn(1, maxDaysInMonth(dt.year, dt.month)),
            dt.hour.coerceIn(0, 23),
            dt.minute.coerceIn(0, 59),
            dt.second.coerceIn(0, 59)
        )
        cal.set(Calendar.MILLISECOND, 0)
        val offsetMin = tz.getOffset(cal.timeInMillis) / 60_000
        val abbr = tz.getDisplayName(tz.inDaylightTime(cal.time), TimeZone.SHORT, Locale.US)
        return ResolvedTimezoneOffset(safeTz, offsetMin, abbr)
    }

    /**
     * Current local date & time in the active [ianaTimezone] for the "Now" button.
     */
    fun nowInTimezone(ianaTimezone: String): LocalDateTimeParts {
        val safeTz = ianaTimezone.ifBlank { "Asia/Kolkata" }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val zdt = ZonedDateTime.now(ZoneId.of(safeTz))
                return LocalDateTimeParts(
                    year = zdt.year,
                    month = zdt.monthValue,
                    day = zdt.dayOfMonth,
                    hour = zdt.hour,
                    minute = zdt.minute,
                    second = zdt.second
                )
            } catch (_: Throwable) {
                // fallback
            }
        }
        val cal = Calendar.getInstance(TimeZone.getTimeZone(safeTz))
        return LocalDateTimeParts(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            second = cal.get(Calendar.SECOND)
        )
    }

    /**
     * Converts local date/time + explicit UTC offset (minutes) to exact UTC epoch millis.
     */
    fun localToEpochMillis(dt: LocalDateTimeParts, utcOffsetMinutes: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.clear()
        cal.set(
            dt.year,
            dt.month - 1,
            dt.day.coerceIn(1, maxDaysInMonth(dt.year, dt.month)),
            dt.hour,
            dt.minute,
            dt.second
        )
        return cal.timeInMillis - utcOffsetMinutes * 60_000L
    }

    fun epochMillisToLocalParts(epochMillis: Long, utcOffsetMinutes: Int): LocalDateTimeParts {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = epochMillis + utcOffsetMinutes * 60_000L
        return LocalDateTimeParts(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            second = cal.get(Calendar.SECOND)
        )
    }

    fun maxDaysInMonth(year: Int, month: Int): Int {
        return when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if ((year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)) 29 else 28
            else -> 30
        }
    }
}
