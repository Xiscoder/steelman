package com.steelman.android.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import kotlin.math.max

data class SpeechPlaybackState(
    val activePageId: String? = null,
    val isReady: Boolean = false,
    val isPlaying: Boolean = false,
    val isPreparing: Boolean = false,
    val progressSeconds: Double = 0.0,
    val durationSeconds: Double = 1.0,
    val errorMessage: String? = null,
)

/** Text-to-speech transport with resumable pause and approximate 15-second rewind. */
class SpeechPlayer(
    context: Context,
    private val onFinished: (pageId: String) -> Unit,
) {
    private val _state = MutableStateFlow(SpeechPlaybackState())
    val state: StateFlow<SpeechPlaybackState> = _state.asStateFlow()

    private var engine: TextToSpeech? = null
    private var currentPageId: String? = null
    private var currentText = ""
    private var currentOffset = 0
    private var utteranceBaseOffset = 0
    private var activeUtteranceId: String? = null
    private var generation = 0
    private var pendingPlay = false

    init {
        engine = TextToSpeech(context.applicationContext) { status ->
            val ready = status == TextToSpeech.SUCCESS
            if (ready) {
                engine?.language = Locale.US
                engine?.setOnUtteranceProgressListener(listener)
            }
            _state.update {
                it.copy(
                    isReady = ready,
                    isPreparing = false,
                    errorMessage = if (ready) null else "Text-to-speech is unavailable on this device.",
                )
            }
            if (ready && pendingPlay) speakFromCurrentOffset()
        }
    }

    fun play(pageId: String, text: String) {
        val normalized = text.trim()
        if (normalized.isBlank()) return
        val isNewPage = pageId != currentPageId
        currentPageId = pageId
        currentText = normalized
        if (isNewPage) currentOffset = 0
        if (_state.value.activePageId == pageId && _state.value.isPlaying) return

        _state.update {
            it.copy(
                activePageId = pageId,
                durationSeconds = estimateDuration(normalized),
                progressSeconds = progressForOffset(currentOffset, normalized),
                isPreparing = !it.isReady,
                errorMessage = null,
            )
        }
        if (_state.value.isReady) speakFromCurrentOffset() else pendingPlay = true
    }

    fun togglePlayPause() {
        if (_state.value.isPlaying) {
            engine?.stop()
            activeUtteranceId = null
            _state.update { it.copy(isPlaying = false, isPreparing = false) }
        } else if (currentText.isNotBlank()) {
            speakFromCurrentOffset()
        }
    }

    fun skipBack(seconds: Double = 15.0) {
        if (currentText.isBlank()) return
        val duration = max(_state.value.durationSeconds, 1.0)
        val charsToRewind = ((seconds / duration) * currentText.length).toInt()
        currentOffset = (currentOffset - charsToRewind).coerceAtLeast(0)
        speakFromCurrentOffset()
    }

    fun stop() {
        pendingPlay = false
        activeUtteranceId = null
        engine?.stop()
        _state.update { it.copy(isPlaying = false, isPreparing = false) }
    }

    fun shutdown() {
        stop()
        engine?.shutdown()
        engine = null
    }

    private fun speakFromCurrentOffset() {
        val tts = engine ?: return
        if (!_state.value.isReady || currentText.isBlank()) {
            pendingPlay = true
            return
        }
        if (currentOffset >= currentText.length) currentOffset = 0
        pendingPlay = false
        utteranceBaseOffset = currentOffset
        activeUtteranceId = "${currentPageId.orEmpty()}:${generation++}"
        val result = tts.speak(
            currentText.substring(currentOffset),
            TextToSpeech.QUEUE_FLUSH,
            null,
            activeUtteranceId,
        )
        _state.update {
            it.copy(
                activePageId = currentPageId,
                isPlaying = result == TextToSpeech.SUCCESS,
                isPreparing = false,
                errorMessage = if (result == TextToSpeech.SUCCESS) null else "The speech engine could not start.",
            )
        }
    }

    private val listener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) {
            if (utteranceId != activeUtteranceId) return
            _state.update { it.copy(isPlaying = true, isPreparing = false) }
        }

        override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
            if (utteranceId != activeUtteranceId) return
            currentOffset = (utteranceBaseOffset + start).coerceIn(0, currentText.length)
            _state.update { it.copy(progressSeconds = progressForOffset(currentOffset, currentText)) }
        }

        override fun onDone(utteranceId: String?) {
            if (utteranceId != activeUtteranceId) return
            val finishedPage = currentPageId ?: return
            currentOffset = currentText.length
            activeUtteranceId = null
            _state.update {
                it.copy(
                    isPlaying = false,
                    progressSeconds = it.durationSeconds,
                )
            }
            onFinished(finishedPage)
        }

        @Deprecated("Deprecated by the Android framework")
        override fun onError(utteranceId: String?) {
            onError(utteranceId, TextToSpeech.ERROR)
        }

        override fun onError(utteranceId: String?, errorCode: Int) {
            if (utteranceId != activeUtteranceId) return
            activeUtteranceId = null
            _state.update {
                it.copy(isPlaying = false, isPreparing = false, errorMessage = "Speech playback failed ($errorCode).")
            }
        }
    }

    private fun progressForOffset(offset: Int, text: String): Double {
        if (text.isEmpty()) return 0.0
        return _state.value.durationSeconds * (offset.toDouble() / text.length)
    }

    private fun estimateDuration(text: String): Double {
        val words = text.split(Regex("\\s+")).count { it.isNotBlank() }
        return max(4.0, words / 2.3)
    }
}
