package com.example.astro

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Pure Kotlin High-Precision Astronomical & Vedic Ephemeris Engine.
 * Implements VSOP87D & Jean Meeus Chapters 12, 22, 25, 32, 33, 47 for:
 * Sun, Moon, Mars, Mercury, Jupiter, Venus, Saturn, Rahu, Ketu, and Quadrant-Safe Ascendant (Lagna).
 *
 * Ultra-optimized with inline Horner polynomials, compile-time DEG_TO_RAD/RAD_TO_DEG constants,
 * and zero-allocation ThreadLocal primitive scratch arrays for GC-free Peyarchi & Time-Machine scans.
 */
object EphemerisEngine {

    private const val DEG_TO_RAD = PI / 180.0
    private const val RAD_TO_DEG = 180.0 / PI
    private const val MS_PER_DAY = 86_400_000.0
    private const val JD_UNIX_EPOCH = 2440587.5
    private const val JD_J2000 = 2451545.0
    private const val ONE_HOUR_IN_DAYS = 1.0 / 24.0
    private const val INV_3600 = 1.0 / 3600.0
    private const val INV_86400 = 1.0 / 86400.0
    private const val INV_36525 = 1.0 / 36525.0

    // Pre-divided Ayanamsa rates (deg / Julian century)
    private const val AYANAMSA_THIRUKANIDHA_RATE = (100.0 * 50.290966) / 3600.0
    private const val AYANAMSA_KP_RATE = (100.0 * 50.2388475) / 3600.0
    private const val AYANAMSA_BV_RAMAN_RATE = (100.0 * 50.29) / 3600.0

    // Per-thread reusable primitive scratch buffer (zero GC allocations on hot paths):
    // [0..2]: Earth J2000 XYZ, [3..5]: Planet J2000 XYZ, [6..8]: Nutation (deltaPsiDeg, deltaEpsDeg, trueObliquityDeg)
    private val scratchBuffer = ThreadLocal.withInitial { DoubleArray(9) }

    fun normalize360(deg: Double): Double {
        var r = deg % 360.0
        if (r < 0.0) r += 360.0
        return if (r >= 360.0) 0.0 else r
    }

    /** Signed shortest angular difference (next - prev) in (-180, +180]. */
    fun wrappedAngleDelta(nextDeg: Double, prevDeg: Double): Double {
        var d = (nextDeg - prevDeg) % 360.0
        if (d > 180.0) d -= 360.0
        if (d <= -180.0) d += 360.0
        return d
    }

    fun epochMillisToJulianDayUt(epochMillis: Long): Double =
        epochMillis.toDouble() / MS_PER_DAY + JD_UNIX_EPOCH

    /**
     * Espenak & Meeus polynomial approximations for Delta T (TT - UT) in seconds
     * evaluated via inline Horner's method.
     */
    fun deltaTSeconds(jdUt: Double): Double {
        val y = 2000.0 + (jdUt - JD_J2000) / 365.25
        return when {
            y < 1800.0 -> {
                val t = (y - 1700.0) * 0.01
                8.83 + t * (16.03 + t * (-5.9285 + t * 1.3336))
            }
            y < 1860.0 -> {
                val t = y - 1800.0
                13.72 + t * (
                    -0.332447 + t * (
                        0.0068612 + t * (
                            0.0041116 + t * (
                                -0.00037436 + t * (
                                    0.0000121272 + t * (
                                        -0.0000001699 + t * 0.000000000875
                                    )
                                )
                            )
                        )
                    )
                )
            }
            y < 1900.0 -> {
                val t = y - 1860.0
                7.62 + t * (
                    0.5737 + t * (
                        -0.251754 + t * (
                            0.01680668 + t * (
                                -0.0004473624 + t * (1.0 / 233174.0)
                            )
                        )
                    )
                )
            }
            y < 1920.0 -> {
                val t = y - 1900.0
                -2.79 + t * (1.494119 + t * (-0.0598939 + t * (0.0061966 + t * (-0.000197))))
            }
            y < 1941.0 -> {
                val t = y - 1920.0
                21.20 + t * (0.84493 + t * (-0.076100 + t * 0.0020936))
            }
            y < 1961.0 -> {
                val t = y - 1950.0
                29.07 + t * (0.407 + t * ((-1.0 / 233.0) + t * (1.0 / 2547.0)))
            }
            y < 1986.0 -> {
                val t = y - 1975.0
                45.45 + t * (1.067 + t * ((-1.0 / 260.0) + t * (-1.0 / 718.0)))
            }
            y < 2005.0 -> {
                val t = y - 2000.0
                63.86 + t * (
                    0.3345 + t * (
                        -0.060374 + t * (
                            0.0017275 + t * (0.000651814 + t * 0.00002373599)
                        )
                    )
                )
            }
            y < 2050.0 -> {
                val t = y - 2000.0
                62.92 + t * (0.32217 + t * 0.005589)
            }
            y < 2150.0 -> {
                val u = (y - 1820.0) * 0.01
                -20.0 + 32.0 * u * u - 0.5628 * (2150.0 - y)
            }
            else -> {
                val u = (y - 1820.0) * 0.01
                -20.0 + 32.0 * u * u
            }
        }
    }

    fun julianDayTtFromUt(jdUt: Double): Double = jdUt + deltaTSeconds(jdUt) * INV_86400

    fun julianCenturies(jd: Double): Double = (jd - JD_J2000) * INV_36525

    /**
     * Exact True Ayanamsa Offsets (degrees) to subtract from Apparent Tropical Longitude.
     * Includes Nutation in Longitude (deltaPsiDeg) to match Swiss Ephemeris / Drik Panchang (SE_SIDM_LAHIRI).
     */
    fun ayanamsaDegrees(
        jdTt: Double,
        type: AyanamsaType,
        deltaPsiDeg: Double = computeNutationDeltaPsiDeg(jdTt)
    ): Double {
        val t = (jdTt - JD_J2000) * INV_36525
        val mean = when (type) {
            AyanamsaType.THIRUKANIDHA -> 23.857092 + t * AYANAMSA_THIRUKANIDHA_RATE
            AyanamsaType.KP -> 23.729167 + t * AYANAMSA_KP_RATE
            AyanamsaType.BV_RAMAN -> 22.460148 + t * AYANAMSA_BV_RAMAN_RATE
        }
        return mean + deltaPsiDeg
    }

    data class NutationResult(
        val deltaPsiDeg: Double,
        val deltaEpsDeg: Double,
        val trueObliquityDeg: Double
    )

    /**
     * Zero-allocation Meeus Ch. 22 Nutation in Longitude (deltaPsi in degrees) using Horner's method.
     * Skips obliquity cosine summation when only ecliptic longitude is required.
     */
    fun computeNutationDeltaPsiDeg(jdTt: Double): Double {
        val t = (jdTt - JD_J2000) * INV_36525
        val d = normalize360(297.85036 + t * (445267.111480 + t * (-0.0019142 + t * (1.0 / 189474.0)))) * DEG_TO_RAD
        val m = normalize360(357.52772 + t * (35999.050340 + t * (-0.0001603 + t * (-1.0 / 300000.0)))) * DEG_TO_RAD
        val mp = normalize360(134.96298 + t * (477198.867398 + t * (0.0086972 + t * (1.0 / 56250.0)))) * DEG_TO_RAD
        val f = normalize360(93.27191 + t * (483202.017538 + t * (-0.0036825 + t * (1.0 / 327270.0)))) * DEG_TO_RAD
        val om = normalize360(125.04452 + t * (-1934.136261 + t * (0.0020708 + t * (1.0 / 450000.0)))) * DEG_TO_RAD

        var sumPsi = 0.0
        val terms = Vsop87Tables.NUTATION_TERMS
        for (i in terms.indices) {
            val term = terms[i]
            val arg = term.d * d + term.m * m + term.mp * mp + term.f * f + term.om * om
            sumPsi += (term.psi0 + term.psi1 * t) * sin(arg)
        }
        return (sumPsi * 0.0001) * INV_3600
    }

    /**
     * Zero-allocation Meeus Ch. 22 full nutation written into [out] at [offset]:
     * out[offset] = deltaPsiDeg, out[offset+1] = deltaEpsDeg, out[offset+2] = trueObliquityDeg.
     */
    private fun computeNutationInto(jdTt: Double, out: DoubleArray, offset: Int) {
        val t = (jdTt - JD_J2000) * INV_36525
        val d = normalize360(297.85036 + t * (445267.111480 + t * (-0.0019142 + t * (1.0 / 189474.0)))) * DEG_TO_RAD
        val m = normalize360(357.52772 + t * (35999.050340 + t * (-0.0001603 + t * (-1.0 / 300000.0)))) * DEG_TO_RAD
        val mp = normalize360(134.96298 + t * (477198.867398 + t * (0.0086972 + t * (1.0 / 56250.0)))) * DEG_TO_RAD
        val f = normalize360(93.27191 + t * (483202.017538 + t * (-0.0036825 + t * (1.0 / 327270.0)))) * DEG_TO_RAD
        val om = normalize360(125.04452 + t * (-1934.136261 + t * (0.0020708 + t * (1.0 / 450000.0)))) * DEG_TO_RAD

        var sumPsi = 0.0
        var sumEps = 0.0
        val terms = Vsop87Tables.NUTATION_TERMS
        for (i in terms.indices) {
            val term = terms[i]
            val arg = term.d * d + term.m * m + term.mp * mp + term.f * f + term.om * om
            sumPsi += (term.psi0 + term.psi1 * t) * sin(arg)
            sumEps += (term.eps0 + term.eps1 * t) * cos(arg)
        }
        val deltaPsiDeg = (sumPsi * 0.0001) * INV_3600
        val deltaEpsDeg = (sumEps * 0.0001) * INV_3600
        val meanEpsDeg = 23.4392911 + t * (-0.0130042 + t * (-1.64e-7 + t * 5.04e-7))
        out[offset] = deltaPsiDeg
        out[offset + 1] = deltaEpsDeg
        out[offset + 2] = meanEpsDeg + deltaEpsDeg
    }

    /**
     * Meeus Ch. 22 Nutation in Longitude & Obliquity and True Obliquity of the Ecliptic.
     */
    fun computeNutation(jdTt: Double): NutationResult {
        val buf = scratchBuffer.get()!!
        computeNutationInto(jdTt, buf, 6)
        return NutationResult(buf[6], buf[7], buf[8])
    }

    private class OrbitalElements(
        val a0: Double, val aDot: Double,
        val e0: Double, val eDot: Double,
        val i0: Double, val iDot: Double,
        val l0: Double, val lDot: Double,
        val wBar0: Double, val wBarDot: Double,
        val om0: Double, val omDot: Double,
        val b: Double = 0.0, val c: Double = 0.0, val s: Double = 0.0, val f: Double = 0.0
    )

    // Authoritative NASA/JPL Standish J2000.0 Ecliptic Orbital Elements + Great Inequality terms (1800-2200)
    private val EARTH_ELEMENTS = OrbitalElements(
        a0 = 1.00000261, aDot = 0.00000562,
        e0 = 0.01671123, eDot = -0.00004392,
        i0 = -0.00001531, iDot = -0.01294668,
        l0 = 100.46457166, lDot = 35999.37244981,
        wBar0 = 102.93768193, wBarDot = 0.32327364,
        om0 = 0.0, omDot = 0.0
    )

    private val MERCURY_ELEMENTS = OrbitalElements(
        a0 = 0.38709927, aDot = 0.00000037,
        e0 = 0.20563593, eDot = 0.00001906,
        i0 = 7.00497902, iDot = -0.00594749,
        l0 = 252.25032350, lDot = 149472.67411175,
        wBar0 = 77.45779628, wBarDot = 0.16047689,
        om0 = 48.33076593, omDot = -0.12534081
    )

    private val VENUS_ELEMENTS = OrbitalElements(
        a0 = 0.72333566, aDot = 0.00000390,
        e0 = 0.00677672, eDot = -0.00004107,
        i0 = 3.39467605, iDot = -0.00078890,
        l0 = 181.97909950, lDot = 58517.81538729,
        wBar0 = 131.60246718, wBarDot = 0.00268329,
        om0 = 76.67984255, omDot = -0.27769418
    )

    private val MARS_ELEMENTS = OrbitalElements(
        a0 = 1.52371034, aDot = 0.00001847,
        e0 = 0.09339410, eDot = 0.00007882,
        i0 = 1.84969142, iDot = -0.00813131,
        l0 = -4.55343205, lDot = 19140.30268499,
        wBar0 = -23.94362959, wBarDot = 0.44441088,
        om0 = 49.55953891, omDot = -0.29257343
    )

    private val JUPITER_ELEMENTS = OrbitalElements(
        a0 = 5.20288700, aDot = -0.00011607,
        e0 = 0.04838624, eDot = -0.00013253,
        i0 = 1.30439695, iDot = -0.00183714,
        l0 = 34.39644051, lDot = 3034.74612775,
        wBar0 = 14.72847983, wBarDot = 0.21252668,
        om0 = 100.47390909, omDot = 0.20469106,
        b = -0.00012452, c = 0.06064060, s = -0.35635438, f = 38.35125000
    )

    private val SATURN_ELEMENTS = OrbitalElements(
        a0 = 9.53667594, aDot = -0.00125060,
        e0 = 0.05386179, eDot = -0.00050991,
        i0 = 2.48599187, iDot = 0.00193609,
        l0 = 49.95424423, lDot = 1222.49362201,
        wBar0 = 92.59887831, wBarDot = -0.41897216,
        om0 = 113.66242448, omDot = -0.28867794,
        b = 0.00025899, c = -0.13434469, s = 0.87320147, f = 38.35125000
    )

    private fun orbitalElementsFor(graha: Graha): OrbitalElements? = when (graha) {
        Graha.MERCURY -> MERCURY_ELEMENTS
        Graha.VENUS -> VENUS_ELEMENTS
        Graha.MARS -> MARS_ELEMENTS
        Graha.JUPITER -> JUPITER_ELEMENTS
        Graha.SATURN -> SATURN_ELEMENTS
        else -> null
    }

    /**
     * Zero-allocation heliocentric J2000 Cartesian coordinates written into [out] at [offset..offset+2].
     */
    private fun heliocentricJ2000CartesianInto(
        el: OrbitalElements,
        t: Double,
        out: DoubleArray,
        offset: Int
    ) {
        val a = el.a0 + el.aDot * t
        val e = el.e0 + el.eDot * t
        val inc = (el.i0 + el.iDot * t) * DEG_TO_RAD
        val l = el.l0 + el.lDot * t
        val wBar = el.wBar0 + el.wBarDot * t
        val omDeg = el.om0 + el.omDot * t
        val om = omDeg * DEG_TO_RAD
        val w = (wBar - omDeg) * DEG_TO_RAD

        var mDeg = l - wBar
        if (el.f != 0.0) {
            val ftRad = (el.f * t) * DEG_TO_RAD
            mDeg += el.b * t * t + el.c * cos(ftRad) + el.s * sin(ftRad)
        }
        val mNorm = normalize360(mDeg)
        val mRad = (if (mNorm > 180.0) mNorm - 360.0 else mNorm) * DEG_TO_RAD

        // Solve Kepler's Equation E - e*sin(E) = M via Newton-Raphson to 1e-12 rad
        var eccAnom = mRad + e * sin(mRad)
        for (iter in 0 until 12) {
            val dE = (eccAnom - e * sin(eccAnom) - mRad) / (1.0 - e * cos(eccAnom))
            eccAnom -= dE
            if (abs(dE) < 1e-12) break
        }

        val xp = a * (cos(eccAnom) - e)
        val yp = a * sqrt(1.0 - e * e) * sin(eccAnom)

        val cosW = cos(w)
        val sinW = sin(w)
        val cosO = cos(om)
        val sinO = sin(om)
        val cosI = cos(inc)
        val sinI = sin(inc)

        out[offset] = (cosW * cosO - sinW * sinO * cosI) * xp + (-sinW * cosO - cosW * sinO * cosI) * yp
        out[offset + 1] = (cosW * sinO + sinW * cosO * cosI) * xp + (-sinW * sinO + cosW * cosO * cosI) * yp
        out[offset + 2] = (sinW * sinI) * xp + (cosW * sinI) * yp
    }

    /**
     * Zero-allocation Sun Apparent Geocentric Tropical Longitude of Date (Meeus Ch. 25 / VSOP87D Earth).
     */
    fun sunApparentTropicalLongitudeFast(jdTt: Double, deltaPsiDeg: Double): Double {
        val tau = ((jdTt - JD_J2000) * INV_36525) * 0.1
        val l0 = Vsop87Tables.sumSeries(Vsop87Tables.EARTH_L0, tau)
        val l1 = Vsop87Tables.sumSeries(Vsop87Tables.EARTH_L1, tau)
        val l2 = Vsop87Tables.sumSeries(Vsop87Tables.EARTH_L2, tau)
        val l3 = Vsop87Tables.sumSeries(Vsop87Tables.EARTH_L3, tau)
        val lRad = (l0 + tau * (l1 + tau * (l2 + tau * l3))) * 1e-8

        val r0 = Vsop87Tables.sumSeries(Vsop87Tables.EARTH_R0, tau)
        val r1 = Vsop87Tables.sumSeries(Vsop87Tables.EARTH_R1, tau)
        val r2 = Vsop87Tables.sumSeries(Vsop87Tables.EARTH_R2, tau)
        val rAu = (r0 + tau * (r1 + tau * r2)) * 1e-8

        val sunTrueLonDeg = normalize360(lRad * RAD_TO_DEG + 180.0)
        val fk5DeltaLon = -0.09033 * INV_3600
        val aberration = (-20.4898 / rAu) * INV_3600
        return normalize360(sunTrueLonDeg + fk5DeltaLon + aberration + deltaPsiDeg)
    }

    fun sunApparentTropicalLongitude(jdTt: Double, nutation: NutationResult? = null): Double {
        val deltaPsi = nutation?.deltaPsiDeg ?: computeNutationDeltaPsiDeg(jdTt)
        return sunApparentTropicalLongitudeFast(jdTt, deltaPsi)
    }

    /**
     * Zero-allocation Moon Apparent Geocentric Tropical Longitude of Date (Meeus Ch. 47, ELP-2000)
     * with inline Horner polynomials.
     */
    fun moonApparentTropicalLongitudeFast(jdTt: Double, deltaPsiDeg: Double): Double {
        val t = (jdTt - JD_J2000) * INV_36525

        val lPrime = normalize360(
            218.3164477 + t * (481267.88123421 + t * (-0.0015786 + t * ((1.0 / 538841.0) + t * (-1.0 / 65194000.0))))
        )
        val d = normalize360(
            297.8501921 + t * (445267.1114034 + t * (-0.0018819 + t * ((1.0 / 545868.0) + t * (-1.0 / 113065000.0))))
        )
        val m = normalize360(
            357.5291092 + t * (35999.0502909 + t * (-0.0001536 + t * (1.0 / 24490000.0)))
        )
        val mPrime = normalize360(
            134.9633964 + t * (477198.8675055 + t * (0.0087414 + t * ((1.0 / 69699.0) + t * (-1.0 / 14712000.0))))
        )
        val f = normalize360(
            93.2720950 + t * (483202.0175233 + t * (-0.0036539 + t * ((-1.0 / 3526000.0) + t * (1.0 / 863310000.0))))
        )

        val a1 = normalize360(119.75 + 131.849 * t) * DEG_TO_RAD
        val a2 = normalize360(53.09 + 479264.290 * t) * DEG_TO_RAD

        val e = 1.0 + t * (-0.002516 + t * (-0.0000074))
        val e2 = e * e

        val dRad = d * DEG_TO_RAD
        val mRad = m * DEG_TO_RAD
        val mpRad = mPrime * DEG_TO_RAD
        val fRad = f * DEG_TO_RAD

        var sumL = 0.0
        val terms = Vsop87Tables.MOON_LONGITUDE_TERMS
        for (i in terms.indices) {
            val term = terms[i]
            val arg = term.d * dRad + term.m * mRad + term.mp * mpRad + term.f * fRad
            var c = term.coeff
            val absM = abs(term.m)
            if (absM == 1) c *= e else if (absM == 2) c *= e2
            sumL += c * sin(arg)
        }

        // Additive planetary & Earth-flattening corrections (Meeus Ch. 47)
        sumL += 3958.0 * sin(a1) + 1962.0 * sin((lPrime - f) * DEG_TO_RAD) + 318.0 * sin(a2)

        return normalize360(lPrime + sumL * 1e-6 + deltaPsiDeg)
    }

    fun moonApparentTropicalLongitude(jdTt: Double, nutation: NutationResult? = null): Double {
        val deltaPsi = nutation?.deltaPsiDeg ?: computeNutationDeltaPsiDeg(jdTt)
        return moonApparentTropicalLongitudeFast(jdTt, deltaPsi)
    }

    /**
     * Zero-allocation Geocentric Apparent Tropical Longitude of Date for Mercury, Venus, Mars,
     * Jupiter, Saturn using JPL Standish Keplerian + Great Inequality elements, light-time
     * iteration, Horner precession, annual aberration, and nutation (Meeus Ch. 21/23/33).
     */
    fun planetApparentTropicalLongitudeFast(
        graha: Graha,
        jdTt: Double,
        deltaPsiDeg: Double
    ): Double {
        val el = orbitalElementsFor(graha) ?: return sunApparentTropicalLongitudeFast(jdTt, deltaPsiDeg)
        val t = (jdTt - JD_J2000) * INV_36525
        val buf = scratchBuffer.get()!!

        // Earth at [0..2], Planet at [3..5]
        heliocentricJ2000CartesianInto(EARTH_ELEMENTS, t, buf, 0)
        val ex = buf[0]
        val ey = buf[1]
        val ez = buf[2]

        // First pass for light-time distance delta
        heliocentricJ2000CartesianInto(el, t, buf, 3)
        val dx0 = buf[3] - ex
        val dy0 = buf[4] - ey
        val dz0 = buf[5] - ez
        val distAu = sqrt(dx0 * dx0 + dy0 * dy0 + dz0 * dz0)

        // Second pass at retarded epoch (t - light-time)
        val lightTimeDays = 0.0057755183 * distAu
        val tRetarded = (jdTt - lightTimeDays - JD_J2000) * INV_36525
        heliocentricJ2000CartesianInto(el, tRetarded, buf, 3)
        val x = buf[3] - ex
        val y = buf[4] - ey
        val z = buf[5] - ez

        val lonJ2000Deg = normalize360(atan2(y, x) * RAD_TO_DEG)
        val latRad = atan2(z, sqrt(x * x + y * y))

        // General precession in ecliptic longitude from J2000.0 to Mean Ecliptic of Date (Horner)
        val precessionDeg = (t * (5028.796195 + t * 1.1054348)) * INV_3600
        val lonMeanOfDateDeg = normalize360(lonJ2000Deg + precessionDeg)

        // Annual aberration (Meeus Ch. 23, eq. 23.2)
        val sunLonRad = normalize360(atan2(-ey, -ex) * RAD_TO_DEG + precessionDeg) * DEG_TO_RAD
        val lonRad = lonMeanOfDateDeg * DEG_TO_RAD
        val cosLat = cos(latRad).coerceAtLeast(1e-6)
        val aberrationDeg = (-20.49552 * cos(sunLonRad - lonRad) / cosLat) * INV_3600

        return normalize360(lonMeanOfDateDeg + aberrationDeg + deltaPsiDeg)
    }

    fun planetApparentTropicalLongitude(
        graha: Graha,
        jdTt: Double,
        nutation: NutationResult? = null
    ): Double {
        val deltaPsi = nutation?.deltaPsiDeg ?: computeNutationDeltaPsiDeg(jdTt)
        return planetApparentTropicalLongitudeFast(graha, jdTt, deltaPsi)
    }

    /**
     * Rahu Tropical Longitude (Jean Meeus Ch. 47 / Delaunay Mean & True Node)
     * evaluated via inline Horner's method.
     */
    fun rahuTropicalLongitude(jdTt: Double, nodeType: NodeType): Double {
        val t = (jdTt - JD_J2000) * INV_36525

        val meanOmega = normalize360(
            125.0445479 + t * (-1934.1362891 + t * (0.0020754 + t * ((1.0 / 467441.0) + t * (-1.0 / 60616000.0))))
        )
        if (nodeType == NodeType.MEAN) return meanOmega

        val d = normalize360(
            297.8501921 + t * (445267.1114034 + t * (-0.0018819 + t * ((1.0 / 545868.0) + t * (-1.0 / 113065000.0))))
        ) * DEG_TO_RAD
        val m = normalize360(
            357.5291092 + t * (35999.0502909 + t * (-0.0001536 + t * (1.0 / 24490000.0)))
        ) * DEG_TO_RAD
        val mPrime = normalize360(
            134.9633964 + t * (477198.8675055 + t * (0.0087414 + t * ((1.0 / 69699.0) + t * (-1.0 / 14712000.0))))
        ) * DEG_TO_RAD
        val f = normalize360(
            93.2720950 + t * (483202.0175233 + t * (-0.0036539 + t * ((-1.0 / 3526000.0) + t * (1.0 / 863310000.0))))
        ) * DEG_TO_RAD

        val correction = -1.4979 * sin(2.0 * (d - f)) -
            0.1500 * sin(m) -
            0.1226 * sin(2.0 * d) +
            0.1176 * sin(2.0 * f) -
            0.0801 * sin(2.0 * (mPrime - f))

        return normalize360(meanOmega + correction)
    }

    /**
     * Zero-allocation Geocentric Apparent Tropical Longitude for any of the 9 Grahas
     * using precomputed [deltaPsiDeg] (when non-NaN).
     */
    fun grahaTropicalLongitudeFast(
        graha: Graha,
        jdTt: Double,
        nodeType: NodeType,
        deltaPsiDeg: Double
    ): Double = when (graha) {
        Graha.SUN -> sunApparentTropicalLongitudeFast(jdTt, deltaPsiDeg)
        Graha.MOON -> moonApparentTropicalLongitudeFast(jdTt, deltaPsiDeg)
        Graha.MERCURY, Graha.VENUS, Graha.MARS, Graha.JUPITER, Graha.SATURN ->
            planetApparentTropicalLongitudeFast(graha, jdTt, deltaPsiDeg)
        Graha.RAHU -> normalize360(rahuTropicalLongitude(jdTt, nodeType) + deltaPsiDeg)
        Graha.KETU -> normalize360(rahuTropicalLongitude(jdTt, nodeType) + deltaPsiDeg + 180.0)
        Graha.LAGNA -> 0.0
    }

    /**
     * Geocentric Apparent Tropical Longitude for any of the 9 Grahas.
     */
    fun grahaTropicalLongitude(
        graha: Graha,
        jdTt: Double,
        nodeType: NodeType,
        nutation: NutationResult? = null
    ): Double {
        if (graha == Graha.LAGNA) return 0.0
        val deltaPsi = nutation?.deltaPsiDeg ?: computeNutationDeltaPsiDeg(jdTt)
        return grahaTropicalLongitudeFast(graha, jdTt, nodeType, deltaPsi)
    }

    /**
     * Sidereal Longitude of a single Graha (excluding Lagna) at a given JD_TT (zero allocation).
     */
    fun grahaSiderealLongitude(
        graha: Graha,
        jdTt: Double,
        ayanamsaType: AyanamsaType,
        nodeType: NodeType
    ): Double {
        val deltaPsi = computeNutationDeltaPsiDeg(jdTt)
        val trop = if (graha == Graha.LAGNA) 0.0 else grahaTropicalLongitudeFast(graha, jdTt, nodeType, deltaPsi)
        val ayanamsa = ayanamsaDegrees(jdTt, ayanamsaType, deltaPsi)
        return normalize360(trop - ayanamsa)
    }

    private fun ascendantTropicalFromNutation(
        jdUt: Double,
        latDeg: Double,
        lonDeg: Double,
        deltaPsiDeg: Double,
        trueObliquityDeg: Double
    ): Double {
        val dUt = jdUt - JD_J2000
        val tUt = dUt * INV_36525
        val gmstDeg = normalize360(
            280.46061837 + 360.98564736629 * dUt + tUt * tUt * (0.000387933 + tUt * (-1.0 / 38710000.0))
        )
        val epsRad = trueObliquityDeg * DEG_TO_RAD
        val gastDeg = normalize360(gmstDeg + deltaPsiDeg * cos(epsRad))
        val ramcRad = normalize360(gastDeg + lonDeg) * DEG_TO_RAD
        val clampedLat = latDeg.coerceIn(-89.9, 89.9) * DEG_TO_RAD

        val y = cos(ramcRad)
        val x = -(sin(ramcRad) * cos(epsRad) + tan(clampedLat) * sin(epsRad))
        return normalize360(atan2(y, x) * RAD_TO_DEG)
    }

    /**
     * Zero-allocation Quadrant-Safe Ascendant (Lagna) Tropical Longitude.
     * Uses GAST + East Longitude (+lonDeg) -> RAMC, True Obliquity eps, and
     * atan2(cos(RAMC), -(sin(RAMC)*cos(eps) + tan(lat)*sin(eps))).
     */
    fun ascendantTropicalLongitude(
        jdUt: Double,
        jdTt: Double,
        latDeg: Double,
        lonDeg: Double,
        nutation: NutationResult? = null
    ): Double {
        val deltaPsiDeg: Double
        val trueObliquityDeg: Double
        if (nutation != null) {
            deltaPsiDeg = nutation.deltaPsiDeg
            trueObliquityDeg = nutation.trueObliquityDeg
        } else {
            val buf = scratchBuffer.get()!!
            computeNutationInto(jdTt, buf, 6)
            deltaPsiDeg = buf[6]
            trueObliquityDeg = buf[8]
        }
        return ascendantTropicalFromNutation(jdUt, latDeg, lonDeg, deltaPsiDeg, trueObliquityDeg)
    }

    fun ascendantSiderealLongitude(
        jdUt: Double,
        jdTt: Double,
        latDeg: Double,
        lonDeg: Double,
        ayanamsaType: AyanamsaType,
        nutation: NutationResult? = null
    ): Double {
        val deltaPsiDeg: Double
        val trueObliquityDeg: Double
        if (nutation != null) {
            deltaPsiDeg = nutation.deltaPsiDeg
            trueObliquityDeg = nutation.trueObliquityDeg
        } else {
            val buf = scratchBuffer.get()!!
            computeNutationInto(jdTt, buf, 6)
            deltaPsiDeg = buf[6]
            trueObliquityDeg = buf[8]
        }
        val trop = ascendantTropicalFromNutation(jdUt, latDeg, lonDeg, deltaPsiDeg, trueObliquityDeg)
        val ayan = ayanamsaDegrees(jdTt, ayanamsaType, deltaPsiDeg)
        return normalize360(trop - ayan)
    }

    /**
     * Retrograde (R) Detection: compare geocentric tropical longitude at t and t + 1 hour.
     * Sun & Moon are never retrograde. Rahu & Ketu are always (R) in Mean mode and dynamically checked in True mode.
     */
    fun isRetrograde(graha: Graha, jdTt: Double, nodeType: NodeType, currentTropical: Double? = null): Boolean {
        return when (graha) {
            Graha.LAGNA, Graha.SUN, Graha.MOON -> false
            Graha.RAHU, Graha.KETU -> {
                if (nodeType == NodeType.MEAN) {
                    true
                } else {
                    val lonNow = currentTropical ?: grahaTropicalLongitude(graha, jdTt, nodeType)
                    val lonNext = grahaTropicalLongitude(graha, jdTt + ONE_HOUR_IN_DAYS, nodeType)
                    wrappedAngleDelta(lonNext, lonNow) < 0.0
                }
            }
            else -> {
                val lonNow = currentTropical ?: grahaTropicalLongitude(graha, jdTt, nodeType)
                val lonNext = grahaTropicalLongitude(graha, jdTt + ONE_HOUR_IN_DAYS, nodeType)
                wrappedAngleDelta(lonNext, lonNow) < 0.0
            }
        }
    }

    fun buildPosition(
        graha: Graha,
        tropicalLon: Double,
        ayanamsaDeg: Double,
        isRetro: Boolean
    ): PlanetaryPosition {
        val sidereal = normalize360(tropicalLon - ayanamsaDeg)
        val rasiIdx = floor(sidereal / 30.0).toInt().coerceIn(0, 11)
        val degInSign = sidereal - rasiIdx * 30.0
        val nakSpan = 360.0 / 27.0 // 13°20'
        val nakIdx = floor(sidereal / nakSpan).toInt().coerceIn(0, 26)
        val remInNak = sidereal - nakIdx * nakSpan
        val pada = (floor(remInNak / (nakSpan * 0.25)).toInt() + 1).coerceIn(1, 4)
        val nakLord = AstroConstants.NAKSHATRAS[nakIdx].lord
        val dignity = VargaAndDignityEngine.computeDignity(graha, rasiIdx, degInSign)
        return PlanetaryPosition(
            graha = graha,
            tropicalLongitude = normalize360(tropicalLon),
            siderealLongitude = sidereal,
            rasiIndex = rasiIdx,
            degreeInSign = degInSign,
            nakshatraIndex = nakIdx,
            pada = pada,
            nakshatraLord = nakLord,
            isRetrograde = isRetro,
            dignity = dignity
        )
    }

    /**
     * Full Birth Chart computation for Lagna + all 9 Grahas.
     */
    fun calculateChart(
        epochMillis: Long,
        latDeg: Double,
        lonDeg: Double,
        ayanamsaType: AyanamsaType,
        nodeType: NodeType
    ): ChartCalculation {
        val jdUt = epochMillisToJulianDayUt(epochMillis)
        val jdTt = julianDayTtFromUt(jdUt)
        val nut = computeNutation(jdTt)
        val ayanamsa = ayanamsaDegrees(jdTt, ayanamsaType, nut.deltaPsiDeg)

        val ascTrop = ascendantTropicalLongitude(jdUt, jdTt, latDeg, lonDeg, nut)
        val rahuTrop = normalize360(rahuTropicalLongitude(jdTt, nodeType) + nut.deltaPsiDeg)
        val ketuTrop = normalize360(rahuTrop + 180.0)
        val rahuRetro = isRetrograde(Graha.RAHU, jdTt, nodeType, rahuTrop)

        val positions = ArrayList<PlanetaryPosition>(10)
        positions += buildPosition(Graha.LAGNA, ascTrop, ayanamsa, false)

        for (graha in Graha.NINE_GRAHAS) {
            val trop = when (graha) {
                Graha.RAHU -> rahuTrop
                Graha.KETU -> ketuTrop
                else -> grahaTropicalLongitudeFast(graha, jdTt, nodeType, nut.deltaPsiDeg)
            }
            val retro = when (graha) {
                Graha.RAHU, Graha.KETU -> rahuRetro
                else -> isRetrograde(graha, jdTt, nodeType, trop)
            }
            positions += buildPosition(graha, trop, ayanamsa, retro)
        }

        return ChartCalculation(
            epochMillis = epochMillis,
            julianDayUt = jdUt,
            julianDayTt = jdTt,
            ayanamsaDeg = ayanamsa,
            ayanamsaType = ayanamsaType,
            nodeType = nodeType,
            positions = positions
        )
    }

    /**
     * Zero-allocation fast helper for single-graha sidereal Rasi index (0..11)
     * when caller has already computed [jdTt], [ayanamsaDeg], and [deltaPsiDeg].
     */
    fun grahaSiderealRasiPrecomputed(
        graha: Graha,
        jdUt: Double,
        jdTt: Double,
        ayanamsaDeg: Double,
        deltaPsiDeg: Double,
        latDeg: Double,
        lonDeg: Double,
        nodeType: NodeType
    ): Int {
        val trop = if (graha == Graha.LAGNA) {
            ascendantTropicalLongitude(jdUt, jdTt, latDeg, lonDeg)
        } else {
            grahaTropicalLongitudeFast(graha, jdTt, nodeType, deltaPsiDeg)
        }
        val sidereal = normalize360(trop - ayanamsaDeg)
        return floor(sidereal / 30.0).toInt().coerceIn(0, 11)
    }

    /** Fast zero-allocation helper for single-graha sidereal Rasi index (0..11) used in Transits & Time-Machine. */
    fun grahaSiderealRasi(
        graha: Graha,
        jdUt: Double,
        latDeg: Double,
        lonDeg: Double,
        ayanamsaType: AyanamsaType,
        nodeType: NodeType
    ): Int {
        val jdTt = julianDayTtFromUt(jdUt)
        val sidereal = if (graha == Graha.LAGNA) {
            ascendantSiderealLongitude(jdUt, jdTt, latDeg, lonDeg, ayanamsaType)
        } else {
            grahaSiderealLongitude(graha, jdTt, ayanamsaType, nodeType)
        }
        return floor(sidereal / 30.0).toInt().coerceIn(0, 11)
    }
}
