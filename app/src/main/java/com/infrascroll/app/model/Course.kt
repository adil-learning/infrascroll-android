package com.infrascroll.app.model

/** A course in the order of its syllabus. Its outline is loaded at the start, from assets/courses. */
data class Course(
    /** The name of its folder, and the first part of its page paths and progress ids. */
    val id: String = "",
    val title: String = "",
    /** The date of the exam outline that the course follows. */
    val skills: String = "",
    /** When the facts were last compared with the official documentation. */
    val checked: String = "",
    val modules: List<CourseModule> = emptyList()
) {
    val topics: List<CourseTopic> get() = modules.flatMap { it.topics }
    val concepts: List<Concept> get() = topics.flatMap { it.concepts }

    fun topicOf(conceptId: String): CourseTopic? =
        topics.find { topic -> topic.concepts.any { it.id == conceptId } }
}

data class CourseModule(
    val number: Int,
    val title: String,
    /** The share of the exam, for example "20–25%". */
    val weight: String,
    val goal: String,
    val checklist: List<String>,
    val topics: List<CourseTopic>
) {
    val concepts: List<Concept> get() = topics.flatMap { it.concepts }
}

data class CourseTopic(
    /** Null while the lessons of this topic are not written yet. */
    val id: String?,
    val title: String,
    /** The task from daily work that the syllabus gives for this topic. */
    val angle: String,
    /** The points of the syllabus. Each of them becomes one [Concept]. */
    val points: List<String>,
    val concepts: List<Concept> = emptyList(),
    val courseId: String = ""
) {
    /** Saved progress uses this, so renaming a topic id loses its tick. */
    val testId: String get() = "$courseId/test-$id"
}

/** One line of the outline. Its [ConceptLesson] is read when the learner opens the topic. */
data class Concept(
    val id: String,
    val title: String,
    val syllabus: String,
    val minutes: Int,
    val courseId: String
) {
    /** Saved progress uses this, so renaming a concept id loses its tick. */
    val progressId: String get() = "$courseId/$id"
}

/** The long texts of one topic. They stay out of memory until they are needed. */
data class TopicLessons(val lessons: List<ConceptLesson>, val case: TopicCase) {
    fun lesson(conceptId: String): ConceptLesson = lessons.first { it.conceptId == conceptId }
}

data class ConceptLesson(
    val conceptId: String,
    val simple: String,
    val why: String,
    val diagram: String,
    val terms: List<Term>,
    val how: List<String>,
    /** A table. The first row is the header, the first column names the rows. */
    val compare: List<List<String>>,
    val security: String,
    val lab: PortalLab,
    val powershell: String,
    val cli: String,
    val trouble: List<Trouble>,
    val case: ConceptCase,
    val exam: List<String>,
    val quiz: List<Question>,
    val recap: List<String>
)

data class Term(val term: String, val meaning: String)

data class PortalLab(
    val needs: String,
    val cost: String,
    val steps: List<String>,
    val result: String,
    val cleanup: String
)

data class Trouble(val symptom: String, val cause: String, val check: String, val fix: String)

data class ConceptCase(val need: String, val design: String, val reasoning: String)

data class Question(
    val question: String,
    val options: List<String>,
    val correct: Int,
    val why: String
)

/** A larger exercise at the end of a topic. */
data class TopicCase(
    val title: String,
    val situation: String,
    val tasks: List<String>,
    val solution: List<String>
)
