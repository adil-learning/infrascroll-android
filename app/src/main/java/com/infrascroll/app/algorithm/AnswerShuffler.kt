package com.infrascroll.app.algorithm

import com.infrascroll.app.model.LearningCard
import kotlin.random.Random

/** Mixes up the answer options so the right answer can't be guessed from its position. */
object AnswerShuffler {
    fun shuffle(card: LearningCard, random: Random = Random.Default): LearningCard {
        if (card.options.size < 2) return card
        val newOrder = card.options.indices.shuffled(random)
        return card.copy(
            options = newOrder.map { card.options[it] },
            correctOptionIndex = newOrder.indexOf(card.correctOptionIndex)
        )
    }
}
