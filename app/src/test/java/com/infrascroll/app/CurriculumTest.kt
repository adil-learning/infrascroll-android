package com.infrascroll.app

import com.infrascroll.app.algorithm.FeedRecommendationEngine
import com.infrascroll.app.algorithm.LearningRules
import com.infrascroll.app.algorithm.ProgressRules
import com.infrascroll.app.data.CurriculumJson
import com.infrascroll.app.data.CurriculumSource
import com.infrascroll.app.data.ProgressJson
import com.infrascroll.app.model.Level
import com.infrascroll.app.model.UserProgress
import java.io.File
import java.net.URI
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checks the JSON content files, so a mistake in a lesson fails the pipeline and not the phone. */
class CurriculumTest {

    private val topics = File("src/main/assets/curriculum").listFiles { file -> file.extension == "json" }!!
        .map { CurriculumJson.parseTopic(it.readText()) }
    private val curriculum = CurriculumSource.build(topics)
    private val azure = curriculum.topic("azure")!!
    private val today = LocalDate.of(2027, 1, 2)

    private fun assertUnique(what: String, ids: List<String>) {
        val repeated = ids.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
        assertTrue("Repeated $what: $repeated", repeated.isEmpty())
    }

    @Test
    fun `every topic has lessons at every level and something in each section`() {
        assertEquals(10, topics.size)
        assertEquals((1..10).toList(), topics.map { it.order }.sorted())
        topics.forEach { topic ->
            assertEquals(topic.id, Level.entries.toSet(), topic.lessons.map { it.level }.toSet())
            assertTrue(topic.id, topic.labs.isNotEmpty() && topic.drills.isNotEmpty())
            assertTrue(topic.id, topic.interview.isNotEmpty() && topic.resources.isNotEmpty())
            assertTrue(topic.id, topic.quiz.isNotEmpty() && topic.scenarios.isNotEmpty())
        }
    }

    @Test
    fun `ids are unique`() {
        assertUnique("topics", topics.map { it.id })
        assertUnique("cards", curriculum.cards.map { it.id })
        topics.forEach { topic ->
            assertUnique("items in ${topic.id}", topic.progressIds)
            assertUnique("questions in ${topic.id}", topic.interview.map { it.id })
            assertUnique("links in ${topic.id}", topic.resources.map { it.url })
        }
    }

    @Test
    fun `quiz cards have four different options and belong to one topic`() {
        curriculum.cards.forEach { card ->
            assertEquals(card.id, 4, card.options.toSet().size)
            assertTrue(card.id, card.correctOptionIndex in card.options.indices)
            assertEquals(card.id, 1, topics.count { card.subject in it.subjects })
        }
    }

    @Test
    fun `lessons, labs and links are complete`() {
        topics.forEach { topic ->
            topic.lessons.forEach { lesson ->
                assertTrue(lesson.id, lesson.sections.isNotEmpty() && lesson.takeaways.isNotEmpty())
                lesson.sections.forEach { assertTrue("${topic.id} ${lesson.id}", it.body.length > 20) }
            }
            topic.labs.forEach { lab ->
                assertTrue(lab.id, lab.steps.size >= 3)
                lab.steps.forEach { assertTrue("${topic.id} ${lab.id}", it.text.length > 5) }
            }
            topic.scenarios.forEach { scenario ->
                assertTrue(scenario.id, scenario.steps.size >= 2)
                // Every step must lead somewhere, or opening it teaches nothing.
                scenario.steps.forEach { assertTrue("${topic.id} ${scenario.id}", it.expect != null || it.command != null) }
            }
            topic.resources.forEach { assertEquals(it.url, "https", URI(it.url).scheme) }
        }
    }

    @Test
    fun `drills accept their answers and forgive spacing and curly quotes`() {
        topics.forEach { topic ->
            topic.drills.forEach { drill ->
                assertTrue(drill.id, drill.answers.isNotEmpty())
                drill.answers.forEach { assertTrue(it, LearningRules.isCorrect(drill, "  $it ")) }
                assertFalse(drill.id, LearningRules.isCorrect(drill, "something else"))
            }
        }
        val tag = curriculum.topic("sdlc")!!.drills.first { it.id == "tag" }
        assertTrue(LearningRules.isCorrect(tag, "$ git tag  -a v2.0.0 -m “Release 2”"))
    }

    @Test
    fun `finishing a lesson gives xp once and counts for the streak`() {
        val id = azure.progressId(azure.lessons.first().id)
        val once = ProgressRules.completeItem(UserProgress(), id, LearningRules.LESSON_XP, today)
        val twice = ProgressRules.completeItem(once, id, LearningRules.LESSON_XP, today)

        assertEquals(once, twice)
        assertEquals(15, once.activity.getValue("2027-01-02").xpEarned)
        assertEquals(1, ProgressRules.currentStreak(once, today))
        assertEquals(once, ProgressJson.decode(ProgressJson.encode(once)))
    }

    @Test
    fun `progress saved by the first version still loads`() {
        val old = """{"version":1,"cards":{"az_02":{"mastery":0.42,"seen":1,"wrong":0,"dwellMs":15826,
            "lastReviewedMs":1798873472008,"bookmarked":true}},
            "activity":{"2027-01-02":{"cards":1,"scenarios":1,"xp":20}}}"""
        val progress = ProgressJson.decode(old)

        assertTrue(progress.cards.getValue("az_02").isBookmarked)
        assertEquals(1, ProgressRules.currentStreak(progress, today))
        assertTrue(progress.completed.isEmpty())
    }

    @Test
    fun `next lesson follows the topic in progress`() {
        assertEquals(azure.lessons[0], LearningRules.nextLesson(curriculum.topics, emptySet())?.second)

        val git = curriculum.topic("git")!!
        val done = setOf(git.progressId(git.lessons[0].id))
        assertEquals(git to git.lessons[1], LearningRules.nextLesson(curriculum.topics, done))

        val all = topics.flatMap { it.progressIds }.toSet()
        assertNull(LearningRules.nextLesson(curriculum.topics, all))
        assertEquals(1f, LearningRules.completion(git, all), 0f)
    }

    @Test
    fun `cards due for review come before new cards`() {
        val now = 1_800_000_000_000L
        val due = curriculum.cards.last().copy(timesSeen = 1, masteryScore = 1f, lastReviewedEpochMs = 0)
        val feed = FeedRecommendationEngine
            .buildPersonalizedFeed(curriculum.cards.dropLast(1) + due, null, now)

        assertTrue(feed.take(15).any { it.id == due.id })
    }

    @Test
    fun `levels go up every 250 xp`() {
        assertEquals(1, LearningRules.levelFor(0).number)
        assertEquals(2, LearningRules.levelFor(250).number)
        assertEquals(1, LearningRules.levelFor(249).xpToNext)
    }
}
