package com.infrascroll.app

import com.infrascroll.app.algorithm.FeedRecommendationEngine
import com.infrascroll.app.algorithm.LearningRules
import com.infrascroll.app.algorithm.ProgressRules
import com.infrascroll.app.data.CourseJson
import com.infrascroll.app.data.CurriculumJson
import com.infrascroll.app.data.CurriculumSource
import com.infrascroll.app.data.ProgressJson
import com.infrascroll.app.model.Concept
import com.infrascroll.app.model.ConceptStatus
import com.infrascroll.app.model.CourseTopic
import com.infrascroll.app.model.Level
import com.infrascroll.app.model.UserProgress
import com.infrascroll.app.ui.InfraUiState
import com.infrascroll.app.ui.parentOf
import java.io.File
import java.net.URI
import java.time.LocalDate
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checks the JSON content files, so a mistake in a lesson fails the pipeline and not the phone. */
class CurriculumTest {

    private val topics = File("src/main/assets/curriculum").listFiles { file -> file.extension == "json" }!!
        .map { CurriculumJson.parseTopic(it.readText()) }
    private val paths = CurriculumJson.parsePaths(File("src/main/assets/roadmaps.json").readText())
    /** The full roadmap. It comes first, so it is the default. */
    private val path = paths.first()
    private val coursesFolder = File("src/main/assets/courses")
    private val courses = coursesFolder.listFiles()!!
        .map { CourseJson.parseOutline(File(it, "course.json").readText()) }
    private val course = courses.first { it.id == "az104" }
    private val curriculum = CurriculumSource.build(topics, paths, courses)
    private val azure = curriculum.topic("azure")!!
    private val today = LocalDate.of(2027, 1, 2)

    private val allItems = topics.flatMap { topic ->
        (topic.lessons.map { it.id } + topic.labs.map { it.id } + topic.scenarios.map { it.id })
            .map(topic::progressId)
    }

    private fun lessonsOf(topic: CourseTopic) =
        CourseJson.parseLessons(File(coursesFolder, "${topic.courseId}/${topic.id}.json").readText())

    private fun assertUnique(what: String, ids: List<String>) {
        val repeated = ids.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
        assertTrue("Repeated $what: $repeated", repeated.isEmpty())
    }

    @Test
    fun `every topic has lessons at every level and something in each section`() {
        assertEquals(18, topics.size)
        assertEquals((1..18).toList(), topics.map { it.order }.sorted())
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
    fun `the first roadmap contains every lesson, lab and scenario once`() {
        assertEquals("zero", path.id)
        assertEquals(allItems.sorted(), path.weeks.flatMap { it.items }.sorted())
    }

    @Test
    fun `every roadmap is complete and points to things that exist`() {
        assertEquals(listOf("zero", "devops", "azure"), paths.map { it.id })
        paths.forEach { path ->
            assertTrue(path.id, curriculum.topic(path.styleTopic) != null && path.rules.isNotEmpty())
            assertUnique("steps in ${path.id}", path.weeks.map { it.label } + path.weeks.map { it.title })
            assertUnique("items in ${path.id}", path.weeks.flatMap { it.progressIds })
            path.weeks.forEach { week ->
                assertEquals(week.title, emptyList<String>(), week.items - allItems.toSet())
                assertTrue(week.title, week.items.isNotEmpty())
            }
        }
        // Lessons and missions are shared between roadmaps. Tasks and projects are not.
        assertUnique("tasks", paths.flatMap { it.weeks }.flatMap { it.tasks }.map { it.id })
        assertUnique("projects", paths.flatMap { it.weeks }.mapNotNull { it.project?.id })
    }

    @Test
    fun `the chosen roadmap is saved, and work counts in all of them`() {
        val saved = UserProgress(completed = setOf("azure/identity"), pathId = "azure")
        assertEquals(saved, ProgressJson.decode(ProgressJson.encode(saved)))
        assertNull(ProgressJson.decode(ProgressJson.encode(UserProgress())).pathId)

        assertEquals("zero", InfraUiState(paths = paths).path.id)
        assertEquals("azure", InfraUiState(paths = paths, pathId = "azure").path.id)
        assertEquals("zero", InfraUiState(paths = paths, pathId = "removed").path.id)
        listOf("zero", "azure").forEach { id ->
            assertTrue(id, LearningRules.completion(paths.first { it.id == id }, saved.completed) > 0f)
        }
    }

    @Test
    fun `every mission of the practice environment is in the app and exists`() {
        val started = Regex("""lab\.sh (?:start|check|solution) ([\w-]+)""")
        val inLabs = topics.flatMap { it.labs }.flatMap { it.steps }.mapNotNull { it.command }
            .flatMap { command -> started.findAll(command).map { it.groupValues[1] } }
        val files = File("../lab/missions").listFiles()!!.map { it.nameWithoutExtension }

        assertEquals(files.toSet(), (inLabs + paths.flatMap { it.weeks }.flatMap { it.missions }.map { it.id }).toSet())
    }

    @Test
    fun `next lesson and week follow the roadmap`() {
        val lessons = path.weeks.flatMap { it.items }.filter { LearningRules.lesson(topics, it) != null }
        fun next(done: Set<String>) = LearningRules.nextLesson(path, topics, done)
            ?.let { (topic, lesson) -> topic.progressId(lesson.id) }

        assertEquals(lessons[0], next(emptySet()))
        // A lesson that was read earlier is skipped.
        assertEquals(lessons[2], next(setOf(lessons[0], lessons[1])))
        assertNull(next(lessons.toSet()))

        assertEquals(1, LearningRules.currentWeek(path, topics, emptySet())?.number)
        assertEquals(2, LearningRules.currentWeek(path, topics, path.weeks[0].items.toSet())?.number)
        // All lessons are read, but the labs of the first week are open.
        assertEquals(1, LearningRules.currentWeek(path, topics, lessons.toSet())?.number)
        assertNull(LearningRules.currentWeek(path, topics, path.weeks.flatMap { it.progressIds }.toSet()))
    }

    @Test
    fun `the course keeps the modules and topics of the syllabus`() {
        assertEquals((1..5).toList(), course.modules.map { it.number })
        assertEquals(listOf(5, 5, 6, 7, 6), course.modules.map { it.topics.size })
        assertEquals(listOf(10, 10, 8, 11, 7), course.modules[0].topics.map { it.concepts.size })
        assertTrue(course.modules[0].concepts.all { it.status == ConceptStatus.READY })
        courses.flatMap { it.topics }.filter { it.hasLessons }.forEach { topic ->
            // The outline and the file with the lessons must list the same concepts.
            val ready = topic.concepts.filter { it.status == ConceptStatus.READY }.map { it.id }
            assertEquals(topic.title, ready, lessonsOf(topic).lessons.map { it.conceptId })
            assertTrue(topic.title, lessonsOf(topic).case.solution.isNotEmpty())
        }
        courses.forEach { course ->
            assertUnique("pages in ${course.id}", course.concepts.map { it.id } + course.topics.map { it.id })
        }
    }

    @Test
    fun `every concept is a complete lesson`() {
        courses.flatMap { it.topics }.filter { it.hasLessons }.flatMap { lessonsOf(it).lessons }.forEach { concept ->
            val texts = with(concept) { listOf(simple, why, diagram, security, powershell, cli, case.design) }
            texts.forEach { assertTrue(concept.conceptId, it.length > 30) }
            assertTrue(concept.conceptId, concept.lab.steps.size >= 4 && concept.how.size >= 3)
            assertTrue(concept.conceptId, concept.terms.size >= 3 && concept.trouble.size >= 3)
            assertTrue(concept.conceptId, concept.compare.all { it.size == concept.compare[0].size })
            assertEquals(concept.conceptId, 5, concept.quiz.size)
            concept.quiz.forEach {
                assertEquals(it.question, 4, it.options.toSet().size)
                assertTrue(it.question, it.correct in it.options.indices && it.why.isNotEmpty())
            }
        }
    }

    /** Ticks, notes and scores on the phone hang on these ids. New ones may be added to the list. */
    @Test
    fun `no id that a phone may have saved has disappeared`() {
        val ids = topics.flatMap { it.progressIds } + paths.flatMap { it.weeks }.flatMap { it.progressIds } +
            courses.flatMap { it.concepts }.map { it.progressId } +
            courses.flatMap { it.topics }.map { it.testId }
        val saved = File("src/test/resources/saved-ids.txt").readLines()

        assertEquals(601, saved.size)
        assertEquals(emptyList<String>(), saved - ids.toSet())
    }

    @Test
    fun `the three learning paths hold every concept of both documents`() {
        assertEquals(listOf("az104", "devops", "gethired"), curriculum.courses.map { it.id })
        assertEquals(listOf(262, 364, 31), curriculum.courses.map { it.concepts.size })
        assertEquals(listOf(29, 70, 6), curriculum.courses.map { it.topics.size })
        assertEquals(listOf(5, 12, 1), curriculum.courses.map { it.modules.size })
        courses.forEach { course ->
            assertTrue(course.id, curriculum.topic(course.styleTopic) != null && course.rules.isNotEmpty())
            // The same point twice in one topic would mean a doubled import.
            course.topics.forEach { topic -> assertUnique(topic.title, topic.concepts.map { it.syllabus }) }
            course.modules.mapNotNull { it.topicId }.forEach { assertTrue(it, curriculum.topic(it) != null) }
        }
    }

    @Test
    fun `concepts lead to lessons that exist`() {
        courses.flatMap { it.concepts }.forEach { concept ->
            val links = concept.covers + concept.related
            links.forEach { assertTrue("${concept.id} to $it", LearningRules.lesson(topics, it) != null) }
            assertUnique("links in ${concept.id}", links)
            if (concept.status == ConceptStatus.READY) assertTrue(concept.id, links.isEmpty())
        }
    }

    @Test
    fun `a concept counts as done when its lessons are read, and a draft never counts`() {
        fun concept(id: String, minutes: Int? = null, covers: List<String> = emptyList()) =
            Concept(id, id, id, minutes, covers, emptyList(), "c")

        val ready = concept("a", minutes = 5)
        val covered = concept("b", covers = listOf("git/model", "git/undo"))
        val draft = concept("d")
        val all = listOf(ready, covered, draft)

        assertFalse(LearningRules.isDone(covered, setOf("git/model")))
        assertTrue(LearningRules.isDone(covered, setOf("git/model", "git/undo")))
        assertFalse(LearningRules.isDone(draft, setOf("c/d")))
        assertEquals(0.5f, LearningRules.completion(all, setOf("c/a")), 0f)
        assertEquals(0f, LearningRules.completion(listOf(draft), emptySet()), 0f)
        assertEquals("1 of 2 concepts done  ·  1 still to be written", LearningRules.summary(all, setOf("c/a")))
        assertEquals("1 still to be written", LearningRules.summary(listOf(draft), emptySet()))
    }

    @Test
    fun `a course has its own folder and no name that another page uses`() {
        courses.forEach { assertTrue(it.id, File(coursesFolder, it.id).isDirectory) }
        assertUnique("page names", courses.map { it.id } + topics.map { it.id } + "path" + "documents")
    }

    @Test
    fun `back leads from a concept and its test to the topic`() {
        fun back(path: String) = parentOf(path, courses)

        assertEquals("az104/topic/entra", back("az104/concept/tenant"))
        assertEquals("az104/topic/rbac", back("az104/test/rbac"))
        assertEquals("az104", back("az104/topic/rbac"))
        assertEquals("", back("az104"))
        assertEquals("azure", back("azure/lesson/identity"))
        assertEquals("path", back("path/week/3"))
    }

    @Test
    fun `a course test asks about each concept once, and 80 percent passes`() {
        val topic = course.topics.first()
        val test = LearningRules.test(lessonsOf(topic).lessons, Random(1))

        assertEquals(topic.concepts.map { it.id }.toSet(), test.map { it.first.conceptId }.toSet())
        assertTrue(test.all { (concept, question) -> question in concept.quiz })
        assertTrue(LearningRules.isPassed(8, 10))
        assertFalse(LearningRules.isPassed(5, 7))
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
