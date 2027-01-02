package com.infrascroll.app.ui.interview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.infrascroll.app.algorithm.InsightRules
import com.infrascroll.app.model.InterviewPillar
import com.infrascroll.app.model.LearningCard
import com.infrascroll.app.ui.InfraUiState
import com.infrascroll.app.ui.common.GradientBar
import com.infrascroll.app.ui.theme.BrandBrush
import com.infrascroll.app.ui.theme.topicStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private const val SHOWN_CARDS = 3

private val InterviewPillar.shortName: String
    get() = when (this) {
        InterviewPillar.STATE_AND_RECOVERY -> "State"
        InterviewPillar.HCP_GOVERNANCE -> "HCP"
        InterviewPillar.AZURE_ARCHITECTURE -> "Cloud"
        InterviewPillar.CICD_AUTOMATION -> "CI/CD"
        InterviewPillar.LINUX_AND_NET -> "Linux & Net"
        InterviewPillar.CONTAINERS -> "Containers"
        InterviewPillar.OBSERVABILITY -> "Observe"
        InterviewPillar.SECURITY -> "Security"
    }

@Composable
fun InterviewScreen(state: InfraUiState, onOpenTopic: (topicId: String) -> Unit) {
    val cards = state.cards
    val scores = InsightRules.readinessByPillar(cards)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "Interview readiness",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Based on how well you know the ${cards.size} cards in the app so far.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
        Radar(scores)
        Text("Interview questions by topic", style = MaterialTheme.typography.titleMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.topics, key = { it.id }) { topic ->
                val style = topicStyle(topic.id)
                Column(
                    Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(style.brush)
                        .clickable(role = Role.Button) { onOpenTopic(topic.id) }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text(topic.title, color = Color.White, fontWeight = FontWeight.Bold)
                    Text(
                        "${topic.interview.size} questions",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
        InterviewPillar.entries.forEach { pillar ->
            PillarCard(pillar, scores.getValue(pillar), cards.filter { it.pillar == pillar })
        }
    }
}

@Composable
private fun Radar(scores: Map<InterviewPillar, Float>) {
    val colors = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelMedium.copy(color = colors.onSurface)
    val summary = scores.entries.joinToString { (pillar, score) ->
        "${pillar.shortName} ${(score * 100).roundToInt()} percent"
    }
    Canvas(
        Modifier.fillMaxWidth().height(280.dp).semantics { contentDescription = summary }
    ) {
        val pillars = scores.keys.toList()
        val radius = min(size.width, size.height) / 2 - 36.dp.toPx()
        fun point(index: Int, fraction: Float): Offset {
            val angle = -PI / 2 + 2 * PI * index / pillars.size
            return center + Offset(
                (cos(angle) * radius * fraction).toFloat(),
                (sin(angle) * radius * fraction).toFloat()
            )
        }
        fun shape(fraction: (Int) -> Float) = Path().apply {
            pillars.indices.forEach { index ->
                val p = point(index, fraction(index))
                if (index == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
            close()
        }

        val line = Stroke(1.dp.toPx())
        listOf(0.25f, 0.5f, 0.75f, 1f).forEach { ring ->
            drawPath(shape { ring }, colors.surfaceVariant, style = line)
        }
        pillars.indices.forEach { drawLine(colors.surfaceVariant, center, point(it, 1f)) }

        val result = shape { scores.getValue(pillars[it]) }
        drawPath(result, colors.primary.copy(alpha = 0.35f))
        drawPath(result, colors.primary, style = Stroke(2.dp.toPx()))

        pillars.forEachIndexed { index, pillar ->
            val label = measurer.measure(pillar.shortName, labelStyle)
            val anchor = point(index, 1f + 20.dp.toPx() / radius)
            // Push side labels outwards so they never cover the chart.
            val side = (anchor.x - center.x) / (anchor - center).getDistance()
            val x = (anchor.x - label.size.width / 2f * (1f - side))
                .coerceIn(0f, size.width - label.size.width)
            drawText(label, topLeft = Offset(x, anchor.y - label.size.height / 2f))
        }
    }
}

@Composable
private fun PillarCard(pillar: InterviewPillar, score: Float, cards: List<LearningCard>) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(pillar.title, style = MaterialTheme.typography.titleMedium)
            Text("${(score * 100).roundToInt()}%", fontWeight = FontWeight.Bold)
        }
        GradientBar(score, BrandBrush)
        // The weakest cards are the ones worth working on.
        cards.sortedBy { if (it.timesSeen == 0) 0f else it.masteryScore }.take(SHOWN_CARDS).forEach { card ->
            Column {
                Text(
                    when {
                        card.timesSeen == 0 -> "○  ${card.hookTitle}"
                        card.masteryScore >= 0.8f -> "✓  ${card.hookTitle}"
                        else -> "◐  ${card.hookTitle}"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    card.interviewerNote,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        if (cards.size > SHOWN_CARDS) {
            Text(
                "and ${cards.size - SHOWN_CARDS} more",
                style = MaterialTheme.typography.bodySmall
            )
        }
        Text(
            "○ not tried   ◐ learning   ✓ strong",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall
        )
    }
}
