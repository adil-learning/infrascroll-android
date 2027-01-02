package com.infrascroll.app.model

/** A roadmap to one job. The roadmaps are loaded from assets/roadmaps.json. */
data class LearningPath(
    /** Saved as the chosen roadmap. */
    val id: String = "",
    val title: String = "",
    val duration: String = "",
    /** Who should take this roadmap. */
    val audience: String = "",
    /** The topic that lends its colours and icon. */
    val styleTopic: String = "",
    /** Habits for the whole time. */
    val rules: List<String> = emptyList(),
    val phases: List<PathPhase> = emptyList()
) {
    val weeks: List<PathWeek> get() = phases.flatMap { it.weeks }
}

data class PathPhase(val title: String, val result: String, val weeks: List<PathWeek>)

/** One step of a roadmap. Most steps are a week, and some are a few days. */
data class PathWeek(
    /** Counts through all phases and starts at 1. */
    val number: Int,
    /** For example "Week 3" or "Days 1–2". */
    val label: String,
    val title: String,
    val goal: String,
    /** Progress ids of lessons, labs and scenarios, for example "azure/identity". */
    val items: List<String>,
    val tasks: List<PathTask>,
    val missions: List<Mission>,
    val project: Project?,
    /** What you must be able to do before you go on. */
    val gate: String?
) {
    val progressIds: List<String>
        get() = items + tasks.map { it.progressId } + missions.map { it.progressId } +
            listOfNotNull(project?.progressId)
}

/** Something to do outside the app and then tick. */
data class PathTask(val id: String, val text: String) {
    val progressId: String get() = "task/$id"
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
