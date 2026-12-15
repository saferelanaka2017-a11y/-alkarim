package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.data.model.MuezzinCatalog
import com.example.ui.components.AdhanOverlayContent
import com.example.ui.theme.MiqatTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class AdhanVoiceSyncUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `adhan text appears only while muezzin voice is audible and updates with playback position`() {
        var isPlaying by mutableStateOf(false)
        var positionMs by mutableLongStateOf(500L)
        var volumePercent by mutableIntStateOf(80)

        composeRule.setContent {
            MiqatTheme {
                AdhanOverlayContent(
                    prayerName = "الظهر",
                    muezzinName = "الأذان الافتراضي (إسلام صبحي)",
                    isFajr = false,
                    onCloseAdhan = {},
                    isAudioPlaying = isPlaying,
                    audioPositionMs = positionMs,
                    audioDurationMs = 173_053L,
                    muezzinId = MuezzinCatalog.DEFAULT_ADHAN_ID,
                    alarmVolumePercent = volumePercent
                )
            }
        }

        // Mosque background is always shown, text stays hidden while audio is not playing
        composeRule.onNodeWithTag("adhan_mosque_image").assertIsDisplayed()
        composeRule.onNodeWithTag("adhan_current_phrase_card").assertDoesNotExist()

        // Intro silence (500ms) while playing -> text still stays hidden until voice starts
        isPlaying = true
        positionMs = 500L
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("adhan_current_phrase_card").assertDoesNotExist()

        // Voice begins Takbir at 5,000ms -> text appears synced with voice
        positionMs = 5_000L
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("adhan_current_phrase_card").assertIsDisplayed()
        composeRule.onNodeWithText("اللَّهُ أَكْبَرُ ، اللَّهُ أَكْبَرُ").assertIsDisplayed()

        // Playback advances to Hayya 'ala al-Salah at 100,000ms -> text advances automatically
        positionMs = 100_000L
        composeRule.waitForIdle()
        composeRule.onNodeWithText("حَيَّ عَلَى الصَّلَاةِ").assertIsDisplayed()

        // Volume muted to 0% -> text hides since no audible voice plays
        volumePercent = 0
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("adhan_current_phrase_card").assertDoesNotExist()
    }
}
