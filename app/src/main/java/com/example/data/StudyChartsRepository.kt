package com.example.data

import androidx.compose.runtime.Immutable
import com.example.astro.AppLanguage
import com.example.astro.AyanamsaType
import com.example.astro.EphemerisEngine
import com.example.astro.Graha
import com.example.astro.NakshatraInfo
import com.example.astro.NodeType
import com.example.astro.RasiInfo
import com.example.astro.VargaAndDignityEngine
import java.util.Locale

enum class StudyCategory(
    val id: String,
    val enLabel: String,
    val taLabel: String,
    val accentHex: Long
) {
    SPIRITUAL("spiritual", "SPIRITUAL", "ஆன்மீகம்", 0xFFF59E0B),
    LEADERS("leaders", "LEADERS", "தலைவர்கள்", 0xFF3B82F6),
    SCIENCE_TECH("science_tech", "SCIENCE & TECH", "அறிவியல்", 0xFF10B981),
    ICONS_ARTS("icons_arts", "ICONS & ARTS", "கலை & சாதனையாளர்", 0xFFEC4899);

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.TA) taLabel else enLabel
}

@Immutable
data class StudyChartRecord(
    val id: String,
    val nameEn: String,
    val nameTa: String,
    val category: StudyCategory,
    val dob: String, // YYYY-MM-DD
    val tob: String, // HH:MM:SS
    val city: String,
    val lat: Double,
    val lon: Double,
    val exactUtcOffsetMinutes: Int,
    val offsetLabel: String,
    val ianaTimezone: String,
    val roddenRating: String = "AA",
    val noteEn: String,
    val noteTa: String
) {
    fun name(lang: AppLanguage): String = if (lang == AppLanguage.TA) nameTa else nameEn
    fun note(lang: AppLanguage): String = if (lang == AppLanguage.TA) noteTa else noteEn

    fun toLocalDateTimeParts(): LocalDateTimeParts {
        val d = dob.split("-")
        val t = tob.split(":")
        return LocalDateTimeParts(
            year = d[0].toInt(),
            month = d[1].toInt(),
            day = d[2].toInt(),
            hour = t[0].toInt(),
            minute = t[1].toInt(),
            second = t.getOrNull(2)?.toInt() ?: 0
        )
    }

    fun formattedDobDisplay(): String {
        val d = dob.split("-")
        return "${d[2]}/${d[1]}/${d[0]}"
    }

    fun formattedTobShort(): String = tob.take(5)
}

@Immutable
data class ComputedStudyChartCard(
    val record: StudyChartRecord,
    val lagnaRasiIndex: Int,
    val lagnaRasi: RasiInfo,
    val lagnaDegText: String,
    val moonRasi: RasiInfo,
    val moonNakshatra: NakshatraInfo,
    val moonPada: Int,
    val lagnaInfluencesEn: String,
    val lagnaInfluencesTa: String,
    val searchIndexLower: String
) {
    fun lagnaInfluences(lang: AppLanguage): String =
        if (lang == AppLanguage.TA) lagnaInfluencesTa else lagnaInfluencesEn
}

/**
 * 100% Offline Repository of 36 Verified Rodden AA Horoscopes with strict LMT / Historical
 * UTC offset preservation for pure Parashari structural study.
 */
object StudyChartsRepository {

    val ALL_RECORDS: List<StudyChartRecord> = listOf(
        // ---- 1. SPIRITUAL (8) ----
        StudyChartRecord(
            id = "aa_vivekananda",
            nameEn = "Swami Vivekananda",
            nameTa = "சுவாமி விவேகானந்தர்",
            category = StudyCategory.SPIRITUAL,
            dob = "1863-01-12",
            tob = "06:33:00",
            city = "Kolkata",
            lat = 22.5726,
            lon = 88.3639,
            exactUtcOffsetMinutes = 353,
            offsetLabel = "+05:53 LMT",
            ianaTimezone = "Asia/Kolkata",
            noteEn = "Ruchaka Yoga Mars in 5th, exalted Saturn in 10th, Sun in Lagna",
            noteTa = "லக்னத்தில் சூரியன், 10-இல் உச்ச சனி, 5-இல் ஆட்சி செவ்வாய்"
        ),
        StudyChartRecord(
            id = "aa_ramana_maharshi",
            nameEn = "Sri Ramana Maharshi",
            nameTa = "ஸ்ரீ ரமண மகரிஷி",
            category = StudyCategory.SPIRITUAL,
            dob = "1879-12-30",
            tob = "01:00:00",
            city = "Tiruchuli",
            lat = 9.5333,
            lon = 78.2000,
            exactUtcOffsetMinutes = 313,
            offsetLabel = "+05:13 LMT",
            ianaTimezone = "Asia/Kolkata",
            noteEn = "Pournami Moon in own sign Cancer with Ketu on 4th/10th axis",
            noteTa = "கடக ஆட்சி பௌர்ணமி சந்திரன் & 4/10 அச்சில் ராகு-கேது"
        ),
        StudyChartRecord(
            id = "aa_aurobindo",
            nameEn = "Sri Aurobindo",
            nameTa = "ஸ்ரீ அரவிந்தர்",
            category = StudyCategory.SPIRITUAL,
            dob = "1872-08-15",
            tob = "05:00:00",
            city = "Kolkata",
            lat = 22.5726,
            lon = 88.3639,
            exactUtcOffsetMinutes = 353,
            offsetLabel = "+05:53 LMT",
            ianaTimezone = "Asia/Kolkata",
            noteEn = "Exalted Jupiter in Cancer Lagna with Mars & Sun-Mercury-Venus cluster",
            noteTa = "கடக லக்னத்தில் உச்ச குருவுடன் செவ்வாய், சூரியன்-புதன்-சுக்கிரன்"
        ),
        StudyChartRecord(
            id = "aa_yogananda",
            nameEn = "Paramahansa Yogananda",
            nameTa = "பரமஹம்ச யோகானந்தர்",
            category = StudyCategory.SPIRITUAL,
            dob = "1893-01-05",
            tob = "20:38:00",
            city = "Gorakhpur",
            lat = 26.7606,
            lon = 83.3732,
            exactUtcOffsetMinutes = 333,
            offsetLabel = "+05:33 LMT",
            ianaTimezone = "Asia/Kolkata",
            noteEn = "Leo Lagna with Saturn in 2nd, own-sign Jupiter in 8th, Moon in Leo",
            noteTa = "சிம்ம லக்னத்தில் சந்திரன், 8-இல் ஆட்சி குரு & ஆன்மீக யோகம்"
        ),
        StudyChartRecord(
            id = "aa_krishnamurti",
            nameEn = "Jiddu Krishnamurti",
            nameTa = "ஜிட்டு கிருஷ்ணமூர்த்தி",
            category = StudyCategory.SPIRITUAL,
            dob = "1895-05-12",
            tob = "00:30:00",
            city = "Madanapalle",
            lat = 13.5500,
            lon = 78.5000,
            exactUtcOffsetMinutes = 314,
            offsetLabel = "+05:14 LMT",
            ianaTimezone = "Asia/Kolkata",
            noteEn = "Capricorn Lagna with exalted Saturn in 10th & Rahu-Ketu 2/8 axis",
            noteTa = "மகர லக்னம், 10-இல் உச்ச சனி & சுய விசாரணை யோகம்"
        ),
        StudyChartRecord(
            id = "aa_ramakrishna",
            nameEn = "Ramakrishna Paramahamsa",
            nameTa = "ராமகிருஷ்ண பரமஹம்சர்",
            category = StudyCategory.SPIRITUAL,
            dob = "1836-02-18",
            tob = "06:23:00",
            city = "Kamarpukur",
            lat = 22.8967,
            lon = 87.6558,
            exactUtcOffsetMinutes = 351,
            offsetLabel = "+05:51 LMT",
            ianaTimezone = "Asia/Kolkata",
            noteEn = "Aquarius Lagna with Sun-Moon-Mercury conjunction & exalted Venus/Saturn",
            noteTa = "கும்ப லக்னத்தில் சூரியன்-சந்திரன்-புதன், உச்ச சுக்கிரன் & சனி"
        ),
        StudyChartRecord(
            id = "aa_amritanandamayi",
            nameEn = "Mata Amritanandamayi",
            nameTa = "மாதா அமிர்தானந்தமயி",
            category = StudyCategory.SPIRITUAL,
            dob = "1953-09-27",
            tob = "09:10:00",
            city = "Vallickavu",
            lat = 9.0911,
            lon = 76.4886,
            exactUtcOffsetMinutes = 330,
            offsetLabel = "+05:30 IST",
            ianaTimezone = "Asia/Kolkata",
            noteEn = "Libra Lagna with exalted Saturn in 1st & 9th-house Jupiter aspect",
            noteTa = "துலாம் லக்னத்தில் உச்ச சனி & 9-ஆம் வீட்டு குரு பார்வை"
        ),
        StudyChartRecord(
            id = "aa_jung",
            nameEn = "Carl Gustav Jung",
            nameTa = "கார்ல் குஸ்டாவ் யுங்",
            category = StudyCategory.SPIRITUAL,
            dob = "1875-07-26",
            tob = "19:29:00",
            city = "Kesswil",
            lat = 47.5975,
            lon = 9.3175,
            exactUtcOffsetMinutes = 37,
            offsetLabel = "+00:37 LMT",
            ianaTimezone = "Europe/Zurich",
            noteEn = "Capricorn Lagna with retrograde Saturn in 1st & exalted Moon in 5th",
            noteTa = "மகர லக்னத்தில் வக்ர சனி & 5-இல் உச்ச சந்திரன்"
        ),

        // ---- 2. LEADERS (13) ----
        StudyChartRecord(
            id = "aa_mahatma_gandhi",
            nameEn = "Mahatma Gandhi",
            nameTa = "மகாத்மா காந்தி",
            category = StudyCategory.LEADERS,
            dob = "1869-10-02",
            tob = "07:11:00",
            city = "Porbandar",
            lat = 21.6417,
            lon = 69.6293,
            exactUtcOffsetMinutes = 279,
            offsetLabel = "+04:39 LMT",
            ianaTimezone = "Asia/Kolkata",
            noteEn = "Libra Lagna with Malavya Yoga Venus, Mars & Mercury in 1st house",
            noteTa = "துலாம் லக்னத்தில் மாளவ்ய யோக சுக்கிரன், செவ்வாய் & புதன்"
        ),
        StudyChartRecord(
            id = "aa_nehru",
            nameEn = "Jawaharlal Nehru",
            nameTa = "ஜவஹர்லால் நேரு",
            category = StudyCategory.LEADERS,
            dob = "1889-11-14",
            tob = "23:25:00",
            city = "Prayagraj",
            lat = 25.4358,
            lon = 81.8463,
            exactUtcOffsetMinutes = 327,
            offsetLabel = "+05:27 LMT",
            ianaTimezone = "Asia/Kolkata",
            noteEn = "Cancer Lagna with own-sign Moon in 1st & Venus-Mercury in Libra",
            noteTa = "கடக லக்னத்தில் ஆட்சி சந்திரன், 4-இல் மாளவ்ய சுக்கிரன்"
        ),
        StudyChartRecord(
            id = "aa_krishna_menon",
            nameEn = "V. K. Krishna Menon",
            nameTa = "வி. கே. கிருஷ்ண மேனன்",
            category = StudyCategory.LEADERS,
            dob = "1896-05-03",
            tob = "21:48:00",
            city = "Kozhikode",
            lat = 11.2588,
            lon = 75.7804,
            exactUtcOffsetMinutes = 321,
            offsetLabel = "+05:21 MMT",
            ianaTimezone = "Asia/Kolkata",
            noteEn = "Exalted Sun in Aries, exalted Saturn in Libra, exalted Jupiter in Cancer",
            noteTa = "உச்ச சூரியன், உச்ச சனி & உச்ச குரு அமைப்பு"
        ),
        StudyChartRecord(
            id = "aa_indira_gandhi",
            nameEn = "Indira Gandhi",
            nameTa = "இந்திரா காந்தி",
            category = StudyCategory.LEADERS,
            dob = "1917-11-19",
            tob = "23:11:00",
            city = "Prayagraj",
            lat = 25.4358,
            lon = 81.8463,
            exactUtcOffsetMinutes = 330,
            offsetLabel = "+05:30 IST",
            ianaTimezone = "Asia/Kolkata",
            noteEn = "Cancer Lagna with Saturn-Moon 1/7 Parivartana & triple sign exchange",
            noteTa = "கடக லக்னம், சனி-சந்திரன் 1/7 பரிவர்த்தனை யோகம்"
        ),
        StudyChartRecord(
            id = "aa_rajiv_gandhi",
            nameEn = "Rajiv Gandhi",
            nameTa = "ராஜீவ் காந்தி",
            category = StudyCategory.LEADERS,
            dob = "1944-08-20",
            tob = "08:11:00",
            city = "Mumbai",
            lat = 18.9750,
            lon = 72.8258,
            exactUtcOffsetMinutes = 390,
            offsetLabel = "+06:30 War Time",
            ianaTimezone = "Asia/Kolkata",
            noteEn = "Leo Lagna with 5-planet stellium (Sun, Moon, Mercury, Jupiter, Venus) in 1st",
            noteTa = "சிம்ம லக்னத்தில் 5 கிரக சேர்க்கை (சூரியன், சந்திரன், புதன், குரு, சுக்கிரன்)"
        ),
        StudyChartRecord(
            id = "aa_sanjay_gandhi",
            nameEn = "Sanjay Gandhi",
            nameTa = "சஞ்சய் காந்தி",
            category = StudyCategory.LEADERS,
            dob = "1946-12-14",
            tob = "09:27:00",
            city = "New Delhi",
            lat = 28.6667,
            lon = 77.2167,
            exactUtcOffsetMinutes = 330,
            offsetLabel = "+05:30 IST",
            ianaTimezone = "Asia/Kolkata",
            noteEn = "Capricorn Lagna with Saturn in 7th & 10th-house Jupiter-Venus conjunction",
            noteTa = "மகர லக்னம், 10-இல் குரு-சுக்கிரன் சேர்க்கை & சனி பார்வை"
        ),
        StudyChartRecord(
            id = "aa_obama",
            nameEn = "Barack Obama",
            nameTa = "பராக் ஒபாமா",
            category = StudyCategory.LEADERS,
            dob = "1961-08-04",
            tob = "19:24:00",
            city = "Honolulu",
            lat = 21.3069,
            lon = -157.8583,
            exactUtcOffsetMinutes = -600,
            offsetLabel = "-10:00 HST",
            ianaTimezone = "Pacific/Honolulu",
            noteEn = "Capricorn Lagna with Neecha Bhanga Jupiter-Saturn in 1st & exalted Moon",
            noteTa = "மகர லக்னத்தில் ஆட்சி சனி-நீசபங்க குரு & 5-இல் உச்ச சந்திரன்"
        ),
        StudyChartRecord(
            id = "aa_trump",
            nameEn = "Donald Trump",
            nameTa = "டொனால்ட் டிரம்ப்",
            category = StudyCategory.LEADERS,
            dob = "1946-06-14",
            tob = "10:54:00",
            city = "Queens NY",
            lat = 40.7000,
            lon = -73.8164,
            exactUtcOffsetMinutes = -240,
            offsetLabel = "-04:00 EDT",
            ianaTimezone = "America/New_York",
            noteEn = "Leo Lagna with Yogakaraka Mars in 1st & 10th-house Sun-Rahu eclipse axis",
            noteTa = "சிம்ம லக்னத்தில் யோககாரக செவ்வாய் & 10-இல் சூரியன்-ராகு"
        ),
        StudyChartRecord(
            id = "aa_jfk",
            nameEn = "John F. Kennedy",
            nameTa = "ஜான் எஃப். கென்னடி",
            category = StudyCategory.LEADERS,
            dob = "1917-05-29",
            tob = "15:00:00",
            city = "Brookline MA",
            lat = 42.3318,
            lon = -71.1212,
            exactUtcOffsetMinutes = -300,
            offsetLabel = "-05:00 EST",
            ianaTimezone = "America/New_York",
            noteEn = "Virgo Lagna with 9th-house Sun-Venus-Jupiter & 8th-house Mars-Mercury",
            noteTa = "கன்னி லக்னம், 9-இல் சூரியன்-சுக்கிரன்-குரு பாக்கிய யோகம்"
        ),
        StudyChartRecord(
            id = "aa_diana",
            nameEn = "Princess Diana",
            nameTa = "இளவரசி டயானா",
            category = StudyCategory.LEADERS,
            dob = "1961-07-01",
            tob = "19:45:00",
            city = "Sandringham",
            lat = 52.8289,
            lon = 0.5144,
            exactUtcOffsetMinutes = 60,
            offsetLabel = "+01:00 BST",
            ianaTimezone = "Europe/London",
            noteEn = "Scorpio Lagna with own-sign Venus in 7th & Moon-Ketu in 4th",
            noteTa = "விருச்சிக லக்னம், 7-இல் ஆட்சி சுக்கிரன் & 4-இல் சந்திரன்-கேது"
        ),
        StudyChartRecord(
            id = "aa_elizabeth_ii",
            nameEn = "Queen Elizabeth II",
            nameTa = "ராணி இரண்டாம் எலிசபெத்",
            category = StudyCategory.LEADERS,
            dob = "1926-04-21",
            tob = "02:40:00",
            city = "London",
            lat = 51.5074,
            lon = -0.1278,
            exactUtcOffsetMinutes = 60,
            offsetLabel = "+01:00 BST",
            ianaTimezone = "Europe/London",
            noteEn = "Capricorn Lagna with exalted Mars in 1st & exalted Sun in 4th",
            noteTa = "மகர லக்னத்தில் உச்ச செவ்வாய் & 4-இல் உச்ச சூரியன்"
        ),
        StudyChartRecord(
            id = "aa_charles_iii",
            nameEn = "King Charles III",
            nameTa = "மன்னர் மூன்றாம் சார்லஸ்",
            category = StudyCategory.LEADERS,
            dob = "1948-11-14",
            tob = "21:14:00",
            city = "London",
            lat = 51.5014,
            lon = -0.1419,
            exactUtcOffsetMinutes = 0,
            offsetLabel = "+00:00 GMT",
            ianaTimezone = "Europe/London",
            noteEn = "Cancer Lagna with Moon-Rahu in 10th & own-sign Jupiter in 6th",
            noteTa = "கடக லக்னம், 10-இல் சந்திரன்-ராகு & 6-இல் ஆட்சி குரு"
        ),
        StudyChartRecord(
            id = "aa_churchill",
            nameEn = "Winston Churchill",
            nameTa = "வின்ஸ்டன் சர்ச்சில்",
            category = StudyCategory.LEADERS,
            dob = "1874-11-30",
            tob = "01:30:00",
            city = "Woodstock UK",
            lat = 51.8419,
            lon = -1.3614,
            exactUtcOffsetMinutes = 0,
            offsetLabel = "+00:00 GMT",
            ianaTimezone = "Europe/London",
            noteEn = "Virgo Lagna with Mars in 1st, Moon in 12th & 3rd-house Sun-Mercury-Venus",
            noteTa = "கன்னி லக்னத்தில் செவ்வாய் & 3-இல் சூரியன்-புதன்-சுக்கிரன்"
        ),

        // ---- 3. SCIENCE & TECH (7) ----
        StudyChartRecord(
            id = "aa_ramanujan",
            nameEn = "Srinivasa Ramanujan",
            nameTa = "ஸ்ரீனிவாச ராமானுஜன்",
            category = StudyCategory.SCIENCE_TECH,
            dob = "1887-12-22",
            tob = "18:00:00",
            city = "Erode",
            lat = 11.3410,
            lon = 77.7172,
            exactUtcOffsetMinutes = 311,
            offsetLabel = "+05:11 LMT",
            ianaTimezone = "Asia/Kolkata",
            noteEn = "Gemini Lagna with Saturn-Rahu in 2nd, Jupiter-Venus in 5th/6th intuition",
            noteTa = "மிதுன லக்னம், கணித மேதைமை & புதன்-குரு யோக அமைப்பு"
        ),
        StudyChartRecord(
            id = "aa_einstein",
            nameEn = "Albert Einstein",
            nameTa = "ஆல்பர்ட் ஐன்ஸ்டீன்",
            category = StudyCategory.SCIENCE_TECH,
            dob = "1879-03-14",
            tob = "11:30:00",
            city = "Ulm",
            lat = 48.4011,
            lon = 9.9876,
            exactUtcOffsetMinutes = 40,
            offsetLabel = "+00:40 LMT",
            ianaTimezone = "Europe/Berlin",
            noteEn = "Gemini Lagna with 10th-house exalted Venus + Neecha Bhanga Mercury & Sun",
            noteTa = "மிதுன லக்னம், 10-இல் உச்ச சுக்கிரன் + நீசபங்க புதன் & சூரியன்"
        ),
        StudyChartRecord(
            id = "aa_marie_curie",
            nameEn = "Marie Curie",
            nameTa = "மேரி கியூரி",
            category = StudyCategory.SCIENCE_TECH,
            dob = "1867-11-07",
            tob = "12:00:00",
            city = "Warsaw",
            lat = 52.2297,
            lon = 21.0122,
            exactUtcOffsetMinutes = 84,
            offsetLabel = "+01:24 LMT",
            ianaTimezone = "Europe/Warsaw",
            noteEn = "Capricorn Lagna with 11th-house Scorpio Mars-Mercury-Venus-Saturn cluster",
            noteTa = "மகர லக்னம், 11-இல் விருச்சிக செவ்வாய்-புதன்-சுக்கிரன்-சனி சேர்க்கை"
        ),
        StudyChartRecord(
            id = "aa_freud",
            nameEn = "Sigmund Freud",
            nameTa = "சிக்மண்ட் ஃப்ராய்ட்",
            category = StudyCategory.SCIENCE_TECH,
            dob = "1856-05-06",
            tob = "18:30:00",
            city = "Pribor",
            lat = 49.6406,
            lon = 18.1450,
            exactUtcOffsetMinutes = 73,
            offsetLabel = "+01:13 LMT",
            ianaTimezone = "Europe/Prague",
            noteEn = "Libra Lagna with exalted Sun in 7th & Moon-Saturn in 9th Gemini",
            noteTa = "துலாம் லக்னம், 7-இல் உச்ச சூரியன் & 9-இல் சந்திரன்-சனி"
        ),
        StudyChartRecord(
            id = "aa_nietzsche",
            nameEn = "Friedrich Nietzsche",
            nameTa = "பிரீட்ரிக் நீட்சே",
            category = StudyCategory.SCIENCE_TECH,
            dob = "1844-10-15",
            tob = "10:00:00",
            city = "Rocken",
            lat = 51.2419,
            lon = 12.1161,
            exactUtcOffsetMinutes = 48,
            offsetLabel = "+00:48 LMT",
            ianaTimezone = "Europe/Berlin",
            noteEn = "Scorpio Lagna with Moon-Rahu in 1st & own-sign Jupiter in 5th Pisces",
            noteTa = "விருச்சிக லக்னத்தில் சந்திரன்-ராகு & 5-இல் ஆட்சி குரு"
        ),
        StudyChartRecord(
            id = "aa_steve_jobs",
            nameEn = "Steve Jobs",
            nameTa = "ஸ்டீவ் ஜாப்ஸ்",
            category = StudyCategory.SCIENCE_TECH,
            dob = "1955-02-24",
            tob = "19:15:00",
            city = "San Francisco",
            lat = 37.7749,
            lon = -122.4194,
            exactUtcOffsetMinutes = -480,
            offsetLabel = "-08:00 PST",
            ianaTimezone = "America/Los_Angeles",
            noteEn = "Leo Lagna with exalted Saturn in 3rd, own-sign Mars in 9th & exalted Jupiter",
            noteTa = "சிம்ம லக்னம், 3-இல் உச்ச சனி, 9-இல் ஆட்சி செவ்வாய் & உச்ச குரு"
        ),
        StudyChartRecord(
            id = "aa_bill_gates",
            nameEn = "Bill Gates",
            nameTa = "பில் கேட்ஸ்",
            category = StudyCategory.SCIENCE_TECH,
            dob = "1955-10-28",
            tob = "22:00:00",
            city = "Seattle",
            lat = 47.6062,
            lon = -122.3321,
            exactUtcOffsetMinutes = -480,
            offsetLabel = "-08:00 PST",
            ianaTimezone = "America/Los_Angeles",
            noteEn = "Gemini Lagna with exalted Mercury in 4th & 5th-house Venus-Saturn-Sun",
            noteTa = "மிதுன லக்னம், 4-இல் உச்ச புதன் & 5-இல் சுக்கிரன்-சனி-சூரியன்"
        ),

        // ---- 4. ICONS & ARTS (8) ----
        StudyChartRecord(
            id = "aa_tagore",
            nameEn = "Rabindranath Tagore",
            nameTa = "ரவீந்திரநாத் தாகூர்",
            category = StudyCategory.ICONS_ARTS,
            dob = "1861-05-07",
            tob = "02:51:00",
            city = "Kolkata",
            lat = 22.5850,
            lon = 88.3594,
            exactUtcOffsetMinutes = 353,
            offsetLabel = "+05:53 LMT",
            ianaTimezone = "Asia/Kolkata",
            noteEn = "Pisces Lagna with Moon in 1st, exalted Sun in 2nd & exalted Jupiter in 5th",
            noteTa = "மீன லக்னத்தில் சந்திரன், 2-இல் உச்ச சூரியன் & 5-இல் உச்ச குரு"
        ),
        StudyChartRecord(
            id = "aa_bruce_lee",
            nameEn = "Bruce Lee",
            nameTa = "புரூஸ் லீ",
            category = StudyCategory.ICONS_ARTS,
            dob = "1940-11-27",
            tob = "07:12:00",
            city = "San Francisco",
            lat = 37.7749,
            lon = -122.4194,
            exactUtcOffsetMinutes = -480,
            offsetLabel = "-08:00 PST",
            ianaTimezone = "America/Los_Angeles",
            noteEn = "Scorpio Lagna with Sun-Mercury in 1st & 12th-house Mars-Venus-Moon",
            noteTa = "விருச்சிக லக்னத்தில் சூரியன்-புதன் & 12-இல் செவ்வாய்-சுக்கிரன்"
        ),
        StudyChartRecord(
            id = "aa_muhammad_ali",
            nameEn = "Muhammad Ali",
            nameTa = "முகமது அலி",
            category = StudyCategory.ICONS_ARTS,
            dob = "1942-01-17",
            tob = "18:35:00",
            city = "Louisville",
            lat = 38.2527,
            lon = -85.7585,
            exactUtcOffsetMinutes = -360,
            offsetLabel = "-06:00 CST",
            ianaTimezone = "America/New_York",
            noteEn = "Cancer Lagna with 10th-house own-sign Mars + Saturn & 7th-house Sun-Moon",
            noteTa = "கடக லக்னம், 10-இல் ஆட்சி செவ்வாய் + சனி & 7-இல் சூரியன்-சந்திரன்"
        ),
        StudyChartRecord(
            id = "aa_picasso",
            nameEn = "Pablo Picasso",
            nameTa = "பாப்லோ பிகாசோ",
            category = StudyCategory.ICONS_ARTS,
            dob = "1881-10-25",
            tob = "23:15:00",
            city = "Malaga",
            lat = 36.7213,
            lon = -4.4214,
            exactUtcOffsetMinutes = -18,
            offsetLabel = "-00:18 LMT",
            ianaTimezone = "Europe/Madrid",
            noteEn = "Cancer Lagna with 10th-house Jupiter-Saturn & 4th-house Sun-Mercury",
            noteTa = "கடக லக்னம், 10-இல் குரு-சனி சேர்க்கை & 4-இல் சூரியன்-புதன்"
        ),
        StudyChartRecord(
            id = "aa_van_gogh",
            nameEn = "Vincent van Gogh",
            nameTa = "வின்சென்ட் வான் கோ",
            category = StudyCategory.ICONS_ARTS,
            dob = "1853-03-30",
            tob = "11:00:00",
            city = "Zundert",
            lat = 51.4719,
            lon = 4.6611,
            exactUtcOffsetMinutes = 19,
            offsetLabel = "+00:19 LMT",
            ianaTimezone = "Europe/Amsterdam",
            noteEn = "Gemini Lagna with 10th-house Pisces Sun-Mars-Venus & own-sign Jupiter in 7th",
            noteTa = "மிதுன லக்னம், 10-இல் சூரியன்-செவ்வாய்-சுக்கிரன் & 7-இல் ஆட்சி குரு"
        ),
        StudyChartRecord(
            id = "aa_elvis",
            nameEn = "Elvis Presley",
            nameTa = "எல்விஸ் பிரெஸ்லி",
            category = StudyCategory.ICONS_ARTS,
            dob = "1935-01-08",
            tob = "04:35:00",
            city = "Tupelo MS",
            lat = 34.2576,
            lon = -88.7034,
            exactUtcOffsetMinutes = -360,
            offsetLabel = "-06:00 CST",
            ianaTimezone = "America/Chicago",
            noteEn = "Scorpio Lagna with 3rd-house Capricorn Venus-Mercury-Rahu & Saturn in 4th",
            noteTa = "விருச்சிக லக்னம், 3-இல் சுக்கிரன்-புதன்-ராகு & 4-இல் சனி"
        ),
        StudyChartRecord(
            id = "aa_marilyn_monroe",
            nameEn = "Marilyn Monroe",
            nameTa = "மரில்லின் மன்றோ",
            category = StudyCategory.ICONS_ARTS,
            dob = "1926-06-01",
            tob = "09:30:00",
            city = "Los Angeles",
            lat = 34.0522,
            lon = -118.2437,
            exactUtcOffsetMinutes = -480,
            offsetLabel = "-08:00 PST",
            ianaTimezone = "America/Los_Angeles",
            noteEn = "Cancer Lagna with Saturn in 4th, Mars in 8th & Moon-Jupiter in 7th/8th",
            noteTa = "கடக லக்னம், 4-இல் உச்ச சனி & சுக்கிரன் 10-ஆம் வீட்டு கலை யோகம்"
        ),
        StudyChartRecord(
            id = "aa_prince",
            nameEn = "Prince",
            nameTa = "பிரின்ஸ்",
            category = StudyCategory.ICONS_ARTS,
            dob = "1958-06-07",
            tob = "18:17:00",
            city = "Minneapolis",
            lat = 44.9778,
            lon = -93.2650,
            exactUtcOffsetMinutes = -300,
            offsetLabel = "-05:00 CDT",
            ianaTimezone = "America/Chicago",
            noteEn = "Scorpio Lagna with Saturn in 1st, exalted Sun-Mercury in 7th/8th & Venus in 6th",
            noteTa = "விருச்சிக லக்னத்தில் சனி & 7/8-இல் சூரியன்-புதன் இசை யோகம்"
        )
    )

    /**
     * Pre-computes structural D1 previews (Lagna, Moon Rasi & Star, Lagna Occupants + Parashari
     * Drishti Influences, and pre-built lowercase search index) for all 36 AA charts using exact LMT/historical offsets.
     */
    fun computeAllCards(
        ayanamsaType: AyanamsaType,
        nodeType: NodeType
    ): List<ComputedStudyChartCard> {
        val out = ArrayList<ComputedStudyChartCard>(ALL_RECORDS.size)
        for (rec in ALL_RECORDS) {
            val dt = rec.toLocalDateTimeParts()
            val epochMs = LocationAndTimezoneService.localToEpochMillis(dt, rec.exactUtcOffsetMinutes)
            val chart = EphemerisEngine.calculateChart(
                epochMillis = epochMs,
                latDeg = rec.lat,
                lonDeg = rec.lon,
                ayanamsaType = ayanamsaType,
                nodeType = nodeType
            )
            val lagna = chart.lagna
            val moon = chart.moon
            val lagnaRasiIdx = lagna.rasiIndex

            val occupants = ArrayList<Graha>(4)
            val aspectors = ArrayList<Graha>(4)
            for (g in Graha.NINE_GRAHAS) {
                val p = chart.byGraha[g] ?: continue
                if (p.rasiIndex == lagnaRasiIdx) {
                    occupants += g
                } else if (g.isPhysicalDrishti) {
                    val targets = VargaAndDignityEngine.aspectedRasis(g, p.rasiIndex)
                    if (lagnaRasiIdx in targets) {
                        aspectors += g
                    }
                }
            }

            val infEnParts = ArrayList<String>(2)
            val infTaParts = ArrayList<String>(2)
            if (occupants.isNotEmpty()) {
                infEnParts += "In 1st: ${occupants.joinToString(", ") { it.enName }}"
                infTaParts += "1-இல்: ${occupants.joinToString(", ") { it.taName }}"
            }
            if (aspectors.isNotEmpty()) {
                infEnParts += "Aspect: ${aspectors.joinToString(", ") { it.enName }}"
                infTaParts += "பார்வை: ${aspectors.joinToString(", ") { it.taName }}"
            }
            val lagnaInfEn = if (infEnParts.isEmpty()) "Unaspected 1st House" else infEnParts.joinToString(" • ")
            val lagnaInfTa = if (infTaParts.isEmpty()) "கிரக பார்வையற்ற 1-ஆம் வீடு" else infTaParts.joinToString(" • ")

            val searchBlob = buildString(180) {
                append(rec.nameEn).append(' ')
                append(rec.nameTa).append(' ')
                append(rec.city).append(' ')
                append(rec.category.enLabel).append(' ')
                append(rec.category.taLabel).append(' ')
                append(lagna.rasi.enName).append(' ')
                append(lagna.rasi.taName).append(' ')
                append(moon.rasi.enName).append(' ')
                append(moon.rasi.taName).append(' ')
                append(moon.nakshatra.enName).append(' ')
                append(moon.nakshatra.taName).append(' ')
                append(lagnaInfEn).append(' ')
                append(lagnaInfTa).append(' ')
                append(rec.noteEn).append(' ')
                append(rec.noteTa)
            }.lowercase(Locale.ROOT)

            out += ComputedStudyChartCard(
                record = rec,
                lagnaRasiIndex = lagnaRasiIdx,
                lagnaRasi = lagna.rasi,
                lagnaDegText = lagna.formatCompactDeg(),
                moonRasi = moon.rasi,
                moonNakshatra = moon.nakshatra,
                moonPada = moon.pada,
                lagnaInfluencesEn = lagnaInfEn,
                lagnaInfluencesTa = lagnaInfTa,
                searchIndexLower = searchBlob
            )
        }
        return out
    }
}
