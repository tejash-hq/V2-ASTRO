package com.example.astro

import androidx.compose.runtime.Immutable
import kotlin.math.floor

@Immutable
data class DashaBalance(
    val lord: Graha,
    val years: Int,
    val months: Int,
    val days: Int,
    val totalRemainingYears: Double
)

@Immutable
data class DashaNode(
    val id: String,
    val level: Int, // 1=Maha, 2=Bhukti, 3=Antaram, 4=Sookshma, 5=Prana
    val lord: Graha,
    val fullStartMillis: Long,
    val startMillis: Long, // Clamped to >= birthEpochMillis for clean display
    val endMillis: Long,
    val durationYears: Double,
    val pathLords: List<Graha>
) {
    val durationMillis: Long get() = (endMillis - startMillis).coerceAtLeast(1L)
    val fullDurationMillis: Long get() = (endMillis - fullStartMillis).coerceAtLeast(1L)

    fun contains(timestampMillis: Long): Boolean =
        timestampMillis >= startMillis && timestampMillis < endMillis

    fun progressFraction(nowMillis: Long): Float {
        if (nowMillis < startMillis) return 0f
        if (nowMillis >= endMillis) return 1f
        return ((nowMillis - startMillis).toDouble() / durationMillis.toDouble())
            .toFloat()
            .coerceIn(0f, 1f)
    }
}

@Immutable
data class ActiveDashaPath(
    val maha: DashaNode,
    val bhukti: DashaNode,
    val antaram: DashaNode
)

@Immutable
data class VimshottariTree(
    val birthEpochMillis: Long,
    val birthNakshatra: NakshatraInfo,
    val birthPada: Int,
    val balanceAtBirth: DashaBalance,
    val mahadashas: List<DashaNode>
)

/**
 * 120-Year 5-Level Vimshottari Dasha Engine driven strictly by sidereal Moon longitude.
 * Levels 4 (Sookshma) and 5 (Prana) are generated lazily on demand.
 */
object VimshottariDashaEngine {

    const val DAYS_PER_YEAR = 365.25636
    const val MS_PER_DAY = 86_400_000.0
    const val MS_PER_YEAR = DAYS_PER_YEAR * MS_PER_DAY
    private const val TOTAL_YEARS = 120.0
    private const val NAKSHATRA_SPAN_DEG = 360.0 / 27.0 // 13°20'

    val DASHA_SEQUENCE: List<Pair<Graha, Double>> = listOf(
        Graha.KETU to 7.0,
        Graha.VENUS to 20.0,
        Graha.SUN to 6.0,
        Graha.MOON to 10.0,
        Graha.MARS to 7.0,
        Graha.RAHU to 18.0,
        Graha.JUPITER to 16.0,
        Graha.SATURN to 19.0,
        Graha.MERCURY to 17.0
    )

    private val LORD_TO_INDEX: Map<Graha, Int> =
        DASHA_SEQUENCE.mapIndexed { index, pair -> pair.first to index }.toMap()

    fun buildTree(birthEpochMillis: Long, moonSiderealLongitude: Double): VimshottariTree {
        val normMoon = EphemerisEngine.normalize360(moonSiderealLongitude)
        val nakIdx = floor(normMoon / NAKSHATRA_SPAN_DEG).toInt().coerceIn(0, 26)
        val nak = AstroConstants.NAKSHATRAS[nakIdx]
        val degIntoNak = normMoon - nakIdx * NAKSHATRA_SPAN_DEG
        val pada = (floor(degIntoNak / (NAKSHATRA_SPAN_DEG / 4.0)).toInt() + 1).coerceIn(1, 4)

        val elapsedFraction = (degIntoNak / NAKSHATRA_SPAN_DEG).coerceIn(0.0, 1.0)
        val remainingFraction = (1.0 - elapsedFraction).coerceIn(0.0, 1.0)

        val startSeqIndex = LORD_TO_INDEX.getValue(nak.lord)
        val firstLordYears = DASHA_SEQUENCE[startSeqIndex].second
        val remainingYears = remainingFraction * firstLordYears
        val balance = decomposeYearsToYMD(nak.lord, remainingYears)

        val mahadashas = ArrayList<DashaNode>(9)
        var cursorFullStart = birthEpochMillis - (elapsedFraction * firstLordYears * MS_PER_YEAR).toLong()

        for (i in 0 until 9) {
            val (lord, years) = DASHA_SEQUENCE[(startSeqIndex + i) % 9]
            val fullEnd = cursorFullStart + (years * MS_PER_YEAR).toLong()
            val clampedStart = maxOf(cursorFullStart, birthEpochMillis)
            val actualDurationYears = (fullEnd - clampedStart).toDouble() / MS_PER_YEAR
            mahadashas += DashaNode(
                id = "L1_${i}_${lord.id}",
                level = 1,
                lord = lord,
                fullStartMillis = cursorFullStart,
                startMillis = clampedStart,
                endMillis = fullEnd,
                durationYears = actualDurationYears,
                pathLords = listOf(lord)
            )
            cursorFullStart = fullEnd
        }

        return VimshottariTree(
            birthEpochMillis = birthEpochMillis,
            birthNakshatra = nak,
            birthPada = pada,
            balanceAtBirth = balance,
            mahadashas = mahadashas
        )
    }

    /**
     * Lazily computes child sub-periods (Bhukti, Antaram, Sookshma, or Prana) for a parent DashaNode.
     * childDuration = parentFullDuration * (lordYears / 120.0)
     */
    fun computeChildren(parent: DashaNode, birthEpochMillis: Long): List<DashaNode> {
        if (parent.level >= 5) return emptyList()
        val nextLevel = parent.level + 1
        val startSeqIndex = LORD_TO_INDEX[parent.lord] ?: return emptyList()
        val parentFullSpanMs = parent.fullDurationMillis.toDouble()
        val children = ArrayList<DashaNode>(9)
        var cursor = parent.fullStartMillis

        for (i in 0 until 9) {
            val (lord, years) = DASHA_SEQUENCE[(startSeqIndex + i) % 9]
            val childSpanMs = (parentFullSpanMs * (years / TOTAL_YEARS)).toLong()
            val childEnd = if (i == 8) parent.endMillis else cursor + childSpanMs
            if (childEnd > birthEpochMillis) {
                val clampedStart = maxOf(cursor, birthEpochMillis)
                children += DashaNode(
                    id = "${parent.id}_L${nextLevel}_${i}_${lord.id}",
                    level = nextLevel,
                    lord = lord,
                    fullStartMillis = cursor,
                    startMillis = clampedStart,
                    endMillis = childEnd,
                    durationYears = (childEnd - clampedStart).toDouble() / MS_PER_YEAR,
                    pathLords = parent.pathLords + lord
                )
            }
            cursor = childEnd
        }
        return children
    }

    /**
     * Resolves Mahadasha -> Bhukti -> Antaram active at [targetMillis] (levels 1..3 only).
     */
    fun findActiveAntaramPath(tree: VimshottariTree, targetMillis: Long): ActiveDashaPath? {
        val maha = tree.mahadashas.firstOrNull { it.contains(targetMillis) } ?: return null
        val bhuktis = computeChildren(maha, tree.birthEpochMillis)
        val bhukti = bhuktis.firstOrNull { it.contains(targetMillis) } ?: return null
        val antarams = computeChildren(bhukti, tree.birthEpochMillis)
        val antaram = antarams.firstOrNull { it.contains(targetMillis) } ?: return null
        return ActiveDashaPath(maha, bhukti, antaram)
    }

    fun decomposeYearsToYMD(lord: Graha, yearsDouble: Double): DashaBalance {
        val totalDays = (yearsDouble * DAYS_PER_YEAR).coerceAtLeast(0.0)
        val y = floor(totalDays / DAYS_PER_YEAR).toInt()
        val remAfterYears = totalDays - y * DAYS_PER_YEAR
        val avgDaysPerMonth = DAYS_PER_YEAR / 12.0
        val m = floor(remAfterYears / avgDaysPerMonth).toInt().coerceIn(0, 11)
        val d = floor(remAfterYears - m * avgDaysPerMonth).toInt().coerceIn(0, 30)
        return DashaBalance(lord, y, m, d, yearsDouble)
    }
}
