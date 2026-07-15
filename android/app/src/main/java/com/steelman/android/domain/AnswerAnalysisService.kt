package com.steelman.android.domain

import com.steelman.android.data.AnswerAnalysis
import com.steelman.android.data.ArgumentSide
import com.steelman.android.data.Question
import com.steelman.android.data.TokenStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.net.HttpURLConnection
import java.net.URL

data class AnalysisResult(
    val analysis: AnswerAnalysis,
    val usedAi: Boolean,
    val warning: String? = null,
)

class AnswerAnalysisService(private val tokenStore: TokenStore) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun analyze(
        question: Question,
        text: String,
        claimedSide: ArgumentSide?,
    ): AnalysisResult = withContext(Dispatchers.IO) {
        val token = tokenStore.getToken()
        if (token == null) return@withContext AnalysisResult(heuristic(question, text, claimedSide), false)

        runCatching { fetchAnalysis(token, question, text) }
            .fold(
                onSuccess = { AnalysisResult(it, true) },
                onFailure = {
                    AnalysisResult(
                        heuristic(question, text, claimedSide),
                        false,
                        "AI analysis failed; used the on-device heuristic.",
                    )
                },
            )
    }

    internal fun heuristic(
        question: Question,
        text: String,
        claimedSide: ArgumentSide?,
    ): AnswerAnalysis {
        val lower = text.lowercase()
        val profanity = listOf("fuck", "shit", "asshole", "bitch", "cunt", "nigger", "faggot")
        val hits = profanity.count { it in lower }
        val sideAWords = question.sideALabel.lowercase().split(Regex("\\s+"))
        val sideBWords = question.sideBLabel.lowercase().split(Regex("\\s+"))
        val aScore = sideAWords.count { it.isNotBlank() && it in lower }
        val bScore = sideBWords.count { it.isNotBlank() && it in lower }

        val (lean, confidence) = when {
            aScore != bScore -> (if (aScore > bScore) ArgumentSide.A else ArgumentSide.B) to .55
            claimedSide != null -> claimedSide to .45
            else -> ArgumentSide.A to .30
        }
        return AnswerAnalysis(
            leanSide = lean,
            leanConfidence = confidence,
            containsProfanity = hits > 0,
            profanityScore = if (hits > 0) (0.4 + hits * 0.2).coerceAtMost(1.0) else 0.0,
            summary = "Heuristic lean toward ${question.label(lean)} (no AI token).",
        )
    }

    private fun fetchAnalysis(token: String, question: Question, text: String): AnswerAnalysis {
        val systemPrompt = """
            You classify short debate answers. Return ONLY valid JSON with keys:
            lean_side ("a" or "b"), lean_confidence (0-1), contains_profanity (bool),
            profanity_score (0-1), summary (one short sentence).
            Side a is: ${question.sideALabel}
            Side b is: ${question.sideBLabel}
            Judge lean by the strongest honest reading of the answer's position, not mere mention.
            Flag profanity for slurs, sexual content, or aggressive swear-heavy abuse — not mild frustration.
        """.trimIndent()
        val userPrompt = "Question: ${question.prompt}\n\nAnswer:\n$text"
        val requestBody = buildJsonObject {
            put("model", MODEL)
            put("temperature", 0.1)
            put("response_format", buildJsonObject { put("type", "json_object") })
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", "system")
                    put("content", systemPrompt)
                })
                add(buildJsonObject {
                    put("role", "user")
                    put("content", userPrompt)
                })
            })
        }

        val connection = URL(ENDPOINT).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.doOutput = true
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("HTTP-Referer", "https://github.com/Xiscoder/steelman")
            connection.setRequestProperty("X-Title", "Steelman Android")
            connection.outputStream.use { it.write(requestBody.toString().toByteArray()) }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            check(code in 200..299) { "OpenRouter error $code: $responseText" }

            val root = json.parseToJsonElement(responseText).jsonObject
            val content = root["choices"]?.jsonArray?.firstOrNull()?.jsonObject
                ?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull
                ?: error("Missing analysis content")
            val cleaned = content.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val result = json.parseToJsonElement(cleaned).jsonObject
            val side = if (result["lean_side"]?.jsonPrimitive?.contentOrNull?.lowercase()?.startsWith("b") == true) {
                ArgumentSide.B
            } else {
                ArgumentSide.A
            }
            val profane = result["contains_profanity"]?.jsonPrimitive?.booleanOrNull ?: false
            return AnswerAnalysis(
                leanSide = side,
                leanConfidence = (result["lean_confidence"]?.jsonPrimitive?.doubleOrNull ?: .5)
                    .coerceIn(0.0, 1.0),
                containsProfanity = profane,
                profanityScore = (result["profanity_score"]?.jsonPrimitive?.doubleOrNull
                    ?: if (profane) .8 else 0.0).coerceIn(0.0, 1.0),
                summary = result["summary"]?.jsonPrimitive?.contentOrNull ?: "Analyzed answer.",
            )
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        private const val ENDPOINT = "https://openrouter.ai/api/v1/chat/completions"
        private const val MODEL = "openai/gpt-4o-mini"
    }
}
