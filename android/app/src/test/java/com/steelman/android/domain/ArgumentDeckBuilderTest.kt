package com.steelman.android.domain

import com.steelman.android.data.Answer
import com.steelman.android.data.ArgumentSide
import com.steelman.android.data.Question
import org.junit.Assert.assertEquals
import org.junit.Test

class ArgumentDeckBuilderTest {
    private val question = Question(
        id = "question",
        prompt = "Should we?",
        sideALabel = "Yes",
        sideBLabel = "No",
    )

    @Test
    fun `alternates sides for the same question`() {
        val answers = listOf(
            answer("a-new", ArgumentSide.A, 4),
            answer("a-old", ArgumentSide.A, 2),
            answer("b-new", ArgumentSide.B, 3),
            answer("b-old", ArgumentSide.B, 1),
        )

        val deck = ArgumentDeckBuilder.build(listOf(question), answers)

        assertEquals(
            listOf(ArgumentSide.A, ArgumentSide.B, ArgumentSide.A, ArgumentSide.B),
            deck.map { it.side },
        )
        assertEquals(listOf("a-new", "b-new", "a-old", "b-old"), deck.map { it.id })
    }

    @Test
    fun `does not replay a side when the opposite pool is exhausted`() {
        val answers = listOf(
            answer("a-one", ArgumentSide.A, 3),
            answer("a-two", ArgumentSide.A, 2),
            answer("b-one", ArgumentSide.B, 1),
        )

        val deck = ArgumentDeckBuilder.build(listOf(question), answers)

        assertEquals(listOf("a-one", "b-one", "a-two"), deck.map { it.id })
        assertEquals(listOf(ArgumentSide.A, ArgumentSide.B, ArgumentSide.A), deck.map { it.side })
    }

    @Test
    fun `skips answers that have no resolved side`() {
        val unresolved = Answer(
            id = "unknown",
            questionId = question.id,
            claimedSide = null,
            text = "An unclassified answer",
        )

        assertEquals(emptyList<Any>(), ArgumentDeckBuilder.build(listOf(question), listOf(unresolved)))
    }

    private fun answer(id: String, side: ArgumentSide, createdAt: Long) = Answer(
        id = id,
        questionId = question.id,
        claimedSide = side,
        text = "$side viewpoint",
        createdAt = createdAt,
    )
}
