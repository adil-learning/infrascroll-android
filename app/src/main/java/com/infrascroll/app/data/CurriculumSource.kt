package com.infrascroll.app.data

import android.content.Context
import com.infrascroll.app.algorithm.ImportRules
import com.infrascroll.app.model.Course
import com.infrascroll.app.model.CourseTopic
import com.infrascroll.app.model.Curriculum
import com.infrascroll.app.model.ImportedContent
import com.infrascroll.app.model.LearningPath
import com.infrascroll.app.model.Topic
import com.infrascroll.app.model.TopicLessons
import java.io.File

/** Loads the curriculum once and keeps it. Lessons of a course are read topic by topic. */
object CurriculumSource {

    private const val FOLDER = "curriculum"
    private const val COURSES = "courses"

    @Volatile
    private var loaded: Curriculum? = null

    /** The content of the app alone, without the Word files. */
    private var shipped: Curriculum? = null

    /** The last opened topic, so that going from concept to concept needs no new reading. */
    @Volatile
    private var latest: Pair<String, TopicLessons>? = null

    /** Call it from a background thread. */
    fun get(context: Context): Curriculum = loaded ?: synchronized(this) {
        loaded ?: withDocuments(shippedWith(context), store(context).read()).also { loaded = it }
    }

    /** Saves what was imported from Word files and returns the new curriculum. Needs a background thread. */
    fun saveDocuments(context: Context, content: ImportedContent): Curriculum = synchronized(this) {
        store(context).write(content)
        withDocuments(shippedWith(context), content).also { loaded = it }
    }

    private fun shippedWith(context: Context) = shipped ?: read(context).also { shipped = it }

    private fun withDocuments(curriculum: Curriculum, content: ImportedContent) =
        curriculum.copy(courses = ImportRules.merge(curriculum.courses, content), documents = content)

    private fun store(context: Context) =
        DocumentStore(File(context.applicationContext.filesDir, "documents.json"))

    fun build(topics: List<Topic>, paths: List<LearningPath>, courses: List<Course>): Curriculum {
        val sorted = topics.sortedBy { it.order }
        return Curriculum(
            topics = sorted,
            cards = SeedCurriculum.getInitialCards() + sorted.flatMap { it.quiz },
            paths = paths,
            courses = courses.sortedBy { it.order }
        )
    }

    /** The lessons of a topic if they are in memory, or null. */
    fun openedLessons(topic: CourseTopic): TopicLessons? =
        latest?.takeIf { it.first == fileOf(topic) }?.second

    /** Call it from a background thread. */
    fun lessons(context: Context, topic: CourseTopic): TopicLessons = openedLessons(topic)
        ?: CourseJson.parseLessons(text(context, fileOf(topic))).also { latest = fileOf(topic) to it }

    private fun fileOf(topic: CourseTopic) = "$COURSES/${topic.courseId}/${topic.id}.json"

    private fun text(context: Context, name: String): String =
        context.applicationContext.assets.open(name).bufferedReader().use { it.readText() }

    private fun read(context: Context): Curriculum {
        val assets = context.applicationContext.assets
        return build(
            topics = assets.list(FOLDER).orEmpty().filter { it.endsWith(".json") }
                .map { CurriculumJson.parseTopic(text(context, "$FOLDER/$it")) },
            paths = CurriculumJson.parsePaths(text(context, "roadmaps.json")),
            courses = assets.list(COURSES).orEmpty()
                .map { CourseJson.parseOutline(text(context, "$COURSES/$it/course.json")) }
        )
    }
}
