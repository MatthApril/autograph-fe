package com.example.autograph_fe.ui.screens.editor

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/** Reads text aloud with the phone's built-in voice. Callbacks may arrive on a background thread. */
class NoteReader(
    context: Context,
    private val onReady: (available: Boolean) -> Unit,
    private val onPieceStart: (pieceId: String) -> Unit,
    private val onFinished: () -> Unit,
) {
    private lateinit var tts: TextToSpeech
    private var lastPieceId: String? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            onReady(status == TextToSpeech.SUCCESS && pickLanguage())
        }
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String) = onPieceStart(utteranceId)
            override fun onDone(utteranceId: String) {
                if (utteranceId == lastPieceId) onFinished()
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String) = onFinished()
        })
    }

    /** The phone's language; English if the phone's isn't installed. */
    private fun pickLanguage(): Boolean =
        tts.setLanguage(Locale.getDefault()) >= TextToSpeech.LANG_AVAILABLE ||
                tts.setLanguage(Locale.US) >= TextToSpeech.LANG_AVAILABLE

    fun speak(pieces: List<SpeechPiece>) {
        lastPieceId = pieces.lastOrNull()?.id
        pieces.forEachIndexed { i, piece ->
            val mode = if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts.speak(piece.text, mode, null, piece.id)
        }
    }

    fun stop() { tts.stop() }

    fun shutdown() { tts.stop(); tts.shutdown() }
}