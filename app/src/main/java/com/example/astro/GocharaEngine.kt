package com.example.astro

import androidx.compose.runtime.Immutable
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.floor

enum class SaniTransitTag(
    val enLabel: String,
    val taLabel: String,
    val colorHex: Long
) {
    EZHARAI_VIRAYA("Ezharai Sani (Viraya)", "ஏழரைச் சனி (விரயச் சனி)", 0xFFF59E0B),
    EZHARAI_JANMA("Ezharai Sani (Janma)", "ஏழரைச் சனி (ஜென்மச் சனி)", 0xFFEF4444),
    EZHARAI_PADA("Ezharai Sani (Pada)", "ஏழரைச் சனி (பாதச் சனி)", 0xFFF97316),
    ARDHASTAMA("Ardhastama Sani", "அர்த்தாஷ்டமச் சனி", 0xFF8B5CF6),
    KANDAKA("Kandaka Sani", "கண்டகச் சனி", 0xFFEC4899),
    ASHTAMA("Ashtama Sani", "அஷ்டமச் சனி", 0xFFDC2626);

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.TA) taLabel else enLabel
}

@Immutable
data class PeyarchiWindow(
    val entryMillis: Long,
    val exitMillis: Long
)

@Immutable
data class TransitCardData(
    val graha: Graha,
    val position: PlanetaryPosition,
    val houseFromNatalMoon: Int, // 1..12
    val peyarchiWindow: PeyarchiWindow,
    val saniTag: SaniTransitTag? = null, // Strictly Saturn only
    val ketuSubNoteRasiIndex: Int? = null, // Strictly Rahu card only
    val ketuSubNoteDegree: Double? = null
)

@Immutable
data class GocharaSnapshot(
    val targetEpochMillis: Long,
    val isSyncedToDashaDate: Boolean,
    val cards: List<TransitCardData>,
    val overlayPositions: Map<Graha, PlanetaryPosition>
)

/**
 * Major Transits (Gochara / Peyarchi) computation engine with coarse adaptive stepping
 * + 1-minute binary search for exact sign ingress/egress windows and memoized caching.
 */
object GocharaEngine {

    private const val ONE_MINUTE_MS = 60_000L
    private const val ONE_DAY_MS = 86_400_000L

    private data class CacheKey(
        val graha: Graha,
        val dayBucket: Long,
        val ayanamsaType: AyanamsaType,
        val nodeType: NodeType
    )

    private data class DayTransitKey(
        val epochDay: Long,
        val ayanamsaType: AyanamsaType,
        val nodeType: NodeType
    )

    private data class CachedDayTransits(
        val overlayMap: Map<Graha, PlanetaryPosition>,
        val windows: Map<Graha, PeyarchiWindow>
    )

    private val peyarchiCache = ConcurrentHashMap<CacheKey, PeyarchiWindow>()
    private val dayTransitCache = ConcurrentHashMap<DayTransitKey, CachedDayTransits>()

    fun computeGocharaSnapshot(
        targetEpochMillis: Long,
        natalMoonRasiIndex: Int,
        ayanamsaType: AyanamsaType,
        nodeType: NodeType,
        isSyncedToDashaDate: Boolean
    ): GocharaSnapshot {
        val epochDay = floor(targetEpochMillis.toDouble() / ONE_DAY_MS).toLong()
        val dayKey = DayTransitKey(epochDay, ayanamsaType, nodeType)

        val cachedDay = dayTransitCache.computeIfAbsent(dayKey) {
            val jdUt = EphemerisEngine.epochMillisToJulianDayUt(targetEpochMillis)
            val jdTt = EphemerisEngine.julianDayTtFromUt(jdUt)
            val nut = EphemerisEngine.computeNutation(jdTt)
            val ayanamsa = EphemerisEngine.ayanamsaDegrees(jdTt, ayanamsaType, nut.deltaPsiDeg)

            val overlayMap = LinkedHashMap<Graha, PlanetaryPosition>(5)
            for (g in Graha.OVERLAY_TRANSITS) {
                val trop = EphemerisEngine.grahaTropicalLongitude(g, jdTt, nodeType, nut)
                val retro = EphemerisEngine.isRetrograde(g, jdTt, nodeType, trop)
                overlayMap[g] = EphemerisEngine.buildPosition(g, trop, ayanamsa, retro)
            }

            val windows = LinkedHashMap<Graha, PeyarchiWindow>(4)
            for (graha in Graha.MAJOR_TRANSIT_CARDS) {
                val pos = overlayMap.getValue(graha)
                windows[graha] = computePeyarchiWindow(
                    graha = graha,
                    epochMillis = targetEpochMillis,
                    currentRasi = pos.rasiIndex,
                    ayanamsaType = ayanamsaType,
                    nodeType = nodeType
                )
            }
            CachedDayTransits(overlayMap = overlayMap, windows = windows)
        }

        val overlayMap = cachedDay.overlayMap
        val ketuPos = overlayMap.getValue(Graha.KETU)
        val cards = Graha.MAJOR_TRANSIT_CARDS.map { graha ->
            val pos = overlayMap.getValue(graha)
            val house = ((pos.rasiIndex - natalMoonRasiIndex + 12) % 12) + 1
            val window = cachedDay.windows.getValue(graha)
            val saniTag = if (graha == Graha.SATURN) computeSaniTag(house) else null
            TransitCardData(
                graha = graha,
                position = pos,
                houseFromNatalMoon = house,
                peyarchiWindow = window,
                saniTag = saniTag,
                ketuSubNoteRasiIndex = if (graha == Graha.RAHU) ketuPos.rasiIndex else null,
                ketuSubNoteDegree = if (graha == Graha.RAHU) ketuPos.degreeInSign else null
            )
        }

        return GocharaSnapshot(
            targetEpochMillis = targetEpochMillis,
            isSyncedToDashaDate = isSyncedToDashaDate,
            cards = cards,
            overlayPositions = overlayMap
        )
    }

    fun computeSaniTag(houseFromNatalMoon: Int): SaniTransitTag? = when (houseFromNatalMoon) {
        12 -> SaniTransitTag.EZHARAI_VIRAYA
        1 -> SaniTransitTag.EZHARAI_JANMA
        2 -> SaniTransitTag.EZHARAI_PADA
        4 -> SaniTransitTag.ARDHASTAMA
        7 -> SaniTransitTag.KANDAKA
        8 -> SaniTransitTag.ASHTAMA
        else -> null
    }

    fun computePeyarchiWindow(
        graha: Graha,
        epochMillis: Long,
        currentRasi: Int,
        ayanamsaType: AyanamsaType,
        nodeType: NodeType
    ): PeyarchiWindow {
        val dayBucket = floor(epochMillis.toDouble() / ONE_DAY_MS).toLong()
        val key = CacheKey(graha, dayBucket, ayanamsaType, nodeType)
        peyarchiCache[key]?.let { cached ->
            if (epochMillis in cached.entryMillis..cached.exitMillis) {
                return cached
            }
        }

        val stepDays = when (graha) {
            Graha.MARS -> 2L
            Graha.JUPITER -> 5L
            Graha.RAHU, Graha.KETU -> 2L
            Graha.SATURN -> 7L
            else -> 2L
        }
        val maxSpanDays = when (graha) {
            Graha.MARS -> 450L
            Graha.JUPITER -> 800L
            Graha.RAHU, Graha.KETU -> 950L
            Graha.SATURN -> 1600L
            else -> 400L
        }
        val stepMs = stepDays * ONE_DAY_MS
        val maxMs = maxSpanDays * ONE_DAY_MS

        // Backward scan for exact entry into current Rasi (handles retrograde re-entries naturally)
        val entryMillis = findBoundary(
            graha = graha,
            startMillis = epochMillis,
            targetRasi = currentRasi,
            stepMs = -stepMs,
            maxSpanMs = maxMs,
            ayanamsaType = ayanamsaType,
            nodeType = nodeType
        )

        // Forward scan for exact exit out of current Rasi
        val exitMillis = findBoundary(
            graha = graha,
            startMillis = epochMillis,
            targetRasi = currentRasi,
            stepMs = stepMs,
            maxSpanMs = maxMs,
            ayanamsaType = ayanamsaType,
            nodeType = nodeType
        )

        val window = PeyarchiWindow(entryMillis, exitMillis)
        peyarchiCache[key] = window
        return window
    }

    private fun rasiAt(
        graha: Graha,
        epochMillis: Long,
        ayanamsaType: AyanamsaType,
        nodeType: NodeType
    ): Int {
        val jdUt = EphemerisEngine.epochMillisToJulianDayUt(epochMillis)
        val jdTt = EphemerisEngine.julianDayTtFromUt(jdUt)
        val sidereal = EphemerisEngine.grahaSiderealLongitude(graha, jdTt, ayanamsaType, nodeType)
        return floor(sidereal / 30.0).toInt().coerceIn(0, 11)
    }

    private fun findBoundary(
        graha: Graha,
        startMillis: Long,
        targetRasi: Int,
        stepMs: Long,
        maxSpanMs: Long,
        ayanamsaType: AyanamsaType,
        nodeType: NodeType
    ): Long {
        var inside = startMillis
        var cursor = startMillis
        var walked = 0L
        val absStep = kotlin.math.abs(stepMs)
        var outside: Long? = null

        while (walked < maxSpanMs) {
            cursor += stepMs
            walked += absStep
            if (rasiAt(graha, cursor, ayanamsaType, nodeType) != targetRasi) {
                outside = cursor
                break
            } else {
                inside = cursor
            }
        }

        val out = outside ?: return cursor

        // Binary search to 1-minute precision
        var lo = inside
        var hi = out
        while (kotlin.math.abs(hi - lo) > ONE_MINUTE_MS) {
            val mid = lo + (hi - lo) / 2L
            if (rasiAt(graha, mid, ayanamsaType, nodeType) == targetRasi) {
                lo = mid
            } else {
                hi = mid
            }
        }
        return if (stepMs < 0) lo else hi
    }
}
