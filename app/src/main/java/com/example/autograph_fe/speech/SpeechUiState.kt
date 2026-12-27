package com.example.autograph_fe.speech

data class SpeechUiState(
    val isListening: Boolean = false,
    val text: String = "",
    val error: String? = null,
    val hasFinalResult: Boolean = false,
)
