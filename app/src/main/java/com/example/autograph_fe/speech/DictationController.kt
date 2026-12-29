package com.example.autograph_fe.speech

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import androidx.core.content.ContextCompat
import com.runanywhere.sdk.public.RunAnywhere
import com.runanywhere.sdk.public.extensions.transcribe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile

private const val MODEL_ID = "sherpa-onnx-whisper-tiny.en"
private const val SAMPLE_RATE = 16_000
private const val CHANNELS = 1
private const val SEGMENT_SECONDS = 5

class DictationController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val modelReady: suspend (onProgress: (String) -> Unit) -> String?,
    private val onText: (String) -> Unit,
    private val onBusyChanged: (Boolean) -> Unit,
    private val onTranscribingChanged: (Boolean) -> Unit,
    private val onStatus: (String) -> Unit,
    private val onError: (String) -> Unit,
) {
    private val queue = Channel<File>(Channel.UNLIMITED)
    private var recorderJob: Job? = null
    private var processorJob: Job? = null
    @Volatile private var running = false

    fun start() {
        if (running || ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return
        running = true
        onBusyChanged(true)
        // Warm up the local model immediately while recording begins. The first
        // five-second segment can queue while the model is being loaded.
        scope.launch(Dispatchers.IO) { modelReady(onStatus) }
        processorJob = scope.launch(Dispatchers.IO) { processQueue() }
        recorderJob = scope.launch(Dispatchers.IO) { recordLoop() }
    }

    fun stop() {
        if (!running) return
        running = false
        recorderJob?.cancel()
        processorJob?.cancel()
        recorderJob = null
        processorJob = null
        while (true) queue.tryReceive().getOrNull()?.delete() ?: break
        onTranscribingChanged(false)
        onBusyChanged(false)
    }

    private suspend fun recordLoop() {
        val minBuffer = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val recorder = AudioRecord(MediaRecorder.AudioSource.MIC, SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT, (minBuffer * 2).coerceAtLeast(SAMPLE_RATE / 2))
        try {
            recorder.startRecording()
            val buffer = ShortArray(minBuffer.coerceAtLeast(1024) / 2)
            val samplesPerSegment = SAMPLE_RATE * SEGMENT_SECONDS
            while (running) {
                val pcm = ByteArrayOutputStream(samplesPerSegment * 2)
                var samples = 0
                while (running && samples < samplesPerSegment) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read <= 0) continue
                    repeat(read) {
                        val value = buffer[it].toInt()
                        pcm.write(value and 0xff)
                        pcm.write((value shr 8) and 0xff)
                    }
                    samples += read
                }
                if (samples > 0) queue.send(writeWav(pcm.toByteArray()))
            }
        } finally {
            runCatching { recorder.stop() }
            recorder.release()
        }
    }

    private suspend fun processQueue() {
        for (file in queue) {
            try {
                if (!running) break
                val modelError = modelReady(onStatus)
                if (modelError != null) {
                    Log.e("AutographDictation", modelError)
                    onError(modelError)
                    stop()
                    return
                }
                onTranscribingChanged(true)
                val audioData = withContext(Dispatchers.IO) { file.readBytes() }
                val result = RunAnywhere.transcribe(audioData)
                if (running && result.text.isNotBlank()) onText(result.text)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val rawError = e.stackTraceToString()
                Log.e("AutographDictation", rawError)
                onError(rawError)
                stop()
                return
            } finally {
                file.delete()
                onTranscribingChanged(false)
            }
        }
    }

    private fun writeWav(pcm: ByteArray): File {
        val file = File.createTempFile("dictation_", ".wav", context.cacheDir)
        RandomAccessFile(file, "rw").use { out ->
            out.writeBytes("RIFF")
            out.writeInt(Integer.reverseBytes(36 + pcm.size))
            out.writeBytes("WAVEfmt ")
            out.writeInt(Integer.reverseBytes(16))
            out.writeShort(java.lang.Short.reverseBytes(1.toShort()).toInt())
            out.writeShort(java.lang.Short.reverseBytes(CHANNELS.toShort()).toInt())
            out.writeInt(Integer.reverseBytes(SAMPLE_RATE))
            out.writeInt(Integer.reverseBytes(SAMPLE_RATE * CHANNELS * 2))
            out.writeShort(java.lang.Short.reverseBytes((CHANNELS * 2).toShort()).toInt())
            out.writeShort(java.lang.Short.reverseBytes(16.toShort()).toInt())
            out.writeBytes("data")
            out.writeInt(Integer.reverseBytes(pcm.size))
            out.write(pcm)
        }
        return file
    }
}
