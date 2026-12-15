package com.example.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import com.example.data.model.DailyQuizPack
import com.example.data.model.IslamicQuizBank
import com.example.data.model.IslamicQuizQuestion
import com.example.data.model.QuranCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.random.Random

class DailyIslamicQuizRepository(
    private val context: Context,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
) {
    private val cacheFile: File
        get() = File(context.filesDir, CACHE_FILE_NAME)

    private val simpleQuranProvider by lazy { SimpleQuranAssetProvider(context) }

    fun loadCachedPack(): DailyQuizPack? {
        val file = cacheFile
        if (!file.exists()) return null
        return runCatching {
            val raw = file.readText(Charsets.UTF_8)
            jsonToCache(raw)
        }.getOrNull()
    }

    fun saveCachedPack(pack: DailyQuizPack) {
        runCatching {
            cacheFile.writeText(cacheToJson(pack), Charsets.UTF_8)
        }
    }

    /**
     * Loads today's cached pack if it matches [dateKey] and [batchIndex],
     * otherwise deterministically builds a fresh date-seeded daily pack immediately
     * using offline curated + Quran catalog/verse questions.
     */
    suspend fun loadOrGenerateDailyPack(
        dateKey: String,
        batchIndex: Int = 0
    ): DailyQuizPack = withContext(Dispatchers.IO) {
        val cached = loadCachedPack()
        if (cached != null &&
            cached.dateKey == dateKey &&
            cached.batchIndex == batchIndex &&
            cached.questions.isNotEmpty()
        ) {
            return@withContext cached
        }
        val offlinePack = generateOfflineDailyPack(dateKey = dateKey, batchIndex = batchIndex)
        saveCachedPack(offlinePack)
        offlinePack
    }

    /**
     * Renews today's questions from live Islamic APIs (AlQuran Cloud, Fawazahmed0 Hadith, AlAdhan Hijri),
     * merges them with fresh date-seeded questions, and persists the updated daily pack.
     */
    suspend fun syncDailyQuizFromInternet(
        dateKey: String,
        batchIndex: Int = 0
    ): Result<DailyQuizPack> = withContext(Dispatchers.IO) {
        runCatching {
            val seed = seedFor(dateKey, batchIndex)
            val rng = Random(seed)

            val onlineQuestions = mutableListOf<IslamicQuizQuestion>()
            var hijriLabelAr = ""

            // 1) Fetch today's Hijri date label (AlAdhan)
            runCatching {
                val hijriJson = executeGet("https://api.aladhan.com/v1/gToH")
                if (!hijriJson.isNullOrBlank()) {
                    hijriLabelAr = parseAlAdhanHijriLabel(hijriJson)
                    buildAlAdhanHijriQuestion(hijriJson, dateKey)?.let { onlineQuestions.add(it) }
                }
            }

            // 2) Fetch 3 live verified Quran Ayah questions (AlQuran Cloud)
            val candidateAyahGlobals = selectDailyAyahGlobalIds(dateKey, batchIndex, count = 3)
            for (globalId in candidateAyahGlobals) {
                runCatching {
                    val ayahJson = executeGet("https://api.alquran.cloud/v1/ayah/$globalId/quran-simple")
                    if (!ayahJson.isNullOrBlank()) {
                        parseAlQuranAyahQuestion(ayahJson, rng)?.let { onlineQuestions.add(it) }
                    }
                }
            }

            // 3) Fetch authentic Hadith narrator questions (Fawazahmed0 Nawawi Arabic edition)
            runCatching {
                val hadithJson = executeGet(
                    "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ara-nawawi.min.json"
                )
                if (!hadithJson.isNullOrBlank()) {
                    onlineQuestions.addAll(
                        parseNawawiHadithQuestions(
                            rawJson = hadithJson,
                            seed = seed,
                            maxQuestions = 3
                        )
                    )
                }
            }

            check(onlineQuestions.isNotEmpty()) {
                "تعذّر الاتصال بمصادر الأسئلة الآن"
            }

            val fallbackLocal = generateOfflineDailyQuestions(
                dateKey = dateKey,
                batchIndex = batchIndex,
                desiredCount = QUESTIONS_PER_DAILY_PACK
            )
            val combined = mergeDistinctQuestions(
                primary = onlineQuestions,
                secondary = fallbackLocal,
                limit = QUESTIONS_PER_DAILY_PACK
            )

            val pack = DailyQuizPack(
                dateKey = dateKey,
                batchIndex = batchIndex,
                syncedFromInternet = true,
                lastSyncMillis = System.currentTimeMillis(),
                hijriDateLabelAr = hijriLabelAr,
                sourceSummaryAr = "تحديث يومي مباشر (القرآن الكريم والأربعون النووية)",
                questions = combined
            )
            saveCachedPack(pack)
            pack
        }
    }

    fun generateOfflineDailyPack(
        dateKey: String,
        batchIndex: Int = 0
    ): DailyQuizPack {
        val questions = generateOfflineDailyQuestions(
            dateKey = dateKey,
            batchIndex = batchIndex,
            desiredCount = QUESTIONS_PER_DAILY_PACK
        )
        return DailyQuizPack(
            dateKey = dateKey,
            batchIndex = batchIndex,
            syncedFromInternet = false,
            lastSyncMillis = 0L,
            hijriDateLabelAr = "",
            sourceSummaryAr = "أسئلة اليوم المجدولة (القرآن الكريم وبنك المعرفة)",
            questions = questions
        )
    }

    internal fun generateOfflineDailyQuestions(
        dateKey: String,
        batchIndex: Int,
        desiredCount: Int = QUESTIONS_PER_DAILY_PACK
    ): List<IslamicQuizQuestion> {
        val seed = seedFor(dateKey, batchIndex)
        val rng = Random(seed)

        // Dynamic date-seeded Quran Surah metadata + verse questions
        val dynamicQuranQuestions = buildOfflineQuranDynamicQuestions(dateKey, batchIndex, rng)

        // Shuffle curated bank deterministically for this date + batch
        val shuffledCurated = IslamicQuizBank.curatedQuestions.shuffled(rng)

        return mergeDistinctQuestions(
            primary = dynamicQuranQuestions.take(3),
            secondary = shuffledCurated + dynamicQuranQuestions.drop(3),
            limit = desiredCount
        )
    }

    private fun buildOfflineQuranDynamicQuestions(
        dateKey: String,
        batchIndex: Int,
        rng: Random
    ): List<IslamicQuizQuestion> {
        val result = mutableListOf<IslamicQuizQuestion>()
        val allSurahs = QuranCatalog.surahs
        val pickedSurahs = allSurahs.shuffled(rng).take(6)

        // Try generating 2 verified verse-to-surah questions from local quran_simple.txt if available
        if (simpleQuranProvider.isBundledTextAvailable()) {
            var verseAdded = 0
            for (surah in pickedSurahs) {
                if (verseAdded >= 2) break
                val verses = runCatching { simpleQuranProvider.getVersesForSurah(surah.number) }
                    .getOrDefault(emptyList())
                    .filter { v ->
                        val wc = v.textAr.trim().split(Regex("\\s+")).size
                        wc in 5..22 && v.numberInSurah > 1
                    }
                if (verses.isNotEmpty()) {
                    val chosenVerse = verses[rng.nextInt(verses.size)]
                    val distractors = allSurahs
                        .filter { it.number != surah.number }
                        .shuffled(rng)
                        .take(3)
                        .map { "سورة ${it.nameAr}" }
                    val correctOption = "سورة ${surah.nameAr}"
                    val options = (distractors + correctOption).shuffled(rng)
                    val correctIdx = options.indexOf(correctOption)
                    result.add(
                        IslamicQuizQuestion(
                            id = "offline_verse_${dateKey}_${batchIndex}_${surah.number}_${chosenVerse.numberInSurah}",
                            promptAr = "في أي سورة وردت هذه الآية الكريمة؟\n﴿${chosenVerse.textAr}﴾",
                            optionsAr = options,
                            correctIndex = correctIdx,
                            explanationAr = "الآية رقم ${chosenVerse.numberInSurah} من سورة ${surah.nameAr} (الجزء ${surah.juzNumber}).",
                            categoryAr = "القرآن الكريم",
                            isOnlineSynced = false
                        )
                    )
                    verseAdded++
                }
            }
        }

        // Add Surah Juz / Revelation / Verse count questions from the 114 surah catalog
        val metaSurah = pickedSurahs.lastOrNull()
        if (metaSurah != null) {
            val distractors = listOf(1, 5, 10, 15, 20, 25, 28, 29, 30)
                .filter { it != metaSurah.juzNumber }
                .shuffled(rng)
                .take(3)
                .map { "الجزء $it" }
            val correctLabel = "الجزء ${metaSurah.juzNumber}"
            val options = (distractors + correctLabel).shuffled(rng)
            result.add(
                IslamicQuizQuestion(
                    id = "offline_juz_${dateKey}_${batchIndex}_${metaSurah.number}",
                    promptAr = "في أي جزء تبدأ سورة ${metaSurah.nameAr}؟",
                    optionsAr = options,
                    correctIndex = options.indexOf(correctLabel),
                    explanationAr = "تقع بداية سورة ${metaSurah.nameAr} في الجزء ${metaSurah.juzNumber} (صفحة ${metaSurah.startPage} بالمصحف الشريف).",
                    categoryAr = "القرآن الكريم",
                    isOnlineSynced = false
                )
            )
        }

        val revSurah = pickedSurahs.firstOrNull { it.number != metaSurah?.number }
        if (revSurah != null) {
            val correctRev = if (revSurah.isMakki) "مكية" else "مدنية"
            val options = listOf(
                "مكية",
                "مدنية",
                "نزلت بالمدينة فقط في آخر العهد ثم نُسخت",
                "ليست من سور المصحف العثماني"
            )
            result.add(
                IslamicQuizQuestion(
                    id = "offline_rev_${dateKey}_${batchIndex}_${revSurah.number}",
                    promptAr = "سورة ${revSurah.nameAr} (ترتيبها ${revSurah.number} وعدد آياتها ${revSurah.versesCount}) هي سورة:",
                    optionsAr = options,
                    correctIndex = options.indexOf(correctRev),
                    explanationAr = "سورة ${revSurah.nameAr} سورة $correctRev، وترتيبها في المصحف ${revSurah.number}، وعدد آياتها ${revSurah.versesCount} آية.",
                    categoryAr = "علوم القرآن",
                    isOnlineSynced = false
                )
            )
        }

        return result
    }

    private fun executeGet(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .get()
            .build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) null else response.body?.string()
        }
    }

    private fun selectDailyAyahGlobalIds(dateKey: String, batchIndex: Int, count: Int): List<Int> {
        val rng = Random(seedFor(dateKey, batchIndex) xor 0x5A17C9L)
        // Curated high-recognizability global ayah IDs across famous surahs (within 1..6236)
        val landmarkGlobals = listOf(
            262, // Al-Baqarah 255 (Ayat al-Kursi)
            292, // Al-Baqarah 285
            293, // Al-Baqarah 286
            484, // Aal-Imran 191
            678, // Al-Ma'idah 3
            1161, // Yusuf 101
            1750, // Al-Kahf 10
            2210, // Maryam 30
            2580, // Al-Mu'minun 1
            2740, // An-Nur 35
            3715, // Yasin 58
            4150, // Az-Zumar 53
            4628, // Al-Hujurat 13
            4915, // Ar-Rahman 13
            5241, // Al-Mulk 1
            5580, // Al-Qalam 4
            5960, // Ad-Duha 5
            6125, // Al-Asr 1
            6222  // Al-Ikhlas 1
        )
        return landmarkGlobals.shuffled(rng).take(count)
    }

    companion object {
        private const val CACHE_FILE_NAME = "daily_quiz_cache.json"
        const val QUESTIONS_PER_DAILY_PACK = 8

        fun isNetworkConnected(context: Context): Boolean = runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val network = cm.activeNetwork ?: return false
                val caps = cm.getNetworkCapabilities(network) ?: return false
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ||
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
            } else {
                @Suppress("DEPRECATION")
                cm.activeNetworkInfo?.isConnected == true
            }
        }.getOrDefault(false)

        fun seedFor(dateKey: String, batchIndex: Int): Long {
            var h = 1125899906842597L
            for (ch in "$dateKey#$batchIndex") {
                h = 31L * h + ch.code.toLong()
            }
            return h
        }

        fun mergeDistinctQuestions(
            primary: List<IslamicQuizQuestion>,
            secondary: List<IslamicQuizQuestion>,
            limit: Int
        ): List<IslamicQuizQuestion> {
            val out = mutableListOf<IslamicQuizQuestion>()
            val seenPrompts = hashSetOf<String>()
            for (q in primary + secondary) {
                if (q.optionsAr.size != 4 || q.correctIndex !in 0..3) continue
                val key = q.promptAr.trim()
                if (seenPrompts.add(key)) {
                    out.add(q)
                    if (out.size >= limit) break
                }
            }
            return out
        }

        fun parseRemoteQuizFeedJson(rawJson: String): List<IslamicQuizQuestion> {
            return runCatching {
                val trimmed = rawJson.trim()
                val arr = if (trimmed.startsWith("[")) {
                    JSONArray(trimmed)
                } else {
                    JSONObject(trimmed).optJSONArray("questions") ?: JSONArray()
                }
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val prompt = obj.optString("promptAr").trim()
                        val optsArr = obj.optJSONArray("optionsAr") ?: continue
                        val opts = (0 until optsArr.length())
                            .map { optsArr.optString(it).trim() }
                            .filter { it.isNotEmpty() }
                        val correctIdx = obj.optInt("correctIndex", -1)
                        val explanation = obj.optString("explanationAr").trim()
                        val category = obj.optString("categoryAr", "تحديث يومي").trim()
                        val id = obj.optString("id", "remote_$i").trim()
                        if (prompt.isNotEmpty() && opts.size == 4 && correctIdx in 0..3) {
                            add(
                                IslamicQuizQuestion(
                                    id = id,
                                    promptAr = prompt,
                                    optionsAr = opts,
                                    correctIndex = correctIdx,
                                    explanationAr = explanation.ifBlank { "الإجابة الصحيحة: ${opts[correctIdx]}" },
                                    categoryAr = category.ifBlank { "تحديث يومي" },
                                    isOnlineSynced = obj.optBoolean("isOnlineSynced", true)
                                )
                            )
                        }
                    }
                }
            }.getOrDefault(emptyList())
        }

        fun parseAlQuranAyahQuestion(rawJson: String, rng: Random): IslamicQuizQuestion? {
            return runCatching {
                val root = JSONObject(rawJson)
                if (root.optInt("code") != 200) return null
                val data = root.optJSONObject("data") ?: return null
                val text = data.optString("text").trim()
                val numberInSurah = data.optInt("numberInSurah")
                val juz = data.optInt("juz", 1)
                val page = data.optInt("page", 1)
                val surahObj = data.optJSONObject("surah") ?: return null
                val surahNum = surahObj.optInt("number", 0)
                val catalogName = QuranCatalog.surahs.firstOrNull { it.number == surahNum }?.nameAr
                val rawApiName = surahObj.optString("name").removePrefix("سُورَةُ ").removePrefix("سورة ").trim()
                val cleanSurahName = catalogName ?: rawApiName

                if (text.isBlank() || cleanSurahName.isBlank() || surahNum !in 1..114) return null

                val correctLabel = "سورة $cleanSurahName"
                val distractors = QuranCatalog.surahs
                    .filter { it.number != surahNum }
                    .shuffled(rng)
                    .take(3)
                    .map { "سورة ${it.nameAr}" }
                val options = (distractors + correctLabel).shuffled(rng)
                val snippet = if (text.length > 170) text.take(167) + "..." else text

                IslamicQuizQuestion(
                    id = "alquran_online_${surahNum}_$numberInSurah",
                    promptAr = "في أي سورة وردت هذه الآية الكريمة؟\n﴿$snippet﴾",
                    optionsAr = options,
                    correctIndex = options.indexOf(correctLabel),
                    explanationAr = "هذه الآية رقم $numberInSurah في $correctLabel، بالجزء $juz (صفحة $page).",
                    categoryAr = "القرآن الكريم (مباشر)",
                    isOnlineSynced = true
                )
            }.getOrNull()
        }

        private data class KnownNarrator(val token: String, val displayName: String)

        private val KNOWN_NARRATORS = listOf(
            KnownNarrator("أبي هريرة", "أبو هريرة رضي الله عنه"),
            KnownNarrator("عمر بن الخطاب", "عمر بن الخطاب رضي الله عنه"),
            KnownNarrator("عبد الله بن مسعود", "عبد الله بن مسعود رضي الله عنه"),
            KnownNarrator("ابن مسعود", "عبد الله بن مسعود رضي الله عنه"),
            KnownNarrator("عائشة", "أم المؤمنين عائشة رضي الله عنها"),
            KnownNarrator("أنس بن مالك", "أنس بن مالك رضي الله عنه"),
            KnownNarrator("أبي سعيد الخدري", "أبو سعيد الخدري رضي الله عنه"),
            KnownNarrator("معاذ بن جبل", "معاذ بن جبل رضي الله عنه"),
            KnownNarrator("عبد الله بن عباس", "عبد الله بن عباس رضي الله عنهما"),
            KnownNarrator("ابن عباس", "عبد الله بن عباس رضي الله عنهما"),
            KnownNarrator("النعمان بن بشير", "النعمان بن بشير رضي الله عنه"),
            KnownNarrator("أبي مالك الأشعري", "أبو مالك الأشعري رضي الله عنه"),
            KnownNarrator("ابن عمر", "عبد الله بن عمر رضي الله عنهما"),
            KnownNarrator("أبي ذر", "أبو ذر الغفاري رضي الله عنه"),
            KnownNarrator("تميم الداري", "تميم الداري رضي الله عنه")
        )

        fun parseNawawiHadithQuestions(
            rawJson: String,
            seed: Long,
            maxQuestions: Int = 3
        ): List<IslamicQuizQuestion> {
            return runCatching {
                val root = JSONObject(rawJson)
                val arr = root.optJSONArray("hadiths") ?: return emptyList()
                val rng = Random(seed xor 0x3377L)
                val candidates = mutableListOf<Pair<Int, IslamicQuizQuestion>>()

                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val hadithNum = obj.optInt("hadithnumber", i + 1)
                    val fullText = obj.optString("text").trim()
                    if (fullText.length < 40) continue

                    val opening = fullText.take(140)
                    val matchedNarrator = KNOWN_NARRATORS.firstOrNull { opening.contains(it.token) }
                        ?: continue

                    val bodyStart = fullText.indexOf('«').takeIf { it >= 0 }
                        ?: fullText.indexOf('"').takeIf { it >= 0 }
                        ?: fullText.indexOf(':').takeIf { it in 10..90 }?.plus(1)
                        ?: continue
                    val matn = fullText.substring(bodyStart).trim()
                        .replace(Regex("\\s+"), " ")
                        .take(150)
                        .let { if (fullText.length - bodyStart > 150) "$it..." else it }
                    if (matn.length < 25) continue

                    val allNames = KNOWN_NARRATORS.map { it.displayName }.distinct()
                    val distractors = allNames
                        .filter { it != matchedNarrator.displayName }
                        .shuffled(rng)
                        .take(3)
                    val options = (distractors + matchedNarrator.displayName).shuffled(rng)

                    candidates.add(
                        hadithNum to IslamicQuizQuestion(
                            id = "nawawi_online_$hadithNum",
                            promptAr = "من الصحابي الجليل راوي هذا الحديث النبوي من الأربعين النووية؟\n$matn",
                            optionsAr = options,
                            correctIndex = options.indexOf(matchedNarrator.displayName),
                            explanationAr = "الحديث رقم $hadithNum في الأربعين النووية رواه ${matchedNarrator.displayName}.",
                            categoryAr = "الحديث الشريف (مباشر)",
                            isOnlineSynced = true
                        )
                    )
                }

                candidates
                    .shuffled(rng)
                    .distinctBy { it.second.explanationAr }
                    .take(maxQuestions)
                    .map { it.second }
            }.getOrDefault(emptyList())
        }

        fun parseAlAdhanHijriLabel(rawJson: String): String {
            return runCatching {
                val data = JSONObject(rawJson).optJSONObject("data") ?: return ""
                val hijri = data.optJSONObject("hijri") ?: return ""
                val day = hijri.optString("day").trim()
                val monthAr = hijri.optJSONObject("month")?.optString("ar")?.trim().orEmpty()
                val year = hijri.optString("year").trim()
                if (day.isNotEmpty() && monthAr.isNotEmpty() && year.isNotEmpty()) {
                    "$day $monthAr $year هـ"
                } else ""
            }.getOrDefault("")
        }

        fun buildAlAdhanHijriQuestion(rawJson: String, dateKey: String): IslamicQuizQuestion? {
            return runCatching {
                val data = JSONObject(rawJson).optJSONObject("data") ?: return null
                val hijri = data.optJSONObject("hijri") ?: return null
                val monthObj = hijri.optJSONObject("month") ?: return null
                val monthNum = monthObj.optInt("number", 0)
                val monthAr = monthObj.optString("ar").trim()
                if (monthNum !in 1..12 || monthAr.isBlank()) return null

                val nextMonthNames = listOf(
                    "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
                    "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
                    "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
                )
                val nextIndex = monthNum % 12
                val nextMonthName = nextMonthNames[nextIndex]
                val distractors = nextMonthNames
                    .filter { it != nextMonthName && it != monthAr }
                    .shuffled(Random(abs(dateKey.hashCode().toLong())))
                    .take(3)
                val options = (distractors + nextMonthName).shuffled(Random(dateKey.hashCode()))

                IslamicQuizQuestion(
                    id = "hijri_online_$dateKey",
                    promptAr = "ما الشهر الهجري الذي يلي شهر «$monthAr» (الشهر الحالي رقم $monthNum)؟",
                    optionsAr = options,
                    correctIndex = options.indexOf(nextMonthName),
                    explanationAr = "الترتيب الهجري: بعد شهر $monthAr (الشهر $monthNum) يأتي شهر $nextMonthName.",
                    categoryAr = "التقويم الهجري (مباشر)",
                    isOnlineSynced = true
                )
            }.getOrNull()
        }

        fun cacheToJson(pack: DailyQuizPack): String {
            val root = JSONObject()
            root.put("dateKey", pack.dateKey)
            root.put("batchIndex", pack.batchIndex)
            root.put("syncedFromInternet", pack.syncedFromInternet)
            root.put("lastSyncMillis", pack.lastSyncMillis)
            root.put("hijriDateLabelAr", pack.hijriDateLabelAr)
            root.put("sourceSummaryAr", pack.sourceSummaryAr)
            val arr = JSONArray()
            for (q in pack.questions) {
                val obj = JSONObject()
                obj.put("id", q.id)
                obj.put("promptAr", q.promptAr)
                obj.put("optionsAr", JSONArray(q.optionsAr))
                obj.put("correctIndex", q.correctIndex)
                obj.put("explanationAr", q.explanationAr)
                obj.put("categoryAr", q.categoryAr)
                obj.put("isOnlineSynced", q.isOnlineSynced)
                arr.put(obj)
            }
            root.put("questions", arr)
            return root.toString()
        }

        fun jsonToCache(rawJson: String): DailyQuizPack? {
            return runCatching {
                val root = JSONObject(rawJson)
                val dateKey = root.optString("dateKey").trim()
                if (dateKey.isEmpty()) return null
                val questions = parseRemoteQuizFeedJson(rawJson)
                if (questions.isEmpty()) return null
                DailyQuizPack(
                    dateKey = dateKey,
                    batchIndex = root.optInt("batchIndex", 0),
                    syncedFromInternet = root.optBoolean("syncedFromInternet", false),
                    lastSyncMillis = root.optLong("lastSyncMillis", 0L),
                    hijriDateLabelAr = root.optString("hijriDateLabelAr"),
                    sourceSummaryAr = root.optString("sourceSummaryAr", "أسئلة اليوم المجدولة"),
                    questions = questions
                )
            }.getOrNull()
        }
    }
}
