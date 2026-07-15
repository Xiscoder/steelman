package com.steelman.android.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SteelmanRepository(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    private val _questions = MutableStateFlow(loadQuestions())
    val questions: StateFlow<List<Question>> = _questions.asStateFlow()

    private val _answers = MutableStateFlow(loadAnswers())
    val answers: StateFlow<List<Answer>> = _answers.asStateFlow()

    fun addQuestion(question: Question) {
        _questions.value = listOf(question) + _questions.value
        preferences.edit().putString(QUESTIONS_KEY, json.encodeToString(_questions.value)).apply()
    }

    fun saveAnswer(answer: Answer) {
        val existing = _answers.value.indexOfFirst { it.id == answer.id }
        _answers.value = if (existing >= 0) {
            _answers.value.toMutableList().also { it[existing] = answer }
        } else {
            listOf(answer) + _answers.value
        }
        preferences.edit().putString(ANSWERS_KEY, json.encodeToString(_answers.value)).apply()
    }

    private fun loadQuestions(): List<Question> = loadList(QUESTIONS_KEY) ?: SeedData.questions

    private fun loadAnswers(): List<Answer> = loadList(ANSWERS_KEY) ?: SeedData.answers

    private inline fun <reified T> loadList(key: String): List<T>? {
        val raw = preferences.getString(key, null) ?: return null
        return runCatching { json.decodeFromString<List<T>>(raw) }.getOrNull()
    }

    companion object {
        private const val PREFERENCES_NAME = "steelman_data"
        private const val QUESTIONS_KEY = "questions"
        private const val ANSWERS_KEY = "answers"
    }
}
