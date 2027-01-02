package com.infrascroll.app.data

import com.infrascroll.app.model.BlockKind
import com.infrascroll.app.model.ImportedConcept
import com.infrascroll.app.model.ImportedContent
import com.infrascroll.app.model.SourceDocument
import com.infrascroll.app.model.TextBlock
import java.io.File
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Reads and writes the content from Word files. It lies next to the progress file. */
class DocumentStore(private val file: File) {

    fun read(): ImportedContent {
        if (!file.exists()) return ImportedContent()
        return try {
            DocumentJson.decode(file.readText())
        } catch (_: JSONException) {
            // Keep the unreadable file for inspection instead of crashing on every start.
            file.moveReplacing(File(file.path + ".corrupt"))
            ImportedContent()
        }
    }

    fun write(content: ImportedContent) = file.writeSafely(DocumentJson.encode(content))
}

object DocumentJson {

    private const val VERSION = 1

    fun encode(content: ImportedContent): String = JSONObject()
        .put("version", VERSION)
        .put("documents", JSONArray(content.documents.map {
            JSONObject()
                .put("id", it.id)
                .put("name", it.name)
                .put("hash", it.hash)
                .put("version", it.version)
                .put("importedMs", it.importedMs)
        }))
        .put("concepts", JSONArray(content.concepts.map {
            JSONObject()
                .put("course", it.courseId)
                .put("module", it.moduleTitle)
                .put("topicId", it.topicId)
                .put("topic", it.topicTitle)
                .put("id", it.id)
                .put("syllabus", it.syllabus)
                .put("lesson", JSONArray(it.lesson.map { block ->
                    JSONObject().put("kind", block.kind.name).put("text", block.text)
                }))
                .put("document", it.documentId)
                .put("revision", it.revision)
                .put("updatedMs", it.updatedMs)
        }))
        .toString()

    fun decode(text: String): ImportedContent {
        val root = JSONObject(text)
        return ImportedContent(
            documents = root.getJSONArray("documents").objects {
                SourceDocument(
                    id = it.getString("id"),
                    name = it.getString("name"),
                    hash = it.getString("hash"),
                    version = it.getInt("version"),
                    importedMs = it.getLong("importedMs")
                )
            },
            concepts = root.getJSONArray("concepts").objects {
                ImportedConcept(
                    courseId = it.getString("course"),
                    moduleTitle = it.getString("module"),
                    topicId = it.getString("topicId"),
                    topicTitle = it.getString("topic"),
                    id = it.getString("id"),
                    syllabus = it.getString("syllabus"),
                    lesson = it.getJSONArray("lesson").objects { block ->
                        // A kind from a newer version of the app is shown as plain text.
                        val kind = BlockKind.entries.find { kind -> kind.name == block.getString("kind") }
                        TextBlock(kind ?: BlockKind.PLAIN, block.getString("text"))
                    },
                    documentId = it.getString("document"),
                    revision = it.getInt("revision"),
                    updatedMs = it.getLong("updatedMs")
                )
            }
        )
    }

    private fun <T> JSONArray.objects(read: (JSONObject) -> T): List<T> =
        (0 until length()).map { read(getJSONObject(it)) }
}
