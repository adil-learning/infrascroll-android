package com.infrascroll.app.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.infrascroll.app.R
import com.infrascroll.app.algorithm.LearningRules
import com.infrascroll.app.model.feedFilter
import com.infrascroll.app.ui.feed.FeedScreen
import com.infrascroll.app.ui.interview.InterviewScreen
import com.infrascroll.app.ui.learn.DrillScreen
import com.infrascroll.app.ui.learn.LabScreen
import com.infrascroll.app.ui.learn.LearnScreen
import com.infrascroll.app.ui.learn.LessonScreen
import com.infrascroll.app.ui.learn.ScenarioScreen
import com.infrascroll.app.ui.learn.TopicScreen
import com.infrascroll.app.ui.learn.TopicSection
import com.infrascroll.app.ui.progress.ProgressScreen

private enum class Tab(val label: String, @param:DrawableRes val icon: Int) {
    LEARN("Learn", R.drawable.ic_learn),
    FEED("Feed", R.drawable.ic_feed),
    PROGRESS("Progress", R.drawable.ic_progress),
    INTERVIEW("Interview", R.drawable.ic_interview)
}

/**
 * The open page is a path: "" for the tabs, "azure" for a topic, and "azure/lesson/identity",
 * "azure/lab/nsg-lab", "azure/scenario/expired" or "azure/drills" for the pages inside it. Back removes the last part.
 */
private fun parentOf(path: String) = if ('/' in path) path.substringBefore('/') else ""

private fun depthOf(path: String) = if (path.isEmpty()) 0 else if ('/' in path) 2 else 1

@Composable
fun InfraApp(viewModel: InfraViewModel) {
    val state by viewModel.state.collectAsState()
    var tab by rememberSaveable { mutableStateOf(Tab.LEARN) }
    var path by rememberSaveable { mutableStateOf("") }
    var section by rememberSaveable { mutableStateOf(TopicSection.LESSONS) }
    // Remembers scroll positions while another page is open.
    val pages = rememberSaveableStateHolder()

    BackHandler(enabled = path.isNotEmpty() || tab != Tab.LEARN) {
        if (path.isNotEmpty()) path = parentOf(path) else tab = Tab.LEARN
    }

    fun openTopic(topicId: String, at: TopicSection) {
        section = at
        path = topicId
    }

    Scaffold(
        bottomBar = {
            if (path.isEmpty()) {
                NavigationBar {
                    Tab.entries.forEach { item ->
                        NavigationBarItem(
                            selected = tab == item,
                            onClick = { tab = item },
                            icon = { Icon(painterResource(item.icon), contentDescription = null) },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            if (state.storageFailed) {
                Text(
                    "Your progress could not be saved or loaded.",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                )
            }
            if (state.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                return@Column
            }
            AnimatedContent(
                targetState = path,
                transitionSpec = {
                    val direction = if (depthOf(targetState) >= depthOf(initialState)) 1 else -1
                    (slideInHorizontally { direction * it / 4 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -direction * it / 4 } + fadeOut())
                },
                label = "page"
            ) { shownPath ->
                val parts = shownPath.split('/')
                val topic = state.topics.find { it.id == parts[0] }
                if (topic == null) {
                    pages.SaveableStateProvider("tab/$tab") {
                        when (tab) {
                            Tab.LEARN -> LearnScreen(
                                state = state,
                                onOpenTopic = { openTopic(it, TopicSection.LESSONS) },
                                onOpenLesson = { topicId, lessonId ->
                                    section = TopicSection.LESSONS
                                    path = "$topicId/lesson/$lessonId"
                                }
                            )
                            Tab.FEED -> FeedScreen(
                                state = state,
                                onSelectFilter = viewModel::selectFilter,
                                onAnswer = viewModel::submitAnswer,
                                onToggleBookmark = viewModel::toggleBookmark,
                                onRefresh = viewModel::refreshFeed
                            )
                            Tab.PROGRESS -> ProgressScreen(state)
                            Tab.INTERVIEW -> InterviewScreen(
                                state = state,
                                onOpenTopic = { openTopic(it, TopicSection.INTERVIEW) }
                            )
                        }
                    }
                    return@AnimatedContent
                }

                val goBack = { path = parentOf(shownPath) }
                val itemId = parts.getOrNull(2)
                fun isDone(id: String) = topic.progressId(id) in state.completed
                pages.SaveableStateProvider(shownPath) {
                    when (parts.getOrNull(1)) {
                        "lesson" -> topic.lessons.find { it.id == itemId }?.let { lesson ->
                            val next = topic.lessons.getOrNull(topic.lessons.indexOf(lesson) + 1)
                            LessonScreen(
                                topic = topic,
                                lesson = lesson,
                                isDone = isDone(lesson.id),
                                nextTitle = next?.title,
                                onBack = goBack,
                                onComplete = {
                                    viewModel.completeItem(
                                        topic.progressId(lesson.id),
                                        LearningRules.LESSON_XP
                                    )
                                },
                                onNext = { path = if (next == null) topic.id else "${topic.id}/lesson/${next.id}" }
                            )
                        }
                        "lab" -> topic.labs.find { it.id == itemId }?.let { lab ->
                            LabScreen(
                                topic = topic,
                                lab = lab,
                                isDone = isDone(lab.id),
                                onBack = goBack,
                                onComplete = {
                                    viewModel.completeItem(topic.progressId(lab.id), LearningRules.LAB_XP)
                                }
                            )
                        }
                        "scenario" -> topic.scenarios.find { it.id == itemId }?.let { scenario ->
                            ScenarioScreen(
                                topic = topic,
                                scenario = scenario,
                                isDone = isDone(scenario.id),
                                onBack = goBack,
                                onComplete = {
                                    viewModel.completeItem(
                                        topic.progressId(scenario.id),
                                        LearningRules.SCENARIO_XP
                                    )
                                }
                            )
                        }
                        "drills" -> DrillScreen(
                            topic = topic,
                            onBack = goBack,
                            onSolved = {
                                viewModel.completeItem(topic.progressId(it), LearningRules.DRILL_XP)
                            }
                        )
                        else -> TopicScreen(
                            topic = topic,
                            completed = state.completed,
                            cards = state.cards.filter { it.subject in topic.subjects },
                            section = section,
                            onSection = { section = it },
                            onBack = goBack,
                            onOpenLesson = { path = "${topic.id}/lesson/$it" },
                            onOpenLab = { path = "${topic.id}/lab/$it" },
                            onOpenScenario = { path = "${topic.id}/scenario/$it" },
                            onOpenDrills = { path = "${topic.id}/drills" },
                            onPractise = {
                                viewModel.selectFilter(topic.feedFilter)
                                tab = Tab.FEED
                                path = ""
                            }
                        )
                    }
                }
            }
        }
    }
}
