package com.infrascroll.app.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.infrascroll.app.algorithm.InsightRules
import com.infrascroll.app.algorithm.LearningRules
import com.infrascroll.app.model.DailyActivity
import com.infrascroll.app.ui.InfraUiState
import com.infrascroll.app.ui.common.GradientBar
import com.infrascroll.app.ui.theme.Correct
import com.infrascroll.app.ui.theme.topicStyle
import java.time.LocalDate
import kotlin.math.roundToInt

private const val HEATMAP_WEEKS = 12

@Composable
fun ProgressScreen(state: InfraUiState) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "Your progress",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Stat("Day streak", state.streakDays, Modifier.weight(1f))
            Stat("Total XP", state.activity.values.sumOf { it.xpEarned }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Stat("Done today", state.today.itemsDone, Modifier.weight(1f))
            Stat("Due for review", state.dueCount, Modifier.weight(1f))
        }

        Text("Last $HEATMAP_WEEKS weeks", style = MaterialTheme.typography.titleMedium)
        Heatmap(state.activity)

        Text("Finished in each topic", style = MaterialTheme.typography.titleMedium)
        state.topics.forEach { topic ->
            val done = LearningRules.completion(topic, state.completed)
            Finished(topic.title, done, topicStyle(topic.id).brush)
        }
        state.courses.forEach { course ->
            val done = LearningRules.completion(course.concepts, state.completed)
            Finished(course.title, done, topicStyle(course.styleTopic).brush)
        }
    }
}

@Composable
private fun Finished(title: String, done: Float, brush: Brush) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title)
            Text("${(done * 100).roundToInt()}%")
        }
        GradientBar(done, brush)
    }
}

@Composable
private fun Stat(label: String, value: Int, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(16.dp)
    ) {
        Text(
            value.toString(),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

/** One column per week and one square per day, like GitHub's activity chart. */
@Composable
private fun Heatmap(activity: Map<String, DailyActivity>) {
    val weeks = InsightRules.heatmapWeeks(LocalDate.now(), HEATMAP_WEEKS)
    val days = weeks.flatten().filterNotNull()
    val activeDays = days.count { (activity[it.toString()]?.itemsDone ?: 0) > 0 }
    Row(
        Modifier.fillMaxWidth().clearAndSetSemantics {
            contentDescription = "You practised on $activeDays of the last ${days.size} days"
        },
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        weeks.forEach { week ->
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEach { day ->
                    val level = day?.let {
                        InsightRules.heatmapLevel(activity[it.toString()]?.itemsDone ?: 0)
                    }
                    val color = when (level) {
                        null -> Color.Transparent
                        0 -> MaterialTheme.colorScheme.surfaceVariant
                        else -> Correct.copy(alpha = 0.25f * level)
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(color)
                    )
                }
            }
        }
    }
}
