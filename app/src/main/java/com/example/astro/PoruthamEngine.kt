package com.example.astro

import androidx.compose.runtime.Immutable
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

enum class PoruthamStatus(
    val enLabel: String,
    val taLabel: String,
    val colorHex: Long
) {
    HARMONIOUS("Harmonious", "இணக்கம்", 0xFF10B981),
    CAUTION("Moderate Caution", "கவனம்", 0xFFF59E0B),
    CLASH("Clash Detected", "மோதல்", 0xFFEF4444);

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.TA) taLabel else enLabel
}

enum class DashaFavorabilityTier(
    val enLabel: String,
    val taLabel: String,
    val colorHex: Long
) {
    FAVORABLE("Favorable", "சாதகம்", 0xFF10B981),
    MIXED("Mixed", "மத்திமம்", 0xFFF59E0B),
    UNFAVORABLE("Challenging", "பாதகம் / சவால்", 0xFFEF4444);

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.TA) taLabel else enLabel
}

enum class ParallelSegmentStatus(
    val enLabel: String,
    val taLabel: String,
    val colorHex: Long
) {
    BOTH_FAVORABLE("Mutual Favorable", "இருவருக்கும் சாதகம்", 0xFF10B981),
    HARMONIOUS_MIXED("Balanced / Moderate", "சமநிலை / மத்திமம்", 0xFF3B82F6),
    ASYMMETRIC_CLASH("Asymmetric Dasha Clash", "எதிர்மறை தசா மோதல்", 0xFFF59E0B),
    DOUBLE_CHALLENGING("Double Challenging", "இருவருக்கும் சவால் காலம்", 0xFFEF4444);

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.TA) taLabel else enLabel
}

enum class DashaSandhiSeverity(
    val enLabel: String,
    val taLabel: String,
    val colorHex: Long
) {
    SEVERE("Severe (< 6 mos)", "கடுமையான தசா சந்தி (< 6 மா)", 0xFFEF4444),
    MODERATE("Moderate (6–12 mos)", "மிதமான தசா சந்தி (6–12 மா)", 0xFFF59E0B);

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.TA) taLabel else enLabel
}

@Immutable
data class LagnaSignature(
    val lagnaRasi: RasiInfo,
    val lagnaDegText: String,
    val lagnaLord: Graha,
    val lagnaLordHouse: Int,
    val lagnaLordDignity: Dignity,
    val moonRasi: RasiInfo,
    val moonNakshatra: NakshatraInfo,
    val moonPada: Int,
    val occupants: List<Graha>,
    val aspectingPlanets: List<Graha>,
    val directInfluences: Set<Graha>,
    val temperamentEn: String,
    val temperamentTa: String
) {
    fun temperament(lang: AppLanguage): String = if (lang == AppLanguage.TA) temperamentTa else temperamentEn
}

@Immutable
data class AspectClashEvaluation(
    val id: String,
    val titleEn: String,
    val titleTa: String,
    val status: PoruthamStatus,
    val detailEn: String,
    val detailTa: String
) {
    fun title(lang: AppLanguage): String = if (lang == AppLanguage.TA) titleTa else titleEn
    fun detail(lang: AppLanguage): String = if (lang == AppLanguage.TA) detailTa else detailEn
}

@Immutable
data class RatedMahadasha(
    val node: DashaNode,
    val tier: DashaFavorabilityTier,
    val ruledHouses: List<Int>,
    val placedHouse: Int,
    val dignity: Dignity,
    val reasonEn: String,
    val reasonTa: String
) {
    fun reason(lang: AppLanguage): String = if (lang == AppLanguage.TA) reasonTa else reasonEn
}

@Immutable
data class ParallelTimelineSegment(
    val id: String,
    val startMillis: Long,
    val endMillis: Long,
    val startYearLabel: String,
    val endYearLabel: String,
    val durationYears: Double,
    val widthFraction: Float,
    val brideLord: Graha,
    val brideTier: DashaFavorabilityTier,
    val groomLord: Graha,
    val groomTier: DashaFavorabilityTier,
    val status: ParallelSegmentStatus
)

@Immutable
data class FlaggedDashaWindow(
    val id: String,
    val spanLabel: String,
    val durationYearsTextEn: String,
    val durationYearsTextTa: String,
    val brideLord: Graha,
    val brideTier: DashaFavorabilityTier,
    val groomLord: Graha,
    val groomTier: DashaFavorabilityTier,
    val summaryEn: String,
    val summaryTa: String
) {
    fun duration(lang: AppLanguage): String = if (lang == AppLanguage.TA) durationYearsTextTa else durationYearsTextEn
    fun summary(lang: AppLanguage): String = if (lang == AppLanguage.TA) summaryTa else summaryEn
}

@Immutable
data class DashaSandhiOverlap(
    val id: String,
    val severity: DashaSandhiSeverity,
    val gapMonths: Double,
    val gapLabelEn: String,
    val gapLabelTa: String,
    val brideTransitionDate: String,
    val brideFromLord: Graha,
    val brideToLord: Graha,
    val groomTransitionDate: String,
    val groomFromLord: Graha,
    val groomToLord: Graha
) {
    fun gapLabel(lang: AppLanguage): String = if (lang == AppLanguage.TA) gapLabelTa else gapLabelEn
}

@Immutable
data class ActiveDashaBrief(
    val mahaLord: Graha,
    val mahaTier: DashaFavorabilityTier,
    val bhuktiLord: Graha,
    val reasonEn: String,
    val reasonTa: String
) {
    fun reason(lang: AppLanguage): String = if (lang == AppLanguage.TA) reasonTa else reasonEn
}

@Immutable
data class PoruthamAnalysis(
    val matchStartYear: Int,
    val matchEndYear: Int,
    val brideSignature: LagnaSignature,
    val groomSignature: LagnaSignature,
    val lagnaAxisLabelEn: String,
    val lagnaAxisLabelTa: String,
    val lordFriendship: VargaAndDignityEngine.MutualFriendship,
    val clashChecks: List<AspectClashEvaluation>,
    val lagnaHarmonyStatus: PoruthamStatus,
    val harmoniousCheckCount: Int,
    val clashCount: Int,
    val cautionCount: Int,
    val brideActiveDasha: ActiveDashaBrief?,
    val groomActiveDasha: ActiveDashaBrief?,
    val brideTimeline: List<ParallelTimelineSegment>,
    val timelineSegments: List<ParallelTimelineSegment>,
    val asymmetricClashes: List<FlaggedDashaWindow>,
    val doubleChallengingWindows: List<FlaggedDashaWindow>,
    val dashaSandhiOverlaps: List<DashaSandhiOverlap>,
    val dashaAlignmentPercent: Int,
    val sandhiStatus: PoruthamStatus,
    val overallStatus: PoruthamStatus,
    val overallHeadlineEn: String,
    val overallHeadlineTa: String
) {
    fun lagnaAxisLabel(lang: AppLanguage): String = if (lang == AppLanguage.TA) lagnaAxisLabelTa else lagnaAxisLabelEn
    fun overallHeadline(lang: AppLanguage): String = if (lang == AppLanguage.TA) overallHeadlineTa else overallHeadlineEn
}

/**
 * Pure Kotlin Structural Lagna Character, Aspect Clash & 30-Year Parallel Dasha Synchronization Engine.
 * Zero Pathu-Porutham heuristics: strictly driven by exact D1 Lagna, Parashari Graha Drishti,
 * functional lordship per Lagna, and Vimshottari Mahadasha/Bhukti timestamps.
 */
object PoruthamEngine {

    private const val MS_PER_MONTH = 30.436875 * VimshottariDashaEngine.MS_PER_DAY

    private val monthYearFmt = ThreadLocal.withInitial {
        SimpleDateFormat("MMM yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }

    fun analyze(
        brideChart: ChartCalculation,
        brideDashaTree: VimshottariTree,
        groomChart: ChartCalculation,
        groomDashaTree: VimshottariTree,
        matchStartYear: Int,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): PoruthamAnalysis {
        val brideSig = buildLagnaSignature(brideChart)
        val groomSig = buildLagnaSignature(groomChart)

        val houseOffset = ((groomSig.lagnaRasi.index - brideSig.lagnaRasi.index + 12) % 12) + 1
        val (axisEn, axisTa) = describeLagnaAxis(houseOffset)
        val lordFriendship = VargaAndDignityEngine.mutualNaturalRelationship(
            brideSig.lagnaLord,
            groomSig.lagnaLord
        )

        val checks = evaluateAllSevenChecks(
            brideSig = brideSig,
            groomSig = groomSig,
            houseOffset = houseOffset,
            axisEn = axisEn,
            axisTa = axisTa,
            lordFriendship = lordFriendship
        )

        val clashCount = checks.count { it.status == PoruthamStatus.CLASH }
        val cautionCount = checks.count { it.status == PoruthamStatus.CAUTION }
        val harmoniousCount = checks.count { it.status == PoruthamStatus.HARMONIOUS }
        val lagnaHarmonyStatus = when {
            clashCount >= 2 -> PoruthamStatus.CLASH
            clashCount == 1 || cautionCount >= 2 -> PoruthamStatus.CAUTION
            else -> PoruthamStatus.HARMONIOUS
        }

        // Per-Lagna Mahadasha ratings for both charts
        val brideRatedMap = brideDashaTree.mahadashas.associate { node ->
            node.id to rateMahadashaForLagna(node, brideChart)
        }
        val groomRatedMap = groomDashaTree.mahadashas.associate { node ->
            node.id to rateMahadashaForLagna(node, groomChart)
        }

        // Current active Mahadasha + Bhukti brief for both
        val brideActive = buildActiveDashaBrief(brideDashaTree, brideRatedMap, nowEpochMillis)
        val groomActive = buildActiveDashaBrief(groomDashaTree, groomRatedMap, nowEpochMillis)

        // 30-Year Parallel Timeline Window
        val safeStartYear = matchStartYear.coerceIn(1900, 2100)
        val safeEndYear = safeStartYear + 30
        val windowStartMs = utcYearStartMillis(safeStartYear)
        val windowEndMs = utcYearStartMillis(safeEndYear)

        val segments = buildParallelSegments(
            windowStartMs = windowStartMs,
            windowEndMs = windowEndMs,
            brideTree = brideDashaTree,
            brideRated = brideRatedMap,
            groomTree = groomDashaTree,
            groomRated = groomRatedMap
        )

        val asymmetric = extractFlaggedWindows(
            segments = segments,
            predicate = { it.status == ParallelSegmentStatus.ASYMMETRIC_CLASH },
            isAsymmetric = true
        )
        val doubleChallenging = extractFlaggedWindows(
            segments = segments,
            predicate = { it.status == ParallelSegmentStatus.DOUBLE_CHALLENGING },
            isAsymmetric = false
        )

        val sandhiOverlaps = detectDashaSandhiOverlaps(
            windowStartMs = windowStartMs,
            windowEndMs = windowEndMs,
            brideTree = brideDashaTree,
            groomTree = groomDashaTree
        )

        val sandhiStatus = when {
            sandhiOverlaps.any { it.severity == DashaSandhiSeverity.SEVERE } -> PoruthamStatus.CLASH
            sandhiOverlaps.isNotEmpty() -> PoruthamStatus.CAUTION
            else -> PoruthamStatus.HARMONIOUS
        }

        // Weighted Dasha Alignment % across covered 30-year span
        val totalCoveredMs = segments.sumOf { (it.endMillis - it.startMillis).coerceAtLeast(0L) }
        val alignmentPercent = if (totalCoveredMs <= 0L) {
            100
        } else {
            var weighted = 0.0
            for (seg in segments) {
                val dur = (seg.endMillis - seg.startMillis).coerceAtLeast(0L).toDouble()
                val weight = when (seg.status) {
                    ParallelSegmentStatus.BOTH_FAVORABLE -> 1.0
                    ParallelSegmentStatus.HARMONIOUS_MIXED -> 0.75
                    ParallelSegmentStatus.ASYMMETRIC_CLASH -> 0.25
                    ParallelSegmentStatus.DOUBLE_CHALLENGING -> 0.0
                }
                weighted += dur * weight
            }
            ((weighted / totalCoveredMs.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        }

        val overallStatus = when {
            clashCount >= 3 || (lagnaHarmonyStatus == PoruthamStatus.CLASH && alignmentPercent < 50) ->
                PoruthamStatus.CLASH
            clashCount >= 1 || sandhiStatus == PoruthamStatus.CLASH || alignmentPercent < 62 ->
                PoruthamStatus.CAUTION
            else -> PoruthamStatus.HARMONIOUS
        }

        val (headlineEn, headlineTa) = when (overallStatus) {
            PoruthamStatus.HARMONIOUS ->
                "Strong Structural & Dasha Alignment" to "சிறப்பான லக்ன & தசா ஒத்திசைவு"
            PoruthamStatus.CAUTION ->
                "Moderate Alignment — Mindful Friction Zones" to "மத்திம பொருத்தம் — கவனிக்க வேண்டிய பகுதிகள்"
            PoruthamStatus.CLASH ->
                "Significant Lagna / Dasha Friction Detected" to "முக்கிய லக்ன / தசா மோதல்கள் உள்ளன"
        }

        return PoruthamAnalysis(
            matchStartYear = safeStartYear,
            matchEndYear = safeEndYear,
            brideSignature = brideSig,
            groomSignature = groomSig,
            lagnaAxisLabelEn = axisEn,
            lagnaAxisLabelTa = axisTa,
            lordFriendship = lordFriendship,
            clashChecks = checks,
            lagnaHarmonyStatus = lagnaHarmonyStatus,
            harmoniousCheckCount = harmoniousCount,
            clashCount = clashCount,
            cautionCount = cautionCount,
            brideActiveDasha = brideActive,
            groomActiveDasha = groomActive,
            brideTimeline = segments,
            timelineSegments = segments,
            asymmetricClashes = asymmetric,
            doubleChallengingWindows = doubleChallenging,
            dashaSandhiOverlaps = sandhiOverlaps,
            dashaAlignmentPercent = alignmentPercent,
            sandhiStatus = sandhiStatus,
            overallStatus = overallStatus,
            overallHeadlineEn = headlineEn,
            overallHeadlineTa = headlineTa
        )
    }

    fun buildLagnaSignature(chart: ChartCalculation): LagnaSignature {
        val lagnaPos = chart.lagna
        val lagnaRasi = lagnaPos.rasi
        val lagnaLord = lagnaRasi.lord
        val lordPos = chart.byGraha.getValue(lagnaLord)
        val lordHouse = ((lordPos.rasiIndex - lagnaRasi.index + 12) % 12) + 1

        val occupants = ArrayList<Graha>()
        val aspecting = ArrayList<Graha>()
        for (g in Graha.NINE_GRAHAS) {
            val pos = chart.byGraha[g] ?: continue
            if (pos.rasiIndex == lagnaRasi.index) {
                occupants += g
            } else if (g.isPhysicalDrishti && lagnaRasi.index in VargaAndDignityEngine.aspectedRasis(g, pos.rasiIndex)) {
                aspecting += g
            }
        }

        val direct = LinkedHashSet<Graha>(occupants.size + aspecting.size)
        direct.addAll(occupants)
        direct.addAll(aspecting)

        val (tempEn, tempTa) = classifyTemperament(direct, lagnaLord)
        val moon = chart.moon
        return LagnaSignature(
            lagnaRasi = lagnaRasi,
            lagnaDegText = lagnaPos.formatCompactDeg(),
            lagnaLord = lagnaLord,
            lagnaLordHouse = lordHouse,
            lagnaLordDignity = lordPos.dignity,
            moonRasi = moon.rasi,
            moonNakshatra = moon.nakshatra,
            moonPada = moon.pada,
            occupants = occupants,
            aspectingPlanets = aspecting,
            directInfluences = direct,
            temperamentEn = tempEn,
            temperamentTa = tempTa
        )
    }

    private fun classifyTemperament(influences: Set<Graha>, lagnaLord: Graha): Pair<String, String> {
        val primary = if (influences.isNotEmpty()) influences else setOf(lagnaLord)
        return when {
            Graha.JUPITER in primary && Graha.SATURN !in primary && Graha.RAHU !in primary ->
                "Dharmic & Expansive" to "தர்ம & விரிந்த மனப்பான்மை"
            Graha.SATURN in primary && Graha.MARS !in primary ->
                "Disciplined & Cautious" to "ஒழுக்கம் & நிதானம்"
            Graha.MARS in primary ->
                "Fiery & Action-Driven" to "வேகம் & துடிப்பு"
            Graha.RAHU in primary ->
                "Intense & Unconventional" to "தீவிர & புதுமை நாட்டம்"
            Graha.KETU in primary ->
                "Detached & Introspective" to "பற்றற்ற & ஆழ்ந்த சிந்தனை"
            Graha.SUN in primary ->
                "Authoritative & Proud" to "தலைமை & தன்னம்பிக்கை"
            Graha.VENUS in primary || Graha.MOON in primary ->
                "Gentle & Relationship-Focused" to "மென்மை & அன்பு நிறைந்தவர்"
            else ->
                "Analytical & Communicative" to "பகுப்பாய்வு & தொடர்பாடல்"
        }
    }

    private fun describeLagnaAxis(houseOffset: Int): Pair<String, String> = when (houseOffset) {
        1 -> "1/1 Same Lagna" to "1/1 ஒரே லக்னம்"
        7 -> "1/7 Mutual Kendra" to "1/7 சமசப்தம லக்னம்"
        5, 9 -> "5/9 Trikona Axis" to "5/9 திரிகோண லக்னம்"
        3, 11 -> "3/11 Growth Axis" to "3/11 லாப திரிகோணம்"
        4, 10 -> "4/10 Kendra Axis" to "4/10 கேந்திர லக்னம்"
        6, 8 -> "6/8 Shashtashtakam" to "6/8 சஷ்டாஷ்டகம்"
        else -> "2/12 Dwirdwadasam" to "2/12 துவிர் துவாதசம்"
    }

    private fun evaluateAllSevenChecks(
        brideSig: LagnaSignature,
        groomSig: LagnaSignature,
        houseOffset: Int,
        axisEn: String,
        axisTa: String,
        lordFriendship: VargaAndDignityEngine.MutualFriendship
    ): List<AspectClashEvaluation> {
        // Primary direct influences on Lagna (occupants + exact Parashari Drishti);
        // fallback to Lagna Lord only if a Lagna has zero occupants and zero aspects.
        val infA = brideSig.directInfluences.ifEmpty { setOf(brideSig.lagnaLord) }
        val infB = groomSig.directInfluences.ifEmpty { setOf(groomSig.lagnaLord) }

        fun sourceTag(sig: LagnaSignature, graha: Graha, lang: AppLanguage): String = when {
            graha in sig.occupants -> if (lang == AppLanguage.TA) "${graha.taName} (லக்னத்தில்)" else "${graha.enName} in Lagna"
            graha in sig.aspectingPlanets -> if (lang == AppLanguage.TA) "${graha.taName} (லக்னப் பார்வை)" else "${graha.enName} aspecting Lagna"
            else -> if (lang == AppLanguage.TA) "${graha.taName} (லக்னாதிபதி)" else "${graha.enName} as Lagna Lord"
        }

        val list = ArrayList<AspectClashEvaluation>(7)

        // 1. Guru vs. Sani / Rahu on Lagna
        val guruA = Graha.JUPITER in infA
        val guruB = Graha.JUPITER in infB
        val heavyA = Graha.SATURN in infA || Graha.RAHU in infA
        val heavyB = Graha.SATURN in infB || Graha.RAHU in infB
        val rule1 = if ((guruA && heavyB) || (guruB && heavyA)) {
            val sharedGuru = guruA && guruB
            val heavyGraha = if (guruA && heavyB) {
                if (Graha.SATURN in infB) Graha.SATURN else Graha.RAHU
            } else {
                if (Graha.SATURN in infA) Graha.SATURN else Graha.RAHU
            }
            val enSide = if (guruA && heavyB) {
                "Bride has ${sourceTag(brideSig, Graha.JUPITER, AppLanguage.EN)} vs. Groom has ${sourceTag(groomSig, heavyGraha, AppLanguage.EN)}."
            } else {
                "Groom has ${sourceTag(groomSig, Graha.JUPITER, AppLanguage.EN)} vs. Bride has ${sourceTag(brideSig, heavyGraha, AppLanguage.EN)}."
            }
            val taSide = if (guruA && heavyB) {
                "பெண்ணுக்கு ${sourceTag(brideSig, Graha.JUPITER, AppLanguage.TA)}, ஆணுக்கு ${sourceTag(groomSig, heavyGraha, AppLanguage.TA)}."
            } else {
                "ஆணுக்கு ${sourceTag(groomSig, Graha.JUPITER, AppLanguage.TA)}, பெண்ணுக்கு ${sourceTag(brideSig, heavyGraha, AppLanguage.TA)}."
            }
            AspectClashEvaluation(
                id = "clash_guru_sani_rahu",
                titleEn = "Guru vs. Sani / Rahu on Lagna",
                titleTa = "குரு vs சனி / ராகு லக்ன மோதல்",
                status = if (sharedGuru) PoruthamStatus.CAUTION else PoruthamStatus.CLASH,
                detailEn = "$enSide Expansive, optimistic Dharmic outlook can clash with restrictive, skeptical, or unconventional heaviness.",
                detailTa = "$taSide விரிந்த தர்ம சிந்தனைக்கும் கடுமையான அல்லது மாறுபட்ட அணுகுமுறைக்கும் கருத்து வேறுபாடு எழலாம்."
            )
        } else {
            AspectClashEvaluation(
                id = "clash_guru_sani_rahu",
                titleEn = "Guru vs. Sani / Rahu on Lagna",
                titleTa = "குரு vs சனி / ராகு லக்ன மோதல்",
                status = PoruthamStatus.HARMONIOUS,
                detailEn = "No opposing Jupiter vs. Saturn/Rahu philosophical friction on the two Lagnas.",
                detailTa = "இரு லக்னங்களிலும் குரு–சனி/ராகு எதிர்மறை மோதல் இல்லை."
            )
        }
        list += rule1

        // 2. Mars vs. Sani on Lagna (Agni–Manda Clash)
        val marsA = Graha.MARS in infA
        val marsB = Graha.MARS in infB
        val satA = Graha.SATURN in infA
        val satB = Graha.SATURN in infB
        val rule2 = if ((marsA && satB) || (marsB && satA)) {
            val enSide = if (marsA && satB) {
                "Bride has ${sourceTag(brideSig, Graha.MARS, AppLanguage.EN)} vs. Groom has ${sourceTag(groomSig, Graha.SATURN, AppLanguage.EN)}."
            } else {
                "Groom has ${sourceTag(groomSig, Graha.MARS, AppLanguage.EN)} vs. Bride has ${sourceTag(brideSig, Graha.SATURN, AppLanguage.EN)}."
            }
            val taSide = if (marsA && satB) {
                "பெண்ணுக்கு ${sourceTag(brideSig, Graha.MARS, AppLanguage.TA)}, ஆணுக்கு ${sourceTag(groomSig, Graha.SATURN, AppLanguage.TA)}."
            } else {
                "ஆணுக்கு ${sourceTag(groomSig, Graha.MARS, AppLanguage.TA)}, பெண்ணுக்கு ${sourceTag(brideSig, Graha.SATURN, AppLanguage.TA)}."
            }
            AspectClashEvaluation(
                id = "clash_mars_sani",
                titleEn = "Mars vs. Sani (Agni–Manda Clash)",
                titleTa = "செவ்வாய் vs சனி (அக்னி–மந்த மோதல்)",
                status = PoruthamStatus.CLASH,
                detailEn = "$enSide Impulsive, fiery Martian urgency collides with slow, methodical Saturnine resistance.",
                detailTa = "$taSide வேகமான செவ்வாய் செயல்பாடும் நிதானமான சனி அணுகுமுறையும் முரண்படலாம்."
            )
        } else {
            AspectClashEvaluation(
                id = "clash_mars_sani",
                titleEn = "Mars vs. Sani (Agni–Manda Clash)",
                titleTa = "செவ்வாய் vs சனி (அக்னி–மந்த மோதல்)",
                status = PoruthamStatus.HARMONIOUS,
                detailEn = "No Agni–Manda (Mars vs. Saturn) pacing collision across the Lagnas.",
                detailTa = "லக்னங்களில் செவ்வாய்–சனி வேக முரண்பாடு இல்லை."
            )
        }
        list += rule2

        // 3. Mars / Rahu vs. Soft Moon / Venus on Lagna
        val intenseA = Graha.MARS in infA || Graha.RAHU in infA
        val intenseB = Graha.MARS in infB || Graha.RAHU in infB
        val softA = Graha.MOON in infA || Graha.VENUS in infA
        val softB = Graha.MOON in infB || Graha.VENUS in infB
        val rule3 = if ((intenseA && softB) || (intenseB && softA)) {
            val brideIntense = intenseA && softB
            val intG = if (brideIntense) (if (Graha.MARS in infA) Graha.MARS else Graha.RAHU)
            else (if (Graha.MARS in infB) Graha.MARS else Graha.RAHU)
            val softG = if (brideIntense) (if (Graha.MOON in infB) Graha.MOON else Graha.VENUS)
            else (if (Graha.MOON in infA) Graha.MOON else Graha.VENUS)
            val unshieldedSoft = if (brideIntense) !intenseB && !satB else !intenseA && !satA
            val enSide = if (brideIntense) {
                "Bride has ${sourceTag(brideSig, intG, AppLanguage.EN)} vs. Groom has ${sourceTag(groomSig, softG, AppLanguage.EN)}."
            } else {
                "Groom has ${sourceTag(groomSig, intG, AppLanguage.EN)} vs. Bride has ${sourceTag(brideSig, softG, AppLanguage.EN)}."
            }
            val taSide = if (brideIntense) {
                "பெண்ணுக்கு ${sourceTag(brideSig, intG, AppLanguage.TA)}, ஆணுக்கு ${sourceTag(groomSig, softG, AppLanguage.TA)}."
            } else {
                "ஆணுக்கு ${sourceTag(groomSig, intG, AppLanguage.TA)}, பெண்ணுக்கு ${sourceTag(brideSig, softG, AppLanguage.TA)}."
            }
            AspectClashEvaluation(
                id = "clash_mars_rahu_soft",
                titleEn = "Mars / Rahu vs. Moon / Venus",
                titleTa = "செவ்வாய் / ராகு vs சந்திரன் / சுக்கிரன்",
                status = if (unshieldedSoft) PoruthamStatus.CLASH else PoruthamStatus.CAUTION,
                detailEn = "$enSide Intense or dominant energy can overwhelm a gentle, sensitive emotional temperament.",
                detailTa = "$taSide தீவிர ஆற்றல் மென்மையான உணர்ச்சிப் போக்கை அழுத்தக்கூடும்."
            )
        } else {
            AspectClashEvaluation(
                id = "clash_mars_rahu_soft",
                titleEn = "Mars / Rahu vs. Moon / Venus",
                titleTa = "செவ்வாய் / ராகு vs சந்திரன் / சுக்கிரன்",
                status = PoruthamStatus.HARMONIOUS,
                detailEn = "Emotional sensitivity and assertive intensity are balanced across both Lagnas.",
                detailTa = "மென்மையும் தீவிர ஆற்றலும் இரு லக்னங்களிலும் சமநிலையில் உள்ளன."
            )
        }
        list += rule3

        // 4. Sun vs. Sani / Rahu on Lagna (Authority–Defiance Clash)
        val sunA = Graha.SUN in infA
        val sunB = Graha.SUN in infB
        val rule4 = if ((sunA && heavyB) || (sunB && heavyA)) {
            val brideSun = sunA && heavyB
            val heavyG = if (brideSun) (if (Graha.SATURN in infB) Graha.SATURN else Graha.RAHU)
            else (if (Graha.SATURN in infA) Graha.SATURN else Graha.RAHU)
            val enSide = if (brideSun) {
                "Bride has ${sourceTag(brideSig, Graha.SUN, AppLanguage.EN)} vs. Groom has ${sourceTag(groomSig, heavyG, AppLanguage.EN)}."
            } else {
                "Groom has ${sourceTag(groomSig, Graha.SUN, AppLanguage.EN)} vs. Bride has ${sourceTag(brideSig, heavyG, AppLanguage.EN)}."
            }
            val taSide = if (brideSun) {
                "பெண்ணுக்கு ${sourceTag(brideSig, Graha.SUN, AppLanguage.TA)}, ஆணுக்கு ${sourceTag(groomSig, heavyG, AppLanguage.TA)}."
            } else {
                "ஆணுக்கு ${sourceTag(groomSig, Graha.SUN, AppLanguage.TA)}, பெண்ணுக்கு ${sourceTag(brideSig, heavyG, AppLanguage.TA)}."
            }
            AspectClashEvaluation(
                id = "clash_sun_sani_rahu",
                titleEn = "Sun vs. Sani / Rahu (Authority–Defiance)",
                titleTa = "சூரியன் vs சனி / ராகு (அதிகார மோதல்)",
                status = PoruthamStatus.CLASH,
                detailEn = "$enSide Strong solar pride and leadership can collide with Saturn/Rahu defiance or skepticism.",
                detailTa = "$taSide சூரியனின் ஆளுமை மற்றும் தன்மானம் சனி/ராகுவின் எதிர்ப்புணர்வுடன் மோதலாம்."
            )
        } else {
            AspectClashEvaluation(
                id = "clash_sun_sani_rahu",
                titleEn = "Sun vs. Sani / Rahu (Authority–Defiance)",
                titleTa = "சூரியன் vs சனி / ராகு (அதிகார மோதல்)",
                status = PoruthamStatus.HARMONIOUS,
                detailEn = "No Sun vs. Saturn/Rahu ego or authority clash on the Lagnas.",
                detailTa = "லக்னங்களில் சூரியன்–சனி/ராகு அதிகார முரண்பாடு இல்லை."
            )
        }
        list += rule4

        // 5. Ketu vs. Venus / Rahu on Lagna (Detachment vs. Desire)
        val ketuA = Graha.KETU in infA
        val ketuB = Graha.KETU in infB
        val desireA = Graha.VENUS in infA || Graha.RAHU in infA
        val desireB = Graha.VENUS in infB || Graha.RAHU in infB
        val rule5 = if ((ketuA && desireB) || (ketuB && desireA)) {
            val brideKetu = ketuA && desireB
            val desG = if (brideKetu) (if (Graha.VENUS in infB) Graha.VENUS else Graha.RAHU)
            else (if (Graha.VENUS in infA) Graha.VENUS else Graha.RAHU)
            val enSide = if (brideKetu) {
                "Bride has ${sourceTag(brideSig, Graha.KETU, AppLanguage.EN)} vs. Groom has ${sourceTag(groomSig, desG, AppLanguage.EN)}."
            } else {
                "Groom has ${sourceTag(groomSig, Graha.KETU, AppLanguage.EN)} vs. Bride has ${sourceTag(brideSig, desG, AppLanguage.EN)}."
            }
            val taSide = if (brideKetu) {
                "பெண்ணுக்கு ${sourceTag(brideSig, Graha.KETU, AppLanguage.TA)}, ஆணுக்கு ${sourceTag(groomSig, desG, AppLanguage.TA)}."
            } else {
                "ஆணுக்கு ${sourceTag(groomSig, Graha.KETU, AppLanguage.TA)}, பெண்ணுக்கு ${sourceTag(brideSig, desG, AppLanguage.TA)}."
            }
            AspectClashEvaluation(
                id = "clash_ketu_venus_rahu",
                titleEn = "Ketu vs. Venus / Rahu (Detachment vs. Desire)",
                titleTa = "கேது vs சுக்கிரன் / ராகு (பற்றின்மை vs ஆசை)",
                status = PoruthamStatus.CLASH,
                detailEn = "$enSide Inward ascetic detachment can clash with strong romantic, sensory, or worldly desire.",
                detailTa = "$taSide உள்முக பற்றற்ற தன்மையும் உலகியல்/காதல் நாட்டமும் முரண்படலாம்."
            )
        } else {
            AspectClashEvaluation(
                id = "clash_ketu_venus_rahu",
                titleEn = "Ketu vs. Venus / Rahu (Detachment vs. Desire)",
                titleTa = "கேது vs சுக்கிரன் / ராகு (பற்றின்மை vs ஆசை)",
                status = PoruthamStatus.HARMONIOUS,
                detailEn = "No Ketu detachment vs. Venus/Rahu material desire polarity on the Lagnas.",
                detailTa = "லக்னங்களில் கேது–சுக்கிரன்/ராகு பற்றின்மை vs ஆசை மோதல் இல்லை."
            )
        }
        list += rule5

        // 6. Mercury vs. Mars / Ketu on Lagna
        val mercA = Graha.MERCURY in infA
        val mercB = Graha.MERCURY in infB
        val sharpA = Graha.MARS in infA || Graha.KETU in infA
        val sharpB = Graha.MARS in infB || Graha.KETU in infB
        val rule6 = if ((mercA && sharpB) || (mercB && sharpA)) {
            val brideMerc = mercA && sharpB
            val sharpG = if (brideMerc) (if (Graha.MARS in infB) Graha.MARS else Graha.KETU)
            else (if (Graha.MARS in infA) Graha.MARS else Graha.KETU)
            val bothOccupants = if (brideMerc) {
                Graha.MERCURY in brideSig.occupants && sharpG in groomSig.occupants
            } else {
                Graha.MERCURY in groomSig.occupants && sharpG in brideSig.occupants
            }
            val enSide = if (brideMerc) {
                "Bride has ${sourceTag(brideSig, Graha.MERCURY, AppLanguage.EN)} vs. Groom has ${sourceTag(groomSig, sharpG, AppLanguage.EN)}."
            } else {
                "Groom has ${sourceTag(groomSig, Graha.MERCURY, AppLanguage.EN)} vs. Bride has ${sourceTag(brideSig, sharpG, AppLanguage.EN)}."
            }
            val taSide = if (brideMerc) {
                "பெண்ணுக்கு ${sourceTag(brideSig, Graha.MERCURY, AppLanguage.TA)}, ஆணுக்கு ${sourceTag(groomSig, sharpG, AppLanguage.TA)}."
            } else {
                "ஆணுக்கு ${sourceTag(groomSig, Graha.MERCURY, AppLanguage.TA)}, பெண்ணுக்கு ${sourceTag(brideSig, sharpG, AppLanguage.TA)}."
            }
            AspectClashEvaluation(
                id = "clash_mercury_mars_ketu",
                titleEn = "Mercury vs. Mars / Ketu on Lagna",
                titleTa = "புதன் vs செவ்வாய் / கேது லக்ன மோதல்",
                status = if (bothOccupants) PoruthamStatus.CLASH else PoruthamStatus.CAUTION,
                detailEn = "$enSide Analytical, communicative dialogue can clash with reactive impatience or silent withdrawal.",
                detailTa = "$taSide பகுப்பாய்வு மற்றும் உரையாடல் பாணி அவசர எதிர்வினை அல்லது மௌன ஒதுக்கத்துடன் முரண்படலாம்."
            )
        } else {
            AspectClashEvaluation(
                id = "clash_mercury_mars_ketu",
                titleEn = "Mercury vs. Mars / Ketu on Lagna",
                titleTa = "புதன் vs செவ்வாய் / கேது லக்ன மோதல்",
                status = PoruthamStatus.HARMONIOUS,
                detailEn = "Communication style shows no Mercury vs. Mars/Ketu friction across the Lagnas.",
                detailTa = "லக்னங்களில் புதன்–செவ்வாய்/கேது தொடர்பாடல் முரண்பாடு இல்லை."
            )
        }
        list += rule6

        // 7. Lagna-to-Lagna Axis & Lagna Lord Friendship
        val isShashtashtakam = houseOffset == 6 || houseOffset == 8
        val isDwirdwadasam = houseOffset == 2 || houseOffset == 12
        val isEnemyLords = lordFriendship == VargaAndDignityEngine.MutualFriendship.ENEMY ||
            lordFriendship == VargaAndDignityEngine.MutualFriendship.BITTER_ENEMY
        val axisStatus = when {
            isShashtashtakam -> PoruthamStatus.CLASH
            isDwirdwadasam && isEnemyLords -> PoruthamStatus.CLASH
            isDwirdwadasam || isEnemyLords -> PoruthamStatus.CAUTION
            else -> PoruthamStatus.HARMONIOUS
        }
        val rule7 = AspectClashEvaluation(
            id = "clash_lagna_axis_lords",
            titleEn = "Lagna Axis & Lagna Lord Friendship",
            titleTa = "லக்ன அச்சு & லக்னாதிபதி நட்பு",
            status = axisStatus,
            detailEn = "${brideSig.lagnaRasi.enName} ↔ ${groomSig.lagnaRasi.enName} ($axisEn) • Lords ${brideSig.lagnaLord.enName} & ${groomSig.lagnaLord.enName}: ${lordFriendship.enLabel}.",
            detailTa = "${brideSig.lagnaRasi.taName} ↔ ${groomSig.lagnaRasi.taName} ($axisTa) • அதிபதிகள் ${brideSig.lagnaLord.taName} & ${groomSig.lagnaLord.taName}: ${lordFriendship.taLabel}."
        )
        list += rule7

        return list
    }

    /**
     * Rates a Mahadasha lord specifically relative to the person's own Lagna using classical
     * Parashari functional lordship (Kona/Yogakaraka vs. 3/6/8/12 Dusthana), house placement, and 7-tier dignity.
     */
    fun rateMahadashaForLagna(node: DashaNode, chart: ChartCalculation): RatedMahadasha {
        val lagnaRasiIdx = chart.lagna.rasiIndex
        val lord = node.lord
        val pos = chart.byGraha.getValue(lord)
        val placedHouse = ((pos.rasiIndex - lagnaRasiIdx + 12) % 12) + 1
        val dignity = pos.dignity

        // Compute houses owned by physical planets
        val ruledHouses = ArrayList<Int>(2)
        if (lord != Graha.RAHU && lord != Graha.KETU) {
            for (h in 1..12) {
                val signIdx = (lagnaRasiIdx + h - 1) % 12
                if (AstroConstants.RASIS[signIdx].lord == lord) {
                    ruledHouses += h
                }
            }
        }

        val isDusthanaPlaced = placedHouse == 6 || placedHouse == 8 || placedHouse == 12
        val isKendraOrKonaOr11 = placedHouse in setOf(1, 4, 5, 7, 9, 10, 11)
        val isStrongDig = dignity == Dignity.EXALTED || dignity == Dignity.MOOLATRIKONA || dignity == Dignity.OWN_SIGN
        val isWeakDig = dignity == Dignity.DEBILITATED || dignity == Dignity.ENEMY

        // Rahu / Ketu evaluation via house placement + sign dispositor strength
        if (lord == Graha.RAHU || lord == Graha.KETU) {
            val dispositor = pos.rasi.lord
            val dispPos = chart.byGraha.getValue(dispositor)
            val dispHouse = ((dispPos.rasiIndex - lagnaRasiIdx + 12) % 12) + 1
            val dispDusthana = dispHouse == 6 || dispHouse == 8 || dispHouse == 12
            val dispStrong = dispPos.dignity == Dignity.EXALTED || dispPos.dignity == Dignity.MOOLATRIKONA ||
                dispPos.dignity == Dignity.OWN_SIGN || dispPos.dignity == Dignity.FRIENDLY

            val tier = when {
                placedHouse == 8 || placedHouse == 12 || dignity == Dignity.DEBILITATED ->
                    DashaFavorabilityTier.UNFAVORABLE
                (placedHouse in setOf(3, 6, 10, 11) || placedHouse in setOf(1, 5, 9)) && !dispDusthana && dispStrong ->
                    DashaFavorabilityTier.FAVORABLE
                dispDusthana && dispPos.dignity == Dignity.DEBILITATED ->
                    DashaFavorabilityTier.UNFAVORABLE
                else -> DashaFavorabilityTier.MIXED
            }
            val reasonEn = "House $placedHouse (${dignity.enLabel}) • Dispositor ${dispositor.enName} in H$dispHouse"
            val reasonTa = "${placedHouse}-ஆம் வீடு (${dignity.taLabel}) • வீட்டு அதிபதி ${dispositor.taName} (${dispHouse}-ல்)"
            return RatedMahadasha(node, tier, emptyList(), placedHouse, dignity, reasonEn, reasonTa)
        }

        val ownsKona = ruledHouses.any { it == 1 || it == 5 || it == 9 }
        val ownsKendra = ruledHouses.any { it == 4 || it == 7 || it == 10 }
        val isYogakaraka = ownsKendra && ruledHouses.any { it == 5 || it == 9 }
        val ownsDusthana = ruledHouses.any { it == 6 || it == 8 || it == 12 }
        val ownsThird = 3 in ruledHouses

        val tier = when {
            // Yogakaraka or Kona lord (1, 5, 9)
            (isYogakaraka || ownsKona) && !isDusthanaPlaced && dignity != Dignity.DEBILITATED ->
                DashaFavorabilityTier.FAVORABLE
            (isYogakaraka || ownsKona) && (isDusthanaPlaced || dignity == Dignity.DEBILITATED) ->
                if (isStrongDig) DashaFavorabilityTier.FAVORABLE else DashaFavorabilityTier.MIXED

            // Pure Dusthana / Functional malefic (6, 8, 12 lords without Kona ownership)
            ownsDusthana ->
                if (isStrongDig && !isDusthanaPlaced) DashaFavorabilityTier.MIXED else DashaFavorabilityTier.UNFAVORABLE

            // Placed in 6, 8, 12 dusthana
            isDusthanaPlaced ->
                if (isStrongDig) DashaFavorabilityTier.MIXED else DashaFavorabilityTier.UNFAVORABLE

            // Debilitated or Enemy sign affliction
            dignity == Dignity.DEBILITATED ->
                DashaFavorabilityTier.UNFAVORABLE
            isWeakDig && ownsThird ->
                DashaFavorabilityTier.UNFAVORABLE

            // Strong Kendra / 2nd / 11th lord in Kendra/Kona/11th
            isKendraOrKonaOr11 && (isStrongDig || dignity == Dignity.FRIENDLY) && !ownsThird ->
                DashaFavorabilityTier.FAVORABLE

            ownsThird && !isStrongDig ->
                DashaFavorabilityTier.UNFAVORABLE

            else -> DashaFavorabilityTier.MIXED
        }

        val housesTextEn = ruledHouses.joinToString("/") { "H$it" }
        val housesTextTa = ruledHouses.joinToString("/") { "${it}-ஆம்" }
        val roleTagEn = when {
            isYogakaraka -> "Yogakaraka ($housesTextEn)"
            ownsKona -> "Kona Lord ($housesTextEn)"
            ownsDusthana -> "Dusthana Lord ($housesTextEn)"
            else -> "$housesTextEn Lord"
        }
        val roleTagTa = when {
            isYogakaraka -> "யோககாரகன் ($housesTextTa)"
            ownsKona -> "திரிகோணாதிபதி ($housesTextTa)"
            ownsDusthana -> "மறைவு அதிபதி ($housesTextTa)"
            else -> "$housesTextTa அதிபதி"
        }
        val reasonEn = "$roleTagEn in H$placedHouse (${dignity.enLabel})"
        val reasonTa = "$roleTagTa • ${placedHouse}-ஆம் வீடு (${dignity.taLabel})"

        return RatedMahadasha(
            node = node,
            tier = tier,
            ruledHouses = ruledHouses,
            placedHouse = placedHouse,
            dignity = dignity,
            reasonEn = reasonEn,
            reasonTa = reasonTa
        )
    }

    private fun buildActiveDashaBrief(
        tree: VimshottariTree,
        ratedMap: Map<String, RatedMahadasha>,
        targetMillis: Long
    ): ActiveDashaBrief? {
        val maha = tree.mahadashas.firstOrNull { it.contains(targetMillis) } ?: return null
        val rated = ratedMap[maha.id] ?: return null
        val bhukti = VimshottariDashaEngine.computeChildren(maha, tree.birthEpochMillis)
            .firstOrNull { it.contains(targetMillis) }
            ?: maha
        return ActiveDashaBrief(
            mahaLord = maha.lord,
            mahaTier = rated.tier,
            bhuktiLord = bhukti.lord,
            reasonEn = rated.reasonEn,
            reasonTa = rated.reasonTa
        )
    }

    private fun buildParallelSegments(
        windowStartMs: Long,
        windowEndMs: Long,
        brideTree: VimshottariTree,
        brideRated: Map<String, RatedMahadasha>,
        groomTree: VimshottariTree,
        groomRated: Map<String, RatedMahadasha>
    ): List<ParallelTimelineSegment> {
        val points = sortedSetOf(windowStartMs, windowEndMs)
        for (m in brideTree.mahadashas) {
            if (m.startMillis in (windowStartMs + 1) until windowEndMs) points.add(m.startMillis)
            if (m.endMillis in (windowStartMs + 1) until windowEndMs) points.add(m.endMillis)
        }
        for (m in groomTree.mahadashas) {
            if (m.startMillis in (windowStartMs + 1) until windowEndMs) points.add(m.startMillis)
            if (m.endMillis in (windowStartMs + 1) until windowEndMs) points.add(m.endMillis)
        }

        val sortedPts = points.toList()
        val totalSpanMs = (windowEndMs - windowStartMs).coerceAtLeast(1L).toDouble()
        val segments = ArrayList<ParallelTimelineSegment>(sortedPts.size)

        for (i in 0 until sortedPts.lastIndex) {
            val segStart = sortedPts[i]
            val segEnd = sortedPts[i + 1]
            if (segEnd - segStart < 15L * 86_400_000L) continue // ignore sub-15-day dust slivers
            val mid = segStart + (segEnd - segStart) / 2L

            val bNode = brideTree.mahadashas.firstOrNull { it.contains(mid) } ?: continue
            val gNode = groomTree.mahadashas.firstOrNull { it.contains(mid) } ?: continue
            val bRated = brideRated[bNode.id] ?: continue
            val gRated = groomRated[gNode.id] ?: continue

            val status = when {
                bRated.tier == DashaFavorabilityTier.FAVORABLE && gRated.tier == DashaFavorabilityTier.FAVORABLE ->
                    ParallelSegmentStatus.BOTH_FAVORABLE
                bRated.tier == DashaFavorabilityTier.UNFAVORABLE && gRated.tier == DashaFavorabilityTier.UNFAVORABLE ->
                    ParallelSegmentStatus.DOUBLE_CHALLENGING
                (bRated.tier == DashaFavorabilityTier.FAVORABLE && gRated.tier == DashaFavorabilityTier.UNFAVORABLE) ||
                    (gRated.tier == DashaFavorabilityTier.FAVORABLE && bRated.tier == DashaFavorabilityTier.UNFAVORABLE) ->
                    ParallelSegmentStatus.ASYMMETRIC_CLASH
                else -> ParallelSegmentStatus.HARMONIOUS_MIXED
            }

            val durYears = (segEnd - segStart).toDouble() / VimshottariDashaEngine.MS_PER_YEAR
            val frac = ((segEnd - segStart).toDouble() / totalSpanMs).toFloat().coerceIn(0.01f, 1f)
            segments += ParallelTimelineSegment(
                id = "seg_${i}_${bNode.lord.id}_${gNode.lord.id}",
                startMillis = segStart,
                endMillis = segEnd,
                startYearLabel = formatMonthYear(segStart),
                endYearLabel = formatMonthYear(segEnd),
                durationYears = durYears,
                widthFraction = frac,
                brideLord = bNode.lord,
                brideTier = bRated.tier,
                groomLord = gNode.lord,
                groomTier = gRated.tier,
                status = status
            )
        }
        return segments
    }

    private fun extractFlaggedWindows(
        segments: List<ParallelTimelineSegment>,
        predicate: (ParallelTimelineSegment) -> Boolean,
        isAsymmetric: Boolean
    ): List<FlaggedDashaWindow> {
        val out = ArrayList<FlaggedDashaWindow>()
        for (seg in segments) {
            if (!predicate(seg)) continue
            if (seg.durationYears < 0.25) continue
            val durStr = String.format(Locale.US, "%.1f", seg.durationYears)
            val spanLabel = "${seg.startYearLabel} – ${seg.endYearLabel}"
            val (sumEn, sumTa) = if (isAsymmetric) {
                if (seg.brideTier == DashaFavorabilityTier.FAVORABLE) {
                    "Bride ${seg.brideLord.enName} (Favorable) vs. Groom ${seg.groomLord.enName} (Challenging)" to
                        "பெண் ${seg.brideLord.taName} (சாதகம்) vs ஆண் ${seg.groomLord.taName} (சவால்)"
                } else {
                    "Bride ${seg.brideLord.enName} (Challenging) vs. Groom ${seg.groomLord.enName} (Favorable)" to
                        "பெண் ${seg.brideLord.taName} (சவால்) vs ஆண் ${seg.groomLord.taName} (சாதகம்)"
                }
            } else {
                "Both in challenging periods: Bride ${seg.brideLord.enName} & Groom ${seg.groomLord.enName}" to
                    "இருவருக்கும் சவால் காலம்: பெண் ${seg.brideLord.taName} & ஆண் ${seg.groomLord.taName}"
            }
            out += FlaggedDashaWindow(
                id = "win_${seg.id}",
                spanLabel = spanLabel,
                durationYearsTextEn = "$durStr yrs",
                durationYearsTextTa = "$durStr ஆ",
                brideLord = seg.brideLord,
                brideTier = seg.brideTier,
                groomLord = seg.groomLord,
                groomTier = seg.groomTier,
                summaryEn = sumEn,
                summaryTa = sumTa
            )
        }
        return out
    }

    private fun detectDashaSandhiOverlaps(
        windowStartMs: Long,
        windowEndMs: Long,
        brideTree: VimshottariTree,
        groomTree: VimshottariTree
    ): List<DashaSandhiOverlap> {
        data class Transition(val timeMs: Long, val fromLord: Graha, val toLord: Graha)

        fun collectTransitions(tree: VimshottariTree): List<Transition> {
            val res = ArrayList<Transition>()
            val mahas = tree.mahadashas
            for (i in 0 until mahas.lastIndex) {
                val t = mahas[i].endMillis
                if (t in windowStartMs..windowEndMs) {
                    res += Transition(t, mahas[i].lord, mahas[i + 1].lord)
                }
            }
            return res
        }

        val brideTx = collectTransitions(brideTree)
        val groomTx = collectTransitions(groomTree)
        val overlaps = ArrayList<DashaSandhiOverlap>()

        for (b in brideTx) {
            for (g in groomTx) {
                val gapMonths = abs(b.timeMs - g.timeMs).toDouble() / MS_PER_MONTH
                if (gapMonths <= 12.0) {
                    val severity = if (gapMonths < 6.0) DashaSandhiSeverity.SEVERE else DashaSandhiSeverity.MODERATE
                    val rounded = String.format(Locale.US, "%.1f", gapMonths)
                    overlaps += DashaSandhiOverlap(
                        id = "sandhi_${b.timeMs}_${g.timeMs}",
                        severity = severity,
                        gapMonths = gapMonths,
                        gapLabelEn = "$rounded mos apart",
                        gapLabelTa = "$rounded மாத இடைவெளி",
                        brideTransitionDate = formatMonthYear(b.timeMs),
                        brideFromLord = b.fromLord,
                        brideToLord = b.toLord,
                        groomTransitionDate = formatMonthYear(g.timeMs),
                        groomFromLord = g.fromLord,
                        groomToLord = g.toLord
                    )
                }
            }
        }
        return overlaps.sortedBy { it.gapMonths }
    }

    private fun utcYearStartMillis(year: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.clear()
        cal.set(year, Calendar.JANUARY, 1, 0, 0, 0)
        return cal.timeInMillis
    }

    private fun formatMonthYear(epochMillis: Long): String =
        monthYearFmt.get()!!.format(Date(epochMillis))
}
