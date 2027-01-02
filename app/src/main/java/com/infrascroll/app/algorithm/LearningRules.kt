package com.infrascroll.app.algorithm

import com.infrascroll.app.model.Drill
import com.infrascroll.app.model.Lesson
import com.infrascroll.app.model.Topic

/** [progress] runs from 0 to 1 within the current level. */
data class XpLevel(val number: Int, val progress: Float, val xpToNext: Int)

object LearningRules {

    const val LESSON_XP = 15
    const val LAB_XP = 40
    const val SCENARIO_XP = 25
    const val DRILL_XP = 5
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
    fun completion(topic: Topic, completed: Set<String>): Float {
        val ids = topic.progressIds
        return if (ids.isEmpty()) 0f else ids.count { it in completed } / ids.size.toFloat()
    }

    /** The next unread lesson, from the topic where the learner has read most but not finished. */
    fun nextLesson(topics: List<Topic>, completed: Set<String>): Pair<Topic, Lesson>? = topics
        .mapNotNull { topic ->
            topic.lessons.find { topic.progressId(it.id) !in completed }?.let { topic to it }
        }
        .maxByOrNull { (topic, _) -> topic.lessons.count { topic.progressId(it.id) in completed } }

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
