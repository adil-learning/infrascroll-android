package com.infrascroll.app.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.infrascroll.app.algorithm.AnswerShuffler
import com.infrascroll.app.algorithm.FeedRecommendationEngine
import com.infrascroll.app.algorithm.ProgressRules
import com.infrascroll.app.data.CurriculumSource
import com.infrascroll.app.data.ProgressRepository
import com.infrascroll.app.model.CardProgress
import com.infrascroll.app.model.Course
import com.infrascroll.app.model.Curriculum
import com.infrascroll.app.model.DailyActivity
import com.infrascroll.app.model.FeedFilter
import com.infrascroll.app.model.LearningCard
import com.infrascroll.app.model.LearningPath
import com.infrascroll.app.model.Topic
import com.infrascroll.app.model.UserProgress
import com.infrascroll.app.model.withProgress
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class InfraUiState(
    val isLoading: Boolean = true,
    val topics: List<Topic> = emptyList(),
    val paths: List<LearningPath> = emptyList(),
    val pathId: String? = null,
    val courses: List<Course> = emptyList(),
    /** Finished lessons, labs, scenarios, drills, tasks, missions and projects. */
    val completed: Set<String> = emptySet(),
    val filter: FeedFilter = FeedFilter.All,
    /** Every card with its saved progress. */
    val cards: List<LearningCard> = emptyList(),
    /** Goes up each time the feed is rebuilt. */
    val feedNumber: Int = 0,
    val feed: List<LearningCard> = emptyList(),
    /** The option chosen for each card in this feed, by card id. */
    val answers: Map<String, Int> = emptyMap(),
    val streakDays: Int = 0,
    val dueCount: Int = 0,
    val today: DailyActivity = DailyActivity(""),
    val activity: Map<String, DailyActivity> = emptyMap(),
    val storageFailed: Boolean = false
) {
    /** The chosen roadmap. Before the first choice it is the first one. */
    val path: LearningPath
        get() = paths.find { it.id == pathId } ?: paths.firstOrNull() ?: LearningPath()
}

/** Holds what the screens show. Android keeps it alive when the phone rotates. */
class InfraViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ProgressRepository.get(application)
    private var curriculum = Curriculum()

    private val _state = MutableStateFlow(InfraUiState())
    val state: StateFlow<InfraUiState> = _state.asStateFlow()

    init {
        refreshFeed()
    }

    fun selectFilter(filter: FeedFilter) {
        _state.update { it.copy(filter = filter) }
        refreshFeed()
    }

    /** Updates the streak and due cards, for example when the app is reopened the next day. */
    fun refreshSummary() {
        viewModelScope.launch {
            try {
                val progress = repository.load()
                _state.update { it.withSummary(progress) }
            } catch (e: IOException) {
                reportStorageFailure(e)
            }
        }
    }

    /** Builds a new feed order and clears the answers shown on screen. Saved progress stays. */
    fun refreshFeed() {
        viewModelScope.launch {
            try {
                curriculum = withContext(Dispatchers.IO) { CurriculumSource.get(getApplication()) }
                val progress = repository.load()
                val cards = curriculum.cards.map { it.withProgress(progress.cards[it.id]) }
                _state.update { current ->
                    val feed = FeedRecommendationEngine
                        .buildPersonalizedFeed(cards.filter { current.filter.matches(it) }, null)
                        .take(FEED_SIZE)
                        .map { AnswerShuffler.shuffle(it) }
                    current.copy(
                        isLoading = false,
                        feed = feed,
                        feedNumber = current.feedNumber + 1,
                        answers = emptyMap()
                    ).withSummary(progress)
                }
            } catch (e: IOException) {
                reportStorageFailure(e)
            }
        }
    }

    /** Only the first answer to each card in a feed counts. */
    fun submitAnswer(cardId: String, optionIndex: Int, dwellTimeMs: Long) {
        val card = _state.value.feed.find { it.id == cardId } ?: return
        if (cardId in _state.value.answers || optionIndex !in card.options.indices) return

        _state.update { it.copy(answers = it.answers + (cardId to optionIndex)) }
        save { progress ->
            ProgressRules.recordAnswer(
                progress = progress,
                card = card,
                wasCorrect = optionIndex == card.correctOptionIndex,
                dwellTimeMs = dwellTimeMs,
                nowMs = System.currentTimeMillis(),
                zone = ZoneId.systemDefault()
            )
        }
    }

    fun toggleBookmark(cardId: String) {
        if (curriculum.cards.none { it.id == cardId }) return
        save { progress ->
            val card = progress.cards[cardId] ?: CardProgress()
            progress.copy(
                cards = progress.cards + (cardId to card.copy(isBookmarked = !card.isBookmarked))
            )
        }
    }

    fun completeItem(itemId: String, xp: Int) {
        save { ProgressRules.completeItem(it, itemId, xp, LocalDate.now()) }
    }

    /** Finished items stay finished, because the roadmaps share them. */
    fun choosePath(pathId: String) {
        save { it.copy(pathId = pathId) }
    }

    private fun save(change: (UserProgress) -> UserProgress) {
        // UNDISPATCHED starts the save at once, so closing the screen can't cancel it first.
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                val progress = repository.update(change)
                _state.update { current ->
                    current.copy(
                        feed = current.feed.map { it.withProgress(progress.cards[it.id]) },
                        storageFailed = false
                    ).withSummary(progress)
                }
            } catch (e: IOException) {
                reportStorageFailure(e)
            }
        }
    }

    private fun InfraUiState.withSummary(progress: UserProgress): InfraUiState {
        val today = LocalDate.now()
        val nowMs = System.currentTimeMillis()
        val cards = curriculum.cards.map { it.withProgress(progress.cards[it.id]) }
        return copy(
            topics = curriculum.topics,
            paths = curriculum.paths,
            pathId = progress.pathId,
            courses = curriculum.courses,
            completed = progress.completed,
            cards = cards,
            activity = progress.activity,
            streakDays = ProgressRules.currentStreak(progress, today),
            dueCount = cards.count { FeedRecommendationEngine.isDue(it, nowMs) },
            today = progress.activity[today.toString()] ?: DailyActivity(today.toString())
        )
    }

    private fun reportStorageFailure(e: IOException) {
        Log.e("InfraViewModel", "Could not read or save progress", e)
        _state.update { it.copy(isLoading = false, storageFailed = true) }
    }

    private companion object {
        /** Short enough to finish in one sitting. */
        const val FEED_SIZE = 15
    }
}
