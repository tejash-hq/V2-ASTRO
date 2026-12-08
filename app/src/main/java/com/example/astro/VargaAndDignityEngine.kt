package com.example.astro

import kotlin.math.floor

/**
 * Parashari 7-tier Planetary Dignities, 14 Divisional Charts (D1–D60), and Graha Drishti rules.
 */
object VargaAndDignityEngine {

    // Naisargika Maitri (Natural Friendship) table
    private val NATURAL_FRIENDS: Map<Graha, Set<Graha>> = mapOf(
        Graha.SUN to setOf(Graha.MOON, Graha.MARS, Graha.JUPITER),
        Graha.MOON to setOf(Graha.SUN, Graha.MERCURY),
        Graha.MARS to setOf(Graha.SUN, Graha.MOON, Graha.JUPITER),
        Graha.MERCURY to setOf(Graha.SUN, Graha.VENUS),
        Graha.JUPITER to setOf(Graha.SUN, Graha.MOON, Graha.MARS),
        Graha.VENUS to setOf(Graha.MERCURY, Graha.SATURN),
        Graha.SATURN to setOf(Graha.MERCURY, Graha.VENUS),
        Graha.RAHU to setOf(Graha.VENUS, Graha.SATURN, Graha.MERCURY),
        Graha.KETU to setOf(Graha.MARS, Graha.VENUS, Graha.SATURN)
    )

    private val NATURAL_ENEMIES: Map<Graha, Set<Graha>> = mapOf(
        Graha.SUN to setOf(Graha.VENUS, Graha.SATURN),
        Graha.MOON to emptySet(),
        Graha.MARS to setOf(Graha.MERCURY),
        Graha.MERCURY to setOf(Graha.MOON),
        Graha.JUPITER to setOf(Graha.MERCURY, Graha.VENUS),
        Graha.VENUS to setOf(Graha.SUN, Graha.MOON),
        Graha.SATURN to setOf(Graha.SUN, Graha.MOON, Graha.MARS),
        Graha.RAHU to setOf(Graha.SUN, Graha.MOON, Graha.MARS),
        Graha.KETU to setOf(Graha.SUN, Graha.MOON)
    )

    /**
     * Exact 7-tier Parashari Dignities with exact degree bounds for Exaltation & Moolatrikona.
     * Ascendant (LAGNA) returns Dignity.NONE ("—").
     */
    fun computeDignity(graha: Graha, rasiIndex: Int, degreeInSign: Double): Dignity {
        if (graha == Graha.LAGNA) return Dignity.NONE

        when (graha) {
            Graha.SUN -> {
                if (rasiIndex == 0) return Dignity.EXALTED
                if (rasiIndex == 6) return Dignity.DEBILITATED
                if (rasiIndex == 4) return if (degreeInSign < 20.0) Dignity.MOOLATRIKONA else Dignity.OWN_SIGN
            }
            Graha.MOON -> {
                if (rasiIndex == 1) return if (degreeInSign < 3.0) Dignity.EXALTED else Dignity.MOOLATRIKONA
                if (rasiIndex == 7) return Dignity.DEBILITATED
                if (rasiIndex == 3) return Dignity.OWN_SIGN
            }
            Graha.MARS -> {
                if (rasiIndex == 9) return Dignity.EXALTED
                if (rasiIndex == 3) return Dignity.DEBILITATED
                if (rasiIndex == 0) return if (degreeInSign < 12.0) Dignity.MOOLATRIKONA else Dignity.OWN_SIGN
                if (rasiIndex == 7) return Dignity.OWN_SIGN
            }
            Graha.MERCURY -> {
                if (rasiIndex == 5) {
                    return when {
                        degreeInSign < 15.0 -> Dignity.EXALTED
                        degreeInSign < 20.0 -> Dignity.MOOLATRIKONA
                        else -> Dignity.OWN_SIGN
                    }
                }
                if (rasiIndex == 11) return Dignity.DEBILITATED
                if (rasiIndex == 2) return Dignity.OWN_SIGN
            }
            Graha.JUPITER -> {
                if (rasiIndex == 3) return Dignity.EXALTED
                if (rasiIndex == 9) return Dignity.DEBILITATED
                if (rasiIndex == 8) return if (degreeInSign < 10.0) Dignity.MOOLATRIKONA else Dignity.OWN_SIGN
                if (rasiIndex == 11) return Dignity.OWN_SIGN
            }
            Graha.VENUS -> {
                if (rasiIndex == 11) return Dignity.EXALTED
                if (rasiIndex == 5) return Dignity.DEBILITATED
                if (rasiIndex == 6) return if (degreeInSign < 15.0) Dignity.MOOLATRIKONA else Dignity.OWN_SIGN
                if (rasiIndex == 1) return Dignity.OWN_SIGN
            }
            Graha.SATURN -> {
                if (rasiIndex == 6) return Dignity.EXALTED
                if (rasiIndex == 0) return Dignity.DEBILITATED
                if (rasiIndex == 10) return if (degreeInSign < 20.0) Dignity.MOOLATRIKONA else Dignity.OWN_SIGN
                if (rasiIndex == 9) return Dignity.OWN_SIGN
            }
            Graha.RAHU -> {
                if (rasiIndex == 1) return Dignity.EXALTED
                if (rasiIndex == 7) return Dignity.DEBILITATED
                if (rasiIndex == 5) return Dignity.MOOLATRIKONA
                if (rasiIndex == 10) return Dignity.OWN_SIGN
            }
            Graha.KETU -> {
                if (rasiIndex == 7) return Dignity.EXALTED
                if (rasiIndex == 1) return Dignity.DEBILITATED
                if (rasiIndex == 11) return Dignity.MOOLATRIKONA
                if (rasiIndex == 8) return Dignity.OWN_SIGN
            }
            Graha.LAGNA -> return Dignity.NONE
        }

        val signLord = AstroConstants.RASIS[rasiIndex].lord
        if (signLord == graha) return Dignity.OWN_SIGN
        val friends = NATURAL_FRIENDS[graha].orEmpty()
        val enemies = NATURAL_ENEMIES[graha].orEmpty()
        return when {
            signLord in friends -> Dignity.FRIENDLY
            signLord in enemies -> Dignity.ENEMY
            else -> Dignity.NEUTRAL
        }
    }

    /**
     * Computes target Rasi index (0..11) for any Divisional Chart (D1 through D60)
     * according to classical Brihat Parashara Hora Shastra rules.
     */
    fun computeVargaRasi(siderealLongitude: Double, varga: VargaType): Int {
        val lon = EphemerisEngine.normalize360(siderealLongitude)
        val sign = floor(lon / 30.0).toInt().coerceIn(0, 11)
        val deg = lon - sign * 30.0
        val isOddSign = (sign % 2 == 0) // Aries (0) = 1st sign = odd

        return when (varga) {
            VargaType.D1 -> sign

            // D2 Hora: Odd sign -> 0..15° Leo(4), 15..30° Cancer(3); Even sign -> 0..15° Cancer(3), 15..30° Leo(4)
            VargaType.D2 -> {
                val firstHalf = deg < 15.0
                if (isOddSign) (if (firstHalf) 4 else 3) else (if (firstHalf) 3 else 4)
            }

            // D3 Drekkana: 1st 10° same sign, 2nd 10° 5th from sign (+4), 3rd 10° 9th from sign (+8)
            VargaType.D3 -> {
                val part = floor(deg / 10.0).toInt().coerceIn(0, 2)
                (sign + part * 4) % 12
            }

            // D4 Chaturthamsa: 7.5° parts -> +0, +3, +6, +9
            VargaType.D4 -> {
                val part = floor(deg / 7.5).toInt().coerceIn(0, 3)
                (sign + part * 3) % 12
            }

            // D7 Saptamsa: Odd starts from same sign; Even starts from 7th (+6)
            VargaType.D7 -> {
                val part = floor(deg / (30.0 / 7.0)).toInt().coerceIn(0, 6)
                val start = if (isOddSign) sign else (sign + 6) % 12
                (start + part) % 12
            }

            // D9 Navamsa: Continuous 3°20' from Aries (equivalent to Movable->same, Fixed->9th, Dual->5th)
            VargaType.D9 -> {
                floor(lon / (30.0 / 9.0)).toInt() % 12
            }

            // D10 Dasamsa: Odd starts from same sign; Even starts from 9th (+8)
            VargaType.D10 -> {
                val part = floor(deg / 3.0).toInt().coerceIn(0, 9)
                val start = if (isOddSign) sign else (sign + 8) % 12
                (start + part) % 12
            }

            // D12 Dwadasamsa: Starts from same sign, 2.5° per division
            VargaType.D12 -> {
                val part = floor(deg / 2.5).toInt().coerceIn(0, 11)
                (sign + part) % 12
            }

            // D16 Shodasamsa: Movable(0,3,6,9)->Aries(0), Fixed(1,4,7,10)->Leo(4), Dual(2,5,8,11)->Sagittarius(8)
            VargaType.D16 -> {
                val part = floor(deg / (30.0 / 16.0)).toInt().coerceIn(0, 15)
                val start = when (sign % 3) {
                    0 -> 0
                    1 -> 4
                    else -> 8
                }
                (start + part) % 12
            }

            // D20 Vimsamsa: Movable->Aries(0), Fixed->Sagittarius(8), Dual->Leo(4)
            VargaType.D20 -> {
                val part = floor(deg / 1.5).toInt().coerceIn(0, 19)
                val start = when (sign % 3) {
                    0 -> 0
                    1 -> 8
                    else -> 4
                }
                (start + part) % 12
            }

            // D24 Chaturvimsamsa: Odd->Leo(4), Even->Cancer(3)
            VargaType.D24 -> {
                val part = floor(deg / 1.25).toInt().coerceIn(0, 23)
                val start = if (isOddSign) 4 else 3
                (start + part) % 12
            }

            // D27 Saptavimsamsa (Bhamsa): Fire(0,4,8)->Aries(0), Earth(1,5,9)->Cancer(3), Air(2,6,10)->Libra(6), Water(3,7,11)->Capricorn(9)
            VargaType.D27 -> {
                val part = floor(deg / (30.0 / 27.0)).toInt().coerceIn(0, 26)
                val start = (sign % 4) * 3
                (start + part) % 12
            }

            // D30 Trimsamsa (Parashari unequal bounds)
            VargaType.D30 -> {
                if (isOddSign) {
                    when {
                        deg < 5.0 -> 0   // Aries (Mars)
                        deg < 10.0 -> 10 // Aquarius (Saturn)
                        deg < 18.0 -> 8  // Sagittarius (Jupiter)
                        deg < 25.0 -> 2  // Gemini (Mercury)
                        else -> 6        // Libra (Venus)
                    }
                } else {
                    when {
                        deg < 5.0 -> 1   // Taurus (Venus)
                        deg < 12.0 -> 5  // Virgo (Mercury)
                        deg < 20.0 -> 11 // Pisces (Jupiter)
                        deg < 25.0 -> 9  // Capricorn (Saturn)
                        else -> 7        // Scorpio (Mars)
                    }
                }
            }

            // D60 Shashtiamsa: 0.5° parts starting from same sign
            VargaType.D60 -> {
                val part = floor(deg / 0.5).toInt().coerceIn(0, 59)
                (sign + part) % 12
            }
        }
    }

    /**
     * Graha Drishti (Sign-based Vedic Planetary Aspects) for the 7 physical Grahas only.
     * Returns aspected Rasi indices (0..11) from the planet's D1 Rasi.
     */
    fun aspectedRasis(graha: Graha, sourceRasiIndex: Int): Set<Int> {
        val offsets = when (graha) {
            Graha.SUN, Graha.MOON, Graha.MERCURY, Graha.VENUS -> listOf(6)
            Graha.MARS -> listOf(3, 6, 7)
            Graha.JUPITER -> listOf(4, 6, 8)
            Graha.SATURN -> listOf(2, 6, 9)
            Graha.RAHU, Graha.KETU, Graha.LAGNA -> emptyList()
        }
        return offsets.map { (sourceRasiIndex + it) % 12 }.toSet()
    }
}
