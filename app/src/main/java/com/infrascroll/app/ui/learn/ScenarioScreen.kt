package com.infrascroll.app.ui.learn

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.infrascroll.app.algorithm.LearningRules
import com.infrascroll.app.model.LabStep
import com.infrascroll.app.model.Scenario
import com.infrascroll.app.model.Topic
import com.infrascroll.app.ui.common.CodeBlock
import com.infrascroll.app.ui.common.GradientBar
import com.infrascroll.app.ui.common.GradientButton
import com.infrascroll.app.ui.common.Panel
import com.infrascroll.app.ui.common.Pill
import com.infrascroll.app.ui.theme.Correct
import com.infrascroll.app.ui.theme.Wrong
import com.infrascroll.app.ui.theme.topicStyle

/** Opens one finding at a time, and the explanation only at the end. */
@Composable
fun ScenarioScreen(
    topic: Topic,
    scenario: Scenario,
    isDone: Boolean,
    onBack: () -> Unit,
    onComplete: () -> Unit
) {
    val style = topicStyle(topic.id)
    // The explanation counts as the last thing to open.
    val last = scenario.steps.size + 1
    var opened by rememberSaveable(scenario.id) { mutableIntStateOf(if (isDone) last else 0) }

    Column(Modifier.fillMaxSize()) {
        PageBar(topic.title, onBack)
        GradientBar(opened / last.toFloat(), style.brush, Modifier.padding(horizontal = 20.dp))
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("INCIDENT", Wrong)
                Pill(scenario.level.label, style.accent)
            }
            Text(
                scenario.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(scenario.situation, style = MaterialTheme.typography.bodyLarge)

            scenario.steps.take(opened).forEachIndexed { index, step ->
                Finding(index + 1, step, style.accent)
            }

            AnimatedVisibility(opened == last) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Explanation("Root cause", scenario.rootCause, Wrong)
                    Explanation("Fix", scenario.fix, Correct)
                    Explanation("Stop it from coming back", scenario.prevention, style.accent)
                    Explanation("Tell it in an interview", scenario.interviewAnswer, style.accent)
                }
            }

            if (opened < last) {
                Text(
                    when (opened) {
                        0 -> "What would you check first?"
                        scenario.steps.size -> "What is the root cause, and how would you fix it?"
                        else -> "What does this tell you? What would you check next?"
                    },
                    color = style.accent,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            GradientButton(
                text = when {
                    opened < scenario.steps.size -> "Show step ${opened + 1} of ${scenario.steps.size}"
                    opened < last -> "Show the explanation"
                    isDone -> "Scenario finished ✓"
                    else -> "I can explain this  +${LearningRules.SCENARIO_XP} XP"
                },
                brush = style.brush,
                onClick = { if (opened < last) opened++ else onComplete() },
                enabled = opened < last || !isDone,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun Finding(number: Int, step: LabStep, accent: Color) {
    Panel {
        Text("Step $number", color = accent, style = MaterialTheme.typography.labelLarge)
        Text(step.text, style = MaterialTheme.typography.bodyLarge)
        step.command?.let { CodeBlock(it, canCopy = true) }
        step.expect?.let {
            Text("You find", color = Correct, style = MaterialTheme.typography.labelMedium)
            // Double spaces mean a table, which needs fixed-width letters to line up.
            if ("  " in it) CodeBlock(it) else Text(it, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Explanation(title: String, text: String, color: Color) {
    Panel {
        Text(title, color = color, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}
