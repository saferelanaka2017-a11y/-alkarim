package com.example

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PreferencesRepository
import com.example.data.model.QuranCatalog
import com.example.data.remote.MushafOfflineDownloadState
import com.example.data.remote.MushafOfflineScope
import com.example.data.remote.MushafOfflineSummary
import com.example.data.remote.QuranMushafRepository
import com.example.ui.components.MushafOfflineSheet
import com.example.ui.components.NotificationPermissionsHelper
import com.example.ui.components.NotificationPermissionsSheet
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class OfflineMushafAndPermissionsTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `juz and surah page ranges map accurately across 604 pages`() {
        assertEquals(1..21, QuranCatalog.pageRangeForJuz(1))
        assertEquals(582..604, QuranCatalog.pageRangeForJuz(30))
        assertEquals(1..1, QuranCatalog.pageRangeForSurah(1))
        assertEquals(2..49, QuranCatalog.pageRangeForSurah(2))
        assertEquals(604..604, QuranCatalog.pageRangeForSurah(114))
    }

    @Test
    fun `mushaf repository tracks illustrated offline file summary and clears cache`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = QuranMushafRepository(context)
        repo.clearAllPageCaches()

        // Verify Illustrated Mushaf PNG cache counts accurately
        repo.cachedPageFile(1).writeBytes(ByteArray(2048) { 1 })
        assertTrue(repo.isPageCached(1))
        assertFalse(repo.isPageCached(2))

        val summary = repo.getOfflineSummary()
        assertEquals(1, summary.cachedImagePages)
        assertTrue(summary.storageBytes >= 2048L)

        repo.clearAllPageCaches()
        val afterClear = repo.getOfflineSummary()
        assertEquals(0, afterClear.cachedImagePages)
    }

    @Test
    fun `mushaf offline sheet displays 604 status, storage size, and triggers scope downloads`() {
        var startedScope: MushafOfflineScope? = null
        var cancelled = false
        var cleared = false

        composeRule.setContent {
            MushafOfflineSheet(
                currentPage = 10,
                summary = MushafOfflineSummary(
                    cachedImagePages = 120,
                    totalPages = 604,
                    storageBytes = 15L * 1024L * 1024L
                ),
                downloadState = MushafOfflineDownloadState(isRunning = false),
                onStartDownload = { startedScope = it },
                onCancelDownload = { cancelled = true },
                onClearCache = { cleared = true },
                onDismiss = {}
            )
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mushaf_offline_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("mushaf_attached_quran_bundled_badge").assertDoesNotExist()
        composeRule.onNodeWithTag("mushaf_offline_images_count")
            .assertTextContains("120 / 604", substring = true)
        composeRule.onNodeWithTag("mushaf_offline_storage_size")
            .assertTextContains("604", substring = true)

        composeRule.onNodeWithTag("mushaf_download_full_illustrated_btn").performClick()
        assertEquals(MushafOfflineScope.FULL_ILLUSTRATED, startedScope)

        composeRule.onNodeWithTag("mushaf_clear_offline_btn").performScrollTo().performClick()
        assertTrue(cleared)
        assertFalse(cancelled)
    }

    @Test
    fun `notification permissions wizard renders all permission rows and persists onboarding flag`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val status = NotificationPermissionsHelper.evaluate(context)
        assertNotNull(status)

        val prefsRepo = PreferencesRepository(context)
        prefsRepo.updatePermissionsOnboardingShown(false)
        assertFalse(prefsRepo.getSnapshot().permissionsOnboardingShown)
        prefsRepo.updatePermissionsOnboardingShown(true)
        assertTrue(prefsRepo.getSnapshot().permissionsOnboardingShown)

        var dismissed = false
        composeRule.setContent {
            NotificationPermissionsSheet(
                onRequestRuntimeNotifications = {},
                onRequestLocation = {},
                onDismiss = { dismissed = true }
            )
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("permissions_wizard_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("permissions_wizard_summary").assertIsDisplayed()
        composeRule.onNodeWithTag("perm_row_notifications").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("perm_row_exact_alarm").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("perm_row_lockscreen").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("perm_row_battery").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("perm_row_location").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("perm_row_dnd").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("perm_refresh_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("perm_done_btn").performScrollTo().performClick()
        assertTrue(dismissed)
    }
}
