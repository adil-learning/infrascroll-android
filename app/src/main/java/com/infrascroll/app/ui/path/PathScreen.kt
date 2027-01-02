package com.infrascroll.app.ui.path

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.infrascroll.app.algorithm.LearningRules
import com.infrascroll.app.model.Mission
import com.infrascroll.app.model.PathWeek
import com.infrascroll.app.model.Project
import com.infrascroll.app.ui.InfraUiState
import com.infrascroll.app.ui.common.CodeBlock
import com.infrascroll.app.ui.common.GradientBar
import com.infrascroll.app.ui.common.GradientButton
import com.infrascroll.app.ui.common.Panel
import com.infrascroll.app.ui.common.Pill
import com.infrascroll.app.ui.common.StepMark
import com.infrascroll.app.ui.learn.PageBar
import com.infrascroll.app.ui.theme.BrandBrush
import com.infrascroll.app.ui.theme.topicStyle

/** The chosen roadmap with its phases and steps. */
@Composable
fun PathScreen(
    state: InfraUiState,
    onBack: () -> Unit,
    onChoose: () -> Unit,
    onOpenWeek: (number: Int) -> Unit
) {
    val current = LearningRules.currentWeek(state.path, state.topics, state.completed)
    val accent = MaterialTheme.colorScheme.primary
    Column(Modifier.fillMaxSize()) {
        PageBar("Your roadmap", onBack)
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Title(state.path.title)
                Text(state.path.duration, color = accent, style = MaterialTheme.typography.labelLarge)
                Text(
                    state.path.audience,
                    Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodyLarge
                )
                TextButton(onClick = onChoose) { Text("Choose another roadmap") }
            }
            item {
                Panel {
                    Text("Rules for the whole time", fontWeight = FontWeight.Bold)
                    state.path.rules.forEach { Numbered("•", it, accent) }
                }
            }
            state.path.phases.forEach { phase ->
                item {
                    Heading(phase.title)
                    Text(phase.result, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(phase.weeks, key = { it.number }) { week ->
                    val completion = LearningRules.completion(week, state.completed)
                    Panel(onClick = { onOpenWeek(week.number) }) {
                        ItemRow(
                            mark = "${week.number}",
                            done = completion == 1f,
                            accent = accent,
                            title = week.title,
                            detail = listOfNotNull(
                                week.label.takeIf { it != "Week ${week.number}" },
                                week.project?.let { "Project: ${it.title}" }
                            ).joinToString("  ·  ").ifEmpty { null }
                        )
                        if (week == current) Pill("YOU ARE HERE", accent)
                        GradientBar(completion, BrandBrush, thickness = 5.dp)
                    }
                }
            }
        }
    }
}

/** One step: what to read, what to practise, what to repair and what to build. */
@Composable
fun WeekScreen(
    week: PathWeek,
    state: InfraUiState,
    onBack: () -> Unit,
    onOpen: (path: String) -> Unit,
    onComplete: (progressId: String, xp: Int) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        PageBar("${week.label}  ·  step ${week.number} of ${state.path.weeks.size}", onBack)
        GradientBar(
            LearningRules.completion(week, state.completed),
            BrandBrush,
            Modifier.padding(horizontal = 20.dp)
        )
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Title(week.title)
            Text(week.goal, style = MaterialTheme.typography.bodyLarge)

            val entries = week.items.mapNotNull { entry(it, state) }
            EntryKind.entries.forEach { kind ->
                val shown = entries.filter { it.kind == kind }
                if (shown.isNotEmpty()) Heading(kind.heading)
                shown.forEach { entry ->
                    Panel(onClick = { onOpen(entry.path) }) {
                        ItemRow(
                            mark = kind.mark,
                            done = entry.progressId in state.completed,
                            accent = topicStyle(entry.progressId.substringBefore('/')).accent,
                            title = entry.title,
                            detail = entry.detail
                        )
                    }
                }
            }
            if (week.tasks.isNotEmpty()) {
                Heading("Do it and tick it")
                week.tasks.forEach { task ->
                    val done = task.progressId in state.completed
                    Panel(
                        onClick = if (done) null else {
                            { onComplete(task.progressId, LearningRules.TASK_XP) }
                        }
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StepMark("○", done, MaterialTheme.colorScheme.primary)
                            Text(task.text, Modifier.weight(1f))
                        }
                    }
                }
            }
            if (week.missions.isNotEmpty()) {
                Heading("Repair it in your lab")
                Text(
                    "Run this in Git Bash, in the folder of this project. Docker Desktop must be open.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            week.missions.forEach { mission ->
                MissionPanel(mission, mission.progressId in state.completed) {
                    onComplete(mission.progressId, LearningRules.MISSION_XP)
                }
            }
            week.project?.let { project ->
                Heading("Build your project")
                ProjectPanel(project, project.progressId in state.completed) {
                    onComplete(project.progressId, LearningRules.PROJECT_XP)
                }
            }
            week.gate?.let { gate ->
                Panel { Labelled("Go on when", gate, MaterialTheme.colorScheme.primary) }
            }
            Panel {
                Text("Every day, ten minutes", fontWeight = FontWeight.Bold)
                Text("Answer the cards in the Feed and type some drills from the topics of this step. Little and often stays in your head.")
            }
        }
    }
}

private enum class EntryKind(val heading: String, val mark: String) {
    LESSON("Read", "📖"),
    LAB("Practise", "🛠"),
    SCENARIO("Solve an incident", "🔥")
}

private class Entry(
    val progressId: String,
    val kind: EntryKind,
    val path: String,
    val title: String,
    val detail: String
)

private fun entry(progressId: String, state: InfraUiState): Entry? {
    val topic = state.topics.find { it.id == progressId.substringBefore('/') } ?: return null
    val id = progressId.substringAfter('/')
    topic.lessons.find { it.id == id }?.let {
        return Entry(progressId, EntryKind.LESSON, "${topic.id}/lesson/$id", it.title, "${topic.title}  ·  ${it.minutes} min")
    }
    topic.labs.find { it.id == id }?.let {
        return Entry(progressId, EntryKind.LAB, "${topic.id}/lab/$id", it.title, "${topic.title}  ·  ${it.minutes} min")
    }
    return topic.scenarios.find { it.id == id }?.let {
        Entry(progressId, EntryKind.SCENARIO, "${topic.id}/scenario/$id", it.title, topic.title)
    }
}

@Composable
private fun MissionPanel(mission: Mission, done: Boolean, onComplete: () -> Unit) {
    Panel {
        ItemRow("🔧", done, MaterialTheme.colorScheme.primary, mission.title, mission.level.label)
        CodeBlock("bash lab/lab.sh start ${mission.id}\nbash lab/lab.sh shell", canCopy = true)
        CodeBlock("bash lab/lab.sh check ${mission.id}", canCopy = true)
        if (!done) {
            GradientButton("The check is green  +${LearningRules.MISSION_XP} XP", BrandBrush, onComplete)
        }
    }
}

@Composable
private fun ProjectPanel(project: Project, done: Boolean, onComplete: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Panel {
        ItemRow("🚀", done, accent, project.title, "For your portfolio")
        Text(project.goal, style = MaterialTheme.typography.bodyLarge)
        project.steps.forEachIndexed { index, step ->
            Numbered("${index + 1}.", step, accent)
        }
        Labelled("It is finished when", project.done, accent)
        Labelled("Say it in an interview", project.say, accent)
        if (!done) {
            GradientButton("I built it  +${LearningRules.PROJECT_XP} XP", BrandBrush, onComplete)
        }
    }
}

@Composable
private fun Numbered(mark: String, text: String, accent: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(mark, color = accent, fontWeight = FontWeight.Bold)
        Text(text)
    }
}

@Composable
private fun ColumnScope.Labelled(label: String, text: String, accent: Color) {
    Text(label, Modifier.padding(top = 6.dp), color = accent, style = MaterialTheme.typography.labelLarge)
    Text(text)
}

@Composable
private fun ItemRow(mark: String, done: Boolean, accent: Color, title: String, detail: String?) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        StepMark(mark, done, accent)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            detail?.let { Text(it, color = accent, style = MaterialTheme.typography.labelMedium) }
        }
    }
}

@Composable
private fun Title(text: String) {
    Text(text, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
}

@Composable
private fun Heading(text: String) {
    Text(
        text,
        Modifier.padding(top = 12.dp),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold
    )
}
