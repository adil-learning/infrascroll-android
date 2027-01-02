package com.infrascroll.app.model

/** Learning content. It is loaded from the JSON files in assets. */
data class Curriculum(
    val topics: List<Topic> = emptyList(),
    val cards: List<LearningCard> = emptyList(),
    val paths: List<LearningPath> = emptyList(),
    /** Including the content from Word files. */
    val courses: List<Course> = emptyList(),
    val documents: ImportedContent = ImportedContent()
) {
    fun topic(id: String): Topic? = topics.find { it.id == id }
}

enum class Level(val label: String) {
    BASIC("Basic"),
    INTERMEDIATE("Intermediate"),
    ADVANCED("Advanced")
}

data class Topic(
    val id: String,
    val order: Int,
    val title: String,
    val tagline: String,
    val subjects: Set<SubjectTrack>,
    val lessons: List<Lesson>,
    val labs: List<Lab>,
    val drills: List<Drill>,
    val scenarios: List<Scenario>,
    val interview: List<InterviewQuestion>,
    val resources: List<Resource>,
    val quiz: List<LearningCard>
) {
    /** Saved progress uses these, so renaming a topic or item id loses its tick. */
    fun progressId(itemId: String): String = "$id/$itemId"

    val progressIds: List<String>
        get() = (lessons.map { it.id } + labs.map { it.id } + drills.map { it.id } +
            scenarios.map { it.id }).map(::progressId)
}

data class Lesson(
    val id: String,
    val level: Level,
    val module: String,
    val minutes: Int,
    val title: String,
    val sections: List<LessonSection>,
    val takeaways: List<String>
)

data class LessonSection(val heading: String, val body: String, val code: String?)

data class Lab(
    val id: String,
    val level: Level,
    val minutes: Int,
    val title: String,
    val goal: String,
    val needs: String,
    val cost: String,
    val steps: List<LabStep>,
    val challenge: String
)

data class LabStep(val text: String, val command: String?, val expect: String?)

/** A command the learner types from memory. */
data class Drill(
    val id: String,
    val task: String,
    val answers: List<String>,
    val hint: String,
    val why: String
)

/** A production incident, opened step by step so the learner can think before each finding. */
data class Scenario(
    val id: String,
    val level: Level,
    val title: String,
    val situation: String,
    /** For each step, [LabStep.expect] is what the investigation found. */
    val steps: List<LabStep>,
    val rootCause: String,
    val fix: String,
    val prevention: String,
    val interviewAnswer: String
)

data class InterviewQuestion(
    val id: String,
    val level: Level,
    val question: String,
    val answer: String
)

data class Resource(val title: String, val url: String, val note: String)
