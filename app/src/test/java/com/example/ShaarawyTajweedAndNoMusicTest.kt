package com.example

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.alarm.NotificationChannels
import com.example.data.local.PostAdhanDuaPreset
import com.example.data.local.PreferencesRepository
import com.example.data.local.QuranPrefs
import com.example.data.model.MuezzinCatalog
import com.example.data.model.SurahAyahText
import com.example.data.remote.MushafOfflineDownloadState
import com.example.data.remote.MushafOfflineSummary
import com.example.data.remote.MushafPageLoadResult
import com.example.service.BatchRecitersDownloadState
import com.example.service.DhikrVoiceProfile
import com.example.service.DhikrVoiceService
import com.example.service.MuallimOfflineDownloadState
import com.example.service.MuallimPlaybackState
import com.example.service.PostAdhanDuaHelper
import com.example.service.QuranPlaybackState
import com.example.ui.components.MushafOfflineSheet
import com.example.ui.components.QuranMuallimTab
import com.example.ui.screens.QuranScreen
import com.example.ui.theme.MiqatTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h892dp-xxhdpi")
class ShaarawyTajweedAndNoMusicTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var context: Context
    private lateinit var repo: PreferencesRepository

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        (context.applicationContext as? MiqatApplication)?.startupJob?.join()
        repo = PreferencesRepository(context)
        repo.clearAllPreferences()
    }

    @Test
    fun `notification channels contain zero alarm ringtones or musical chimes`() {
        NotificationChannels.createAll(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val adhanChannel = nm.getNotificationChannel(NotificationChannels.ADHAN_ALERTS_CHANNEL_ID)
        assertNotNull(adhanChannel)
        assertNull("Adhan alert channel must not use default device alarm music", adhanChannel!!.sound)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, adhanChannel.importance)
        assertTrue(adhanChannel.canBypassDnd())

        val dhikrReminderChannel = nm.getNotificationChannel(NotificationChannels.DHIKR_REMINDERS_CHANNEL_ID)
        val dhikrChimeChannel = nm.getNotificationChannel(NotificationChannels.DHIKR_CHIME_CHANNEL_ID)
        val dhikrSalawatChannel = nm.getNotificationChannel(NotificationChannels.DHIKR_SALAWAT_CHANNEL_ID)

        listOf(dhikrReminderChannel, dhikrChimeChannel, dhikrSalawatChannel).forEach { channel ->
            assertNotNull(channel)
            assertTrue(
                "Expected spoken salawat resource on ${channel!!.id}, got ${channel.sound}",
                channel.sound.toString().contains(R.raw.salawat_default_voice.toString())
            )
            assertFalse(
                "Musical chime wav must never be attached to ${channel.id}",
                channel.sound.toString().contains(R.raw.dhikr_chime_gentle.toString())
            )
            assertEquals(AudioAttributes.USAGE_ALARM, channel.audioAttributes?.usage)
            assertEquals(AudioAttributes.CONTENT_TYPE_SPEECH, channel.audioAttributes?.contentType)
        }

        val gentleTakbir = MuezzinCatalog.findById("builtin_hijaz_chime")
        val quickHayya = MuezzinCatalog.findById("builtin_takbir_chime")
        assertTrue(gentleTakbir.styleAr.contains("بدون موسيقى"))
        assertTrue(quickHayya.styleAr.contains("بدون موسيقى"))
    }

    @Test
    fun `shaarawy post adhan dua preset persists and launches voice service with dua phrase and cached mp3`() {
        runBlocking {
            repo.updatePostAdhanDuaSettings {
                it.copy(enabled = true, preset = PostAdhanDuaPreset.SHAARAWY)
            }
            val stored = repo.getSnapshot().postAdhanDua
            assertTrue(stored.enabled)
            assertEquals(PostAdhanDuaPreset.SHAARAWY, stored.preset)

            // Simulate cached Shaarawy MP3 file in app storage
            val shaarawyFile = PostAdhanDuaHelper.cachedShaarawyAudioFile(context)
            shaarawyFile.writeBytes(ByteArray(2048) { 0x11 })
            assertTrue(PostAdhanDuaHelper.hasCachedShaarawyAudio(context))
            assertEquals(
                shaarawyFile.absolutePath,
                PostAdhanDuaHelper.effectiveAudioPath(context, stored)
            )

            val shadowApp = Shadows.shadowOf(context.applicationContext as android.app.Application)
            shadowApp.clearStartedServices()

            val triggered = PostAdhanDuaHelper.triggerPostAdhanDua(
                context = context,
                preset = PostAdhanDuaPreset.SHAARAWY
            )
            assertTrue(triggered)

            val started = shadowApp.nextStartedService
            assertNotNull(started)
            assertEquals(DhikrVoiceService::class.java.name, started.component?.className)
            assertEquals(
                PostAdhanDuaHelper.SHAARAWY_ADHAN_DUA_SPEECH_PHRASE,
                started.getStringExtra(DhikrVoiceService.EXTRA_VOICE_PHRASE)
            )
            assertEquals(
                DhikrVoiceProfile.DEEP_KHASHIE.id,
                started.getStringExtra(DhikrVoiceService.EXTRA_VOICE_PROFILE)
            )
            assertEquals(
                shaarawyFile.absolutePath,
                started.getStringExtra(DhikrVoiceService.EXTRA_CUSTOM_VOICE_PATH)
            )
            shaarawyFile.delete()
        }
    }

    @Test
    fun `quran screen omits attached mushaf and tajweed pdf modes even on offline placeholder`() {
        composeRule.setContent {
            MiqatTheme {
                QuranScreen(
                    quranPrefs = QuranPrefs(nightMode = true, lastMushafPage = 1),
                    mushafPagesCache = mapOf(
                        1 to MushafPageLoadResult.OfflinePlaceholder(1, "تأكد من الاتصال بالإنترنت")
                    ),
                    loadingMushafPages = emptySet(),
                    isCachingSurahPages = false,
                    downloadedSurahs = emptyMap(),
                    playbackState = QuranPlaybackState(),
                    downloadProgress = emptyMap(),
                    downloadErrors = emptyMap(),
                    batchDownloadState = BatchRecitersDownloadState(),
                    requestedSubTab = 0,
                    onSubTabHandled = {},
                    onBack = {},
                    onLoadMushafPage = { _, _ -> },
                    onPageChanged = {},
                    onToggleNightMode = {},
                    onToggleBookmarkPage = {},
                    onCacheSurahPages = {},
                    onSelectSurahForAudio = {},
                    onTogglePlaySurah = { _, _ -> },
                    onStopPlayback = {},
                    onDownloadSurah = { _, _ -> },
                    onDownloadAllNewReciters = {},
                    onCancelBatchDownload = {},
                    onDeleteDownloadedSurah = { _, _ -> }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mushaf_offline_placeholder_1").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_attached_mode_btn").assertDoesNotExist()
        composeRule.onNodeWithTag("mushaf_tajweed_pdf_mode_btn").assertDoesNotExist()
        composeRule.onNodeWithTag("mushaf_tajweed_guide_btn").assertDoesNotExist()
        composeRule.onNodeWithText("فتح مصحف التجويد الملوّن (PDF) بدون نت").assertDoesNotExist()
    }

    @Test
    fun `muallim tab does not display tajweed pdf mushaf card`() {
        composeRule.setContent {
            MiqatTheme {
                QuranMuallimTab(
                    quranPrefs = QuranPrefs(selectedSurahNumber = 1),
                    dynamicTeachers = emptyList(),
                    isLoadingCatalog = false,
                    surahAyahs = listOf(SurahAyahText(1, "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", 1)),
                    isLoadingAyahs = false,
                    muallimState = MuallimPlaybackState(),
                    offlineDownloadState = MuallimOfflineDownloadState(),
                    onLoadQiraatCatalog = {},
                    onLoadSurahAyahs = { _, _ -> },
                    onSelectRiwayah = {},
                    onSelectTeacher = {},
                    onSelectSurah = {},
                    onStartSession = { _, _, _, _, _ -> },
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
        composeRule.onNodeWithTag("muallim_qiraat_card").assertIsDisplayed()
        composeRule.onNodeWithTag("muallim_studio_card").assertIsDisplayed()
        composeRule.onNodeWithTag("muallim_tajweed_pdf_card").assertDoesNotExist()
        composeRule.onNodeWithTag("muallim_tajweed_pdf_page").assertDoesNotExist()
        composeRule.onNodeWithTag("muallim_tajweed_fullscreen_btn").assertDoesNotExist()
        composeRule.onNodeWithTag("muallim_tajweed_guide_btn").assertDoesNotExist()
    }

    @Test
    fun `offline sheet omits attached quran and tajweed pdf badges`() {
        composeRule.setContent {
            MiqatTheme {
                MushafOfflineSheet(
                    currentPage = 1,
                    summary = MushafOfflineSummary(cachedImagePages = 10, storageBytes = 1024L * 1024L),
                    downloadState = MushafOfflineDownloadState(),
                    onStartDownload = {},
                    onCancelDownload = {},
                    onClearCache = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mushaf_offline_images_count").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_offline_storage_size").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_attached_quran_bundled_badge").assertDoesNotExist()
        composeRule.onNodeWithTag("mushaf_tajweed_pdf_bundled_badge").assertDoesNotExist()
    }
}
