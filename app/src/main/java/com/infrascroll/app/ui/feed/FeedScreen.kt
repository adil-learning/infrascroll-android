package com.infrascroll.app.ui.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.infrascroll.app.model.FeedFilter
import com.infrascroll.app.ui.InfraUiState

@Composable
fun FeedScreen(
    state: InfraUiState,
    onSelectFilter: (FeedFilter) -> Unit,
    onAnswer: (cardId: String, optionIndex: Int, dwellTimeMs: Long) -> Unit,
    onToggleBookmark: (cardId: String) -> Unit,
    onRefresh: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Practice feed",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                "🔥 ${state.streakDays}   ⚡ ${state.today.xpEarned} XP",
                style = MaterialTheme.typography.labelLarge
            )
        }
        StoriesBar(state.topics, state.cards, state.filter, onSelectFilter)

        // A new feed starts again from its first card.
        key(state.feedNumber) {
            val pager = rememberPagerState { state.feed.size + 1 }
            VerticalPager(
                state = pager,
                key = { page -> state.feed.getOrNull(page)?.id ?: "end" },
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val card = state.feed.getOrNull(page)
                if (card == null) {
                    EndOfFeed(state, onRefresh)
                } else {
                    CardPage(
                        card = card,
                        position = "${page + 1} / ${state.feed.size}",
                        chosenOption = state.answers[card.id],
                        isOnScreen = pager.settledPage == page,
                        onAnswer = { option, dwellMs -> onAnswer(card.id, option, dwellMs) },
                        onToggleBookmark = { onToggleBookmark(card.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EndOfFeed(state: InfraUiState, onRefresh: () -> Unit) {
    val correct = state.feed.count { state.answers[it.id] == it.correctOptionIndex }
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            if (state.feed.isEmpty()) "Nothing here yet" else "You're all caught up",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Text(
            if (state.feed.isEmpty()) {
                "Tap Save on a card to keep it here."
            } else {
                "You answered ${state.answers.size} of ${state.feed.size} cards, $correct correctly."
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (state.feed.isNotEmpty()) {
            Button(onClick = onRefresh) { Text("Build a new feed") }
        }
    }
}
