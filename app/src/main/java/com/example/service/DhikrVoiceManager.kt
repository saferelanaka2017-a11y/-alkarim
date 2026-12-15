package com.example.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

enum class DhikrVoiceProfile(
    val id: String,
    val arabicTitle: String,
    val subtitleAr: String,
    val preferredPitch: Float,
    val preferredRate: Float
) {
    BUILTIN_SALAWAT(
        id = "builtin_salawat",
        arabicTitle = "الصوت الافتراضي (مدمج)",
        subtitleAr = "التسجيل الصوتي المعتمد «اللهم صلِّ وسلم على نبينا محمد» بدون إنترنت",
        preferredPitch = 1.0f,
        preferredRate = 1.0f
    ),
    EGYPTIAN_MALE(
        id = "egyptian_male",
        arabicTitle = "صوت رجل مصري (ar-EG)",
        subtitleAr = "لهجة مصرية رخيمة ونبرة رجولية واضحة (الصوت المصري)",
        preferredPitch = 0.78f,
        preferredRate = 0.85f
    ),
    CLASSIC_CALM(
        id = "classic_calm",
        arabicTitle = "نبرة مصرية هادئة (ar-EG)",
        subtitleAr = "إلقاء مصري هادئ ومتزن لذكر الله وتنبيهات الصلاة",
        preferredPitch = 0.96f,
        preferredRate = 0.88f
    ),
    DEEP_KHASHIE(
        id = "deep_khashie",
        arabicTitle = "صوت مصري خاشع عميق (ar-EG)",
        subtitleAr = "نبرة مصرية وقورة عميقة للخشوع والتدبر",
        preferredPitch = 0.70f,
        preferredRate = 0.78f
    ),
    ALAFASY(
        id = "mishary_alafasy",
        arabicTitle = "بصوت الشيخ مشاري راشد العفاسي",
        subtitleAr = "أداء مجود واضح لكل ذكر مع تشغيل تلاوة الشيخ مشاري للآيات القرآنية",
        preferredPitch = 0.86f,
        preferredRate = 0.84f
    );

    companion object {
        fun fromId(id: String?): DhikrVoiceProfile =
            entries.firstOrNull { it.id == id } ?: BUILTIN_SALAWAT
    }
}

data class ArabicVoiceSelectionResult(
    val arabicSupported: Boolean,
    val selectedVoice: Voice?,
    val hasEgyptianVoice: Boolean,
    val isMaleMatched: Boolean,
    val displayLabel: String
)

object ArabicTtsVoiceSelector {

    private val femaleTokens = listOf(
        "female", "woman", "hoda", "salma", "leila", "laila",
        "sara", "rana", "amira", "zeina", "arz", "_f", "-f-"
    )

    private val maleTokens = listOf(
        "male", "man", "ard", "erd", "ebd", "tarik", "tarek",
        "maged", "ahmed", "omar", "khaled", "mustafa", "hassan",
        "shaker", "naay", "_m", "-m-"
    )

    fun isArabicVoice(voice: Voice): Boolean =
        voice.locale?.language.orEmpty().equals("ar", ignoreCase = true)

    fun isGulfOrStandardArabicVoice(voice: Voice): Boolean {
        if (!isArabicVoice(voice)) return false
        val country = voice.locale?.country.orEmpty().uppercase(Locale.US)
        return country in setOf("KW", "SA", "AE", "QA", "BH", "OM", "XA", "")
    }

    fun isEgyptianVoice(voice: Voice): Boolean {
        if (!isArabicVoice(voice)) return false
        val country = voice.locale?.country.orEmpty().uppercase(Locale.US)
        val lowerName = voice.name.lowercase(Locale.US)
        return country == "EG" ||
            lowerName.contains("-eg-") ||
            lowerName.contains("_eg_") ||
            lowerName.contains("egypt")
    }

    fun selectBestVoice(voices: Collection<Voice>?, profile: DhikrVoiceProfile): Voice? {
        if (voices.isNullOrEmpty()) return null
        val arabicVoices = voices.filter { voice ->
            val notInstalled = voice.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) == true
            isArabicVoice(voice) && !notInstalled
        }
        if (arabicVoices.isEmpty()) return null

        val egyptianOnly = arabicVoices.filter(::isEgyptianVoice)
        val pool = if (profile == DhikrVoiceProfile.ALAFASY) {
            arabicVoices
        } else {
            egyptianOnly.ifEmpty { return null }
        }

        return pool.maxByOrNull { voice ->
            scoreVoice(voice, profile)
        }
    }

    internal fun scoreVoice(voice: Voice, profile: DhikrVoiceProfile): Int {
        var score = 0
        val lowerName = voice.name.lowercase(Locale.US)
        val country = voice.locale?.country.orEmpty().uppercase(Locale.US)

        if (!voice.isNetworkConnectionRequired) score += 25
        if (voice.quality >= Voice.QUALITY_HIGH) score += 20

        if (profile == DhikrVoiceProfile.ALAFASY) {
            when (country) {
                "KW" -> score += 140
                "SA" -> score += 120
                "AE", "QA", "BH", "OM" -> score += 105
                "XA", "" -> score += 95
                "EG" -> score += 70
                else -> score += 60
            }
        } else if (isEgyptianVoice(voice)) {
            score += if (profile == DhikrVoiceProfile.EGYPTIAN_MALE) 120 else 80
        }

        val isMaleHint = maleTokens.any { lowerName.contains(it) } ||
            voice.features?.any { it.contains("male", ignoreCase = true) && !it.contains("female", ignoreCase = true) } == true
        val isFemaleHint = femaleTokens.any { lowerName.contains(it) } ||
            voice.features?.any { it.contains("female", ignoreCase = true) } == true

        if (profile == DhikrVoiceProfile.ALAFASY ||
            profile == DhikrVoiceProfile.EGYPTIAN_MALE ||
            profile == DhikrVoiceProfile.DEEP_KHASHIE
        ) {
            if (isMaleHint) score += 90
            if (isFemaleHint) score -= 95
        }

        return score
    }

    fun selectAndApply(engine: TextToSpeech, profile: DhikrVoiceProfile): ArabicVoiceSelectionResult {
        val availableVoices = runCatching { engine.voices }.getOrNull()
        val bestVoice = selectBestVoice(availableVoices, profile)

        val candidateLocales = if (profile == DhikrVoiceProfile.ALAFASY) {
            listOf(
                Locale.forLanguageTag("ar-KW"),
                Locale.forLanguageTag("ar-SA"),
                Locale.forLanguageTag("ar-AE"),
                Locale("ar", "SA"),
                Locale("ar", "EG"),
                Locale("ar")
            )
        } else {
            listOf(
                Locale.forLanguageTag("ar-EG"),
                Locale("ar", "EG"),
                Locale("ar", "SA"),
                Locale("ar")
            )
        }

        var arabicSupported = false
        if (bestVoice != null) {
            val res = runCatching { engine.setVoice(bestVoice) }.getOrNull()
            if (res == TextToSpeech.SUCCESS) {
                arabicSupported = true
            }
        }

        if (!arabicSupported) {
            for (loc in candidateLocales) {
                val res = runCatching { engine.setLanguage(loc) }.getOrElse { TextToSpeech.LANG_NOT_SUPPORTED }
                if (res >= TextToSpeech.LANG_AVAILABLE) {
                    arabicSupported = true
                    break
                }
            }
        }

        val voiceNameLower = bestVoice?.name?.lowercase(Locale.US).orEmpty()
        val isMaleVoice = maleTokens.any { voiceNameLower.contains(it) }
        val isEgyptianVoiceMatched = bestVoice?.let(::isEgyptianVoice) == true

        val targetPitch = if (isMaleVoice && profile != DhikrVoiceProfile.CLASSIC_CALM) {
            (profile.preferredPitch + 0.06f).coerceAtMost(0.92f)
        } else {
            profile.preferredPitch
        }

        runCatching {
            engine.setSpeechRate(profile.preferredRate)
            engine.setPitch(targetPitch)
            engine.setAudioAttributes(
                AlarmVolumeController.alarmAudioAttributes(AudioAttributes.CONTENT_TYPE_SPEECH)
            )
        }

        val label = when {
            !arabicSupported -> "ثبّت حزمة النطق العربي من إعدادات الجهاز (بدون موسيقى)"
            profile == DhikrVoiceProfile.ALAFASY -> "صوت الشيخ مشاري راشد العفاسي"
            profile == DhikrVoiceProfile.EGYPTIAN_MALE -> "صوت رجل مصري (ar-EG)"
            profile == DhikrVoiceProfile.CLASSIC_CALM -> "نبرة مصرية هادئة (ar-EG)"
            profile == DhikrVoiceProfile.DEEP_KHASHIE -> "صوت مصري خاشع عميق (ar-EG)"
            else -> "صوت عربي واضح"
        }

        return ArabicVoiceSelectionResult(
            arabicSupported = arabicSupported,
            selectedVoice = bestVoice,
            hasEgyptianVoice = isEgyptianVoiceMatched,
            isMaleMatched = isMaleVoice,
            displayLabel = label
        )
    }
}

data class DhikrVoiceState(
    val isSpeaking: Boolean = false,
    val activeTag: String? = null,
    val activePhrase: String? = null,
    val activeProfile: DhikrVoiceProfile = DhikrVoiceProfile.BUILTIN_SALAWAT,
    val ttsReady: Boolean = false,
    val arabicTtsSupported: Boolean = false,
    val hasEgyptianVoice: Boolean = false,
    val needsArabicVoiceInstall: Boolean = false,
    val detectedVoiceLabel: String? = null,
    val statusMessage: String? = null
)

data class AlafasyAudioDownloadState(
    val isDownloading: Boolean = false,
    val downloadedCount: Int = 0,
    val totalCount: Int = 0,
    val cachedTracksCount: Int = 0,
    val hasMorningTrack: Boolean = false,
    val hasEveningTrack: Boolean = false,
    val statusMessage: String? = null
)

class DhikrVoiceManager(private val context: Context) {

    private val _voiceState = MutableStateFlow(DhikrVoiceState())
    val voiceState: StateFlow<DhikrVoiceState> = _voiceState.asStateFlow()

    private val _alafasyDownloadState = MutableStateFlow(AlafasyAudioDownloadState())
    val alafasyDownloadState: StateFlow<AlafasyAudioDownloadState> = _alafasyDownloadState.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val playbackGeneration = AtomicInteger(0)

    private var tts: TextToSpeech? = null
    private var ttsWatchdogJob: Job? = null
    private var downloadJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var pendingPhrase: String? = null
    private var pendingTag: String? = null
    private var pendingProfile: DhikrVoiceProfile = DhikrVoiceProfile.BUILTIN_SALAWAT
    private var appliedProfile: DhikrVoiceProfile? = null
    private var ttsInitializing: Boolean = false

    private val voiceDir: File
        get() = File(context.filesDir, "dhikr_voice").apply { if (!exists()) mkdirs() }

    private val alafasyDir: File
        get() = File(voiceDir, "alafasy").apply { if (!exists()) mkdirs() }

    init {
        refreshAlafasyCacheSummary()
    }

    fun refreshAlafasyCacheSummary() {
        val dir = alafasyDir
        val files = dir.listFiles()?.filter { it.isFile && it.length() > 1024L }.orEmpty()
        val hasMorning = File(dir, ALAFASY_MORNING_FILE).let { it.exists() && it.length() > 10_000L }
        val hasEvening = File(dir, ALAFASY_EVENING_FILE).let { it.exists() && it.length() > 10_000L }
        _alafasyDownloadState.update {
            it.copy(
                cachedTracksCount = files.size,
                hasMorningTrack = hasMorning,
                hasEveningTrack = hasEvening
            )
        }
    }

    private fun ensureTtsInitialized(
        profile: DhikrVoiceProfile,
        onReady: (() -> Unit)? = null
    ) {
        val currentEngine = tts
        if (_voiceState.value.ttsReady && currentEngine != null) {
            if (appliedProfile != profile) {
                val selection = ArabicTtsVoiceSelector.selectAndApply(currentEngine, profile)
                appliedProfile = profile
                _voiceState.update {
                    it.copy(
                        activeProfile = profile,
                        arabicTtsSupported = selection.arabicSupported,
                        hasEgyptianVoice = selection.hasEgyptianVoice,
                        needsArabicVoiceInstall = !selection.arabicSupported,
                        detectedVoiceLabel = selection.displayLabel
                    )
                }
            }
            onReady?.invoke()
            return
        }
        if (ttsInitializing) return
        ttsInitializing = true
        val genAtInit = playbackGeneration.get()

        ttsWatchdogJob?.cancel()
        ttsWatchdogJob = scope.launch {
            delay(6_000L)
            if (ttsInitializing) {
                ttsInitializing = false
                val queued = pendingPhrase
                val queuedTag = pendingTag
                pendingPhrase = null
                pendingTag = null
                if (queued != null && genAtInit == playbackGeneration.get()) {
                    playBuiltInChimeFallback(
                        phrase = queued,
                        tag = queuedTag,
                        message = "تم تشغيل صوت الذكر المدمج"
                    )
                }
            }
        }

        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                scope.launch {
                    ttsInitializing = false
                    ttsWatchdogJob?.cancel()
                    if (status == TextToSpeech.SUCCESS) {
                        val engine = tts
                        if (engine != null) {
                            runCatching {
                                engine.setAudioAttributes(
                                    AlarmVolumeController.alarmAudioAttributes(AudioAttributes.CONTENT_TYPE_SPEECH)
                                )
                            }
                            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                                override fun onStart(utteranceId: String?) {
                                    _voiceState.update { it.copy(isSpeaking = true) }
                                }

                                override fun onDone(utteranceId: String?) {
                                    _voiceState.update {
                                        it.copy(isSpeaking = false, activeTag = null, activePhrase = null)
                                    }
                                }

                                @Deprecated("Deprecated in Java")
                                override fun onError(utteranceId: String?) {
                                    _voiceState.update {
                                        it.copy(isSpeaking = false, activeTag = null, activePhrase = null)
                                    }
                                }
                            })
                        }

                        val targetProfile = pendingProfile
                        val selection = if (engine != null) {
                            withContext(Dispatchers.IO) {
                                ArabicTtsVoiceSelector.selectAndApply(engine, targetProfile)
                            }
                        } else {
                            ArabicVoiceSelectionResult(
                                arabicSupported = false,
                                selectedVoice = null,
                                hasEgyptianVoice = false,
                                isMaleMatched = false,
                                displayLabel = targetProfile.arabicTitle
                            )
                        }
                        appliedProfile = targetProfile

                        _voiceState.update {
                            it.copy(
                                ttsReady = true,
                                activeProfile = targetProfile,
                                arabicTtsSupported = selection.arabicSupported,
                                hasEgyptianVoice = selection.hasEgyptianVoice,
                                needsArabicVoiceInstall = !selection.arabicSupported,
                                detectedVoiceLabel = selection.displayLabel
                            )
                        }

                        val queued = pendingPhrase
                        val queuedTag = pendingTag
                        pendingPhrase = null
                        pendingTag = null
                        if (queued != null && genAtInit == playbackGeneration.get()) {
                            if (selection.arabicSupported) {
                                speakWithTts(queued, queuedTag, targetProfile)
                            } else {
                                playBuiltInChimeFallback(
                                    phrase = queued,
                                    tag = queuedTag,
                                    message = "ثبّت حزمة الصوت العربي (مصر ar-EG) من إعدادات النطق أو استورد مقطعاً بصوت مصري"
                                )
                            }
                        } else if (genAtInit == playbackGeneration.get()) {
                            onReady?.invoke()
                        }
                    } else {
                        _voiceState.update {
                            it.copy(
                                ttsReady = false,
                                arabicTtsSupported = false,
                                needsArabicVoiceInstall = true
                            )
                        }
                        val queued = pendingPhrase
                        val queuedTag = pendingTag
                        pendingPhrase = null
                        pendingTag = null
                        if (queued != null && genAtInit == playbackGeneration.get()) {
                            playBuiltInChimeFallback(
                                phrase = queued,
                                tag = queuedTag,
                                message = "تم تشغيل صوت الذكر المدمج — يمكنك استيراد مقطع صوتي مخصص من الجهاز"
                            )
                        }
                    }
                }
            }
        } catch (_: Exception) {
            ttsInitializing = false
            ttsWatchdogJob?.cancel()
            _voiceState.update { it.copy(ttsReady = false, arabicTtsSupported = false) }
            val queued = pendingPhrase
            val queuedTag = pendingTag
            pendingPhrase = null
            pendingTag = null
            if (queued != null && genAtInit == playbackGeneration.get()) {
                playBuiltInChimeFallback(
                    phrase = queued,
                    tag = queuedTag,
                    message = "تم تشغيل صوت الذكر المدمج"
                )
            }
        }
    }

    fun toggleSpeak(
        phrase: String,
        customFilePath: String? = null,
        tag: String? = null,
        profile: DhikrVoiceProfile = DhikrVoiceProfile.BUILTIN_SALAWAT
    ) {
        val current = _voiceState.value
        if (current.isSpeaking && (tag == null || current.activeTag == tag)) {
            stop()
            return
        }
        speak(phrase = phrase, customFilePath = customFilePath, tag = tag, profile = profile)
    }

    fun toggleRawResource(
        rawResId: Int,
        phrase: String,
        tag: String? = null,
        profile: DhikrVoiceProfile = DhikrVoiceProfile.EGYPTIAN_MALE
    ) {
        val current = _voiceState.value
        if (current.isSpeaking && (tag == null || current.activeTag == tag)) {
            stop()
            return
        }
        stop()
        val generation = playbackGeneration.get()
        playRawResource(
            generation = generation,
            rawResId = rawResId,
            phrase = phrase,
            tag = tag,
            profile = profile,
            message = null
        )
    }

    fun speak(
        phrase: String = DEFAULT_SALAWAT_PHRASE,
        customFilePath: String? = null,
        tag: String? = null,
        profile: DhikrVoiceProfile = DhikrVoiceProfile.BUILTIN_SALAWAT
    ) {
        stop()
        val generation = playbackGeneration.get()
        val cleanPhrase = phrase.trim().ifEmpty { DEFAULT_SALAWAT_PHRASE }
        val customFile = customFilePath
            ?.takeIf { it.isNotBlank() }
            ?.let(::File)
            ?.takeIf { it.exists() && it.length() > 0L }

        if (customFile != null) {
            playFileWithMediaPlayer(generation, customFile, cleanPhrase, tag, profile)
            return
        }

        val isSalawat = cleanPhrase.contains("اللهم صل")
        if (profile == DhikrVoiceProfile.BUILTIN_SALAWAT && isSalawat) {
            playRawResource(
                generation = generation,
                rawResId = R.raw.salawat_default_voice,
                phrase = cleanPhrase,
                tag = tag,
                profile = profile,
                message = null
            )
            return
        }

        if (profile == DhikrVoiceProfile.ALAFASY) {
            val ayahCodes = alafasyQuranVerseCodesForPhrase(cleanPhrase)
            if (ayahCodes.isNotEmpty()) {
                playOrDownloadAlafasyVerses(
                    generation = generation,
                    ayahCodes = ayahCodes,
                    phrase = cleanPhrase,
                    tag = tag
                )
                return
            }
            val cachedWav = cachedAlafasySpeechFile(cleanPhrase)
            if (cachedWav.exists() && cachedWav.length() > 1024L) {
                playFileWithMediaPlayer(generation, cachedWav, cleanPhrase, tag, DhikrVoiceProfile.ALAFASY)
                return
            }
        }

        val effectiveTtsProfile = if (profile == DhikrVoiceProfile.BUILTIN_SALAWAT) {
            DhikrVoiceProfile.ALAFASY
        } else {
            profile
        }
        pendingProfile = effectiveTtsProfile

        val state = _voiceState.value
        val engine = tts
        if (state.ttsReady && engine != null) {
            if (appliedProfile != effectiveTtsProfile) {
                val selection = ArabicTtsVoiceSelector.selectAndApply(engine, effectiveTtsProfile)
                appliedProfile = effectiveTtsProfile
                _voiceState.update {
                    it.copy(
                        activeProfile = effectiveTtsProfile,
                        arabicTtsSupported = selection.arabicSupported,
                        hasEgyptianVoice = selection.hasEgyptianVoice,
                        needsArabicVoiceInstall = !selection.arabicSupported,
                        detectedVoiceLabel = selection.displayLabel
                    )
                }
            }
            if (_voiceState.value.arabicTtsSupported) {
                speakWithTts(cleanPhrase, tag, effectiveTtsProfile)
                if (effectiveTtsProfile == DhikrVoiceProfile.ALAFASY) {
                    queueBackgroundSynthesize(cleanPhrase)
                }
            } else {
                playBuiltInChimeFallback(
                    phrase = cleanPhrase,
                    tag = tag,
                    message = "ثبّت حزمة الصوت العربي من إعدادات الجهاز لنطق الأذكار أو استورد مقطعاً"
                )
            }
        } else {
            pendingPhrase = cleanPhrase
            pendingTag = tag
            _voiceState.update {
                it.copy(
                    isSpeaking = true,
                    activeTag = tag,
                    activePhrase = cleanPhrase,
                    activeProfile = effectiveTtsProfile,
                    statusMessage = null
                )
            }
            ensureTtsInitialized(effectiveTtsProfile)
        }
    }

    private fun cachedAlafasySpeechFile(phrase: String): File {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(phrase.toByteArray(Charsets.UTF_8))
            .take(8)
            .joinToString("") { "%02x".format(it) }
        return File(alafasyDir, "alafasy_dhikr_$digest.wav")
    }

    private fun queueBackgroundSynthesize(phrase: String) {
        val target = cachedAlafasySpeechFile(phrase)
        if (target.exists() && target.length() > 1024L) return
        val engine = tts ?: return
        scope.launch(Dispatchers.IO) {
            runCatching {
                val tmp = File(alafasyDir, "${target.name}.tmp")
                val params = Bundle().apply {
                    putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "synth_${target.name}")
                }
                val res = engine.synthesizeToFile(sanitizeArabicForSpeech(phrase), params, tmp, "synth_${target.name}")
                if (res == TextToSpeech.SUCCESS) {
                    delay(900L)
                    if (tmp.exists() && tmp.length() > 1024L) {
                        if (target.exists()) target.delete()
                        tmp.renameTo(target)
                        refreshAlafasyCacheSummary()
                    } else {
                        tmp.delete()
                    }
                } else {
                    tmp.delete()
                }
            }
        }
    }

    fun playAlafasyFullSession(isMorning: Boolean) {
        val tag = if (isMorning) "alafasy_morning_full" else "alafasy_evening_full"
        val current = _voiceState.value
        if (current.isSpeaking && current.activeTag == tag) {
            stop()
            return
        }
        stop()
        val generation = playbackGeneration.get()
        val label = if (isMorning) "أذكار الصباح كاملة — مشاري راشد العفاسي" else "أذكار المساء كاملة — مشاري راشد العفاسي"
        val fileName = if (isMorning) ALAFASY_MORNING_FILE else ALAFASY_EVENING_FILE
        val cacheFile = File(alafasyDir, fileName)
        if (cacheFile.exists() && cacheFile.length() > 10_000L) {
            playFileWithMediaPlayer(generation, cacheFile, label, tag, DhikrVoiceProfile.ALAFASY)
            return
        }
        _voiceState.update {
            it.copy(
                isSpeaking = true,
                activeTag = tag,
                activePhrase = label,
                activeProfile = DhikrVoiceProfile.ALAFASY,
                statusMessage = "جاري تحميل وتشغيل $label..."
            )
        }
        scope.launch {
            val file = withContext(Dispatchers.IO) {
                downloadAlafasyArchiveSessionTrack(isMorning = isMorning)
            }
            refreshAlafasyCacheSummary()
            if (generation != playbackGeneration.get()) return@launch
            if (file != null && file.exists() && file.length() > 10_000L) {
                playFileWithMediaPlayer(generation, file, label, tag, DhikrVoiceProfile.ALAFASY)
            } else {
                _voiceState.update {
                    it.copy(
                        isSpeaking = false,
                        activeTag = null,
                        activePhrase = null,
                        statusMessage = "تعذّر تحميل تسجيل أذكار الصباح والمساء الآن — تأكد من الاتصال بالإنترنت"
                    )
                }
            }
        }
    }

    fun downloadAlafasyAdhkarPack(phrases: List<String>) {
        if (downloadJob?.isActive == true) return
        downloadJob = scope.launch {
            val quranCodes = listOf(
                "002255", "002201", "002285", "002286",
                "112001", "112002", "112003", "112004",
                "113001", "113002", "113003", "113004", "113005",
                "114001", "114002", "114003", "114004", "114005", "114006",
                "003008", "020025", "020026", "021087"
            )
            val uniquePhrases = phrases.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            val totalSteps = quranCodes.size + 2 + uniquePhrases.size
            var completed = 0

            _alafasyDownloadState.update {
                it.copy(
                    isDownloading = true,
                    downloadedCount = 0,
                    totalCount = totalSteps,
                    statusMessage = "جاري تحميل صوت الشيخ مشاري راشد العفاسي..."
                )
            }

            withContext(Dispatchers.IO) {
                // 1. Download authentic Quranic verses in Alafasy voice
                for (code in quranCodes) {
                    val dest = File(alafasyDir, "alafasy_$code.mp3")
                    if (!dest.exists() || dest.length() <= 1024L) {
                        downloadFile("https://everyayah.com/data/Alafasy_128kbps/$code.mp3", dest)
                    }
                    completed++
                    _alafasyDownloadState.update { it.copy(downloadedCount = completed) }
                }

                // 2. Download authentic Morning & Evening full Alafasy Adhkar tracks
                downloadAlafasyArchiveSessionTrack(isMorning = true)
                completed++
                _alafasyDownloadState.update { it.copy(downloadedCount = completed) }

                downloadAlafasyArchiveSessionTrack(isMorning = false)
                completed++
                _alafasyDownloadState.update { it.copy(downloadedCount = completed) }
            }

            // 3. Ensure Arabic TTS ready for Alafasy offline phrase synthesis caching
            ensureTtsInitialized(DhikrVoiceProfile.ALAFASY)
            withContext(Dispatchers.IO) {
                val engine = tts
                for (phrase in uniquePhrases) {
                    val dest = cachedAlafasySpeechFile(phrase)
                    if (engine != null && _voiceState.value.arabicTtsSupported && (!dest.exists() || dest.length() <= 1024L)) {
                        val tmp = File(alafasyDir, "${dest.name}.tmp")
                        val params = Bundle().apply {
                            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "pack_${dest.name}")
                        }
                        val ok = runCatching {
                            engine.synthesizeToFile(sanitizeArabicForSpeech(phrase), params, tmp, "pack_${dest.name}") == TextToSpeech.SUCCESS
                        }.getOrDefault(false)
                        if (ok) {
                            delay(350L)
                            if (tmp.exists() && tmp.length() > 1024L) {
                                if (dest.exists()) dest.delete()
                                tmp.renameTo(dest)
                            } else {
                                tmp.delete()
                            }
                        } else {
                            tmp.delete()
                        }
                    }
                    completed++
                    _alafasyDownloadState.update { it.copy(downloadedCount = completed) }
                }
            }

            refreshAlafasyCacheSummary()
            _alafasyDownloadState.update {
                it.copy(
                    isDownloading = false,
                    downloadedCount = totalSteps,
                    totalCount = totalSteps,
                    statusMessage = "تم حفظ ملفات صوت الشيخ مشاري راشد للعمل بدون إنترنت (${it.cachedTracksCount} ملفاً)"
                )
            }
        }
    }

    private fun downloadAlafasyArchiveSessionTrack(isMorning: Boolean): File? {
        val target = File(alafasyDir, if (isMorning) ALAFASY_MORNING_FILE else ALAFASY_EVENING_FILE)
        if (target.exists() && target.length() > 10_000L) return target
        val identifiers = listOf("adkar_sabah_masae_safar", "AZKAR_MICHARY")
        for (id in identifiers) {
            val directUrl = resolveArchiveMp3Url(id, isMorning) ?: continue
            if (downloadFile(directUrl, target) && target.length() > 10_000L) {
                return target
            }
        }
        return null
    }

    private fun resolveArchiveMp3Url(identifier: String, isMorning: Boolean): String? {
        return try {
            val conn = (java.net.URL("https://archive.org/metadata/$identifier/files").openConnection() as java.net.HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 10000
                setRequestProperty("User-Agent", "Alkarim-Miqat-Player")
            }
            conn.connect()
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = org.json.JSONObject(body)
            val result = json.optJSONArray("result") ?: return null
            val mp3Names = mutableListOf<String>()
            for (i in 0 until result.length()) {
                val obj = result.optJSONObject(i) ?: continue
                val name = obj.optString("name", "")
                if (name.endsWith(".mp3", ignoreCase = true)) {
                    mp3Names.add(name)
                }
            }
            if (mp3Names.isEmpty()) return null
            val chosen = if (isMorning) {
                mp3Names.firstOrNull {
                    val lower = it.lowercase(Locale.US)
                    lower.contains("sabah") || lower.contains("saba") || it.contains("صباح")
                } ?: mp3Names.first()
            } else {
                mp3Names.firstOrNull {
                    val lower = it.lowercase(Locale.US)
                    lower.contains("masaa") || lower.contains("masa") || it.contains("مساء")
                } ?: mp3Names.getOrElse(1) { mp3Names.last() }
            }
            val encoded = java.net.URLEncoder.encode(chosen, "UTF-8").replace("+", "%20")
            "https://archive.org/download/$identifier/$encoded"
        } catch (_: Exception) {
            null
        }
    }

    private fun downloadFile(urlStr: String, dest: File): Boolean {
        return try {
            val url = java.net.URL(urlStr)
            val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
                connectTimeout = 10000
                readTimeout = 20000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Alkarim-Miqat-Player")
            }
            conn.connect()
            if (conn.responseCode !in 200..299) return false
            val tmp = File(dest.parentFile, "${dest.name}.tmp")
            conn.inputStream.use { input ->
                FileOutputStream(tmp).use { output -> input.copyTo(output) }
            }
            if (tmp.length() > 1024L) {
                if (dest.exists()) dest.delete()
                if (!tmp.renameTo(dest)) {
                    tmp.copyTo(dest, overwrite = true)
                    tmp.delete()
                }
                true
            } else {
                tmp.delete()
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun playOrDownloadAlafasyVerses(
        generation: Int,
        ayahCodes: List<String>,
        phrase: String,
        tag: String?
    ) {
        val resolvedExisting = ayahCodes.map { ayahCode ->
            val cacheFile = File(alafasyDir, "alafasy_$ayahCode.mp3")
            val legacyCache = File(voiceDir, "alafasy_$ayahCode.mp3")
            when {
                cacheFile.exists() && cacheFile.length() > 1024L -> cacheFile
                legacyCache.exists() && legacyCache.length() > 1024L -> legacyCache
                else -> null
            }
        }
        if (resolvedExisting.all { it != null }) {
            playFileSequenceWithMediaPlayer(
                generation = generation,
                files = resolvedExisting.filterNotNull(),
                index = 0,
                phrase = phrase,
                tag = tag,
                profile = DhikrVoiceProfile.ALAFASY
            )
            return
        }
        _voiceState.update {
            it.copy(
                isSpeaking = true,
                activeTag = tag,
                activePhrase = phrase,
                activeProfile = DhikrVoiceProfile.ALAFASY,
                statusMessage = "جاري تحميل وتشغيل التلاوة بصوت الشيخ مشاري راشد العفاسي..."
            )
        }
        scope.launch {
            val files = withContext(Dispatchers.IO) {
                ayahCodes.map { ayahCode ->
                    val cacheFile = File(alafasyDir, "alafasy_$ayahCode.mp3")
                    val legacyCache = File(voiceDir, "alafasy_$ayahCode.mp3")
                    when {
                        cacheFile.exists() && cacheFile.length() > 1024L -> cacheFile
                        legacyCache.exists() && legacyCache.length() > 1024L -> legacyCache
                        downloadFile("https://everyayah.com/data/Alafasy_128kbps/$ayahCode.mp3", cacheFile) -> cacheFile
                        else -> null
                    }
                }
            }
            refreshAlafasyCacheSummary()
            if (generation != playbackGeneration.get()) return@launch
            if (files.all { it != null && it.exists() }) {
                playFileSequenceWithMediaPlayer(
                    generation = generation,
                    files = files.filterNotNull(),
                    index = 0,
                    phrase = phrase,
                    tag = tag,
                    profile = DhikrVoiceProfile.ALAFASY
                )
            } else {
                speakWithProfileTts(phrase, tag, DhikrVoiceProfile.ALAFASY)
            }
        }
    }

    private fun speakWithProfileTts(phrase: String, tag: String?, profile: DhikrVoiceProfile) {
        val state = _voiceState.value
        val engine = tts
        if (state.ttsReady && engine != null) {
            if (appliedProfile != profile) {
                val selection = ArabicTtsVoiceSelector.selectAndApply(engine, profile)
                appliedProfile = profile
                _voiceState.update {
                    it.copy(
                        activeProfile = profile,
                        arabicTtsSupported = selection.arabicSupported,
                        hasEgyptianVoice = selection.hasEgyptianVoice,
                        needsArabicVoiceInstall = !selection.arabicSupported,
                        detectedVoiceLabel = selection.displayLabel
                    )
                }
            }
            if (_voiceState.value.arabicTtsSupported) {
                speakWithTts(phrase, tag, profile)
            } else {
                playBuiltInChimeFallback(phrase, tag, "ثبّت حزمة النطق العربي في إعدادات الجهاز")
            }
        } else {
            pendingProfile = profile
            pendingPhrase = phrase
            pendingTag = tag
            ensureTtsInitialized(profile)
        }
    }

    private fun speakWithTts(phrase: String, tag: String?, profile: DhikrVoiceProfile) {
        val engine = tts
        if (engine == null) {
            playBuiltInChimeFallback(phrase, tag, null)
            return
        }
        val speechText = sanitizeArabicForSpeech(phrase)
        val utteranceId = "dhikr_${UUID.randomUUID()}"
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_ALARM)
        }
        _voiceState.update {
            it.copy(
                isSpeaking = true,
                activeTag = tag,
                activePhrase = phrase,
                activeProfile = profile,
                detectedVoiceLabel = if (profile == DhikrVoiceProfile.ALAFASY) {
                    "بصوت الشيخ مشاري راشد العفاسي"
                } else {
                    it.detectedVoiceLabel
                },
                statusMessage = null
            )
        }
        val result = try {
            engine.speak(speechText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        } catch (_: Exception) {
            TextToSpeech.ERROR
        }
        if (result == TextToSpeech.ERROR) {
            playBuiltInChimeFallback(phrase, tag, "تعذّر تشغيل النطق العربي الآن — تم تشغيل صوت الذكر المدمج")
        }
    }

    private fun sanitizeArabicForSpeech(raw: String): String {
        return raw
            .replace("...", " ")
            .replace("(ثلاثاً)", "")
            .replace("ۚ", " ")
            .trim()
    }

    private fun alafasyQuranVerseCodesForPhrase(phrase: String): List<String> {
        val stripped = phrase.replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
        return when {
            stripped.contains("لا اله الا هو الحي القيوم") -> listOf("002255")
            stripped.contains("امن الرسول بما انزل اليه من ربه") -> listOf("002285", "002286")
            stripped.contains("قل هو الله احد") -> listOf("112001", "112002", "112003", "112004")
            stripped.contains("قل اعوذ برب الفلق") -> listOf("113001", "113002", "113003", "113004", "113005")
            stripped.contains("قل اعوذ برب الناس") -> listOf("114001", "114002", "114003", "114004", "114005", "114006")
            stripped.contains("ربنا اتنا في الدنيا حسنة") -> listOf("002201")
            stripped.contains("لا اله الا انت سبحانك اني كنت من الظالمين") -> listOf("021087")
            stripped.contains("ربنا لا تزغ قلوبنا بعد اذ هديتنا") -> listOf("003008")
            stripped.contains("رب اشرح لي صدري") -> listOf("020025", "020026")
            else -> emptyList()
        }
    }

    private fun playFileSequenceWithMediaPlayer(
        generation: Int,
        files: List<File>,
        index: Int,
        phrase: String,
        tag: String?,
        profile: DhikrVoiceProfile
    ) {
        if (index !in files.indices) {
            releasePlayer()
            _voiceState.update {
                it.copy(isSpeaking = false, activeTag = null, activePhrase = null)
            }
            return
        }
        val file = files[index]
        releasePlayer()
        _voiceState.update {
            it.copy(
                isSpeaking = true,
                activeTag = tag,
                activePhrase = phrase,
                activeProfile = profile,
                statusMessage = null
            )
        }
        scope.launch {
            val prepared = withContext(Dispatchers.IO) {
                var candidate: MediaPlayer? = null
                try {
                    candidate = MediaPlayer().apply {
                        setAudioAttributes(
                            AlarmVolumeController.alarmAudioAttributes(AudioAttributes.CONTENT_TYPE_SPEECH)
                        )
                        setDataSource(file.absolutePath)
                        prepare()
                    }
                    candidate
                } catch (_: Exception) {
                    runCatching { candidate?.release() }
                    null
                }
            }
            if (generation != playbackGeneration.get()) {
                runCatching { prepared?.release() }
                return@launch
            }
            if (prepared == null) {
                playBuiltInChimeFallback(phrase, tag, "تعذّر تشغيل التلاوة — تم تشغيل صوت الذكر المدمج")
                return@launch
            }
            prepared.setOnCompletionListener {
                if (generation != playbackGeneration.get()) {
                    releasePlayer()
                    return@setOnCompletionListener
                }
                if (index + 1 < files.size) {
                    playFileSequenceWithMediaPlayer(generation, files, index + 1, phrase, tag, profile)
                } else {
                    releasePlayer()
                    _voiceState.update {
                        it.copy(isSpeaking = false, activeTag = null, activePhrase = null)
                    }
                }
            }
            prepared.setOnErrorListener { _, _, _ ->
                releasePlayer()
                _voiceState.update {
                    it.copy(isSpeaking = false, activeTag = null, activePhrase = null)
                }
                true
            }
            mediaPlayer = prepared
            loudnessEnhancer = AlarmVolumeController.attachActiveAlarmBoost(prepared.audioSessionId)
            runCatching { prepared.start() }.onFailure {
                releasePlayer()
                playBuiltInChimeFallback(phrase, tag, "تعذّر تشغيل التلاوة — تم تشغيل صوت الذكر المدمج")
            }
        }
    }

    private fun playFileWithMediaPlayer(
        generation: Int,
        file: File,
        phrase: String,
        tag: String?,
        profile: DhikrVoiceProfile
    ) {
        releasePlayer()
        _voiceState.update {
            it.copy(
                isSpeaking = true,
                activeTag = tag,
                activePhrase = phrase,
                activeProfile = profile,
                statusMessage = null
            )
        }
        scope.launch {
            val prepared = withContext(Dispatchers.IO) {
                var candidate: MediaPlayer? = null
                try {
                    candidate = MediaPlayer().apply {
                        setAudioAttributes(
                            AlarmVolumeController.alarmAudioAttributes(AudioAttributes.CONTENT_TYPE_SPEECH)
                        )
                        setDataSource(file.absolutePath)
                        prepare()
                    }
                    candidate
                } catch (_: Exception) {
                    runCatching { candidate?.release() }
                    null
                }
            }
            if (generation != playbackGeneration.get()) {
                runCatching { prepared?.release() }
                return@launch
            }
            if (prepared == null) {
                playBuiltInChimeFallback(phrase, tag, "تعذّر تشغيل الملف المخصص — تم تشغيل صوت الذكر المدمج")
                return@launch
            }
            prepared.setOnCompletionListener {
                releasePlayer()
                _voiceState.update {
                    it.copy(isSpeaking = false, activeTag = null, activePhrase = null)
                }
            }
            prepared.setOnErrorListener { _, _, _ ->
                releasePlayer()
                _voiceState.update {
                    it.copy(isSpeaking = false, activeTag = null, activePhrase = null)
                }
                true
            }
            mediaPlayer = prepared
            loudnessEnhancer = AlarmVolumeController.attachActiveAlarmBoost(prepared.audioSessionId)
            runCatching { prepared.start() }.onFailure {
                releasePlayer()
                playBuiltInChimeFallback(phrase, tag, "تعذّر تشغيل الملف المخصص — تم تشغيل صوت الذكر المدمج")
            }
        }
    }

    private fun playBuiltInChimeFallback(phrase: String, tag: String?, message: String?) {
        val rawRes = R.raw.salawat_default_voice
        playRawResource(
            generation = playbackGeneration.get(),
            rawResId = rawRes,
            phrase = phrase,
            tag = tag,
            profile = _voiceState.value.activeProfile,
            message = if (phrase.contains("اللهم صل")) null else message
        )
    }

    private fun playRawResource(
        generation: Int,
        rawResId: Int,
        phrase: String,
        tag: String?,
        profile: DhikrVoiceProfile,
        message: String?
    ) {
        releasePlayer()
        _voiceState.update {
            it.copy(
                isSpeaking = true,
                activeTag = tag,
                activePhrase = phrase,
                activeProfile = profile,
                statusMessage = message
            )
        }
        scope.launch {
            val prepared = withContext(Dispatchers.IO) {
                var candidate: MediaPlayer? = null
                try {
                    candidate = MediaPlayer().apply {
                        setAudioAttributes(
                            AlarmVolumeController.alarmAudioAttributes(AudioAttributes.CONTENT_TYPE_SPEECH)
                        )
                        val afd = context.resources.openRawResourceFd(rawResId)
                        setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                        afd.close()
                        prepare()
                    }
                    candidate
                } catch (_: Exception) {
                    runCatching { candidate?.release() }
                    null
                }
            }
            if (generation != playbackGeneration.get()) {
                runCatching { prepared?.release() }
                return@launch
            }
            if (prepared == null) {
                _voiceState.update {
                    it.copy(
                        isSpeaking = false,
                        activeTag = null,
                        activePhrase = null,
                        statusMessage = message
                    )
                }
                return@launch
            }
            prepared.setOnCompletionListener {
                releasePlayer()
                _voiceState.update {
                    it.copy(isSpeaking = false, activeTag = null, activePhrase = null)
                }
            }
            prepared.setOnErrorListener { _, _, _ ->
                releasePlayer()
                _voiceState.update {
                    it.copy(isSpeaking = false, activeTag = null, activePhrase = null)
                }
                true
            }
            mediaPlayer = prepared
            loudnessEnhancer = AlarmVolumeController.attachActiveAlarmBoost(prepared.audioSessionId)
            runCatching { prepared.start() }.onFailure {
                releasePlayer()
                _voiceState.update {
                    it.copy(
                        isSpeaking = false,
                        activeTag = null,
                        activePhrase = null,
                        statusMessage = message
                    )
                }
            }
        }
    }

    suspend fun importCustomDhikrAudio(uri: Uri): Pair<String, String>? = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            var displayName = "صوت الذكر المخصص"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val raw = cursor.getString(idx).orEmpty()
                        val cleaned = raw.substringBeforeLast('.').trim()
                        if (cleaned.isNotEmpty()) displayName = cleaned
                    }
                }
            }

            voiceDir.listFiles()?.forEach { runCatching { it.delete() } }
            val targetFile = File(voiceDir, "dhikr_voice_${System.currentTimeMillis()}.mp3")
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            if (!targetFile.exists() || targetFile.length() == 0L) {
                targetFile.delete()
                return@withContext null
            }

            targetFile.absolutePath to displayName
        } catch (_: Exception) {
            null
        }
    }

    suspend fun deleteCustomAudioFile(path: String?) = withContext(Dispatchers.IO) {
        withContext(Dispatchers.Main.immediate) { stop() }
        if (!path.isNullOrBlank()) {
            runCatching { File(path).delete() }
        }
        voiceDir.listFiles()?.forEach { runCatching { it.delete() } }
    }

    fun clearStatusMessage() {
        _voiceState.update { it.copy(statusMessage = null) }
    }

    fun stop() {
        playbackGeneration.incrementAndGet()
        ttsWatchdogJob?.cancel()
        ttsInitializing = false
        pendingPhrase = null
        pendingTag = null
        val activeTts = tts
        if (activeTts != null) {
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { activeTts.stop() }
            }
        }
        releasePlayer()
        _voiceState.update {
            it.copy(isSpeaking = false, activeTag = null, activePhrase = null)
        }
    }

    private fun releasePlayer() {
        AlarmVolumeController.releaseLoudnessEnhancer(loudnessEnhancer)
        loudnessEnhancer = null
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            runCatching { mp.setOnCompletionListener(null) }
            runCatching { mp.setOnErrorListener(null) }
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
    }

    fun release() {
        downloadJob?.cancel()
        stop()
        val activeTts = tts
        tts = null
        appliedProfile = null
        if (activeTts != null) {
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { activeTts.stop() }
                runCatching { activeTts.shutdown() }
            }
        }
        scope.cancel()
    }

    companion object {
        const val DEFAULT_SALAWAT_PHRASE = "اللهم صلِّ على سيدنا محمد"
        const val ALAFASY_MORNING_FILE = "alafasy_sabah_full.mp3"
        const val ALAFASY_EVENING_FILE = "alafasy_masaa_full.mp3"
    }
}
