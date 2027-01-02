package com.infrascroll.app.model

/** Everything the app remembers about one card. The card text itself lives in the curriculum. */
data class CardProgress(
    val masteryScore: Float = 0.2f,
    val timesSeen: Int = 0,
    val timesWrong: Int = 0,
    val totalDwellMs: Long = 0L,
    val lastReviewedEpochMs: Long = 0L,
    val isBookmarked: Boolean = false
)

/** All saved data. Daily activity is stored by ISO date, such as "2027-01-02". */
data class UserProgress(
    val cards: Map<String, CardProgress> = emptyMap(),
    val activity: Map<String, DailyActivity> = emptyMap(),
    /** Finished lessons, labs and drills, such as "azure/identity". */
    val completed: Set<String> = emptySet(),
    /** The id of the chosen roadmap, or null before the first choice. */
    val pathId: String? = null
)

fun LearningCard.withProgress(progress: CardProgress?): LearningCard =
    if (progress == null) this else copy(
        masteryScore = progress.masteryScore,
        timesSeen = progress.timesSeen,
        timesWrong = progress.timesWrong,
        totalDwellMs = progress.totalDwellMs,
        lastReviewedEpochMs = progress.lastReviewedEpochMs,
        isBookmarked = progress.isBookmarked
    )

fun LearningCard.toProgress(): CardProgress = CardProgress(
    masteryScore = masteryScore,
    timesSeen = timesSeen,
    timesWrong = timesWrong,
    totalDwellMs = totalDwellMs,
    lastReviewedEpochMs = lastReviewedEpochMs,
    isBookmarked = isBookmarked
)
