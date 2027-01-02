package com.infrascroll.app.ui.feed

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.infrascroll.app.algorithm.ProgressRules
import com.infrascroll.app.model.LearningCard
import com.infrascroll.app.ui.theme.Correct
import com.infrascroll.app.ui.theme.Wrong
import com.infrascroll.app.ui.theme.accent

/** One full-screen card. Long cards scroll first, and then the swipe moves to the next card. */
@Composable
fun CardPage(
    card: LearningCard,
    position: String,
    chosenOption: Int?,
    isOnScreen: Boolean,
    onAnswer: (optionIndex: Int, dwellTimeMs: Long) -> Unit,
    onToggleBookmark: () -> Unit
) {
    val accent = card.type.accent
    var shownAtMs by remember(card.id) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(isOnScreen) {
        if (isOnScreen) shownAtMs = System.currentTimeMillis()
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.22f), Color.Transparent)))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    card.type.label,
                    color = accent,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "$position  ·  ${card.subject.displayName}  ·  ${card.difficulty.label}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            TextButton(onClick = onToggleBookmark) {
                Text(if (card.isBookmarked) "★ Saved" else "☆ Save")
            }
        }

        Text(
            card.hookTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(card.contextScenario, style = MaterialTheme.typography.bodyLarge)
        card.codeSnippet?.let { CodeBlock(it) }

        card.options.forEachIndexed { index, option ->
            AnswerOption(
                letter = 'A' + index,
                text = option,
                isCorrect = index == card.correctOptionIndex,
                isChosen = index == chosenOption,
                isAnswered = chosenOption != null,
                onClick = { onAnswer(index, System.currentTimeMillis() - shownAtMs) }
            )
        }

        if (chosenOption != null) {
            Explanation(card, wasCorrect = chosenOption == card.correctOptionIndex)
        }
    }
}

@Composable
private fun CodeBlock(code: String) {
    Text(
        code,
        fontFamily = FontFamily.Monospace,
        style = MaterialTheme.typography.bodySmall,
        softWrap = false,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .horizontalScroll(rememberScrollState())
            .padding(14.dp)
    )
}

@Composable
private fun AnswerOption(
    letter: Char,
    text: String,
    isCorrect: Boolean,
    isChosen: Boolean,
    isAnswered: Boolean,
    onClick: () -> Unit
) {
    val highlight = when {
        isAnswered && isCorrect -> Correct
        isAnswered && isChosen -> Wrong
        else -> null
    }
    val background by animateColorAsState(
        highlight?.copy(alpha = 0.18f) ?: MaterialTheme.colorScheme.surfaceContainer,
        label = "option"
    )
    val marker = when (highlight) {
        Correct -> "✓"
        Wrong -> "✗"
        else -> letter.toString()
    }
    Surface(
        onClick = onClick,
        enabled = !isAnswered,
        shape = RoundedCornerShape(14.dp),
        color = background,
        border = BorderStroke(1.dp, highlight ?: MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                marker,
                color = highlight ?: MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Explanation(card: LearningCard, wasCorrect: Boolean) {
    val requester = remember { BringIntoViewRequester() }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!shown) {
            shown = true
            requester.bringIntoView()
        }
    }
    val xp = ProgressRules.xpFor(card, wasCorrect)
    Column(
        Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(requester)
            .padding(top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            if (wasCorrect) "Correct  +$xp XP" else "Not quite  +$xp XP for trying",
            color = if (wasCorrect) Correct else Wrong,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(card.seniorResolution, style = MaterialTheme.typography.bodyMedium)
        Text(
            "What an interviewer is checking",
            color = card.type.accent,
            style = MaterialTheme.typography.labelLarge
        )
        Text(
            card.interviewerNote,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            "Swipe up for the next card",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}
