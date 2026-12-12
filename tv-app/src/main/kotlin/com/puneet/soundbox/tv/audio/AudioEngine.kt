package com.puneet.soundbox.tv.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.puneet.soundbox.shared.models.AnnouncementConfig
import com.puneet.soundbox.shared.models.PaymentEvent
import com.puneet.soundbox.shared.utilities.HindiSpeechSynthesizerHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.sin

class SoundManager(private val context: Context) {

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    // Synthesized dual-tone pleasant payment chime generator with guaranteed AudioTrack release
    fun playChime(volume: Float = 1.0f) {
        scope.launch {
            var track: AudioTrack? = null
            try {
                val sampleRate = 44100
                val durationMs = 450
                val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
                val buffer = ShortArray(numSamples)

                val freq1 = 880.0 // A5 note
                val freq2 = 1320.0 // E6 note harmonic

                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate
                    val envelope = (1.0 - (i.toDouble() / numSamples))
                    val sample = (sin(2.0 * Math.PI * freq1 * t) * 0.6 + sin(2.0 * Math.PI * freq2 * t) * 0.4) * envelope
                    buffer[i] = (sample * Short.MAX_VALUE * volume.coerceIn(0f, 1f)).toInt().toShort()
                }

                track = AudioTrack.Builder()
                    .setAudioAttributes(audioAttributes)
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(buffer, 0, buffer.size)
                track.play()
                delay(durationMs + 150L)
            } catch (_: Exception) {
                // Ignore transient audio hardware errors
            } finally {
                try {
                    track?.stop()
                } catch (_: Exception) {}
                try {
                    track?.release()
                } catch (_: Exception) {}
            }
        }
    }

    fun release() {
        // Tracks are released per-playback
    }
}

class VoiceManager(private val context: Context) : TextToSpeech.OnInitListener {

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var tts: TextToSpeech? = null

    @Volatile
    private var isInitialized = false
    @Volatile
    private var isInitializing = false
    @Volatile
    private var isSpeaking = false

    private val speechQueue = ConcurrentLinkedQueue<PaymentEvent>()
    private var watchdogJob: Job? = null
    private var focusRequest: AudioFocusRequest? = null
    private var currentConfig = AnnouncementConfig()

    init {
        initTts()
    }

    private fun initTts() {
        if (isInitializing) return
        isInitializing = true
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {}
        isInitialized = false
        tts = TextToSpeech(context.applicationContext, this)
    }

    fun updateConfig(config: AnnouncementConfig) {
        currentConfig = config
    }

    override fun onInit(status: Int) {
        isInitializing = false
        if (status == TextToSpeech.SUCCESS) {
            val hindiLocale = Locale("hi", "IN")
            val result = tts?.setLanguage(hindiLocale)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale("en", "IN"))
            }

            // Prefer offline Hindi voice to prevent 30-120s network synthesis stalls on TV
            try {
                val offlineVoice = tts?.voices?.firstOrNull { voice ->
                    voice.locale.language == "hi" && !voice.isNetworkConnectionRequired
                } ?: tts?.voices?.firstOrNull { voice ->
                    voice.locale.language == "en" && !voice.isNetworkConnectionRequired
                }
                if (offlineVoice != null) {
                    tts?.voice = offlineVoice
                }
            } catch (_: Exception) {}

            tts?.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )

            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    if (utteranceId == "WARMUP") return
                    isSpeaking = true
                }

                override fun onDone(utteranceId: String?) {
                    if (utteranceId == "WARMUP") return
                    finishCurrentUtterance()
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (utteranceId == "WARMUP") return
                    finishCurrentUtterance()
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    if (utteranceId == "WARMUP") return
                    finishCurrentUtterance()
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    if (utteranceId == "WARMUP") return
                    finishCurrentUtterance()
                }
            })

            // Pre-warm TTS engine so the very first payment speaks with zero delay
            try {
                tts?.speak("", TextToSpeech.QUEUE_FLUSH, null, "WARMUP")
            } catch (_: Exception) {}

            isInitialized = true
            processNextInQueue()
        } else {
            isInitialized = false
        }
    }

    private fun finishCurrentUtterance() {
        watchdogJob?.cancel()
        watchdogJob = null
        isSpeaking = false
        abandonAudioFocus()
        processNextInQueue()
    }

    fun announce(event: PaymentEvent) {
        if (!currentConfig.voiceEnabled) return
        speechQueue.offer(event)
        if (!isInitialized && !isInitializing) {
            initTts()
        } else if (!isSpeaking && isInitialized) {
            processNextInQueue()
        }
    }

    private fun processNextInQueue() {
        if (!isInitialized || isSpeaking) return
        val nextEvent = speechQueue.poll() ?: return

        isSpeaking = true
        scope.launch {
            val baseText = HindiSpeechSynthesizerHelper.generateAnnouncementText(
                event = nextEvent,
                preferredLanguage = currentConfig.language
            )

            if (baseText.isBlank()) {
                isSpeaking = false
                processNextInQueue()
                return@launch
            }

            val sponsorSuffix = if (currentConfig.language == "hi") {
                " पावर्ड बाय जैक टू जीन्स गारमेंट्स, आप के अपने दुकान।"
            } else {
                " Powered by Jack To Jeans Garments, Aap Ke Aapne Dukan."
            }
            val text = "$baseText$sponsorSuffix"

            requestAudioFocus()
            tts?.setSpeechRate(currentConfig.speechRate)
            tts?.setPitch(currentConfig.pitch)

            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, currentConfig.volume.coerceIn(0f, 1f))
                putString(TextToSpeech.Engine.KEY_FEATURE_NETWORK_SYNTHESIS, "false")
            }

            // Watchdog in case TTS engine stalls without invoking UtteranceProgressListener
            watchdogJob?.cancel()
            watchdogJob = scope.launch {
                delay(12_000L)
                if (isSpeaking) {
                    finishCurrentUtterance()
                }
            }

            val speakResult = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, nextEvent.eventId)
            if (speakResult != TextToSpeech.SUCCESS) {
                watchdogJob?.cancel()
                isSpeaking = false
                abandonAudioFocus()
                // Reinitialize TTS if engine binder died, then retry next
                initTts()
            }
        }
    }

    private fun requestAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .build()
                focusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            }
        } catch (_: Exception) {}
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
                focusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        } catch (_: Exception) {}
    }

    fun release() {
        watchdogJob?.cancel()
        abandonAudioFocus()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {}
        isInitialized = false
        isSpeaking = false
    }
}
