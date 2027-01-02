package com.infrascroll.app.ui.course

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.infrascroll.app.algorithm.LearningRules
import com.infrascroll.app.model.CourseTopic
import com.infrascroll.app.model.Question
import com.infrascroll.app.model.TopicLessons
import com.infrascroll.app.ui.common.GradientBar
import com.infrascroll.app.ui.common.GradientButton
import com.infrascroll.app.ui.common.Panel
import com.infrascroll.app.ui.feed.AnswerOption
import com.infrascroll.app.ui.learn.PageBar
import com.infrascroll.app.ui.theme.Correct
import com.infrascroll.app.ui.theme.Wrong
import kotlin.random.Random

/** One question from each concept of the topic, in a new mix each time. */
@Composable
fun TestScreen(topic: CourseTopic, lessons: TopicLessons, onBack: () -> Unit, onPassed: () -> Unit) {
    var seed by rememberSaveable { mutableIntStateOf(Random.nextInt()) }
    key(seed) {
        val questions = remember { LearningRules.test(lessons.lessons, Random(seed)) }
        var position by rememberSaveable { mutableIntStateOf(0) }
        var right by rememberSaveable { mutableIntStateOf(0) }
        var chosen by rememberSaveable { mutableStateOf<Int?>(null) }

        Column(Modifier.fillMaxSize()) {
            PageBar("Test  ·  ${topic.title}", onBack)
            GradientBar(
                position / questions.size.toFloat(),
                courseStyle.brush,
                Modifier.padding(horizontal = 20.dp)
            )
            key(position) {
                Column(
                    Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val current = questions.getOrNull(position)
                    if (current == null) {
                        val passed = LearningRules.isPassed(right, questions.size)
                        LaunchedEffect(passed) { if (passed) onPassed() }
                        PageTitle("$right of ${questions.size} correct")
                        Text(
                            if (passed) "Passed. You are ready to go on."
                            else "Not yet. You pass with 80%. Read the concepts that were difficult, then try a new mix."
                        )
                        GradientButton("Try a new mix", courseStyle.brush, { seed = Random.nextInt() })
                    } else {
                        val (lesson, question) = current
                        Muted("Question ${position + 1} of ${questions.size}")
                        QuestionPanel(question.question, question, chosen) {
                            chosen = it
                            if (it == question.correct) right++
                        }
                        if (chosen != null) {
                            Muted("This was about: ${topic.concepts.first { it.id == lesson.conceptId }.title}")
                            GradientButton(
                                if (position == questions.lastIndex) "Show my result" else "Next question",
                                courseStyle.brush,
                                {
                                    chosen = null
                                    position++
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** [onChoose] is called once, because the options are locked after the first answer. */
@Composable
internal fun QuestionPanel(title: String, question: Question, chosen: Int?, onChoose: (Int) -> Unit) {
    Panel {
        PanelTitle(title)
        question.options.forEachIndexed { index, option ->
            AnswerOption(
                letter = 'A' + index,
                text = option,
                isCorrect = index == question.correct,
                isChosen = index == chosen,
                isAnswered = chosen != null,
                onClick = { onChoose(index) }
            )
        }
        if (chosen != null) {
            val correct = chosen == question.correct
            Text(
                if (correct) "Correct" else "Not quite",
                color = if (correct) Correct else Wrong,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(question.why)
        }
    }
}
