package com.infrascroll.app.ui.learn

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.infrascroll.app.algorithm.LearningRules
import com.infrascroll.app.model.Lab
import com.infrascroll.app.model.Topic
import com.infrascroll.app.ui.common.CodeBlock
import com.infrascroll.app.ui.common.GradientBar
import com.infrascroll.app.ui.common.GradientButton
import com.infrascroll.app.ui.common.Panel
import com.infrascroll.app.ui.common.Pill
import com.infrascroll.app.ui.theme.Correct
import com.infrascroll.app.ui.theme.topicStyle

@Composable
fun LabScreen(topic: Topic, lab: Lab, isDone: Boolean, onBack: () -> Unit, onComplete: () -> Unit) {
    val style = topicStyle(topic.id)
    // One character for each step: 1 is ticked and 0 is not.
    var ticks by rememberSaveable(lab.id) { mutableStateOf("0".repeat(lab.steps.size)) }
    val ticked = ticks.count { it == '1' }

    Column(Modifier.fillMaxSize()) {
        PageBar(topic.title, onBack)
        GradientBar(
            ticked / lab.steps.size.toFloat(),
            style.brush,
            Modifier.padding(horizontal = 20.dp)
        )
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(lab.level.label, style.accent)
                Pill("${lab.minutes} min", style.accent)
            }
            Text(
                lab.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(lab.goal, style = MaterialTheme.typography.bodyLarge)
            Panel {
                Fact("You need", lab.needs)
                Fact("Cost", lab.cost)
            }
            lab.steps.forEachIndexed { index, step ->
                val isTicked = ticks[index] == '1'
                Panel {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Checkbox(
                            checked = isTicked,
                            onCheckedChange = { checked ->
                                ticks = ticks.replaceRange(index, index + 1, if (checked) "1" else "0")
                            },
                            colors = CheckboxDefaults.colors(checkedColor = style.start),
                            modifier = Modifier.semantics {
                                contentDescription = "Step ${index + 1} done"
                            }
                        )
                        Column(Modifier.padding(top = 12.dp)) {
                            Text(
                                "Step ${index + 1}",
                                color = style.accent,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(step.text, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    step.command?.let { CodeBlock(it, canCopy = true) }
                    step.expect?.let {
                        Text(
                            "You should see",
                            color = Correct,
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(it, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Panel {
                Pill("THINK IT THROUGH", style.accent)
                Text(lab.challenge, style = MaterialTheme.typography.bodyLarge)
            }
            GradientButton(
                text = when {
                    isDone -> "Lab finished ✓"
                    ticked < lab.steps.size -> "Tick all ${lab.steps.size} steps to finish"
                    else -> "Finish lab  +${LearningRules.LAB_XP} XP"
                },
                brush = style.brush,
                onClick = onComplete,
                enabled = !isDone && ticked == lab.steps.size,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Column {
        Text(
            label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium
        )
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
