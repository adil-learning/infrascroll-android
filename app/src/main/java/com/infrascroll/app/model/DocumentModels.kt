package com.infrascroll.app.model

/** What a Word file contains. The parts that are no syllabus are left out. */
data class DocumentOutline(val sections: List<DocumentSection>)

/** A skill or module of the document. */
data class DocumentSection(val title: String, val topics: List<DocumentTopic>)

data class DocumentTopic(val title: String, val concepts: List<DocumentConcept>)

/** One point of the syllabus. [lesson] is empty if the document only names the point. */
data class DocumentConcept(val text: String, val lesson: List<TextBlock> = emptyList())

data class TextBlock(val kind: BlockKind, val text: String)

enum class BlockKind { PLAIN, POINT, CODE }

/** Everything that came from Word files. It lies on top of the content that the app ships with. */
data class ImportedContent(
    val documents: List<SourceDocument> = emptyList(),
    val concepts: List<ImportedConcept> = emptyList()
)

data class SourceDocument(
    val id: String,
    val name: String,
    /** The fingerprint of the file, which shows whether it changed. */
    val hash: String,
    /** Goes up each time a changed file with this name is imported. */
    val version: Int,
    val importedMs: Long
)

/** Ties a concept to its document. It can be a new concept or one that the app already has. */
data class ImportedConcept(
    val courseId: String,
    val moduleTitle: String,
    val topicId: String,
    val topicTitle: String,
    val id: String,
    /** Empty while the wording of the app is the right one. */
    val syllabus: String,
    val lesson: List<TextBlock>,
    val documentId: String,
    /** Goes up each time the wording or the lesson changes. */
    val revision: Int,
    val updatedMs: Long
)

/** Shown to the learner before anything is saved. */
data class ImportPlan(
    val documentName: String,
    /** True if exactly this file is already imported. */
    val isKnown: Boolean,
    /** The titles of the learning paths that it belongs to. */
    val courses: List<String>,
    /** Modules that no learning path has yet. */
    val newModules: List<String>,
    /** True if nobody can tell which learning path gets the new modules. */
    val needsCourse: Boolean,
    val added: List<ImportChange>,
    val changed: List<ImportChange>,
    val unchanged: Int,
    /** Concepts of the same modules that the document doesn't name. They stay. */
    val notInDocument: Int,
    /** What is saved when the learner agrees. */
    val result: ImportedContent
) {
    val hasNews: Boolean get() = added.isNotEmpty() || changed.isNotEmpty()
}

/** [before] is set if the wording changes. */
data class ImportChange(val topicTitle: String, val text: String, val before: String? = null)
