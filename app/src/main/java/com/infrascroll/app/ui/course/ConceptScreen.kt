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
                    ConceptTab.LEARN -> Learn(concept)
                    ConceptTab.LAB -> Lab(concept)
                    ConceptTab.FIX -> Fix(concept)
                    ConceptTab.EXAM -> Exam(concept)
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
private fun Learn(concept: Concept) {
    PageTitle(concept.title)
    Muted("${concept.minutes} min  ·  In the syllabus: ${concept.syllabus}")
    Text(concept.simple, style = MaterialTheme.typography.bodyLarge)
    Heading("Why companies need it")
    Text(concept.why, style = MaterialTheme.typography.bodyLarge)
    Heading("The picture")
    Diagram(concept.diagram, "Diagram: ${concept.title}")
    Heading("Words you need")
    Panel { concept.terms.forEach { Labelled(it.term, it.meaning) } }
    Heading("How it works")
    concept.how.forEachIndexed { index, step -> Marked("${index + 1}.", step) }
    if (concept.compare.isNotEmpty()) {
        Heading("Compare")
        val header = concept.compare.first()
        // A table is too wide for a phone, so each row becomes a panel.
        concept.compare.drop(1).forEach { row ->
            Panel {
                PanelTitle(row[0])
                header.zip(row).drop(1).forEach { (name, value) -> Labelled(name, value) }
            }
        }
    }
    Heading("Security and administration")
    Text(concept.security, style = MaterialTheme.typography.bodyLarge)
    Panel {
        PanelTitle("Remember this")
        concept.recap.forEach { Marked("✦", it) }
    }
}

@Composable
private fun Lab(concept: Concept) {
    val lab = concept.lab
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
    CodeBlock(concept.powershell, canCopy = true)
    Heading("Azure CLI")
    Muted("Written for Bash, for example Azure Cloud Shell.")
    CodeBlock(concept.cli, canCopy = true)
}

@Composable
private fun Fix(concept: Concept) {
    PageTitle("When it goes wrong")
    concept.trouble.forEach {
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
        Text(concept.case.need)
        Revealed("Show a good solution") {
            Labelled("Solution", concept.case.design)
            Labelled("Why", concept.case.reasoning)
        }
    }
}

@Composable
private fun Exam(concept: Concept) {
    PageTitle("For the exam")
    Panel { concept.exam.forEach { Marked("!", it) } }
    Heading("Questions")
    concept.quiz.forEachIndexed { index, question ->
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
