package com.infrascroll.app.data

import com.infrascroll.app.model.CardType
import com.infrascroll.app.model.Difficulty
import com.infrascroll.app.model.Drill
import com.infrascroll.app.model.InterviewPillar
import com.infrascroll.app.model.InterviewQuestion
import com.infrascroll.app.model.Lab
import com.infrascroll.app.model.LabStep
import com.infrascroll.app.model.LearningCard
import com.infrascroll.app.model.LearningPath
import com.infrascroll.app.model.Lesson
import com.infrascroll.app.model.LessonSection
import com.infrascroll.app.model.Level
import com.infrascroll.app.model.Mission
import com.infrascroll.app.model.PathPhase
import com.infrascroll.app.model.PathTask
import com.infrascroll.app.model.PathWeek
import com.infrascroll.app.model.Project
import com.infrascroll.app.model.Resource
import com.infrascroll.app.model.Scenario
import com.infrascroll.app.model.SubjectTrack
import com.infrascroll.app.model.Topic
import org.json.JSONArray
import org.json.JSONObject

/** Reads the topic files and the roadmaps. A missing field or an unknown value fails, so the unit tests catch it. */
object CurriculumJson {

    fun parseTopic(text: String): Topic {
        val root = JSONObject(text)
        return Topic(
            id = root.getString("id"),
            order = root.getInt("order"),
            title = root.getString("title"),
            tagline = root.getString("tagline"),
            subjects = root.getJSONArray("subjects").strings().map(SubjectTrack::valueOf).toSet(),
            lessons = root.objects("lessons", ::lesson),
            labs = root.objects("labs", ::lab),
            drills = root.objects("drills") {
                Drill(
                    id = it.getString("id"),
                    task = it.getString("task"),
                    answers = it.getJSONArray("answers").strings(),
                    hint = it.getString("hint"),
                    why = it.getString("why")
                )
            },
            scenarios = root.objects("scenarios", ::scenario),
            interview = root.objects("interview") {
                InterviewQuestion(
                    id = it.getString("id"),
                    level = Level.valueOf(it.getString("level")),
                    question = it.getString("question"),
                    answer = it.getString("answer")
                )
            },
            resources = root.objects("resources") {
                Resource(it.getString("title"), it.getString("url"), it.getString("note"))
            },
            quiz = root.objects("quiz", ::card)
        )
    }

    fun parsePaths(text: String): List<LearningPath> = JSONObject(text).objects("roadmaps", ::path)

    private fun path(json: JSONObject): LearningPath {
        var number = 0
        return LearningPath(
            id = json.getString("id"),
            title = json.getString("title"),
            duration = json.getString("duration"),
            audience = json.getString("audience"),
            styleTopic = json.getString("styleTopic"),
            rules = json.getJSONArray("rules").strings(),
            phases = json.objects("phases") { phase ->
                PathPhase(
                    title = phase.getString("title"),
                    result = phase.getString("result"),
                    weeks = phase.objects("weeks") { week(it, ++number) }
                )
            }
        )
    }

    private fun week(json: JSONObject, number: Int) = PathWeek(
        number = number,
        label = json.optionalString("label") ?: "Week $number",
        title = json.getString("title"),
        goal = json.getString("goal"),
        items = json.getJSONArray("items").strings(),
        tasks = json.objects("tasks") { PathTask(it.getString("id"), it.getString("text")) },
        missions = json.objects("missions") {
            Mission(it.getString("id"), it.getString("title"), Level.valueOf(it.getString("level")))
        },
        project = if (json.has("project")) project(json.getJSONObject("project")) else null,
        gate = json.optionalString("gate")
    )

    private fun project(json: JSONObject) = Project(
        id = json.getString("id"),
        title = json.getString("title"),
        goal = json.getString("goal"),
        steps = json.getJSONArray("steps").strings(),
        done = json.getString("done"),
        say = json.getString("say")
    )

    private fun lesson(json: JSONObject) = Lesson(
        id = json.getString("id"),
        level = Level.valueOf(json.getString("level")),
        module = json.getString("module"),
        minutes = json.getInt("minutes"),
        title = json.getString("title"),
        sections = json.objects("sections") {
            LessonSection(it.getString("heading"), it.getString("body"), it.optionalString("code"))
        },
        takeaways = json.getJSONArray("takeaways").strings()
    )

    private fun lab(json: JSONObject) = Lab(
        id = json.getString("id"),
        level = Level.valueOf(json.getString("level")),
        minutes = json.getInt("minutes"),
        title = json.getString("title"),
        goal = json.getString("goal"),
        needs = json.getString("needs"),
        cost = json.getString("cost"),
        steps = json.objects("steps", ::step),
        challenge = json.getString("challenge")
    )

    private fun scenario(json: JSONObject) = Scenario(
        id = json.getString("id"),
        level = Level.valueOf(json.getString("level")),
        title = json.getString("title"),
        situation = json.getString("situation"),
        steps = json.objects("steps", ::step),
        rootCause = json.getString("rootCause"),
        fix = json.getString("fix"),
        prevention = json.getString("prevention"),
        interviewAnswer = json.getString("interviewAnswer")
    )

    private fun step(json: JSONObject) =
        LabStep(json.getString("text"), json.optionalString("command"), json.optionalString("expect"))

    private fun card(json: JSONObject) = LearningCard(
        id = json.getString("id"),
        subject = SubjectTrack.valueOf(json.getString("subject")),
        type = CardType.valueOf(json.getString("type")),
        difficulty = Difficulty.valueOf(json.getString("difficulty")),
        pillar = InterviewPillar.valueOf(json.getString("pillar")),
        hookTitle = json.getString("title"),
        contextScenario = json.getString("scenario"),
        codeSnippet = json.optionalString("code"),
        options = json.getJSONArray("options").strings(),
        correctOptionIndex = json.getInt("correct"),
        seniorResolution = json.getString("why"),
        interviewerNote = json.getString("checks")
    )

    private fun JSONObject.optionalString(key: String): String? = if (has(key)) getString(key) else null

    private fun JSONArray.strings(): List<String> = (0 until length()).map { getString(it) }

    private fun <T> JSONObject.objects(key: String, read: (JSONObject) -> T): List<T> {
        val array = getJSONArray(key)
        return (0 until array.length()).map { read(array.getJSONObject(it)) }
    }
}
