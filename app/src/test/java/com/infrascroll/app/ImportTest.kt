package com.infrascroll.app

import com.infrascroll.app.algorithm.ImportRules
import com.infrascroll.app.algorithm.LearningRules
import com.infrascroll.app.data.CourseJson
import com.infrascroll.app.data.DocumentException
import com.infrascroll.app.data.DocumentJson
import com.infrascroll.app.data.DocumentStore
import com.infrascroll.app.data.WordReader
import com.infrascroll.app.model.BlockKind
import com.infrascroll.app.model.ConceptStatus
import com.infrascroll.app.model.Course
import com.infrascroll.app.model.ImportPlan
import com.infrascroll.app.model.ImportedContent
import com.infrascroll.app.model.TextBlock
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Checks the import of Word files: reading them, finding known concepts, and updating. */
class ImportTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val shipped = File("src/main/assets/courses").listFiles()!!
        .map { CourseJson.parseOutline(File(it, "course.json").readText()) }.sortedBy { it.order }

    private val word = "xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\""

    private fun escape(text: String) = text.replace("&", "&amp;").replace("<", "&lt;")

    private fun p(text: String, style: String? = null) =
        "<w:p>${style?.let { "<w:pPr><w:pStyle w:val=\"$it\"/></w:pPr>" }.orEmpty()}<w:r><w:t>${escape(text)}</w:t></w:r></w:p>"

    /** The ids are German, as Word writes them on a German computer. The names are always English. */
    private val styles = "<w:styles $word>" + listOf(
        "berschrift1" to "heading 1", "berschrift2" to "heading 2", "berschrift3" to "heading 3",
        "berschrift4" to "heading 4", "Punkt" to "List Bullet", "Quelltext" to "Code"
    ).joinToString("") { (id, name) -> "<w:style w:styleId=\"$id\"><w:name w:val=\"$name\"/></w:style>" } + "</w:styles>"

    private fun docx(body: String, start: String = ""): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            mapOf(
                "word/document.xml" to "$start<w:document $word><w:body>$body</w:body></w:document>",
                "word/styles.xml" to styles
            ).forEach { (name, text) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(text.toByteArray())
            }
        }
        return output.toByteArray()
    }

    private val h1 = "berschrift1"
    private val h2 = "berschrift2"
    private val h3 = "berschrift3"
    private val h4 = "berschrift4"
    private val li = "Punkt"

    private fun plan(
        file: ByteArray,
        content: ImportedContent = ImportedContent(),
        name: String = "My file.docx",
        now: Long = 1000,
        courseId: String? = null
    ): ImportPlan = ImportRules.plan(
        WordReader.read(file), name, file.contentHashCode().toString(), now, merged(content), content, courseId
    )

    private fun merged(content: ImportedContent): List<Course> = ImportRules.merge(shipped, content)

    private fun List<Course>.concept(text: String) = flatMap { it.concepts }.single { it.syllabus == text }

    /** A document with the whole syllabus of a learning path, as the two master files have it. */
    private fun fullDocument(course: Course) = docx(
        course.modules.joinToString("") { module ->
            p("Module ${module.number}: ${module.title}", h1) + p("Learning objective: ...") +
                module.topics.joinToString("") { topic ->
                    p(topic.title, h3) + topic.concepts.joinToString("") { p(it.syllabus, li) } + p("Workplace angle")
                } + p("Module completion checklist", h2) + p("I can explain it", li)
        }
    )

    @Test
    fun `headings and lists become skills, topics and concepts`() {
        val outline = WordReader.read(
            docx(
                p("Before the first heading", li) + p("How to use this file", h1) + p("Read it", li) +
                    p("1. Docker & more", h1) + p("Images", h3) + p("Layers <and> cache", li) +
                    p("How to write a Dockerfile", h4) + p("Start small.") + p("Use a fixed tag", li) +
                    p("FROM alpine", "Quelltext") + p("  RUN true", "Quelltext") +
                    "<w:tbl><w:tr><w:tc>${p("COPY")}</w:tc><w:tc>${p("Adds files")}</w:tc></w:tr></w:tbl>" +
                    p("Checklist", h2) + p("I can do it", li)
            )
        )
        val section = outline.sections.single()
        assertEquals("1. Docker & more", section.title)
        val (first, second) = section.topics.single().concepts
        assertEquals("Layers <and> cache", first.text)
        assertTrue(first.lesson.isEmpty())
        assertEquals("How to write a Dockerfile", second.text)
        assertEquals(
            listOf(
                TextBlock(BlockKind.PLAIN, "Start small."),
                TextBlock(BlockKind.POINT, "Use a fixed tag"),
                TextBlock(BlockKind.CODE, "FROM alpine\n  RUN true"),
                TextBlock(BlockKind.PLAIN, "COPY  ·  Adds files")
            ),
            second.lesson
        )
    }

    @Test
    fun `files that are no good Word files give a clear error`() {
        assertThrows(DocumentException::class.java) { WordReader.read("hello".toByteArray()) }
        assertThrows(DocumentException::class.java) { WordReader.read(docx("<w:p>")) }
        val whole = docx(p("A", h1))
        assertThrows(DocumentException::class.java) { WordReader.read(whole.copyOf(whole.size / 3)) }
        val hostile = "<!DOCTYPE x [<!ENTITY a \"aaaa\"><!ENTITY b \"&a;&a;\">]>"
        assertThrows(DocumentException::class.java) { WordReader.read(docx("<w:p><w:t>&b;</w:t></w:p>", hostile)) }
    }

    @Test
    fun `the full syllabus of each path adds nothing twice`() {
        shipped.forEach { course ->
            val plan = plan(fullDocument(course))
            assertEquals(listOf(course.title), plan.courses)
            assertEquals(course.concepts.size, plan.unchanged)
            assertFalse(course.id, plan.hasNews)
            assertEquals(0, plan.notInDocument)
            val after = merged(plan.result).single { it.id == course.id }
            assertEquals(course.concepts.map { it.id to it.status }, after.concepts.map { it.id to it.status })
            assertTrue(after.concepts.all { it.source?.documentName == "My file.docx" })
        }
    }

    @Test
    fun `new points become drafts, and the same file changes nothing the second time`() {
        val file = docx(
            p("3. Docker", h1) + p("Container fundamentals", h3) + p("Rootless containers in practice", li) +
                p("Rootless containers in practice", li) + p("Image signing", h3) + p("Sign images with cosign", li)
        )
        val first = plan(file)
        assertEquals(listOf("DevOps Engineering"), first.courses)
        assertEquals(listOf("Rootless containers in practice", "Sign images with cosign"), first.added.map { it.text })

        val courses = merged(first.result)
        assertEquals(ConceptStatus.DRAFT, courses.concept("Rootless containers in practice").status)
        val ids = courses.single { it.id == "devops" }.let { course -> course.concepts.map { it.id } + course.topics.map { it.id } }
        assertEquals(ids.size, ids.toSet().size)
        // Everything that was there keeps its place.
        assertTrue(courses.flatMap { it.concepts }.map { it.progressId }
            .containsAll(shipped.flatMap { it.concepts }.map { it.progressId }))

        val second = plan(file, first.result, now = 2000)
        assertTrue(second.isKnown)
        assertFalse(second.hasNews)
        assertEquals(first.result.concepts, second.result.concepts)
        assertEquals(1, second.result.documents.single().version)
    }

    @Test
    fun `a new version updates a concept without losing its id`() {
        fun file(point: String, lesson: String) = docx(
            p("Docker", h1) + p("Image signing", h3) + p(point, h4) + p(lesson)
        )
        val first = plan(file("Sign container images with cosign keys", "Old text")).result
        val old = merged(first).concept("Sign container images with cosign keys")
        assertEquals(ConceptStatus.IMPORTED, old.status)

        val plan = plan(file("Sign and verify container images with cosign keys", "New text"), first, now = 2000)
        assertTrue(plan.added.isEmpty())
        assertEquals("Sign container images with cosign keys", plan.changed.single().before)
        val new = merged(plan.result).concept("Sign and verify container images with cosign keys")
        assertEquals(old.id, new.id)
        assertEquals("New text", new.text.single().text)
        assertEquals(2, new.source?.revision)
        assertEquals(2000L, new.source?.updatedMs)
        assertEquals(2, plan.result.documents.single().version)

        // A later file that only names the point keeps the lesson.
        val short = docx(p("Docker", h1) + p("Image signing", h3) + p("Sign and verify container images with cosign keys", li))
        val kept = merged(plan(short, plan.result, name = "Other.docx").result)
        assertEquals("New text", kept.concept(new.syllabus).text.single().text)
    }

    @Test
    fun `a lesson from Word fills a draft and never replaces a lesson of the app`() {
        val draft = shipped.flatMap { it.concepts }.first { it.status == ConceptStatus.DRAFT }
        val ready = shipped.flatMap { it.concepts }.first { it.status == ConceptStatus.READY }
        listOf(draft to ConceptStatus.IMPORTED, ready to ConceptStatus.READY).forEach { (concept, status) ->
            val course = shipped.single { it.id == concept.courseId }
            val topic = course.topicOf(concept.id)!!
            val file = docx(p(course.moduleOf(topic).title, h1) + p(topic.title, h3) + p(concept.syllabus, h4) + p("My text"))
            val after = merged(plan(file).result).concept(concept.syllabus)
            assertEquals(concept.id, after.id)
            assertEquals(concept.title, after.title)
            assertEquals(status, after.status)
            assertEquals("My text", after.text.single().text)
        }
        val filled = draft.copy(text = listOf(TextBlock(BlockKind.PLAIN, "My text")))
        assertFalse(LearningRules.isDone(filled, emptySet()))
        assertTrue(LearningRules.isDone(filled, setOf(filled.progressId)))
    }

    @Test
    fun `an unknown module waits for a learning path`() {
        val file = docx(p("Ansible", h1) + p("Playbooks", h3) + p("Write a playbook", li))
        val open = plan(file)
        assertTrue(open.needsCourse)
        assertEquals(listOf("Ansible"), open.newModules)
        assertTrue(open.added.isEmpty())

        val chosen = plan(file, courseId = "devops")
        assertFalse(chosen.needsCourse)
        val course = merged(chosen.result).single { it.id == "devops" }
        assertEquals(13, course.modules.last().number)
        assertEquals("Ansible", course.modules.last().title)
        // The second time it is known, so nobody is asked again.
        assertFalse(plan(file, chosen.result).needsCourse)
    }

    @Test
    fun `removing a file brings back the outline of the app`() {
        val content = plan(docx(p("Docker", h1) + p("Image signing", h3) + p("Sign images", li))).result
        assertEquals(shipped, merged(ImportRules.remove(content, content.documents.single().id)))
    }

    @Test
    fun `imported content survives a restart, and a damaged file is set aside`() {
        val content = plan(docx(p("Docker", h1) + p("Signing", h3) + p("Sign \"all\" images", h4) + p("cosign", "Quelltext"))).result
        assertEquals(content, DocumentJson.decode(DocumentJson.encode(content)))
        val file = File(folder.root, "documents.json")
        val store = DocumentStore(file)
        assertEquals(ImportedContent(), store.read())
        store.write(content)
        assertEquals(content, store.read())
        file.writeText("{")
        assertEquals(ImportedContent(), store.read())
        assertEquals("{", File(folder.root, "documents.json.corrupt").readText())
        assertNull(merged(ImportedContent()).first().concepts.first().source)
    }
}
