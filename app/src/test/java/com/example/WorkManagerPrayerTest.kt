package com.example

import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import androidx.work.workDataOf
import com.example.data.local.PreferencesRepository
import com.example.worker.DailyPrayerRescheduleWorker
import com.example.worker.PrayerNotificationWorker
import com.example.worker.PrayerWorkScheduler
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WorkManagerPrayerTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val config = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.DEBUG)
            .setExecutor(SynchronousExecutor())
            .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)

        val app = context as android.app.Application
        shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
    }

    @Test
    fun `scheduler enqueues periodic rescheduler and upcoming prayer notification workers`() = runBlocking {
        val prefs = PreferencesRepository(context).getSnapshot()
        PrayerWorkScheduler.scheduleAllUpcomingPrayerWork(context, prefs)

        val workManager = WorkManager.getInstance(context)
        val periodicInfos = workManager
            .getWorkInfosForUniqueWork(PrayerWorkScheduler.UNIQUE_DAILY_RESCHEDULE_WORK)
            .get()
        assertTrue(periodicInfos.any { it.state == WorkInfo.State.ENQUEUED })

        val prayerInfos = workManager
            .getWorkInfosByTag(PrayerWorkScheduler.TAG_PRAYER_NOTIFICATION)
            .get()
        assertTrue("Expected queued upcoming prayer workers", prayerInfos.isNotEmpty())
        assertTrue(prayerInfos.all { it.state == WorkInfo.State.ENQUEUED })
    }

    @Test
    fun `PrayerNotificationWorker posts Arabic prayer notification and deduplicates repeats`() = runBlocking {
        val now = System.currentTimeMillis()
        val input = workDataOf(
            PrayerNotificationWorker.KEY_DATE_KEY to "2026-11-18",
            PrayerNotificationWorker.KEY_PRAYER_ID to "maghrib",
            PrayerNotificationWorker.KEY_PRAYER_NAME to "المغرب",
            PrayerNotificationWorker.KEY_FORMATTED_TIME to "05:38 م",
            PrayerNotificationWorker.KEY_CITY_NAME to "مكة المكرمة",
            PrayerNotificationWorker.KEY_IS_PRE_REMINDER to false,
            PrayerNotificationWorker.KEY_TRIGGER_MILLIS to now,
            PrayerNotificationWorker.KEY_IS_TEST to false
        )

        val worker = TestListenableWorkerBuilder<PrayerNotificationWorker>(context)
            .setInputData(input)
            .build()

        val result = worker.doWork()
        assertEquals(ListenableWorker.Result.success(), result)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val posted = shadowOf(nm).allNotifications
        assertTrue(posted.isNotEmpty())
        val title = posted.last().extras.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString().orEmpty()
        assertTrue("Expected prayer title in Arabic, got: $title", title.contains("المغرب"))

        // Second run within deduplication window should succeed without posting a duplicate
        val countBeforeRepeat = shadowOf(nm).allNotifications.size
        val repeatWorker = TestListenableWorkerBuilder<PrayerNotificationWorker>(context)
            .setInputData(input)
            .build()
        val repeatResult = repeatWorker.doWork()
        assertEquals(ListenableWorker.Result.success(), repeatResult)
        assertEquals(countBeforeRepeat, shadowOf(nm).allNotifications.size)
    }

    @Test
    fun `DailyPrayerRescheduleWorker executes successfully in background`() = runBlocking {
        val worker = TestListenableWorkerBuilder<DailyPrayerRescheduleWorker>(context).build()
        val result = worker.doWork()
        assertEquals(ListenableWorker.Result.success(), result)

        val workManager = WorkManager.getInstance(context)
        val prayerInfos = workManager
            .getWorkInfosByTag(PrayerWorkScheduler.TAG_PRAYER_NOTIFICATION)
            .get()
        assertTrue(prayerInfos.isNotEmpty())
    }
}
