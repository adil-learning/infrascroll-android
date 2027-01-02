package com.infrascroll.app.data

import com.infrascroll.app.model.Attempt
import com.infrascroll.app.model.CardProgress
import com.infrascroll.app.model.DailyActivity
import com.infrascroll.app.model.Note
import com.infrascroll.app.model.ReadPosition
import com.infrascroll.app.model.UserProgress
import org.json.JSONArray
import org.json.JSONObject

/** Turns saved progress into JSON text and back. */
object ProgressJson {

    /**
     * Version 1 had cards, activity, completed and path.
     * Version 2 added notes, bookmarks, lastRead and attempts.
     */
    const val VERSION = 2

    fun versionOf(text: String): Int = JSONObject(text).optInt("version", 1)

    fun encode(progress: UserProgress): String {
        val cards = JSONObject()
        progress.cards.forEach { (id, card) ->
            cards.put(
                id,
                JSONObject()
                    .put("mastery", card.masteryScore.toDouble())
                    .put("seen", card.timesSeen)
                    .put("wrong", card.timesWrong)
                    .put("dwellMs", card.totalDwellMs)
                    .put("lastReviewedMs", card.lastReviewedEpochMs)
                    .put("bookmarked", card.isBookmarked)
            )
        }
        val activity = JSONObject()
        progress.activity.forEach { (date, day) ->
            activity.put(
                date,
                JSONObject()
                    .put("cards", day.cardsCompleted)
                    .put("scenarios", day.scenariosSolved)
                    .put("xp", day.xpEarned)
                    .put("lessons", day.lessonsCompleted)
            )
        }
        return JSONObject()
            .put("version", VERSION)
            .put("cards", cards)
            .put("activity", activity)
            .put("completed", JSONArray(progress.completed.sorted()))
            .putOpt("path", progress.pathId)
            .put("notes", progress.notes.toJson { JSONObject().put("text", it.text).put("editedMs", it.editedMs) })
            .put("bookmarks", JSONArray(progress.bookmarks.sorted()))
            .put(
                "lastRead",
                progress.lastRead.toJson {
                    JSONObject().put("tab", it.tab).put("scroll", it.scroll).put("readMs", it.readMs)
                }
            )
            .put("attempts", progress.attempts.toJson { list -> JSONArray(list.map(::encodeAttempt)) })
            .toString()
    }

    /** Throws [org.json.JSONException] when the text isn't valid progress data. */
    fun decode(text: String): UserProgress {
        val root = JSONObject(text)
        val cards = root.getJSONObject("cards")
        val activity = root.getJSONObject("activity")
        return UserProgress(
            cards = cards.keys().asSequence().associateWith { id ->
                val card = cards.getJSONObject(id)
                CardProgress(
                    masteryScore = card.getDouble("mastery").toFloat(),
                    timesSeen = card.getInt("seen"),
                    timesWrong = card.getInt("wrong"),
                    totalDwellMs = card.getLong("dwellMs"),
                    lastReviewedEpochMs = card.getLong("lastReviewedMs"),
                    isBookmarked = card.getBoolean("bookmarked")
                )
            },
            activity = activity.keys().asSequence().associateWith { date ->
                val day = activity.getJSONObject(date)
                DailyActivity(
                    dateIso = date,
                    cardsCompleted = day.getInt("cards"),
                    scenariosSolved = day.getInt("scenarios"),
                    xpEarned = day.getInt("xp"),
                    lessonsCompleted = day.optInt("lessons")
                )
            },
            // Older files miss the newer fields, which then start empty.
            completed = root.strings("completed"),
            pathId = if (root.has("path")) root.getString("path") else null,
            notes = root.entries("notes") { all, id ->
                all.getJSONObject(id).let { Note(it.getString("text"), it.getLong("editedMs")) }
            },
            bookmarks = root.strings("bookmarks"),
            lastRead = root.entries("lastRead") { all, id ->
                all.getJSONObject(id).let { ReadPosition(it.getInt("tab"), it.getInt("scroll"), it.getLong("readMs")) }
            },
            attempts = root.entries("attempts") { all, id ->
                all.getJSONArray(id).let { list -> (0 until list.length()).map { decodeAttempt(list.getJSONObject(it)) } }
            }
        )
    }

    private fun encodeAttempt(attempt: Attempt) = JSONObject()
        .put("atMs", attempt.atMs)
        .put("score", attempt.score)
        .put("answer", attempt.answer)
        .put("areas", attempt.areas.toJson { it })

    private fun decodeAttempt(json: JSONObject) = Attempt(
        atMs = json.getLong("atMs"),
        score = json.getInt("score"),
        answer = json.getString("answer"),
        areas = json.entries("areas") { all, area -> all.getInt(area) }
    )

    private fun <T> Map<String, T>.toJson(write: (T) -> Any): JSONObject =
        JSONObject().also { json -> forEach { (key, value) -> json.put(key, write(value)) } }

    private fun <T> JSONObject.entries(name: String, read: (JSONObject, String) -> T): Map<String, T> =
        optJSONObject(name)?.let { all -> all.keys().asSequence().associateWith { read(all, it) } }.orEmpty()

    private fun JSONObject.strings(name: String): Set<String> =
        optJSONArray(name)?.let { list -> (0 until list.length()).map { list.getString(it) }.toSet() }.orEmpty()
}
