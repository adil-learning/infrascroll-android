package com.infrascroll.app.data

import android.content.Context
import com.infrascroll.app.model.COURSE_ID
import com.infrascroll.app.model.Course
import com.infrascroll.app.model.Curriculum
import com.infrascroll.app.model.LearningPath
import com.infrascroll.app.model.Topic

/** Loads the curriculum once and keeps it. Call it from a background thread. */
object CurriculumSource {

    private const val FOLDER = "curriculum"

    @Volatile
    private var loaded: Curriculum? = null

    fun get(context: Context): Curriculum = loaded ?: synchronized(this) {
        loaded ?: read(context).also { loaded = it }
    }

    fun build(topics: List<Topic>, paths: List<LearningPath>, course: Course): Curriculum {
        val sorted = topics.sortedBy { it.order }
        return Curriculum(sorted, SeedCurriculum.getInitialCards() + sorted.flatMap { it.quiz }, paths, course)
    }

    private fun read(context: Context): Curriculum {
        val assets = context.applicationContext.assets
        fun text(name: String) = assets.open(name).bufferedReader().use { it.readText() }
        return build(
            topics = assets.list(FOLDER).orEmpty().filter { it.endsWith(".json") }
                .map { CurriculumJson.parseTopic(text("$FOLDER/$it")) },
            paths = CurriculumJson.parsePaths(text("roadmaps.json")),
            course = CourseJson.parse(text("$COURSE_ID/course.json")) { text("$COURSE_ID/$it.json") }
        )
    }
}
