package com.example

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.alarm.DhikrReminderReceiver
import com.example.alarm.DhikrReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class DhikrNotificationDeepLinkTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun `dhikr notification contentIntent includes kind and exact dhikr phrase`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val expectedPhrase = "سبحان الله وبحمده، سبحان الله العظيم"
        DhikrReminderReceiver.showDhikrNotification(
            context = context,
            kind = DhikrReminderScheduler.KIND_PERIODIC,
            phrase = expectedPhrase,
            soundEnabled = false
        )

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val posted = Shadows.shadowOf(nm).getNotification(4201)
        assertNotNull(posted)

        val tapPendingIntent = posted!!.contentIntent
        assertNotNull(tapPendingIntent)
        val savedIntent = Shadows.shadowOf(tapPendingIntent).savedIntent
        assertEquals(MainActivity::class.java.name, savedIntent.component?.className)
        assertTrue(savedIntent.getBooleanExtra(DhikrReminderReceiver.EXTRA_OPEN_DHIKR_FROM_NOTIFICATION, false))
        assertEquals(DhikrReminderScheduler.KIND_PERIODIC, savedIntent.getStringExtra(DhikrReminderScheduler.EXTRA_REMINDER_KIND))
        assertEquals(expectedPhrase, savedIntent.getStringExtra(DhikrReminderScheduler.EXTRA_DHIKR_PHRASE))
    }

    @Test
    fun `tapping periodic dhikr notification opens Adhkar Tasbih screen with the exact notified dhikr`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val notifiedPhrase = "لا حول ولا قوة إلا بالله"
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(DhikrReminderReceiver.EXTRA_OPEN_DHIKR_FROM_NOTIFICATION, true)
            putExtra(DhikrReminderScheduler.EXTRA_REMINDER_KIND, DhikrReminderScheduler.KIND_PERIODIC)
            putExtra(DhikrReminderScheduler.EXTRA_DHIKR_PHRASE, notifiedPhrase)
        }

        ActivityScenario.launch<MainActivity>(launchIntent).use {
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithTag("notified_dhikr_banner").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("notified_dhikr_banner").assertIsDisplayed()
            composeRule.onNodeWithText("الذكر من رسالة التنبيه").assertIsDisplayed()
            composeRule.onNodeWithTag("tasbih_active_phrase")
                .assertIsDisplayed()
                .assertTextEquals(notifiedPhrase)
            composeRule.onNodeWithTag("tasbih_tap_button").assertIsDisplayed()
        }
    }

    @Test
    fun `tapping morning adhkar notification opens Adhkar tab on Morning Adhkar category`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(DhikrReminderReceiver.EXTRA_OPEN_DHIKR_FROM_NOTIFICATION, true)
            putExtra(DhikrReminderScheduler.EXTRA_REMINDER_KIND, DhikrReminderScheduler.KIND_MORNING)
            putExtra(DhikrReminderScheduler.EXTRA_DHIKR_PHRASE, "حان وقت أذكار الصباح — حافظ على وردك اليومي")
        }

        ActivityScenario.launch<MainActivity>(launchIntent).use {
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithTag("adhkar_lazy_list").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("dhikr_cat_morning").assertIsDisplayed()
            composeRule.onNodeWithTag("adhkar_lazy_list").assertIsDisplayed()
        }
    }
}
