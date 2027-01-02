package com.infrascroll.app.algorithm

import com.infrascroll.app.model.CardType
import com.infrascroll.app.model.LearningCard
import com.infrascroll.app.model.SubjectTrack
import kotlin.math.exp
import kotlin.math.max
import kotlin.random.Random

object FeedRecommendationEngine {

    /** Puts cards that are due for review ahead of new ones, whose score is at most 100. */
    private const val DUE_BONUS = 120.0

    fun buildPersonalizedFeed(
        allCards: List<LearningCard>,
        selectedTrack: SubjectTrack?,
        nowMs: Long = System.currentTimeMillis()
    ): List<LearningCard> {
        val filtered = if (selectedTrack != null) {
            allCards.filter { it.subject == selectedTrack }
        } else {
            allCards
        }

        if (filtered.isEmpty()) return emptyList()

        val scored = filtered
            .map { card -> card to calculateEngagementWeight(card, nowMs) }
            .sortedByDescending { it.second }
            .map { it.first }
            .toMutableList()

        val curatedFeed = mutableListOf<LearningCard>()
        val highDopaminePool = scored.filter {
            it.type == CardType.PRODUCTION_FIRE || it.type == CardType.CODE_BUG_HUNT
        }.toMutableList()
        val standardPool = scored.filter {
            it.type != CardType.PRODUCTION_FIRE && it.type != CardType.CODE_BUG_HUNT
        }.toMutableList()

        var step = 0
        while (highDopaminePool.isNotEmpty() || standardPool.isNotEmpty()) {
            val pickHighDopamine = (step % 3 == 0) || standardPool.isEmpty()
            if (pickHighDopamine && highDopaminePool.isNotEmpty()) {
                curatedFeed.add(highDopaminePool.removeAt(0))
            } else if (standardPool.isNotEmpty()) {
                curatedFeed.add(standardPool.removeAt(0))
            }
            step++
        }

        return curatedFeed
    }

    private fun calculateEngagementWeight(card: LearningCard, nowMs: Long): Double {
        if (card.timesSeen == 0) {
            return 85.0 + Random.nextDouble(0.0, 15.0)
        }

        val urgencyToReview = (1.0 - estimatedRetention(card, nowMs)) * 60.0

        val errorBoost = card.timesWrong * 18.0
        val avgDwellSec = (card.totalDwellMs / max(1, card.timesSeen)) / 1000.0
        val hesitationBoost = if (avgDwellSec > 15.0) 12.0 else 0.0

        val masterySuppression = card.masteryScore * 35.0

        val dueBonus = if (isDue(card, nowMs)) DUE_BONUS else 0.0

        return (dueBonus + urgencyToReview + errorBoost + hesitationBoost - masterySuppression) +
            Random.nextDouble(0.0, 8.0)
    }

    /** How likely the card is still remembered, from 1.0 (fresh) down towards 0.0 (forgotten). */
    private fun estimatedRetention(card: LearningCard, nowMs: Long): Double {
        val hoursSinceReview = max(1.0, (nowMs - card.lastReviewedEpochMs) / 3_600_000.0)
        val stabilityHours = max(6.0, card.masteryScore * 168.0)
        return exp(-hoursSinceReview / stabilityHours)
    }

    /** A card is due once it was seen before and is more likely forgotten than remembered. */
    fun isDue(card: LearningCard, nowMs: Long): Boolean =
        card.timesSeen > 0 && estimatedRetention(card, nowMs) < 0.5

    fun recordInteraction(
        card: LearningCard,
        wasCorrect: Boolean,
        dwellTimeMs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): LearningCard {
        val delta = if (wasCorrect) {
            if (dwellTimeMs < 20_000L) 0.22f else 0.14f
        } else {
            -0.25f
        }
        val updatedMastery = (card.masteryScore + delta).coerceIn(0.05f, 1.0f)
        return card.copy(
            masteryScore = updatedMastery,
            timesSeen = card.timesSeen + 1,
            timesWrong = if (wasCorrect) card.timesWrong else card.timesWrong + 1,
            totalDwellMs = card.totalDwellMs + dwellTimeMs,
            lastReviewedEpochMs = nowMs
        )
    }
}
