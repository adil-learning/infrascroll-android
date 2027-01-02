package com.infrascroll.app.ui.learn

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.infrascroll.app.algorithm.LearningRules
import com.infrascroll.app.model.Lesson
import com.infrascroll.app.model.Topic
import com.infrascroll.app.ui.common.BackButton
import com.infrascroll.app.ui.common.CodeBlock
import com.infrascroll.app.ui.common.GradientButton
import com.infrascroll.app.ui.common.Panel
import com.infrascroll.app.ui.common.Pill
import com.infrascroll.app.ui.theme.topicStyle

@Composable
fun LessonScreen(
    topic: Topic,
    lesson: Lesson,
    isDone: Boolean,
    nextTitle: String?,
    backTitle: String,
    onBack: () -> Unit,
    onComplete: () -> Unit,
    onNext: () -> Unit
) {
    val style = topicStyle(topic.id)
    Column(Modifier.fillMaxSize()) {
        PageBar(topic.title, onBack)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(lesson.level.label, style.accent)
                Pill("${lesson.minutes} min", style.accent)
            }
            Text(
                lesson.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                lesson.module,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge
            )
            lesson.sections.forEach { section ->
                Text(
                    section.heading,
                    color = style.accent,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 10.dp)
                )
                Text(section.body, style = MaterialTheme.typography.bodyLarge)
                section.code?.let { CodeBlock(it, canCopy = true) }
            }
            Panel(Modifier.padding(top = 10.dp)) {
                Text(
                    "Remember this",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                lesson.takeaways.forEach { takeaway ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("✦", color = style.accent)
                        Text(takeaway, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            GradientButton(
                text = when {
                    !isDone -> "I understand this  +${LearningRules.LESSON_XP} XP"
                    nextTitle != null -> "Next: $nextTitle"
                    else -> "Back to $backTitle"
                },
                brush = style.brush,
                onClick = if (isDone) onNext else onComplete,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }
    }
}

@Composable
internal fun PageBar(title: String, onBack: () -> Unit) {
    Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        BackButton(onBack)
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}
