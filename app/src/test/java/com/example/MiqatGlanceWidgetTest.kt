package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import com.example.data.model.ColorStylePreset
import com.example.widget.MiqatPrayerWidget
import com.example.widget.MiqatWidgetReceiver
import com.example.widget.MiqatWidgetUpdater
import com.example.widget.WidgetPalette
import com.example.widget.WidgetRefreshWorker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MiqatGlanceWidgetTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val config = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.DEBUG)
            .setExecutor(SynchronousExecutor())
            .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
    }

    @Test
    fun `widget receiver and responsive size mode instantiate properly`() {
        val receiver = MiqatWidgetReceiver()
        assertTrue(receiver.glanceAppWidget is MiqatPrayerWidget)
        val widget = MiqatPrayerWidget()
        assertTrue(widget.sizeMode.toString().isNotEmpty())
    }

    @Test
    fun `widget palettes map uniquely for every ColorStylePreset`() {
        val palettes = ColorStylePreset.entries.map { WidgetPalette.forColorStyle(it) }
        assertEquals(ColorStylePreset.entries.size, palettes.map { it.backgroundDay }.toSet().size)
        assertNotEquals(
            WidgetPalette.forColorStyle(ColorStylePreset.EMERALD_GOLD).accentDay,
            WidgetPalette.forColorStyle(ColorStylePreset.MIDNIGHT_SAPPHIRE).accentDay
        )
    }

    @Test
    fun `WidgetRefreshWorker completes cleanly and boundary rollover schedules future refresh`() = runBlocking {
        val futureTrigger = System.currentTimeMillis() + 30 * 60_000L
        MiqatWidgetUpdater.scheduleNextPrayerRollover(context, futureTrigger)

        val workManager = WorkManager.getInstance(context)
        val infos = workManager.getWorkInfosForUniqueWork(MiqatWidgetUpdater.UNIQUE_BOUNDARY_REFRESH_WORK).get()
        assertTrue(infos.any { it.state == WorkInfo.State.ENQUEUED })

        val worker = TestListenableWorkerBuilder<WidgetRefreshWorker>(context).build()
        val result = worker.doWork()
        assertEquals(ListenableWorker.Result.success(), result)
    }
}
