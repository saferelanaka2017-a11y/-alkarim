package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PreferencesRepository
import com.example.data.local.QuranPrefs
import com.example.data.model.QiraatCatalog
import com.example.data.model.QiraatImam
import com.example.data.model.SurahAyahText
import com.example.data.remote.QiraatRepository
import com.example.service.MuallimOfflineDownloadState
import com.example.service.MuallimPlaybackState
import com.example.service.QuranMuallimPlayer
import com.example.ui.components.QuranMuallimTab
import com.example.ui.theme.MiqatTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QiraatMuallimFeatureTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `qiraat catalog covers all ten imams, seventeen riwayat, and has no dead server16 links`() {
        val coveredImams = QiraatCatalog.riwayat.map { it.imam }.toSet()
        assertEquals(QiraatImam.entries.toSet(), coveredImams)
        assertEquals(10, coveredImams.size)
        assertTrue(QiraatCatalog.riwayat.size >= 17)

        // Ensure every single riwayah has at least one dedicated teacher with its own riwayahId
        for (riwayah in QiraatCatalog.riwayat) {
            val teachers = QiraatCatalog.teachersForRiwayah(riwayah.id)
            assertTrue("Missing teacher for ${riwayah.id}", teachers.any { it.riwayahId == riwayah.id })
        }

        // Ensure old broken server16.mp3quran.net/soufi URLs are removed
        assertFalse(
            QiraatCatalog.builtInMuallimTeachers.any {
                (it.surahServerUrl ?: "").contains("server16.mp3quran.net/soufi")
            }
        )

        val husary = QiraatCatalog.builtInMuallimTeachers.first { it.id == "husary_muallim" }
        assertTrue(husary.isAyahByAyah)
        assertEquals(
            "https://everyayah.com/data/Husary_Muallim_128kbps/001007.mp3",
            husary.buildAyahUrl(1, 7)
        )

        val warshAbdulBasit = QiraatCatalog.builtInMuallimTeachers.first { it.id == "warsh_abdulbasit" }
        assertEquals("warsh", warshAbdulBasit.riwayahId)
        assertEquals(
            "https://everyayah.com/data/warsh/warsh_Abdul_Basit_128kbps/002255.mp3",
            warshAbdulBasit.buildAyahUrl(2, 255)
        )

        // Verify custom URL mapping for Abu Al-Harith and partial surah guard for Hisham
        val abuHarith = QiraatCatalog.builtInMuallimTeachers.first { it.id == "abu_harith_radwan" }
        assertTrue(abuHarith.buildSurahUrl(1)?.startsWith("https://archive.org/download/zvzv250625vvvv/001") == true)

        val hisham = QiraatCatalog.builtInMuallimTeachers.first { it.id == "hisham_deeban" }
        assertTrue(hisham.supportsSurah(1))
        assertFalse(hisham.supportsSurah(36))
        assertNull(hisham.buildSurahUrl(36))
    }

    @Test
    fun `qiraat repository parses live mp3quran reciters json including combined moshafs`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QiraatRepository(context)
        assertEquals("alkarim_qiraat", repo.qiraatRootDir.name)

        val sampleMp3QuranJson = """
            {
              "reciters": [
                {
                  "id": 118,
                  "name": "محمود خليل الحصري",
                  "moshaf": [
                    {
                      "id": 1181,
                      "name": "رواية قالون عن نافع - المرتل",
                      "server": "https://cdn.mp3quran.net/audio/mahmoud-husary/r5/",
                      "surah_list": "1,2,18,114"
                    },
                    {
                      "id": 1182,
                      "name": "البزي وقنبل عن ابن كثير - مرتل",
                      "server": "https://cdn.mp3quran.net/audio/muhammad-abdullah/r1/",
                      "surah_list": "1,112,113,114"
                    }
                  ]
                },
                {
                  "id": 225,
                  "name": "عبد الرشيد صوفي",
                  "moshaf": [
                    {
                      "id": 2251,
                      "name": "رواية خلف العاشر",
                      "server": "https://cdn.mp3quran.net/audio/soufi/khalaf10/",
                      "surah_list": "1,36,67"
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val parsedTeachers = repo.parseMp3QuranRecitersJson(sampleMp3QuranJson)
        assertEquals(4, parsedTeachers.size)
        assertTrue(parsedTeachers.any { it.riwayahId == "qalun" && it.buildSurahUrl(18) == "https://cdn.mp3quran.net/audio/mahmoud-husary/r5/018.mp3" })
        assertTrue(parsedTeachers.any { it.riwayahId == "bazzi_ibn_kathir" })
        assertTrue(parsedTeachers.any { it.riwayahId == "qunbul_ibn_kathir" })
        assertTrue(parsedTeachers.any { it.riwayahId == "khalaf_ashir" })

        val sampleFawazJson = """
            {
              "chapter": [
                { "chapter": 1, "verse": 1, "text": "بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ" },
                { "chapter": 1, "verse": 2, "text": "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ" }
              ]
            }
        """.trimIndent()
        val ayahs = repo.parseFawazSurahJson(sampleFawazJson)
        assertEquals(2, ayahs.size)
        assertEquals(2, ayahs[1].numberInSurah)
    }

    @Test
    fun `preferences repository persists muallim qiraat repeat pause and speed settings`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        repo.clearAllPreferences()

        repo.updateQuranPrefs {
            it.copy(
                selectedRiwayahId = "warsh",
                selectedMuallimTeacherId = "warsh_abdulbasit",
                muallimAyahRepeats = 5,
                muallimPauseSeconds = 4,
                muallimSpeed = 0.75f
            )
        }

        val snap = repo.getSnapshot().quran
        assertEquals("warsh", snap.selectedRiwayahId)
        assertEquals("warsh_abdulbasit", snap.selectedMuallimTeacherId)
        assertEquals(5, snap.muallimAyahRepeats)
        assertEquals(4, snap.muallimPauseSeconds)
        assertEquals(0.75f, snap.muallimSpeed)
    }

    @Test
    fun `muallim player validates real mp3 vs html and manages alkarim_qiraat offline folder`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val player = QuranMuallimPlayer(context)
        player.clearAllOfflineQiraatFiles()

        val shubahTeacher = QiraatCatalog.builtInMuallimTeachers.first { it.id == "shubah_hudhaifi" }
        val surahFile = player.surahCacheFile(shubahTeacher.id, 1, shubahTeacher.riwayahId)
        assertTrue(surahFile.absolutePath.contains("alkarim_qiraat"))
        assertTrue(surahFile.absolutePath.contains("shubah"))

        // Reject HTML error payload even if large
        surahFile.writeBytes(("<!DOCTYPE html><html>" + "x".repeat(3000) + "</html>").toByteArray())
        assertFalse(QuranMuallimPlayer.isValidAudioFile(surahFile, minBytes = 2048L))
        assertFalse(player.isSurahCachedForTeacher(shubahTeacher, 1))

        // Accept valid ID3 MP3 payload and verify offline summary & delete
        val validMp3 = ByteArray(4096) { 0x11 }.apply {
            this[0] = 'I'.code.toByte()
            this[1] = 'D'.code.toByte()
            this[2] = '3'.code.toByte()
        }
        surahFile.writeBytes(validMp3)
        assertTrue(QuranMuallimPlayer.isValidAudioFile(surahFile, minBytes = 2048L))
        assertTrue(player.isSurahCachedForTeacher(shubahTeacher, 1))

        val summary = player.getFolderSummary()
        assertEquals("alkarim_qiraat", summary.folderDisplayName)
        assertEquals(1, summary.audioFilesCount)

        player.deleteTeacherOfflineSurah(shubahTeacher, 1)
        assertFalse(player.isSurahCachedForTeacher(shubahTeacher, 1))
        assertEquals(0, player.getFolderSummary().audioFilesCount)

        player.updateParameters(
            targetAyahRepeats = 7,
            studentPauseSeconds = 5,
            playbackSpeed = 0.75f,
            startAyah = 1,
            endAyah = 5
        )
        val state = player.state.value
        assertEquals(7, state.targetAyahRepeats)
        assertEquals(5, state.studentPauseSeconds)
        assertEquals(0.75f, state.playbackSpeed)
        assertEquals(5, state.endAyah)
        player.stopSession()
        assertFalse(player.state.value.isActive)
        assertNotNull(player.ayahCacheFile("husary_muallim", 1, 1, "hafs"))
        assertTrue(File(player.qiraatSystemFolder, "audio").exists())
    }

    @Test
    fun `weighted sync tracks audio progress accurately across ayahs`() {
        val sampleVerses = (1..25).map { idx ->
            SurahAyahText(
                numberInSurah = idx,
                textAr = "آية رقم $idx للقرآن الكريم برواية حفص",
                juz = 1,
                page = if (idx <= 12) 2 else 3
            )
        }

        val weights = QuranMuallimPlayer.buildAyahSyncWeights(25, sampleVerses)
        assertEquals(25, weights.size)
        assertEquals(1, QuranMuallimPlayer.estimateAyahAtProgress(0.01f, weights))
        assertTrue(QuranMuallimPlayer.estimateAyahAtProgress(0.55f, weights) in 12..16)
        assertEquals(25, QuranMuallimPlayer.estimateAyahAtProgress(0.99f, weights))
        assertTrue(QuranMuallimPlayer.startFractionForAyah(13, weights) > 0.4f)

        // Intra-ayah progress advances smoothly from 0f..1f within an ayah
        val (_, startWithin) = QuranMuallimPlayer.estimateAyahSyncProgress(0.005f, weights)
        val (_, endWithin) = QuranMuallimPlayer.estimateAyahSyncProgress(0.035f, weights)
        assertTrue(endWithin > startWithin)

        // Surahs 2..8 & 10..114 allow opening Basmala before Ayah 1
        val baqarahSample = QuranMuallimPlayer.buildAyahSyncWeights(25, sampleVerses, surahNumber = 2)
        assertTrue(baqarahSample.first() > weights.first())

        // Word-level synced highlighting preserves whole Arabic words and marks current spoken word
        val annotated = com.example.ui.components.buildSyncedAyahAnnotatedText(
            textAr = "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ",
            ayahNumber = 2,
            isCurrentAyah = true,
            isPlaying = true,
            isWaitingEcho = false,
            progressFraction = 0.55f,
            activeWordTextColor = androidx.compose.ui.graphics.Color.Green,
            activeWordBgColor = androidx.compose.ui.graphics.Color.Yellow,
            passedWordTextColor = androidx.compose.ui.graphics.Color.Black,
            passedWordBgColor = androidx.compose.ui.graphics.Color.LightGray,
            echoTextColor = androidx.compose.ui.graphics.Color.Blue
        )
        assertTrue(annotated.text.contains("الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ ﴿2﴾"))
        assertTrue(annotated.spanStyles.any { it.item.background == androidx.compose.ui.graphics.Color.Yellow })
        assertTrue(annotated.spanStyles.any { it.item.background == androidx.compose.ui.graphics.Color.LightGray })
    }

    @Test
    fun `muallim tab renders live active ayah banner, synced highlight badge, and tap-to-recite ayah cards`() {
        val fatiha = listOf(
            SurahAyahText(1, "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", juz = 1, page = 1),
            SurahAyahText(2, "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ", juz = 1, page = 1),
            SurahAyahText(3, "الرَّحْمَٰنِ الرَّحِيمِ", juz = 1, page = 1),
            SurahAyahText(4, "مَالِكِ يَوْمِ الدِّينِ", juz = 1, page = 1),
            SurahAyahText(5, "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ", juz = 1, page = 1),
            SurahAyahText(6, "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ", juz = 1, page = 1),
            SurahAyahText(7, "صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ", juz = 1, page = 1)
        )
        var startedAyah: Int? = null

        composeRule.setContent {
            MiqatTheme {
                QuranMuallimTab(
                    quranPrefs = QuranPrefs(selectedSurahNumber = 1, selectedRiwayahId = "qalun"),
                    dynamicTeachers = emptyList(),
                    isLoadingCatalog = false,
                    surahAyahs = fatiha,
                    isLoadingAyahs = false,
                    muallimState = MuallimPlaybackState(
                        isActive = true,
                        isPlaying = true,
                        isPreparing = false,
                        isAyahByAyahMode = false,
                        surahNumber = 1,
                        surahNameAr = "الفاتحة",
                        currentAyah = 3,
                        startAyah = 1,
                        endAyah = 7,
                        ayahProgressFraction = 0.6f
                    ),
                    offlineDownloadState = MuallimOfflineDownloadState(),
                    onLoadQiraatCatalog = {},
                    onLoadSurahAyahs = { _, _ -> },
                    onSelectRiwayah = {},
                    onSelectTeacher = {},
                    onSelectSurah = {},
                    onStartSession = { _, _, _, _, initialAyah -> startedAyah = initialAyah },
                    onTogglePauseResume = {},
                    onStopSession = {},
                    onStepNextAyah = {},
                    onStepPrevAyah = {},
                    onUpdateControls = { _, _, _, _, _, _ -> },
                    onDownloadOffline = { _, _ -> },
                    onCancelOfflineDownload = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quran_muallim_list").performScrollToNode(hasTestTag("muallim_live_status_banner"))
        composeRule.onNodeWithTag("muallim_live_status_banner").assertIsDisplayed()
        composeRule.onNodeWithText("تلاوة الآية 3", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("quran_muallim_list").performScrollToNode(hasTestTag("muallim_ayah_card_3"))
        composeRule.onNodeWithTag("muallim_ayah_card_3").assertIsDisplayed()
        composeRule.onNodeWithTag("muallim_active_ayah_badge", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("muallim_active_ayah_progress", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("quran_muallim_list").performScrollToNode(hasTestTag("muallim_ayah_card_7"))
        composeRule.onNodeWithTag("muallim_sticky_sync_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("quran_muallim_list").performScrollToNode(hasTestTag("muallim_ayah_card_4"))
        composeRule.onNodeWithTag("muallim_ayah_card_4").assertIsDisplayed().performClick()

        assertEquals(4, startedAyah)
    }
}
