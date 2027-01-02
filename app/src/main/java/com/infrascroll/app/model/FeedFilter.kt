package com.infrascroll.app.model

/** What the feed shows. Each one is a circle in the bar at the top of the feed. */
sealed interface FeedFilter {
    data object All : FeedFilter
    data object WarRoom : FeedFilter
    data object Saved : FeedFilter
    data class ByTopic(val topicId: String, val subjects: Set<SubjectTrack>) : FeedFilter

    fun matches(card: LearningCard): Boolean = when (this) {
        All -> true
        WarRoom -> card.type == CardType.PRODUCTION_FIRE
        Saved -> card.isBookmarked
        is ByTopic -> card.subject in subjects
    }
}

val Topic.feedFilter: FeedFilter get() = FeedFilter.ByTopic(id, subjects)
