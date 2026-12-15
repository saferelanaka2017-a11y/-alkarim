package com.example

import android.graphics.Bitmap
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.local.QuranPrefs
import com.example.data.remote.MushafPageLoadResult
import com.example.service.BatchRecitersDownloadState
import com.example.service.QuranPlaybackState
import com.example.ui.screens.QuranScreen
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class MushafBlackReaderUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `illustrated black mushaf renders page image, zooms page, and toggles true fullscreen overlay`() {
        var fullscreenCallbackValue by mutableStateOf(false)
        val dummyBitmap = Bitmap.createBitmap(240, 360, Bitmap.Config.RGB_565)

        composeRule.setContent {
            QuranScreen(
                quranPrefs = QuranPrefs(nightMode = true),
                mushafPagesCache = mapOf(
                    1 to MushafPageLoadResult.ImageReady(1, dummyBitmap, File("/tmp/page_001.png"))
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
                onDeleteDownloadedSurah = { _, _ -> },
                onMushafFullscreenChanged = { fullscreenCallbackValue = it }
            )
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mushaf_illustrated_page_1").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_toolbar").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_bottom_nav_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_zoom_label").assertTextContains("١٠٠٪", substring = true)
        composeRule.onNodeWithTag("mushaf_attached_mode_btn").assertDoesNotExist()
        composeRule.onNodeWithTag("mushaf_tajweed_pdf_mode_btn").assertDoesNotExist()
        composeRule.onNodeWithTag("mushaf_tajweed_guide_btn").assertDoesNotExist()

        // Zoom in illustrated page with +
        composeRule.onNodeWithTag("mushaf_zoom_plus").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mushaf_zoom_label").assertTextContains("١٢٥٪", substring = true)

        // Enter true full-screen reading mode
        composeRule.onNodeWithTag("mushaf_fullscreen_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(fullscreenCallbackValue)
        composeRule.onNodeWithTag("mushaf_toolbar").assertDoesNotExist()
        composeRule.onNodeWithTag("mushaf_bottom_nav_strip").assertDoesNotExist()
        composeRule.onNodeWithTag("mushaf_fullscreen_overlay_bar").assertIsDisplayed()

        // Zoom in while in full-screen overlay
        composeRule.onNodeWithTag("mushaf_fs_zoom_plus").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mushaf_fs_zoom_label").assertTextContains("١٥٠٪", substring = true)

        // Exit full-screen mode restores toolbars
        composeRule.onNodeWithTag("mushaf_exit_fullscreen_btn").performClick()
        composeRule.waitForIdle()
        assertFalse(fullscreenCallbackValue)
        composeRule.onNodeWithTag("mushaf_toolbar").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_bottom_nav_strip").assertIsDisplayed()
    }

    @Test
    fun `opening mushaf keeps mobile screen on and releases when leaving mushaf tabs`() {
        var showQuranScreen by mutableStateOf(true)
        val dummyBitmap = Bitmap.createBitmap(240, 360, Bitmap.Config.RGB_565)

        composeRule.setContent {
            if (showQuranScreen) {
                QuranScreen(
                    quranPrefs = QuranPrefs(nightMode = true),
                    mushafPagesCache = mapOf(
                        1 to MushafPageLoadResult.ImageReady(1, dummyBitmap, File("/tmp/page_001.png"))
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
                    onBack = { showQuranScreen = false },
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
        // Mushaf tab open -> FLAG_KEEP_SCREEN_ON must be set
        assertTrue(
            (composeRule.activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0
        )

        // Switching to Al-Mushaf Al-Muallim keeps screen on
        composeRule.onNodeWithTag("tab_quran_muallim").performClick()
        composeRule.waitForIdle()
        assertTrue(
            (composeRule.activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0
        )

        // Switching to Reciters (audio) releases FLAG_KEEP_SCREEN_ON
        composeRule.onNodeWithTag("tab_quran_reciters").performClick()
        composeRule.waitForIdle()
        assertFalse(
            (composeRule.activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0
        )

        // Switching back to Mushaf restores FLAG_KEEP_SCREEN_ON
        composeRule.onNodeWithTag("tab_quran_mushaf").performClick()
        composeRule.waitForIdle()
        assertTrue(
            (composeRule.activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0
        )

        // Closing Mushaf screen clears FLAG_KEEP_SCREEN_ON
        composeRule.onNodeWithTag("quran_back_btn").performClick()
        composeRule.waitForIdle()
        assertFalse(
            (composeRule.activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0
        )
    }
}
