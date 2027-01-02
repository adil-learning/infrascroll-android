package com.infrascroll.app.algorithm

import com.infrascroll.app.model.InterviewPillar
import com.infrascroll.app.model.LearningCard
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Calculations behind the Progress and Interview screens. */
object InsightRules {

    /** Average mastery from 0 to 1. A card that was never answered counts as 0. */
    fun readiness(cards: List<LearningCard>): Float =
        if (cards.isEmpty()) 0f
        else cards.map { if (it.timesSeen == 0) 0f else it.masteryScore }.average().toFloat()

    fun readinessByPillar(cards: List<LearningCard>): Map<InterviewPillar, Float> {
        val byPillar = cards.groupBy { it.pillar }
        return InterviewPillar.entries.associateWith { readiness(byPillar[it].orEmpty()) }
    }

    /** Weeks from oldest to newest, each Monday to Sunday. Days after today are null. */
    fun heatmapWeeks(today: LocalDate, weeks: Int): List<List<LocalDate?>> {
        val thisMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return (weeks - 1 downTo 0).map { weeksAgo ->
            val monday = thisMonday.minusWeeks(weeksAgo.toLong())
            (0L..6L).map { offset -> monday.plusDays(offset).takeUnless { it.isAfter(today) } }
        }
    }

    /** Colour strength for one day, from 0 (nothing) to 4 (busy). */
    fun heatmapLevel(cardsCompleted: Int): Int = when {
        cardsCompleted <= 0 -> 0
        cardsCompleted < 3 -> 1
        cardsCompleted < 6 -> 2
        cardsCompleted < 10 -> 3
        else -> 4
    }
}
