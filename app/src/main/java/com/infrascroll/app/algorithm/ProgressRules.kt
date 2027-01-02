package com.infrascroll.app.algorithm

import com.infrascroll.app.model.CardType
import com.infrascroll.app.model.DailyActivity
import com.infrascroll.app.model.LearningCard
import com.infrascroll.app.model.UserProgress
import com.infrascroll.app.model.toProgress
import com.infrascroll.app.model.withProgress
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Plain rules with no Android code, so they can be unit tested on any computer. */
object ProgressRules {

    private const val XP_PER_LEVEL = 10
    private const val XP_FOR_TRYING = 2

    fun xpFor(card: LearningCard, wasCorrect: Boolean): Int =
        if (wasCorrect) card.difficulty.level * XP_PER_LEVEL else XP_FOR_TRYING

    fun recordAnswer(
        progress: UserProgress,
        card: LearningCard,
        wasCorrect: Boolean,
        dwellTimeMs: Long,
        nowMs: Long,
        zone: ZoneId
    ): UserProgress {
        val updatedCard = FeedRecommendationEngine.recordInteraction(
            card = card.withProgress(progress.cards[card.id]),
            wasCorrect = wasCorrect,
            dwellTimeMs = dwellTimeMs.coerceAtLeast(0L),
            nowMs = nowMs
        )

        val date = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate().toString()
        val day = progress.activity[date] ?: DailyActivity(date)
        val isScenario = card.type == CardType.PRODUCTION_FIRE || card.type == CardType.CODE_BUG_HUNT
        val updatedDay = day.copy(
            cardsCompleted = day.cardsCompleted + 1,
            scenariosSolved = day.scenariosSolved + if (wasCorrect && isScenario) 1 else 0,
            xpEarned = day.xpEarned + xpFor(card, wasCorrect)
        )

        return progress.copy(
            cards = progress.cards + (card.id to updatedCard.toProgress()),
            activity = progress.activity + (date to updatedDay)
        )
    }

    /** Marks a lesson, lab or drill as done. It only earns XP the first time. */
    fun completeItem(
        progress: UserProgress,
        itemId: String,
        xp: Int,
        today: LocalDate
    ): UserProgress {
        if (itemId in progress.completed) return progress
        val date = today.toString()
        val day = progress.activity[date] ?: DailyActivity(date)
        val updatedDay = day.copy(
            lessonsCompleted = day.lessonsCompleted + 1,
            xpEarned = day.xpEarned + xp
        )
        return progress.copy(
            completed = progress.completed + itemId,
            activity = progress.activity + (date to updatedDay)
        )
    }

    /** Days in a row with activity. Today still counts as open, so it can't break the streak yet. */
    fun currentStreak(progress: UserProgress, today: LocalDate): Int {
        fun isActive(day: LocalDate) =
            (progress.activity[day.toString()]?.itemsDone ?: 0) > 0

        var day = if (isActive(today)) today else today.minusDays(1)
        var streak = 0
        while (isActive(day)) {
            streak++
            day = day.minusDays(1)
        }
        return streak
    }
}
