package com.example.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import com.example.data.local.PostAdhanDuaPreset
import com.example.data.local.PostAdhanDuaSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

object PostAdhanDuaHelper {

    const val POST_ADHAN_DUA_ARABIC_TEXT =
        "اللَّهُمَّ رَبَّ هَذِهِ الدَّعْوَةِ التَّامَّةِ، وَالصَّلَاةِ الْقَائِمَةِ، آتِ مُحَمَّداً الْوَسِيلَةَ وَالْفَضِيلَةَ، وَابْعَثْهُ مَقَاماً مَحْمُوداً الَّذِي وَعَدْتَهُ."

    const val POST_ADHAN_DUA_SPEECH_PHRASE =
        "اللهم رب هذه الدعوة التامة، والصلاة القائمة، آتِ محمداً الوسيلة والفضيلة، وابعثه مقاماً محموداً الذي وعدته"

    const val SHAARAWY_ADHAN_DUA_ARABIC_TEXT =
        "اللَّهُمَّ رَبَّ هَذِهِ الدَّعْوَةِ التَّامَّةِ، وَالصَّلَاةِ الْقَائِمَةِ، آتِ سَيِّدَنَا مُحَمَّداً الْوَسِيلَةَ وَالْفَضِيلَةَ وَالدَّرَجَةَ الرَّفِيعَةَ، وَابْعَثْهُ مَقَاماً مَحْمُوداً الَّذِي وَعَدْتَهُ.\n" +
            "أَحْمَدُكَ رَبِّي عَلَى نِعْمَةِ الْإِيمَانِ بِكَ وَشَرَفِ الْإِسْلَامِ لَكَ، وَأُصَلِّي وَأُسَلِّمُ عَلَى خَاتَمِ رُسُلِكَ وَأَنْبِيَائِكَ سَيِّدِنَا مُحَمَّدٍ؛ أُذُنِ الْخَيْرِ الَّتِي اسْتَقْبَلَتْ آخِرَ إِرْسَالِ السَّمَاءِ لِهَدْيِ الْأَرْضِ، وَلِسَانِ الصِّدْقِ الَّذِي بَلَّغَ عَنِ الْحَقِّ مُرَادَهُ مِنَ الْخَلْقِ.\n" +
            "سُبْحَانَكَ تَفَضَّلْتَ بِالتَّكْلِيفِ وَتَفَضَّلْتَ بِالْمَعُونَةِ، فَأَنْتَ الْمُتَفَضِّلُ أَوَّلاً وَأَنْتَ الْمُفَضِّلُ آخِراً، وَصَلَّى اللهُ وَسَلَّمَ عَلَى سَيِّدِنَا وَمَوْلَانَا مُحَمَّدٍ وَعَلَى آلِهِ وَصَحْبِهِ أَجْمَعِينَ."

    const val SHAARAWY_ADHAN_DUA_SPEECH_PHRASE =
        "اللهم رب هذه الدعوة التامة، والصلاة القائمة، آتِ سيدنا محمداً الوسيلة والفضيلة والدرجة الرفيعة، وابعثه مقاماً محموداً الذي وعدته. أحمدك ربي على نعمة الإيمان بك وشرف الإسلام لك، وأصلي وأسلم على خاتم رسلك وأنبيائك سيدنا محمد، أذن الخير التي استقبلت آخر إرسال السماء لهدي الأرض، ولسان الصدق الذي بلغ عن الحق مراده من الخلق. سبحانك تفضلت بالتكليف وتفضلت بالمعونة، فأنت المتفضل أولاً وأنت المفضل آخراً، وصلى الله وسلم على سيدنا ومولانا محمد وعلى آله وصحبه أجمعين."

    private const val DUA_DIR_NAME = "post_adhan_dua_audio"
    private const val SHAARAWY_AUDIO_FILE = "shaarawy_post_adhan_dua.mp3"

    fun displayTextFor(preset: PostAdhanDuaPreset): String = when (preset) {
        PostAdhanDuaPreset.SHAARAWY -> SHAARAWY_ADHAN_DUA_ARABIC_TEXT
        PostAdhanDuaPreset.CANONICAL -> POST_ADHAN_DUA_ARABIC_TEXT
    }

    fun speechPhraseFor(preset: PostAdhanDuaPreset): String = when (preset) {
        PostAdhanDuaPreset.SHAARAWY -> SHAARAWY_ADHAN_DUA_SPEECH_PHRASE
        PostAdhanDuaPreset.CANONICAL -> POST_ADHAN_DUA_SPEECH_PHRASE
    }

    fun notificationTitleFor(preset: PostAdhanDuaPreset): String = when (preset) {
        PostAdhanDuaPreset.SHAARAWY -> "دعاء الشيخ الشعراوي بعد الأذان"
        PostAdhanDuaPreset.CANONICAL -> "دعاء ما بعد الأذان"
    }

    fun voiceProfileFor(preset: PostAdhanDuaPreset): DhikrVoiceProfile = when (preset) {
        PostAdhanDuaPreset.SHAARAWY -> DhikrVoiceProfile.DEEP_KHASHIE
        PostAdhanDuaPreset.CANONICAL -> DhikrVoiceProfile.EGYPTIAN_MALE
    }

    fun cachedShaarawyAudioFile(context: Context): File {
        val dir = File(context.filesDir, DUA_DIR_NAME).apply { mkdirs() }
        return File(dir, SHAARAWY_AUDIO_FILE)
    }

    fun hasCachedShaarawyAudio(context: Context): Boolean {
        val f = cachedShaarawyAudioFile(context)
        return f.exists() && f.length() > 1024L
    }

    fun effectiveAudioPath(context: Context, settings: PostAdhanDuaSettings): String {
        val explicit = settings.customAudioPath
            .takeIf { it.isNotBlank() && File(it).exists() && File(it).length() > 0L }
        if (explicit != null) return explicit
        if (settings.preset == PostAdhanDuaPreset.SHAARAWY && hasCachedShaarawyAudio(context)) {
            return cachedShaarawyAudioFile(context).absolutePath
        }
        return ""
    }

    fun triggerPostAdhanDua(
        context: Context,
        customAudioPath: String = "",
        preset: PostAdhanDuaPreset = PostAdhanDuaPreset.CANONICAL
    ): Boolean {
        val validCustomPath = customAudioPath
            .takeIf { it.isNotBlank() && File(it).exists() && File(it).length() > 0L }
            ?: if (preset == PostAdhanDuaPreset.SHAARAWY && hasCachedShaarawyAudio(context)) {
                cachedShaarawyAudioFile(context).absolutePath
            } else {
                ""
            }

        val maxDurationMs = if (preset == PostAdhanDuaPreset.SHAARAWY || validCustomPath.isNotEmpty()) {
            180_000L
        } else {
            45_000L
        }

        return runCatching {
            val intent = Intent(context, DhikrVoiceService::class.java).apply {
                action = DhikrVoiceService.ACTION_SPEAK_DHIKR
                putExtra(DhikrVoiceService.EXTRA_VOICE_PHRASE, speechPhraseFor(preset))
                putExtra(DhikrVoiceService.EXTRA_VOICE_PROFILE, voiceProfileFor(preset).id)
                putExtra(DhikrVoiceService.EXTRA_NOTIFICATION_TITLE, notificationTitleFor(preset))
                putExtra(DhikrVoiceService.EXTRA_MAX_DURATION_MS, maxDurationMs)
                if (validCustomPath.isNotEmpty()) {
                    putExtra(DhikrVoiceService.EXTRA_CUSTOM_VOICE_PATH, validCustomPath)
                }
            }
            ContextCompat.startForegroundService(context, intent)
            true
        }.getOrDefault(false)
    }

    suspend fun downloadShaarawyDuaAudio(context: Context): Pair<String, String>? = withContext(Dispatchers.IO) {
        val targetFile = cachedShaarawyAudioFile(context)
        if (targetFile.exists() && targetFile.length() > 1024L) {
            return@withContext targetFile.absolutePath to "دعاء الشيخ الشعراوي بعد الأذان (MP3)"
        }

        val archiveCandidates = buildList {
            add("Islamic_Tape-258_uP_bY_mUSLEm")
            addAll(searchArchiveShaarawyIdentifiers())
        }.distinct()

        for (identifier in archiveCandidates) {
            val url = resolveArchiveShaarawyMp3Url(identifier) ?: continue
            if (downloadBinary(url, targetFile)) {
                return@withContext targetFile.absolutePath to "دعاء الشيخ الشعراوي بعد الأذان (MP3)"
            }
        }
        null
    }

    private fun searchArchiveShaarawyIdentifiers(): List<String> {
        return try {
            val query = URLEncoder.encode(
                "(title:(الشعراوي) OR title:(shaarawy) OR title:(shaarawi)) AND (title:(دعاء) OR title:(الأذان) OR title:(dua) OR title:(adhan)) AND mediatype:(audio)",
                "UTF-8"
            )
            val conn = (URL("https://archive.org/advancedsearch.php?q=$query&fl[]=identifier&rows=6&output=json").openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 10000
                setRequestProperty("User-Agent", "Alkarim-Miqat-Player")
            }
            conn.connect()
            if (conn.responseCode !in 200..299) return emptyList()
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val docs = JSONObject(body).optJSONObject("response")?.optJSONArray("docs") ?: return emptyList()
            buildList {
                for (i in 0 until docs.length()) {
                    val id = docs.optJSONObject(i)?.optString("identifier").orEmpty()
                    if (id.isNotBlank()) add(id)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun resolveArchiveShaarawyMp3Url(identifier: String): String? {
        return try {
            val conn = (URL("https://archive.org/metadata/$identifier/files").openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 10000
                setRequestProperty("User-Agent", "Alkarim-Miqat-Player")
            }
            conn.connect()
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val result = JSONObject(body).optJSONArray("result") ?: return null
            val mp3Names = mutableListOf<String>()
            for (i in 0 until result.length()) {
                val name = result.optJSONObject(i)?.optString("name", "").orEmpty()
                if (name.endsWith(".mp3", ignoreCase = true)) {
                    mp3Names.add(name)
                }
            }
            if (mp3Names.isEmpty()) return null
            val chosen = mp3Names.firstOrNull { name ->
                val lower = name.lowercase(Locale.US)
                lower.contains("adhan") || lower.contains("azan") || lower.contains("adan") ||
                    name.contains("أذان") || name.contains("اذان") || name.contains("الدعوة")
            } ?: mp3Names.firstOrNull { name ->
                val lower = name.lowercase(Locale.US)
                lower.contains("dua") || lower.contains("doa") || name.contains("دعاء")
            } ?: return null
            val encoded = URLEncoder.encode(chosen, "UTF-8").replace("+", "%20")
            "https://archive.org/download/$identifier/$encoded"
        } catch (_: Exception) {
            null
        }
    }

    private fun downloadBinary(urlStr: String, dest: File): Boolean {
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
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

    fun importCustomAudioFile(context: Context, uri: Uri): Pair<String, String>? {
        val resolver = context.contentResolver
        val displayName = runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "دعاء بعد الأذان"

        val dir = File(context.filesDir, DUA_DIR_NAME).apply { mkdirs() }
        val targetFile = File(dir, "custom_post_adhan_dua.mp3")
        return runCatching {
            resolver.openInputStream(uri)?.use { input ->
                targetFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            if (!targetFile.exists() || targetFile.length() == 0L) return null
            targetFile.absolutePath to displayName
        }.getOrNull()
    }
}
