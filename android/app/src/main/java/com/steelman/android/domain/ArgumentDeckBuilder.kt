package com.steelman.android.domain

import com.steelman.android.data.Answer
import com.steelman.android.data.ArgumentClip
import com.steelman.android.data.ArgumentSide
import com.steelman.android.data.Question
import kotlin.math.max

/** Builds a feed in which a viewpoint cannot repeat until its opposite has been heard. */
object ArgumentDeckBuilder {
    fun build(questions: List<Question>, answers: List<Answer>): List<ArgumentClip> {
        val questionsById = questions.associateBy { it.id }
        val pools = answers
            .filter { it.resolvedSide != null && questionsById.containsKey(it.questionId) }
            .sortedWith(compareByDescending<Answer> { it.createdAt }.thenBy { it.id })
            .groupBy { it.questionId }
            .mapValues { (_, questionAnswers) ->
                questionAnswers.groupBy { requireNotNull(it.resolvedSide) }
            }

        val questionOrder = questions.sortedByDescending { question ->
            pools[question.id].orEmpty().values.sumOf { it.size }
        }
        val used = mutableSetOf<String>()
        val lastSide = mutableMapOf<String, ArgumentSide>()
        val deck = mutableListOf<ArgumentClip>()

        while (true) {
            var selected: Pair<Question, Answer>? = null
            for (question in questionOrder) {
                val allowedSides = lastSide[question.id]?.let { listOf(it.opposite) }
                    ?: listOf(ArgumentSide.A, ArgumentSide.B)
                val next = allowedSides.firstNotNullOfOrNull { side ->
                    pools[question.id]?.get(side)?.firstOrNull { it.id !in used }
                }
                if (next != null) {
                    selected = question to next
                    break
                }
            }

            val (question, answer) = selected ?: break
            val side = answer.resolvedSide ?: continue
            used += answer.id
            lastSide[question.id] = side
            val wordCount = answer.text.split(Regex("\\s+")).count { it.isNotBlank() }
            deck += ArgumentClip(
                id = answer.id,
                questionId = question.id,
                questionPrompt = question.prompt,
                side = side,
                sideLabel = question.label(side),
                answerText = answer.text,
                analysisSummary = answer.analysis?.summary.orEmpty(),
                containsProfanity = answer.analysis?.containsProfanity == true,
                leanConfidence = answer.analysis?.leanConfidence ?: 0.0,
                estimatedDurationSeconds = max(8.0, wordCount / 2.3),
            )
        }
        return deck
    }
}
