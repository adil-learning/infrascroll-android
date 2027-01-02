package com.infrascroll.app.ui.course

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.infrascroll.app.algorithm.LearningRules
import com.infrascroll.app.model.Concept
import com.infrascroll.app.model.ConceptStatus
import com.infrascroll.app.model.Course
import com.infrascroll.app.model.CourseModule
import com.infrascroll.app.model.CourseTopic
import com.infrascroll.app.model.Topic
import com.infrascroll.app.model.TopicCase
import com.infrascroll.app.ui.common.GradientBar
import com.infrascroll.app.ui.common.GradientButton
import com.infrascroll.app.ui.common.Panel
import com.infrascroll.app.ui.common.Pill
import com.infrascroll.app.ui.common.StepMark
import com.infrascroll.app.ui.learn.PageBar
import com.infrascroll.app.ui.theme.Correct
import com.infrascroll.app.ui.theme.TopicStyle
import com.infrascroll.app.ui.theme.topicStyle

/** The colours of the open learning path. Each path sets its own. */
internal val LocalCourseStyle = compositionLocalOf { topicStyle("azure") }

internal val courseStyle: TopicStyle
    @Composable get() = LocalCourseStyle.current

/** The whole syllabus. A tap on a module opens its topics. */
@Composable
fun CourseScreen(
    course: Course,
    completed: Set<String>,
    onBack: () -> Unit,
    onOpenTopic: (topicId: String) -> Unit,
    onOpenSkill: (topicId: String) -> Unit
) {
    // At first only the module where the learner goes on is open.
    var open by rememberSaveable {
        val current = course.modules.find { LearningRules.completion(it.concepts, completed) < 1f }
        mutableStateOf(listOfNotNull(current?.number))
    }
    Column(Modifier.fillMaxSize()) {
        PageBar("Learn", onBack)
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PageTitle(course.title)
                    Muted(course.about)
                    Muted(LearningRules.summary(course.concepts, completed))
                }
            }
            course.modules.forEach { module ->
                val isOpen = module.number in open
                item(key = module.number) {
                    ModuleHeader(course.unit, module, completed, isOpen) {
                        open = if (isOpen) open - module.number else open + module.number
                    }
                }
                if (isOpen) {
                    itemsIndexed(module.topics, key = { _, topic -> topic.id }) { index, topic ->
                        TopicRow(index + 1, topic, completed, onOpenTopic)
                    }
                    // A module from a Word file has no checklist.
                    if (module.checklist.isNotEmpty()) item(key = "check-${module.number}") {
                        Panel {
                            PanelTitle("You are ready to go on when")
                            module.checklist.forEach { Marked("☐", it) }
                            module.topicId?.let { id ->
                                TextButton(onClick = { onOpenSkill(id) }) {
                                    Text("Labs, drills and interview questions")
                                }
                            }
                        }
                    }
                }
            }
            course.project?.let { project ->
                item(key = "project") {
                    Panel {
                        PanelTitle(project.title)
                        Text(project.goal)
                        project.steps.forEachIndexed { index, step -> Marked("${index + 1}.", step) }
                    }
                }
            }
            item(key = "rules") {
                Panel {
                    PanelTitle("Rules to follow")
                    course.rules.forEach { Marked("•", it) }
                }
            }
        }
    }
}

@Composable
private fun ModuleHeader(
    unit: String,
    module: CourseModule,
    completed: Set<String>,
    isOpen: Boolean,
    onClick: () -> Unit
) {
    Panel(
        Modifier.padding(top = 8.dp).semantics { stateDescription = if (isOpen) "Open" else "Closed" },
        onClick = onClick
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (unit.isNotEmpty()) Pill("${unit.uppercase()} ${module.number}", courseStyle.accent)
            if (module.weight.isNotEmpty()) Pill("${module.weight} of the exam", courseStyle.accent)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                module.title,
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(if (isOpen) "▴" else "▾", Modifier.clearAndSetSemantics { }, color = courseStyle.accent)
        }
        if (isOpen && module.goal.isNotEmpty()) Muted(module.goal)
        Muted(LearningRules.summary(module.concepts, completed))
        GradientBar(LearningRules.completion(module.concepts, completed), courseStyle.brush)
    }
}

@Composable
private fun TopicRow(
    number: Int,
    topic: CourseTopic,
    completed: Set<String>,
    onOpenTopic: (String) -> Unit
) {
    val done = LearningRules.completion(topic.concepts, completed)
    Panel(onClick = { onOpenTopic(topic.id) }) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            StepMark("$number", done == 1f, courseStyle.accent)
            Column(Modifier.weight(1f)) {
                PanelTitle(topic.title)
                Muted(LearningRules.summary(topic.concepts, completed))
            }
        }
        GradientBar(done, courseStyle.brush, thickness = 5.dp)
    }
}

/** One topic: its concepts, the test and a larger exercise. */
@Composable
fun CourseTopicScreen(
    topic: CourseTopic,
    case: TopicCase?,
    moduleTitle: String,
    completed: Set<String>,
    onBack: () -> Unit,
    onOpenConcept: (conceptId: String) -> Unit,
    onOpenTest: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        PageBar(moduleTitle, onBack)
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PageTitle(topic.title)
                    GradientBar(LearningRules.completion(topic.concepts, completed), courseStyle.brush)
                    if (topic.angle.isNotEmpty()) Labelled("At work you will", topic.angle)
                }
            }
            itemsIndexed(topic.concepts, key = { _, concept -> concept.id }) { index, concept ->
                Panel(onClick = { onOpenConcept(concept.id) }) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StepMark("${index + 1}", LearningRules.isDone(concept, completed), courseStyle.accent)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            PanelTitle(concept.title)
                            if (concept.title != concept.syllabus) Muted(concept.syllabus)
                            StatusPill(concept.status)
                        }
                    }
                }
            }
            if (topic.hasLessons) {
                item {
                    Panel(onClick = onOpenTest) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StepMark("?", topic.testId in completed, courseStyle.accent)
                            Column(Modifier.weight(1f)) {
                                PanelTitle("Test yourself")
                                Muted("One question from each complete lesson. New ones each time.")
                            }
                        }
                    }
                }
            }
            if (case != null) {
                item {
                    Panel {
                        Pill("EXERCISE FROM WORK", courseStyle.accent)
                        PanelTitle(case.title)
                        Text(case.situation)
                        case.tasks.forEachIndexed { index, task -> Marked("${index + 1}.", task) }
                        Revealed("Show a good solution") {
                            case.solution.forEach { Marked("✓", it) }
                        }
                    }
                }
            }
        }
    }
}

/** Every text is inside the app, so this also says what can be read offline. */
@Composable
internal fun StatusPill(status: ConceptStatus) {
    when (status) {
        ConceptStatus.READY -> Pill("Full lesson", Correct)
        ConceptStatus.COVERED -> Pill("In your topics", courseStyle.accent)
        ConceptStatus.IMPORTED -> Pill("From Word", Correct)
        ConceptStatus.DRAFT -> Pill("Draft", MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A concept without a lesson of the app. It shows the text from a Word file and leads to other lessons. */
@Composable
fun OutlineScreen(
    concept: Concept,
    topics: List<Topic>,
    topicTitle: String,
    completed: Set<String>,
    nextTitle: String?,
    onBack: () -> Unit,
    onOpenLesson: (progressId: String) -> Unit,
    onComplete: () -> Unit,
    onNext: () -> Unit
) {
    // Only a concept with its own text has its own tick.
    val canComplete = concept.status == ConceptStatus.IMPORTED && !LearningRules.isDone(concept, completed)
    Column(Modifier.fillMaxSize()) {
        PageBar(topicTitle, onBack)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            StatusPill(concept.status)
            PageTitle(concept.title)
            if (concept.status == ConceptStatus.IMPORTED) ImportedLesson(concept)
            when {
                concept.status == ConceptStatus.COVERED ->
                    "These lessons explain it. Read all of them to finish this concept."
                concept.status == ConceptStatus.IMPORTED ->
                    "These lessons are close to it.".takeIf { concept.related.isNotEmpty() }
                concept.related.isEmpty() -> "This lesson is not written yet."
                else -> "This lesson is not written yet. Until then, these lessons are close to it."
            }?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
            (concept.covers + concept.related).forEachIndexed { index, id ->
                LearningRules.lesson(topics, id)?.let { (topic, lesson) ->
                    Panel(onClick = { onOpenLesson(id) }) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StepMark("${index + 1}", id in completed, courseStyle.accent)
                            Column(Modifier.weight(1f)) {
                                PanelTitle(lesson.title)
                                Muted("${topic.title}  ·  ${lesson.minutes} min")
                            }
                        }
                    }
                }
            }
            if (concept.status != ConceptStatus.IMPORTED) ImportedLesson(concept)
            GradientButton(
                text = when {
                    canComplete -> "I understand this  +${LearningRules.CONCEPT_XP} XP"
                    nextTitle == null -> "Back to the topic"
                    else -> "Next: $nextTitle"
                },
                brush = courseStyle.brush,
                onClick = if (canComplete) onComplete else onNext,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }
    }
}

/** Hides an answer until the learner has thought about it. */
@Composable
internal fun Revealed(label: String, content: @Composable () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    if (open) content() else TextButton(onClick = { open = true }) { Text(label) }
}

@Composable
internal fun PageTitle(text: String) {
    Text(text, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
}

@Composable
internal fun PanelTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
}

@Composable
internal fun Muted(text: String) {
    Text(
        text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium
    )
}

@Composable
internal fun Marked(mark: String, text: String, color: Color = courseStyle.accent) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(mark, color = color, fontWeight = FontWeight.Bold)
        Text(text)
    }
}

@Composable
internal fun Labelled(label: String, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = courseStyle.accent, style = MaterialTheme.typography.labelLarge)
        Text(text)
    }
}
