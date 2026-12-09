package com.example

import com.example.astro.AyanamsaType
import com.example.astro.NodeType
import com.example.data.LocalDateTimeParts
import com.example.data.ProfileRepository
import com.example.data.SavedProfile
import com.example.data.StudyCategory
import com.example.data.StudyChartsRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyChartsAndPinTest {

    @Test
    fun studyChartsRepository_has36UniqueVerifiedRoddenAaRecords() {
        val records = StudyChartsRepository.ALL_RECORDS
        assertEquals(36, records.size)
        assertEquals(36, records.map { it.id }.toSet().size)
        assertTrue(records.all { it.roddenRating == "AA" })

        val byCat = records.groupingBy { it.category }.eachCount()
        assertEquals(8, byCat[StudyCategory.SPIRITUAL])
        assertEquals(13, byCat[StudyCategory.LEADERS])
        assertEquals(7, byCat[StudyCategory.SCIENCE_TECH])
        assertEquals(8, byCat[StudyCategory.ICONS_ARTS])
    }

    @Test
    fun studyChartsRepository_preservesExactHistoricalLmtLagnas() {
        val cards = StudyChartsRepository.computeAllCards(
            ayanamsaType = AyanamsaType.THIRUKANIDHA,
            nodeType = NodeType.TRUE
        )
        assertEquals(36, cards.size)

        val byId = cards.associateBy { it.record.id }

        // Swami Vivekananda: 12 Jan 1863 06:33 (+05:53 LMT Kolkata) -> Sagittarius (8) Lagna
        assertEquals(8, byId.getValue("aa_vivekananda").lagnaRasiIndex)

        // Mahatma Gandhi: 02 Oct 1869 07:11 (+04:39 LMT Porbandar) -> Libra (6) Lagna
        assertEquals(6, byId.getValue("aa_mahatma_gandhi").lagnaRasiIndex)

        // Albert Einstein: 14 Mar 1879 11:30 (+00:40 LMT Ulm) -> Gemini (2) Lagna
        assertEquals(2, byId.getValue("aa_einstein").lagnaRasiIndex)

        // Rajiv Gandhi: 20 Aug 1944 08:11 (+06:30 War Time Mumbai) -> Leo (4) Lagna
        assertEquals(4, byId.getValue("aa_rajiv_gandhi").lagnaRasiIndex)

        // Barack Obama: 04 Aug 1961 19:24 (-10:00 Honolulu) -> Capricorn (9) Lagna
        assertEquals(9, byId.getValue("aa_obama").lagnaRasiIndex)

        // Every card must have computed influences and non-empty search index
        for (card in cards) {
            assertTrue(card.lagnaInfluencesEn.isNotBlank())
            assertTrue(card.lagnaInfluencesTa.isNotBlank())
            assertTrue(card.searchIndexLower.contains(card.record.nameEn.lowercase()))
        }
    }

    @Test
    fun savedProfile_pinnedSortAlwaysPlacesPinnedFirst() {
        val dt = LocalDateTimeParts(1995, 6, 15, 10, 30, 0)
        val p1 = SavedProfile(
            id = "p1", name = "Old Pinned", notes = "", dateTime = dt,
            utcOffsetMinutes = 330, ianaTimezone = "Asia/Kolkata", cityName = "Chennai",
            latitude = 13.08, longitude = 80.27, ayanamsa = AyanamsaType.THIRUKANIDHA,
            nodeType = NodeType.TRUE, updatedAtMillis = 1000L, isPinned = true
        )
        val p2 = SavedProfile(
            id = "p2", name = "Newest Unpinned", notes = "", dateTime = dt,
            utcOffsetMinutes = 330, ianaTimezone = "Asia/Kolkata", cityName = "Chennai",
            latitude = 13.08, longitude = 80.27, ayanamsa = AyanamsaType.THIRUKANIDHA,
            nodeType = NodeType.TRUE, updatedAtMillis = 9000L, isPinned = false
        )
        val p3 = SavedProfile(
            id = "p3", name = "Newer Pinned", notes = "", dateTime = dt,
            utcOffsetMinutes = 330, ianaTimezone = "Asia/Kolkata", cityName = "Chennai",
            latitude = 13.08, longitude = 80.27, ayanamsa = AyanamsaType.THIRUKANIDHA,
            nodeType = NodeType.TRUE, updatedAtMillis = 5000L, isPinned = true
        )
        val p4 = SavedProfile(
            id = "p4", name = "Older Unpinned", notes = "", dateTime = dt,
            utcOffsetMinutes = 330, ianaTimezone = "Asia/Kolkata", cityName = "Chennai",
            latitude = 13.08, longitude = 80.27, ayanamsa = AyanamsaType.THIRUKANIDHA,
            nodeType = NodeType.TRUE, updatedAtMillis = 3000L, isPinned = false
        )

        val sorted = ProfileRepository.sortProfiles(listOf(p4, p2, p1, p3))
        assertEquals(listOf("p3", "p1", "p2", "p4"), sorted.map { it.id })
        assertTrue(sorted[0].isPinned)
        assertTrue(sorted[1].isPinned)
        assertFalse(sorted[2].isPinned)
        assertFalse(sorted[3].isPinned)
    }
}
