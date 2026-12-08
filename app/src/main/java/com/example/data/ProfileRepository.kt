package com.example.data

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import com.example.astro.AppLanguage
import com.example.astro.AyanamsaType
import com.example.astro.ChartCalculation
import com.example.astro.Graha
import com.example.astro.NodeType
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class ThemePreference(val id: String) {
    SYSTEM("system"),
    DARK("dark"),
    LIGHT("light");

    companion object {
        fun fromId(id: String?): ThemePreference =
            entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

enum class ThemePalette(
    val id: String,
    val enName: String,
    val taName: String,
    val darkSwatchHex: Long,
    val lightSwatchHex: Long,
    val accentSwatchHex: Long,
    val secondarySwatchHex: Long
) {
    CELESTIAL_GOLD(
        id = "celestial_gold",
        enName = "Celestial Gold",
        taName = "வானியல் தங்கம்",
        darkSwatchHex = 0xFF0B0F19,
        lightSwatchHex = 0xFFF8FAFC,
        accentSwatchHex = 0xFFF59E0B,
        secondarySwatchHex = 0xFF6366F1
    ),
    VEDIC_SAFFRON(
        id = "vedic_saffron",
        enName = "Vedic Saffron",
        taName = "வேத குங்குமம்",
        darkSwatchHex = 0xFF140C0B,
        lightSwatchHex = 0xFFFFFDF9,
        accentSwatchHex = 0xFFFB923C,
        secondarySwatchHex = 0xFFEF4444
    ),
    EMERALD_PANCHANGAM(
        id = "emerald_panchangam",
        enName = "Emerald Panchangam",
        taName = "மரகத பஞ்சாங்கம்",
        darkSwatchHex = 0xFF071310,
        lightSwatchHex = 0xFFF4FBF8,
        accentSwatchHex = 0xFF10B981,
        secondarySwatchHex = 0xFF14B8A6
    ),
    NAVARATNA_SAPPHIRE(
        id = "navaratna_sapphire",
        enName = "Navaratna Sapphire",
        taName = "நவரத்தின நீலம்",
        darkSwatchHex = 0xFF080E1E,
        lightSwatchHex = 0xFFF5F8FF,
        accentSwatchHex = 0xFF3B82F6,
        secondarySwatchHex = 0xFF06B6D4
    ),
    MYSTIC_AMETHYST(
        id = "mystic_amethyst",
        enName = "Mystic Amethyst",
        taName = "மந்திர ஊதா",
        darkSwatchHex = 0xFF110B1A,
        lightSwatchHex = 0xFFFAF7FF,
        accentSwatchHex = 0xFFA855F7,
        secondarySwatchHex = 0xFFEC4899
    );

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.TA) taName else enName

    companion object {
        fun fromId(id: String?): ThemePalette =
            entries.firstOrNull { it.id == id } ?: CELESTIAL_GOLD
    }
}

@Immutable
data class SavedProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val notes: String = "",
    val dateTime: LocalDateTimeParts,
    val utcOffsetMinutes: Int,
    val ianaTimezone: String,
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val ayanamsa: AyanamsaType,
    val nodeType: NodeType,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class ParsedDeepLinkChart(
    val name: String?,
    val dateTime: LocalDateTimeParts,
    val utcOffsetMinutes: Int?,
    val ianaTimezone: String?,
    val cityName: String?,
    val latitude: Double,
    val longitude: Double,
    val ayanamsa: AyanamsaType,
    val nodeType: NodeType
)

/**
 * Local persistence for Saved Profiles (thirukanidha_saved_profiles), theme/language settings,
 * and Deep-Link URI serialization/parsing.
 */
class ProfileRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadProfiles(): List<SavedProfile> {
        val raw = prefs.getString(KEY_PROFILES_JSON, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = ArrayList<SavedProfile>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list += SavedProfile(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    name = o.optString("name", "Unnamed Chart"),
                    notes = o.optString("notes", ""),
                    dateTime = LocalDateTimeParts(
                        year = o.optInt("year", 2000),
                        month = o.optInt("month", 1),
                        day = o.optInt("day", 1),
                        hour = o.optInt("hour", 12),
                        minute = o.optInt("minute", 0),
                        second = o.optInt("second", 0)
                    ),
                    utcOffsetMinutes = o.optInt("utcOffsetMinutes", 330),
                    ianaTimezone = o.optString("ianaTimezone", "Asia/Kolkata"),
                    cityName = o.optString("cityName", "Chennai"),
                    latitude = o.optDouble("latitude", 13.0827),
                    longitude = o.optDouble("longitude", 80.2707),
                    ayanamsa = AyanamsaType.fromId(o.optString("ayanamsa")),
                    nodeType = NodeType.fromId(o.optString("nodeType")),
                    updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                )
            }
            list.sortedByDescending { it.updatedAtMillis }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun saveProfiles(profiles: List<SavedProfile>) {
        val arr = JSONArray()
        for (p in profiles) {
            val o = JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("notes", p.notes)
                put("year", p.dateTime.year)
                put("month", p.dateTime.month)
                put("day", p.dateTime.day)
                put("hour", p.dateTime.hour)
                put("minute", p.dateTime.minute)
                put("second", p.dateTime.second)
                put("utcOffsetMinutes", p.utcOffsetMinutes)
                put("ianaTimezone", p.ianaTimezone)
                put("cityName", p.cityName)
                put("latitude", p.latitude)
                put("longitude", p.longitude)
                put("ayanamsa", p.ayanamsa.id)
                put("nodeType", p.nodeType.id)
                put("updatedAtMillis", p.updatedAtMillis)
            }
            arr.put(o)
        }
        prefs.edit().putString(KEY_PROFILES_JSON, arr.toString()).apply()
    }

    fun loadThemePreference(): ThemePreference =
        ThemePreference.fromId(prefs.getString(KEY_THEME_PREF, ThemePreference.SYSTEM.id))

    fun saveThemePreference(pref: ThemePreference) {
        prefs.edit().putString(KEY_THEME_PREF, pref.id).apply()
    }

    fun loadThemePalette(): ThemePalette =
        ThemePalette.fromId(prefs.getString(KEY_THEME_PALETTE, ThemePalette.CELESTIAL_GOLD.id))

    fun saveThemePalette(palette: ThemePalette) {
        prefs.edit().putString(KEY_THEME_PALETTE, palette.id).apply()
    }

    fun loadLanguage(): AppLanguage =
        if (prefs.getString(KEY_LANGUAGE, "en") == "ta") AppLanguage.TA else AppLanguage.EN

    fun saveLanguage(lang: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, if (lang == AppLanguage.TA) "ta" else "en").apply()
    }

    companion object {
        const val PREFS_NAME = "thirukanidha_saved_profiles"
        private const val KEY_PROFILES_JSON = "profiles_json"
        private const val KEY_THEME_PREF = "theme_preference"
        private const val KEY_THEME_PALETTE = "theme_palette"
        private const val KEY_LANGUAGE = "app_language"

        fun buildShareUrl(
            name: String?,
            dt: LocalDateTimeParts,
            utcOffsetMinutes: Int,
            ianaTimezone: String,
            lat: Double,
            lon: Double,
            city: String,
            ayanamsa: AyanamsaType,
            nodeType: NodeType
        ): String {
            val dob = "%04d-%02d-%02d".format(dt.year, dt.month, dt.day)
            val tob = "%02d:%02d:%02d".format(dt.hour, dt.minute, dt.second)
            val tz = LocationAndTimezoneService.formatUtcOffsetShort(utcOffsetMinutes)
            val builder = Uri.Builder()
                .scheme("https")
                .authority("thirukanidha.app")
                .appendPath("chart")
                .appendQueryParameter("dob", dob)
                .appendQueryParameter("tob", tob)
                .appendQueryParameter("tz", tz)
                .appendQueryParameter("iana", ianaTimezone)
                .appendQueryParameter("lat", "%.4f".format(lat))
                .appendQueryParameter("lon", "%.4f".format(lon))
                .appendQueryParameter("city", city)
                .appendQueryParameter("ayanamsa", ayanamsa.id)
                .appendQueryParameter("node", nodeType.id)
            if (!name.isNullOrBlank()) {
                builder.appendQueryParameter("name", name)
            }
            return builder.build().toString()
        }

        fun buildShareText(
            profileName: String?,
            dt: LocalDateTimeParts,
            utcOffsetMinutes: Int,
            ianaTimezone: String,
            lat: Double,
            lon: Double,
            city: String,
            chart: ChartCalculation,
            lang: AppLanguage
        ): String {
            val url = buildShareUrl(
                profileName, dt, utcOffsetMinutes, ianaTimezone, lat, lon, city,
                chart.ayanamsaType, chart.nodeType
            )
            val lagna = chart.lagna
            val moon = chart.moon
            val dobStr = "%02d/%02d/%04d".format(dt.day, dt.month, dt.year)
            val tobStr = "%02d:%02d:%02d".format(dt.hour, dt.minute, dt.second)
            val tzStr = LocationAndTimezoneService.formatUtcOffset(utcOffsetMinutes)
            val sb = StringBuilder()
            sb.appendLine(if (lang == AppLanguage.TA) "திருக்கணித ஜோதிடம் — ஜாதக சுருக்கம்" else "Thirukanidha Jyotish — Birth Chart")
            if (!profileName.isNullOrBlank()) sb.appendLine("• $profileName")
            sb.appendLine("• $dobStr  $tobStr ($tzStr • $ianaTimezone)")
            sb.appendLine("• $city (${"%.4f".format(lat)}, ${"%.4f".format(lon)})")
            sb.appendLine("• ${if (lang == AppLanguage.TA) "லக்னம்" else "Lagna"}: ${lagna.rasi.name(lang)} ${lagna.formatCompactDeg()}")
            sb.appendLine("• ${if (lang == AppLanguage.TA) "ராசி / நட்சத்திரம்" else "Rasi / Star"}: ${moon.rasi.name(lang)} • ${moon.nakshatra.name(lang)} (${moon.pada})")
            sb.appendLine()
            for (g in Graha.NINE_GRAHAS) {
                val p = chart.byGraha[g] ?: continue
                val rFlag = if (p.isRetrograde) (if (lang == AppLanguage.TA) " (வ)" else " (R)") else ""
                sb.appendLine("${g.displayName(lang)}$rFlag: ${p.rasi.name(lang)} ${p.formatCompactDeg()} • ${p.nakshatra.name(lang)}-${p.pada}")
            }
            sb.appendLine()
            sb.append(url)
            return sb.toString()
        }

        fun parseDeepLink(uri: Uri?): ParsedDeepLinkChart? {
            if (uri == null) return null
            val dob = uri.getQueryParameter("dob") ?: return null
            val tob = uri.getQueryParameter("tob") ?: "12:00:00"
            val dobParts = dob.split("-")
            if (dobParts.size != 3) return null
            val year = dobParts[0].toIntOrNull() ?: return null
            val month = dobParts[1].toIntOrNull() ?: return null
            val day = dobParts[2].toIntOrNull() ?: return null
            val tobParts = tob.split(":")
            val hour = tobParts.getOrNull(0)?.toIntOrNull() ?: 12
            val minute = tobParts.getOrNull(1)?.toIntOrNull() ?: 0
            val second = tobParts.getOrNull(2)?.toIntOrNull() ?: 0

            val lat = uri.getQueryParameter("lat")?.toDoubleOrNull() ?: 13.0827
            val lon = uri.getQueryParameter("lon")?.toDoubleOrNull() ?: 80.2707
            val tz = LocationAndTimezoneService.parseUtcOffsetMinutes(uri.getQueryParameter("tz"))
            val iana = uri.getQueryParameter("iana")?.takeIf { it.isNotBlank() }
            val city = uri.getQueryParameter("city")?.takeIf { it.isNotBlank() }
            val name = uri.getQueryParameter("name")?.takeIf { it.isNotBlank() }
            val ayanamsa = AyanamsaType.fromId(uri.getQueryParameter("ayanamsa"))
            val node = NodeType.fromId(uri.getQueryParameter("node"))

            return ParsedDeepLinkChart(
                name = name,
                dateTime = LocalDateTimeParts(year, month, day, hour, minute, second),
                utcOffsetMinutes = tz,
                ianaTimezone = iana,
                cityName = city,
                latitude = lat.coerceIn(-90.0, 90.0),
                longitude = lon.coerceIn(-180.0, 180.0),
                ayanamsa = ayanamsa,
                nodeType = node
            )
        }
    }
}
