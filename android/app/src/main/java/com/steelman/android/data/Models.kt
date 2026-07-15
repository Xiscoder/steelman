package com.steelman.android.data

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class ArgumentSide {
    A,
    B;

    val opposite: ArgumentSide
        get() = if (this == A) B else A
}

@Serializable
data class Question(
    val id: String = UUID.randomUUID().toString(),
    val prompt: String,
    val sideALabel: String,
    val sideBLabel: String,
    val detail: String = "",
    val category: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun label(side: ArgumentSide): String = when (side) {
        ArgumentSide.A -> sideALabel
        ArgumentSide.B -> sideBLabel
    }

    val searchText: String
        get() = listOf(prompt, detail, sideALabel, sideBLabel, category.orEmpty())
            .joinToString(" ")
            .lowercase()
}

@Serializable
data class AnswerAnalysis(
    val leanSide: ArgumentSide,
    val leanConfidence: Double,
    val containsProfanity: Boolean,
    val profanityScore: Double,
    val summary: String,
    val analyzedAt: Long = System.currentTimeMillis(),
)

@Serializable
data class Answer(
    val id: String = UUID.randomUUID().toString(),
    val questionId: String,
    val claimedSide: ArgumentSide? = null,
    val text: String,
    val createdAt: Long = System.currentTimeMillis(),
    val analysis: AnswerAnalysis? = null,
) {
    val resolvedSide: ArgumentSide?
        get() = analysis?.leanSide ?: claimedSide
}

data class ArgumentClip(
    val id: String,
    val questionId: String,
    val questionPrompt: String,
    val side: ArgumentSide,
    val sideLabel: String,
    val answerText: String,
    val analysisSummary: String,
    val containsProfanity: Boolean,
    val leanConfidence: Double,
    val estimatedDurationSeconds: Double,
)

sealed interface FeedPage {
    val id: String
    val spokenText: String

    data class QuestionPage(val question: Question) : FeedPage {
        override val id: String = question.id
        override val spokenText: String = buildString {
            append(question.prompt)
            if (question.detail.isNotBlank()) append(" ").append(question.detail)
            append(" Side A: ").append(question.sideALabel)
            append(" Side B: ").append(question.sideBLabel)
        }
    }

    data class ArgumentPage(val clip: ArgumentClip) : FeedPage {
        override val id: String = clip.id
        override val spokenText: String = clip.answerText
    }
}
