package com.example

import com.example.astro.AstroConstants
import com.example.astro.AyanamsaType
import com.example.astro.ChartCalculation
import com.example.astro.Dignity
import com.example.astro.EphemerisEngine
import com.example.astro.Graha
import com.example.astro.NodeType
import com.example.astro.PanchangamEngine
import com.example.astro.PlanetaryPosition
import com.example.astro.VargaAndDignityEngine
import com.example.data.LocalDateTimeParts
import com.example.data.LocationAndTimezoneService
import com.example.data.SavedProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PanchangamAndEnhancementsTest {

    private fun makePos(
        graha: Graha,
        sidLon: Double,
        isRetro: Boolean = false
    ): PlanetaryPosition {
        val norm = EphemerisEngine.normalize360(sidLon)
        val rasiIdx = (norm / 30.0).toInt().coerceIn(0, 11)
        val degInRasi = norm - rasiIdx * 30.0
        val nakIdx = (norm / (360.0 / 27.0)).toInt().coerceIn(0, 26)
        return PlanetaryPosition(
            graha = graha,
            tropicalLongitude = norm,
            siderealLongitude = norm,
            rasiIndex = rasiIdx,
            degreeInSign = degInRasi,
            nakshatraIndex = nakIdx,
            pada = 1,
            nakshatraLord = AstroConstants.NAKSHATRAS[nakIdx].lord,
            isRetrograde = isRetro,
            dignity = Dignity.NEUTRAL
        )
    }

    @Test
    fun combustParashariOrbs_exactDirectAndRetrogradeBounds() {
        val sunLon = 100.0

        // Sun, Moon, Rahu, Ketu, Lagna are NEVER combust
        assertFalse(VargaAndDignityEngine.isCombust(makePos(Graha.SUN, 100.0), sunLon))
        assertFalse(VargaAndDignityEngine.isCombust(makePos(Graha.MOON, 102.0), sunLon))
        assertFalse(VargaAndDignityEngine.isCombust(makePos(Graha.RAHU, 101.0), sunLon))
        assertFalse(VargaAndDignityEngine.isCombust(makePos(Graha.KETU, 101.0), sunLon))
        assertFalse(VargaAndDignityEngine.isCombust(makePos(Graha.LAGNA, 101.0), sunLon))

        // Mars <= 17°
        assertTrue(VargaAndDignityEngine.isCombust(makePos(Graha.MARS, 116.5), sunLon))
        assertFalse(VargaAndDignityEngine.isCombust(makePos(Graha.MARS, 117.5), sunLon))

        // Mercury <= 14° Direct, <= 12° Retrograde
        assertTrue(VargaAndDignityEngine.isCombust(makePos(Graha.MERCURY, 113.2, isRetro = false), sunLon))
        assertFalse(VargaAndDignityEngine.isCombust(makePos(Graha.MERCURY, 113.2, isRetro = true), sunLon))
        assertTrue(VargaAndDignityEngine.isCombust(makePos(Graha.MERCURY, 111.8, isRetro = true), sunLon))

        // Venus <= 10° Direct, <= 8° Retrograde
        assertTrue(VargaAndDignityEngine.isCombust(makePos(Graha.VENUS, 109.1, isRetro = false), sunLon))
        assertFalse(VargaAndDignityEngine.isCombust(makePos(Graha.VENUS, 109.1, isRetro = true), sunLon))
        assertTrue(VargaAndDignityEngine.isCombust(makePos(Graha.VENUS, 107.9, isRetro = true), sunLon))

        // Jupiter <= 11°, Saturn <= 15° (wrap-around check at 355° vs 5°)
        assertTrue(VargaAndDignityEngine.isCombust(makePos(Graha.JUPITER, 5.0), 355.0))
        assertFalse(VargaAndDignityEngine.isCombust(makePos(Graha.JUPITER, 7.0), 355.0))
        assertTrue(VargaAndDignityEngine.isCombust(makePos(Graha.SATURN, 9.5), 355.0))
        assertFalse(VargaAndDignityEngine.isCombust(makePos(Graha.SATURN, 11.0), 355.0))
    }

    @Test
    fun vargottamaAndParivartanaDetection_exactRules() {
        // 0°–3°20' Aries is Aries in both D1 and D9 => Vargottama
        assertTrue(VargaAndDignityEngine.isVargottama(makePos(Graha.LAGNA, 1.5)))
        // 10° Aries is Cancer in D9 => not Vargottama
        assertFalse(VargaAndDignityEngine.isVargottama(makePos(Graha.LAGNA, 10.5)))

        // Build chart with Mars in Taurus (Venus sign) and Venus in Aries (Mars sign) => Parivartana
        val positions = listOf(
            makePos(Graha.LAGNA, 1.0),
            makePos(Graha.SUN, 125.0),      // Leo (own)
            makePos(Graha.MOON, 95.0),      // Cancer (own)
            makePos(Graha.MARS, 40.0),      // Taurus (lord Venus)
            makePos(Graha.MERCURY, 70.0),   // Gemini (own)
            makePos(Graha.JUPITER, 250.0),  // Sagittarius (own)
            makePos(Graha.VENUS, 15.0),     // Aries (lord Mars)
            makePos(Graha.SATURN, 310.0),   // Aquarius (own)
            makePos(Graha.RAHU, 200.0),
            makePos(Graha.KETU, 20.0)
        )
        val dummyChart = ChartCalculation(
            epochMillis = 0L,
            julianDayUt = 2451545.0,
            julianDayTt = 2451545.0,
            ayanamsaDeg = 24.0,
            ayanamsaType = AyanamsaType.THIRUKANIDHA,
            nodeType = NodeType.TRUE,
            positions = positions
        )
        val pairs = VargaAndDignityEngine.computeParivartanaPairs(dummyChart)
        assertEquals(1, pairs.size)
        assertEquals(Graha.MARS to Graha.VENUS, pairs[0])
    }

    @Test
    fun mdBdRelationDescriptor_trineAndShashtashtaka() {
        val (trineEn, _, _) = VargaAndDignityEngine.describeMdBdRelation(0, 4) // Aries -> Leo = 5th
        assertTrue(trineEn.contains("5/9"))

        val (clashEn, _, _) = VargaAndDignityEngine.describeMdBdRelation(0, 5) // Aries -> Virgo = 6th
        assertTrue(clashEn.contains("6/8"))

        val (axisEn, _, _) = VargaAndDignityEngine.describeMdBdRelation(0, 6) // Aries -> Libra = 7th
        assertTrue(axisEn.contains("1/7"))
    }

    @Test
    fun panchangamEngine_chennaiMidApril_sunriseTamilMonthHorasAndChandrashtama() {
        // April 15, 2026 in Chennai (IST +05:30) — should be Chithirai month, Wednesday
        val date = LocalDateTimeParts(2026, 4, 15, 12, 0, 0)
        val chennai = LocationAndTimezoneService.CHENNAI_DEFAULT
        val snap = PanchangamEngine.computePanchangam(
            date = date,
            latDeg = chennai.latitude,
            lonDeg = chennai.longitude,
            utcOffsetMinutes = 330,
            ayanamsaType = AyanamsaType.THIRUKANIDHA
        )

        // 1. Sunrise in Chennai in April is ~05:50–06:05 AM; Sunset is ~06:15–06:30 PM
        val riseCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = snap.sunriseMillis + 330L * 60_000L
        }
        val setCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = snap.sunsetMillis + 330L * 60_000L
        }
        assertEquals(5, riseCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(18, setCal.get(Calendar.HOUR_OF_DAY))
        assertTrue(snap.sunsetMillis > snap.sunriseMillis)
        assertTrue(snap.nextSunriseMillis > snap.sunsetMillis)

        // 2. Tamil Solar Month on April 15 should be Chithirai (index 0), day 1..3
        assertEquals("Chithirai", snap.tamilSolarDate.monthEn)
        assertTrue(snap.tamilSolarDate.dayNumber in 1..3)

        // 3. 24 Chaldean Horas starting with weekday lord (Wednesday = Mercury)
        assertEquals(24, snap.horas.size)
        assertEquals(Graha.MERCURY, snap.weekdayLord)
        assertEquals(Graha.MERCURY, snap.horas[0].lord)
        assertEquals(Graha.MOON, snap.horas[1].lord)
        assertEquals(Graha.SATURN, snap.horas[2].lord)

        // 4. Chandrashtama 8th-house formula: affectedRasi = (transitMoonRasi + 5) % 12
        val expectedAffected = (snap.chandrashtama.transitMoonRasi.index + 5) % 12
        assertEquals(expectedAffected, snap.chandrashtama.affectedRasi.index)

        // 5. Saved Profile automatic Chandrashtama detection
        val matchingProfile = SavedProfile(
            id = "test_profile_1",
            name = "Karthik",
            dateTime = LocalDateTimeParts(2026, 4, 15, 12, 0, 0),
            cityName = chennai.name,
            latitude = chennai.latitude,
            longitude = chennai.longitude,
            ianaTimezone = chennai.ianaTimezone,
            utcOffsetMinutes = 330,
            ayanamsa = AyanamsaType.THIRUKANIDHA,
            nodeType = NodeType.TRUE
        )
        val snapWithNonMatching = PanchangamEngine.computePanchangam(
            date = date,
            latDeg = chennai.latitude,
            lonDeg = chennai.longitude,
            utcOffsetMinutes = 330,
            ayanamsaType = AyanamsaType.THIRUKANIDHA,
            savedProfiles = listOf(matchingProfile)
        )
        assertFalse("Karthik" in snapWithNonMatching.chandrashtama.affectedProfileNames)

        val shiftedDate = PanchangamEngine.shiftDateByDays(date, 11)
        val shiftedEpoch = LocationAndTimezoneService.localToEpochMillis(shiftedDate, 330)
        val shiftedMoonRasi = EphemerisEngine.grahaSiderealRasi(
            Graha.MOON,
            EphemerisEngine.epochMillisToJulianDayUt(shiftedEpoch),
            chennai.latitude,
            chennai.longitude,
            AyanamsaType.THIRUKANIDHA,
            NodeType.TRUE
        )
        val affectedCheckProfile = matchingProfile.copy(id = "test_profile_2", name = "Meenakshi", dateTime = shiftedDate)
        val snapWithCheck = PanchangamEngine.computePanchangam(
            date = date,
            latDeg = chennai.latitude,
            lonDeg = chennai.longitude,
            utcOffsetMinutes = 330,
            ayanamsaType = AyanamsaType.THIRUKANIDHA,
            savedProfiles = listOf(affectedCheckProfile)
        )
        val shouldBeFlagged = shiftedMoonRasi == snapWithCheck.chandrashtama.affectedRasi.index ||
            shiftedMoonRasi == snapWithCheck.chandrashtama.secondaryAffectedRasi?.index
        assertEquals(shouldBeFlagged, "Meenakshi" in snapWithCheck.chandrashtama.affectedProfileNames)
    }

    @Test
    fun panchangamEngine_dynamicGowriKuligaiCategoryAndLiveHoraRefresh() {
        // June 21, 2026 (Summer Solstice): Chennai vs London have drastically different day lengths
        val solstice = LocalDateTimeParts(2026, 6, 21, 12, 0, 0)
        val chennai = LocationAndTimezoneService.CHENNAI_DEFAULT
        val london = LocationAndTimezoneService.GLOBAL_HUBS.first { it.name.contains("London") }

        val chennaiSnap = PanchangamEngine.computePanchangam(
            date = solstice,
            latDeg = chennai.latitude,
            lonDeg = chennai.longitude,
            utcOffsetMinutes = 330,
            ayanamsaType = AyanamsaType.THIRUKANIDHA
        )
        val londonSnap = PanchangamEngine.computePanchangam(
            date = solstice,
            latDeg = london.latitude,
            lonDeg = london.longitude,
            utcOffsetMinutes = 60, // BST
            ayanamsaType = AyanamsaType.THIRUKANIDHA
        )

        val chennaiGowriAm = chennaiSnap.dailyTimings.first { it.id == "gowri_morning" }
        val londonGowriAm = londonSnap.dailyTimings.first { it.id == "gowri_morning" }
        val chennaiGowriPm = chennaiSnap.dailyTimings.first { it.id == "gowri_evening" }
        val londonGowriPm = londonSnap.dailyTimings.first { it.id == "gowri_evening" }

        // Dynamic Gowri Nalla Neram must adapt to local astronomical sunrise/sunset (not hardcoded IST)
        assertTrue(chennaiGowriAm.timeRangeText != londonGowriAm.timeRangeText)
        assertTrue(chennaiGowriPm.timeRangeText != londonGowriPm.timeRangeText)

        // 3-state DailyTimingCategory: Kuligai is NEUTRAL_REPEAT, Rahu is INAUSPICIOUS, Gowri is AUSPICIOUS
        val kuligai = chennaiSnap.dailyTimings.first { it.id == "kuligai" }
        val rahu = chennaiSnap.dailyTimings.first { it.id == "rahu_kalam" }
        assertEquals(com.example.astro.DailyTimingCategory.NEUTRAL_REPEAT, kuligai.category)
        assertEquals(com.example.astro.DailyTimingCategory.INAUSPICIOUS, rahu.category)
        assertEquals(com.example.astro.DailyTimingCategory.AUSPICIOUS, chennaiGowriAm.category)

        // refreshActiveHora updates index and progress smoothly without recomputing snapshot
        val thirdHora = chennaiSnap.horas[2]
        val midThirdHoraMs = thirdHora.startMillis + (thirdHora.endMillis - thirdHora.startMillis) / 2L
        val refreshed = PanchangamEngine.refreshActiveHora(chennaiSnap, midThirdHoraMs)
        assertEquals(2, refreshed.activeHoraIndex)
        assertTrue(refreshed.activeHoraProgress in 0.45f..0.55f)
    }
}
