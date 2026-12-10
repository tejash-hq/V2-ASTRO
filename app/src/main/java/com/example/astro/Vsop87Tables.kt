package com.example.astro

import kotlin.math.cos

/**
 * Truncated high-precision VSOP87D heliocentric series (Bretagnon & Francou / Meeus Appendix III),
 * IAU 1980 Nutation series (Meeus Ch. 22), and ELP-2000 Lunar periodic terms (Meeus Ch. 47).
 * Units for VSOP87D: A in 1e-8 rad (for L, B) or 1e-8 AU (for R), B in radians, C in rad / Julian millennium.
 */
object Vsop87Tables {

    class Term(val a: Double, val b: Double, val c: Double)

    fun sumSeries(terms: Array<Term>, tau: Double): Double {
        var s = 0.0
        for (i in terms.indices) {
            val t = terms[i]
            s += t.a * cos(t.b + t.c * tau)
        }
        return s
    }

    // ---- EARTH (Heliocentric Ecliptic of Date, VSOP87D) ----
    val EARTH_L0 = arrayOf(
        Term(175347046.0, 0.0, 0.0),
        Term(3341656.0, 4.6692568, 6283.0758500),
        Term(34894.0, 4.62610, 12566.15170),
        Term(3497.0, 2.7441, 5753.3849),
        Term(3418.0, 2.8289, 3.5231),
        Term(3136.0, 3.6277, 77713.7715),
        Term(2676.0, 4.4181, 7860.4194),
        Term(2343.0, 6.1352, 3930.2097),
        Term(1324.0, 0.7425, 11506.7698),
        Term(1273.0, 2.0371, 529.6910),
        Term(1199.0, 1.1096, 1577.3435),
        Term(990.0, 5.233, 5884.927),
        Term(902.0, 2.045, 26.298),
        Term(857.0, 3.508, 398.149),
        Term(780.0, 1.179, 5223.694),
        Term(753.0, 2.533, 5507.553),
        Term(505.0, 4.583, 18849.228),
        Term(492.0, 4.205, 775.523),
        Term(357.0, 2.920, 0.067),
        Term(317.0, 5.849, 11790.629),
        Term(284.0, 1.899, 796.298),
        Term(271.0, 0.315, 10977.079),
        Term(243.0, 0.345, 5486.778),
        Term(206.0, 4.806, 2544.314),
        Term(205.0, 1.869, 5573.143),
        Term(202.0, 2.458, 6069.777),
        Term(156.0, 0.833, 213.299),
        Term(132.0, 3.411, 2942.463),
        Term(126.0, 1.083, 20.775),
        Term(115.0, 0.645, 0.980),
        Term(103.0, 0.636, 4694.003),
        Term(102.0, 0.976, 15720.839),
        Term(102.0, 4.267, 7.114),
        Term(99.0, 6.21, 2146.17),
        Term(98.0, 0.68, 155.42),
        Term(86.0, 5.98, 161000.69),
        Term(85.0, 1.30, 6275.96),
        Term(85.0, 3.67, 71430.70),
        Term(80.0, 1.81, 17260.15),
        Term(79.0, 3.04, 12036.46)
    )
    val EARTH_L1 = arrayOf(
        Term(628331966747.0, 0.0, 0.0),
        Term(206059.0, 2.678235, 6283.075850),
        Term(4303.0, 2.6351, 12566.1517),
        Term(425.0, 1.590, 3.523),
        Term(119.0, 5.796, 26.298),
        Term(109.0, 2.966, 1577.344),
        Term(93.0, 2.59, 18849.23),
        Term(72.0, 1.14, 529.69),
        Term(68.0, 1.87, 398.15),
        Term(67.0, 4.41, 5507.55),
        Term(59.0, 2.89, 5223.69),
        Term(56.0, 2.17, 155.42)
    )
    val EARTH_L2 = arrayOf(
        Term(52919.0, 0.0, 0.0),
        Term(8720.0, 1.0721, 6283.0758),
        Term(309.0, 0.867, 12566.152),
        Term(27.0, 0.05, 3.52),
        Term(16.0, 5.19, 26.30)
    )
    val EARTH_L3 = arrayOf(
        Term(289.0, 5.844, 6283.076),
        Term(35.0, 0.0, 0.0),
        Term(17.0, 5.49, 12566.15)
    )
    val EARTH_B0 = arrayOf(
        Term(280.0, 3.199, 84334.662),
        Term(102.0, 5.422, 5507.553),
        Term(80.0, 3.88, 5223.69),
        Term(44.0, 3.70, 2352.87),
        Term(32.0, 4.00, 1577.34)
    )
    val EARTH_B1 = arrayOf(
        Term(9.0, 3.90, 5507.55),
        Term(6.0, 1.73, 5223.69)
    )
    val EARTH_R0 = arrayOf(
        Term(100013989.0, 0.0, 0.0),
        Term(1670700.0, 3.0984635, 6283.0758500),
        Term(13956.0, 3.05525, 12566.15170),
        Term(3084.0, 5.1985, 77713.7715),
        Term(1628.0, 1.1739, 5753.3849),
        Term(1576.0, 2.8469, 7860.4194),
        Term(925.0, 5.453, 11506.770),
        Term(542.0, 4.564, 3930.210),
        Term(472.0, 3.661, 5884.927),
        Term(346.0, 0.964, 5507.553),
        Term(329.0, 5.900, 5223.694),
        Term(307.0, 0.299, 5573.143),
        Term(243.0, 4.273, 11790.629),
        Term(212.0, 5.847, 1577.344),
        Term(186.0, 5.022, 10977.079),
        Term(175.0, 3.012, 18849.228),
        Term(110.0, 5.055, 5486.778)
    )
    val EARTH_R1 = arrayOf(
        Term(103019.0, 1.107490, 6283.075850),
        Term(1721.0, 1.0644, 12566.1517),
        Term(702.0, 3.142, 0.000),
        Term(32.0, 1.02, 18849.23)
    )
    val EARTH_R2 = arrayOf(
        Term(4359.0, 5.7846, 6283.0758),
        Term(124.0, 5.579, 12566.152)
    )

    // ---- IAU 1980 Nutation Series (Meeus Ch. 22, Table 22.A - top 20 terms) ----
    // Columns: D, M, M', F, Omega, psi0 (0.0001"), psi1 (0.0001"/cy), eps0 (0.0001"), eps1 (0.0001"/cy)
    class NutationTerm(
        val d: Int, val m: Int, val mp: Int, val f: Int, val om: Int,
        val psi0: Double, val psi1: Double, val eps0: Double, val eps1: Double
    )

    val NUTATION_TERMS = arrayOf(
        NutationTerm(0, 0, 0, 0, 1, -171996.0, -174.2, 92025.0, 8.9),
        NutationTerm(-2, 0, 0, 2, 2, -13187.0, -1.6, 5736.0, -3.1),
        NutationTerm(0, 0, 0, 2, 2, -2274.0, -0.2, 977.0, -0.5),
        NutationTerm(0, 0, 0, 0, 2, 2062.0, 0.2, -895.0, 0.5),
        NutationTerm(0, 1, 0, 0, 0, 1426.0, -3.4, 54.0, -0.1),
        NutationTerm(0, 0, 1, 0, 0, 712.0, 0.1, -7.0, 0.0),
        NutationTerm(-2, 1, 0, 2, 2, -517.0, 1.2, 224.0, -0.6),
        NutationTerm(0, 0, 0, 2, 1, -386.0, -0.4, 200.0, 0.0),
        NutationTerm(0, 0, 1, 2, 2, -301.0, 0.0, 129.0, -0.1),
        NutationTerm(-2, -1, 0, 2, 2, 217.0, -0.5, -95.0, 0.3),
        NutationTerm(-2, 0, 1, 0, 0, -158.0, 0.0, 0.0, 0.0),
        NutationTerm(-2, 0, 0, 2, 1, 129.0, 0.1, -70.0, 0.0),
        NutationTerm(0, 0, -1, 2, 2, 123.0, 0.0, -53.0, 0.0),
        NutationTerm(2, 0, 0, 0, 0, 63.0, 0.0, 0.0, 0.0),
        NutationTerm(0, 0, 1, 0, 1, 63.0, 0.1, -33.0, 0.0),
        NutationTerm(2, 0, -1, 2, 2, -59.0, 0.0, 26.0, 0.0),
        NutationTerm(0, 0, -1, 0, 1, -58.0, -0.1, 32.0, 0.0),
        NutationTerm(0, 0, 1, 2, 1, -51.0, 0.0, 27.0, 0.0),
        NutationTerm(-2, 0, 2, 0, 0, 48.0, 0.0, 0.0, 0.0),
        NutationTerm(0, 0, -2, 2, 1, 46.0, 0.0, -24.0, 0.0)
    )

    // ---- ELP-2000 Lunar Longitude Periodic Terms (Meeus Ch. 47, Table 47.A - all 60 terms) ----
    // Columns: D, M, M', F, coeff (0.000001 deg)
    class MoonTerm(val d: Int, val m: Int, val mp: Int, val f: Int, val coeff: Double)

    val MOON_LONGITUDE_TERMS = arrayOf(
        MoonTerm(0, 0, 1, 0, 6288774.0),
        MoonTerm(2, 0, -1, 0, 1274027.0),
        MoonTerm(2, 0, 0, 0, 658314.0),
        MoonTerm(0, 0, 2, 0, 213618.0),
        MoonTerm(0, 1, 0, 0, -185116.0),
        MoonTerm(0, 0, 0, 2, -114332.0),
        MoonTerm(2, 0, -2, 0, 58793.0),
        MoonTerm(2, -1, -1, 0, 57066.0),
        MoonTerm(2, 0, 1, 0, 53322.0),
        MoonTerm(2, -1, 0, 0, 45758.0),
        MoonTerm(0, 1, -1, 0, -40923.0),
        MoonTerm(1, 0, 0, 0, -34720.0),
        MoonTerm(0, 1, 1, 0, -30383.0),
        MoonTerm(2, 0, 0, -2, 15327.0),
        MoonTerm(0, 0, 1, 2, -12528.0),
        MoonTerm(0, 0, 1, -2, 10980.0),
        MoonTerm(4, 0, -1, 0, 10675.0),
        MoonTerm(0, 0, 3, 0, 10034.0),
        MoonTerm(4, 0, -2, 0, 8548.0),
        MoonTerm(2, 1, -1, 0, -7888.0),
        MoonTerm(2, 1, 0, 0, -6766.0),
        MoonTerm(1, 0, -1, 0, -5163.0),
        MoonTerm(1, 1, 0, 0, 4987.0),
        MoonTerm(2, -1, 1, 0, 4036.0),
        MoonTerm(2, 0, 2, 0, 3994.0),
        MoonTerm(4, 0, 0, 0, 3861.0),
        MoonTerm(2, 0, -3, 0, 3665.0),
        MoonTerm(0, 1, -2, 0, -2689.0),
        MoonTerm(2, 0, -1, 2, -2602.0),
        MoonTerm(2, -1, -2, 0, 2390.0),
        MoonTerm(1, 0, 1, 0, -2348.0),
        MoonTerm(2, -2, 0, 0, 2236.0),
        MoonTerm(0, 1, 2, 0, -2120.0),
        MoonTerm(0, 2, 0, 0, -2069.0),
        MoonTerm(2, -2, -1, 0, 2048.0),
        MoonTerm(2, 0, 1, -2, -1773.0),
        MoonTerm(2, 0, 0, 2, -1595.0),
        MoonTerm(4, -1, -1, 0, 1215.0),
        MoonTerm(0, 0, 2, 2, -1110.0),
        MoonTerm(3, 0, -1, 0, -892.0),
        MoonTerm(2, 1, 1, 0, -810.0),
        MoonTerm(4, -1, -2, 0, 759.0),
        MoonTerm(0, 2, -1, 0, -713.0),
        MoonTerm(2, 2, -1, 0, -700.0),
        MoonTerm(2, 1, -2, 0, 691.0),
        MoonTerm(2, -1, 0, -2, 596.0),
        MoonTerm(4, 0, 1, 0, 549.0),
        MoonTerm(0, 0, 4, 0, 537.0),
        MoonTerm(4, -1, 0, 0, 520.0),
        MoonTerm(1, 0, -2, 0, -487.0),
        MoonTerm(2, 1, 0, -2, -399.0),
        MoonTerm(0, 0, 2, -2, -381.0),
        MoonTerm(1, 1, 1, 0, 351.0),
        MoonTerm(3, 0, -2, 0, -340.0),
        MoonTerm(4, 0, -3, 0, 330.0),
        MoonTerm(2, -1, 2, 0, 327.0),
        MoonTerm(0, 2, 1, 0, -323.0),
        MoonTerm(1, 1, -1, 0, 299.0),
        MoonTerm(2, 0, 3, 0, 294.0),
        MoonTerm(2, 0, -1, -2, 0.0)
    )
}
