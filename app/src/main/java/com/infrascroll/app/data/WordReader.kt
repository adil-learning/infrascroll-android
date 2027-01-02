package com.infrascroll.app.data

import com.infrascroll.app.model.BlockKind
import com.infrascroll.app.model.DocumentConcept
import com.infrascroll.app.model.DocumentOutline
import com.infrascroll.app.model.DocumentSection
import com.infrascroll.app.model.DocumentTopic
import com.infrascroll.app.model.TextBlock
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.zip.ZipInputStream
import javax.xml.parsers.ParserConfigurationException
import javax.xml.parsers.SAXParserFactory
import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.SAXException
import org.xml.sax.ext.DefaultHandler2

/** The file can't be imported. The message is for the learner. */
class DocumentException(message: String, cause: Throwable? = null) : IOException(message, cause)

/**
 * Reads the syllabus from a .docx file, without internet and without an extra library.
 * Heading 1 is a skill or module, Heading 3 a topic, and each list item below it a concept.
 * A Heading 4 is a concept too, and the text below it is its lesson.
 */
object WordReader {

    /** Far more than a text needs. It stops a broken or hostile file from filling the memory. */
    private const val MAX_BYTES = 20_000_000

    private const val DOCUMENT = "word/document.xml"
    private const val STYLES = "word/styles.xml"

    fun read(file: ByteArray): DocumentOutline {
        val parts = try {
            unpack(file)
        } catch (e: IOException) {
            throw e as? DocumentException ?: DocumentException("This Word file is damaged.", e)
        }
        val text = parts[DOCUMENT] ?: throw DocumentException("This is not a Word file of the type .docx.")
        try {
            val styles = StyleHandler().also { handler -> parts[STYLES]?.let { parse(it, handler) } }
            val body = BodyHandler(styles.names).also { parse(text, it) }
            return outline(body.paragraphs)
        } catch (e: SAXException) {
            throw DocumentException("This Word file is damaged.", e)
        } catch (e: ParserConfigurationException) {
            throw DocumentException("This phone can't read Word files.", e)
        }
    }

    private fun unpack(file: ByteArray): Map<String, ByteArray> {
        val parts = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(file)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name == DOCUMENT || entry.name == STYLES) parts[entry.name] = readLimited(zip)
            }
        }
        return parts
    }

    private fun readLimited(zip: ZipInputStream): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(16_384)
        while (true) {
            val count = zip.read(buffer)
            if (count < 0) return output.toByteArray()
            output.write(buffer, 0, count)
            if (output.size() > MAX_BYTES) throw DocumentException("This Word file is too large.")
        }
    }

    private fun parse(xml: ByteArray, handler: DefaultHandler2) {
        val reader = SAXParserFactory.newInstance().apply { isNamespaceAware = true }.newSAXParser().xmlReader
        reader.contentHandler = handler
        reader.errorHandler = handler
        reader.setProperty("http://xml.org/sax/properties/lexical-handler", handler)
        reader.parse(InputSource(ByteArrayInputStream(xml)))
    }

    private fun outline(paragraphs: List<Paragraph>): DocumentOutline {
        val sections = mutableListOf<Section>()
        var topic: Topic? = null
        // The lesson of the last Heading 4, which takes the text that follows.
        var lesson: MutableList<TextBlock>? = null
        paragraphs.forEach { paragraph ->
            when (paragraph.heading) {
                1 -> {
                    sections += Section(paragraph.text)
                    topic = null
                    lesson = null
                }
                2 -> {
                    topic = null
                    lesson = null
                }
                3 -> {
                    topic = sections.lastOrNull()?.let { section ->
                        Topic(paragraph.text).also { section.topics += it }
                    }
                    lesson = null
                }
                4 -> lesson = topic?.let { open ->
                    mutableListOf<TextBlock>().also { open.concepts += paragraph.text to it }
                }
                else -> {
                    val blocks = lesson
                    if (blocks != null) {
                        blocks.append(paragraph)
                    } else if (paragraph.kind == BlockKind.POINT) {
                        topic?.let { it.concepts += paragraph.text to mutableListOf() }
                    }
                }
            }
        }
        return DocumentOutline(
            sections.map { section ->
                DocumentSection(
                    section.title,
                    section.topics.filter { it.concepts.isNotEmpty() }.map { open ->
                        DocumentTopic(open.title, open.concepts.map { (text, blocks) -> DocumentConcept(text, blocks) })
                    }
                )
            }.filter { it.topics.isNotEmpty() }
        )
    }

    /** Word saves each line of code as its own paragraph, so they are joined again. */
    private fun MutableList<TextBlock>.append(paragraph: Paragraph) {
        val last = lastOrNull()
        if (paragraph.kind == BlockKind.CODE && last?.kind == BlockKind.CODE) {
            this[lastIndex] = last.copy(text = last.text + "\n" + paragraph.text)
        } else {
            add(TextBlock(paragraph.kind, paragraph.text))
        }
    }

    private class Section(val title: String, val topics: MutableList<Topic> = mutableListOf())

    private class Topic(
        val title: String,
        val concepts: MutableList<Pair<String, MutableList<TextBlock>>> = mutableListOf()
    )

    private class Paragraph(val heading: Int?, val kind: BlockKind, val text: String)

    private abstract class WordHandler : DefaultHandler2() {
        /** A Word file never has one. It could hide an entity that grows without end. */
        override fun startDTD(name: String?, publicId: String?, systemId: String?) {
            throw SAXException("A DTD is not allowed")
        }

        protected fun Attributes.named(name: String): String? =
            (0 until length).firstOrNull { getLocalName(it) == name }?.let(::getValue)

        /** Drawings use the same short names for other things. */
        protected fun isWord(uri: String) = "wordprocessingml" in uri
    }

    /** The name of each style. Ids are translated in some languages, but names are not. */
    private class StyleHandler : WordHandler() {
        val names = mutableMapOf<String, String>()
        private var id: String? = null

        override fun startElement(uri: String, localName: String, qName: String, attributes: Attributes) {
            if (!isWord(uri)) return
            if (localName == "style") id = attributes.named("styleId")
            val style = id
            val name = attributes.named("val")
            if (localName == "name" && style != null && name != null) names[style] = name.lowercase()
        }
    }

    private class BodyHandler(private val styles: Map<String, String>) : WordHandler() {
        val paragraphs = mutableListOf<Paragraph>()
        private val text = StringBuilder()
        private val cells = mutableListOf<String>()
        private var style = ""
        private var isNumbered = false
        private var isText = false
        private var tables = 0
        // Word repeats the text of a drawing in here for old versions.
        private var skipped = 0

        override fun startElement(uri: String, localName: String, qName: String, attributes: Attributes) {
            if (localName == "Fallback") skipped++
            if (skipped > 0 || !isWord(uri)) return
            when (localName) {
                "tbl" -> tables++
                "tc" -> if (tables == 1) text.clear()
                "p" -> {
                    if (tables == 0) text.clear() else if (text.isNotBlank()) text.append(' ')
                    style = ""
                    isNumbered = false
                }
                "pStyle" -> style = attributes.named("val").orEmpty().let { styles[it] ?: it.lowercase() }
                "numPr" -> isNumbered = true
                "t" -> isText = true
                "tab" -> text.append(' ')
                "br" -> text.append('\n')
            }
        }

        override fun characters(characters: CharArray, start: Int, length: Int) {
            if (isText) text.append(characters, start, length)
        }

        override fun endElement(uri: String, localName: String, qName: String) {
            if (localName == "Fallback") skipped--
            if (skipped > 0 || !isWord(uri)) return
            when (localName) {
                "t" -> isText = false
                "p" -> if (tables == 0) addParagraph()
                "tc" -> if (tables == 1) cells += text.toString().trim()
                "tr" -> if (tables == 1) {
                    add(null, BlockKind.PLAIN, cells.filter { it.isNotEmpty() }.joinToString("  ·  "))
                    cells.clear()
                }
                "tbl" -> tables--
            }
        }

        private fun addParagraph() {
            val kind = when {
                "code" in style || "preformatted" in style -> BlockKind.CODE
                isNumbered || style.startsWith("list") -> BlockKind.POINT
                else -> BlockKind.PLAIN
            }
            add(HEADING.matchEntire(style)?.groupValues?.get(1)?.toInt(), kind, text.toString())
        }

        private fun add(heading: Int?, kind: BlockKind, text: String) {
            // Spaces at the start of a line matter in code.
            val clean = if (kind == BlockKind.CODE) text.trimEnd() else text.trim()
            if (clean.isNotBlank()) paragraphs += Paragraph(heading, kind, clean)
        }

        private companion object {
            val HEADING = Regex("heading ?([1-4])")
        }
    }
}
