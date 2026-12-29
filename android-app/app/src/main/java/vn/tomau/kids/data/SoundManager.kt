package vn.tomau.kids.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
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

data class VoiceOptionInfo(
    val name: String,
    val labelVi: String,
    val labelEn: String,
    val isHighQuality: Boolean,
    val isOffline: Boolean
)

/**
 * Procedural gentle sound effects (zero external assets, zero copyright risk)
 * plus enhanced offline TextToSpeech with automatic HD/neural Voice selection,
 * natural prosody pacing, and clean text normalization for Vietnamese & English.
 */
class SoundManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val toneChannel = Channel<List<Tone>>(Channel.CONFLATED)
    private var tts: TextToSpeech? = null
    @Volatile
    private var ttsReady = false

    private val viLocale = Locale.forLanguageTag("vi-VN")
    private val enLocale = Locale.forLanguageTag("en-US")

    private val speechSeq = AtomicLong(0L)
    @Volatile
    private var pendingBilingualEn: Pair<Long, String>? = null

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var voiceEnabled: Boolean = true

    @Volatile
    private var voiceStyle: VoiceStyle = VoiceStyle.NATURAL

    @Volatile
    private var preferredViVoiceName: String = ""

    @Volatile
    private var preferredEnVoiceName: String = ""

    @Volatile
    private var cachedViVoice: Voice? = null

    @Volatile
    private var cachedEnVoice: Voice? = null

    @Volatile
    private var activeEnginePkg: String = ""

    init {
        scope.launch {
            for (tones in toneChannel) {
                playToneBlocking(tones)
            }
        }
        initTtsEngine(preferGoogle = hasGoogleTtsInstalled())
    }

    private fun hasGoogleTtsInstalled(): Boolean = runCatching {
        appContext.packageManager.getPackageInfo(GOOGLE_TTS_PACKAGE, 0)
        true
    }.getOrDefault(false)

    private fun initTtsEngine(preferGoogle: Boolean) {
        runCatching {
            val enginePkg = if (preferGoogle) GOOGLE_TTS_PACKAGE else null
            val listener = TextToSpeech.OnInitListener { status ->
                if (status != TextToSpeech.SUCCESS) {
                    if (preferGoogle) {
                        runCatching { tts?.shutdown() }
                        tts = null
                        initTtsEngine(preferGoogle = false)
                    } else {
                        ttsReady = false
                    }
                    return@OnInitListener
                }

                ttsReady = true
                activeEnginePkg = enginePkg ?: (tts?.defaultEngine ?: "")
                tts?.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                refreshSelectedVoices()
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

            tts = if (enginePkg != null) {
                TextToSpeech(appContext, listener, enginePkg)
            } else {
                TextToSpeech(appContext, listener)
            }
        }
    }

    fun applyVoicePreferences(
        style: VoiceStyle,
        viVoiceName: String,
        enVoiceName: String
    ) {
        voiceStyle = style
        preferredViVoiceName = viVoiceName
        preferredEnVoiceName = enVoiceName
        if (ttsReady) {
            refreshSelectedVoices()
        }
    }

    private fun refreshSelectedVoices() {
        val engine = tts ?: return
        runCatching {
            val voices = engine.voices.orEmpty()
            cachedViVoice = selectBestVoice(voices, viLocale, preferredViVoiceName)
            cachedEnVoice = selectBestVoice(voices, enLocale, preferredEnVoiceName)
        }
    }

    private fun selectBestVoice(
        voices: Set<Voice>,
        targetLocale: Locale,
        preferredName: String
    ): Voice? {
        val matching = voices.filter {
            it.locale.language.equals(targetLocale.language, ignoreCase = true)
        }
        if (matching.isEmpty()) return null

        if (preferredName.isNotBlank()) {
            matching.firstOrNull { it.name == preferredName }?.let { return it }
        }

        return matching.maxByOrNull { voice ->
            var score = 0
            if (!voice.isNetworkConnectionRequired) score += 1000
            if (voice.locale.country.equals(targetLocale.country, ignoreCase = true)) score += 200
            score += voice.quality // QUALITY_VERY_HIGH = 500, HIGH = 400, NORMAL = 300, LOW = 200
            val lower = voice.name.lowercase(Locale.ROOT)
            if (lower.contains("-x-")) score += 45 // Google neural/HD voice variants
            if (lower.contains("network") || lower.contains("legacy")) score -= 35
            score
        }
    }

    fun availableVoicesFor(isVietnamese: Boolean): List<VoiceOptionInfo> {
        val engine = tts ?: return emptyList()
        val langCode = if (isVietnamese) "vi" else "en"
        val targetCountry = if (isVietnamese) "VN" else "US"
        val list = runCatching {
            engine.voices.orEmpty()
                .filter { it.locale.language.equals(langCode, ignoreCase = true) }
                .sortedWith(
                    compareByDescending<Voice> { !it.isNetworkConnectionRequired }
                        .thenByDescending { it.locale.country.equals(targetCountry, ignoreCase = true) }
                        .thenByDescending { it.quality }
                        .thenBy { it.name }
                )
        }.getOrDefault(emptyList())

        return list.mapIndexed { idx, v ->
            val hq = v.quality >= Voice.QUALITY_HIGH
            val offline = !v.isNetworkConnectionRequired
            val tagVi = buildString {
                append(if (isVietnamese) "Giọng Việt ${idx + 1}" else "Giọng Anh ${idx + 1}")
                if (v.locale.country.isNotBlank()) append(" (${v.locale.country})")
                if (hq) append(" · HD")
                if (!offline) append(" · Mạng")
            }
            val tagEn = buildString {
                append(if (isVietnamese) "Vietnamese ${idx + 1}" else "English ${idx + 1}")
                if (v.locale.country.isNotBlank()) append(" (${v.locale.country})")
                if (hq) append(" · HD")
                if (!offline) append(" · Online")
            }
            VoiceOptionInfo(
                name = v.name,
                labelVi = tagVi,
                labelEn = tagEn,
                isHighQuality = hq,
                isOffline = offline
            )
        }
    }

    fun activeVoiceSummary(
        isVietnamese: Boolean,
        language: AppLanguage,
        preferredOverride: String? = null
    ): String {
        val options = availableVoicesFor(isVietnamese)
        if (!preferredOverride.isNullOrBlank()) {
            options.find { it.name == preferredOverride }?.let {
                return language.primary(it.labelVi, it.labelEn)
            }
        }
        val selected = if (isVietnamese) cachedViVoice else cachedEnVoice
        if (selected == null) {
            return language.primary("Mặc định hệ thống", "System Default")
        }
        val found = options.find { it.name == selected.name }
        if (found != null) {
            return language.primary(found.labelVi, found.labelEn)
        }
        val hqTag = if (selected.quality >= Voice.QUALITY_HIGH) " · HD" else ""
        return "${selected.locale.displayCountry.ifBlank { selected.locale.language }}$hqTag"
    }

    fun hasHighQualityViVoice(): Boolean {
        val v = cachedViVoice ?: return false
        return v.quality >= Voice.QUALITY_HIGH && !v.isNetworkConnectionRequired
    }

    fun isUsingGoogleTts(): Boolean = activeEnginePkg == GOOGLE_TTS_PACKAGE

    private fun applyProsody(engine: TextToSpeech, text: String) {
        val style = voiceStyle
        val isShortVocab = text.length <= 18
        val effectiveRate = if (isShortVocab) {
            (style.rate * 0.96f).coerceIn(0.75f, 1.15f)
        } else {
            style.rate
        }
        engine.setSpeechRate(effectiveRate)
        engine.setPitch(style.pitch)
    }

    private fun applyLanguageOrVoice(engine: TextToSpeech, isVietnamese: Boolean): Boolean {
        val voice = if (isVietnamese) cachedViVoice else cachedEnVoice
        if (voice != null) {
            val res = engine.setVoice(voice)
            if (res != TextToSpeech.ERROR &&
                res != TextToSpeech.LANG_MISSING_DATA &&
                res != TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                return true
            }
        }
        val fallback = if (isVietnamese) viLocale else enLocale
        val res = engine.setLanguage(fallback)
        return res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
    }

    private fun triggerPendingEnglish(utteranceId: String?) {
        val pending = pendingBilingualEn ?: return
        val expectedId = "vi_bilingual_${pending.first}"
        if (utteranceId != expectedId) return
        pendingBilingualEn = null
        if (!voiceEnabled || !ttsReady || speechSeq.get() != pending.first) return

        val engine = tts ?: return
        runCatching {
            if (applyLanguageOrVoice(engine, isVietnamese = false)) {
                applyProsody(engine, pending.second)
                engine.playSilentUtterance(320L, TextToSpeech.QUEUE_ADD, "gap_${pending.first}")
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
        val (rawVi, rawEn) = splitBilingualIfCombined(viText, enText)
        val cleanVi = normalizeForSpeech(rawVi, isVietnamese = true)
        val cleanEn = normalizeForSpeech(rawEn, isVietnamese = false)
        if (cleanVi.isBlank() && cleanEn.isBlank()) return

        val seq = speechSeq.incrementAndGet()
        pendingBilingualEn = null
        runCatching {
            when (language) {
                AppLanguage.VI -> {
                    if (cleanVi.isNotBlank() && applyLanguageOrVoice(engine, isVietnamese = true)) {
                        applyProsody(engine, cleanVi)
                        engine.speak(cleanVi, TextToSpeech.QUEUE_FLUSH, null, "vi_word_$seq")
                    }
                }

                AppLanguage.EN -> {
                    if (cleanEn.isNotBlank() && applyLanguageOrVoice(engine, isVietnamese = false)) {
                        applyProsody(engine, cleanEn)
                        engine.speak(cleanEn, TextToSpeech.QUEUE_FLUSH, null, "en_word_$seq")
                    }
                }

                AppLanguage.BILINGUAL -> {
                    val viOk = cleanVi.isNotBlank() && applyLanguageOrVoice(engine, isVietnamese = true)
                    if (viOk) {
                        if (cleanEn.isNotBlank() && cleanEn != cleanVi) {
                            pendingBilingualEn = seq to cleanEn
                        }
                        applyProsody(engine, cleanVi)
                        engine.speak(cleanVi, TextToSpeech.QUEUE_FLUSH, null, "vi_bilingual_$seq")
                    } else if (cleanEn.isNotBlank() && applyLanguageOrVoice(engine, isVietnamese = false)) {
                        applyProsody(engine, cleanEn)
                        engine.speak(cleanEn, TextToSpeech.QUEUE_FLUSH, null, "en_word_$seq")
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

    companion object {
        const val GOOGLE_TTS_PACKAGE = "com.google.android.tts"

        private val EMOJI_OR_SYMBOL_REGEX = Regex("""[\p{So}\p{Cs}]+""")
        private val MULTI_SPACE_REGEX = Regex("""\s{2,}""")
        private val SPACE_BEFORE_PUNCT_REGEX = Regex("""\s+([,.;!?])""")

        fun splitBilingualIfCombined(viText: String, enText: String): Pair<String, String> {
            val trimmedVi = viText.trim()
            val trimmedEn = enText.trim()
            if (trimmedVi == trimmedEn && trimmedVi.contains(" · ")) {
                val parts = trimmedVi.split(" · ", limit = 2)
                if (parts.size == 2) {
                    return parts[0].trim() to parts[1].trim()
                }
            }
            return trimmedVi to trimmedEn
        }

        fun normalizeForSpeech(raw: String, isVietnamese: Boolean): String {
            var s = raw.trim()
            if (s.isEmpty()) return ""
            s = s.replace("★", if (isVietnamese) " sao" else " stars")
            s = s.replace(" · ", ", ")
                .replace("·", ", ")
                .replace(" – ", ", ")
                .replace(" — ", ", ")
                .replace("/", ", ")
            s = EMOJI_OR_SYMBOL_REGEX.replace(s, " ")
            s = SPACE_BEFORE_PUNCT_REGEX.replace(s, "$1")
            s = MULTI_SPACE_REGEX.replace(s, " ")
            return s.trim().trimEnd(',', ';')
        }
    }
}
