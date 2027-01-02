package com.infrascroll.app.ui.feed

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.infrascroll.app.algorithm.InsightRules
import com.infrascroll.app.model.FeedFilter
import com.infrascroll.app.model.LearningCard
import com.infrascroll.app.model.Topic
import com.infrascroll.app.model.feedFilter
import com.infrascroll.app.ui.theme.BrandBrush
import com.infrascroll.app.ui.theme.Correct
import com.infrascroll.app.ui.theme.topicStyle

private data class Story(
    val filter: FeedFilter,
    val label: String,
    val brush: Brush,
    @param:DrawableRes val icon: Int? = null,
    val symbol: String = ""
)

/** Instagram-style circles. The ring fills up as you master the cards behind it. */
@Composable
fun StoriesBar(
    topics: List<Topic>,
    cards: List<LearningCard>,
    selected: FeedFilter,
    onSelect: (FeedFilter) -> Unit
) {
    val stories = listOf(
        Story(FeedFilter.All, "For you", BrandBrush, symbol = "✦"),
        Story(FeedFilter.WarRoom, "War Room", SolidColor(Color(0xFFB3322B)), symbol = "!"),
        Story(FeedFilter.Saved, "Saved", SolidColor(Color(0xFF3A4257)), symbol = "★")
    ) + topics.map { topic ->
        val style = topicStyle(topic.id)
        Story(topic.feedFilter, topic.title, style.brush, style.icon)
    }
    val list = rememberLazyListState()
    // Shows the chosen circle when a topic page opened the feed.
    LaunchedEffect(selected) {
        val index = stories.indexOfFirst { it.filter == selected }
        if (list.layoutInfo.visibleItemsInfo.none { it.index == index }) {
            list.animateScrollToItem(index.coerceAtLeast(0))
        }
    }
    LazyRow(
        state = list,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(stories, key = { it.label }) { story ->
            StoryCircle(
                story = story,
                mastery = InsightRules.readiness(cards.filter { story.filter.matches(it) }),
                isSelected = story.filter == selected,
                onClick = { onSelect(story.filter) }
            )
        }
    }
}

@Composable
private fun StoryCircle(story: Story, mastery: Float, isSelected: Boolean, onClick: () -> Unit) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    Column(
        Modifier
            .width(76.dp)
            .selectable(isSelected, role = Role.Tab, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(Modifier.size(60.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().padding(2.dp)) {
                val stroke = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(if (isSelected) Color.White else track, style = stroke)
                if (mastery > 0f) {
                    drawArc(Correct, -90f, 360f * mastery, useCenter = false, style = stroke)
                }
            }
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(story.brush),
                contentAlignment = Alignment.Center
            ) {
                if (story.icon != null) {
                    Icon(painterResource(story.icon), null, Modifier.size(24.dp), tint = Color.White)
                } else {
                    Text(
                        story.symbol,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Text(
            story.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
