package com.infrascroll.app.ui.feed

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infrascroll.app.algorithm.InsightRules
import com.infrascroll.app.model.FeedFilter
import com.infrascroll.app.model.LearningCard
import com.infrascroll.app.model.SubjectTrack
import com.infrascroll.app.ui.theme.Correct

private data class Story(val filter: FeedFilter, val badge: String, val label: String)

private val stories = listOf(
    Story(FeedFilter.All, "ALL", "For you"),
    Story(FeedFilter.WarRoom, "WAR", "War Room"),
    Story(FeedFilter.Saved, "★", "Saved")
) + SubjectTrack.entries.map { Story(FeedFilter.Track(it), it.badge, it.displayName) }

/** Instagram-style circles. The ring fills up as you master the cards behind it. */
@Composable
fun StoriesBar(cards: List<LearningCard>, selected: FeedFilter, onSelect: (FeedFilter) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(stories, key = { it.label }) { story ->
            val matching = cards.filter { story.filter.matches(it) }
            val comingSoon = story.filter is FeedFilter.Track && matching.isEmpty()
            StoryCircle(
                story = story,
                mastery = InsightRules.readiness(matching),
                isSelected = story.filter == selected,
                comingSoon = comingSoon,
                onClick = { onSelect(story.filter) }
            )
        }
    }
}

@Composable
private fun StoryCircle(
    story: Story,
    mastery: Float,
    isSelected: Boolean,
    comingSoon: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .width(76.dp)
            .alpha(if (comingSoon) 0.45f else 1f)
            .selectable(isSelected, enabled = !comingSoon, role = Role.Tab, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().padding(2.dp)) {
                val stroke = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(colors.surfaceVariant, style = stroke)
                if (mastery > 0f) {
                    drawArc(Correct, -90f, 360f * mastery, useCenter = false, style = stroke)
                }
            }
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) colors.primary else colors.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    story.badge,
                    color = if (isSelected) colors.onPrimary else colors.onSurface,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
        Text(
            if (comingSoon) "Soon" else story.label,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
