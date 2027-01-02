package com.infrascroll.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.ReportDrawnWhen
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.infrascroll.app.R
import com.infrascroll.app.algorithm.LearningRules
import com.infrascroll.app.data.CurriculumSource
import com.infrascroll.app.model.ConceptStatus
import com.infrascroll.app.model.Course
import com.infrascroll.app.model.CourseTopic
import com.infrascroll.app.model.TopicLessons
import com.infrascroll.app.model.feedFilter
import com.infrascroll.app.ui.course.ConceptScreen
import com.infrascroll.app.ui.course.CourseScreen
import com.infrascroll.app.ui.course.CourseTopicScreen
import com.infrascroll.app.ui.course.DocumentScreen
import com.infrascroll.app.ui.course.LocalCourseStyle
import com.infrascroll.app.ui.course.OutlineScreen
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
import com.infrascroll.app.ui.theme.topicStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
 * "az104" is a course, with "az104/topic/rbac", "az104/test/rbac" and "az104/concept/scopes" inside it.
 */
private const val PLAN = "path"
private const val CHOOSE = "path/choose"
private const val DOCUMENTS = "documents"

internal fun parentOf(path: String, courses: List<Course>): String {
    val parts = path.split('/')
    val course = courses.find { it.id == parts[0] }
    return when {
        parts.size == 1 -> ""
        course != null && parts[1] == "concept" -> "${course.id}/topic/${course.topicOf(parts[2])?.id}"
        course != null && parts[1] == "test" -> "${course.id}/topic/${parts[2]}"
        else -> parts[0]
    }
}

private fun depthOf(path: String) = when {
    path.isEmpty() -> 0
    '/' !in path -> 1
    path.split('/')[1] in setOf("concept", "test") -> 3
    else -> 2
}

@Composable
fun InfraApp(viewModel: InfraViewModel) {
    val state by viewModel.state.collectAsState()
    var tab by rememberSaveable { mutableStateOf(Tab.LEARN) }
    var path by rememberSaveable { mutableStateOf("") }
    var section by rememberSaveable { mutableStateOf(TopicSection.LESSONS) }
    // The week or concept from which a lesson or lab was opened, so that back returns to it.
    var openedFrom by rememberSaveable { mutableStateOf("") }
    // The same for a topic that was opened from a learning path.
    var topicOpenedFrom by rememberSaveable { mutableStateOf("") }
    // Remembers scroll positions while another page is open.
    val pages = rememberSaveableStateHolder()

    fun goBack() {
        if (topicOpenedFrom.isNotEmpty() && '/' !in path) {
            path = topicOpenedFrom
            topicOpenedFrom = ""
            return
        }
        path = openedFrom.ifEmpty { parentOf(path, state.courses) }
        openedFrom = ""
    }

    BackHandler(enabled = path.isNotEmpty() || tab != Tab.LEARN) {
        if (path.isNotEmpty()) goBack() else tab = Tab.LEARN
    }

    fun openTopic(topicId: String, at: TopicSection) {
        section = at
        path = topicId
    }

    // Android logs the time until the first page is ready.
    ReportDrawnWhen { !state.isLoading }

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
                if (shownPath == DOCUMENTS) {
                    pages.SaveableStateProvider(shownPath) {
                        DocumentScreen(
                            courses = state.courses,
                            documents = state.documents,
                            import = state.import,
                            onBack = ::goBack,
                            onPick = viewModel::openDocument,
                            onChooseCourse = viewModel::chooseImportCourse,
                            onConfirm = viewModel::confirmImport,
                            onCancel = viewModel::cancelImport,
                            onRemove = viewModel::removeDocument
                        )
                    }
                    return@AnimatedContent
                }
                val course = state.courses.find { it.id == parts[0] }
                if (course != null) {
                    pages.SaveableStateProvider(shownPath) {
                        CompositionLocalProvider(LocalCourseStyle provides topicStyle(course.styleTopic)) {
                            CoursePage(
                                course = course,
                                parts = parts,
                                state = state,
                                onBack = ::goBack,
                                onOpen = { path = it },
                                onOpenLesson = { id ->
                                    openedFrom = shownPath
                                    path = id.replace("/", "/lesson/")
                                },
                                onOpenSkill = {
                                    topicOpenedFrom = shownPath
                                    openTopic(it, TopicSection.LABS)
                                },
                                onComplete = viewModel::completeItem
                            )
                        }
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
                                onOpenCourse = { path = it },
                                onOpenDocuments = {
                                    viewModel.cancelImport()
                                    path = DOCUMENTS
                                },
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
                            val concept = state.courses.flatMap { it.concepts }
                                .find { openedFrom == "${it.courseId}/concept/${it.id}" }
                            val lessons = when {
                                week != null -> week.items.mapNotNull { LearningRules.lesson(state.topics, it) }
                                concept != null -> emptyList()
                                else -> topic.lessons.map { topic to it }
                            }
                            val next = lessons.getOrNull(lessons.indexOf(topic to lesson) + 1)
                            LessonScreen(
                                topic = topic,
                                lesson = lesson,
                                isDone = isDone(lesson.id),
                                nextTitle = next?.second?.title,
                                backTitle = week?.label ?: concept?.title ?: topic.title,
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
                                topicOpenedFrom = ""
                                path = ""
                            }
                        )
                    }
                }
            }
        }
    }
}

/** The pages of a course. [parts] is the open path, for example "az104", "concept" and "scopes". */
@Composable
private fun CoursePage(
    course: Course,
    parts: List<String>,
    state: InfraUiState,
    onBack: () -> Unit,
    onOpen: (path: String) -> Unit,
    onOpenLesson: (progressId: String) -> Unit,
    onOpenSkill: (topicId: String) -> Unit,
    onComplete: (progressId: String, xp: Int) -> Unit
) {
    val kind = parts.getOrNull(1)
    val id = parts.getOrNull(2).orEmpty()
    val topic = if (kind == "concept") course.topicOf(id) else course.topics.find { it.id == id }
    if (topic == null) {
        CourseScreen(course, state.completed, onBack, { onOpen("${course.id}/topic/$it") }, onOpenSkill)
        return
    }
    val position = topic.concepts.indexOfFirst { it.id == id }
    val concept = topic.concepts.getOrNull(position)
    val next = topic.concepts.getOrNull(position + 1)
    val onNext = { if (next == null) onBack() else onOpen("${course.id}/concept/${next.id}") }
    if (concept != null && concept.status != ConceptStatus.READY) {
        OutlineScreen(
            concept = concept,
            topics = state.topics,
            topicTitle = topic.title,
            completed = state.completed,
            nextTitle = next?.title,
            onBack = onBack,
            onOpenLesson = onOpenLesson,
            onComplete = { onComplete(concept.progressId, LearningRules.CONCEPT_XP) },
            onNext = onNext
        )
        return
    }
    val lessons = if (topic.hasLessons) lessonsOf(topic) else null
    if (lessons == null && topic.hasLessons) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    when {
        concept != null && lessons != null -> ConceptScreen(
            concept = concept,
            lesson = lessons.lesson(id),
            topicTitle = topic.title,
            isDone = concept.progressId in state.completed,
            nextTitle = next?.title,
            onBack = onBack,
            onComplete = { onComplete(concept.progressId, LearningRules.CONCEPT_XP) },
            onNext = onNext
        )
        kind == "test" && lessons != null -> TestScreen(topic, lessons, onBack) {
            onComplete(topic.testId, LearningRules.TEST_XP)
        }
        else -> CourseTopicScreen(
            topic = topic,
            case = lessons?.case,
            moduleTitle = course.moduleOf(topic).title,
            completed = state.completed,
            onBack = onBack,
            onOpenConcept = { onOpen("${course.id}/concept/$it") },
            onOpenTest = { onOpen("${course.id}/test/$id") }
        )
    }
}

/** Reads the lessons of a topic in the background. Null until they are ready. */
@Composable
private fun lessonsOf(topic: CourseTopic): TopicLessons? {
    val context = LocalContext.current
    val lessons by produceState(CurriculumSource.openedLessons(topic), topic) {
        value = withContext(Dispatchers.IO) { CurriculumSource.lessons(context, topic) }
    }
    return lessons
}
