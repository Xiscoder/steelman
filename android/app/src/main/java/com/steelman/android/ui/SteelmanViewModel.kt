package com.steelman.android.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.steelman.android.data.Answer
import com.steelman.android.data.ArgumentSide
import com.steelman.android.data.FeedPage
import com.steelman.android.data.Question
import com.steelman.android.data.SteelmanRepository
import com.steelman.android.data.TokenStore
import com.steelman.android.domain.AnswerAnalysisService
import com.steelman.android.domain.ArgumentDeckBuilder
import com.steelman.android.speech.SpeechPlaybackState
import com.steelman.android.speech.SpeechPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class SteelmanUiState(
    val questions: List<Question> = emptyList(),
    val answers: List<Answer> = emptyList(),
    val selectedQuestionId: String? = null,
    val pages: List<FeedPage> = emptyList(),
    val currentPageIndex: Int = 0,
    val unlockedIndex: Int = 0,
    val completedQuestionIds: Set<String> = emptySet(),
    val hasOpenRouterToken: Boolean = false,
    val isSubmitting: Boolean = false,
    val notice: String? = null,
) {
    val currentQuestion: Question?
        get() = questions.firstOrNull { it.id == selectedQuestionId }
}

class SteelmanViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SteelmanRepository(application)
    private val tokenStore = TokenStore(application)
    private val analysisService = AnswerAnalysisService(tokenStore)
    private val progress = application.getSharedPreferences("steelman_progress", Context.MODE_PRIVATE)
    private val speechPlayer = SpeechPlayer(application) { pageId -> onSpeechFinished(pageId) }

    private var selectedQuestionId: String? = progress.getString("selected_question", null)
    private var currentPageIndex = progress.getInt("current_page", 0)
    private var unlockedIndex = progress.getInt("unlocked_page", 0)
    private var completedQuestionIds = progress.getStringSet("completed_questions", emptySet()).orEmpty().toSet()

    private val _uiState = MutableStateFlow(
        SteelmanUiState(
            selectedQuestionId = selectedQuestionId,
            currentPageIndex = currentPageIndex,
            unlockedIndex = unlockedIndex,
            completedQuestionIds = completedQuestionIds,
            hasOpenRouterToken = tokenStore.hasToken(),
        ),
    )
    val uiState: StateFlow<SteelmanUiState> = _uiState.asStateFlow()
    val playback: StateFlow<SpeechPlaybackState> = speechPlayer.state

    init {
        viewModelScope.launch {
            combine(repository.questions, repository.answers) { questions, answers -> questions to answers }
                .collect { (questions, answers) -> rebuild(questions, answers) }
        }
    }

    fun activatePage(index: Int) {
        val state = _uiState.value
        if (index !in state.pages.indices || index > state.unlockedIndex) {
            showLockedMessage()
            return
        }
        currentPageIndex = index
        _uiState.update { it.copy(currentPageIndex = index) }
        persistProgress()
        val page = state.pages[index]
        speechPlayer.play(page.id, page.spokenText)
    }

    fun togglePlayback() = speechPlayer.togglePlayPause()

    fun skipBack() = speechPlayer.skipBack()

    fun selectQuestion(questionId: String) {
        if (_uiState.value.questions.none { it.id == questionId }) return
        speechPlayer.stop()
        selectedQuestionId = questionId
        currentPageIndex = 0
        unlockedIndex = 0
        rebuild(_uiState.value.questions, _uiState.value.answers)
        persistProgress()
    }

    fun addQuestion(
        prompt: String,
        sideALabel: String,
        sideBLabel: String,
        detail: String,
        category: String,
    ): Boolean {
        if (prompt.isBlank() || sideALabel.isBlank() || sideBLabel.isBlank()) return false
        val question = Question(
            prompt = prompt.trim(),
            sideALabel = sideALabel.trim(),
            sideBLabel = sideBLabel.trim(),
            detail = detail.trim(),
            category = category.trim().ifBlank { null },
        )
        speechPlayer.stop()
        selectedQuestionId = question.id
        currentPageIndex = 0
        unlockedIndex = 0
        repository.addQuestion(question)
        _uiState.update { it.copy(notice = "Question added.") }
        persistProgress()
        return true
    }

    fun submitAnswer(questionId: String, claimedSide: ArgumentSide, text: String) {
        val question = _uiState.value.questions.firstOrNull { it.id == questionId } ?: return
        val body = text.trim()
        if (body.isBlank() || _uiState.value.isSubmitting) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val result = analysisService.analyze(question, body, claimedSide)
            repository.saveAnswer(
                Answer(
                    id = UUID.randomUUID().toString(),
                    questionId = question.id,
                    claimedSide = claimedSide,
                    text = body,
                    analysis = result.analysis,
                ),
            )
            val percent = (result.analysis.leanConfidence * 100).toInt()
            val source = if (result.usedAi) "AI" else "on-device"
            val moderation = if (result.analysis.containsProfanity) " · profanity flagged" else ""
            _uiState.update {
                it.copy(
                    isSubmitting = false,
                    notice = result.warning
                        ?: "Saved · ${question.label(result.analysis.leanSide)} ($percent%, $source)$moderation",
                )
            }
        }
    }

    fun saveOpenRouterToken(token: String?) {
        tokenStore.setToken(token)
        _uiState.update {
            it.copy(
                hasOpenRouterToken = tokenStore.hasToken(),
                notice = if (token.isNullOrBlank()) "OpenRouter token cleared." else "OpenRouter token saved securely.",
            )
        }
    }

    fun consumeNotice() {
        _uiState.update { it.copy(notice = null) }
    }

    fun showLockedMessage() {
        _uiState.update { it.copy(notice = "Finish listening to this one first.") }
    }

    private fun rebuild(questions: List<Question>, answers: List<Answer>) {
        val selected = questions.firstOrNull { it.id == selectedQuestionId } ?: questions.firstOrNull()
        if (selected?.id != selectedQuestionId) {
            selectedQuestionId = selected?.id
            currentPageIndex = 0
            unlockedIndex = 0
        }
        val pages = if (selected == null) {
            emptyList()
        } else {
            listOf(FeedPage.QuestionPage(selected)) + ArgumentDeckBuilder
                .build(listOf(selected), answers)
                .map(FeedPage::ArgumentPage)
        }
        currentPageIndex = currentPageIndex.coerceIn(0, pages.lastIndex.coerceAtLeast(0))
        unlockedIndex = unlockedIndex.coerceIn(0, pages.lastIndex.coerceAtLeast(0))
        currentPageIndex = currentPageIndex.coerceAtMost(unlockedIndex)
        _uiState.update {
            it.copy(
                questions = questions,
                answers = answers,
                selectedQuestionId = selectedQuestionId,
                pages = pages,
                currentPageIndex = currentPageIndex,
                unlockedIndex = unlockedIndex,
                completedQuestionIds = completedQuestionIds,
            )
        }
        persistProgress()
    }

    private fun onSpeechFinished(pageId: String) {
        viewModelScope.launch(Dispatchers.Main.immediate) {
            val state = _uiState.value
            val page = state.pages.getOrNull(state.currentPageIndex) ?: return@launch
            if (page.id != pageId) return@launch

            if (state.currentPageIndex == state.unlockedIndex && unlockedIndex < state.pages.lastIndex) {
                unlockedIndex += 1
            }
            if (state.currentPageIndex < state.pages.lastIndex) {
                currentPageIndex = state.currentPageIndex + 1
                _uiState.update {
                    it.copy(currentPageIndex = currentPageIndex, unlockedIndex = unlockedIndex)
                }
                persistProgress()
                return@launch
            }

            selectedQuestionId?.let { completedQuestionIds += it }
            val next = state.questions.firstOrNull {
                it.id != selectedQuestionId && it.id !in completedQuestionIds
            } ?: state.questions.firstOrNull { it.id != selectedQuestionId } ?: state.currentQuestion
            if (next != null) selectQuestion(next.id)
        }
    }

    private fun persistProgress() {
        progress.edit()
            .putString("selected_question", selectedQuestionId)
            .putInt("current_page", currentPageIndex)
            .putInt("unlocked_page", unlockedIndex)
            .putStringSet("completed_questions", completedQuestionIds)
            .apply()
    }

    override fun onCleared() {
        speechPlayer.shutdown()
        super.onCleared()
    }
}
