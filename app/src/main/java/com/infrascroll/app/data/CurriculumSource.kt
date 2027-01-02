package com.infrascroll.app.data

import android.content.Context
import com.infrascroll.app.model.Curriculum
import com.infrascroll.app.model.Topic

/** Loads the curriculum once and keeps it. Call it from a background thread. */
object CurriculumSource {

    private const val FOLDER = "curriculum"

    @Volatile
    private var loaded: Curriculum? = null

    fun get(context: Context): Curriculum = loaded ?: synchronized(this) {
        loaded ?: read(context).also { loaded = it }
    }

    fun build(topics: List<Topic>): Curriculum {
        val sorted = topics.sortedBy { it.order }
        return Curriculum(sorted, SeedCurriculum.getInitialCards() + sorted.flatMap { it.quiz })
    }

    private fun read(context: Context): Curriculum {
        val assets = context.applicationContext.assets
        return build(
            assets.list(FOLDER).orEmpty().filter { it.endsWith(".json") }.map { name ->
                CurriculumJson.parseTopic(
                    assets.open("$FOLDER/$name").bufferedReader().use { it.readText() }
                )
            }
        )
    }
}
