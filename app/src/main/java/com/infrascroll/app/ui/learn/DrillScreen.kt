package com.infrascroll.app.ui.learn

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.infrascroll.app.algorithm.LearningRules
import com.infrascroll.app.model.Topic
import com.infrascroll.app.ui.common.CodeBlock
import com.infrascroll.app.ui.common.GradientBar
import com.infrascroll.app.ui.common.GradientButton
import com.infrascroll.app.ui.common.Panel
import com.infrascroll.app.ui.common.Pill
import com.infrascroll.app.ui.theme.Correct
import com.infrascroll.app.ui.theme.Wrong
import com.infrascroll.app.ui.theme.topicStyle

private enum class Result { TYPING, WRONG, SOLVED, REVEALED }

/** Asks for commands one by one. Seeing the answer is fine, but only a typed answer counts. */
@Composable
fun DrillScreen(topic: Topic, onBack: () -> Unit, onSolved: (drillId: String) -> Unit) {
    val style = topicStyle(topic.id)
    var index by rememberSaveable { mutableIntStateOf(0) }
    var typed by rememberSaveable { mutableStateOf("") }
    var result by rememberSaveable { mutableStateOf(Result.TYPING) }
    var showHint by rememberSaveable { mutableStateOf(false) }
    val drill = topic.drills[index]
    val finished = result == Result.SOLVED || result == Result.REVEALED

    fun check() {
        if (typed.isBlank() || finished) return
        if (LearningRules.isCorrect(drill, typed)) {
            result = Result.SOLVED
            onSolved(drill.id)
        } else {
            result = Result.WRONG
        }
    }

    fun next() {
        index = (index + 1) % topic.drills.size
        typed = ""
        result = Result.TYPING
        showHint = false
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        PageBar("Command trainer", onBack)
        GradientBar(
            (index + 1) / topic.drills.size.toFloat(),
            style.brush,
            Modifier.padding(horizontal = 20.dp)
        )
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Pill("${topic.title}  ·  ${index + 1} of ${topic.drills.size}", style.accent)
            Text(
                drill.task,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = typed,
                onValueChange = {
                    typed = it
                    if (result == Result.WRONG) result = Result.TYPING
                },
                enabled = !finished,
                isError = result == Result.WRONG,
                label = { Text("Your answer") },
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { check() }),
                modifier = Modifier.fillMaxWidth()
            )
            when (result) {
                Result.TYPING -> Unit
                Result.WRONG -> Text(
                    "Not a match yet. Check the spelling and the options.",
                    color = Wrong
                )
                Result.SOLVED -> Text(
                    "Correct. This one is solved.",
                    color = Correct,
                    fontWeight = FontWeight.Bold
                )
                Result.REVEALED -> Text("Here is one answer. Try it again later from memory.")
            }
            if (showHint && !finished) {
                Panel {
                    Text("Hint", color = style.accent, style = MaterialTheme.typography.labelLarge)
                    Text(drill.hint)
                }
            }
            if (finished) {
                CodeBlock(drill.answers.first(), canCopy = true)
                Panel {
                    Text("Why it matters", color = style.accent, style = MaterialTheme.typography.labelLarge)
                    Text(drill.why)
                }
                GradientButton("Next command", style.brush, ::next)
            } else {
                GradientButton("Check", style.brush, ::check, enabled = typed.isNotBlank())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { showHint = true }) { Text("Show a hint") }
                    TextButton(onClick = { result = Result.REVEALED }) { Text("Show the answer") }
                }
            }
        }
    }
}
