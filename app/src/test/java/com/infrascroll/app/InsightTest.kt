package com.infrascroll.app

import com.infrascroll.app.algorithm.InsightRules
import com.infrascroll.app.data.SeedCurriculum
import com.infrascroll.app.model.CardType
import com.infrascroll.app.model.FeedFilter
import com.infrascroll.app.model.InterviewPillar
import com.infrascroll.app.model.SubjectTrack
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InsightTest {

    private val cards = SeedCurriculum.getInitialCards()

    @Test
    fun `readiness starts at zero and averages seen and unseen cards`() {
        assertEquals(0f, InsightRules.readiness(emptyList()), 0f)
        assertEquals(0f, InsightRules.readiness(cards), 0f)

        val oneStrong = listOf(cards[0].copy(timesSeen = 3, masteryScore = 0.8f), cards[1])
        assertEquals(0.4f, InsightRules.readiness(oneStrong), 0.001f)
    }

    @Test
    fun `every interview pillar gets a score`() {
        val scores = InsightRules.readinessByPillar(cards)
        assertEquals(InterviewPillar.entries.toSet(), scores.keys)
    }

    @Test
    fun `heatmap ends today and hides future days`() {
        val saturday = LocalDate.of(2027, 1, 2)
        val weeks = InsightRules.heatmapWeeks(saturday, 12)

        assertEquals(12, weeks.size)
        assertTrue(weeks.all { it.size == 7 })
        assertEquals(saturday, weeks.last()[5])
        assertEquals(null, weeks.last()[6])
        assertEquals(LocalDate.of(2026, 10, 12), weeks.first().first())
    }

    @Test
    fun `heatmap gets stronger with more cards`() {
        assertEquals(listOf(0, 1, 2, 3, 4), listOf(0, 1, 3, 6, 10).map(InsightRules::heatmapLevel))
    }

    @Test
    fun `filters pick the right cards`() {
        val saved = cards[0].copy(isBookmarked = true)
        assertTrue(FeedFilter.Saved.matches(saved))
        assertEquals(0, cards.count(FeedFilter.Saved::matches))
        assertEquals(
            cards.count { it.type == CardType.PRODUCTION_FIRE },
            cards.count(FeedFilter.WarRoom::matches)
        )
        val azure = FeedFilter.ByTopic("terraform", setOf(SubjectTrack.AZURE_TERRAFORM))
        assertEquals(3, cards.count(azure::matches))
    }
}
