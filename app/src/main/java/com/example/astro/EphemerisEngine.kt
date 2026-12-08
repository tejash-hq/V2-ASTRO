package com.example.astro

import kotlin.math.PI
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
 */
object EphemerisEngine {

    private const val DEG_TO_RAD = PI / 180.0
    private const val RAD_TO_DEG = 180.0 / PI
    private const val MS_PER_DAY = 86_400_000.0
    private const val JD_UNIX_EPOCH = 2440587.5
    private const val JD_J2000 = 2451545.0
    private const val ONE_HOUR_IN_DAYS = 1.0 / 24.0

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
     * Espenak & Meeus polynomial approximations for Delta T (TT - UT) in seconds.
     */
    fun deltaTSeconds(jdUt: Double): Double {
        val y = 2000.0 + (jdUt - JD_J2000) / 365.25
        return when {
            y < 1800.0 -> {
                val t = (y - 1700.0) / 100.0
                8.83 + 16.03 * t - 5.9285 * t * t + 1.3336 * t * t * t
            }
            y < 1860.0 -> {
                val t = y - 1800.0
                13.72 - 0.332447 * t + 0.0068612 * t * t + 0.0041116 * t * t * t -
                    0.00037436 * t * t * t * t + 0.0000121272 * t * t * t * t * t -
                    0.0000001699 * t * t * t * t * t * t + 0.000000000875 * t * t * t * t * t * t * t
            }
            y < 1900.0 -> {
                val t = y - 1860.0
                7.62 + 0.5737 * t - 0.251754 * t * t + 0.01680668 * t * t * t -
                    0.0004473624 * t * t * t * t + t * t * t * t * t / 233174.0
            }
            y < 1920.0 -> {
                val t = y - 1900.0
                -2.79 + 1.494119 * t - 0.0598939 * t * t + 0.0061966 * t * t * t - 0.000197 * t * t * t * t
            }
            y < 1941.0 -> {
                val t = y - 1920.0
                21.20 + 0.84493 * t - 0.076100 * t * t + 0.0020936 * t * t * t
            }
            y < 1961.0 -> {
                val t = y - 1950.0
                29.07 + 0.407 * t - t * t / 233.0 + t * t * t / 2547.0
            }
            y < 1986.0 -> {
                val t = y - 1975.0
                45.45 + 1.067 * t - t * t / 260.0 - t * t * t / 718.0
            }
            y < 2005.0 -> {
                val t = y - 2000.0
                63.86 + 0.3345 * t - 0.060374 * t * t + 0.0017275 * t * t * t +
                    0.000651814 * t * t * t * t + 0.00002373599 * t * t * t * t * t
            }
            y < 2050.0 -> {
                val t = y - 2000.0
                62.92 + 0.32217 * t + 0.005589 * t * t
            }
            y < 2150.0 -> {
                val u = (y - 1820.0) / 100.0
                -20.0 + 32.0 * u * u - 0.5628 * (2150.0 - y)
            }
            else -> {
                val u = (y - 1820.0) / 100.0
                -20.0 + 32.0 * u * u
            }
        }
    }

    fun julianDayTtFromUt(jdUt: Double): Double = jdUt + deltaTSeconds(jdUt) / 86400.0

    fun julianCenturies(jd: Double): Double = (jd - JD_J2000) / 36525.0

    /**
     * Exact Ayanamsa Offsets (degrees) to subtract from Tropical Longitude.
     */
    fun ayanamsaDegrees(jdTt: Double, type: AyanamsaType): Double {
        val t = julianCenturies(jdTt)
        return when (type) {
            AyanamsaType.THIRUKANIDHA -> 23.857092 + (t * 100.0 * 50.290966) / 3600.0
            AyanamsaType.KP -> 23.729167 + (t * 100.0 * 50.2388475) / 3600.0
            AyanamsaType.BV_RAMAN -> 22.460148 + (t * 100.0 * 50.29) / 3600.0
        }
    }

    data class NutationResult(
        val deltaPsiDeg: Double,
        val deltaEpsDeg: Double,
        val trueObliquityDeg: Double
    )

    /**
     * Meeus Ch. 22 Nutation in Longitude & Obliquity and True Obliquity of the Ecliptic.
     */
    fun computeNutation(jdTt: Double): NutationResult {
        val t = julianCenturies(jdTt)
        val t2 = t * t
        val t3 = t2 * t

        val d = normalize360(297.85036 + 445267.111480 * t - 0.0019142 * t2 + t3 / 189474.0) * DEG_TO_RAD
        val m = normalize360(357.52772 + 35999.050340 * t - 0.0001603 * t2 - t3 / 300000.0) * DEG_TO_RAD
        val mp = normalize360(134.96298 + 477198.867398 * t + 0.0086972 * t2 + t3 / 56250.0) * DEG_TO_RAD
        val f = normalize360(93.27191 + 483202.017538 * t - 0.0036825 * t2 + t3 / 327270.0) * DEG_TO_RAD
        val om = normalize360(125.04452 - 1934.136261 * t + 0.0020708 * t2 + t3 / 450000.0) * DEG_TO_RAD

        var sumPsi = 0.0
        var sumEps = 0.0
        for (term in Vsop87Tables.NUTATION_TERMS) {
            val arg = term.d * d + term.m * m + term.mp * mp + term.f * f + term.om * om
            sumPsi += (term.psi0 + term.psi1 * t) * sin(arg)
            sumEps += (term.eps0 + term.eps1 * t) * cos(arg)
        }
        val deltaPsiDeg = (sumPsi * 0.0001) / 3600.0
        val deltaEpsDeg = (sumEps * 0.0001) / 3600.0
        val meanEpsDeg = 23.4392911 - 0.0130042 * t - 1.64e-7 * t2 + 5.04e-7 * t3
        return NutationResult(deltaPsiDeg, deltaEpsDeg, meanEpsDeg + deltaEpsDeg)
    }

    private data class HelioLBR(val lRad: Double, val bRad: Double, val rAu: Double)

    private fun heliocentricEarth(tau: Double): HelioLBR {
        val l0 = Vsop87Tables.sumSeries(Vsop87Tables.EARTH_L0, tau)
        val l1 = Vsop87Tables.sumSeries(Vsop87Tables.EARTH_L1, tau)
        val l2 = Vsop87Tables.sumSeries(Vsop87Tables.EARTH_L2, tau)
        val l3 = Vsop87Tables.sumSeries(Vsop87Tables.EARTH_L3, tau)
        val l = (l0 + tau * (l1 + tau * (l2 + tau * l3))) * 1e-8

        val b0 = Vsop87Tables.sumSeries(Vsop87Tables.EARTH_B0, tau)
        val b1 = Vsop87Tables.sumSeries(Vsop87Tables.EARTH_B1, tau)
        val b = (b0 + tau * b1) * 1e-8

        val r0 = Vsop87Tables.sumSeries(Vsop87Tables.EARTH_R0, tau)
        val r1 = Vsop87Tables.sumSeries(Vsop87Tables.EARTH_R1, tau)
        val r2 = Vsop87Tables.sumSeries(Vsop87Tables.EARTH_R2, tau)
        val r = (r0 + tau * (r1 + tau * r2)) * 1e-8
        return HelioLBR(l, b, r)
    }

    private data class OrbitalElements(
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

    private val PLANET_ELEMENTS: Map<Graha, OrbitalElements> = mapOf(
        Graha.MERCURY to OrbitalElements(
            a0 = 0.38709927, aDot = 0.00000037,
            e0 = 0.20563593, eDot = 0.00001906,
            i0 = 7.00497902, iDot = -0.00594749,
            l0 = 252.25032350, lDot = 149472.67411175,
            wBar0 = 77.45779628, wBarDot = 0.16047689,
            om0 = 48.33076593, omDot = -0.12534081
        ),
        Graha.VENUS to OrbitalElements(
            a0 = 0.72333566, aDot = 0.00000390,
            e0 = 0.00677672, eDot = -0.00004107,
            i0 = 3.39467605, iDot = -0.00078890,
            l0 = 181.97909950, lDot = 58517.81538729,
            wBar0 = 131.60246718, wBarDot = 0.00268329,
            om0 = 76.67984255, omDot = -0.27769418
        ),
        Graha.MARS to OrbitalElements(
            a0 = 1.52371034, aDot = 0.00001847,
            e0 = 0.09339410, eDot = 0.00007882,
            i0 = 1.84969142, iDot = -0.00813131,
            l0 = -4.55343205, lDot = 19140.30268499,
            wBar0 = -23.94362959, wBarDot = 0.44441088,
            om0 = 49.55953891, omDot = -0.29257343
        ),
        Graha.JUPITER to OrbitalElements(
            a0 = 5.20288700, aDot = -0.00011607,
            e0 = 0.04838624, eDot = -0.00013253,
            i0 = 1.30439695, iDot = -0.00183714,
            l0 = 34.39644051, lDot = 3034.74612775,
            wBar0 = 14.72847983, wBarDot = 0.21252668,
            om0 = 100.47390909, omDot = 0.20469106,
            b = -0.00012452, c = 0.06064060, s = -0.35635438, f = 38.35125000
        ),
        Graha.SATURN to OrbitalElements(
            a0 = 9.53667594, aDot = -0.00125060,
            e0 = 0.05386179, eDot = -0.00050991,
            i0 = 2.48599187, iDot = 0.00193609,
            l0 = 49.95424423, lDot = 1222.49362201,
            wBar0 = 92.59887831, wBarDot = -0.41897216,
            om0 = 113.66242448, omDot = -0.28867794,
            b = 0.00025899, c = -0.13434469, s = 0.87320147, f = 38.35125000
        )
    )

    private data class Vec3(val x: Double, val y: Double, val z: Double)

    private fun heliocentricJ2000Cartesian(el: OrbitalElements, t: Double): Vec3 {
        val a = el.a0 + el.aDot * t
        val e = el.e0 + el.eDot * t
        val inc = (el.i0 + el.iDot * t) * DEG_TO_RAD
        val l = el.l0 + el.lDot * t
        val wBar = el.wBar0 + el.wBarDot * t
        val om = (el.om0 + el.omDot * t) * DEG_TO_RAD
        val w = (wBar - (el.om0 + el.omDot * t)) * DEG_TO_RAD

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
            if (kotlin.math.abs(dE) < 1e-12) break
        }

        val xp = a * (cos(eccAnom) - e)
        val yp = a * sqrt(1.0 - e * e) * sin(eccAnom)

        val cosW = cos(w)
        val sinW = sin(w)
        val cosO = cos(om)
        val sinO = sin(om)
        val cosI = cos(inc)
        val sinI = sin(inc)

        val x = (cosW * cosO - sinW * sinO * cosI) * xp + (-sinW * cosO - cosW * sinO * cosI) * yp
        val y = (cosW * sinO + sinW * cosO * cosI) * xp + (-sinW * sinO + cosW * cosO * cosI) * yp
        val z = (sinW * sinI) * xp + (cosW * sinI) * yp
        return Vec3(x, y, z)
    }

    /**
     * Sun's Apparent Geocentric Tropical Longitude of Date (Meeus Ch. 25 / VSOP87D Earth).
     */
    fun sunApparentTropicalLongitude(jdTt: Double, nutation: NutationResult? = null): Double {
        val nut = nutation ?: computeNutation(jdTt)
        val t = julianCenturies(jdTt)
        val tau = t / 10.0
        val earth = heliocentricEarth(tau)
        val sunTrueLonDeg = normalize360(earth.lRad * RAD_TO_DEG + 180.0)
        val fk5DeltaLon = -0.09033 / 3600.0
        val aberration = (-20.4898 / earth.rAu) / 3600.0
        return normalize360(sunTrueLonDeg + fk5DeltaLon + aberration + nut.deltaPsiDeg)
    }

    /**
     * Moon's Apparent Geocentric Tropical Longitude of Date (Meeus Ch. 47, ELP-2000).
     */
    fun moonApparentTropicalLongitude(jdTt: Double, nutation: NutationResult? = null): Double {
        val nut = nutation ?: computeNutation(jdTt)
        val t = julianCenturies(jdTt)
        val t2 = t * t
        val t3 = t2 * t
        val t4 = t3 * t

        val lPrime = normalize360(218.3164477 + 481267.88123421 * t - 0.0015786 * t2 + t3 / 538841.0 - t4 / 65194000.0)
        val d = normalize360(297.8501921 + 445267.1114034 * t - 0.0018819 * t2 + t3 / 545868.0 - t4 / 113065000.0)
        val m = normalize360(357.5291092 + 35999.0502909 * t - 0.0001536 * t2 + t3 / 24490000.0)
        val mPrime = normalize360(134.9633964 + 477198.8675055 * t + 0.0087414 * t2 + t3 / 69699.0 - t4 / 14712000.0)
        val f = normalize360(93.2720950 + 483202.0175233 * t - 0.0036539 * t2 - t3 / 3526000.0 + t4 / 863310000.0)

        val a1 = normalize360(119.75 + 131.849 * t) * DEG_TO_RAD
        val a2 = normalize360(53.09 + 479264.290 * t) * DEG_TO_RAD

        val e = 1.0 - 0.002516 * t - 0.0000074 * t2
        val e2 = e * e

        val dRad = d * DEG_TO_RAD
        val mRad = m * DEG_TO_RAD
        val mpRad = mPrime * DEG_TO_RAD
        val fRad = f * DEG_TO_RAD

        var sumL = 0.0
        for (term in Vsop87Tables.MOON_LONGITUDE_TERMS) {
            val arg = term.d * dRad + term.m * mRad + term.mp * mpRad + term.f * fRad
            var c = term.coeff
            val absM = kotlin.math.abs(term.m)
            if (absM == 1) c *= e else if (absM == 2) c *= e2
            sumL += c * sin(arg)
        }

        // Additive planetary & Earth-flattening corrections (Meeus Ch. 47)
        sumL += 3958.0 * sin(a1) + 1962.0 * sin((lPrime - f) * DEG_TO_RAD) + 318.0 * sin(a2)

        return normalize360(lPrime + sumL / 1_000_000.0 + nut.deltaPsiDeg)
    }

    /**
     * Geocentric Apparent Tropical Longitude of Date for Mercury, Venus, Mars, Jupiter, Saturn
     * using JPL Standish Keplerian + Great Inequality elements, light-time iteration,
     * general ecliptic precession from J2000 to Date, annual aberration, and nutation (Meeus Ch. 21/23/33).
     */
    fun planetApparentTropicalLongitude(
        graha: Graha,
        jdTt: Double,
        nutation: NutationResult? = null
    ): Double {
        val el = PLANET_ELEMENTS[graha] ?: return sunApparentTropicalLongitude(jdTt, nutation)
        val nut = nutation ?: computeNutation(jdTt)
        val t = julianCenturies(jdTt)

        val earth = heliocentricJ2000Cartesian(EARTH_ELEMENTS, t)

        // First pass for light-time distance delta
        val p0 = heliocentricJ2000Cartesian(el, t)
        val dx0 = p0.x - earth.x
        val dy0 = p0.y - earth.y
        val dz0 = p0.z - earth.z
        val distAu = sqrt(dx0 * dx0 + dy0 * dy0 + dz0 * dz0)

        // Second pass at retarded epoch (t - light-time)
        val lightTimeDays = 0.0057755183 * distAu
        val tRetarded = (jdTt - lightTimeDays - JD_J2000) / 36525.0
        val p1 = heliocentricJ2000Cartesian(el, tRetarded)
        val x = p1.x - earth.x
        val y = p1.y - earth.y
        val z = p1.z - earth.z

        val lonJ2000Deg = normalize360(atan2(y, x) * RAD_TO_DEG)
        val latRad = atan2(z, sqrt(x * x + y * y))

        // General precession in ecliptic longitude from J2000.0 to Mean Ecliptic of Date (IAU 2006 / Meeus Ch. 21)
        val precessionDeg = (5028.796195 * t + 1.1054348 * t * t) / 3600.0
        val lonMeanOfDateDeg = normalize360(lonJ2000Deg + precessionDeg)

        // Annual aberration (Meeus Ch. 23, eq. 23.2)
        val sunLonRad = normalize360(atan2(-earth.y, -earth.x) * RAD_TO_DEG + precessionDeg) * DEG_TO_RAD
        val lonRad = lonMeanOfDateDeg * DEG_TO_RAD
        val cosLat = cos(latRad).coerceAtLeast(1e-6)
        val aberrationDeg = (-20.49552 * cos(sunLonRad - lonRad) / cosLat) / 3600.0

        return normalize360(lonMeanOfDateDeg + aberrationDeg + nut.deltaPsiDeg)
    }

    /**
     * Rahu Tropical Longitude (Jean Meeus Ch. 47 / Delaunay Mean & True Node).
     */
    fun rahuTropicalLongitude(jdTt: Double, nodeType: NodeType): Double {
        val t = julianCenturies(jdTt)
        val t2 = t * t
        val t3 = t2 * t
        val t4 = t3 * t

        val meanOmega = normalize360(
            125.0445479 - 1934.1362891 * t + 0.0020754 * t2 + t3 / 467441.0 - t4 / 60616000.0
        )
        if (nodeType == NodeType.MEAN) return meanOmega

        val d = normalize360(297.8501921 + 445267.1114034 * t - 0.0018819 * t2 + t3 / 545868.0 - t4 / 113065000.0) * DEG_TO_RAD
        val m = normalize360(357.5291092 + 35999.0502909 * t - 0.0001536 * t2 + t3 / 24490000.0) * DEG_TO_RAD
        val mPrime = normalize360(134.9633964 + 477198.8675055 * t + 0.0087414 * t2 + t3 / 69699.0 - t4 / 14712000.0) * DEG_TO_RAD
        val f = normalize360(93.2720950 + 483202.0175233 * t - 0.0036539 * t2 - t3 / 3526000.0 + t4 / 863310000.0) * DEG_TO_RAD

        val correction = -1.4979 * sin(2.0 * (d - f)) -
            0.1500 * sin(m) -
            0.1226 * sin(2.0 * d) +
            0.1176 * sin(2.0 * f) -
            0.0801 * sin(2.0 * (mPrime - f))

        return normalize360(meanOmega + correction)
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
        return when (graha) {
            Graha.SUN -> sunApparentTropicalLongitude(jdTt, nutation)
            Graha.MOON -> moonApparentTropicalLongitude(jdTt, nutation)
            Graha.MERCURY, Graha.VENUS, Graha.MARS, Graha.JUPITER, Graha.SATURN ->
                planetApparentTropicalLongitude(graha, jdTt, nutation)
            Graha.RAHU -> rahuTropicalLongitude(jdTt, nodeType)
            Graha.KETU -> normalize360(rahuTropicalLongitude(jdTt, nodeType) + 180.0)
            Graha.LAGNA -> 0.0
        }
    }

    /**
     * Sidereal Longitude of a single Graha (excluding Lagna) at a given JD_TT.
     */
    fun grahaSiderealLongitude(
        graha: Graha,
        jdTt: Double,
        ayanamsaType: AyanamsaType,
        nodeType: NodeType
    ): Double {
        val trop = grahaTropicalLongitude(graha, jdTt, nodeType)
        val ayanamsa = ayanamsaDegrees(jdTt, ayanamsaType)
        return normalize360(trop - ayanamsa)
    }

    /**
     * Quadrant-Safe Ascendant (Lagna) Tropical Longitude.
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
        val nut = nutation ?: computeNutation(jdTt)
        val tUt = (jdUt - JD_J2000) / 36525.0
        val gmstDeg = normalize360(
            280.46061837 +
                360.98564736629 * (jdUt - JD_J2000) +
                0.000387933 * tUt * tUt -
                (tUt * tUt * tUt) / 38710000.0
        )
        val epsRad = nut.trueObliquityDeg * DEG_TO_RAD
        val gastDeg = normalize360(gmstDeg + nut.deltaPsiDeg * cos(epsRad))
        val ramcRad = normalize360(gastDeg + lonDeg) * DEG_TO_RAD
        val clampedLat = latDeg.coerceIn(-89.9, 89.9) * DEG_TO_RAD

        val y = cos(ramcRad)
        val x = -(sin(ramcRad) * cos(epsRad) + tan(clampedLat) * sin(epsRad))
        return normalize360(atan2(y, x) * RAD_TO_DEG)
    }

    fun ascendantSiderealLongitude(
        jdUt: Double,
        jdTt: Double,
        latDeg: Double,
        lonDeg: Double,
        ayanamsaType: AyanamsaType,
        nutation: NutationResult? = null
    ): Double {
        val trop = ascendantTropicalLongitude(jdUt, jdTt, latDeg, lonDeg, nutation)
        val ayan = ayanamsaDegrees(jdTt, ayanamsaType)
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
        val pada = (floor(remInNak / (nakSpan / 4.0)).toInt() + 1).coerceIn(1, 4)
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
        val ayanamsa = ayanamsaDegrees(jdTt, ayanamsaType)

        val ascTrop = ascendantTropicalLongitude(jdUt, jdTt, latDeg, lonDeg, nut)
        val rahuTrop = rahuTropicalLongitude(jdTt, nodeType)
        val ketuTrop = normalize360(rahuTrop + 180.0)
        val rahuRetro = isRetrograde(Graha.RAHU, jdTt, nodeType, rahuTrop)

        val positions = ArrayList<PlanetaryPosition>(10)
        positions += buildPosition(Graha.LAGNA, ascTrop, ayanamsa, false)

        for (graha in Graha.NINE_GRAHAS) {
            val trop = when (graha) {
                Graha.RAHU -> rahuTrop
                Graha.KETU -> ketuTrop
                else -> grahaTropicalLongitude(graha, jdTt, nodeType, nut)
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

    /** Fast helper for single-graha sidereal Rasi index (0..11) used in Transits & Time-Machine. */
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
