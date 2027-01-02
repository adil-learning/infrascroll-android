package com.infrascroll.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.infrascroll.app.ui.InfraUiState

/** A plain screen for trying out saving and scoring. The swipe feed will replace it. */
@Composable
fun PreviewScreen(
    state: InfraUiState,
    onAnswer: (cardId: String, optionIndex: Int, dwellTimeMs: Long) -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("InfraScroll", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Streak: ${state.streakDays}  |  XP today: ${state.today.xpEarned}  |  " +
                "Cards today: ${state.today.cardsCompleted}  |  Due: ${state.dueCount}"
        )
        if (state.storageFailed) {
            Text("Your progress could not be saved.", color = MaterialTheme.colorScheme.error)
        }
        if (state.isLoading) {
            Text("Loading…")
            return@Column
        }

        // Show the newest answered card's result above the next question.
        val lastAnswered = state.answers.keys.lastOrNull()?.let { id -> state.feed.find { it.id == id } }
        if (lastAnswered != null) {
            val correct = state.answers[lastAnswered.id] == lastAnswered.correctOptionIndex
            Text(
                if (correct) "Correct" else "Not quite",
                style = MaterialTheme.typography.titleMedium
            )
            Text("Answer: ${lastAnswered.options[lastAnswered.correctOptionIndex]}")
            Text(lastAnswered.seniorResolution)
        }

        val card = state.feed.find { it.id !in state.answers }
        if (card == null) {
            Button(onClick = onRestart) { Text("Start again") }
            return@Column
        }
        val shownAtMs = remember(card.id) { System.currentTimeMillis() }
        Text(card.type.label, style = MaterialTheme.typography.labelLarge)
        Text(card.hookTitle, style = MaterialTheme.typography.titleLarge)
        Text(card.contextScenario)
        card.options.forEachIndexed { index, option ->
            OutlinedButton(
                onClick = { onAnswer(card.id, index, System.currentTimeMillis() - shownAtMs) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(option, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
