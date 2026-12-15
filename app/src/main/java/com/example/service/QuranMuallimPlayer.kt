package com.example.service

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.media.audiofx.LoudnessEnhancer
import com.example.data.model.MuallimTeacherAudio
import com.example.data.model.QiraatCatalog
import com.example.data.model.QuranCatalog
import com.example.data.model.SurahAyahText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

data class MuallimPlaybackState(
    val isActive: Boolean = false,
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val isPreparing: Boolean = false,
    val isWaitingStudentEcho: Boolean = false,
    val echoCountdownSeconds: Int = 0,
    val riwayahId: String = "hafs",
    val riwayahTitleAr: String = "رواية حفص عن عاصم",
    val teacherId: String = "husary_muallim",
    val teacherNameAr: String = "الشيخ محمود خليل الحصري (المصحف المعلم)",
    val isAyahByAyahMode: Boolean = true,
    val surahNumber: Int = 1,
    val surahNameAr: String = "الفاتحة",
    val currentAyah: Int = 1,
    val startAyah: Int = 1,
    val endAyah: Int = 7,
    val currentAyahRepeat: Int = 1,
    val targetAyahRepeats: Int = 3, // 0 = continuous repeat on current ayah
    val currentSectionLoop: Int = 1,
    val targetSectionLoops: Int = 1,
    val studentPauseSeconds: Int = 3,
    val playbackSpeed: Float = 1.0f,
    val ayahProgressFraction: Float = 0f,
    val errorMessage: String? = null
)

data class MuallimOfflineDownloadState(
    val isDownloading: Boolean = false,
    val completedItems: Int = 0,
    val totalItems: Int = 0,
    val statusMessageAr: String? = null
)

data class QiraatFolderSummary(
    val folderDisplayName: String = "alkarim_qiraat",
    val audioFilesCount: Int = 0,
    val totalSizeMb: Double = 0.0
)

class QuranMuallimPlayer(
    private val context: Context,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var sessionJob: Job? = null
    private var downloadJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private val cachedSurahAyahs = mutableMapOf<Int, List<SurahAyahText>>()
    private var lastSurahAyahs: List<SurahAyahText> = emptyList()

    private val _state = MutableStateFlow(MuallimPlaybackState())
    val state: StateFlow<MuallimPlaybackState> = _state.asStateFlow()

    private val _downloadState = MutableStateFlow(MuallimOfflineDownloadState())
    val downloadState: StateFlow<MuallimOfflineDownloadState> = _downloadState.asStateFlow()

    private val _offlineCacheVersion = MutableStateFlow(0)
    val offlineCacheVersion: StateFlow<Int> = _offlineCacheVersion.asStateFlow()

    val qiraatSystemFolder: File
        get() = File(context.filesDir, "alkarim_qiraat").apply { if (!exists()) mkdirs() }

    private val audioRootDir: File
        get() = File(qiraatSystemFolder, "audio").apply { if (!exists()) mkdirs() }

    private val legacyAyahCacheRoot: File
        get() = File(context.filesDir, "muallim_ayah_cache")

    private val legacySurahCacheRoot: File
        get() = File(context.filesDir, "muallim_surah_cache")

    fun ayahCacheFile(teacherId: String, surahNumber: Int, ayahNumber: Int, riwayahId: String = "hafs"): File {
        val dir = File(File(audioRootDir, riwayahId.ifBlank { "hafs" }), teacherId).apply {
            if (!exists()) mkdirs()
        }
        val s = surahNumber.coerceIn(1, 114).toString().padStart(3, '0')
        val a = ayahNumber.coerceAtLeast(1).toString().padStart(3, '0')
        return File(dir, "$s$a.mp3")
    }

    fun surahCacheFile(teacherId: String, surahNumber: Int, riwayahId: String = "hafs"): File {
        val dir = File(File(audioRootDir, riwayahId.ifBlank { "hafs" }), teacherId).apply {
            if (!exists()) mkdirs()
        }
        val s = surahNumber.coerceIn(1, 114).toString().padStart(3, '0')
        return File(dir, "$s.mp3")
    }

    private fun resolveExistingAyahFile(teacher: MuallimTeacherAudio, surahNumber: Int, ayahNumber: Int): File {
        val primary = ayahCacheFile(teacher.id, surahNumber, ayahNumber, teacher.riwayahId)
        if (isValidAudioFile(primary, minBytes = 512L)) return primary
        val s = surahNumber.coerceIn(1, 114).toString().padStart(3, '0')
        val a = ayahNumber.coerceAtLeast(1).toString().padStart(3, '0')
        val legacy = File(File(legacyAyahCacheRoot, teacher.id), "$s$a.mp3")
        return if (isValidAudioFile(legacy, minBytes = 512L)) legacy else primary
    }

    private fun resolveExistingSurahFile(teacher: MuallimTeacherAudio, surahNumber: Int): File {
        val primary = surahCacheFile(teacher.id, surahNumber, teacher.riwayahId)
        if (isValidAudioFile(primary, minBytes = 2048L)) return primary
        val s = surahNumber.coerceIn(1, 114).toString().padStart(3, '0')
        val legacy = File(File(legacySurahCacheRoot, teacher.id), "$s.mp3")
        return if (isValidAudioFile(legacy, minBytes = 2048L)) legacy else primary
    }

    fun isSurahCachedForTeacher(teacher: MuallimTeacherAudio, surahNumber: Int): Boolean {
        return if (teacher.isAyahByAyah) {
            val versesCount = QuranCatalog.findSurah(surahNumber).versesCount
            for (ayah in 1..versesCount) {
                val file = resolveExistingAyahFile(teacher, surahNumber, ayah)
                if (!isValidAudioFile(file, minBytes = 512L)) return false
            }
            true
        } else {
            val file = resolveExistingSurahFile(teacher, surahNumber)
            isValidAudioFile(file, minBytes = 2048L)
        }
    }

    fun getFolderSummary(): QiraatFolderSummary {
        var count = 0
        var totalBytes = 0L
        fun scanDir(dir: File) {
            if (!dir.exists()) return
            dir.walkTopDown().forEach { f ->
                if (f.isFile && f.name.endsWith(".mp3", ignoreCase = true) && isValidAudioFile(f, minBytes = 512L)) {
                    count++
                    totalBytes += f.length()
                }
            }
        }
        scanDir(qiraatSystemFolder)
        scanDir(legacyAyahCacheRoot)
        scanDir(legacySurahCacheRoot)
        return QiraatFolderSummary(
            folderDisplayName = qiraatSystemFolder.name,
            audioFilesCount = count,
            totalSizeMb = totalBytes / (1024.0 * 1024.0)
        )
    }

    fun deleteTeacherOfflineSurah(teacher: MuallimTeacherAudio, surahNumber: Int) {
        val s = surahNumber.coerceIn(1, 114).toString().padStart(3, '0')
        if (teacher.isAyahByAyah) {
            val versesCount = QuranCatalog.findSurah(surahNumber).versesCount
            for (ayah in 1..versesCount) {
                ayahCacheFile(teacher.id, surahNumber, ayah, teacher.riwayahId).delete()
                File(File(legacyAyahCacheRoot, teacher.id), "$s${ayah.toString().padStart(3, '0')}.mp3").delete()
            }
        } else {
            surahCacheFile(teacher.id, surahNumber, teacher.riwayahId).delete()
            File(File(legacySurahCacheRoot, teacher.id), "$s.mp3").delete()
        }
        _offlineCacheVersion.update { it + 1 }
    }

    fun clearAllOfflineQiraatFiles() {
        runCatching { qiraatSystemFolder.deleteRecursively() }
        runCatching { legacyAyahCacheRoot.deleteRecursively() }
        runCatching { legacySurahCacheRoot.deleteRecursively() }
        _offlineCacheVersion.update { it + 1 }
    }

    fun updateParameters(
        targetAyahRepeats: Int? = null,
        targetSectionLoops: Int? = null,
        studentPauseSeconds: Int? = null,
        playbackSpeed: Float? = null,
        startAyah: Int? = null,
        endAyah: Int? = null
    ) {
        _state.update { current ->
            val maxVerses = QuranCatalog.findSurah(current.surahNumber).versesCount
            val newStart = (startAyah ?: current.startAyah).coerceIn(1, maxVerses)
            val newEnd = (endAyah ?: current.endAyah).coerceIn(newStart, maxVerses)
            val newSpeed = (playbackSpeed ?: current.playbackSpeed).coerceIn(0.75f, 1.5f)
            if (playbackSpeed != null) {
                applySpeedToActivePlayer(newSpeed)
            }
            current.copy(
                targetAyahRepeats = targetAyahRepeats ?: current.targetAyahRepeats,
                targetSectionLoops = targetSectionLoops ?: current.targetSectionLoops,
                studentPauseSeconds = studentPauseSeconds?.coerceIn(0, 10) ?: current.studentPauseSeconds,
                playbackSpeed = newSpeed,
                startAyah = newStart,
                endAyah = newEnd
            )
        }
    }

    fun updateSurahAyahs(surahNumber: Int, surahAyahs: List<SurahAyahText>) {
        if (surahAyahs.isNotEmpty()) {
            cachedSurahAyahs[surahNumber] = surahAyahs
            lastSurahAyahs = surahAyahs
        }
    }

    fun startTeachingSession(
        teacher: MuallimTeacherAudio,
        surahNumber: Int,
        startAyah: Int,
        endAyah: Int,
        initialAyah: Int = startAyah,
        targetAyahRepeats: Int = _state.value.targetAyahRepeats,
        targetSectionLoops: Int = _state.value.targetSectionLoops,
        studentPauseSeconds: Int = _state.value.studentPauseSeconds,
        playbackSpeed: Float = _state.value.playbackSpeed,
        surahAyahs: List<SurahAyahText> = emptyList()
    ) {
        stopSession()

        val surah = QuranCatalog.findSurah(surahNumber)
        val riwayah = QiraatCatalog.findRiwayah(teacher.riwayahId)
        val safeStart = startAyah.coerceIn(1, surah.versesCount)
        val safeEnd = endAyah.coerceIn(safeStart, surah.versesCount)
        val safeInitial = initialAyah.coerceIn(safeStart, safeEnd)
        val safeSpeed = playbackSpeed.coerceIn(0.75f, 1.5f)
        if (surahAyahs.isNotEmpty()) {
            cachedSurahAyahs[surah.number] = surahAyahs
            lastSurahAyahs = surahAyahs
        }
        val cachedForSurah = cachedSurahAyahs[surah.number].orEmpty()
        val effectiveAyahs = when {
            surahAyahs.size == surah.versesCount -> surahAyahs
            cachedForSurah.size == surah.versesCount -> cachedForSurah
            lastSurahAyahs.size == surah.versesCount && lastSurahAyahs.firstOrNull()?.numberInSurah == 1 -> lastSurahAyahs
            else -> emptyList()
        }

        _state.value = MuallimPlaybackState(
            isActive = true,
            isPlaying = false,
            isPaused = false,
            isPreparing = true,
            isWaitingStudentEcho = false,
            echoCountdownSeconds = 0,
            riwayahId = riwayah.id,
            riwayahTitleAr = riwayah.titleAr,
            teacherId = teacher.id,
            teacherNameAr = teacher.nameAr,
            isAyahByAyahMode = teacher.isAyahByAyah,
            surahNumber = surah.number,
            surahNameAr = surah.nameAr,
            currentAyah = safeInitial,
            startAyah = safeStart,
            endAyah = safeEnd,
            currentAyahRepeat = 1,
            targetAyahRepeats = targetAyahRepeats,
            currentSectionLoop = 1,
            targetSectionLoops = targetSectionLoops,
            studentPauseSeconds = studentPauseSeconds.coerceIn(0, 10),
            playbackSpeed = safeSpeed,
            ayahProgressFraction = 0f,
            errorMessage = null
        )

        if (!teacher.supportsSurah(surah.number) && !isSurahCachedForTeacher(teacher, surah.number)) {
            _state.update {
                it.copy(
                    isActive = false,
                    isPreparing = false,
                    errorMessage = "هذا التسجيل للقارئ لا يشمل سورة ${surah.nameAr} — اختر قارئاً آخر أو سورة من السور المتاحة"
                )
            }
            return
        }

        sessionJob = scope.launch {
            try {
                if (teacher.isAyahByAyah) {
                    runAyahByAyahSession(teacher, surah.number, safeInitial)
                } else {
                    runSurahStreamSession(teacher, surah.number, safeInitial, effectiveAyahs)
                }
            } catch (_: CancellationException) {
                // Normal stop
            } catch (_: Exception) {
                _state.update {
                    it.copy(
                        isActive = false,
                        isPlaying = false,
                        isPreparing = false,
                        isWaitingStudentEcho = false,
                        errorMessage = "تعذّر التشغيل — حمّل السورة في مجلد النظام أولاً للتشغيل بدون نت، أو تحقق من الإنترنت"
                    )
                }
            }
        }
    }

    fun togglePauseResume() {
        val current = _state.value
        if (!current.isActive) return
        val mp = mediaPlayer
        if (current.isPaused) {
            runCatching {
                mp?.start()
                applySpeedToActivePlayer(current.playbackSpeed)
            }
            _state.update { it.copy(isPaused = false, isPlaying = mp != null && !current.isWaitingStudentEcho) }
        } else {
            runCatching {
                if (mp?.isPlaying == true) mp.pause()
            }
            _state.update { it.copy(isPaused = true, isPlaying = false) }
        }
    }

    fun jumpToAyah(teacher: MuallimTeacherAudio, ayahNumber: Int) {
        val current = _state.value
        val surah = QuranCatalog.findSurah(current.surahNumber)
        val safeAyah = ayahNumber.coerceIn(1, surah.versesCount)
        val rangeStart = minOf(current.startAyah, safeAyah)
        val rangeEnd = maxOf(current.endAyah, safeAyah)
        startTeachingSession(
            teacher = teacher,
            surahNumber = current.surahNumber,
            startAyah = rangeStart,
            endAyah = rangeEnd,
            initialAyah = safeAyah
        )
    }

    fun stepNextAyah(teacher: MuallimTeacherAudio) {
        val current = _state.value
        val maxAyah = if (teacher.isAyahByAyah) {
            current.endAyah
        } else {
            QuranCatalog.findSurah(current.surahNumber).versesCount
        }
        val next = (current.currentAyah + 1).coerceAtMost(maxAyah)
        jumpToAyah(teacher, next)
    }

    fun stepPrevAyah(teacher: MuallimTeacherAudio) {
        val current = _state.value
        val minAyah = if (teacher.isAyahByAyah) current.startAyah else 1
        val prev = (current.currentAyah - 1).coerceAtLeast(minAyah)
        jumpToAyah(teacher, prev)
    }

    fun stopSession() {
        sessionJob?.cancel()
        sessionJob = null
        releasePlayer()
        _state.update {
            it.copy(
                isActive = false,
                isPlaying = false,
                isPaused = false,
                isPreparing = false,
                isWaitingStudentEcho = false,
                echoCountdownSeconds = 0,
                ayahProgressFraction = 0f
            )
        }
    }

    fun downloadSurahForOfflineMuallim(
        teacher: MuallimTeacherAudio,
        surahNumber: Int,
        onCacheTextHook: (suspend () -> Unit)? = null
    ) {
        if (downloadJob?.isActive == true) return
        val surah = QuranCatalog.findSurah(surahNumber)

        if (!teacher.supportsSurah(surah.number)) {
            _downloadState.value = MuallimOfflineDownloadState(
                statusMessageAr = "سورة ${surah.nameAr} غير متوفرة في تسجيل ${teacher.nameAr} — اختر قارئاً يغطي ١١٤ سورة"
            )
            return
        }

        downloadJob = scope.launch {
            try {
                // Ensure the surah text JSON is saved offline in alkarim_qiraat/texts as well
                runCatching { onCacheTextHook?.invoke() }

                if (teacher.isAyahByAyah) {
                    val total = surah.versesCount
                    var done = 0
                    _downloadState.value = MuallimOfflineDownloadState(
                        isDownloading = true,
                        completedItems = 0,
                        totalItems = total,
                        statusMessageAr = "حفظ سورة ${surah.nameAr} في مجلد النظام (alkarim_qiraat) ($total آية)..."
                    )
                    for (ayah in 1..total) {
                        val existing = resolveExistingAyahFile(teacher, surah.number, ayah)
                        val ok = if (isValidAudioFile(existing, minBytes = 512L)) {
                            true
                        } else {
                            val url = teacher.buildAyahUrl(surah.number, ayah) ?: break
                            val target = ayahCacheFile(teacher.id, surah.number, ayah, teacher.riwayahId)
                            ensureCachedFile(url, target, minBytes = 512L)
                        }
                        if (ok) done++
                        _downloadState.value = MuallimOfflineDownloadState(
                            isDownloading = true,
                            completedItems = done,
                            totalItems = total,
                            statusMessageAr = "حفظ الآية $ayah من $total في alkarim_qiraat..."
                        )
                    }
                    _offlineCacheVersion.update { it + 1 }
                    _downloadState.value = MuallimOfflineDownloadState(
                        isDownloading = false,
                        completedItems = done,
                        totalItems = total,
                        statusMessageAr = if (done == total) {
                            "اكتمل حفظ سورة ${surah.nameAr} في مجلد النظام (${done}/$total آية) — جاهز للتشغيل بدون نت"
                        } else {
                            "تم حفظ $done من $total آية في مجلد النظام (تحقق من الإنترنت لاستكمال الباقي)"
                        }
                    )
                } else {
                    val existing = resolveExistingSurahFile(teacher, surah.number)
                    if (isValidAudioFile(existing, minBytes = 2048L)) {
                        _offlineCacheVersion.update { it + 1 }
                        _downloadState.value = MuallimOfflineDownloadState(
                            isDownloading = false,
                            completedItems = 1,
                            totalItems = 1,
                            statusMessageAr = "سورة ${surah.nameAr} محفوظة بالفعل في مجلد النظام وجاهزة بدون نت"
                        )
                        return@launch
                    }

                    val url = teacher.buildSurahUrl(surah.number)
                    if (url == null) {
                        _downloadState.value = MuallimOfflineDownloadState(
                            statusMessageAr = "لا يتوفر رابط تحميل مباشر لهذه السورة"
                        )
                        return@launch
                    }
                    _downloadState.value = MuallimOfflineDownloadState(
                        isDownloading = true,
                        completedItems = 0,
                        totalItems = 1,
                        statusMessageAr = "جاري تحميل سورة ${surah.nameAr} (${teacher.nameAr}) إلى alkarim_qiraat..."
                    )
                    val target = surahCacheFile(teacher.id, surah.number, teacher.riwayahId)
                    val ok = ensureCachedFile(url, target, minBytes = 2048L)
                    _offlineCacheVersion.update { it + 1 }
                    _downloadState.value = MuallimOfflineDownloadState(
                        isDownloading = false,
                        completedItems = if (ok) 1 else 0,
                        totalItems = 1,
                        statusMessageAr = if (ok) {
                            "تم تحميل سورة ${surah.nameAr} في مجلد النظام (alkarim_qiraat) — يعمل الآن بدون نت"
                        } else {
                            "تعذّر التحميل من الخادم — تأكد من الإنترنت وحاول مرة أخرى"
                        }
                    )
                }
            } catch (_: CancellationException) {
                _offlineCacheVersion.update { it + 1 }
                _downloadState.value = MuallimOfflineDownloadState(
                    statusMessageAr = "تم إيقاف التحميل"
                )
            }
        }
    }

    fun downloadAllAvailableQiraatForSurah(
        surahNumber: Int,
        teachersByRiwayah: List<MuallimTeacherAudio>,
        onCacheTextsHook: (suspend () -> Unit)? = null
    ) {
        if (downloadJob?.isActive == true) return
        val surah = QuranCatalog.findSurah(surahNumber)
        val targets = teachersByRiwayah.filter { it.supportsSurah(surah.number) }
        if (targets.isEmpty()) {
            _downloadState.value = MuallimOfflineDownloadState(
                statusMessageAr = "لا توجد قراءات متاحة للتحميل لهذه السورة"
            )
            return
        }

        downloadJob = scope.launch {
            try {
                runCatching { onCacheTextsHook?.invoke() }
                var completedTeachers = 0
                val totalTeachers = targets.size
                _downloadState.value = MuallimOfflineDownloadState(
                    isDownloading = true,
                    completedItems = 0,
                    totalItems = totalTeachers,
                    statusMessageAr = "تحضير تحميل سورة ${surah.nameAr} بجميع القراءات المتاحة ($totalTeachers رواية)..."
                )

                for (teacher in targets) {
                    val riwayahLabel = QiraatCatalog.findRiwayah(teacher.riwayahId).shortLabelAr
                    _downloadState.value = MuallimOfflineDownloadState(
                        isDownloading = true,
                        completedItems = completedTeachers,
                        totalItems = totalTeachers,
                        statusMessageAr = "تحميل رواية $riwayahLabel (${completedTeachers + 1}/$totalTeachers) إلى alkarim_qiraat..."
                    )
                    val ok = if (teacher.isAyahByAyah) {
                        var ayahDone = 0
                        val versesCount = surah.versesCount
                        for (ayah in 1..versesCount) {
                            val existing = resolveExistingAyahFile(teacher, surah.number, ayah)
                            val cached = if (isValidAudioFile(existing, minBytes = 512L)) {
                                true
                            } else {
                                val u = teacher.buildAyahUrl(surah.number, ayah)
                                u != null && ensureCachedFile(
                                    u,
                                    ayahCacheFile(teacher.id, surah.number, ayah, teacher.riwayahId),
                                    minBytes = 512L
                                )
                            }
                            if (cached) ayahDone++
                        }
                        ayahDone == versesCount
                    } else {
                        val existing = resolveExistingSurahFile(teacher, surah.number)
                        if (isValidAudioFile(existing, minBytes = 2048L)) {
                            true
                        } else {
                            val u = teacher.buildSurahUrl(surah.number)
                            u != null && ensureCachedFile(
                                u,
                                surahCacheFile(teacher.id, surah.number, teacher.riwayahId),
                                minBytes = 2048L
                            )
                        }
                    }
                    if (ok) completedTeachers++
                    _offlineCacheVersion.update { it + 1 }
                }

                _downloadState.value = MuallimOfflineDownloadState(
                    isDownloading = false,
                    completedItems = completedTeachers,
                    totalItems = totalTeachers,
                    statusMessageAr = "تم حفظ سورة ${surah.nameAr} لـ $completedTeachers من $totalTeachers قراءة في مجلد النظام (alkarim_qiraat) وتعمل الآن بدون نت"
                )
            } catch (_: CancellationException) {
                _offlineCacheVersion.update { it + 1 }
                _downloadState.value = MuallimOfflineDownloadState(
                    statusMessageAr = "تم إيقاف تحميل القراءات"
                )
            }
        }
    }

    fun cancelOfflineDownload() {
        downloadJob?.cancel()
        downloadJob = null
    }

    private suspend fun runAyahByAyahSession(
        teacher: MuallimTeacherAudio,
        surahNumber: Int,
        initialAyah: Int
    ) {
        var sectionLoop = 1
        var firstIteration = true

        while (coroutineContextActive()) {
            val snap = _state.value
            val startFrom = if (firstIteration) initialAyah else snap.startAyah
            firstIteration = false

            var ayah = startFrom
            while (ayah <= _state.value.endAyah && coroutineContextActive()) {
                var repeatIdx = 1
                while (coroutineContextActive()) {
                    while (_state.value.isPaused && coroutineContextActive()) {
                        delay(150L)
                    }

                    val targetRepeats = _state.value.targetAyahRepeats
                    _state.update {
                        it.copy(
                            currentAyah = ayah,
                            currentAyahRepeat = repeatIdx,
                            currentSectionLoop = sectionLoop,
                            isPreparing = true,
                            isWaitingStudentEcho = false,
                            echoCountdownSeconds = 0,
                            ayahProgressFraction = 0f,
                            errorMessage = null
                        )
                    }

                    // Prefetch next ayah into alkarim_qiraat asynchronously
                    val nextAyah = ayah + 1
                    if (nextAyah <= _state.value.endAyah) {
                        scope.launch {
                            val nextExisting = resolveExistingAyahFile(teacher, surahNumber, nextAyah)
                            if (!isValidAudioFile(nextExisting, minBytes = 512L)) {
                                teacher.buildAyahUrl(surahNumber, nextAyah)?.let { nextUrl ->
                                    ensureCachedFile(
                                        nextUrl,
                                        ayahCacheFile(teacher.id, surahNumber, nextAyah, teacher.riwayahId),
                                        minBytes = 512L
                                    )
                                }
                            }
                        }
                    }

                    val existingLocal = resolveExistingAyahFile(teacher, surahNumber, ayah)
                    val source = if (isValidAudioFile(existingLocal, minBytes = 512L)) {
                        existingLocal.absolutePath
                    } else {
                        val ayahUrl = teacher.buildAyahUrl(surahNumber, ayah)
                            ?: throw IllegalStateException("Missing Ayah audio URL")
                        val target = ayahCacheFile(teacher.id, surahNumber, ayah, teacher.riwayahId)
                        if (ensureCachedFile(ayahUrl, target, minBytes = 512L)) {
                            _offlineCacheVersion.update { it + 1 }
                            target.absolutePath
                        } else {
                            throw IllegalStateException("Unable to load ayah $ayah offline or online")
                        }
                    }

                    val ayahSyncTrackerJob = scope.launch {
                        while (coroutineContextActive()) {
                            delay(120L)
                            val mp = mediaPlayer ?: continue
                            val posMs = runCatching { if (mp.isPlaying) mp.currentPosition else -1 }.getOrDefault(-1)
                            val durMs = runCatching { mp.duration }.getOrDefault(0)
                            if (posMs >= 0 && durMs > 0) {
                                val frac = (posMs.toFloat() / durMs.toFloat()).coerceIn(0f, 1f)
                                if (kotlin.math.abs(frac - _state.value.ayahProgressFraction) >= 0.015f) {
                                    _state.update { it.copy(ayahProgressFraction = frac) }
                                }
                            }
                        }
                    }
                    val completed = try {
                        playSingleMediaSource(source, _state.value.playbackSpeed)
                    } finally {
                        ayahSyncTrackerJob.cancel()
                    }
                    if (!completed) {
                        throw IllegalStateException("Audio playback failed for ayah $ayah")
                    }

                    // Student Echo Pause ("سكتة الترديد خلف الشيخ")
                    val pauseSec = _state.value.studentPauseSeconds
                    if (pauseSec > 0 && coroutineContextActive()) {
                        for (secLeft in pauseSec downTo 1) {
                            while (_state.value.isPaused && coroutineContextActive()) {
                                delay(150L)
                            }
                            _state.update {
                                it.copy(
                                    isPlaying = false,
                                    isPreparing = false,
                                    isWaitingStudentEcho = true,
                                    echoCountdownSeconds = secLeft,
                                    ayahProgressFraction = 1f
                                )
                            }
                            delay(1000L)
                        }
                        _state.update {
                            it.copy(
                                isWaitingStudentEcho = false,
                                echoCountdownSeconds = 0,
                                ayahProgressFraction = 0f
                            )
                        }
                    }

                    if (targetRepeats > 0 && repeatIdx >= targetRepeats) {
                        break
                    }
                    repeatIdx++
                }
                ayah++
            }

            val totalLoops = _state.value.targetSectionLoops
            if (totalLoops > 0 && sectionLoop >= totalLoops) {
                break
            }
            sectionLoop++
        }

        _state.update {
            it.copy(
                isActive = false,
                isPlaying = false,
                isPaused = false,
                isPreparing = false,
                isWaitingStudentEcho = false,
                echoCountdownSeconds = 0,
                ayahProgressFraction = 0f
            )
        }
    }

    private suspend fun runSurahStreamSession(
        teacher: MuallimTeacherAudio,
        surahNumber: Int,
        initialAyah: Int,
        surahAyahs: List<SurahAyahText>
    ) {
        val existingLocal = resolveExistingSurahFile(teacher, surahNumber)
        val source = if (isValidAudioFile(existingLocal, minBytes = 2048L)) {
            existingLocal.absolutePath
        } else {
            val surahUrl = teacher.buildSurahUrl(surahNumber)
                ?: throw IllegalStateException("Missing Qiraat surah URL")
            val target = surahCacheFile(teacher.id, surahNumber, teacher.riwayahId)
            // Download first into dedicated alkarim_qiraat folder so Android MediaPlayer never chokes on HTTP redirects
            if (ensureCachedFile(surahUrl, target, minBytes = 2048L)) {
                _offlineCacheVersion.update { it + 1 }
                target.absolutePath
            } else {
                throw IllegalStateException("Unable to download Qiraat surah")
            }
        }

        val versesCount = QuranCatalog.findSurah(surahNumber).versesCount
        val resolvedAyahs = if (surahAyahs.size == versesCount) {
            surahAyahs
        } else {
            cachedSurahAyahs[surahNumber]?.takeIf { it.size == versesCount }.orEmpty()
        }
        val weights = buildAyahSyncWeights(versesCount, resolvedAyahs, surahNumber = surahNumber)

        var loopIdx = 1
        while (coroutineContextActive()) {
            while (_state.value.isPaused && coroutineContextActive()) {
                delay(150L)
            }
            val loopStartAyah = if (loopIdx == 1) initialAyah else _state.value.startAyah
            val seekFraction = startFractionForAyah(loopStartAyah, weights)

            _state.update {
                it.copy(
                    currentSectionLoop = loopIdx,
                    currentAyah = loopStartAyah,
                    isPreparing = true,
                    isWaitingStudentEcho = false,
                    ayahProgressFraction = 0f,
                    errorMessage = null
                )
            }

            // Keep highlighted ayah and intra-ayah progress synchronized with MediaPlayer playback position
            val syncTrackerJob = scope.launch {
                var seekSettled = seekFraction <= 0.01f
                var settleTicks = 0
                while (coroutineContextActive()) {
                    delay(120L)
                    val mp = mediaPlayer ?: continue
                    val posMs = runCatching { if (mp.isPlaying) mp.currentPosition else -1 }.getOrDefault(-1)
                    val durMs = runCatching { mp.duration }.getOrDefault(0)
                    if (posMs >= 0 && durMs > 0) {
                        val fraction = (posMs.toFloat() / durMs.toFloat()).coerceIn(0f, 0.9999f)
                        if (!seekSettled) {
                            settleTicks++
                            if (fraction >= seekFraction * 0.75f || settleTicks >= 6) {
                                seekSettled = true
                            } else {
                                continue
                            }
                        }
                        val (syncedAyah, withinFrac) = estimateAyahSyncProgress(fraction, weights)
                        val cur = _state.value
                        if (syncedAyah != cur.currentAyah || kotlin.math.abs(withinFrac - cur.ayahProgressFraction) >= 0.015f) {
                            _state.update {
                                it.copy(
                                    currentAyah = syncedAyah,
                                    ayahProgressFraction = withinFrac
                                )
                            }
                        }
                    }
                }
            }

            val ok = try {
                playSingleMediaSource(
                    source = source,
                    speed = _state.value.playbackSpeed,
                    initialSeekFraction = seekFraction
                )
            } finally {
                syncTrackerJob.cancel()
            }
            if (!ok) throw IllegalStateException("Surah stream playback failed")

            val totalLoops = _state.value.targetSectionLoops
            if (totalLoops > 0 && loopIdx >= totalLoops) {
                break
            }
            loopIdx++
        }

        _state.update {
            it.copy(
                isActive = false,
                isPlaying = false,
                isPaused = false,
                isPreparing = false,
                ayahProgressFraction = 0f
            )
        }
    }

    private suspend fun playSingleMediaSource(
        source: String,
        speed: Float,
        initialSeekFraction: Float = 0f
    ): Boolean =
        withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { cont ->
                releasePlayer()
                try {
                    val mp = MediaPlayer().apply {
                        setAudioAttributes(
                            AlarmVolumeController.alarmAudioAttributes(AudioAttributes.CONTENT_TYPE_SPEECH)
                        )
                        setDataSource(source)
                        setOnPreparedListener { readyPlayer ->
                            if (initialSeekFraction > 0.01f && readyPlayer.duration > 0) {
                                runCatching {
                                    readyPlayer.seekTo((readyPlayer.duration * initialSeekFraction).toInt())
                                }
                            }
                            runCatching {
                                if (speed != 1.0f) {
                                    readyPlayer.playbackParams = PlaybackParams().setSpeed(speed)
                                }
                            }
                            loudnessEnhancer = AlarmVolumeController.attachActiveAlarmBoost(readyPlayer.audioSessionId)
                            if (!_state.value.isPaused) {
                                readyPlayer.start()
                                _state.update { it.copy(isPlaying = true, isPreparing = false) }
                            } else {
                                _state.update { it.copy(isPlaying = false, isPreparing = false) }
                            }
                        }
                        setOnCompletionListener {
                            releasePlayer()
                            if (cont.isActive) cont.resume(true)
                        }
                        setOnErrorListener { _, _, _ ->
                            releasePlayer()
                            if (cont.isActive) cont.resume(false)
                            true
                        }
                        prepareAsync()
                    }
                    mediaPlayer = mp
                    cont.invokeOnCancellation {
                        releasePlayer()
                    }
                } catch (_: Exception) {
                    releasePlayer()
                    if (cont.isActive) cont.resume(false)
                }
            }
        }

    private fun applySpeedToActivePlayer(speed: Float) {
        runCatching {
            val mp = mediaPlayer ?: return
            if (mp.isPlaying) {
                mp.playbackParams = PlaybackParams().setSpeed(speed)
            }
        }
    }

    private fun releasePlayer() {
        AlarmVolumeController.releaseLoudnessEnhancer(loudnessEnhancer)
        loudnessEnhancer = null
        try {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
    }

    private fun ensureCachedFile(url: String, targetFile: File, minBytes: Long = 512L): Boolean {
        if (isValidAudioFile(targetFile, minBytes)) return true
        if (targetFile.exists()) targetFile.delete()

        targetFile.parentFile?.let { if (!it.exists()) it.mkdirs() }
        val tmp = File(targetFile.parentFile, "${targetFile.name}.tmp")

        repeat(2) { attempt ->
            try {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Alkarim-Muallim-Player/2.0")
                    .header("Accept", "audio/mpeg, audio/*, application/octet-stream")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@repeat
                    val contentType = resp.header("Content-Type").orEmpty().lowercase()
                    if (contentType.contains("text/html") || contentType.contains("application/json")) {
                        return@repeat
                    }
                    val body = resp.body ?: return@repeat
                    body.byteStream().use { input ->
                        FileOutputStream(tmp).use { output ->
                            input.copyTo(output)
                        }
                    }
                }
                if (isValidAudioFile(tmp, minBytes)) {
                    if (targetFile.exists()) targetFile.delete()
                    if (!tmp.renameTo(targetFile)) {
                        tmp.copyTo(targetFile, overwrite = true)
                        tmp.delete()
                    }
                    return true
                }
                tmp.delete()
            } catch (_: Exception) {
                tmp.delete()
                if (attempt == 0) Thread.sleep(250L)
            }
        }
        return false
    }

    private suspend fun coroutineContextActive(): Boolean =
        kotlin.coroutines.coroutineContext[Job]?.isActive != false && sessionJob?.isActive != false

    companion object {
        internal fun buildAyahSyncWeights(
            versesCount: Int,
            surahAyahs: List<SurahAyahText>,
            surahNumber: Int = 1
        ): List<Int> {
            val safeCount = versesCount.coerceAtLeast(1)
            val includeOpeningBasmala = surahNumber != 1 && surahNumber != 9
            if (surahAyahs.size == safeCount) {
                return surahAyahs.sortedBy { it.numberInSurah }.mapIndexed { index, ayah ->
                    // Base pause weight + character length gives reliable proportional timing per verse;
                    // Surahs 2..8 and 10..114 open with Basmala before Ayah 1 in full-surah recordings.
                    val basmalaAllowance = if (index == 0 && includeOpeningBasmala) 36 else 0
                    ayah.textAr.length.coerceAtLeast(12) + 16 + basmalaAllowance
                }
            }
            return List(safeCount) { index ->
                if (index == 0 && includeOpeningBasmala) 76 else 40
            }
        }

        internal fun estimateAyahSyncProgress(
            progressFraction: Float,
            ayahWeights: List<Int>
        ): Pair<Int, Float> {
            if (ayahWeights.isEmpty()) return 1 to 0f
            val totalWeight = ayahWeights.sum().coerceAtLeast(1).toFloat()
            val targetWeight = (progressFraction.coerceIn(0f, 0.9999f) * totalWeight)
            var cumulative = 0f
            ayahWeights.forEachIndexed { idx, w ->
                val startWeight = cumulative
                cumulative += w.toFloat()
                if (targetWeight < cumulative) {
                    val withinAyah = ((targetWeight - startWeight) / w.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    return (idx + 1) to withinAyah
                }
            }
            return ayahWeights.size to 1f
        }

        internal fun estimateAyahAtProgress(progressFraction: Float, ayahWeights: List<Int>): Int =
            estimateAyahSyncProgress(progressFraction, ayahWeights).first

        internal fun startFractionForAyah(ayahNumber: Int, ayahWeights: List<Int>): Float {
            if (ayahWeights.isEmpty() || ayahNumber <= 1) return 0f
            val totalWeight = ayahWeights.sum().coerceAtLeast(1).toFloat()
            val before = ayahWeights.take((ayahNumber - 1).coerceIn(0, ayahWeights.size)).sum().toFloat()
            return (before / totalWeight).coerceIn(0f, 0.95f)
        }

        fun isValidAudioFile(file: File, minBytes: Long = 512L): Boolean {
            if (!file.exists() || !file.isFile || file.length() <= minBytes) return false
            return runCatching {
                val header = ByteArray(16)
                val read = file.inputStream().use { it.read(header) }
                if (read < 4) return false

                // Reject HTML/XML/JSON error payloads saved by CDNs
                val prefixText = String(header, 0, read, Charsets.UTF_8).trimStart().lowercase()
                if (prefixText.startsWith("<") || prefixText.startsWith("{")) return false

                // Accept ID3 tag ("ID3") or MPEG audio frame sync (0xFF 0xE0..0xFF) or RIFF/OggS/MP4
                val isId3 = header[0] == 'I'.code.toByte() &&
                    header[1] == 'D'.code.toByte() &&
                    header[2] == '3'.code.toByte()
                val b0 = header[0].toInt() and 0xFF
                val b1 = header[1].toInt() and 0xFF
                val isMp3FrameSync = b0 == 0xFF && (b1 and 0xE0) == 0xE0
                val isRiff = header[0] == 'R'.code.toByte() && header[1] == 'I'.code.toByte()
                val isOgg = header[0] == 'O'.code.toByte() && header[1] == 'g'.code.toByte()
                val isFtyp = read >= 8 &&
                    header[4] == 'f'.code.toByte() &&
                    header[5] == 't'.code.toByte() &&
                    header[6] == 'y'.code.toByte() &&
                    header[7] == 'p'.code.toByte()

                isId3 || isMp3FrameSync || isRiff || isOgg || isFtyp
            }.getOrDefault(false)
        }
    }
}
