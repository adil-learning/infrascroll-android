package com.infrascroll.app.reminder

import com.infrascroll.app.algorithm.FeedRecommendationEngine
import com.infrascroll.app.model.LearningCard
import com.infrascroll.app.model.UserProgress
import com.infrascroll.app.model.withProgress
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** Decides when to remind and what to say. */
object ReminderPolicy {

    val REMINDER_TIME: LocalTime = LocalTime.of(20, 0)

    fun delayUntilNext(now: ZonedDateTime, time: LocalTime = REMINDER_TIME): Duration {
        val todayAtTime = now.toLocalDate().atTime(time).atZone(now.zone)
        val next = if (todayAtTime.isAfter(now)) {
            todayAtTime
        } else {
            now.toLocalDate().plusDays(1).atTime(time).atZone(now.zone)
        }
        return Duration.between(now, next)
    }

    /** Returns null when there is nothing worth interrupting the user for. */
    fun message(
        cards: List<LearningCard>,
        progress: UserProgress,
        nowMs: Long,
        zone: ZoneId
    ): String? {
        val current = cards.map { it.withProgress(progress.cards[it.id]) }
        val due = current.count { FeedRecommendationEngine.isDue(it, nowMs) }
        if (due > 0) {
            return if (due == 1) "1 card is ready for review." else "$due cards are ready for review."
        }

        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate().toString()
        val practisedToday = (progress.activity[today]?.cardsCompleted ?: 0) > 0
        val hasNewCards = current.any { it.timesSeen == 0 }
        return if (!practisedToday && hasNewCards) "A new scenario is waiting for you." else null
    }
}
