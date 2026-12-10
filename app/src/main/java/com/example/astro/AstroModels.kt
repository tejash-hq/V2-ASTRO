package com.example.astro

import androidx.compose.runtime.Immutable
import java.util.Locale
import kotlin.math.floor

enum class AppLanguage { EN, TA }

enum class AppMode { BIRTH_CHART, PANCHANGAM, PORUTHAM, TIME_MACHINE, STUDY_CHARTS }

enum class AyanamsaType(
    val id: String,
    val enName: String,
    val taName: String,
    val enShort: String,
    val taShort: String
) {
    THIRUKANIDHA("thirukanidha", "Thirukanidha (Lahiri)", "திருக்கணிதம் (லஹிரி)", "Lahiri", "திருக்கணிதம்"),
    KP("kp", "KP (Krishnamurti)", "கே.பி. (கிருஷ்ணமூர்த்தி)", "KP", "கே.பி."),
    BV_RAMAN("raman", "BV Raman", "பி.வி. ராமன்", "Raman", "ராமன்");

    companion object {
        fun fromId(id: String?): AyanamsaType =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: THIRUKANIDHA
    }
}

enum class NodeType(
    val id: String,
    val enName: String,
    val taName: String
) {
    TRUE("true", "True Node", "உண்மை ராகு"),
    MEAN("mean", "Mean Node", "சராசரி ராகு");

    companion object {
        fun fromId(id: String?): NodeType =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: TRUE
    }
}

enum class Graha(
    val id: String,
    val enName: String,
    val taName: String,
    val enShort: String,
    val taShort: String,
    val enTransitCode: String,
    val taTransitCode: String,
    val isPhysicalDrishti: Boolean,
    val badgeColorHex: Long
) {
    LAGNA("lagna", "Ascendant", "லக்னம்", "Asc", "ல", "T-As", "கோ-ல", false, 0xFF06B6D4),
    SUN("sun", "Sun", "சூரியன்", "Su", "சூ", "T-Su", "கோ-சூ", true, 0xFFF59E0B),
    MOON("moon", "Moon", "சந்திரன்", "Mo", "சந்", "T-Mo", "கோ-சந்", true, 0xFF6366F1),
    MARS("mars", "Mars", "செவ்வாய்", "Ma", "செ", "T-Ma", "கோ-செவ்", true, 0xFFEF4444),
    MERCURY("mercury", "Mercury", "புதன்", "Me", "பு", "T-Me", "கோ-பு", true, 0xFF10B981),
    JUPITER("jupiter", "Jupiter", "குரு", "Ju", "கு", "T-Ju", "கோ-குரு", true, 0xFFF97316),
    VENUS("venus", "Venus", "சுக்கிரன்", "Ve", "சுக்", "T-Ve", "கோ-சுக்", true, 0xFFEC4899),
    SATURN("saturn", "Saturn", "சனி", "Sa", "சனி", "T-Sa", "கோ-சனி", true, 0xFF3B82F6),
    RAHU("rahu", "Rahu", "ராகு", "Ra", "ரா", "T-Ra", "கோ-ராகு", false, 0xFF8B5CF6),
    KETU("ketu", "Ketu", "கேது", "Ke", "கே", "T-Ke", "கோ-கேது", false, 0xFF14B8A6);

    fun displayName(lang: AppLanguage): String = if (lang == AppLanguage.TA) taName else enName
    fun shortLabel(lang: AppLanguage): String = if (lang == AppLanguage.TA) taShort else enShort
    fun transitLabel(lang: AppLanguage): String = if (lang == AppLanguage.TA) taTransitCode else enTransitCode

    companion object {
        val ALL_ORDERED: List<Graha> = entries.toList()
        val NINE_GRAHAS: List<Graha> = entries.filter { it != LAGNA }
        val SEVEN_PHYSICAL: List<Graha> = entries.filter { it.isPhysicalDrishti }
        val MAJOR_TRANSIT_CARDS: List<Graha> = listOf(SATURN, JUPITER, RAHU, MARS)
        val OVERLAY_TRANSITS: List<Graha> = listOf(SATURN, JUPITER, RAHU, KETU, MARS)
    }
}

enum class Dignity(
    val enLabel: String,
    val taLabel: String,
    val colorHex: Long
) {
    EXALTED("Exalted", "உச்சம்", 0xFF10B981),
    MOOLATRIKONA("Moolatrikona", "மூலதிரிகோணம்", 0xFF06B6D4),
    OWN_SIGN("Own Sign", "ஆட்சி", 0xFF3B82F6),
    FRIENDLY("Friendly", "நட்பு", 0xFF22C55E),
    NEUTRAL("Neutral", "சமம்", 0xFF94A3B8),
    ENEMY("Enemy", "பகை", 0xFFF97316),
    DEBILITATED("Debilitated", "நீச்சம்", 0xFFEF4444),
    NONE("—", "—", 0xFF64748B);

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.TA) taLabel else enLabel
}

enum class VargaType(
    val code: String,
    val enTitle: String,
    val taTitle: String,
    val division: Int
) {
    D1("D1", "D1 Rasi Chart", "D1 ராசி கட்டம்", 1),
    D2("D2", "D2 Hora", "D2 ஹோரை", 2),
    D3("D3", "D3 Drekkana", "D3 திரேக்காணம்", 3),
    D4("D4", "D4 Chaturthamsa", "D4 சதுர்த்தாம்சம்", 4),
    D7("D7", "D7 Saptamsa", "D7 சப்தாம்சம்", 7),
    D9("D9", "D9 Navamsa", "D9 நவாம்சம்", 9),
    D10("D10", "D10 Dasamsa", "D10 தசாம்சம்", 10),
    D12("D12", "D12 Dwadasamsa", "D12 துவாதசாம்சம்", 12),
    D16("D16", "D16 Shodasamsa", "D16 ஷோடசாம்சம்", 16),
    D20("D20", "D20 Vimsamsa", "D20 விம்சாம்சம்", 20),
    D24("D24", "D24 Chaturvimsamsa", "D24 சதுர்விம்சாம்சம்", 24),
    D27("D27", "D27 Saptavimsamsa", "D27 சப்தவிம்சாம்சம்", 27),
    D30("D30", "D30 Trimsamsa", "D30 திரிம்சாம்சம்", 30),
    D60("D60", "D60 Shashtiamsa", "D60 ஷஷ்டியாம்சம்", 60);

    fun title(lang: AppLanguage): String = if (lang == AppLanguage.TA) taTitle else enTitle
}

@Immutable
data class RasiInfo(
    val index: Int,
    val enName: String,
    val taName: String,
    val enShort: String,
    val taShort: String,
    val lord: Graha
) {
    fun name(lang: AppLanguage): String = if (lang == AppLanguage.TA) taName else enName
    fun shortName(lang: AppLanguage): String = if (lang == AppLanguage.TA) taShort else enShort
}

@Immutable
data class NakshatraInfo(
    val index: Int, // 0..26
    val enName: String,
    val taName: String,
    val lord: Graha
) {
    val number: Int get() = index + 1
    fun name(lang: AppLanguage): String = if (lang == AppLanguage.TA) taName else enName
}

object AstroConstants {
    val RASIS: List<RasiInfo> = listOf(
        RasiInfo(0, "Aries", "மேஷம்", "Ari", "மேஷ", Graha.MARS),
        RasiInfo(1, "Taurus", "ரிஷபம்", "Tau", "ரிஷ", Graha.VENUS),
        RasiInfo(2, "Gemini", "மிதுனம்", "Gem", "மிது", Graha.MERCURY),
        RasiInfo(3, "Cancer", "கடகம்", "Can", "கட", Graha.MOON),
        RasiInfo(4, "Leo", "சிம்மம்", "Leo", "சிம்", Graha.SUN),
        RasiInfo(5, "Virgo", "கன்னி", "Vir", "கன்", Graha.MERCURY),
        RasiInfo(6, "Libra", "துலாம்", "Lib", "துலா", Graha.VENUS),
        RasiInfo(7, "Scorpio", "விருச்சிகம்", "Sco", "விரு", Graha.MARS),
        RasiInfo(8, "Sagittarius", "தனுசு", "Sag", "தனு", Graha.JUPITER),
        RasiInfo(9, "Capricorn", "மகரம்", "Cap", "மக", Graha.SATURN),
        RasiInfo(10, "Aquarius", "கும்பம்", "Aqu", "கும்", Graha.SATURN),
        RasiInfo(11, "Pisces", "மீனம்", "Pis", "மீன", Graha.JUPITER)
    )

    val NAKSHATRAS: List<NakshatraInfo> = listOf(
        NakshatraInfo(0, "Ashwini", "அசுவினி", Graha.KETU),
        NakshatraInfo(1, "Bharani", "பரணி", Graha.VENUS),
        NakshatraInfo(2, "Krittika", "கார்த்திகை", Graha.SUN),
        NakshatraInfo(3, "Rohini", "ரோகிணி", Graha.MOON),
        NakshatraInfo(4, "Mrigashira", "மிருகசீரிடம்", Graha.MARS),
        NakshatraInfo(5, "Ardra", "திருவாதிரை", Graha.RAHU),
        NakshatraInfo(6, "Punarvasu", "புனர்பூசம்", Graha.JUPITER),
        NakshatraInfo(7, "Pushya", "பூசம்", Graha.SATURN),
        NakshatraInfo(8, "Ashlesha", "ஆயில்யம்", Graha.MERCURY),
        NakshatraInfo(9, "Magha", "மகம்", Graha.KETU),
        NakshatraInfo(10, "Purva Phalguni", "பூரம்", Graha.VENUS),
        NakshatraInfo(11, "Uttara Phalguni", "உத்திரம்", Graha.SUN),
        NakshatraInfo(12, "Hasta", "அஸ்தம்", Graha.MOON),
        NakshatraInfo(13, "Chitra", "சித்திரை", Graha.MARS),
        NakshatraInfo(14, "Swati", "சுவாதி", Graha.RAHU),
        NakshatraInfo(15, "Vishakha", "விசாகம்", Graha.JUPITER),
        NakshatraInfo(16, "Anuradha", "அனுஷம்", Graha.SATURN),
        NakshatraInfo(17, "Jyeshtha", "கேட்டை", Graha.MERCURY),
        NakshatraInfo(18, "Mula", "மூலம்", Graha.KETU),
        NakshatraInfo(19, "Purva Ashadha", "பூராடம்", Graha.VENUS),
        NakshatraInfo(20, "Uttara Ashadha", "உத்திராடம்", Graha.SUN),
        NakshatraInfo(21, "Shravana", "திருவோணம்", Graha.MOON),
        NakshatraInfo(22, "Dhanishta", "அவிட்டம்", Graha.MARS),
        NakshatraInfo(23, "Shatabhisha", "சதயம்", Graha.RAHU),
        NakshatraInfo(24, "Purva Bhadrapada", "பூரட்டாதி", Graha.JUPITER),
        NakshatraInfo(25, "Uttara Bhadrapada", "உத்திரட்டாதி", Graha.SATURN),
        NakshatraInfo(26, "Revati", "ரேவதி", Graha.MERCURY)
    )

    // South Indian 4x4 grid mapping: row (0..3), col (0..3) -> rasi index (0..11) or -1 for center 2x2
    val SOUTH_INDIAN_GRID: Array<IntArray> = arrayOf(
        intArrayOf(11, 0, 1, 2),
        intArrayOf(10, -1, -1, 3),
        intArrayOf(9, -1, -1, 4),
        intArrayOf(8, 7, 6, 5)
    )
}

@Immutable
data class PlanetaryPosition(
    val graha: Graha,
    val tropicalLongitude: Double,
    val siderealLongitude: Double,
    val rasiIndex: Int,
    val degreeInSign: Double,
    val nakshatraIndex: Int,
    val pada: Int,
    val nakshatraLord: Graha,
    val isRetrograde: Boolean,
    val dignity: Dignity
) {
    val rasi: RasiInfo get() = AstroConstants.RASIS[rasiIndex]
    val nakshatra: NakshatraInfo get() = AstroConstants.NAKSHATRAS[nakshatraIndex]

    fun formatDms(): String {
        val totalSeconds = kotlin.math.round(degreeInSign * 3600.0).toInt().coerceIn(0, 30 * 3600 - 1)
        val d = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return "%02d° %02d' %02d\"".format(Locale.US, d, m, s)
    }

    fun formatCompactDeg(): String {
        val d = floor(degreeInSign).toInt()
        val m = floor((degreeInSign - d) * 60.0).toInt()
        return "%02d°%02d'".format(Locale.US, d, m)
    }
}

@Immutable
data class ChartCalculation(
    val epochMillis: Long,
    val julianDayUt: Double,
    val julianDayTt: Double,
    val ayanamsaDeg: Double,
    val ayanamsaType: AyanamsaType,
    val nodeType: NodeType,
    val positions: List<PlanetaryPosition>
) {
    val byGraha: Map<Graha, PlanetaryPosition> = positions.associateBy { it.graha }
    val lagna: PlanetaryPosition get() = byGraha.getValue(Graha.LAGNA)
    val moon: PlanetaryPosition get() = byGraha.getValue(Graha.MOON)
}
