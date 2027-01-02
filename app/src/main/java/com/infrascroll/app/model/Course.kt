package com.infrascroll.app.model

/** One learning path in the order of its syllabus. Its outline is loaded at the start, from assets/courses. */
data class Course(
    /** The name of its folder, and the first part of its page paths and progress ids. */
    val id: String,
    /** The place in the list of learning paths. */
    val order: Int,
    val title: String,
    val about: String,
    /** What a module is called, for example "Skill". Empty if there is only one. */
    val unit: String,
    /** The topic that lends its colours. */
    val styleTopic: String,
    /** Rules for every lab. */
    val rules: List<String>,
    val project: CourseProject?,
    val modules: List<CourseModule>
) {
    val topics: List<CourseTopic> get() = modules.flatMap { it.topics }
    val concepts: List<Concept> get() = topics.flatMap { it.concepts }

    fun topicOf(conceptId: String): CourseTopic? =
        topics.find { topic -> topic.concepts.any { it.id == conceptId } }

    fun moduleOf(topic: CourseTopic): CourseModule = modules.first { topic in it.topics }
}

/** One large exercise for the whole course. */
data class CourseProject(val title: String, val goal: String, val steps: List<String>)

data class CourseModule(
    val number: Int,
    val title: String,
    /** The topic of the app with labs, drills and interview questions for this skill, or null. */
    val topicId: String?,
    /** The share of the exam, for example "20–25%", or empty. */
    val weight: String,
    val goal: String,
    val checklist: List<String>,
    val topics: List<CourseTopic>
) {
    val concepts: List<Concept> get() = topics.flatMap { it.concepts }
}

data class CourseTopic(
    val id: String,
    val title: String,
    /** The task from daily work that the syllabus gives for this topic, or empty. */
    val angle: String,
    /** One for each point of the syllabus. */
    val concepts: List<Concept>,
    val courseId: String
) {
    /** Saved progress uses this, so renaming a topic id loses its tick. */
    val testId: String get() = "$courseId/test-$id"

    /** Only then does the topic have a file with lessons. */
    val hasLessons: Boolean get() = concepts.any { it.status == ConceptStatus.READY }
}

enum class ConceptStatus {
    /** It has a complete [ConceptLesson]. */
    READY,

    /** Lessons of the 18 topics explain it. */
    COVERED,

    /** Its lesson comes from a Word file. */
    IMPORTED,

    /** The lesson is not written yet. */
    DRAFT
}

/** One line of the outline. Its [ConceptLesson] is read when the learner opens the topic. */
data class Concept(
    val id: String,
    val title: String,
    val syllabus: String,
    /** Null while there is no complete lesson. */
    val minutes: Int?,
    /** Progress ids of lessons that explain this point, such as "terraform/state". */
    val covers: List<String>,
    /** Progress ids of lessons that only touch this point. */
    val related: List<String>,
    val courseId: String,
    /** A lesson from a Word file, or empty. */
    val text: List<TextBlock> = emptyList(),
    /** The Word file that names this concept, or null. */
    val source: ConceptSource? = null
) {
    /** Saved progress uses this, so renaming a concept id loses its tick. */
    val progressId: String get() = "$courseId/$id"

    val status: ConceptStatus
        get() = when {
            minutes != null -> ConceptStatus.READY
            covers.isNotEmpty() -> ConceptStatus.COVERED
            text.isNotEmpty() -> ConceptStatus.IMPORTED
            else -> ConceptStatus.DRAFT
        }
}

data class ConceptSource(val documentName: String, val revision: Int, val updatedMs: Long)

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
