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
import com.infrascroll.app.model.COURSE_ID
import com.infrascroll.app.model.Course
import com.infrascroll.app.model.feedFilter
import com.infrascroll.app.ui.course.ConceptScreen
import com.infrascroll.app.ui.course.CourseScreen
import com.infrascroll.app.ui.course.CourseTopicScreen
import com.infrascroll.app.ui.course.TestScreen
import com.infrascroll.app.ui.feed.FeedScreen
import com.infrascroll.app.ui.interview.InterviewScreen
import com.infrascroll.app.ui.learn.DrillScreen
import com.infrascroll.app.ui.learn.LabScreen
import com.infrascroll.app.ui.learn.LearnScreen
import com.infrascroll.app.ui.learn.LessonScreen
import com.infrascroll.app.ui.learn.ScenarioScreen
import com.infrascroll.app.ui.learn.TopicScreen
import com.infrascroll.app.ui.learn.TopicSection
import com.infrascroll.app.ui.path.PathScreen
import com.infrascroll.app.ui.path.RoadmapsScreen
import com.infrascroll.app.ui.path.WeekScreen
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
 * "path" is the chosen roadmap, "path/week/3" one step of it and "path/choose" the list of roadmaps.
 * "az104" is the exam course, with "az104/topic/rbac", "az104/test/rbac" and "az104/concept/scopes" inside it.
 */
private const val PLAN = "path"
private const val CHOOSE = "path/choose"

private const val COURSE_TOPIC = "$COURSE_ID/topic"
private const val COURSE_TEST = "$COURSE_ID/test"
private const val COURSE_CONCEPT = "$COURSE_ID/concept"

private fun parentOf(path: String, course: Course): String {
    val id = path.substringAfterLast('/')
    return when (path.substringBeforeLast('/')) {
        COURSE_CONCEPT -> "$COURSE_TOPIC/${course.topicOf(id)?.id}"
        COURSE_TEST -> "$COURSE_TOPIC/$id"
        else -> if ('/' in path) path.substringBefore('/') else ""
    }
}

private fun depthOf(path: String) = when {
    path.isEmpty() -> 0
    '/' !in path -> 1
    path.startsWith(COURSE_CONCEPT) || path.startsWith(COURSE_TEST) -> 3
    else -> 2
}

@Composable
fun InfraApp(viewModel: InfraViewModel) {
    val state by viewModel.state.collectAsState()
    var tab by rememberSaveable { mutableStateOf(Tab.LEARN) }
    var path by rememberSaveable { mutableStateOf("") }
    var section by rememberSaveable { mutableStateOf(TopicSection.LESSONS) }
    // The week from which a lesson or lab was opened, so that back returns to it.
    var openedFrom by rememberSaveable { mutableStateOf("") }
    // Remembers scroll positions while another page is open.
    val pages = rememberSaveableStateHolder()

    fun goBack() {
        path = openedFrom.ifEmpty { parentOf(path, state.course) }
        openedFrom = ""
    }

    BackHandler(enabled = path.isNotEmpty() || tab != Tab.LEARN) {
        if (path.isNotEmpty()) goBack() else tab = Tab.LEARN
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
                if (parts[0] == PLAN) {
                    pages.SaveableStateProvider(shownPath) {
                        val week = state.path.weeks.find { it.number.toString() == parts.getOrNull(2) }
                        if (shownPath == CHOOSE) {
                            RoadmapsScreen(
                                state = state,
                                onBack = ::goBack,
                                onChoose = {
                                    viewModel.choosePath(it)
                                    openedFrom = ""
                                    path = PLAN
                                }
                            )
                        } else if (week == null) {
                            PathScreen(
                                state = state,
                                onBack = ::goBack,
                                onChoose = { path = CHOOSE },
                                onOpenWeek = { path = "$PLAN/week/$it" }
                            )
                        } else {
                            WeekScreen(
                                week = week,
                                state = state,
                                onBack = ::goBack,
                                onOpen = {
                                    openedFrom = shownPath
                                    path = it
                                },
                                onComplete = viewModel::completeItem
                            )
                        }
                    }
                    return@AnimatedContent
                }
                if (parts[0] == COURSE_ID) {
                    pages.SaveableStateProvider(shownPath) {
                        CoursePage(shownPath, state, ::goBack, { path = it }, viewModel::completeItem)
                    }
                    return@AnimatedContent
                }
                val topic = state.topics.find { it.id == parts[0] }
                if (topic == null) {
                    pages.SaveableStateProvider("tab/$tab") {
                        when (tab) {
                            Tab.LEARN -> LearnScreen(
                                state = state,
                                onOpenPath = { path = PLAN },
                                onChoosePath = {
                                    openedFrom = ""
                                    path = CHOOSE
                                },
                                onOpenWeek = { path = "$PLAN/week/$it" },
                                onOpenCourse = { path = COURSE_ID },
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

                val itemId = parts.getOrNull(2)
                fun isDone(id: String) = topic.progressId(id) in state.completed
                pages.SaveableStateProvider(shownPath) {
                    when (parts.getOrNull(1)) {
                        "lesson" -> topic.lessons.find { it.id == itemId }?.let { lesson ->
                            val week = state.path.weeks.find { openedFrom == "$PLAN/week/${it.number}" }
                            val lessons = week?.items?.mapNotNull { LearningRules.lesson(state.topics, it) }
                                ?: topic.lessons.map { topic to it }
                            val next = lessons.getOrNull(lessons.indexOf(topic to lesson) + 1)
                            LessonScreen(
                                topic = topic,
                                lesson = lesson,
                                isDone = isDone(lesson.id),
                                nextTitle = next?.second?.title,
                                backTitle = if (week == null) topic.title else week.label,
                                onBack = ::goBack,
                                onComplete = {
                                    viewModel.completeItem(
                                        topic.progressId(lesson.id),
                                        LearningRules.LESSON_XP
                                    )
                                },
                                onNext = {
                                    if (next == null) goBack()
                                    else path = "${next.first.id}/lesson/${next.second.id}"
                                }
                            )
                        }
                        "lab" -> topic.labs.find { it.id == itemId }?.let { lab ->
                            LabScreen(
                                topic = topic,
                                lab = lab,
                                isDone = isDone(lab.id),
                                onBack = ::goBack,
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
                                onBack = ::goBack,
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
                            onBack = ::goBack,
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
                            onBack = ::goBack,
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

/** The pages of the exam course. */
@Composable
private fun CoursePage(
    path: String,
    state: InfraUiState,
    onBack: () -> Unit,
    onOpen: (path: String) -> Unit,
    onComplete: (progressId: String, xp: Int) -> Unit
) {
    val course = state.course
    val id = path.substringAfterLast('/')
    val concept = course.concepts.find { it.id == id && path == "$COURSE_CONCEPT/$id" }
    val topic = if (concept != null) course.topicOf(id) else course.topics.find { it.id == id }
    when {
        topic == null -> CourseScreen(course, state.completed, onBack) { onOpen("$COURSE_TOPIC/$it") }
        concept != null -> {
            val next = topic.concepts.getOrNull(topic.concepts.indexOf(concept) + 1)
            ConceptScreen(
                concept = concept,
                topicTitle = topic.title,
                isDone = concept.progressId in state.completed,
                nextTitle = next?.title,
                onBack = onBack,
                onComplete = { onComplete(concept.progressId, LearningRules.CONCEPT_XP) },
                onNext = { if (next == null) onBack() else onOpen("$COURSE_CONCEPT/${next.id}") }
            )
        }
        path.startsWith(COURSE_TEST) -> TestScreen(topic, onBack) {
            onComplete(topic.testId, LearningRules.TEST_XP)
        }
        else -> CourseTopicScreen(
            topic = topic,
            moduleNumber = course.modules.first { topic in it.topics }.number,
            completed = state.completed,
            onBack = onBack,
            onOpenConcept = { onOpen("$COURSE_CONCEPT/$it") },
            onOpenTest = { onOpen("$COURSE_TEST/$id") }
        )
    }
}
