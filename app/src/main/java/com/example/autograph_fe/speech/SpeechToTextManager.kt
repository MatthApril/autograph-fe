package com.example.autograph_fe.speech

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class SpeechToTextManager(context: Context) {

    private val _state = MutableStateFlow(SpeechUiState())
    val state = _state.asStateFlow()

    private val recognizer: SpeechRecognizer? =
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        ) {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        } else {
            null
        }

    init {
        recognizer?.setRecognitionListener(
            object : RecognitionListener {

                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(
                        isListening = true,
                        error = null
                    )
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {}

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    _state.value = _state.value.copy(
                        isListening = false
                    )
                }

                override fun onError(error: Int) {
                    _state.value = _state.value.copy(
                        isListening = false,
                        error = getErrorMessage(error)
                    )
                }

                override fun onResults(results: Bundle?) {
                    val text = results
                        ?.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION
                        )
                        ?.firstOrNull()
                        .orEmpty()

                    _state.value = _state.value.copy(
                        text = text,
                        isListening = false,
                        error = null,
                        hasFinalResult = true,
                    )
                }

                override fun onPartialResults(results: Bundle?) {
                    val text = results
                        ?.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION
                        )
                        ?.firstOrNull()
                        .orEmpty()

                    _state.value = _state.value.copy(
                        text = text,
                        hasFinalResult = false,
                    )
                }

                override fun onEvent(
                    eventType: Int,
                    params: Bundle?
                ) {}
            }
        )
    }

    fun startListening(language: String = "id-ID") {

        if (recognizer == null) {
            _state.value = _state.value.copy(
                error = "On-device recognition is unavailable"
            )
            return
        }

        val intent = Intent(
            RecognizerIntent.ACTION_RECOGNIZE_SPEECH
        ).apply {

            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )

            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,
                language
            )

            putExtra(
                RecognizerIntent.EXTRA_PARTIAL_RESULTS,
                true
            )

            putExtra(
                RecognizerIntent.EXTRA_PREFER_OFFLINE,
                true
            )
        }

        _state.value = SpeechUiState(
            isListening = true,
            hasFinalResult = false,
        )

        recognizer.startListening(intent)
    }

    fun stopListening() {
        recognizer?.stopListening()
    }

    fun cancel() {
        recognizer?.cancel()
        _state.value = _state.value.copy(
            isListening = false
        )
    }

    fun destroy() {
        recognizer?.destroy()
    }

    private fun getErrorMessage(error: Int): String {
        return when (error) {
            SpeechRecognizer.ERROR_AUDIO ->
                "Audio recording error"

            SpeechRecognizer.ERROR_NO_MATCH ->
                "No speech recognized"

            SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                "No speech detected"

            SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                "Recognizer is busy"

            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                "Microphone permission denied"

            SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ->
                "Language is not supported"

            SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
                "Language model is unavailable"

            else -> "Speech recognition error: $error"
        }
    }
}
