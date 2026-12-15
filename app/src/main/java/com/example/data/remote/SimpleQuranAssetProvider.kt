package com.example.data.remote

import android.content.Context
import com.example.data.model.QuranCatalog
import com.example.data.model.SurahAyahText
import com.example.ui.components.QuranTextFormatter
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader

data class QuranVerseSearchHit(
    val surahNumber: Int,
    val surahNameAr: String,
    val ayahNumber: Int,
    val pageNumber: Int,
    val juzNumber: Int,
    val textAr: String
)

/**
 * Offline provider for the attached Quran text file (`quran_simple.txt`, sourced from Tanzil Project).
 * Parses `surah|ayah|text` lines cleanly into all 114 surahs and maps all 6,236 verses across
 * the 604 Madinah Mushaf pages with zero network dependency.
 */
class SimpleQuranAssetProvider(private val context: Context) {

    private val parseLock = Any()

    @Volatile
    private var cachedIndex: ParsedQuranIndex? = null

    private data class IndexedVerse(
        val hit: QuranVerseSearchHit,
        val normalizedText: String
    )

    private data class ParsedQuranIndex(
        val totalVerses: Int,
        val versesBySurah: Map<Int, List<SurahAyahText>>,
        val versesByPage: Map<Int, List<QuranPageVerse>>,
        val searchEntries: List<IndexedVerse>
    )

    fun isBundledTextAvailable(): Boolean {
        val assetOk = runCatching {
            context.assets.open(ASSET_FILE_NAME).use { true }
        }.getOrDefault(false)
        if (assetOk) return true
        return fallbackDevAssetFile()?.let { it.exists() && it.length() > MIN_VALID_BYTES } == true
    }

    fun getTotalVersesCount(): Int = getOrParseIndex().totalVerses

    fun getVersesForPage(page: Int): List<QuranPageVerse> {
        val safePage = page.coerceIn(1, QuranCatalog.TOTAL_MUSHAF_PAGES)
        return getOrParseIndex().versesByPage[safePage].orEmpty()
    }

    fun getVersesForSurah(surahNumber: Int): List<SurahAyahText> {
        val safeSurah = surahNumber.coerceIn(1, 114)
        return getOrParseIndex().versesBySurah[safeSurah].orEmpty()
    }

    fun getPageVerseMap(): Map<Int, List<QuranPageVerse>> = getOrParseIndex().versesByPage

    fun searchVerses(query: String, limit: Int = 80): List<QuranVerseSearchHit> {
        val normalizedQuery = QuranTextFormatter.normalizeArabicForSearch(query)
        if (normalizedQuery.isEmpty()) return emptyList()

        val entries = getOrParseIndex().searchEntries
        if (entries.isEmpty()) return emptyList()

        // Support direct "surah:ayah" reference (e.g., "2:255" or "18:10")
        val refMatch = SURAH_AYAH_REF_REGEX.matchEntire(normalizedQuery)
        if (refMatch != null) {
            val sNum = refMatch.groupValues[1].toIntOrNull()
            val aNum = refMatch.groupValues[2].toIntOrNull()
            if (sNum != null && aNum != null && sNum in 1..114 && aNum > 0) {
                return entries
                    .asSequence()
                    .filter { it.hit.surahNumber == sNum && it.hit.ayahNumber == aNum }
                    .map { it.hit }
                    .take(limit)
                    .toList()
            }
        }

        if (normalizedQuery.length < 2) return emptyList()

        val tokens = normalizedQuery.split(' ').filter { it.isNotEmpty() }
        val exactPhraseHits = ArrayList<QuranVerseSearchHit>()
        val tokenComboHits = ArrayList<QuranVerseSearchHit>()

        for (entry in entries) {
            if (entry.normalizedText.contains(normalizedQuery)) {
                exactPhraseHits.add(entry.hit)
                if (exactPhraseHits.size >= limit) break
            } else if (tokens.size > 1 && tokens.all { token -> entry.normalizedText.contains(token) }) {
                if (exactPhraseHits.size + tokenComboHits.size < limit) {
                    tokenComboHits.add(entry.hit)
                }
            }
        }

        return if (exactPhraseHits.size >= limit || tokenComboHits.isEmpty()) {
            exactPhraseHits
        } else {
            (exactPhraseHits + tokenComboHits).take(limit)
        }
    }

    private fun getOrParseIndex(): ParsedQuranIndex {
        cachedIndex?.let { return it }
        synchronized(parseLock) {
            cachedIndex?.let { return it }
            val loaded = loadAndParseIndex()
            if (loaded.totalVerses > 0) {
                cachedIndex = loaded
            }
            return loaded
        }
    }

    private fun loadAndParseIndex(): ParsedQuranIndex {
        val rawBySurah = linkedMapOf<Int, MutableList<Pair<Int, String>>>()
        var totalParsed = 0

        val streamOpened = runCatching {
            context.assets.open(ASSET_FILE_NAME).use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { reader ->
                    totalParsed = parseLines(reader.lineSequence(), rawBySurah)
                }
            }
            true
        }.getOrDefault(false)

        if (!streamOpened || totalParsed == 0) {
            rawBySurah.clear()
            totalParsed = 0
            val devFile = fallbackDevAssetFile()
            if (devFile != null && devFile.exists()) {
                runCatching {
                    devFile.bufferedReader(Charsets.UTF_8).use { reader ->
                        totalParsed = parseLines(reader.lineSequence(), rawBySurah)
                    }
                }
            }
        }

        if (totalParsed == 0) {
            return ParsedQuranIndex(0, emptyMap(), emptyMap(), emptyList())
        }

        val pageMap = linkedMapOf<Int, MutableList<QuranPageVerse>>()
        val surahMap = linkedMapOf<Int, List<SurahAyahText>>()
        val searchList = ArrayList<IndexedVerse>(totalParsed)

        QuranCatalog.surahs.forEach { surahInfo ->
            val rawVerses = rawBySurah[surahInfo.number].orEmpty()
            if (rawVerses.isEmpty()) return@forEach

            val range = QuranCatalog.pageRangeForSurah(surahInfo.number)
            val juz = QuranCatalog.findJuzForPage(range.first)
            val spanPages = (range.last - range.first + 1).coerceAtLeast(1)
            val assignedPages = assignPagesProportionally(rawVerses, range)

            val surahAyahList = ArrayList<SurahAyahText>(rawVerses.size)
            rawVerses.forEachIndexed { idx, (ayahNum, text) ->
                val pageNum = assignedPages.getOrElse(idx) { range.first }
                val verseJuz = if (spanPages > 1) QuranCatalog.findJuzForPage(pageNum) else juz

                surahAyahList.add(
                    SurahAyahText(
                        numberInSurah = ayahNum,
                        textAr = text,
                        juz = verseJuz,
                        page = pageNum
                    )
                )

                val pageBucket = pageMap.getOrPut(pageNum) { mutableListOf() }
                pageBucket.add(
                    QuranPageVerse(
                        surahNameAr = "سورة ${surahInfo.nameAr}",
                        ayahNumberInSurah = ayahNum,
                        textAr = text,
                        surahNumber = surahInfo.number,
                        surahVersesCount = surahInfo.versesCount
                    )
                )

                searchList.add(
                    IndexedVerse(
                        hit = QuranVerseSearchHit(
                            surahNumber = surahInfo.number,
                            surahNameAr = surahInfo.nameAr,
                            ayahNumber = ayahNum,
                            pageNumber = pageNum,
                            juzNumber = verseJuz,
                            textAr = text
                        ),
                        normalizedText = QuranTextFormatter.normalizeArabicForSearch(text)
                    )
                )
            }
            surahMap[surahInfo.number] = surahAyahList
        }

        return ParsedQuranIndex(
            totalVerses = totalParsed,
            versesBySurah = surahMap,
            versesByPage = pageMap,
            searchEntries = searchList
        )
    }

    internal fun parseLines(
        lines: Sequence<String>,
        destination: MutableMap<Int, MutableList<Pair<Int, String>>>
    ): Int {
        var count = 0
        lines.forEach { rawLine ->
            val trimmed = rawLine.trim().removePrefix("\uFEFF")
            if (trimmed.isEmpty() || trimmed.startsWith("#")) return@forEach
            val firstSep = trimmed.indexOf('|')
            if (firstSep <= 0) return@forEach
            val secondSep = trimmed.indexOf('|', firstSep + 1)
            if (secondSep <= firstSep + 1 || secondSep >= trimmed.lastIndex) return@forEach

            val surahNum = trimmed.substring(0, firstSep).trim().toIntOrNull() ?: return@forEach
            val ayahNum = trimmed.substring(firstSep + 1, secondSep).trim().toIntOrNull() ?: return@forEach
            val verseText = trimmed.substring(secondSep + 1).trim()
            if (surahNum !in 1..114 || ayahNum <= 0 || verseText.isEmpty()) return@forEach

            destination.getOrPut(surahNum) { mutableListOf() }.add(ayahNum to verseText)
            count++
        }
        return count
    }

    private fun assignPagesProportionally(
        verses: List<Pair<Int, String>>,
        range: IntRange
    ): IntArray {
        val n = verses.size
        val result = IntArray(n) { range.first }
        val span = (range.last - range.first + 1).coerceAtLeast(1)
        if (n <= 1 || span <= 1) return result
        if (span >= n) {
            for (i in 0 until n) {
                result[i] = (range.first + i).coerceIn(range.first, range.last)
            }
            return result
        }

        val weights = LongArray(n) { i -> (verses[i].second.length + 14).toLong() }
        val totalWeight = weights.sum().coerceAtLeast(1L)

        var cursor = 0
        var cumWeight = 0L
        for (pIdx in 0 until span) {
            val pageNum = range.first + pIdx
            if (pIdx == span - 1) {
                while (cursor < n) {
                    result[cursor] = pageNum
                    cursor++
                }
                break
            }
            val remainingPagesAfter = span - 1 - pIdx
            val targetWeight = (totalWeight * (pIdx + 1).toDouble()) / span.toDouble()
            var takenOnPage = 0
            while (cursor < n - remainingPagesAfter) {
                val w = weights[cursor]
                if (takenOnPage == 0 || (cumWeight + w * 0.5) <= targetWeight) {
                    result[cursor] = pageNum
                    cumWeight += w
                    cursor++
                    takenOnPage++
                } else {
                    break
                }
            }
        }
        return result
    }

    private fun fallbackDevAssetFile(): File? {
        val candidates = listOf(
            File("public/assets/aistudio/quran-simple_c8c2ea9e.txt"),
            File("../public/assets/aistudio/quran-simple_c8c2ea9e.txt"),
            File("app/src/main/assets/$ASSET_FILE_NAME"),
            File("src/main/assets/$ASSET_FILE_NAME")
        )
        return candidates.firstOrNull { it.exists() && it.length() > MIN_VALID_BYTES }
    }

    companion object {
        const val ASSET_FILE_NAME = "quran_simple.txt"
        const val ATTRIBUTION_NAME_AR = "مشروع تنزيل (tanzil.net)"
        private const val MIN_VALID_BYTES = 100_000L
        private val SURAH_AYAH_REF_REGEX = Regex("^(\\d{1,3})\\s*[:/\\-]\\s*(\\d{1,3})$")
    }
}
