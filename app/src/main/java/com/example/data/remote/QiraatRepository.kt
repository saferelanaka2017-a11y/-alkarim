package com.example.data.remote

import android.content.Context
import com.example.data.model.MuallimTeacherAudio
import com.example.data.model.QiraatCatalog
import com.example.data.model.QuranReciter
import com.example.data.model.SurahAyahText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

class QiraatRepository(
    private val context: Context,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()
) {
    val qiraatRootDir: File
        get() = File(context.filesDir, "alkarim_qiraat").apply { if (!exists()) mkdirs() }

    private val textsCacheDir: File
        get() = File(qiraatRootDir, "texts").apply { if (!exists()) mkdirs() }

    private val legacyCacheDir: File
        get() = File(context.filesDir, "qiraat_cache")

    private val recitersCacheFile: File
        get() = File(textsCacheDir, "mp3quran_reciters_ar.json")

    private val legacyRecitersCacheFile: File
        get() = File(legacyCacheDir, "mp3quran_reciters_ar.json")

    private suspend fun loadRawMp3QuranDirectoryJson(forceRefresh: Boolean = false): String? {
        val cachedJson = if (!forceRefresh) {
            readFirstAvailableText(recitersCacheFile, legacyRecitersCacheFile, minLen = 100L)
        } else {
            null
        }
        return cachedJson ?: fetchFirstValid(
            urls = listOf(
                "https://www.mp3quran.net/api/v3/reciters?language=ar",
                "https://mp3quran.net/api/v3/reciters?language=ar"
            )
        )?.takeIf { it.contains("reciters") }?.also { downloaded ->
            runCatching { recitersCacheFile.writeText(downloaded) }
        }
        ?: readFirstAvailableText(recitersCacheFile, legacyRecitersCacheFile, minLen = 100L)
    }

    suspend fun loadDynamicQiraatTeachers(forceRefresh: Boolean = false): List<MuallimTeacherAudio> =
        withContext(Dispatchers.IO) {
            val rawJson = loadRawMp3QuranDirectoryJson(forceRefresh)
            if (rawJson.isNullOrBlank()) return@withContext emptyList()
            parseMp3QuranRecitersJson(rawJson)
        }

    suspend fun loadAllMp3QuranReciters(forceRefresh: Boolean = false): List<QuranReciter> =
        withContext(Dispatchers.IO) {
            val rawJson = loadRawMp3QuranDirectoryJson(forceRefresh)
            if (rawJson.isNullOrBlank()) return@withContext emptyList()
            parseAllRecitersForDirectory(rawJson)
        }

    private val simpleQuranProvider: SimpleQuranAssetProvider by lazy {
        SimpleQuranAssetProvider(context)
    }

    suspend fun loadSurahAyahs(
        surahNumber: Int,
        riwayahId: String
    ): List<SurahAyahText> = withContext(Dispatchers.IO) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val riwayah = QiraatCatalog.findRiwayah(riwayahId)
        val slug = riwayah.fawazEditionSlug

        if (slug != null) {
            val cacheFile = File(textsCacheDir, "surah_${safeSurah}_$slug.json")
            val legacyFile = File(legacyCacheDir, "surah_${safeSurah}_$slug.json")

            val cached = readFirstAvailableText(cacheFile, legacyFile, minLen = 40L)
            if (!cached.isNullOrBlank()) {
                val parsedCached = parseFawazSurahJson(cached).ifEmpty { parseAlquranCloudSurahJson(cached) }
                if (parsedCached.isNotEmpty()) {
                    if (!cacheFile.exists()) runCatching { cacheFile.writeText(cached) }
                    return@withContext parsedCached
                }
            }

            // Try Riwayah-specific edition from fawazahmed0/quran-api with multi-mirror fallback
            val rawFawaz = fetchFirstValid(
                urls = listOf(
                    "https://cdn.jsdelivr.net/gh/fawazahmed0/quran-api@1/editions/$slug/$safeSurah.json",
                    "https://raw.githubusercontent.com/fawazahmed0/quran-api/1/editions/$slug/$safeSurah.json"
                )
            )
            if (!rawFawaz.isNullOrBlank()) {
                val parsed = parseFawazSurahJson(rawFawaz)
                if (parsed.isNotEmpty()) {
                    runCatching { cacheFile.writeText(rawFawaz) }
                    return@withContext parsed
                }
            }
        }

        // Offline attached Mushaf (`quran_simple.txt`) for Hafs & default fallback
        simpleQuranProvider.getVersesForSurah(safeSurah)
    }

    internal fun parseMp3QuranRecitersJson(raw: String): List<MuallimTeacherAudio> {
        return runCatching {
            val root = JSONObject(raw)
            val recitersArr = root.optJSONArray("reciters") ?: return emptyList()
            buildList {
                for (i in 0 until recitersArr.length()) {
                    val reciterObj = recitersArr.optJSONObject(i) ?: continue
                    val reciterId = reciterObj.optInt("id", i + 1)
                    val reciterName = reciterObj.optString("name", "").trim()
                    if (reciterName.isEmpty()) continue

                    val moshafs = reciterObj.optJSONArray("moshaf") ?: continue
                    for (m in 0 until moshafs.length()) {
                        val mObj = moshafs.optJSONObject(m) ?: continue
                        val moshafId = mObj.optInt("id", m + 1)
                        val moshafName = mObj.optString("name", "").trim()
                        val rawServer = mObj.optString("server", "").trim().trimEnd('/')
                        val server = if (rawServer.startsWith("http://")) {
                            "https://${rawServer.removePrefix("http://")}"
                        } else {
                            rawServer
                        }
                        if (!server.startsWith("https://")) continue

                        val matchedRiwayahIds = QiraatCatalog.matchRiwayahIdsForMoshafName(moshafName)
                        if (matchedRiwayahIds.isEmpty()) continue

                        val surahListRaw = mObj.optString("surah_list", "")
                        val supportedSet = surahListRaw.split(',')
                            .mapNotNull { it.trim().toIntOrNull() }
                            .filter { it in 1..114 }
                            .toSet()
                            .ifEmpty { (1..114).toSet() }

                        for (riwayahId in matchedRiwayahIds) {
                            add(
                                MuallimTeacherAudio(
                                    id = "mp3q_${reciterId}_${moshafId}_$riwayahId",
                                    nameAr = "$reciterName ($moshafName)",
                                    styleAr = "تلاوة كاملة للقراءة (${supportedSet.size} سورة)",
                                    riwayahId = riwayahId,
                                    isAyahByAyah = false,
                                    surahServerUrl = server,
                                    supportedSurahs = supportedSet,
                                    isFromLiveApi = true
                                )
                            )
                        }
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    internal fun parseAllRecitersForDirectory(raw: String): List<QuranReciter> {
        return runCatching {
            val root = JSONObject(raw)
            val recitersArr = root.optJSONArray("reciters") ?: return emptyList()
            buildList {
                for (i in 0 until recitersArr.length()) {
                    val reciterObj = recitersArr.optJSONObject(i) ?: continue
                    val reciterId = reciterObj.optInt("id", i + 1)
                    val reciterName = reciterObj.optString("name", "").trim()
                    if (reciterName.isEmpty()) continue

                    val moshafs = reciterObj.optJSONArray("moshaf") ?: continue
                    val multiMoshaf = moshafs.length() > 1
                    for (m in 0 until moshafs.length()) {
                        val mObj = moshafs.optJSONObject(m) ?: continue
                        val moshafId = mObj.optInt("id", m + 1)
                        val moshafName = mObj.optString("name", "").trim().ifEmpty { "المصحف المرتل" }
                        val rawServer = mObj.optString("server", "").trim().trimEnd('/')
                        val server = if (rawServer.startsWith("http://")) {
                            "https://${rawServer.removePrefix("http://")}"
                        } else {
                            rawServer
                        }
                        if (!server.startsWith("https://")) continue

                        val surahListRaw = mObj.optString("surah_list", "")
                        val supportedSet = surahListRaw.split(',')
                            .mapNotNull { it.trim().toIntOrNull() }
                            .filter { it in 1..114 }
                            .toSet()
                            .ifEmpty { (1..114).toSet() }

                        val displayName = if (multiMoshaf && !reciterName.contains(moshafName)) {
                            "$reciterName ($moshafName)"
                        } else {
                            reciterName
                        }
                        add(
                            QuranReciter(
                                id = "mp3q_rec_${reciterId}_$moshafId",
                                nameAr = displayName,
                                styleAr = moshafName,
                                countryOrMosqueAr = "${supportedSet.size} سورة • MP3Quran",
                                baseAudioUrl = server,
                                isNewReciter = false,
                                supportedSurahs = supportedSet,
                                isFromLiveApi = true
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    internal fun parseAlquranCloudSurahJson(raw: String): List<SurahAyahText> {
        return runCatching {
            val root = JSONObject(raw)
            val ayahs = root.optJSONObject("data")?.optJSONArray("ayahs") ?: return emptyList()
            buildList {
                for (i in 0 until ayahs.length()) {
                    val obj = ayahs.optJSONObject(i) ?: continue
                    val numInSurah = obj.optInt("numberInSurah", i + 1)
                    val text = obj.optString("text", "").trim()
                    val juz = obj.optInt("juz", 1)
                    val page = obj.optInt("page", 1)
                    if (text.isNotEmpty()) {
                        add(SurahAyahText(numberInSurah = numInSurah, textAr = text, juz = juz, page = page))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    internal fun parseFawazSurahJson(raw: String): List<SurahAyahText> {
        return runCatching {
            val root = JSONObject(raw)
            val chapter = root.optJSONArray("chapter") ?: return emptyList()
            buildList {
                for (i in 0 until chapter.length()) {
                    val obj = chapter.optJSONObject(i) ?: continue
                    val verse = obj.optInt("verse", i + 1)
                    val text = obj.optString("text", "").trim()
                    if (text.isNotEmpty()) {
                        add(SurahAyahText(numberInSurah = verse, textAr = text))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun readFirstAvailableText(primary: File, fallback: File, minLen: Long): String? {
        if (primary.exists() && primary.length() > minLen) {
            return runCatching { primary.readText() }.getOrNull()
        }
        if (fallback.exists() && fallback.length() > minLen) {
            return runCatching { fallback.readText() }.getOrNull()
        }
        return null
    }

    private fun fetchFirstValid(urls: List<String>): String? {
        for (url in urls) {
            repeat(2) {
                val res = fetchUrl(url)
                if (!res.isNullOrBlank()) return res
            }
        }
        return null
    }

    private fun fetchUrl(url: String): String? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "Alkarim-Qiraat-Client/2.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val contentType = resp.header("Content-Type").orEmpty().lowercase()
                if (contentType.contains("text/html")) return null
                resp.body?.string()
            }
        } catch (_: Exception) {
            null
        }
    }
}
