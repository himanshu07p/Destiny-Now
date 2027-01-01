package com.destiny.now.ai

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

enum class VoiceModeState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR
}

class VoiceAssistantController(
    private val context: Context,
    private val onFinalTranscript: (String) -> Unit,
    private val onExitVoice: () -> Unit = {},
    private val geminiTtsProvider: (suspend (String) -> ByteArray?)? = null
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var activeTrack: AudioTrack? = null
    private var ttsReady = false
    private var keepLooping = false

    private val _state = MutableStateFlow(VoiceModeState.IDLE)
    val state: StateFlow<VoiceModeState> = _state.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _rmsDb = MutableStateFlow(0f)
    val rmsDb: StateFlow<Float> = _rmsDb.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(Locale.getDefault())
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.setLanguage(Locale.US)
                }
                ttsReady = true
                Log.d("DestinyNow", "TTS initialized successfully")
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _state.value = VoiceModeState.SPEAKING
                    }

                    override fun onDone(utteranceId: String?) {
                        mainHandler.post {
                            if (keepLooping) {
                                startListening(continuous = true)
                            } else {
                                _state.value = VoiceModeState.IDLE
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        Log.e("DestinyNow", "TTS utterance error id=$utteranceId")
                        mainHandler.post { _state.value = VoiceModeState.IDLE }
                    }
                })
            } else {
                Log.e("DestinyNow", "TTS init failed with status=$status")
            }
        }
    }

    fun startListening(continuous: Boolean = true) {
        mainHandler.post {
            keepLooping = continuous
            _errorMessage.value = null
            _partialTranscript.value = ""
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _errorMessage.value = "Speech recognition unavailable on this device."
                _state.value = VoiceModeState.ERROR
                return@post
            }
            tts?.stop()
            val recognizer = speechRecognizer ?: SpeechRecognizer.createSpeechRecognizer(context).also {
                speechRecognizer = it
                it.setRecognitionListener(listener)
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            _state.value = VoiceModeState.LISTENING
            recognizer.startListening(intent)
        }
    }

    fun speakReply(text: String) {
        if (text.isBlank()) {
            mainHandler.post {
                if (keepLooping) startListening(continuous = true) else _state.value = VoiceModeState.IDLE
            }
            return
        }
        val provider = geminiTtsProvider
        if (provider != null) {
            _state.value = VoiceModeState.SPEAKING
            CoroutineScope(Dispatchers.IO).launch {
                val pcm = runCatching { provider(text) }.getOrNull()
                if (pcm != null && pcm.isNotEmpty()) {
                    playPcm24k(pcm)
                } else {
                    speakOfflineFallback(text)
                }
            }
        } else {
            speakOfflineFallback(text)
        }
    }

    private fun speakOfflineFallback(text: String) {
        mainHandler.post {
            if (!ttsReady || text.isBlank()) {
                if (keepLooping) startListening(continuous = true) else _state.value = VoiceModeState.IDLE
                return@post
            }
            _state.value = VoiceModeState.SPEAKING
            val id = UUID.randomUUID().toString()
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
        }
    }

    private fun playPcm24k(pcm: ByteArray) {
        runCatching {
            val sampleRate = 24000
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuf, pcm.size))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            activeTrack?.release()
            activeTrack = track
            track.write(pcm, 0, pcm.size)
            track.play()
            val durationMs = (pcm.size.toLong() * 1000L) / (sampleRate * 2L)
            Thread.sleep(durationMs.coerceIn(200L, 60_000L))
            track.stop()
            track.release()
            if (activeTrack === track) activeTrack = null
        }.onFailure { err ->
            Log.e("DestinyNow", "AudioTrack playback failed: ${err.message}")
        }
        mainHandler.post {
            if (keepLooping) startListening(continuous = true) else _state.value = VoiceModeState.IDLE
        }
    }

    fun setThinking() {
        _state.value = VoiceModeState.THINKING
    }

    fun stop() {
        mainHandler.post {
            keepLooping = false
            _rmsDb.value = 0f
            speechRecognizer?.cancel()
            runCatching { activeTrack?.stop(); activeTrack?.release() }
            activeTrack = null
            tts?.stop()
            _state.value = VoiceModeState.IDLE
        }
    }

    fun release() {
        mainHandler.post {
            keepLooping = false
            speechRecognizer?.destroy()
            speechRecognizer = null
            runCatching { activeTrack?.stop(); activeTrack?.release() }
            activeTrack = null
            tts?.stop()
            tts?.shutdown()
            tts = null
            ttsReady = false
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.value = VoiceModeState.LISTENING
        }

        override fun onBeginningOfSpeech() {}

        override fun onRmsChanged(rmsdB: Float) {
            _rmsDb.value = rmsdB.coerceAtLeast(0f)
        }

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            _rmsDb.value = 0f
        }

        override fun onError(error: Int) {
            val message = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Tap mic to retry."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission needed."
                else -> "Voice error ($error)."
            }
            _rmsDb.value = 0f
            _errorMessage.value = message
            _state.value = if (error == SpeechRecognizer.ERROR_NO_MATCH && keepLooping) {
                VoiceModeState.IDLE
            } else {
                VoiceModeState.ERROR
            }
        }

        override fun onResults(results: Bundle?) {
            val spoken = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            _partialTranscript.value = spoken
            _rmsDb.value = 0f
            val normalized = spoken.lowercase(Locale.getDefault()).trim()
            if (normalized == "bye" || normalized == "goodbye" || normalized == "exit" ||
                normalized.startsWith("bye ") || normalized.endsWith(" bye") || normalized.contains("stop listening")
            ) {
                keepLooping = false
                speakReply("Bye!")
                onExitVoice()
                return
            }
            if (spoken.isNotEmpty()) {
                _state.value = VoiceModeState.THINKING
                onFinalTranscript(spoken)
            } else {
                _state.value = VoiceModeState.IDLE
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                .orEmpty()
            _partialTranscript.value = partial
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }
}
