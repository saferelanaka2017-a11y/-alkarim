package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DownloadedSurahEntity
import com.example.data.local.MiqatDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.model.QuranCatalog
import com.example.data.remote.QuranMushafRepository
import com.example.service.AlarmVolumeController
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuranAndAlarmFeatureTest {

    @Test
    fun `quran catalog has 114 surahs ordered across 604 pages and 10 new reciters`() {
        assertEquals(114, QuranCatalog.surahs.size)
        QuranCatalog.surahs.forEachIndexed { index, surah ->
            assertEquals(index + 1, surah.number)
            assertTrue(surah.startPage in 1..QuranCatalog.TOTAL_MUSHAF_PAGES)
            assertTrue(surah.juzNumber in 1..30)
            assertTrue(surah.versesCount > 0)
        }

        assertEquals("الفاتحة", QuranCatalog.findSurahForPage(1).nameAr)
        assertEquals("البقرة", QuranCatalog.findSurahForPage(2).nameAr)
        assertEquals("الكهف", QuranCatalog.findSurahForPage(293).nameAr)
        assertEquals("الناس", QuranCatalog.findSurahForPage(604).nameAr)

        assertEquals(1, QuranCatalog.findJuzForPage(1))
        assertEquals(15, QuranCatalog.findJuzForPage(282))
        assertEquals(30, QuranCatalog.findJuzForPage(604))

        assertTrue(QuranCatalog.newReciters.size >= 10)
        val firstNew = QuranCatalog.newReciters.first()
        assertEquals("${firstNew.baseAudioUrl}/018.mp3", firstNew.buildSurahUrl(18))
    }

    @Test
    fun `preferences repository persists alarm volume boost and quran reader settings`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        repo.clearAllPreferences()

        repo.updateAlarmVolumeSettings {
            it.copy(boostEnabled = true, volumePercent = 100, loudnessGainMb = 1400)
        }
        repo.updateQuranPrefs {
            it.copy(
                lastMushafPage = 293,
                nightMode = true,
                selectedReciterId = "islam_sobhi",
                selectedSurahNumber = 18,
                bookmarkedPages = setOf(1, 293, 604)
            )
        }

        val snap = repo.getSnapshot()
        assertTrue(snap.alarmVolume.boostEnabled)
        assertEquals(100, snap.alarmVolume.volumePercent)
        assertEquals(1400, snap.alarmVolume.loudnessGainMb)

        assertEquals(293, snap.quran.lastMushafPage)
        assertTrue(snap.quran.nightMode)
        assertEquals("islam_sobhi", snap.quran.selectedReciterId)
        assertEquals(18, snap.quran.selectedSurahNumber)
        assertEquals(setOf(1, 293, 604), snap.quran.bookmarkedPages)
    }

    @Test
    fun `quran download dao inserts queries and deletes offline reciter surahs`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MiqatDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.quranDownloadDao()
            val entry = DownloadedSurahEntity(
                reciterId = "raad_alkurdi",
                surahNumber = 18,
                localFilePath = "/tmp/018.mp3",
                fileSizeBytes = 123456L
            )
            dao.upsert(entry)

            val all = dao.observeAll().first()
            assertEquals(1, all.size)
            assertEquals(entry.localFilePath, dao.getOne("raad_alkurdi", 18)?.localFilePath)

            dao.deleteOne("raad_alkurdi", 18)
            assertNull(dao.getOne("raad_alkurdi", 18))
            assertTrue(dao.observeAll().first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun `mushaf repository detects cached png files and simple quran asset provides verses offline`() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranMushafRepository(context)
        val file = repo.cachedPageFile(1)
        file.parentFile?.mkdirs()
        file.writeBytes(ByteArray(2048) { 1 })
        assertTrue(repo.isPageCached(1))
        file.delete()
        assertFalse(repo.isPageCached(1))

        val verses = com.example.data.remote.SimpleQuranAssetProvider(context).getVersesForSurah(1)
        assertEquals(7, verses.size)
        assertEquals(1, verses[0].numberInSurah)
    }

    @Test
    fun `alarm volume controller handles alarm stream safely and rejects zero session loudness`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val initialPercent = AlarmVolumeController.readAlarmStreamPercent(context)
        assertTrue(initialPercent in 0..100)
        assertTrue(AlarmVolumeController.applyAlarmStreamVolume(context, 100))
        assertEquals(100, AlarmVolumeController.liveAlarmVolumePercent.value)
        assertTrue(AlarmVolumeController.applyAlarmStreamVolume(context, 50))
        val raised = AlarmVolumeController.adjustAlarmStreamStep(context, raise = true)
        assertTrue(raised in 0..100)
        val lowered = AlarmVolumeController.adjustAlarmStreamStep(context, raise = false)
        assertTrue(lowered in 0..100)
        assertNull(AlarmVolumeController.attachAlarmLoudnessEnhancer(0, 900))
    }

    @Test
    fun `unified alarm volume routes audio attributes, dhikr channels, and MainActivity volume keys through STREAM_ALARM`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val attrs = AlarmVolumeController.alarmAudioAttributes(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
        assertEquals(android.media.AudioAttributes.USAGE_ALARM, attrs.usage)

        com.example.alarm.NotificationChannels.createAll(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val salawatChannel = nm.getNotificationChannel(com.example.alarm.NotificationChannels.DHIKR_SALAWAT_CHANNEL_ID)
        assertEquals(android.media.AudioAttributes.USAGE_ALARM, salawatChannel?.audioAttributes?.usage)
        val chimeChannel = nm.getNotificationChannel(com.example.alarm.NotificationChannels.DHIKR_CHIME_CHANNEL_ID)
        assertEquals(android.media.AudioAttributes.USAGE_ALARM, chimeChannel?.audioAttributes?.usage)

        val controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).create().resume()
        val activity = controller.get()
        assertEquals(android.media.AudioManager.STREAM_ALARM, activity.volumeControlStream)
        val downKey = android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_VOLUME_DOWN)
        assertTrue(activity.dispatchKeyEvent(downKey))
        val upKey = android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_VOLUME_UP)
        assertTrue(activity.dispatchKeyEvent(upKey))
        controller.pause().stop().destroy()
    }

    @Test
    fun `expanded reciters catalog and mp3quran directory parser cover all reciters and partial moshafs`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(QuranCatalog.reciters.size >= 40)
        assertTrue(QuranCatalog.reciters.any { it.id == "husary_murattal" })
        assertTrue(QuranCatalog.reciters.any { it.id == "minshawi_murattal" })
        assertTrue(QuranCatalog.reciters.any { it.id == "abdulbasit_mujawwad" })
        assertTrue(QuranCatalog.reciters.any { it.id == "saud_alshuraim" })
        assertTrue(QuranCatalog.reciters.any { it.id == "ali_alhudhaify" })

        val sampleJson = """
            {
              "reciters": [
                {
                  "id": 99,
                  "name": "قارئ تجريبي",
                  "moshaf": [
                    {
                      "id": 1001,
                      "name": "حفص عن عاصم - مرتل",
                      "server": "http://server11.mp3quran.net/test_qari/",
                      "surah_list": "1,78,79,112,113,114"
                    }
                  ]
                },
                {
                  "id": 100,
                  "name": "الشيخ رعد محمد الكردي",
                  "moshaf": [
                    {
                      "id": 1002,
                      "name": "المصحف المرتل",
                      "server": "https://server6.mp3quran.net/kurdi/",
                      "surah_list": "1,2"
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val repo = com.example.data.remote.QiraatRepository(context)
        val parsed = repo.parseAllRecitersForDirectory(sampleJson)
        assertEquals(2, parsed.size)
        val liveQari = parsed.first()
        assertTrue(liveQari.baseAudioUrl.startsWith("https://"))
        assertFalse(liveQari.supportsSurah(2))
        assertTrue(liveQari.supportsSurah(78))

        val merged = QuranCatalog.mergeWithLiveDirectory(parsed)
        assertTrue(merged.any { it.id == liveQari.id })
        // Deduplicates existing curated server URL (raad_alkurdi) without adding duplicate card
        assertEquals(1, merged.count { it.baseAudioUrl.trimEnd('/') == "https://server6.mp3quran.net/kurdi" })
    }

    @Test
    fun `arabic normalized search finds verses by text without diacritics and by surah_ayah reference`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val provider = com.example.data.remote.SimpleQuranAssetProvider(context)

        val kursiHits = provider.searchVerses("الله لا اله الا هو الحي القيوم")
        assertTrue(kursiHits.any { it.surahNumber == 2 && it.ayahNumber == 255 })

        val ikhlasHits = provider.searchVerses("قل هو الله احد")
        assertTrue(ikhlasHits.any { it.surahNumber == 112 && it.ayahNumber == 1 })

        val refHits = provider.searchVerses("2:255")
        assertEquals(1, refHits.size)
        assertEquals(2, refHits.first().surahNumber)
        assertEquals(255, refHits.first().ayahNumber)
    }
}
