package com.infrascroll.app.data

import com.infrascroll.app.model.Concept
import com.infrascroll.app.model.ConceptCase
import com.infrascroll.app.model.ConceptLesson
import com.infrascroll.app.model.Course
import com.infrascroll.app.model.CourseModule
import com.infrascroll.app.model.CourseTopic
import com.infrascroll.app.model.PortalLab
import com.infrascroll.app.model.Question
import com.infrascroll.app.model.Term
import com.infrascroll.app.model.TopicCase
import com.infrascroll.app.model.TopicLessons
import com.infrascroll.app.model.Trouble
import org.json.JSONArray
import org.json.JSONObject

/** Reads the courses. A missing field fails, so the unit tests catch it. */
object CourseJson {

    /** Reads course.json: everything except the lessons themselves. */
    fun parseOutline(text: String): Course {
        val root = JSONObject(text)
        val id = root.getString("id")
        return Course(
            id = id,
            title = root.getString("title"),
            skills = root.getString("skills"),
            checked = root.getString("checked"),
            modules = root.getJSONArray("modules").objects { module ->
                CourseModule(
                    number = module.getInt("number"),
                    title = module.getString("title"),
                    weight = module.getString("weight"),
                    goal = module.getString("goal"),
                    checklist = module.getJSONArray("checklist").strings(),
                    topics = module.getJSONArray("topics").objects { topic(it, id) }
                )
            }
        )
    }

    private fun topic(json: JSONObject, courseId: String): CourseTopic {
        val points = json.getJSONArray("bullets").strings()
        val topic = CourseTopic(
            id = if (json.has("id")) json.getString("id") else null,
            title = json.getString("title"),
            angle = json.getString("angle"),
            points = points,
            courseId = courseId
        )
        if (topic.id == null) return topic
        // The concepts stand in the same order as the points of the syllabus.
        return topic.copy(
            concepts = json.getJSONArray("concepts").objects { it }.mapIndexed { index, concept ->
                Concept(
                    id = concept.getString("id"),
                    title = concept.getString("title"),
                    syllabus = points[index],
                    minutes = concept.getInt("minutes"),
                    courseId = courseId
                )
            }
        )
    }

    /** Reads the file of one topic, for example entra.json. */
    fun parseLessons(text: String): TopicLessons {
        val root = JSONObject(text)
        return TopicLessons(
            lessons = root.getJSONArray("concepts").objects(::lesson),
            case = root.getJSONObject("case").let {
                TopicCase(
                    title = it.getString("title"),
                    situation = it.getString("situation"),
                    tasks = it.getJSONArray("tasks").strings(),
                    solution = it.getJSONArray("solution").strings()
                )
            }
        )
    }

    private fun lesson(json: JSONObject) = ConceptLesson(
        conceptId = json.getString("id"),
        simple = json.getString("simple"),
        why = json.getString("why"),
        diagram = json.getString("diagram"),
        terms = json.getJSONArray("terms").objects { Term(it.getString("term"), it.getString("meaning")) },
        how = json.getJSONArray("how").strings(),
        compare = if (json.has("compare")) {
            json.getJSONArray("compare").let { rows -> (0 until rows.length()).map { rows.getJSONArray(it).strings() } }
        } else {
            emptyList()
        },
        security = json.getString("security"),
        lab = json.getJSONObject("lab").let {
            PortalLab(
                needs = it.getString("needs"),
                cost = it.getString("cost"),
                steps = it.getJSONArray("steps").strings(),
                result = it.getString("result"),
                cleanup = it.getString("cleanup")
            )
        },
        powershell = json.getString("powershell"),
        cli = json.getString("cli"),
        trouble = json.getJSONArray("trouble").objects {
            Trouble(it.getString("symptom"), it.getString("cause"), it.getString("check"), it.getString("fix"))
        },
        case = json.getJSONObject("case").let {
            ConceptCase(it.getString("need"), it.getString("design"), it.getString("reasoning"))
        },
        exam = json.getJSONArray("exam").strings(),
        quiz = json.getJSONArray("quiz").objects {
            Question(
                question = it.getString("question"),
                options = it.getJSONArray("options").strings(),
                correct = it.getInt("correct"),
                why = it.getString("why")
            )
        },
        recap = json.getJSONArray("recap").strings()
    )

    private fun JSONArray.strings(): List<String> = (0 until length()).map { getString(it) }

    private fun <T> JSONArray.objects(read: (JSONObject) -> T): List<T> =
        (0 until length()).map { read(getJSONObject(it)) }
}
