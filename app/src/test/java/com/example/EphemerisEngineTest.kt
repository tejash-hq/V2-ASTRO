package com.example

import com.example.astro.AyanamsaType
import com.example.astro.Dignity
import com.example.astro.EphemerisEngine
import com.example.astro.GocharaEngine
import com.example.astro.Graha
import com.example.astro.NodeType
import com.example.astro.ReverseTimeMachineEngine
import com.example.astro.SaniTransitTag
import com.example.astro.VargaAndDignityEngine
import com.example.astro.VargaType
import com.example.astro.VimshottariDashaEngine
import com.example.data.LocalDateTimeParts
import com.example.data.LocationAndTimezoneService
import com.example.ui.JyotishViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class EphemerisEngineTest {

    @Test
    fun verifyJ2000PlanetaryLongitudesAndNodes() {
        // J2000.0 epoch: 2000-01-01 12:00:00 TT -> JD_TT = 2451545.0
        val jdTt = 2451545.0
        val sunLon = EphemerisEngine.sunApparentTropicalLongitude(jdTt)
        val moonLon = EphemerisEngine.moonApparentTropicalLongitude(jdTt)
        val mercLon = EphemerisEngine.planetApparentTropicalLongitude(Graha.MERCURY, jdTt)
        val venusLon = EphemerisEngine.planetApparentTropicalLongitude(Graha.VENUS, jdTt)
        val marsLon = EphemerisEngine.planetApparentTropicalLongitude(Graha.MARS, jdTt)
        val jupLon = EphemerisEngine.planetApparentTropicalLongitude(Graha.JUPITER, jdTt)
        val satLon = EphemerisEngine.planetApparentTropicalLongitude(Graha.SATURN, jdTt)
        val meanRahu = EphemerisEngine.rahuTropicalLongitude(jdTt, NodeType.MEAN)
        val trueRahu = EphemerisEngine.rahuTropicalLongitude(jdTt, NodeType.TRUE)

        // Official JPL Horizons / Meeus J2000.0 geocentric apparent ecliptic longitudes:
        // Sun ~ 280.37°, Moon ~ 223.32°, Mercury ~ 271.89°, Venus ~ 241.57°,
        // Mars ~ 327.96°, Jupiter ~ 25.25°, Saturn ~ 40.40°, Mean Node ~ 125.04°
        assertEquals(280.37, sunLon, 0.15)
        assertEquals(223.32, moonLon, 0.25)
        assertEquals(271.89, mercLon, 0.50)
        assertEquals(241.57, venusLon, 0.35)
        assertEquals(327.96, marsLon, 0.35)
        assertEquals(25.25, jupLon, 0.35)
        assertEquals(40.40, satLon, 0.35)
        assertEquals(125.0445, meanRahu, 0.01)
        assertTrue("True node should be within 2 deg of Mean node", abs(trueRahu - meanRahu) < 2.0)

        // Retrograde rules: Sun & Moon never retrograde; Mean Rahu always retrograde
        assertFalse(EphemerisEngine.isRetrograde(Graha.SUN, jdTt, NodeType.TRUE))
        assertFalse(EphemerisEngine.isRetrograde(Graha.MOON, jdTt, NodeType.TRUE))
        assertTrue(EphemerisEngine.isRetrograde(Graha.RAHU, jdTt, NodeType.MEAN))
        assertTrue(EphemerisEngine.isRetrograde(Graha.KETU, jdTt, NodeType.MEAN))
    }

    @Test
    fun verifyAyanamsaFormulas() {
        val jdJ2000 = 2451545.0
        assertEquals(23.857092, EphemerisEngine.ayanamsaDegrees(jdJ2000, AyanamsaType.THIRUKANIDHA, deltaPsiDeg = 0.0), 1e-6)
        assertEquals(23.729167, EphemerisEngine.ayanamsaDegrees(jdJ2000, AyanamsaType.KP, deltaPsiDeg = 0.0), 1e-6)
        assertEquals(22.460148, EphemerisEngine.ayanamsaDegrees(jdJ2000, AyanamsaType.BV_RAMAN, deltaPsiDeg = 0.0), 1e-6)

        // Default True Lahiri Ayanamsa includes nutation in longitude (deltaPsiDeg)
        val deltaPsiJ2000 = EphemerisEngine.computeNutationDeltaPsiDeg(jdJ2000)
        assertEquals(
            23.857092 + deltaPsiJ2000,
            EphemerisEngine.ayanamsaDegrees(jdJ2000, AyanamsaType.THIRUKANIDHA),
            1e-9
        )

        // 25 years later (T = 0.25): Mean Lahiri increases by 25 * 50.290966 / 3600 = 0.34924°
        val jd2025 = jdJ2000 + 36525.0 * 0.25
        assertEquals(
            23.857092 + 0.3492428,
            EphemerisEngine.ayanamsaDegrees(jd2025, AyanamsaType.THIRUKANIDHA, deltaPsiDeg = 0.0),
            1e-5
        )
    }

    @Test
    fun verifyQuadrantSafeAscendantContinuity() {
        // Scan 24 hours in 2-hour increments for Chennai (+13.08°N, +80.27°E) and Sydney (-33.87°S, +151.21°E)
        // Ascendant must advance monotonically forward (~30° per 2 hours) with ZERO 180° quadrant flips!
        val baseEpoch = LocationAndTimezoneService.localToEpochMillis(
            LocalDateTimeParts(2025, 3, 21, 0, 0, 0), 330
        )
        for ((lat, lon) in listOf(13.0827 to 80.2707, -33.8688 to 151.2093, 40.7128 to -74.0060)) {
            var prevAsc = EphemerisEngine.calculateChart(
                baseEpoch, lat, lon, AyanamsaType.THIRUKANIDHA, NodeType.TRUE
            ).lagna.siderealLongitude
            for (h in 1..24) {
                val curAsc = EphemerisEngine.calculateChart(
                    baseEpoch + h * 3_600_000L, lat, lon, AyanamsaType.THIRUKANIDHA, NodeType.TRUE
                ).lagna.siderealLongitude
                val delta = EphemerisEngine.wrappedAngleDelta(curAsc, prevAsc)
                assertTrue("Ascendant must advance forward cleanly (delta=$delta at lat=$lat, h=$h)", delta in 5.0..40.0)
                prevAsc = curAsc
            }
        }
    }

    @Test
    fun verifySevenTierParashariDignityAndMoolatrikonaBounds() {
        assertEquals(Dignity.NONE, VargaAndDignityEngine.computeDignity(Graha.LAGNA, 0, 10.0))
        // Sun: 0-20° Leo Moolatrikona, 20-30° Leo Own Sign, Aries Exalted, Libra Debilitated
        assertEquals(Dignity.EXALTED, VargaAndDignityEngine.computeDignity(Graha.SUN, 0, 10.0))
        assertEquals(Dignity.MOOLATRIKONA, VargaAndDignityEngine.computeDignity(Graha.SUN, 4, 15.0))
        assertEquals(Dignity.OWN_SIGN, VargaAndDignityEngine.computeDignity(Graha.SUN, 4, 25.0))
        assertEquals(Dignity.DEBILITATED, VargaAndDignityEngine.computeDignity(Graha.SUN, 6, 10.0))
        // Moon: 0-3° Taurus Exalted, 3-30° Taurus Moolatrikona
        assertEquals(Dignity.EXALTED, VargaAndDignityEngine.computeDignity(Graha.MOON, 1, 2.5))
        assertEquals(Dignity.MOOLATRIKONA, VargaAndDignityEngine.computeDignity(Graha.MOON, 1, 15.0))
        // Mercury: 0-15° Virgo Exalted, 15-20° Moolatrikona, 20-30° Own Sign
        assertEquals(Dignity.EXALTED, VargaAndDignityEngine.computeDignity(Graha.MERCURY, 5, 10.0))
        assertEquals(Dignity.MOOLATRIKONA, VargaAndDignityEngine.computeDignity(Graha.MERCURY, 5, 17.5))
        assertEquals(Dignity.OWN_SIGN, VargaAndDignityEngine.computeDignity(Graha.MERCURY, 5, 25.0))
        // Mars 0-12° Aries, Jupiter 0-10° Sagittarius, Venus 0-15° Libra, Saturn 0-20° Aquarius
        assertEquals(Dignity.MOOLATRIKONA, VargaAndDignityEngine.computeDignity(Graha.MARS, 0, 11.0))
        assertEquals(Dignity.OWN_SIGN, VargaAndDignityEngine.computeDignity(Graha.MARS, 0, 15.0))
        assertEquals(Dignity.MOOLATRIKONA, VargaAndDignityEngine.computeDignity(Graha.JUPITER, 8, 9.0))
        assertEquals(Dignity.OWN_SIGN, VargaAndDignityEngine.computeDignity(Graha.JUPITER, 8, 12.0))
        assertEquals(Dignity.MOOLATRIKONA, VargaAndDignityEngine.computeDignity(Graha.VENUS, 6, 14.0))
        assertEquals(Dignity.OWN_SIGN, VargaAndDignityEngine.computeDignity(Graha.VENUS, 6, 18.0))
        assertEquals(Dignity.MOOLATRIKONA, VargaAndDignityEngine.computeDignity(Graha.SATURN, 10, 19.0))
        assertEquals(Dignity.OWN_SIGN, VargaAndDignityEngine.computeDignity(Graha.SATURN, 10, 22.0))
    }

    @Test
    fun verifyVargasDrishtiSaniTagsAndVimshottari() {
        // D9 Navamsa: 0° Aries -> Aries(0); 3.5° Aries -> Taurus(1)
        assertEquals(0, VargaAndDignityEngine.computeVargaRasi(1.0, VargaType.D9))
        assertEquals(1, VargaAndDignityEngine.computeVargaRasi(3.5, VargaType.D9))

        // Drishti: Mars (+3, +6, +7), Jupiter (+4, +6, +8), Saturn (+2, +6, +9), Rahu/Ketu/Lagna empty
        assertEquals(setOf(3, 6, 7), VargaAndDignityEngine.aspectedRasis(Graha.MARS, 0))
        assertEquals(setOf(4, 6, 8), VargaAndDignityEngine.aspectedRasis(Graha.JUPITER, 0))
        assertEquals(setOf(2, 6, 9), VargaAndDignityEngine.aspectedRasis(Graha.SATURN, 0))
        assertTrue(VargaAndDignityEngine.aspectedRasis(Graha.RAHU, 0).isEmpty())
        assertTrue(VargaAndDignityEngine.aspectedRasis(Graha.KETU, 0).isEmpty())
        assertTrue(VargaAndDignityEngine.aspectedRasis(Graha.LAGNA, 0).isEmpty())

        // Sani Tags
        assertEquals(SaniTransitTag.EZHARAI_VIRAYA, GocharaEngine.computeSaniTag(12))
        assertEquals(SaniTransitTag.EZHARAI_JANMA, GocharaEngine.computeSaniTag(1))
        assertEquals(SaniTransitTag.EZHARAI_PADA, GocharaEngine.computeSaniTag(2))
        assertEquals(SaniTransitTag.ARDHASTAMA, GocharaEngine.computeSaniTag(4))
        assertEquals(SaniTransitTag.KANDAKA, GocharaEngine.computeSaniTag(7))
        assertEquals(SaniTransitTag.ASHTAMA, GocharaEngine.computeSaniTag(8))
        assertNull(GocharaEngine.computeSaniTag(5))

        // Vimshottari 5-level lazy tree
        val birthMs = LocationAndTimezoneService.localToEpochMillis(
            LocalDateTimeParts(1995, 5, 15, 10, 30, 0), 330
        )
        val tree = VimshottariDashaEngine.buildTree(birthMs, 45.0) // Rohini (Moon)
        assertEquals(9, tree.mahadashas.size)
        assertEquals(Graha.MOON, tree.balanceAtBirth.lord)
        val path = VimshottariDashaEngine.findActiveAntaramPath(tree, birthMs + 10L * 365L * 86_400_000L)
        assertNotNull(path)
        // Lazy Level 4 (Sookshma) & Level 5 (Prana)
        val sookshmas = VimshottariDashaEngine.computeChildren(path!!.antaram, birthMs)
        assertTrue(sookshmas.isNotEmpty())
        val pranas = VimshottariDashaEngine.computeChildren(sookshmas.first(), birthMs)
        assertTrue(pranas.isNotEmpty())
        assertEquals(5, pranas.first().level)
    }

    @Test
    fun verifyElongationImpossibilityAndTimeMachineSearch() = runBlocking {
        // Sun in Aries(0), Mercury in Cancer(3) -> distance 3 > 1 -> impossible
        val warn1 = ReverseTimeMachineEngine.checkElongationImpossibility(
            mapOf(Graha.SUN to 0, Graha.MERCURY to 3)
        )
        assertTrue(warn1.sunMercuryViolation)
        assertFalse(warn1.sunVenusViolation)

        // Sun in Aries(0), Venus in Leo(4) -> distance 4 > 2 -> impossible
        val warn2 = ReverseTimeMachineEngine.checkElongationImpossibility(
            mapOf(Graha.SUN to 0, Graha.VENUS to 4)
        )
        assertTrue(warn2.sunVenusViolation)

        // Real alignment search: find when Jupiter is in Taurus(1) and Saturn in Aquarius(10) during 2024–2025
        val res = ReverseTimeMachineEngine.search(
            placements = mapOf(Graha.JUPITER to 1, Graha.SATURN to 10),
            startYear = 2024,
            endYear = 2025,
            refLat = 13.0827,
            refLon = 80.2707,
            ayanamsaType = AyanamsaType.THIRUKANIDHA,
            nodeType = NodeType.TRUE,
            allowPartialFallback = true,
            onProgress = {}
        )
        assertFalse(res.isPartialFallback)
        assertTrue("Expected exact 2024-2025 Jupiter-Taurus & Saturn-Aquarius window", res.matches.isNotEmpty())
    }

    @Test
    fun verifyDmsAyanamsaAndSauraDashaDurationFormatting() {
        // Exact Saura sidereal year constant
        assertEquals(365.25636, VimshottariDashaEngine.DAYS_PER_YEAR, 1e-9)

        // Exact DMS Ayanamsa formatting
        assertEquals("23° 51' 26\"", JyotishViewModel.formatAyanamsaDeg(23.857092))
        assertEquals("24° 00' 00\"", JyotishViewModel.formatAyanamsaDeg(23.99999))

        val msPerYear = VimshottariDashaEngine.MS_PER_YEAR
        val msPerDay = VimshottariDashaEngine.MS_PER_DAY

        // Exact 19y Saturn Mahadasha -> no 0m or 0d
        assertEquals("19y" to "19ஆ", JyotishViewModel.formatDashaSpanYmd((19.0 * msPerYear).toLong()))

        // Saturn-Saturn Bhukti (19*19/120 y = 3y 0m 3d) -> omits 0m
        assertEquals("3y 3d" to "3ஆ 3நா", JyotishViewModel.formatDashaSpanYmd(((19.0 * 19.0 / 120.0) * msPerYear).toLong()))

        // Ketu-Ketu Bhukti (7*7/120 y = 4m 27d) -> omits 0y
        assertEquals("4m 27d" to "4மா 27நா", JyotishViewModel.formatDashaSpanYmd(((7.0 * 7.0 / 120.0) * msPerYear).toLong()))

        // Moon-Sun Bhukti (10*6/120 y = 6m exact) -> omits 0y and 0d
        assertEquals("6m" to "6மா", JyotishViewModel.formatDashaSpanYmd((0.5 * msPerYear).toLong()))

        // Days-only Antaram (9 days)
        assertEquals("9d" to "9நா", JyotishViewModel.formatDashaSpanYmd((9.0 * msPerDay).toLong()))

        // Sub-12h sliver fallback
        assertEquals("<1d" to "<1நா", JyotishViewModel.formatDashaSpanYmd((4.0 * 3_600_000.0).toLong()))
    }
}
