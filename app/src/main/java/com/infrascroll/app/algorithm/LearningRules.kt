package com.infrascroll.app.algorithm

import com.infrascroll.app.model.Concept
import com.infrascroll.app.model.ConceptLesson
import com.infrascroll.app.model.ConceptStatus
import com.infrascroll.app.model.Drill
import com.infrascroll.app.model.LearningPath
import com.infrascroll.app.model.Lesson
import com.infrascroll.app.model.PathWeek
import com.infrascroll.app.model.Question
import com.infrascroll.app.model.Topic
import kotlin.random.Random

/** [progress] runs from 0 to 1 within the current level. */
data class XpLevel(val number: Int, val progress: Float, val xpToNext: Int)

object LearningRules {

    const val LESSON_XP = 15
    const val LAB_XP = 40
    const val SCENARIO_XP = 25
    const val DRILL_XP = 5
    const val TASK_XP = 10
    const val MISSION_XP = 50
    const val PROJECT_XP = 200
    const val CONCEPT_XP = 20
    const val TEST_XP = 50
    private const val XP_PER_LEVEL = 250

    fun levelFor(totalXp: Int): XpLevel {
        val intoLevel = totalXp % XP_PER_LEVEL
        return XpLevel(
            number = totalXp / XP_PER_LEVEL + 1,
            progress = intoLevel / XP_PER_LEVEL.toFloat(),
            xpToNext = XP_PER_LEVEL - intoLevel
        )
    }

    /** Share of a topic's lessons, labs, scenarios and drills that are done, from 0 to 1. */
    fun completion(topic: Topic, completed: Set<String>): Float =
        share(topic.progressIds, completed)

    /** The first unread lesson of the roadmap. Lessons read out of order are skipped. */
    fun nextLesson(path: LearningPath, topics: List<Topic>, completed: Set<String>): Pair<Topic, Lesson>? =
        path.weeks.asSequence().flatMap { it.items }.filter { it !in completed }
            .firstNotNullOfOrNull { lesson(topics, it) }

    /** The topic and lesson with this progress id, or null if it is a lab or scenario. */
    fun lesson(topics: List<Topic>, progressId: String): Pair<Topic, Lesson>? {
        val topic = topics.find { it.id == progressId.substringBefore('/') } ?: return null
        return topic.lessons.find { it.id == progressId.substringAfter('/') }?.let { topic to it }
    }

    /** The first week with an unread lesson. After the last lesson, the first week with something open. */
    fun currentWeek(path: LearningPath, topics: List<Topic>, completed: Set<String>): PathWeek? =
        path.weeks.find { week -> week.items.any { it !in completed && lesson(topics, it) != null } }
            ?: path.weeks.find { week -> week.progressIds.any { it !in completed } }

    fun completion(week: PathWeek, completed: Set<String>): Float = share(week.progressIds, completed)

    fun completion(path: LearningPath, completed: Set<String>): Float =
        share(path.weeks.flatMap { it.progressIds }, completed)

    /** A point that other lessons explain is done as soon as all of them are read. */
    fun isDone(concept: Concept, completed: Set<String>): Boolean = when (concept.status) {
        ConceptStatus.READY, ConceptStatus.IMPORTED -> concept.progressId in completed
        ConceptStatus.COVERED -> completed.containsAll(concept.covers)
        ConceptStatus.DRAFT -> false
    }

    /** Drafts don't count, because nobody can finish them yet. */
    fun completion(concepts: List<Concept>, completed: Set<String>): Float {
        val open = concepts.filter { it.status != ConceptStatus.DRAFT }
        return if (open.isEmpty()) 0f else open.count { isDone(it, completed) } / open.size.toFloat()
    }

    /** For example "3 of 31 concepts done  ·  5 still to be written". */
    fun summary(concepts: List<Concept>, completed: Set<String>): String {
        val drafts = concepts.count { it.status == ConceptStatus.DRAFT }
        val done = "${concepts.count { isDone(it, completed) }} of ${concepts.size - drafts} concepts done"
        return when (drafts) {
            0 -> done
            concepts.size -> "$drafts still to be written"
            else -> "$done  ·  $drafts still to be written"
        }
    }

    /** One question from each concept, in random order. */
    fun test(lessons: List<ConceptLesson>, random: Random): List<Pair<ConceptLesson, Question>> =
        lessons.shuffled(random).map { it to it.quiz.random(random) }

    fun isPassed(right: Int, questions: Int): Boolean = right * 100 >= questions * 80

    private fun share(ids: List<String>, completed: Set<String>): Float =
        if (ids.isEmpty()) 0f else ids.count { it in completed } / ids.size.toFloat()

    /** Forgives spacing and the curly quotes that phone keyboards insert, but nothing else. */
    fun isCorrect(drill: Drill, typed: String): Boolean =
        drill.answers.any { normalise(it) == normalise(typed) }

    private fun normalise(text: String): String = text
        .replace('“', '"').replace('”', '"')
        .replace('‘', '\'').replace('’', '\'')
        .replace("—", "--")
        .trim()
        .removePrefix("$ ")
        .replace(Regex("\\s+"), " ")
}
