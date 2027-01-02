package com.infrascroll.app.algorithm

import com.infrascroll.app.model.Concept
import com.infrascroll.app.model.ConceptSource
import com.infrascroll.app.model.Course
import com.infrascroll.app.model.CourseModule
import com.infrascroll.app.model.CourseTopic
import com.infrascroll.app.model.DocumentConcept
import com.infrascroll.app.model.DocumentOutline
import com.infrascroll.app.model.DocumentSection
import com.infrascroll.app.model.DocumentTopic
import com.infrascroll.app.model.ImportChange
import com.infrascroll.app.model.ImportPlan
import com.infrascroll.app.model.ImportedConcept
import com.infrascroll.app.model.ImportedContent
import com.infrascroll.app.model.SourceDocument

/** Finds out what a document adds to the learning paths, so that nothing appears twice. */
object ImportRules {

    /** Share of common words from which two points count as the same one with a new wording. */
    private const val SIMILAR = 0.7f

    private val numbering = Regex("^((module|skill|part|chapter)\\s+)?\\d+(\\.\\d+)*\\s*[.:)]\\s*", RegexOption.IGNORE_CASE)
    private val word = Regex("[\\p{L}\\p{N}]+")

    /** Short words that say nothing about the subject of a point. */
    private val fillers = setOf("a", "an", "the", "of", "in", "on", "for", "to", "with", "or", "versus", "vs")

    /**
     * Compares a document with [courses], which already contain [content].
     * [courseId] is the choice of the learner for modules that no path has yet.
     */
    fun plan(
        outline: DocumentOutline,
        name: String,
        hash: String,
        nowMs: Long,
        courses: List<Course>,
        content: ImportedContent,
        courseId: String? = null
    ): ImportPlan {
        val known = content.documents.find { key(it.name) == key(name) }
            ?: content.documents.find { it.hash == hash }
        val document = SourceDocument(
            id = known?.id ?: "document-${nextNumber(content)}",
            name = name,
            hash = hash,
            version = if (known == null) 1 else if (known.hash == hash) known.version else known.version + 1,
            importedMs = nowMs
        )
        val places = outline.sections.map { it to findModule(it, courses) }
        val home = courses.find { it.id == courseId }
            ?: places.mapNotNull { it.second?.first }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
        val builder = Builder(document, content, nowMs)
        places.forEach { (section, place) ->
            val course = place?.first ?: home
            if (course != null) builder.add(section, course, place?.second)
        }
        val newModules = places.filter { it.second == null }.map { clean(it.first.title) }
        return ImportPlan(
            documentName = name,
            isKnown = known?.hash == hash,
            courses = builder.courses.map { it.title },
            newModules = newModules,
            needsCourse = newModules.isNotEmpty() && home == null,
            added = builder.added,
            changed = builder.changed,
            unchanged = builder.unchanged,
            notInDocument = builder.notInDocument,
            result = ImportedContent(
                documents = content.documents.filter { it.id != document.id } + document,
                concepts = builder.entries.values.toList()
            )
        )
    }

    /** Takes back what the document added. Notes and progress are kept elsewhere and stay. */
    fun remove(content: ImportedContent, documentId: String) = ImportedContent(
        documents = content.documents.filter { it.id != documentId },
        concepts = content.concepts.filter { it.documentId != documentId }
    )

    /** Lays the imported content over the outlines of the app. */
    fun merge(courses: List<Course>, content: ImportedContent): List<Course> {
        if (content.concepts.isEmpty()) return courses
        val names = content.documents.associate { it.id to it.name }
        val byCourse = content.concepts.groupBy { it.courseId }
        return courses.map { course ->
            byCourse[course.id].orEmpty().groupBy { key(it.moduleTitle) }.values.fold(course) { current, entries ->
                val title = entries.first().moduleTitle
                val module = current.modules.find { key(it.title) == key(title) }
                    ?: CourseModule(
                        number = (current.modules.maxOfOrNull { it.number } ?: 0) + 1,
                        title = title,
                        topicId = null,
                        weight = "",
                        goal = "",
                        checklist = emptyList(),
                        topics = emptyList()
                    )
                val merged = module.copy(topics = mergeTopics(module.topics, entries, names))
                current.copy(
                    modules = current.modules.filter { it.number != module.number }.plus(merged).sortedBy { it.number }
                )
            }
        }
    }

    private fun mergeTopics(
        topics: List<CourseTopic>,
        entries: List<ImportedConcept>,
        names: Map<String, String>
    ): List<CourseTopic> = entries.groupBy { it.topicId }.values.fold(topics) { current, group ->
        val first = group.first()
        val position = current.indexOfFirst { it.id == first.topicId }.takeIf { it >= 0 }
            ?: current.indexOfFirst { key(it.title) == key(first.topicTitle) }
        val topic = current.getOrNull(position)
            ?: CourseTopic(first.topicId, first.topicTitle, "", emptyList(), first.courseId)
        val merged = topic.copy(concepts = mergeConcepts(topic.concepts, group, names))
        if (position < 0) current + merged else current.toMutableList().also { it[position] = merged }
    }

    private fun mergeConcepts(
        concepts: List<Concept>,
        entries: List<ImportedConcept>,
        names: Map<String, String>
    ): List<Concept> {
        val merged = concepts.toMutableList()
        entries.forEach { entry ->
            val source = ConceptSource(names[entry.documentId].orEmpty(), entry.revision, entry.updatedMs)
            val position = merged.indexOfFirst { it.id == entry.id }.takeIf { it >= 0 }
                ?: merged.indexOfFirst { entry.syllabus.isNotEmpty() && key(it.syllabus) == key(entry.syllabus) }
            val old = merged.getOrNull(position)
            if (old != null) {
                val syllabus = entry.syllabus.ifEmpty { old.syllabus }
                merged[position] = old.copy(
                    // A concept with its own title keeps it.
                    title = if (old.title == old.syllabus) syllabus else old.title,
                    syllabus = syllabus,
                    text = entry.lesson,
                    source = source
                )
            } else if (entry.syllabus.isNotEmpty()) {
                merged += Concept(
                    id = entry.id,
                    title = entry.syllabus,
                    syllabus = entry.syllabus,
                    minutes = null,
                    covers = emptyList(),
                    related = emptyList(),
                    courseId = entry.courseId,
                    text = entry.lesson,
                    source = source
                )
            }
        }
        return merged
    }

    private class Builder(
        private val document: SourceDocument,
        content: ImportedContent,
        private val nowMs: Long
    ) {
        val entries = content.concepts.associateBy { it.courseId to it.id }.toMutableMap()
        val courses = linkedSetOf<Course>()
        val added = mutableListOf<ImportChange>()
        val changed = mutableListOf<ImportChange>()
        var unchanged = 0
        var notInDocument = 0
        private val usedIds = mutableMapOf<String, MutableSet<String>>()

        fun add(section: DocumentSection, course: Course, module: CourseModule?) {
            courses += course
            val moduleTitle = module?.title ?: clean(section.title)
            val open = module?.topics.orEmpty().toMutableList()
            val places = mutableMapOf<DocumentTopic, CourseTopic>()
            val topics = section.topics.groupBy { key(it.title) }.values
                .map { same -> DocumentTopic(clean(same.first().title), same.flatMap { it.concepts }) }
            // Topics with the same title go first, so a renamed one can't take their place.
            topics.forEach { topic ->
                open.find { key(it.title) == key(topic.title) }?.let {
                    places[topic] = it
                    open -= it
                }
            }
            topics.filter { it !in places }.forEach { topic ->
                val keys = topic.concepts.map { key(it.text) }.toSet()
                open.maxByOrNull { it.common(keys) }?.takeIf { it.common(keys) * 2 > keys.size }?.let {
                    places[topic] = it
                    open -= it
                }
            }
            topics.forEach { topic -> addTopic(topic, course, moduleTitle, places[topic]) }
            notInDocument += open.sumOf { it.concepts.size }
        }

        private fun CourseTopic.common(keys: Set<String>) = concepts.count { key(it.syllabus) in keys }

        private fun addTopic(topic: DocumentTopic, course: Course, moduleTitle: String, place: CourseTopic?) {
            val topicId = place?.id ?: newId(course, topic.title)
            val title = place?.title ?: topic.title
            // The same point twice in one topic is one concept. The one with a lesson wins.
            val points = topic.concepts.groupBy { key(it.text) }.values
                .map { same -> same.find { it.lesson.isNotEmpty() } ?: same.first() }
            val matches = match(points, place?.concepts.orEmpty())
            notInDocument += place?.concepts.orEmpty().size - matches.size
            points.forEach { point ->
                val old = matches[point]
                val id = old?.id ?: newId(course, point.text)
                val before = entries[course.id to id]
                val isReworded = old != null && key(old.syllabus) != key(point.text) && key(old.title) != key(point.text)
                val hasNewLesson = point.lesson.isNotEmpty() && point.lesson != old?.text
                val isChanged = isReworded || hasNewLesson
                when {
                    old == null -> added += ImportChange(title, clean(point.text))
                    isChanged -> changed +=
                        ImportChange(title, clean(point.text), old.syllabus.takeIf { isReworded })
                    else -> unchanged++
                }
                if (before != null && !isChanged) return@forEach
                entries[course.id to id] = ImportedConcept(
                    courseId = course.id,
                    moduleTitle = moduleTitle,
                    topicId = topicId,
                    topicTitle = title,
                    id = id,
                    syllabus = if (old == null || isReworded) clean(point.text) else before?.syllabus.orEmpty(),
                    // A document that only names the point must not delete its lesson.
                    lesson = point.lesson.ifEmpty { old?.text.orEmpty() },
                    documentId = document.id,
                    revision = (before?.revision ?: 0) + 1,
                    updatedMs = nowMs
                )
            }
        }

        /** Equal points first. Then the closest wording among those that are left. */
        private fun match(points: List<DocumentConcept>, concepts: List<Concept>): Map<DocumentConcept, Concept> {
            val open = concepts.toMutableList()
            val matches = mutableMapOf<DocumentConcept, Concept>()
            fun take(point: DocumentConcept, concept: Concept) {
                matches[point] = concept
                open -= concept
            }
            points.forEach { point ->
                val wanted = key(point.text)
                open.find { key(it.syllabus) == wanted || key(it.title) == wanted }?.let { take(point, it) }
            }
            points.filter { it !in matches }
                .flatMap { point -> open.map { Triple(point, it, similarity(point.text, it.syllabus)) } }
                .filter { it.third >= SIMILAR }
                .sortedByDescending { it.third }
                .forEach { (point, concept, _) -> if (point !in matches && concept in open) take(point, concept) }
            return matches
        }

        private fun newId(course: Course, text: String): String {
            val used = usedIds.getOrPut(course.id) {
                (course.concepts.map { it.id } + course.topics.map { it.id }).toMutableSet()
            }
            val words = words(text).filter { it !in fillers }.take(5).joinToString("-").ifEmpty { "point" }
            // The prefix keeps them apart from ids that the app may ship later.
            return generateSequence(1) { it + 1 }
                .map { if (it == 1) "doc-$words" else "doc-$words-$it" }
                .first(used::add)
        }
    }

    /** By title, or else by its topics. */
    private fun findModule(section: DocumentSection, courses: List<Course>): Pair<Course, CourseModule>? {
        val modules = courses.flatMap { course -> course.modules.map { course to it } }
        // "13. Get Hired — Career and Interview Readiness" has the title in its second half.
        val titles = (listOf(section.title) + section.title.split(" — ", " – ")).map(::key)
        val topics = section.topics.map { key(it.title) }.toSet()
        fun common(module: CourseModule) = module.topics.count { key(it.title) in topics }
        return modules.find { key(it.second.title) in titles }
            ?: modules.maxByOrNull { common(it.second) }?.takeIf { common(it.second) * 2 > topics.size }
    }

    private fun nextNumber(content: ImportedContent) =
        (content.documents.maxOfOrNull { it.id.substringAfterLast('-').toIntOrNull() ?: 0 } ?: 0) + 1

    private fun similarity(one: String, other: String): Float {
        val first = words(one).toSet() - fillers
        val second = words(other).toSet() - fillers
        val all = (first + second).size
        return if (all == 0) 0f else (first intersect second).size / all.toFloat()
    }

    private fun clean(text: String) = text.trim().replaceFirst(numbering, "").ifEmpty { text.trim() }

    /** Numbers in front, capital letters, signs and the word "and" make no difference. */
    private fun key(text: String) = words(text).joinToString(" ").ifEmpty { text.trim() }

    private fun words(text: String) =
        word.findAll(clean(text).lowercase()).map { it.value }.filter { it != "and" }.toList()
}
