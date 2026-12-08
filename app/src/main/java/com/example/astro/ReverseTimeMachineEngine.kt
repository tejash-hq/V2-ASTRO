package com.example.astro

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.min

@Immutable
data class ElongationWarning(
    val sunMercuryViolation: Boolean,
    val sunVenusViolation: Boolean
) {
    val hasWarning: Boolean get() = sunMercuryViolation || sunVenusViolation
}

@Immutable
data class TimeMachineMatch(
    val startMillis: Long,
    val endMillis: Long,
    val matchedCount: Int,
    val totalConstraints: Int,
    val isPartial: Boolean
) {
    val durationDays: Double get() = ((endMillis - startMillis).coerceAtLeast(60_000L)) / 86_400_000.0
    val midMillis: Long get() = startMillis + (endMillis - startMillis) / 2L
}

@Immutable
data class TimeMachineSearchResult(
    val matches: List<TimeMachineMatch>,
    val isPartialFallback: Boolean,
    val totalFoundBeforeCap: Int
)

/**
 * Fast non-blocking 4-Stage Hierarchical Reverse Time-Machine Search Engine.
 * Step 1 (2d): Slow planets (Saturn, Rahu/Ketu, Jupiter) with ±2 day boundary padding.
 * Step 2 (6h): Inner planets (Mars, Sun, Venus, Mercury).
 * Step 3 (2h + 5m binary search): Moon filter & boundary refinement.
 * Step 4 (4m): Daily Lagna rising window at reference coordinates.
 */
object ReverseTimeMachineEngine {

    private const val ONE_MINUTE_MS = 60_000L
    private const val FOUR_MINUTES_MS = 4L * ONE_MINUTE_MS
    private const val FIVE_MINUTES_MS = 5L * ONE_MINUTE_MS
    private const val TWO_HOURS_MS = 2L * 3_600_000L
    private const val SIX_HOURS_MS = 6L * 3_600_000L
    private const val TWO_DAYS_MS = 2L * 86_400_000L
    private const val MAX_RESULTS_RETURNED = 200

    private val SLOW_GRAHAS = listOf(Graha.SATURN, Graha.RAHU, Graha.KETU, Graha.JUPITER)
    private val MEDIUM_GRAHAS = listOf(Graha.MARS, Graha.SUN, Graha.VENUS, Graha.MERCURY)

    fun checkElongationImpossibility(placements: Map<Graha, Int>): ElongationWarning {
        val sunRasi = placements[Graha.SUN]
        if (sunRasi == null) return ElongationWarning(false, false)

        val mercViolation = placements[Graha.MERCURY]?.let { mercRasi ->
            shortestSignDistance(sunRasi, mercRasi) > 1
        } ?: false

        val venusViolation = placements[Graha.VENUS]?.let { venusRasi ->
            shortestSignDistance(sunRasi, venusRasi) > 2
        } ?: false

        return ElongationWarning(mercViolation, venusViolation)
    }

    fun shortestSignDistance(rasiA: Int, rasiB: Int): Int {
        val diff = abs(rasiA - rasiB)
        return min(diff, 12 - diff)
    }

    private fun yearStartUtcMillis(year: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.clear()
        cal.set(year, Calendar.JANUARY, 1, 0, 0, 0)
        return cal.timeInMillis
    }

    private fun yearEndUtcMillis(year: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.clear()
        cal.set(year, Calendar.DECEMBER, 31, 23, 59, 59)
        return cal.timeInMillis
    }

    private data class RawWindow(
        val startMs: Long,
        val endMs: Long,
        val score: Int
    )

    suspend fun search(
        placements: Map<Graha, Int>,
        startYear: Int,
        endYear: Int,
        refLat: Double,
        refLon: Double,
        ayanamsaType: AyanamsaType,
        nodeType: NodeType,
        allowPartialFallback: Boolean,
        onProgress: (Float) -> Unit
    ): TimeMachineSearchResult = withContext(Dispatchers.Default) {
        if (placements.isEmpty()) {
            return@withContext TimeMachineSearchResult(emptyList(), false, 0)
        }

        val yStart = minOf(startYear, endYear).coerceIn(1800, 2200)
        val yEnd = maxOf(startYear, endYear).coerceIn(1800, 2200)
        val rangeStart = yearStartUtcMillis(yStart)
        val rangeEnd = yearEndUtcMillis(yEnd)

        val slowConstraints = SLOW_GRAHAS.mapNotNull { g -> placements[g]?.let { g to it } }
        val mediumConstraints = MEDIUM_GRAHAS.mapNotNull { g -> placements[g]?.let { g to it } }
        val moonConstraint = placements[Graha.MOON]
        val lagnaConstraint = placements[Graha.LAGNA]

        val nonLagnaConstraints = slowConstraints + mediumConstraints +
            (if (moonConstraint != null) listOf(Graha.MOON to moonConstraint) else emptyList())
        val totalConstraints = placements.size

        // Check exact search first (unless elongation is strictly impossible and override is requested)
        val warning = checkElongationImpossibility(placements)
        val exactResults = if (!warning.hasWarning) {
            runExactPipeline(
                rangeStart = rangeStart,
                rangeEnd = rangeEnd,
                slowConstraints = slowConstraints,
                mediumConstraints = mediumConstraints,
                moonConstraint = moonConstraint,
                lagnaConstraint = lagnaConstraint,
                refLat = refLat,
                refLon = refLon,
                ayanamsaType = ayanamsaType,
                nodeType = nodeType,
                totalConstraints = totalConstraints,
                onProgress = onProgress
            )
        } else {
            emptyList()
        }

        if (exactResults.isNotEmpty()) {
            onProgress(1f)
            return@withContext TimeMachineSearchResult(
                matches = exactResults.take(MAX_RESULTS_RETURNED),
                isPartialFallback = false,
                totalFoundBeforeCap = exactResults.size
            )
        }

        if (!allowPartialFallback) {
            onProgress(1f)
            return@withContext TimeMachineSearchResult(emptyList(), false, 0)
        }

        // Auto-fallback or override: Partial-match scan finding highest matching windows
        val partials = runPartialPipeline(
            rangeStart = rangeStart,
            rangeEnd = rangeEnd,
            nonLagnaConstraints = nonLagnaConstraints,
            lagnaConstraint = lagnaConstraint,
            refLat = refLat,
            refLon = refLon,
            ayanamsaType = ayanamsaType,
            nodeType = nodeType,
            totalConstraints = totalConstraints,
            onProgress = onProgress
        )
        onProgress(1f)
        TimeMachineSearchResult(
            matches = partials.take(MAX_RESULTS_RETURNED),
            isPartialFallback = true,
            totalFoundBeforeCap = partials.size
        )
    }

    private suspend fun runExactPipeline(
        rangeStart: Long,
        rangeEnd: Long,
        slowConstraints: List<Pair<Graha, Int>>,
        mediumConstraints: List<Pair<Graha, Int>>,
        moonConstraint: Int?,
        lagnaConstraint: Int?,
        refLat: Double,
        refLon: Double,
        ayanamsaType: AyanamsaType,
        nodeType: NodeType,
        totalConstraints: Int,
        onProgress: (Float) -> Unit
    ): List<TimeMachineMatch> {
        // ---- STEP 1 (2-day step): Slow planets with ±2 day boundary padding ----
        val slowWindows = if (slowConstraints.isEmpty()) {
            onProgress(0.25f)
            listOf(RawWindow(rangeStart, rangeEnd, 0))
        } else {
            val found = ArrayList<RawWindow>()
            val totalSteps = ((rangeEnd - rangeStart) / TWO_DAYS_MS).coerceAtLeast(1L)
            var t = rangeStart
            var step = 0L
            var inWindow = false
            var winStart = rangeStart

            while (t <= rangeEnd) {
                if (step % 64L == 0L) {
                    currentCoroutineContext().ensureActive()
                    onProgress(0.02f + 0.30f * (step.toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f))
                }
                val jdUt = EphemerisEngine.epochMillisToJulianDayUt(t)
                val matchAll = slowConstraints.all { (g, targetRasi) ->
                    EphemerisEngine.grahaSiderealRasi(g, jdUt, refLat, refLon, ayanamsaType, nodeType) == targetRasi
                }
                if (matchAll) {
                    if (!inWindow) {
                        inWindow = true
                        winStart = (t - TWO_DAYS_MS).coerceAtLeast(rangeStart)
                    }
                } else if (inWindow) {
                    inWindow = false
                    val winEnd = (t + TWO_DAYS_MS).coerceAtMost(rangeEnd)
                    found += RawWindow(winStart, winEnd, slowConstraints.size)
                }
                t += TWO_DAYS_MS
                step++
            }
            if (inWindow) {
                found += RawWindow(winStart, rangeEnd, slowConstraints.size)
            }
            mergeWindows(found, TWO_DAYS_MS)
        }

        if (slowWindows.isEmpty()) return emptyList()

        // ---- STEP 2 (6-hour step): Slow + Medium (Mars, Sun, Venus, Mercury) ----
        val slowAndMed = slowConstraints + mediumConstraints
        val medWindows = ArrayList<RawWindow>()
        for ((idx, win) in slowWindows.withIndex()) {
            currentCoroutineContext().ensureActive()
            onProgress(0.32f + 0.28f * (idx.toFloat() / slowWindows.size.coerceAtLeast(1)))
            if (mediumConstraints.isEmpty() && slowConstraints.isEmpty()) {
                medWindows += win
                continue
            }
            var t = win.startMs
            var inMatch = false
            var mStart = win.startMs
            var iter = 0
            while (t <= win.endMs) {
                if (iter++ % 64 == 0) currentCoroutineContext().ensureActive()
                val jdUt = EphemerisEngine.epochMillisToJulianDayUt(t)
                val ok = slowAndMed.all { (g, r) ->
                    EphemerisEngine.grahaSiderealRasi(g, jdUt, refLat, refLon, ayanamsaType, nodeType) == r
                }
                if (ok) {
                    if (!inMatch) {
                        inMatch = true
                        mStart = (t - SIX_HOURS_MS).coerceAtLeast(rangeStart)
                    }
                } else if (inMatch) {
                    inMatch = false
                    medWindows += RawWindow(mStart, (t + SIX_HOURS_MS).coerceAtMost(rangeEnd), slowAndMed.size)
                    if (medWindows.size > MAX_RESULTS_RETURNED * 4 && moonConstraint == null && lagnaConstraint == null) break
                }
                t += SIX_HOURS_MS
            }
            if (inMatch) {
                medWindows += RawWindow(mStart, win.endMs.coerceAtMost(rangeEnd), slowAndMed.size)
            }
        }
        val mergedMed = mergeWindows(medWindows, SIX_HOURS_MS)
        if (mergedMed.isEmpty()) return emptyList()

        // ---- STEP 3 (2-hour step + 5-min binary search): Moon & exact boundary refinement ----
        val allNonLagna = if (moonConstraint != null) slowAndMed + (Graha.MOON to moonConstraint) else slowAndMed
        val refinedPlanetWindows = ArrayList<RawWindow>()

        for ((idx, win) in mergedMed.withIndex()) {
            currentCoroutineContext().ensureActive()
            onProgress(0.60f + 0.22f * (idx.toFloat() / mergedMed.size.coerceAtLeast(1)))

            if (moonConstraint != null) {
                var t = win.startMs
                var inMatch = false
                var mStart = win.startMs
                var iter = 0
                while (t <= win.endMs) {
                    if (iter++ % 64 == 0) currentCoroutineContext().ensureActive()
                    val jdUt = EphemerisEngine.epochMillisToJulianDayUt(t)
                    val ok = allNonLagna.all { (g, r) ->
                        EphemerisEngine.grahaSiderealRasi(g, jdUt, refLat, refLon, ayanamsaType, nodeType) == r
                    }
                    if (ok) {
                        if (!inMatch) {
                            inMatch = true
                            mStart = binarySearchEdge(
                                outsideMs = (t - TWO_HOURS_MS).coerceAtLeast(rangeStart),
                                insideMs = t,
                                constraints = allNonLagna,
                                refLat = refLat,
                                refLon = refLon,
                                ayanamsaType = ayanamsaType,
                                nodeType = nodeType
                            )
                        }
                    } else if (inMatch) {
                        inMatch = false
                        val mEnd = binarySearchEdge(
                            outsideMs = t,
                            insideMs = (t - TWO_HOURS_MS).coerceAtLeast(mStart),
                            constraints = allNonLagna,
                            refLat = refLat,
                            refLon = refLon,
                            ayanamsaType = ayanamsaType,
                            nodeType = nodeType
                        )
                        refinedPlanetWindows += RawWindow(mStart, mEnd, allNonLagna.size)
                        if (refinedPlanetWindows.size >= MAX_RESULTS_RETURNED * 2 && lagnaConstraint == null) break
                    }
                    t += TWO_HOURS_MS
                }
                if (inMatch) {
                    refinedPlanetWindows += RawWindow(mStart, win.endMs, allNonLagna.size)
                }
            } else if (allNonLagna.isNotEmpty()) {
                // Refine entry/exit boundaries to 5-minute precision
                val probeMid = win.startMs + (win.endMs - win.startMs) / 2L
                val refinedStart = refineWindowStart(win.startMs, probeMid, allNonLagna, refLat, refLon, ayanamsaType, nodeType)
                val refinedEnd = refineWindowEnd(probeMid, win.endMs, allNonLagna, refLat, refLon, ayanamsaType, nodeType)
                if (refinedStart <= refinedEnd) {
                    refinedPlanetWindows += RawWindow(refinedStart, refinedEnd, allNonLagna.size)
                }
            } else {
                // Only Lagna was placed
                refinedPlanetWindows += win
            }
            if (refinedPlanetWindows.size >= MAX_RESULTS_RETURNED * 2 && lagnaConstraint == null) break
        }

        val cleanPlanetWindows = mergeWindows(refinedPlanetWindows, FIVE_MINUTES_MS)
        if (lagnaConstraint == null) {
            return cleanPlanetWindows.map { w ->
                TimeMachineMatch(w.startMs, w.endMs, totalConstraints, totalConstraints, false)
            }
        }

        // ---- STEP 4 (4-minute step): Lagna rising windows at reference coordinates ----
        val lagnaResults = ArrayList<TimeMachineMatch>()
        for ((idx, win) in cleanPlanetWindows.withIndex()) {
            currentCoroutineContext().ensureActive()
            onProgress(0.82f + 0.16f * (idx.toFloat() / cleanPlanetWindows.size.coerceAtLeast(1)))
            var t = win.startMs
            var inLagna = false
            var lStart = t
            var iter = 0
            while (t <= win.endMs) {
                if (iter++ % 128 == 0) currentCoroutineContext().ensureActive()
                val jdUt = EphemerisEngine.epochMillisToJulianDayUt(t)
                val ascRasi = EphemerisEngine.grahaSiderealRasi(
                    Graha.LAGNA, jdUt, refLat, refLon, ayanamsaType, nodeType
                )
                if (ascRasi == lagnaConstraint) {
                    if (!inLagna) {
                        inLagna = true
                        lStart = t
                    }
                } else if (inLagna) {
                    inLagna = false
                    lagnaResults += TimeMachineMatch(
                        startMillis = lStart,
                        endMillis = t,
                        matchedCount = totalConstraints,
                        totalConstraints = totalConstraints,
                        isPartial = false
                    )
                    if (lagnaResults.size >= MAX_RESULTS_RETURNED) return lagnaResults
                }
                t += FOUR_MINUTES_MS
            }
            if (inLagna) {
                lagnaResults += TimeMachineMatch(
                    startMillis = lStart,
                    endMillis = win.endMs,
                    matchedCount = totalConstraints,
                    totalConstraints = totalConstraints,
                    isPartial = false
                )
                if (lagnaResults.size >= MAX_RESULTS_RETURNED) return lagnaResults
            }
        }
        return lagnaResults
    }

    private suspend fun runPartialPipeline(
        rangeStart: Long,
        rangeEnd: Long,
        nonLagnaConstraints: List<Pair<Graha, Int>>,
        lagnaConstraint: Int?,
        refLat: Double,
        refLon: Double,
        ayanamsaType: AyanamsaType,
        nodeType: NodeType,
        totalConstraints: Int,
        onProgress: (Float) -> Unit
    ): List<TimeMachineMatch> {
        if (nonLagnaConstraints.isEmpty()) return emptyList()
        // Adaptive coarse step: 1 day for <= 50y, 2 days for wider ranges
        val spanYears = ((rangeEnd - rangeStart) / (365.25 * 86_400_000.0)).coerceAtLeast(1.0)
        val stepMs = if (spanYears > 60.0) TWO_DAYS_MS else 86_400_000L
        val totalSteps = ((rangeEnd - rangeStart) / stepMs).coerceAtLeast(1L)

        var bestScore = 0
        val bestSamples = ArrayList<Pair<Long, Int>>()
        var t = rangeStart
        var step = 0L

        while (t <= rangeEnd) {
            if (step % 64L == 0L) {
                currentCoroutineContext().ensureActive()
                onProgress(0.10f + 0.80f * (step.toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f))
            }
            val jdUt = EphemerisEngine.epochMillisToJulianDayUt(t)
            var matched = 0
            for ((g, target) in nonLagnaConstraints) {
                if (EphemerisEngine.grahaSiderealRasi(g, jdUt, refLat, refLon, ayanamsaType, nodeType) == target) {
                    matched++
                }
            }
            // Lagna can always match ~2 hours every day, so add +1 if lagnaConstraint != null
            val effectiveScore = matched + (if (lagnaConstraint != null) 1 else 0)
            if (effectiveScore > bestScore && matched > 0) {
                bestScore = effectiveScore
                bestSamples.clear()
                bestSamples += (t to effectiveScore)
            } else if (effectiveScore == bestScore && bestScore > 0) {
                bestSamples += (t to effectiveScore)
            }
            t += stepMs
            step++
        }

        if (bestSamples.isEmpty()) return emptyList()

        // Merge consecutive samples with gap <= 2 * stepMs
        val merged = ArrayList<TimeMachineMatch>()
        var wStart = bestSamples.first().first
        var wEnd = wStart + stepMs
        for (i in 1 until bestSamples.size) {
            val ts = bestSamples[i].first
            if (ts <= wEnd + stepMs) {
                wEnd = ts + stepMs
            } else {
                merged += TimeMachineMatch(
                    startMillis = wStart,
                    endMillis = wEnd.coerceAtMost(rangeEnd),
                    matchedCount = bestScore.coerceAtMost(totalConstraints),
                    totalConstraints = totalConstraints,
                    isPartial = true
                )
                wStart = ts
                wEnd = ts + stepMs
                if (merged.size >= MAX_RESULTS_RETURNED) break
            }
        }
        if (merged.size < MAX_RESULTS_RETURNED) {
            merged += TimeMachineMatch(
                startMillis = wStart,
                endMillis = wEnd.coerceAtMost(rangeEnd),
                matchedCount = bestScore.coerceAtMost(totalConstraints),
                totalConstraints = totalConstraints,
                isPartial = true
            )
        }
        return merged
    }

    private fun binarySearchEdge(
        outsideMs: Long,
        insideMs: Long,
        constraints: List<Pair<Graha, Int>>,
        refLat: Double,
        refLon: Double,
        ayanamsaType: AyanamsaType,
        nodeType: NodeType
    ): Long {
        var out = outsideMs
        var ins = insideMs
        while (abs(ins - out) > FIVE_MINUTES_MS) {
            val mid = out + (ins - out) / 2L
            val jdUt = EphemerisEngine.epochMillisToJulianDayUt(mid)
            val ok = constraints.all { (g, r) ->
                EphemerisEngine.grahaSiderealRasi(g, jdUt, refLat, refLon, ayanamsaType, nodeType) == r
            }
            if (ok) ins = mid else out = mid
        }
        return ins
    }

    private fun refineWindowStart(
        startMs: Long,
        insideProbe: Long,
        constraints: List<Pair<Graha, Int>>,
        refLat: Double,
        refLon: Double,
        ayanamsaType: AyanamsaType,
        nodeType: NodeType
    ): Long {
        // Walk from startMs forward in 1h steps to find first inside point, then binary search to 5m
        var t = startMs
        while (t <= insideProbe) {
            val jdUt = EphemerisEngine.epochMillisToJulianDayUt(t)
            if (constraints.all { (g, r) ->
                    EphemerisEngine.grahaSiderealRasi(g, jdUt, refLat, refLon, ayanamsaType, nodeType) == r
                }
            ) {
                return if (t == startMs) startMs else binarySearchEdge(
                    t - 3_600_000L, t, constraints, refLat, refLon, ayanamsaType, nodeType
                )
            }
            t += 3_600_000L
        }
        return startMs
    }

    private fun refineWindowEnd(
        insideProbe: Long,
        endMs: Long,
        constraints: List<Pair<Graha, Int>>,
        refLat: Double,
        refLon: Double,
        ayanamsaType: AyanamsaType,
        nodeType: NodeType
    ): Long {
        var t = endMs
        while (t >= insideProbe) {
            val jdUt = EphemerisEngine.epochMillisToJulianDayUt(t)
            if (constraints.all { (g, r) ->
                    EphemerisEngine.grahaSiderealRasi(g, jdUt, refLat, refLon, ayanamsaType, nodeType) == r
                }
            ) {
                return if (t == endMs) endMs else binarySearchEdge(
                    t + 3_600_000L, t, constraints, refLat, refLon, ayanamsaType, nodeType
                )
            }
            t -= 3_600_000L
        }
        return endMs
    }

    private fun mergeWindows(windows: List<RawWindow>, gapToleranceMs: Long): List<RawWindow> {
        if (windows.isEmpty()) return emptyList()
        val sorted = windows.sortedBy { it.startMs }
        val result = ArrayList<RawWindow>()
        var cur = sorted.first()
        for (i in 1 until sorted.size) {
            val next = sorted[i]
            if (next.startMs <= cur.endMs + gapToleranceMs) {
                cur = cur.copy(endMs = maxOf(cur.endMs, next.endMs), score = maxOf(cur.score, next.score))
            } else {
                result += cur
                cur = next
            }
        }
        result += cur
        return result
    }
}
