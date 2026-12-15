package com.example

import android.content.Context
import android.speech.tts.Voice
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AdhkarRepository
import com.example.data.local.DailyTasbihLogEntity
import com.example.data.local.DhikrCategory
import com.example.data.local.DhikrEntity
import com.example.data.local.DhikrTimerSettings
import com.example.data.local.MiqatDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.local.TasbihStatsEntity
import com.example.service.AlafasyAudioDownloadState
import com.example.service.ArabicTtsVoiceSelector
import com.example.service.DhikrVoiceProfile
import com.example.service.DhikrVoiceState
import com.example.ui.screens.AdhkarScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class TasbihSmartAutoAdvanceTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var database: MiqatDatabase
    private lateinit var repository: AdhkarRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, MiqatDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AdhkarRepository(
            database.dhikrDao(),
            database.tasbihDao(),
            database.dailyTasbihDao()
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `completing targetCount auto-advances to next dhikr and resets session count while preserving daily total`() = runBlocking {
        val today = "2026-11-30"
        repository.upsertTasbih(
            TasbihStatsEntity(
                activePhrase = AdhkarRepository.DEFAULT_TASBIH_PHRASES[0],
                currentCount = 0,
                targetCount = 3,
                totalLifetimeCount = 0L
            )
        )

        // Tap 1 and Tap 2 stay on phrase[0]
        val (after1, _) = repository.recordTasbihTap(today, autoAdvance = true)
        assertEquals(1, after1.currentCount)
        assertEquals(AdhkarRepository.DEFAULT_TASBIH_PHRASES[0], after1.activePhrase)

        val (after2, _) = repository.recordTasbihTap(today, autoAdvance = true)
        assertEquals(2, after2.currentCount)
        assertEquals(AdhkarRepository.DEFAULT_TASBIH_PHRASES[0], after2.activePhrase)

        // Tap 3 completes target (3/3) -> resets session to 0 & auto-advances to phrase[1] ("سبحان الله")
        val (after3, dailyAfter3) = repository.recordTasbihTap(today, autoAdvance = true)
        assertEquals(0, after3.currentCount)
        assertEquals(AdhkarRepository.DEFAULT_TASBIH_PHRASES[1], after3.activePhrase)
        assertEquals(3L, after3.totalLifetimeCount)
        assertEquals(3, dailyAfter3?.totalCount)

        // Complete 3 more taps on "سبحان الله" -> advances to phrase[2] ("الحمد لله")
        repeat(3) { repository.recordTasbihTap(today, autoAdvance = true) }
        val after6 = repository.tasbihStats.first()
        assertEquals(0, after6.currentCount)
        assertEquals(AdhkarRepository.DEFAULT_TASBIH_PHRASES[2], after6.activePhrase)
        assertEquals(6L, after6.totalLifetimeCount)
        assertEquals(6, repository.observeDailyTasbih(today).first().totalCount)
    }

    @Test
    fun `disabling autoAdvance keeps same dhikr phrase and wraps after target`() = runBlocking {
        val today = "2026-11-30"
        repository.upsertTasbih(
            TasbihStatsEntity(
                activePhrase = "سبحان الله",
                currentCount = 2,
                targetCount = 3,
                totalLifetimeCount = 10L
            )
        )

        val (atTarget, _) = repository.recordTasbihTap(today, autoAdvance = false)
        assertEquals(3, atTarget.currentCount)
        assertEquals("سبحان الله", atTarget.activePhrase)

        val (afterWrap, _) = repository.recordTasbihTap(today, autoAdvance = false)
        assertEquals(1, afterWrap.currentCount)
        assertEquals("سبحان الله", afterWrap.activePhrase)
        assertEquals(12L, afterWrap.totalLifetimeCount)
    }

    @Test
    fun `tasbihAutoAdvance preference defaults true and persists toggle updates`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = PreferencesRepository(context)
        assertTrue(prefsRepo.getSnapshot().tasbihAutoAdvanceEnabled)
        prefsRepo.updateTasbihAutoAdvance(false)
        assertFalse(prefsRepo.getSnapshot().tasbihAutoAdvanceEnabled)
        prefsRepo.updateTasbihAutoAdvance(true)
        assertTrue(prefsRepo.getSnapshot().tasbihAutoAdvanceEnabled)
    }

    @Test
    fun `alafasy voice profile selects Gulf or Arabic male voice over non-Gulf fallback`() {
        val egVoice = Voice("ar-eg-x-gac-local", Locale("ar", "EG"), Voice.QUALITY_HIGH, Voice.LATENCY_NORMAL, false, emptySet())
        val saVoice = Voice("ar-sa-x-ard-local", Locale("ar", "SA"), Voice.QUALITY_HIGH, Voice.LATENCY_NORMAL, false, emptySet())
        val kwVoice = Voice("ar-kw-x-ard-local", Locale("ar", "KW"), Voice.QUALITY_HIGH, Voice.LATENCY_NORMAL, false, emptySet())

        val selected = ArabicTtsVoiceSelector.selectBestVoice(
            listOf(egVoice, saVoice, kwVoice),
            DhikrVoiceProfile.ALAFASY
        )
        assertNotNull(selected)
        assertEquals(kwVoice.name, selected?.name)
    }

    @Test
    fun `tasbih modern UI renders carousel, auto-advance toggle, alafasy mic button, and triggers callbacks`() {
        var spokenPhrase: String? = null
        var spokenTag: String? = null
        var tapped = false
        var autoAdvanceState by mutableStateOf(true)
        var currentStats by mutableStateOf(
            TasbihStatsEntity(
                activePhrase = "سبحان الله",
                currentCount = 5,
                targetCount = 33,
                totalLifetimeCount = 120L
            )
        )

        composeRule.setContent {
            AdhkarScreen(
                selectedCategory = null,
                adhkarList = emptyList(),
                categoryCounts = emptyMap(),
                dhikrSearchQuery = "",
                tasbihStats = currentStats,
                tasbihHapticEnabled = true,
                dhikrTimerSettings = DhikrTimerSettings(),
                dhikrTimerRemainingMillis = 0L,
                dhikrVoiceState = DhikrVoiceState(),
                onSelectCategory = {},
                onSearchQueryChange = {},
                onAddCustomDhikr = { _, _, _, _ -> },
                onDeleteCustomDhikr = {},
                onIncrementDhikr = {},
                onResetCategory = {},
                onIncrementTasbih = { tapped = true },
                onResetTasbih = {},
                onUpdateTasbihPhrase = { currentStats = currentStats.copy(activePhrase = it) },
                onUpdateTasbihTarget = {},
                onToggleTasbihHaptic = {},
                onTogglePeriodicDhikrTimer = {},
                onUpdateDhikrTimerPhrase = {},
                onUpdateDhikrTimerInterval = {},
                onToggleDhikrTimerSound = {},
                onToggleDhikrTimerVoice = {},
                onUpdateDhikrVoiceProfile = {},
                onImportCustomDhikrVoice = {},
                onClearCustomDhikrVoice = {},
                onToggleSpeakDhikr = { _, _, _ -> },
                onToggleDhikrTimerQuietNight = {},
                onUpdateMorningAdhkarReminder = { _, _, _ -> },
                onUpdateEveningAdhkarReminder = { _, _, _ -> },
                onTestDhikrNotification = {},
                requestedSubTab = 1,
                dailyTasbihToday = DailyTasbihLogEntity(dateKey = "2026-11-30", totalCount = 38),
                tasbihAutoAdvanceEnabled = autoAdvanceState,
                onToggleTasbihAutoAdvance = { autoAdvanceState = it },
                onSpeakDhikrAlafasy = { phrase, tag ->
                    spokenPhrase = phrase
                    spokenTag = tag
                }
            )
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tasbih_phrase_carousel").assertIsDisplayed()
        composeRule.onNodeWithTag("tasbih_active_phrase").assertTextContains("سبحان الله", substring = true)
        composeRule.onNodeWithTag("tasbih_auto_advance_toggle").assertIsDisplayed()
        composeRule.onNodeWithTag("tasbih_speak_btn")
            .assertIsDisplayed()
            .assertTextContains("مشاري راشد", substring = true)
        composeRule.onNodeWithTag("tasbih_mic_voice_label", useUnmergedTree = true)
            .assertTextContains("مشاري راشد", substring = true)

        // Tap Alafasy Microphone pill -> invokes onSpeakDhikrAlafasy
        composeRule.onNodeWithTag("tasbih_speak_btn").performClick()
        assertEquals("سبحان الله", spokenPhrase)
        assertEquals("tasbih", spokenTag)

        // Toggle auto-advance off
        composeRule.onNodeWithTag("tasbih_auto_advance_toggle").performClick()
        composeRule.waitForIdle()
        assertFalse(autoAdvanceState)

        // Tap dial button
        composeRule.onNodeWithTag("tasbih_tap_button").performScrollTo().performClick()
        assertTrue(tapped)
    }

    @Test
    fun `adhkar list maximizes reading space, downloads alafasy pack, and auto-advances on count completion`() {
        var downloadTriggered = false
        var spokenPhrase: String? = null
        var adhkarItems by mutableStateOf(
            listOf(
                DhikrEntity(id = 101, categoryId = DhikrCategory.MORNING.id, arabicText = "أصبحنا وأصبح الملك لله", virtueOrSource = "مسلم", targetCount = 1, currentCount = 0),
                DhikrEntity(id = 102, categoryId = DhikrCategory.MORNING.id, arabicText = "سبحان الله وبحمده", virtueOrSource = "مسلم", targetCount = 3, currentCount = 0),
                DhikrEntity(id = 103, categoryId = DhikrCategory.MORNING.id, arabicText = "حسبي الله لا إله إلا هو", virtueOrSource = "أبو داود", targetCount = 7, currentCount = 0)
            )
        )

        composeRule.setContent {
            AdhkarScreen(
                selectedCategory = DhikrCategory.MORNING,
                adhkarList = adhkarItems,
                categoryCounts = mapOf(DhikrCategory.MORNING.id to 3),
                dhikrSearchQuery = "",
                tasbihStats = TasbihStatsEntity(),
                tasbihHapticEnabled = true,
                dhikrTimerSettings = DhikrTimerSettings(),
                dhikrTimerRemainingMillis = 0L,
                dhikrVoiceState = DhikrVoiceState(),
                onSelectCategory = {},
                onSearchQueryChange = {},
                onAddCustomDhikr = { _, _, _, _ -> },
                onDeleteCustomDhikr = {},
                onIncrementDhikr = { target ->
                    adhkarItems = adhkarItems.map {
                        if (it.id == target.id && it.currentCount < it.targetCount) {
                            it.copy(currentCount = it.currentCount + 1)
                        } else {
                            it
                        }
                    }
                },
                onResetCategory = {},
                onIncrementTasbih = {},
                onResetTasbih = {},
                onUpdateTasbihPhrase = {},
                onUpdateTasbihTarget = {},
                onToggleTasbihHaptic = {},
                onTogglePeriodicDhikrTimer = {},
                onUpdateDhikrTimerPhrase = {},
                onUpdateDhikrTimerInterval = {},
                onToggleDhikrTimerSound = {},
                onToggleDhikrTimerVoice = {},
                onUpdateDhikrVoiceProfile = {},
                onImportCustomDhikrVoice = {},
                onClearCustomDhikrVoice = {},
                onToggleSpeakDhikr = { _, _, _ -> },
                onToggleDhikrTimerQuietNight = {},
                onUpdateMorningAdhkarReminder = { _, _, _ -> },
                onUpdateEveningAdhkarReminder = { _, _, _ -> },
                onTestDhikrNotification = {},
                requestedSubTab = 0,
                onSpeakDhikrAlafasy = { phrase, _ -> spokenPhrase = phrase },
                alafasyDownloadState = AlafasyAudioDownloadState(cachedTracksCount = 0),
                onDownloadAlafasyPack = { downloadTriggered = true }
            )
        }

        composeRule.waitForIdle()
        // Search box starts collapsed so Adhkar list occupies maximum vertical space
        assertTrue(composeRule.onAllNodesWithTag("adhkar_search_input").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("adhkar_search_toggle_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("adhkar_search_input").assertIsDisplayed()

        // Download Alafasy button works
        composeRule.onNodeWithTag("adhkar_download_alafasy_btn").performClick()
        assertTrue(downloadTriggered)

        // Mic button on Dhikr 101 speaks in Mishary Rashid Alafasy voice
        composeRule.onNodeWithTag("dhikr_speak_101").performClick()
        assertEquals("أصبحنا وأصبح الملك لله", spokenPhrase)

        // Tapping count button on Dhikr 101 (target=1) completes it cleanly
        composeRule.onNodeWithTag("dhikr_count_btn_101").performClick()
        composeRule.waitForIdle()
        assertEquals(1, adhkarItems.first { it.id == 101 }.currentCount)

        // Switch to Card-by-Card Pager mode and verify pager auto-advances from 102 -> 103 on completion
        composeRule.onNodeWithTag("adhkar_mode_pager").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("adhkar_pager_view").assertIsDisplayed()
        // Complete item 101 was already done, pager opens at page 0 (101); click next to 102 and complete all 3 taps -> auto-advances to 103
        composeRule.onNodeWithTag("next_dhikr_btn").performClick()
        composeRule.waitForIdle()
        repeat(3) {
            composeRule.onNodeWithTag("pager_dhikr_count_btn_102").performClick()
            composeRule.waitForIdle()
        }
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithTag("pager_dhikr_card_103").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("pager_dhikr_card_103").assertIsDisplayed()
    }
}
