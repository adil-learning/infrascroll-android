package com.infrascroll.app.ui.course

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.infrascroll.app.algorithm.LearningRules
import com.infrascroll.app.model.Course
import com.infrascroll.app.model.CourseModule
import com.infrascroll.app.model.CourseTopic
import com.infrascroll.app.ui.common.GradientBar
import com.infrascroll.app.ui.common.Panel
import com.infrascroll.app.ui.common.Pill
import com.infrascroll.app.ui.common.StepMark
import com.infrascroll.app.ui.learn.PageBar
import com.infrascroll.app.ui.theme.topicStyle

internal val courseStyle = topicStyle("azure")

private val labRules = listOf(
    "Use one resource group for each lab, for example rg-lab-..., and delete it at the end.",
    "Look at the price before you create something, and choose the smallest size.",
    "Create a budget before your first lab (Module 1, Cost management).",
    "Never open RDP or SSH to the whole internet.",
    "Use test data and test users only. No passwords or keys in notes."
)

/** The whole syllabus: five modules with their topics. */
@Composable
fun CourseScreen(
    course: Course,
    completed: Set<String>,
    onBack: () -> Unit,
    onOpenTopic: (topicId: String) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        PageBar("Learn", onBack)
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PageTitle(course.title)
                    Muted("Everything here works without internet. Exam outline: ${course.skills}. Facts checked: ${course.checked}.")
                }
            }
            course.modules.forEach { module ->
                item(key = module.number) { ModuleHeader(module, completed) }
                if (module.concepts.isEmpty()) {
                    item(key = "plan-${module.number}") { PlannedModule(module) }
                } else {
                    itemsIndexed(module.topics, key = { _, topic -> topic.title }) { index, topic ->
                        TopicRow(index + 1, topic, completed, onOpenTopic)
                    }
                    item(key = "check-${module.number}") {
                        Panel {
                            PanelTitle("You are ready for the next module when")
                            module.checklist.forEach { Marked("☐", it) }
                        }
                    }
                }
            }
            item(key = "rules") {
                Panel {
                    PanelTitle("Rules for every lab")
                    labRules.forEach { Marked("•", it) }
                }
            }
        }
    }
}

@Composable
private fun ModuleHeader(module: CourseModule, completed: Set<String>) {
    Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("MODULE ${module.number}", courseStyle.accent)
            Pill("${module.weight} of the exam", courseStyle.accent)
        }
        Text(module.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Muted(module.goal)
        if (module.concepts.isNotEmpty()) {
            GradientBar(LearningRules.completion(module.concepts, completed), courseStyle.brush)
        }
    }
}

@Composable
private fun TopicRow(
    number: Int,
    topic: CourseTopic,
    completed: Set<String>,
    onOpenTopic: (String) -> Unit
) {
    val id = topic.id ?: return
    val done = topic.concepts.count { it.progressId in completed }
    Panel(onClick = { onOpenTopic(id) }) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            StepMark("$number", done == topic.concepts.size, courseStyle.accent)
            Column(Modifier.weight(1f)) {
                PanelTitle(topic.title)
                Muted("$done of ${topic.concepts.size} concepts  ·  ${topic.concepts.sumOf { it.minutes }} min")
            }
        }
        GradientBar(done / topic.concepts.size.toFloat(), courseStyle.brush, thickness = 5.dp)
    }
}

/** Shows what a later module will contain. */
@Composable
private fun PlannedModule(module: CourseModule) {
    var open by rememberSaveable { mutableStateOf(false) }
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Pill("LESSONS COME LATER", MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = { open = !open }) { Text(if (open) "Hide the plan" else "Show the plan") }
        }
        module.topics.forEach { topic ->
            Text(topic.title, fontWeight = FontWeight.SemiBold)
            if (open) topic.points.forEach { Marked("•", it) }
        }
    }
}

/** One topic: its concepts, the exam test and a larger exercise. */
@Composable
fun CourseTopicScreen(
    topic: CourseTopic,
    moduleNumber: Int,
    completed: Set<String>,
    onBack: () -> Unit,
    onOpenConcept: (conceptId: String) -> Unit,
    onOpenTest: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        PageBar("AZ-104  ·  Module $moduleNumber", onBack)
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PageTitle(topic.title)
                    GradientBar(LearningRules.completion(topic.concepts, completed), courseStyle.brush)
                    Labelled("At work you will", topic.angle)
                }
            }
            itemsIndexed(topic.concepts, key = { _, concept -> concept.id }) { index, concept ->
                Panel(onClick = { onOpenConcept(concept.id) }) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StepMark("${index + 1}", concept.progressId in completed, courseStyle.accent)
                        Column(Modifier.weight(1f)) {
                            PanelTitle(concept.title)
                            Muted(concept.syllabus)
                        }
                    }
                }
            }
            item {
                Panel(onClick = onOpenTest) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StepMark("?", topic.testId in completed, courseStyle.accent)
                        Column(Modifier.weight(1f)) {
                            PanelTitle("Test yourself")
                            Muted("${topic.concepts.size} mixed questions, one from each concept. New ones each time.")
                        }
                    }
                }
            }
            topic.case?.let { case ->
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
