package com.infrascroll.app.ui.learn

import android.content.ActivityNotFoundException
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.infrascroll.app.algorithm.InsightRules
import com.infrascroll.app.algorithm.LearningRules
import com.infrascroll.app.model.InterviewQuestion
import com.infrascroll.app.model.LearningCard
import com.infrascroll.app.model.Level
import com.infrascroll.app.model.Resource
import com.infrascroll.app.model.Topic
import com.infrascroll.app.ui.common.BackButton
import com.infrascroll.app.ui.common.GradientBar
import com.infrascroll.app.ui.common.GradientButton
import com.infrascroll.app.ui.common.Panel
import com.infrascroll.app.ui.common.Pill
import com.infrascroll.app.ui.common.StepMark
import com.infrascroll.app.ui.theme.TopicStyle
import com.infrascroll.app.ui.theme.topicStyle
import kotlin.math.roundToInt

enum class TopicSection(val label: String) {
    LESSONS("Lessons"),
    SCENARIOS("Real scenarios"),
    LABS("Hands-on"),
    PRACTICE("Practice"),
    INTERVIEW("Interview"),
    RESOURCES("Free resources")
}

@Composable
fun TopicScreen(
    topic: Topic,
    completed: Set<String>,
    cards: List<LearningCard>,
    section: TopicSection,
    onSection: (TopicSection) -> Unit,
    onBack: () -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenLab: (String) -> Unit,
    onOpenScenario: (String) -> Unit,
    onOpenDrills: () -> Unit,
    onPractise: () -> Unit
) {
    val style = topicStyle(topic.id)
    fun isDone(id: String) = topic.progressId(id) in completed
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Header(topic, style, LearningRules.completion(topic, completed), onBack) }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(TopicSection.entries) { item ->
                    FilterChip(
                        selected = item == section,
                        onClick = { onSection(item) },
                        label = { Text(item.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = style.start,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }
        when (section) {
            TopicSection.LESSONS -> byLevel(topic.lessons, { it.level }, style) { lesson ->
                ItemRow(
                    mark = "${topic.lessons.indexOf(lesson) + 1}",
                    title = lesson.title,
                    detail = "${lesson.module}\n${lesson.minutes} min",
                    done = isDone(lesson.id),
                    style = style,
                    onClick = { onOpenLesson(lesson.id) }
                )
            }
            TopicSection.SCENARIOS -> {
                item {
                    Inset { Secondary("You are on call. Decide what to check before you open each finding.") }
                }
                byLevel(topic.scenarios, { it.level }, style) { scenario ->
                    ItemRow(
                        mark = "!",
                        title = scenario.title,
                        detail = scenario.situation,
                        done = isDone(scenario.id),
                        style = style,
                        onClick = { onOpenScenario(scenario.id) }
                    )
                }
            }
            TopicSection.LABS -> {
                item {
                    Inset {
                        Panel(onClick = onOpenDrills) {
                            val solved = topic.drills.count { isDone(it.id) }
                            Pill("COMMAND TRAINER", style.accent)
                            Text(
                                "Type commands from memory",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Secondary("$solved of ${topic.drills.size} solved. Works without a laptop.")
                            GradientBar(solved / topic.drills.size.toFloat(), style.brush)
                        }
                    }
                }
                byLevel(topic.labs, { it.level }, style) { lab ->
                    ItemRow(
                        mark = "⌘",
                        title = lab.title,
                        detail = "${lab.goal}\n${lab.minutes} min  ·  ${lab.steps.size} steps",
                        done = isDone(lab.id),
                        style = style,
                        onClick = { onOpenLab(lab.id) }
                    )
                }
            }
            TopicSection.PRACTICE -> item { Inset { PracticePanel(cards, style, onPractise) } }
            TopicSection.INTERVIEW -> {
                item { Inset { Secondary("Answer out loud first, then tap to compare.") } }
                items(topic.interview, key = { it.id }) { Inset { QuestionCard(it, style) } }
            }
            TopicSection.RESOURCES ->
                items(topic.resources, key = { it.url }) { Inset { ResourceCard(it, style) } }
        }
    }
}

@Composable
private fun Inset(content: @Composable () -> Unit) {
    Box(Modifier.padding(horizontal = 20.dp)) { content() }
}

@Composable
private fun Secondary(text: String) {
    Text(
        text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall
    )
}

private fun <T> LazyListScope.byLevel(
    all: List<T>,
    levelOf: (T) -> Level,
    style: TopicStyle,
    row: @Composable (T) -> Unit
) {
    Level.entries.forEach { level ->
        val matching = all.filter { levelOf(it) == level }
        if (matching.isNotEmpty()) {
            item {
                Text(
                    level.label.uppercase(),
                    color = style.accent,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 20.dp, top = 8.dp)
                )
            }
            items(matching) { Inset { row(it) } }
        }
    }
}

@Composable
private fun Header(topic: Topic, style: TopicStyle, completion: Float, onBack: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(style.brush)
    ) {
        Icon(
            painterResource(style.icon),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.15f),
            modifier = Modifier.size(200.dp).align(Alignment.TopEnd).offset(x = 44.dp, y = (-20).dp)
        )
        Column(
            Modifier.padding(start = 8.dp, end = 20.dp, top = 8.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BackButton(onBack)
            Column(
                Modifier.padding(start = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    topic.title,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(topic.tagline, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                GradientBar(
                    completion,
                    SolidColor(Color.White),
                    track = Color.White.copy(alpha = 0.25f)
                )
                Text(
                    "${(completion * 100).roundToInt()}% complete",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun ItemRow(
    mark: String,
    title: String,
    detail: String,
    done: Boolean,
    style: TopicStyle,
    onClick: () -> Unit
) {
    Panel(onClick = onClick) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StepMark(mark, done, style.accent)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Secondary(detail)
            }
        }
    }
}

@Composable
private fun PracticePanel(cards: List<LearningCard>, style: TopicStyle, onPractise: () -> Unit) {
    val mastery = InsightRules.readiness(cards)
    Panel {
        Text(
            "${cards.size} real-world questions",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Secondary("Production incidents, bugs to spot and exam-style questions. Cards you forget come back sooner.")
        GradientBar(mastery, style.brush)
        Secondary("${(mastery * 100).roundToInt()}% mastered  ·  ${cards.count { it.timesSeen > 0 }} tried")
        GradientButton("Start practising", style.brush, onPractise, Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun QuestionCard(item: InterviewQuestion, style: TopicStyle) {
    var open by rememberSaveable(item.id) { mutableStateOf(false) }
    Panel(onClick = { open = !open }) {
        Pill(item.level.label, style.accent)
        Text(
            item.question,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        AnimatedVisibility(open) {
            Text(item.answer, style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            if (open) "Hide answer" else "Show a strong answer",
            color = style.accent,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
private fun ResourceCard(resource: Resource, style: TopicStyle) {
    val browser = LocalUriHandler.current
    var failed by rememberSaveable(resource.url) { mutableStateOf(false) }
    Panel(
        onClick = {
            failed = try {
                browser.openUri(resource.url)
                false
            } catch (_: IllegalArgumentException) {
                true
            } catch (_: ActivityNotFoundException) {
                true
            }
        }
    ) {
        Text(
            resource.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Secondary(resource.note)
        Text(
            if (failed) "No browser found to open this" else "Open in browser ↗",
            color = style.accent,
            style = MaterialTheme.typography.labelLarge
        )
    }
}
