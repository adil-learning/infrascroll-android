package com.infrascroll.app.model

/** The plan from the first lesson to the first job. It is loaded from assets/path.json. */
data class LearningPath(val phases: List<PathPhase> = emptyList()) {
    val weeks: List<PathWeek> get() = phases.flatMap { it.weeks }
}

data class PathPhase(val title: String, val result: String, val weeks: List<PathWeek>)

data class PathWeek(
    /** Counts through all phases and starts at 1. */
    val number: Int,
    val title: String,
    val goal: String,
    /** Progress ids of lessons, labs and scenarios, for example "azure/identity". */
    val items: List<String>,
    val missions: List<Mission>,
    val project: Project?
) {
    val progressIds: List<String>
        get() = items + missions.map { it.progressId } + listOfNotNull(project?.progressId)
}

/** A broken system in the practice environment, the folder lab of the repository. */
data class Mission(val id: String, val title: String, val level: Level) {
    val progressId: String get() = "mission/$id"
}

/** Something to build and show to an employer. */
data class Project(
    val id: String,
    val title: String,
    val goal: String,
    val steps: List<String>,
    val done: String,
    /** What to say about it in an interview. */
    val say: String
) {
    val progressId: String get() = "project/$id"
}
