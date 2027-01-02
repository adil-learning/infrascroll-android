package com.infrascroll.app.ui.course

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infrascroll.app.algorithm.LearningRules
import com.infrascroll.app.model.Concept
import com.infrascroll.app.model.ConceptLesson
import com.infrascroll.app.ui.common.CodeBlock
import com.infrascroll.app.ui.common.GradientButton
import com.infrascroll.app.ui.common.Panel
import com.infrascroll.app.ui.learn.PageBar
import com.infrascroll.app.ui.theme.CodeBackground

private enum class ConceptTab(val label: String) {
    LEARN("Learn"),
    LAB("Lab"),
    FIX("Fix"),
    EXAM("Exam")
}

/** One concept: explanation, lab with portal and commands, problems, and exam questions. */
@Composable
fun ConceptScreen(
    concept: Concept,
    lesson: ConceptLesson,
    topicTitle: String,
    isDone: Boolean,
    nextTitle: String?,
    onBack: () -> Unit,
    onComplete: () -> Unit,
    onNext: () -> Unit
) {
    var tab by rememberSaveable { mutableStateOf(ConceptTab.LEARN) }
    Column(Modifier.fillMaxSize()) {
        PageBar(topicTitle, onBack)
        PrimaryTabRow(selectedTabIndex = tab.ordinal) {
            ConceptTab.entries.forEach {
                Tab(selected = tab == it, onClick = { tab = it }, text = { Text(it.label) })
            }
        }
        // Each tab keeps its own scroll position.
        key(tab) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (tab) {
                    ConceptTab.LEARN -> Learn(concept, lesson)
                    ConceptTab.LAB -> Lab(lesson)
                    ConceptTab.FIX -> Fix(lesson)
                    ConceptTab.EXAM -> Exam(lesson)
                }
                val following = ConceptTab.entries.getOrNull(tab.ordinal + 1)
                GradientButton(
                    text = when {
                        following != null -> "Go on: ${following.label}"
                        !isDone -> "I understand this  +${LearningRules.CONCEPT_XP} XP"
                        nextTitle != null -> "Next: $nextTitle"
                        else -> "Back to the topic"
                    },
                    brush = courseStyle.brush,
                    onClick = {
                        if (following != null) tab = following else if (isDone) onNext() else onComplete()
                    },
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun Learn(concept: Concept, lesson: ConceptLesson) {
    PageTitle(concept.title)
    Muted("${concept.minutes ?: 0} min  ·  In the syllabus: ${concept.syllabus}")
    Text(lesson.simple, style = MaterialTheme.typography.bodyLarge)
    Heading("Why companies need it")
    Text(lesson.why, style = MaterialTheme.typography.bodyLarge)
    Heading("The picture")
    Diagram(lesson.diagram, "Diagram: ${concept.title}")
    Heading("Words you need")
    Panel { lesson.terms.forEach { Labelled(it.term, it.meaning) } }
    Heading("How it works")
    lesson.how.forEachIndexed { index, step -> Marked("${index + 1}.", step) }
    if (lesson.compare.isNotEmpty()) {
        Heading("Compare")
        val header = lesson.compare.first()
        // A table is too wide for a phone, so each row becomes a panel.
        lesson.compare.drop(1).forEach { row ->
            Panel {
                PanelTitle(row[0])
                header.zip(row).drop(1).forEach { (name, value) -> Labelled(name, value) }
            }
        }
    }
    Heading("Security and administration")
    Text(lesson.security, style = MaterialTheme.typography.bodyLarge)
    Panel {
        PanelTitle("Remember this")
        lesson.recap.forEach { Marked("✦", it) }
    }
    ImportedLesson(concept)
}

@Composable
private fun Lab(lesson: ConceptLesson) {
    val lab = lesson.lab
    PageTitle("Azure portal")
    Panel {
        Labelled("You need", lab.needs)
        Labelled("Cost", lab.cost)
    }
    lab.steps.forEachIndexed { index, step -> Marked("${index + 1}.", step) }
    Panel {
        Labelled("You should see", lab.result)
        Labelled("Clean up", lab.cleanup)
    }
    Heading("PowerShell")
    Muted("Names such as contoso or rg-web are examples. Use your own.")
    CodeBlock(lesson.powershell, canCopy = true)
    Heading("Azure CLI")
    Muted("Written for Bash, for example Azure Cloud Shell.")
    CodeBlock(lesson.cli, canCopy = true)
}

@Composable
private fun Fix(lesson: ConceptLesson) {
    PageTitle("When it goes wrong")
    lesson.trouble.forEach {
        Panel {
            PanelTitle(it.symptom)
            Labelled("Likely cause", it.cause)
            // A dash means that there is nothing extra to look at.
            if (it.check != "-") Labelled("Check", it.check)
            Labelled("Solution", it.fix)
        }
    }
    Heading("A case from work")
    Panel {
        Text(lesson.case.need)
        Revealed("Show a good solution") {
            Labelled("Solution", lesson.case.design)
            Labelled("Why", lesson.case.reasoning)
        }
    }
}

@Composable
private fun Exam(lesson: ConceptLesson) {
    PageTitle("For the exam")
    Panel { lesson.exam.forEach { Marked("!", it) } }
    Heading("Questions")
    lesson.quiz.forEachIndexed { index, question ->
        var chosen by rememberSaveable(question.question) { mutableStateOf<Int?>(null) }
        QuestionPanel("${index + 1}. ${question.question}", question, chosen) { chosen = it }
    }
}

@Composable
private fun Heading(text: String) {
    Text(
        text,
        Modifier.padding(top = 10.dp),
        color = courseStyle.accent,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold
    )
}

/** Makes the letters small enough for the widest line, so the whole picture is visible. */
@Composable
private fun Diagram(text: String, description: String) {
    val columns = text.lineSequence().maxOf { it.length }
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CodeBackground)
            .padding(14.dp)
            .clearAndSetSemantics { contentDescription = description }
    ) {
        val fitting = with(LocalDensity.current) { (maxWidth / (columns * LETTER_WIDTH)).toSp() }
        val size = fitting.value.coerceIn(8f, 13f)
        Text(
            text,
            Modifier.horizontalScroll(rememberScrollState()),
            fontFamily = FontFamily.Monospace,
            fontSize = size.sp,
            lineHeight = (size * 1.25f).sp,
            letterSpacing = 0.sp,
            softWrap = false
        )
    }
}

/** The width of a monospace letter, as a share of the font size. */
private const val LETTER_WIDTH = 0.61f
