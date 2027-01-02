package com.infrascroll.app.ui.course

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.infrascroll.app.model.BlockKind
import com.infrascroll.app.model.Concept
import com.infrascroll.app.model.ConceptStatus
import com.infrascroll.app.model.Course
import com.infrascroll.app.model.ImportChange
import com.infrascroll.app.model.ImportPlan
import com.infrascroll.app.model.ImportedContent
import com.infrascroll.app.model.SourceDocument
import com.infrascroll.app.ui.DocumentImport
import com.infrascroll.app.ui.common.CodeBlock
import com.infrascroll.app.ui.common.GradientButton
import com.infrascroll.app.ui.common.Panel
import com.infrascroll.app.ui.learn.PageBar
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Some file apps don't know the type of a Word file, so they get the general one too. */
private val wordTypes = arrayOf(
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    "application/octet-stream"
)

/** Longer lists would make the page slow, and nobody reads them. */
private const val SHOWN_CHANGES = 30

/** Brings a syllabus or lessons from a Word file into the learning paths. */
@Composable
fun DocumentScreen(
    courses: List<Course>,
    documents: ImportedContent,
    import: DocumentImport,
    onBack: () -> Unit,
    onPick: (Uri) -> Unit,
    onChooseCourse: (courseId: String) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onRemove: (documentId: String) -> Unit
) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onPick(uri)
    }
    Column(Modifier.fillMaxSize()) {
        PageBar("Learn", onBack)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PageTitle("Word files")
            Text("Add concepts or lessons from a Word file. You see all changes before anything is saved.")
            import.message?.let { Text(it, color = courseStyle.accent) }
            import.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            val plan = import.plan
            when {
                import.isBusy -> CircularProgressIndicator()
                plan != null -> Preview(plan, courses, import.courseId, onChooseCourse, onConfirm, onCancel)
                else -> GradientButton(
                    text = "Choose a Word file",
                    brush = courseStyle.brush,
                    onClick = { picker.launch(wordTypes) }
                )
            }
            documents.documents.sortedByDescending { it.importedMs }.forEach { document ->
                ImportedDocument(document, documents, courses, !import.isBusy && plan == null, onRemove)
            }
            Panel {
                PanelTitle("How the file must look")
                Marked("1", "Heading 1: a skill or module")
                Marked("3", "Heading 3: a topic")
                Marked("•", "List item below a topic: a concept without a lesson")
                Marked("4", "Heading 4: a concept with a lesson. The text below it is the lesson.")
                Muted("Use the styles of Word, not only large letters. Everything else in the file is skipped.")
            }
        }
    }
}

@Composable
private fun Preview(
    plan: ImportPlan,
    courses: List<Course>,
    courseId: String?,
    onChooseCourse: (String) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    Panel {
        PanelTitle(plan.documentName)
        if (plan.courses.isNotEmpty()) Labelled("Learning paths", plan.courses.joinToString())
        if (plan.newModules.isNotEmpty()) {
            Labelled("New in your app", plan.newModules.joinToString())
            Muted("Which learning path should get it?")
            courses.forEach { course ->
                FilterChip(
                    selected = if (courseId == null) course.title in plan.courses else course.id == courseId,
                    onClick = { onChooseCourse(course.id) },
                    label = { Text(course.title) }
                )
            }
        }
        if (!plan.needsCourse) {
            Marked("+", "${plan.added.size} new concepts")
            Marked("~", "${plan.changed.size} changed concepts")
            Marked("=", "${plan.unchanged} concepts that you already have")
            if (plan.notInDocument > 0) Marked("·", "${plan.notInDocument} are not in the file. They stay.")
        }
    }
    Changes("New", plan.added)
    Changes("Changed", plan.changed)
    if (plan.isKnown && !plan.hasNews) {
        Text("You have already imported this file. There is nothing to update.")
    } else if (!plan.needsCourse) {
        GradientButton(
            text = if (plan.hasNews) "Import" else "Link the file to these concepts",
            brush = courseStyle.brush,
            onClick = onConfirm
        )
    }
    TextButton(onClick = onCancel) { Text(if (plan.isKnown && !plan.hasNews) "Close" else "Cancel") }
}

@Composable
private fun Changes(title: String, changes: List<ImportChange>) {
    if (changes.isEmpty()) return
    Panel {
        PanelTitle(title)
        changes.take(SHOWN_CHANGES).forEach { change ->
            Labelled(change.topicTitle, change.text)
            change.before?.let { Muted("Before: $it") }
        }
        if (changes.size > SHOWN_CHANGES) Muted("and ${changes.size - SHOWN_CHANGES} more")
    }
}

@Composable
private fun ImportedDocument(
    document: SourceDocument,
    content: ImportedContent,
    courses: List<Course>,
    canRemove: Boolean,
    onRemove: (String) -> Unit
) {
    var isAsking by rememberSaveable(document.id) { mutableStateOf(false) }
    val concepts = content.concepts.filter { it.documentId == document.id }
    val courseIds = concepts.map { it.courseId }.toSet()
    Panel {
        PanelTitle(document.name)
        Muted("Version ${document.version}  ·  ${dateOf(document.importedMs)}  ·  ${concepts.size} concepts")
        Muted(courses.filter { it.id in courseIds }.joinToString { it.title })
        TextButton(onClick = { isAsking = true }, enabled = canRemove) { Text("Remove from the app") }
    }
    if (isAsking) {
        AlertDialog(
            onDismissRequest = { isAsking = false },
            title = { Text("Remove this file?") },
            text = {
                Text(
                    "Concepts and lessons that came from it disappear. The lessons of the app and your " +
                        "progress stay. You can import the file again."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    isAsking = false
                    onRemove(document.id)
                }) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { isAsking = false }) { Text("Cancel") } }
        )
    }
}

/** The lesson from a Word file, and where the concept comes from. */
@Composable
internal fun ImportedLesson(concept: Concept) {
    if (concept.text.isNotEmpty() && concept.status != ConceptStatus.IMPORTED) PanelTitle("From your Word file")
    concept.text.forEach { block ->
        when (block.kind) {
            BlockKind.PLAIN -> Text(block.text, style = MaterialTheme.typography.bodyLarge)
            BlockKind.POINT -> Marked("•", block.text)
            BlockKind.CODE -> CodeBlock(block.text, canCopy = true)
        }
    }
    concept.source?.let {
        Muted("Source: ${it.documentName}  ·  revision ${it.revision}  ·  updated ${dateOf(it.updatedMs)}")
    }
}

private fun dateOf(timeMs: Long): String = Instant.ofEpochMilli(timeMs).atZone(ZoneId.systemDefault())
    .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
