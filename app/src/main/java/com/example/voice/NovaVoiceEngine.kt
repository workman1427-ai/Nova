package com.example.voice

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.providers.ProviderKeys
import com.example.data.providers.ThirdPartyProviders
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

private const val VOICE_TAG = "NovaVoiceEngine"

enum class VoiceStatus {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING,
    UNAVAILABLE
}

class NovaVoiceEngine(
    private val context: Context,
    private val providers: ThirdPartyProviders = ThirdPartyProviders(),
) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var speechPulseRunnable: Runnable? = null

    private var mediaPlayer: MediaPlayer? = null
    private var activeSynthesisJob: Job? = null
    private var currentAudioFile: File? = null

    private val _status = MutableStateFlow(VoiceStatus.IDLE)
    val status: StateFlow<VoiceStatus> = _status.asStateFlow()

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    val isRecognitionAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(context)

    private var onFinalResultCallback: ((String) -> Unit)? = null
    private var onSpeechFinishedCallback: (() -> Unit)? = null

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context.applicationContext) { initStatus ->
                if (initStatus == TextToSpeech.SUCCESS) {
                    isTtsReady = true
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            mainHandler.post {
                                _status.value = VoiceStatus.SPEAKING
                                startSpeechAmplitudeLoop()
                            }
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post {
                                stopSpeechAmplitudeLoop()
                                if (_status.value == VoiceStatus.SPEAKING) {
                                    _status.value = VoiceStatus.IDLE
                                }
                                onSpeechFinishedCallback?.invoke()
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post {
                                stopSpeechAmplitudeLoop()
                                _status.value = VoiceStatus.IDLE
                            }
                        }
                    })
                } else {
                    Log.w(VOICE_TAG, "TTS initialization returned status=$initStatus")
                }
            }
        } catch (e: Exception) {
            Log.e(VOICE_TAG, "Failed to initialize TTS", e)
        }
    }

    private fun startSpeechAmplitudeLoop() {
        stopSpeechAmplitudeLoop()
        var phase = 0.0
        val runnable = object : Runnable {
            override fun run() {
                if (_status.value != VoiceStatus.SPEAKING) {
                    _amplitude.value = 0f
                    return
                }
                phase += 0.42
                val syntheticLipSync = (0.35 + 0.35 * kotlin.math.sin(phase) + 0.22 * kotlin.math.sin(phase * 2.3)).toFloat()
                _amplitude.value = syntheticLipSync.coerceIn(0.08f, 1f)
                mainHandler.postDelayed(this, 60L)
            }
        }
        speechPulseRunnable = runnable
        mainHandler.post(runnable)
    }

    private fun stopSpeechAmplitudeLoop() {
        speechPulseRunnable?.let { mainHandler.removeCallbacks(it) }
        speechPulseRunnable = null
        _amplitude.value = 0f
    }

    private fun releaseMediaPlayer() {
        try {
            mediaPlayer?.setOnCompletionListener(null)
            mediaPlayer?.setOnErrorListener(null)
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.stop()
            }
            mediaPlayer?.release()
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
        try {
            currentAudioFile?.delete()
        } catch (_: Exception) {
        } finally {
            currentAudioFile = null
        }
    }

    private fun stopSpeakingInternal() {
        activeSynthesisJob?.cancel()
        activeSynthesisJob = null
        releaseMediaPlayer()
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        stopSpeechAmplitudeLoop()
        if (_status.value == VoiceStatus.SPEAKING || _status.value == VoiceStatus.PROCESSING) {
            _status.value = VoiceStatus.IDLE
        }
    }

    fun startListening(
        languageCode: String,
        onFinalResult: (String) -> Unit,
    ) {
        mainHandler.post {
            _errorMessage.value = null
            // Interrupt speaking immediately when user takes the mic
            stopSpeakingInternal()

            if (!isRecognitionAvailable) {
                _status.value = VoiceStatus.UNAVAILABLE
                _errorMessage.value = "Speech recognition service is unavailable on this device."
                return@post
            }

            onFinalResultCallback = onFinalResult
            _partialTranscript.value = ""

            try {
                if (speechRecognizer == null) {
                    speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
                }
                speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _status.value = VoiceStatus.LISTENING
                    }

                    override fun onBeginningOfSpeech() {
                        _status.value = VoiceStatus.LISTENING
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        _amplitude.value = max(0f, min(1f, normalized))
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        _amplitude.value = 0f
                        _status.value = VoiceStatus.PROCESSING
                    }

                    override fun onError(error: Int) {
                        _amplitude.value = 0f
                        if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                            _status.value = VoiceStatus.IDLE
                            _errorMessage.value = "Didn't catch that — tap the mic to try again."
                        } else {
                            _status.value = VoiceStatus.IDLE
                            _errorMessage.value = "Voice input paused (code $error)."
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        _amplitude.value = 0f
                        _status.value = VoiceStatus.IDLE
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val best = matches?.firstOrNull()?.trim().orEmpty()
                        _partialTranscript.value = best
                        if (best.isNotEmpty()) {
                            onFinalResultCallback?.invoke(best)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        if (partial.isNotBlank()) {
                            _partialTranscript.value = partial
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })

                val localeTag = when (languageCode) {
                    "ur" -> "ur-PK"
                    "hi" -> "hi-IN"
                    "en" -> "en-US"
                    else -> Locale.getDefault().toLanguageTag()
                }
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                speechRecognizer?.startListening(intent)
                _status.value = VoiceStatus.LISTENING
            } catch (e: Exception) {
                Log.e(VOICE_TAG, "Failed to start listening", e)
                _status.value = VoiceStatus.IDLE
                _errorMessage.value = e.localizedMessage ?: "Unable to start microphone listening."
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
            } catch (_: Exception) {
            }
            _amplitude.value = 0f
            if (_status.value == VoiceStatus.LISTENING) {
                _status.value = VoiceStatus.IDLE
            }
        }
    }

    fun speak(
        text: String,
        languageCode: String = "en",
        speed: Float = 1.0f,
        pitch: Float = 1.05f,
        useElevenLabs: Boolean = false,
        onFinished: (() -> Unit)? = null,
    ) {
        if (text.isBlank()) {
            onFinished?.invoke()
            return
        }

        mainHandler.post {
            _errorMessage.value = null
            stopSpeakingInternal()
            onSpeechFinishedCallback = onFinished

            if (useElevenLabs && ProviderKeys.isElevenLabsConfigured) {
                speakWithElevenLabs(
                    text = text,
                    languageCode = languageCode,
                    speed = speed,
                    pitch = pitch,
                    onFinished = onFinished
                )
            } else {
                speakWithDeviceTts(text, languageCode, speed, pitch, onFinished)
            }
        }
    }

    private fun speakWithElevenLabs(
        text: String,
        languageCode: String,
        speed: Float,
        pitch: Float,
        onFinished: (() -> Unit)?,
    ) {
        _status.value = VoiceStatus.PROCESSING
        activeSynthesisJob = engineScope.launch {
            try {
                val mp3Bytes = providers.synthesizeElevenLabsSpeech(text = text)
                val tempFile = withContext(Dispatchers.IO) {
                    val file = File(context.cacheDir, "nova_tts_${UUID.randomUUID()}.mp3")
                    file.writeBytes(mp3Bytes)
                    file
                }
                currentAudioFile = tempFile

                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .build()
                    )
                    setDataSource(tempFile.absolutePath)
                    setOnPreparedListener { mp ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            try {
                                mp.playbackParams = PlaybackParams().setSpeed(speed.coerceIn(0.6f, 1.6f))
                            } catch (_: Exception) {
                            }
                        }
                        _status.value = VoiceStatus.SPEAKING
                        startSpeechAmplitudeLoop()
                        mp.start()
                    }
                    setOnCompletionListener {
                        mainHandler.post {
                            releaseMediaPlayer()
                            stopSpeechAmplitudeLoop()
                            if (_status.value == VoiceStatus.SPEAKING) {
                                _status.value = VoiceStatus.IDLE
                            }
                            onSpeechFinishedCallback?.invoke()
                        }
                    }
                    setOnErrorListener { _, what, extra ->
                        Log.w(VOICE_TAG, "ElevenLabs MediaPlayer error what=$what extra=$extra")
                        mainHandler.post {
                            releaseMediaPlayer()
                            stopSpeechAmplitudeLoop()
                            _errorMessage.value = "Neural audio playback failed; switched to device voice."
                            speakWithDeviceTts(text, languageCode, speed, pitch, onFinished)
                        }
                        true
                    }
                    prepareAsync()
                }
                mediaPlayer = player
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(VOICE_TAG, "ElevenLabs failed, falling back to device TTS", e)
                releaseMediaPlayer()
                _errorMessage.value = "ElevenLabs unavailable — using device voice."
                speakWithDeviceTts(text, languageCode, speed, pitch, onFinished)
            }
        }
    }

    private fun speakWithDeviceTts(
        text: String,
        languageCode: String,
        speed: Float,
        pitch: Float,
        onFinished: (() -> Unit)?,
    ) {
        if (!isTtsReady) {
            _status.value = VoiceStatus.IDLE
            onFinished?.invoke()
            return
        }
        val targetLocale = when (languageCode) {
            "ur" -> Locale.forLanguageTag("ur-PK")
            "hi" -> Locale.forLanguageTag("hi-IN")
            else -> Locale.US
        }
        val availability = tts?.isLanguageAvailable(targetLocale) ?: TextToSpeech.LANG_NOT_SUPPORTED
        if (availability >= TextToSpeech.LANG_AVAILABLE) {
            tts?.language = targetLocale
        } else {
            tts?.language = Locale.US
        }
        tts?.setSpeechRate(speed.coerceIn(0.6f, 1.6f))
        tts?.setPitch(pitch.coerceIn(0.7f, 1.4f))

        val cleanText = text
            .replace(Regex("[*#`_~]"), "")
            .take(3500)

        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    fun stopSpeaking() {
        mainHandler.post {
            stopSpeakingInternal()
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun release() {
        engineScope.cancel()
        mainHandler.post {
            stopSpeakingInternal()
            try {
                speechRecognizer?.destroy()
                speechRecognizer = null
                tts?.stop()
                tts?.shutdown()
                tts = null
            } catch (_: Exception) {
            }
        }
    }
}
