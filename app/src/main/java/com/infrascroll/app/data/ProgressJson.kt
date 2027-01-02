package com.infrascroll.app.data

import com.infrascroll.app.model.CardProgress
import com.infrascroll.app.model.DailyActivity
import com.infrascroll.app.model.UserProgress
import org.json.JSONArray
import org.json.JSONObject

/** Turns saved progress into JSON text and back. */
object ProgressJson {

    private const val VERSION = 1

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
            // Progress saved before lessons existed has no "completed" list.
            completed = root.optJSONArray("completed")
                ?.let { list -> (0 until list.length()).map { list.getString(it) }.toSet() }
                .orEmpty(),
            pathId = if (root.has("path")) root.getString("path") else null
        )
    }
}
