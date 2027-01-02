package com.infrascroll.app

import com.infrascroll.app.algorithm.AnswerShuffler
import com.infrascroll.app.algorithm.FeedRecommendationEngine
import com.infrascroll.app.algorithm.ProgressRules
import com.infrascroll.app.data.ProgressRepository
import com.infrascroll.app.data.ProgressStore
import com.infrascroll.app.data.SeedCurriculum
import com.infrascroll.app.model.Attempt
import com.infrascroll.app.model.CardProgress
import com.infrascroll.app.model.DailyActivity
import com.infrascroll.app.model.ReadPosition
import com.infrascroll.app.model.UserProgress
import com.infrascroll.app.model.withProgress
import com.infrascroll.app.reminder.ReminderPolicy
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ProgressTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val zone = ZoneId.of("Asia/Dubai")
    private val now = ZonedDateTime.of(2027, 1, 2, 19, 0, 0, 0, zone)
    private val nowMs = now.toInstant().toEpochMilli()
    private val today = now.toLocalDate()
    private val cards = SeedCurriculum.getInitialCards()
    private val card = cards.first()

    private fun activeOn(vararg days: LocalDate) = UserProgress(
        activity = days.associate { it.toString() to DailyActivity(it.toString(), cardsCompleted = 1) }
    )

    @Test
    fun `every card has a valid answer and a unique id`() {
        assertEquals(cards.size, cards.map { it.id }.toSet().size)
        cards.forEach { assertTrue(it.id, it.correctOptionIndex in it.options.indices) }
    }

    @Test
    fun `shuffling keeps the right answer right and moves it around`() {
        val rightAnswer = card.options[card.correctOptionIndex]
        val positions = (1..100).map { seed ->
            val shuffled = AnswerShuffler.shuffle(card, Random(seed))
            assertEquals(card.options.toSet(), shuffled.options.toSet())
            assertEquals(rightAnswer, shuffled.options[shuffled.correctOptionIndex])
            shuffled.correctOptionIndex
        }
        assertEquals(card.options.indices.toSet(), positions.toSet())
    }

    @Test
    fun `a correct answer raises mastery and earns xp`() {
        val result = ProgressRules.recordAnswer(UserProgress(), card, true, 5_000, nowMs, zone)

        assertEquals(0.42f, result.cards.getValue(card.id).masteryScore, 0.001f)
        assertEquals(DailyActivity("2027-01-02", 1, 1, 20), result.activity["2027-01-02"])
    }

    @Test
    fun `a wrong answer is counted and keeps the bookmark`() {
        val before = UserProgress(cards = mapOf(card.id to CardProgress(isBookmarked = true)))
        val result = ProgressRules.recordAnswer(before, card, false, 5_000, nowMs, zone)

        val saved = result.cards.getValue(card.id)
        assertEquals(1, saved.timesWrong)
        assertTrue(saved.isBookmarked)
        assertEquals(DailyActivity("2027-01-02", 1, 0, 2), result.activity["2027-01-02"])
    }

    @Test
    fun `streak counts days in a row and survives until today ends`() {
        val yesterday = today.minusDays(1)
        assertEquals(0, ProgressRules.currentStreak(UserProgress(), today))
        assertEquals(2, ProgressRules.currentStreak(activeOn(today, yesterday), today))
        assertEquals(1, ProgressRules.currentStreak(activeOn(yesterday), today))
        assertEquals(0, ProgressRules.currentStreak(activeOn(today.minusDays(2)), today))
    }

    @Test
    fun `a seen card becomes due later but a new card never does`() {
        val seen = card.withProgress(CardProgress(timesSeen = 1, lastReviewedEpochMs = nowMs))
        assertFalse(FeedRecommendationEngine.isDue(seen, nowMs))
        assertTrue(FeedRecommendationEngine.isDue(seen, nowMs + Duration.ofDays(2).toMillis()))
        assertFalse(FeedRecommendationEngine.isDue(card, nowMs))
    }

    @Test
    fun `progress survives being saved and loaded`() {
        val file = File(folder.root, "progress.json")
        val original = ProgressRules.recordAnswer(UserProgress(), card, true, 5_000, nowMs, zone)

        ProgressStore(file).write(original)

        assertEquals(original, ProgressStore(file).read())
    }

    @Test
    fun `progress of version 1 is converted and the old file is kept`() {
        val old = """{"version":1,"cards":{"az_02":{"mastery":0.42,"seen":3,"wrong":1,"dwellMs":15826,
            "lastReviewedMs":1798873472008,"bookmarked":true}},"activity":{"2027-01-02":{"cards":1,
            "scenarios":1,"xp":20,"lessons":2}},"completed":["az104/tenant","azure/identity"],"path":"devops"}"""
        val file = File(folder.root, "progress.json").apply { writeText(old) }
        val store = ProgressStore(file)

        val progress = store.read()
        store.write(ProgressRules.writeNote(progress, "az104/tenant", "One tenant per company", nowMs))
        val converted = ProgressStore(file).read()

        assertEquals(CardProgress(0.42f, 3, 1, 15826, 1798873472008, true), converted.cards["az_02"])
        assertEquals(DailyActivity("2027-01-02", 1, 1, 20, 2), converted.activity["2027-01-02"])
        assertEquals(setOf("az104/tenant", "azure/identity"), converted.completed)
        assertEquals("devops", converted.pathId)
        assertEquals("One tenant per company", converted.notes.getValue("az104/tenant").text)
        assertEquals(old, File(folder.root, "progress.json.v1").readText())
    }

    @Test
    fun `notes, bookmarks, positions and attempts survive a restart`() {
        val id = "az104/tenant"
        val attempt = Attempt(nowMs, 75, "I check the \"logs\" first\nthen DNS", mapOf("security" to 50))
        val file = File(folder.root, "progress.json")
        var progress = ProgressRules.writeNote(UserProgress(), id, "Tenant ≠ subscription", nowMs)
        progress = ProgressRules.toggleBookmark(progress, id)
        progress = ProgressRules.recordReading(progress, id, ReadPosition(2, 840, nowMs))
        progress = ProgressRules.recordAttempt(progress, id, attempt)

        ProgressStore(file).write(progress)

        assertEquals(progress, ProgressStore(file).read())
        assertEquals(listOf(attempt), progress.attempts[id])
        assertFalse(File(folder.root, "progress.json.v1").exists())
    }

    @Test
    fun `an empty note and a second tap on the bookmark remove them, and old attempts make room`() {
        val noted = ProgressRules.writeNote(UserProgress(), "a", "text", nowMs)
        assertEquals(UserProgress(), ProgressRules.writeNote(noted, "a", "  ", nowMs))
        val marked = ProgressRules.toggleBookmark(UserProgress(), "a")
        assertEquals(UserProgress(), ProgressRules.toggleBookmark(marked, "a"))

        val many = (1..25).fold(UserProgress()) { progress, score ->
            ProgressRules.recordAttempt(progress, "a", Attempt(nowMs, score))
        }
        assertEquals((6..25).toList(), many.attempts.getValue("a").map { it.score })
    }

    @Test
    fun `a damaged file is set aside instead of crashing`() {
        val file = File(folder.root, "progress.json").apply { writeText("{ broken") }

        assertEquals(UserProgress(), ProgressStore(file).read())
        assertEquals("{ broken", File(folder.root, "progress.json.corrupt").readText())
    }

    @Test
    fun `changes made at the same time are all kept`() {
        val file = File(folder.root, "progress.json")
        val repository = ProgressRepository(ProgressStore(file))
        runBlocking {
            repeat(50) {
                launch(Dispatchers.Default) {
                    repository.update { ProgressRules.recordAnswer(it, card, true, 1_000, nowMs, zone) }
                }
            }
        }
        assertEquals(50, ProgressStore(file).read().cards.getValue(card.id).timesSeen)
    }

    @Test
    fun `reminder is booked for the next 8 pm`() {
        assertEquals(Duration.ofHours(1), ReminderPolicy.delayUntilNext(now))
        assertEquals(Duration.ofHours(24), ReminderPolicy.delayUntilNext(now.withHour(20)))
        assertEquals(Duration.ofHours(23), ReminderPolicy.delayUntilNext(now.withHour(21)))
    }

    @Test
    fun `reminder matches what there is to do`() {
        assertEquals(
            "A new scenario is waiting for you.",
            ReminderPolicy.message(cards, UserProgress(), nowMs, zone)
        )
        assertNull(ReminderPolicy.message(cards, activeOn(today), nowMs, zone))

        val oneDue = UserProgress(cards = mapOf(card.id to CardProgress(timesSeen = 1)))
        assertEquals("1 card is ready for review.", ReminderPolicy.message(cards, oneDue, nowMs, zone))
    }
}
