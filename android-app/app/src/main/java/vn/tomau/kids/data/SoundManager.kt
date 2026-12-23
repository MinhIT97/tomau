package vn.tomau.kids.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Procedural gentle sound effects (zero external assets, zero copyright risk)
 * plus optional offline TextToSpeech for Vietnamese & English vocabulary.
 */
class SoundManager(context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val toneChannel = Channel<List<Tone>>(Channel.CONFLATED)
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val viLocale = Locale("vi", "VN")
    private val enLocale = Locale.US

    private val speechSeq = AtomicLong(0L)
    @Volatile
    private var pendingBilingualEn: Pair<Long, String>? = null

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var voiceEnabled: Boolean = true

    init {
        scope.launch {
            for (tones in toneChannel) {
                playToneBlocking(tones)
            }
        }

        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                ttsReady = status == TextToSpeech.SUCCESS
                tts?.setSpeechRate(0.92f)
                tts?.setPitch(1.06f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit

                    override fun onDone(utteranceId: String?) {
                        triggerPendingEnglish(utteranceId)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        triggerPendingEnglish(utteranceId)
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        triggerPendingEnglish(utteranceId)
                    }
                })
            }
        }
    }

    private fun triggerPendingEnglish(utteranceId: String?) {
        val pending = pendingBilingualEn ?: return
        val expectedId = "vi_bilingual_${pending.first}"
        if (utteranceId != expectedId) return
        pendingBilingualEn = null
        if (!voiceEnabled || !ttsReady || speechSeq.get() != pending.first) return

        val engine = tts ?: return
        runCatching {
            val enRes = engine.setLanguage(enLocale)
            if (enRes != TextToSpeech.LANG_MISSING_DATA && enRes != TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.playSilentUtterance(220L, TextToSpeech.QUEUE_ADD, "gap_${pending.first}")
                engine.speak(pending.second, TextToSpeech.QUEUE_ADD, null, "en_bilingual_${pending.first}")
            }
        }
    }

    fun playPop() {
        if (!soundEnabled) return
        playToneSequence(listOf(Tone(520.0, 65, 0.25f, sweepToHz = 780.0)))
    }

    fun playClick() {
        if (!soundEnabled) return
        playToneSequence(listOf(Tone(660.0, 38, 0.16f, sweepToHz = 720.0)))
    }

    fun playUndo() {
        if (!soundEnabled) return
        playToneSequence(listOf(Tone(560.0, 75, 0.18f, sweepToHz = 380.0)))
    }

    fun playSparkle() {
        if (!soundEnabled) return
        playToneSequence(
            listOf(
                Tone(659.25, 80, 0.20f),
                Tone(783.99, 80, 0.22f),
                Tone(987.77, 110, 0.22f),
                Tone(1318.51, 180, 0.20f)
            )
        )
    }

    fun playCelebrate() {
        if (!soundEnabled) return
        playToneSequence(
            listOf(
                Tone(523.25, 110, 0.22f), // C5
                Tone(659.25, 110, 0.22f), // E5
                Tone(783.99, 110, 0.24f), // G5
                Tone(1046.50, 260, 0.25f) // C6
            )
        )
    }

    fun playSticker() {
        if (!soundEnabled) return
        playToneSequence(
            listOf(
                Tone(700.0, 55, 0.2f, sweepToHz = 980.0),
                Tone(980.0, 70, 0.16f, sweepToHz = 1150.0)
            )
        )
    }

    fun speak(viText: String, enText: String, language: AppLanguage) {
        if (!voiceEnabled || !ttsReady) return
        val engine = tts ?: return
        val seq = speechSeq.incrementAndGet()
        pendingBilingualEn = null
        runCatching {
            when (language) {
                AppLanguage.VI -> {
                    val result = engine.setLanguage(viLocale)
                    if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.speak(viText, TextToSpeech.QUEUE_FLUSH, null, "vi_word_$seq")
                    }
                }

                AppLanguage.EN -> {
                    val result = engine.setLanguage(enLocale)
                    if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.speak(enText, TextToSpeech.QUEUE_FLUSH, null, "en_word_$seq")
                    }
                }

                AppLanguage.BILINGUAL -> {
                    val viRes = engine.setLanguage(viLocale)
                    val viOk = viRes != TextToSpeech.LANG_MISSING_DATA && viRes != TextToSpeech.LANG_NOT_SUPPORTED
                    if (viOk) {
                        pendingBilingualEn = seq to enText
                        engine.speak(viText, TextToSpeech.QUEUE_FLUSH, null, "vi_bilingual_$seq")
                    } else {
                        val enRes = engine.setLanguage(enLocale)
                        if (enRes != TextToSpeech.LANG_MISSING_DATA && enRes != TextToSpeech.LANG_NOT_SUPPORTED) {
                            engine.speak(enText, TextToSpeech.QUEUE_FLUSH, null, "en_word_$seq")
                        }
                    }
                }
            }
        }
    }

    fun shutdown() {
        pendingBilingualEn = null
        toneChannel.close()
        scope.cancel()
        runCatching {
            tts?.stop()
            tts?.shutdown()
            tts = null
        }
    }

    private data class Tone(
        val freqHz: Double,
        val durationMs: Int,
        val volume: Float,
        val sweepToHz: Double? = null
    )

    private fun playToneSequence(tones: List<Tone>) {
        toneChannel.trySend(tones)
    }

    private suspend fun playToneBlocking(tones: List<Tone>) {
        var track: AudioTrack? = null
        try {
            val sampleRate = 22050
            val totalSamples = tones.sumOf { (sampleRate * it.durationMs) / 1000 }
            if (totalSamples <= 0) return
            val buffer = ShortArray(totalSamples)
            var offset = 0
            for (tone in tones) {
                val count = (sampleRate * tone.durationMs) / 1000
                var phase = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / count.coerceAtLeast(1)
                    val freq = if (tone.sweepToHz != null) {
                        tone.freqHz + (tone.sweepToHz - tone.freqHz) * t
                    } else {
                        tone.freqHz
                    }
                    phase += 2.0 * PI * freq / sampleRate
                    val attack = (i / (sampleRate * 0.008)).coerceAtMost(1.0)
                    val decay = exp(-t * 4.2)
                    val envelope = attack * decay
                    val sample = (sin(phase) * envelope * tone.volume * Short.MAX_VALUE)
                        .toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    buffer[offset + i] = sample.toShort()
                }
                offset += count
            }

            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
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
            val sleepMs = tones.sumOf { it.durationMs }.toLong() + 90L
            delay(sleepMs)
        } catch (_: Throwable) {
            // Ignore audio playback errors on restricted devices or cancellation
        } finally {
            runCatching { track?.stop() }
            runCatching { track?.release() }
        }
    }
}
