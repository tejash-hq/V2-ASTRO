package com.example.astro

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicLong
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
 * Multi-Core Parallel 4-Stage Hierarchical Reverse Time-Machine Search Engine.
 * Partitions coarse/medium planetary scans across available CPU cores (2..8) on Dispatchers.Default,
 * merges boundary windows seamlessly across chunk edges, uses zero-allocation primitive constraint
 * arrays + precomputed jdTt/ayanamsa/nutation per timestamp, and reports 50ms-throttled atomic progress.
 *
 * Step 1 (2d): Slow planets (Saturn, Rahu/Ketu, Jupiter) with ±2 day boundary padding (Multi-Core).
 * Step 2 (6h): Inner planets (Mars, Sun, Venus, Mercury) (Multi-Core).
 * Step 3 (2h + 5m binary search): Moon filter & exact boundary refinement.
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
    private const val PROGRESS_THROTTLE_NS = 50_000_000L // 50ms

    private val SLOW_GRAHAS = arrayOf(Graha.SATURN, Graha.RAHU, Graha.KETU, Graha.JUPITER)
    private val MEDIUM_GRAHAS = arrayOf(Graha.MARS, Graha.SUN, Graha.VENUS, Graha.MERCURY)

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

    private class ConstraintSet(
        val grahas: Array<Graha>,
        val targetRasis: IntArray,
        val needsNutation: Boolean
    ) {
        val size: Int get() = grahas.size
        val isEmpty: Boolean get() = grahas.isEmpty()
        val isNotEmpty: Boolean get() = grahas.isNotEmpty()
    }

    private fun buildConstraintSet(pairs: List<Pair<Graha, Int>>): ConstraintSet {
        val grahas = Array(pairs.size) { pairs[it].first }
        val rasis = IntArray(pairs.size) { pairs[it].second }
        var needsNut = false
        for (i in grahas.indices) {
            val g = grahas[i]
            if (g != Graha.RAHU && g != Graha.KETU && g != Graha.LAGNA) {
                needsNut = true
                break
            }
        }
        return ConstraintSet(grahas, rasis, needsNut)
    }

    /**
     * Zero-allocation multi-graha matcher: computes jdTt, ayanamsa, and nutation deltaPsi ONCE per timestamp.
     */
    private fun matchesAllConstraints(
        epochMs: Long,
        constraints: ConstraintSet,
        refLat: Double,
        refLon: Double,
        ayanamsaType: AyanamsaType,
        nodeType: NodeType
    ): Boolean {
        val jdUt = EphemerisEngine.epochMillisToJulianDayUt(epochMs)
        val jdTt = EphemerisEngine.julianDayTtFromUt(jdUt)
        val ayanamsa = EphemerisEngine.ayanamsaDegrees(jdTt, ayanamsaType)
        val deltaPsi = if (constraints.needsNutation) EphemerisEngine.computeNutationDeltaPsiDeg(jdTt) else 0.0
        val grahas = constraints.grahas
        val targets = constraints.targetRasis
        for (i in grahas.indices) {
            val rasi = EphemerisEngine.grahaSiderealRasiPrecomputed(
                graha = grahas[i],
                jdUt = jdUt,
                jdTt = jdTt,
                ayanamsaDeg = ayanamsa,
                deltaPsiDeg = deltaPsi,
                latDeg = refLat,
                lonDeg = refLon,
                nodeType = nodeType
            )
            if (rasi != targets[i]) return false
        }
        return true
    }

    /**
     * Zero-allocation match counter for partial fallback search.
     */
    private fun countMatchedConstraints(
        epochMs: Long,
        constraints: ConstraintSet,
        refLat: Double,
        refLon: Double,
        ayanamsaType: AyanamsaType,
        nodeType: NodeType
    ): Int {
        val jdUt = EphemerisEngine.epochMillisToJulianDayUt(epochMs)
        val jdTt = EphemerisEngine.julianDayTtFromUt(jdUt)
        val ayanamsa = EphemerisEngine.ayanamsaDegrees(jdTt, ayanamsaType)
        val deltaPsi = if (constraints.needsNutation) EphemerisEngine.computeNutationDeltaPsiDeg(jdTt) else 0.0
        val grahas = constraints.grahas
        val targets = constraints.targetRasis
        var matched = 0
        for (i in grahas.indices) {
            val rasi = EphemerisEngine.grahaSiderealRasiPrecomputed(
                graha = grahas[i],
                jdUt = jdUt,
                jdTt = jdTt,
                ayanamsaDeg = ayanamsa,
                deltaPsiDeg = deltaPsi,
                latDeg = refLat,
                lonDeg = refLon,
                nodeType = nodeType
            )
            if (rasi == targets[i]) matched++
        }
        return matched
    }

    /** Lock-free 50ms-throttled progress emitter safe across concurrent multi-core workers. */
    private class AtomicProgressEmitter(private val onProgress: (Float) -> Unit) {
        private val lastEmitNano = AtomicLong(0L)

        fun tryEmit(progress: Float) {
            val now = System.nanoTime()
            val prev = lastEmitNano.get()
            if (now - prev >= PROGRESS_THROTTLE_NS && lastEmitNano.compareAndSet(prev, now)) {
                onProgress(progress.coerceIn(0f, 1f))
            }
        }

        fun emitImmediate(progress: Float) {
            lastEmitNano.set(System.nanoTime())
            onProgress(progress.coerceIn(0f, 1f))
        }
    }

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
        val emitter = AtomicProgressEmitter(onProgress)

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
                emitter = emitter
            )
        } else {
            emptyList()
        }

        if (exactResults.isNotEmpty()) {
            emitter.emitImmediate(1f)
            return@withContext TimeMachineSearchResult(
                matches = exactResults.take(MAX_RESULTS_RETURNED),
                isPartialFallback = false,
                totalFoundBeforeCap = exactResults.size
            )
        }

        if (!allowPartialFallback) {
            emitter.emitImmediate(1f)
            return@withContext TimeMachineSearchResult(emptyList(), false, 0)
        }

        // Auto-fallback or override: Multi-core parallel partial-match scan finding highest matching windows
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
            emitter = emitter
        )
        emitter.emitImmediate(1f)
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
        emitter: AtomicProgressEmitter
    ): List<TimeMachineMatch> {
        val coreChunks = Runtime.getRuntime().availableProcessors().coerceIn(2, 8)
        val slowSet = buildConstraintSet(slowConstraints)

        // ---- STEP 1 (2-day step, Multi-Core Parallel): Slow planets with ±2 day boundary padding ----
        val slowWindows = if (slowSet.isEmpty) {
            emitter.tryEmit(0.25f)
            listOf(RawWindow(rangeStart, rangeEnd, 0))
        } else {
            val totalSteps = (((rangeEnd - rangeStart) / TWO_DAYS_MS) + 1L).coerceAtLeast(1L)
            val chunkCount = if (totalSteps >= coreChunks * 4L) coreChunks else 1
            val stepsPerChunk = (totalSteps + chunkCount - 1L) / chunkCount
            val completedSteps = AtomicLong(0L)

            val chunkWindows = coroutineScope {
                (0 until chunkCount).map { chunkIdx ->
                    async(Dispatchers.Default) {
                        val startStep = chunkIdx * stepsPerChunk
                        val endStep = minOf(totalSteps - 1L, (chunkIdx + 1L) * stepsPerChunk - 1L)
                        if (startStep > endStep) return@async emptyList<RawWindow>()

                        val localFound = ArrayList<RawWindow>()
                        var t = rangeStart + startStep * TWO_DAYS_MS
                        val chunkEndMs = minOf(rangeEnd, rangeStart + endStep * TWO_DAYS_MS)
                        var inWindow = false
                        var winStart = t
                        var localSteps = 0L

                        while (t <= chunkEndMs) {
                            if ((localSteps and 63L) == 0L) {
                                currentCoroutineContext().ensureActive()
                                if (localSteps > 0L) {
                                    val done = completedSteps.addAndGet(64L)
                                    emitter.tryEmit(0.02f + 0.30f * (done.toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f))
                                }
                            }
                            val matchAll = matchesAllConstraints(t, slowSet, refLat, refLon, ayanamsaType, nodeType)
                            if (matchAll) {
                                if (!inWindow) {
                                    inWindow = true
                                    winStart = (t - TWO_DAYS_MS).coerceAtLeast(rangeStart)
                                }
                            } else if (inWindow) {
                                inWindow = false
                                val winEnd = (t + TWO_DAYS_MS).coerceAtMost(rangeEnd)
                                localFound += RawWindow(winStart, winEnd, slowSet.size)
                            }
                            t += TWO_DAYS_MS
                            localSteps++
                        }
                        if (inWindow) {
                            val paddedEnd = (chunkEndMs + TWO_DAYS_MS).coerceAtMost(rangeEnd)
                            localFound += RawWindow(winStart, paddedEnd, slowSet.size)
                        }
                        val rem = localSteps and 63L
                        if (rem > 0L) {
                            val done = completedSteps.addAndGet(rem)
                            emitter.tryEmit(0.02f + 0.30f * (done.toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f))
                        }
                        localFound
                    }
                }.awaitAll()
            }

            val allSlow = ArrayList<RawWindow>()
            for (list in chunkWindows) allSlow.addAll(list)
            // Seamless merge across chunk boundaries
            mergeWindows(allSlow, TWO_DAYS_MS * 2L)
        }

        if (slowWindows.isEmpty()) return emptyList()

        // ---- STEP 2 (6-hour step, Multi-Core Parallel): Slow + Medium (Mars, Sun, Venus, Mercury) ----
        val slowAndMedSet = buildConstraintSet(slowConstraints + mediumConstraints)
        val mergedMed = if (slowAndMedSet.isEmpty) {
            slowWindows
        } else {
            // Partition either a single wide window into coreChunks slices, or split slowWindows into coreChunks buckets
            val workUnits: List<List<RawWindow>> = if (slowWindows.size == 1) {
                val single = slowWindows[0]
                val totalMedSteps = (((single.endMs - single.startMs) / SIX_HOURS_MS) + 1L).coerceAtLeast(1L)
                if (totalMedSteps >= coreChunks * 8L) {
                    val stepsPerChunk = (totalMedSteps + coreChunks - 1L) / coreChunks
                    (0 until coreChunks).mapNotNull { idx ->
                        val sStep = idx * stepsPerChunk
                        val eStep = minOf(totalMedSteps - 1L, (idx + 1L) * stepsPerChunk - 1L)
                        if (sStep > eStep) null
                        else listOf(
                            RawWindow(
                                startMs = single.startMs + sStep * SIX_HOURS_MS,
                                endMs = minOf(single.endMs, single.startMs + eStep * SIX_HOURS_MS),
                                score = single.score
                            )
                        )
                    }
                } else {
                    listOf(slowWindows)
                }
            } else {
                val buckets = minOf(coreChunks, slowWindows.size)
                val perBucket = (slowWindows.size + buckets - 1) / buckets
                slowWindows.chunked(perBucket)
            }

            val totalMedStepsAll = workUnits.sumOf { bucket ->
                bucket.sumOf { w -> (((w.endMs - w.startMs) / SIX_HOURS_MS) + 1L).coerceAtLeast(1L) }
            }.coerceAtLeast(1L)
            val completedMedSteps = AtomicLong(0L)

            val medChunkResults = coroutineScope {
                workUnits.map { bucket ->
                    async(Dispatchers.Default) {
                        val localMed = ArrayList<RawWindow>()
                        for (win in bucket) {
                            currentCoroutineContext().ensureActive()
                            var t = win.startMs
                            var inMatch = false
                            var mStart = win.startMs
                            var iter = 0L
                            while (t <= win.endMs) {
                                if ((iter and 63L) == 0L) {
                                    currentCoroutineContext().ensureActive()
                                    if (iter > 0L) {
                                        val done = completedMedSteps.addAndGet(64L)
                                        emitter.tryEmit(
                                            0.32f + 0.28f * (done.toFloat() / totalMedStepsAll.toFloat()).coerceIn(0f, 1f)
                                        )
                                    }
                                }
                                val ok = matchesAllConstraints(t, slowAndMedSet, refLat, refLon, ayanamsaType, nodeType)
                                if (ok) {
                                    if (!inMatch) {
                                        inMatch = true
                                        mStart = (t - SIX_HOURS_MS).coerceAtLeast(rangeStart)
                                    }
                                } else if (inMatch) {
                                    inMatch = false
                                    localMed += RawWindow(mStart, (t + SIX_HOURS_MS).coerceAtMost(rangeEnd), slowAndMedSet.size)
                                    if (localMed.size > MAX_RESULTS_RETURNED * 4 && moonConstraint == null && lagnaConstraint == null) {
                                        break
                                    }
                                }
                                t += SIX_HOURS_MS
                                iter++
                            }
                            if (inMatch) {
                                val paddedEnd = (win.endMs + SIX_HOURS_MS).coerceAtMost(rangeEnd)
                                localMed += RawWindow(mStart, paddedEnd, slowAndMedSet.size)
                            }
                            val rem = iter and 63L
                            if (rem > 0L) {
                                val done = completedMedSteps.addAndGet(rem)
                                emitter.tryEmit(
                                    0.32f + 0.28f * (done.toFloat() / totalMedStepsAll.toFloat()).coerceIn(0f, 1f)
                                )
                            }
                        }
                        localMed
                    }
                }.awaitAll()
            }

            val allMed = ArrayList<RawWindow>()
            for (list in medChunkResults) allMed.addAll(list)
            // Seamless merge across chunk edges
            mergeWindows(allMed, SIX_HOURS_MS * 2L)
        }

        if (mergedMed.isEmpty()) return emptyList()

        // ---- STEP 3 (2-hour step + 5-min binary search): Moon & exact boundary refinement ----
        val allNonLagnaList = if (moonConstraint != null) {
            slowConstraints + mediumConstraints + (Graha.MOON to moonConstraint)
        } else {
            slowConstraints + mediumConstraints
        }
        val allNonLagnaSet = buildConstraintSet(allNonLagnaList)
        val refinedPlanetWindows = ArrayList<RawWindow>()

        for ((idx, win) in mergedMed.withIndex()) {
            currentCoroutineContext().ensureActive()
            emitter.tryEmit(0.60f + 0.22f * (idx.toFloat() / mergedMed.size.coerceAtLeast(1)))

            if (moonConstraint != null) {
                var t = win.startMs
                var inMatch = false
                var mStart = win.startMs
                var iter = 0
                while (t <= win.endMs) {
                    if ((iter++ and 63) == 0) currentCoroutineContext().ensureActive()
                    val ok = matchesAllConstraints(t, allNonLagnaSet, refLat, refLon, ayanamsaType, nodeType)
                    if (ok) {
                        if (!inMatch) {
                            inMatch = true
                            mStart = binarySearchEdge(
                                outsideMs = (t - TWO_HOURS_MS).coerceAtLeast(rangeStart),
                                insideMs = t,
                                constraints = allNonLagnaSet,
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
                            constraints = allNonLagnaSet,
                            refLat = refLat,
                            refLon = refLon,
                            ayanamsaType = ayanamsaType,
                            nodeType = nodeType
                        )
                        refinedPlanetWindows += RawWindow(mStart, mEnd, allNonLagnaSet.size)
                        if (refinedPlanetWindows.size >= MAX_RESULTS_RETURNED * 2 && lagnaConstraint == null) break
                    }
                    t += TWO_HOURS_MS
                }
                if (inMatch) {
                    refinedPlanetWindows += RawWindow(mStart, win.endMs, allNonLagnaSet.size)
                }
            } else if (allNonLagnaSet.isNotEmpty) {
                // Refine entry/exit boundaries to 5-minute precision
                val probeMid = win.startMs + (win.endMs - win.startMs) / 2L
                val refinedStart = refineWindowStart(win.startMs, probeMid, allNonLagnaSet, refLat, refLon, ayanamsaType, nodeType)
                val refinedEnd = refineWindowEnd(probeMid, win.endMs, allNonLagnaSet, refLat, refLon, ayanamsaType, nodeType)
                if (refinedStart <= refinedEnd) {
                    refinedPlanetWindows += RawWindow(refinedStart, refinedEnd, allNonLagnaSet.size)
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
            emitter.tryEmit(0.82f + 0.16f * (idx.toFloat() / cleanPlanetWindows.size.coerceAtLeast(1)))
            var t = win.startMs
            var inLagna = false
            var lStart = t
            var iter = 0
            while (t <= win.endMs) {
                if ((iter++ and 127) == 0) currentCoroutineContext().ensureActive()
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

    private class PartialChunkResult(
        val bestScore: Int,
        val timestamps: LongArray
    )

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
        emitter: AtomicProgressEmitter
    ): List<TimeMachineMatch> {
        if (nonLagnaConstraints.isEmpty()) return emptyList()
        val constraintSet = buildConstraintSet(nonLagnaConstraints)

        // Adaptive coarse step: 1 day for <= 60y, 2 days for wider ranges
        val spanYears = ((rangeEnd - rangeStart) / (365.25 * 86_400_000.0)).coerceAtLeast(1.0)
        val stepMs = if (spanYears > 60.0) TWO_DAYS_MS else 86_400_000L
        val totalSteps = (((rangeEnd - rangeStart) / stepMs) + 1L).coerceAtLeast(1L)
        val coreChunks = Runtime.getRuntime().availableProcessors().coerceIn(2, 8)
        val chunkCount = if (totalSteps >= coreChunks * 4L) coreChunks else 1
        val stepsPerChunk = (totalSteps + chunkCount - 1L) / chunkCount
        val completedSteps = AtomicLong(0L)
        val lagnaBonus = if (lagnaConstraint != null) 1 else 0

        val chunkResults = coroutineScope {
            (0 until chunkCount).map { chunkIdx ->
                async(Dispatchers.Default) {
                    val startStep = chunkIdx * stepsPerChunk
                    val endStep = minOf(totalSteps - 1L, (chunkIdx + 1L) * stepsPerChunk - 1L)
                    if (startStep > endStep) return@async PartialChunkResult(0, LongArray(0))

                    var bestScore = 0
                    var buf = LongArray(32)
                    var count = 0
                    var t = rangeStart + startStep * stepMs
                    val chunkEndMs = minOf(rangeEnd, rangeStart + endStep * stepMs)
                    var localSteps = 0L

                    while (t <= chunkEndMs) {
                        if ((localSteps and 63L) == 0L) {
                            currentCoroutineContext().ensureActive()
                            if (localSteps > 0L) {
                                val done = completedSteps.addAndGet(64L)
                                emitter.tryEmit(0.10f + 0.80f * (done.toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                        val matched = countMatchedConstraints(t, constraintSet, refLat, refLon, ayanamsaType, nodeType)
                        val effectiveScore = matched + lagnaBonus
                        if (effectiveScore > bestScore && matched > 0) {
                            bestScore = effectiveScore
                            count = 0
                            buf[count++] = t
                        } else if (effectiveScore == bestScore && bestScore > 0) {
                            if (count == buf.size) buf = buf.copyOf(buf.size * 2)
                            buf[count++] = t
                        }
                        t += stepMs
                        localSteps++
                    }
                    val rem = localSteps and 63L
                    if (rem > 0L) {
                        val done = completedSteps.addAndGet(rem)
                        emitter.tryEmit(0.10f + 0.80f * (done.toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f))
                    }
                    PartialChunkResult(bestScore, buf.copyOf(count))
                }
            }.awaitAll()
        }

        var globalBest = 0
        for (cr in chunkResults) {
            if (cr.bestScore > globalBest) globalBest = cr.bestScore
        }
        if (globalBest <= 0) return emptyList()

        // Merge consecutive timestamps across ordered chunks seamlessly (boundary windows never split)
        val merged = ArrayList<TimeMachineMatch>()
        var hasActive = false
        var wStart = 0L
        var wEnd = 0L

        for (cr in chunkResults) {
            if (cr.bestScore != globalBest) continue
            val tsArr = cr.timestamps
            for (i in tsArr.indices) {
                val ts = tsArr[i]
                if (!hasActive) {
                    hasActive = true
                    wStart = ts
                    wEnd = ts + stepMs
                } else if (ts <= wEnd + stepMs) {
                    wEnd = ts + stepMs
                } else {
                    merged += TimeMachineMatch(
                        startMillis = wStart,
                        endMillis = wEnd.coerceAtMost(rangeEnd),
                        matchedCount = globalBest.coerceAtMost(totalConstraints),
                        totalConstraints = totalConstraints,
                        isPartial = true
                    )
                    wStart = ts
                    wEnd = ts + stepMs
                    if (merged.size >= MAX_RESULTS_RETURNED) return merged
                }
            }
        }
        if (hasActive && merged.size < MAX_RESULTS_RETURNED) {
            merged += TimeMachineMatch(
                startMillis = wStart,
                endMillis = wEnd.coerceAtMost(rangeEnd),
                matchedCount = globalBest.coerceAtMost(totalConstraints),
                totalConstraints = totalConstraints,
                isPartial = true
            )
        }
        return merged
    }

    private fun binarySearchEdge(
        outsideMs: Long,
        insideMs: Long,
        constraints: ConstraintSet,
        refLat: Double,
        refLon: Double,
        ayanamsaType: AyanamsaType,
        nodeType: NodeType
    ): Long {
        var out = outsideMs
        var ins = insideMs
        while (abs(ins - out) > FIVE_MINUTES_MS) {
            val mid = out + (ins - out) / 2L
            val ok = matchesAllConstraints(mid, constraints, refLat, refLon, ayanamsaType, nodeType)
            if (ok) ins = mid else out = mid
        }
        return ins
    }

    private fun refineWindowStart(
        startMs: Long,
        insideProbe: Long,
        constraints: ConstraintSet,
        refLat: Double,
        refLon: Double,
        ayanamsaType: AyanamsaType,
        nodeType: NodeType
    ): Long {
        var t = startMs
        while (t <= insideProbe) {
            if (matchesAllConstraints(t, constraints, refLat, refLon, ayanamsaType, nodeType)) {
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
        constraints: ConstraintSet,
        refLat: Double,
        refLon: Double,
        ayanamsaType: AyanamsaType,
        nodeType: NodeType
    ): Long {
        var t = endMs
        while (t >= insideProbe) {
            if (matchesAllConstraints(t, constraints, refLat, refLon, ayanamsaType, nodeType)) {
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
        var cur = sorted[0]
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
