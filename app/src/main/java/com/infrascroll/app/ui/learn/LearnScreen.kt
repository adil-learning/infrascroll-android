package com.infrascroll.app.ui.learn

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.infrascroll.app.algorithm.LearningRules
import com.infrascroll.app.model.Course
import com.infrascroll.app.model.Lesson
import com.infrascroll.app.model.PathWeek
import com.infrascroll.app.model.Topic
import com.infrascroll.app.ui.InfraUiState
import com.infrascroll.app.ui.common.GradientBar
import com.infrascroll.app.ui.common.Panel
import com.infrascroll.app.ui.theme.BrandBrush
import com.infrascroll.app.ui.theme.topicStyle

private val white = SolidColor(Color.White)

@Composable
fun LearnScreen(
    state: InfraUiState,
    onOpenPath: () -> Unit,
    onChoosePath: () -> Unit,
    onOpenWeek: (number: Int) -> Unit,
    onOpenCourse: (courseId: String) -> Unit,
    onOpenDocuments: () -> Unit,
    onOpenTopic: (topicId: String) -> Unit,
    onOpenLesson: (topicId: String, lessonId: String) -> Unit
) {
    val fullWidth: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        contentPadding = PaddingValues(20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(span = fullWidth) { Hero(state) }
        item(span = fullWidth) { RoadmapCard(state, onOpenPath, onChoosePath) }
        LearningRules.currentWeek(state.path, state.topics, state.completed)?.let { week ->
            item(span = fullWidth) { WeekCard(week, state) { onOpenWeek(week.number) } }
        }
        LearningRules.nextLesson(state.path, state.topics, state.completed)?.let { (topic, lesson) ->
            item(span = fullWidth) {
                ContinueCard(topic, lesson) { onOpenLesson(topic.id, lesson.id) }
            }
        }
        item(span = fullWidth) { SectionTitle("Learning paths") }
        items(state.courses, key = { "course/${it.id}" }, span = { GridItemSpan(maxLineSpan) }) { course ->
            CourseCard(course, state.completed) { onOpenCourse(course.id) }
        }
        item(span = fullWidth) {
            TextButton(onClick = onOpenDocuments) { Text("Import or update from a Word file") }
        }
        item(span = fullWidth) { SectionTitle("Topics") }
        items(state.topics, key = { it.id }) { topic ->
            TopicCard(topic, LearningRules.completion(topic, state.completed)) { onOpenTopic(topic.id) }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 6.dp)
    )
}

@Composable
private fun Hero(state: InfraUiState) {
    val xp = state.activity.values.sumOf { it.xpEarned }
    val level = LearningRules.levelFor(xp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(BrandBrush)
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "InfraScroll",
            color = Color.White,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            HeroStat("🔥 ${state.streakDays}", "day streak")
            HeroStat("⚡ $xp", "total XP")
            HeroStat("🔁 ${state.dueCount}", "to review")
        }
        GradientBar(level.progress, white, track = Color.White.copy(alpha = 0.25f))
        Text(
            "Level ${level.number}  ·  ${level.xpToNext} XP to level ${level.number + 1}",
            color = Color.White,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
private fun HeroStat(value: String, label: String) {
    Column {
        Text(
            value,
            color = Color.White,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(label, color = Color.White, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun RoadmapCard(state: InfraUiState, onOpenPath: () -> Unit, onChoosePath: () -> Unit) {
    Panel(onClick = onOpenPath) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Your roadmap",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onChoosePath) { Text("Change") }
        }
        Text(state.path.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(state.path.duration, color = MaterialTheme.colorScheme.onSurfaceVariant)
        GradientBar(LearningRules.completion(state.path, state.completed), BrandBrush)
    }
}

@Composable
private fun WeekCard(week: PathWeek, state: InfraUiState, onOpenWeek: () -> Unit) {
    Panel(onClick = onOpenWeek) {
        Text(
            "Now: ${week.label}",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge
        )
        Text(week.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(week.goal, color = MaterialTheme.colorScheme.onSurfaceVariant)
        GradientBar(LearningRules.completion(week, state.completed), BrandBrush)
    }
}

@Composable
private fun CourseCard(course: Course, completed: Set<String>, onClick: () -> Unit) {
    val style = topicStyle(course.styleTopic)
    val concepts = course.concepts
    Panel(onClick = onClick) {
        Text(course.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(LearningRules.summary(concepts, completed), color = MaterialTheme.colorScheme.onSurfaceVariant)
        GradientBar(LearningRules.completion(concepts, completed), style.brush)
    }
}

@Composable
private fun ContinueCard(topic: Topic, lesson: Lesson, onClick: () -> Unit) {
    val style = topicStyle(topic.id)
    Panel(onClick = onClick) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(style.brush),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(style.icon), null, Modifier.size(28.dp), tint = Color.White)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    "Up next in ${topic.title}",
                    color = style.accent,
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    lesson.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "${lesson.minutes} min  ·  ${lesson.level.label}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun TopicCard(topic: Topic, completion: Float, onClick: () -> Unit) {
    val style = topicStyle(topic.id)
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 176.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(style.brush)
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.28f))))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        // A large, faint copy of the icon gives each card its own shape.
        Icon(
            painterResource(style.icon),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.16f),
            modifier = Modifier.size(128.dp).align(Alignment.TopEnd).offset(x = 30.dp, y = (-14).dp)
        )
        Column(Modifier.matchParentSize().padding(16.dp), Arrangement.SpaceBetween) {
            Icon(painterResource(style.icon), null, Modifier.size(30.dp), tint = Color.White)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    topic.title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${topic.lessons.size} lessons  ·  ${topic.scenarios.size + topic.labs.size} hands-on",
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall
                )
                GradientBar(completion, white, thickness = 5.dp, track = Color.White.copy(alpha = 0.25f))
            }
        }
    }
}
