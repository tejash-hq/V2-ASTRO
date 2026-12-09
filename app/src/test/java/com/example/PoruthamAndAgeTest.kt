package com.example

import com.example.astro.AppLanguage
import com.example.astro.AyanamsaType
import com.example.astro.DashaSandhiSeverity
import com.example.astro.EphemerisEngine
import com.example.astro.Graha
import com.example.astro.NodeType
import com.example.astro.PoruthamEngine
import com.example.astro.PoruthamStatus
import com.example.astro.VargaAndDignityEngine
import com.example.astro.VimshottariDashaEngine
import com.example.data.LocalDateTimeParts
import com.example.data.LocationAndTimezoneService
import com.example.ui.AgeFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PoruthamAndAgeTest {

    @Test
    fun ageFormatterHandlesPastInfantAndFutureDatesBilingually() {
        val today = Triple(2026, 6, 15)

        val adultDob = LocalDateTimeParts(1996, 3, 10, 9, 0, 0)
        assertEquals(
            "Age: 30 yrs, 3 mos",
            AgeFormatter.formatAgeBadge(adultDob, AppLanguage.EN, today)
        )
        assertEquals(
            "வயது: 30 வருடம், 3 மாதம்",
            AgeFormatter.formatAgeBadge(adultDob, AppLanguage.TA, today)
        )

        val exactBirthday = LocalDateTimeParts(2000, 6, 15, 0, 0, 0)
        assertEquals(
            "Age: 26 yrs",
            AgeFormatter.formatAgeBadge(exactBirthday, AppLanguage.EN, today)
        )

        val infantDob = LocalDateTimeParts(2026, 1, 10, 8, 0, 0)
        assertEquals(
            "Age: 5 mos, 5 days",
            AgeFormatter.formatAgeBadge(infantDob, AppLanguage.EN, today)
        )

        val futureDob = LocalDateTimeParts(2030, 1, 1, 0, 0, 0)
        assertEquals(
            "Future Date",
            AgeFormatter.formatAgeBadge(futureDob, AppLanguage.EN, today)
        )
        assertEquals(
            "எதிர்காலத் தேதி",
            AgeFormatter.formatAgeBadge(futureDob, AppLanguage.TA, today)
        )
    }

    @Test
    fun poruthamEngineProducesAllSevenChecksAnd30YearTimeline() {
        val brideDt = LocalDateTimeParts(1997, 4, 14, 10, 30, 0)
        val groomDt = LocalDateTimeParts(1995, 11, 22, 6, 15, 0)

        val brideEpoch = LocationAndTimezoneService.localToEpochMillis(brideDt, 330)
        val groomEpoch = LocationAndTimezoneService.localToEpochMillis(groomDt, 330)

        val brideChart = EphemerisEngine.calculateChart(
            epochMillis = brideEpoch,
            latDeg = 13.0827,
            lonDeg = 80.2707,
            ayanamsaType = AyanamsaType.THIRUKANIDHA,
            nodeType = NodeType.MEAN
        )
        val groomChart = EphemerisEngine.calculateChart(
            epochMillis = groomEpoch,
            latDeg = 13.0827,
            lonDeg = 80.2707,
            ayanamsaType = AyanamsaType.THIRUKANIDHA,
            nodeType = NodeType.MEAN
        )

        val brideTree = VimshottariDashaEngine.buildTree(brideEpoch, brideChart.moon.siderealLongitude)
        val groomTree = VimshottariDashaEngine.buildTree(groomEpoch, groomChart.moon.siderealLongitude)

        val analysis = PoruthamEngine.analyze(
            brideChart = brideChart,
            brideDashaTree = brideTree,
            groomChart = groomChart,
            groomDashaTree = groomTree,
            matchStartYear = 2026,
            nowEpochMillis = LocationAndTimezoneService.localToEpochMillis(
                LocalDateTimeParts(2026, 6, 15, 12, 0, 0),
                330
            )
        )

        assertEquals(7, analysis.clashChecks.size)
        assertEquals(2026, analysis.matchStartYear)
        assertEquals(2056, analysis.matchEndYear)
        assertTrue(analysis.timelineSegments.isNotEmpty())
        assertTrue(analysis.dashaAlignmentPercent in 0..100)
        assertTrue(analysis.brideActiveDasha != null)
        assertTrue(analysis.groomActiveDasha != null)
        assertEquals(
            7,
            analysis.harmoniousCheckCount + analysis.cautionCount + analysis.clashCount
        )
    }

    @Test
    fun identicalBirthChartsTriggerSevereDashaSandhiAndSameLagnaHarmony() {
        val dt = LocalDateTimeParts(1996, 8, 12, 9, 45, 0)
        val epoch = LocationAndTimezoneService.localToEpochMillis(dt, 330)
        val chart = EphemerisEngine.calculateChart(
            epochMillis = epoch,
            latDeg = 13.0827,
            lonDeg = 80.2707,
            ayanamsaType = AyanamsaType.THIRUKANIDHA,
            nodeType = NodeType.MEAN
        )
        val tree = VimshottariDashaEngine.buildTree(epoch, chart.moon.siderealLongitude)

        val analysis = PoruthamEngine.analyze(
            brideChart = chart,
            brideDashaTree = tree,
            groomChart = chart,
            groomDashaTree = tree,
            matchStartYear = 2026
        )

        // Same birth time => identical Mahadasha transitions within 30 years => Severe (< 6 mos) Dasha Sandhi
        assertTrue(analysis.dashaSandhiOverlaps.isNotEmpty())
        assertTrue(analysis.dashaSandhiOverlaps.all { it.severity == DashaSandhiSeverity.SEVERE })
        assertEquals(PoruthamStatus.CLASH, analysis.sandhiStatus)
        assertEquals(VargaAndDignityEngine.MutualFriendship.SAME_LORD, analysis.lordFriendship)
        assertEquals("1/1 Same Lagna", analysis.lagnaAxisLabelEn)
    }

    @Test
    fun mutualNaturalFriendshipMatchesParashariTable() {
        assertEquals(
            VargaAndDignityEngine.MutualFriendship.BEST_FRIEND,
            VargaAndDignityEngine.mutualNaturalRelationship(Graha.SUN, Graha.JUPITER)
        )
        assertEquals(
            VargaAndDignityEngine.MutualFriendship.BITTER_ENEMY,
            VargaAndDignityEngine.mutualNaturalRelationship(Graha.SUN, Graha.SATURN)
        )
        assertEquals(
            VargaAndDignityEngine.MutualFriendship.SAME_LORD,
            VargaAndDignityEngine.mutualNaturalRelationship(Graha.VENUS, Graha.VENUS)
        )
    }
}
