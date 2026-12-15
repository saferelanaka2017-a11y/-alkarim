package com.example.widget

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.local.PreferencesRepository
import com.example.data.model.ColorStylePreset
import com.example.data.model.DayPrayerSchedule
import com.example.data.model.MuezzinCatalog
import com.example.data.model.PrayerAlertMode
import com.example.domain.PrayerTimesCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

data class WidgetPalette(
    val backgroundDay: Color,
    val backgroundNight: Color,
    val surfaceInnerDay: Color,
    val surfaceInnerNight: Color,
    val textPrimaryDay: Color,
    val textPrimaryNight: Color,
    val textSecondaryDay: Color,
    val textSecondaryNight: Color,
    val accentDay: Color,
    val accentNight: Color
) {
    companion object {
        fun forColorStyle(style: ColorStylePreset): WidgetPalette = when (style) {
            ColorStylePreset.EMERALD_GOLD -> WidgetPalette(
                backgroundDay = Color(0xFF0F352C),
                backgroundNight = Color(0xFF081F1A),
                surfaceInnerDay = Color(0xFF17493D),
                surfaceInnerNight = Color(0xFF103028),
                textPrimaryDay = Color(0xFFF6F9F7),
                textPrimaryNight = Color(0xFFF2F6F4),
                textSecondaryDay = Color(0xFFB5CEC6),
                textSecondaryNight = Color(0xFFA2BFB5),
                accentDay = Color(0xFFE6B84D),
                accentNight = Color(0xFFE6B84D)
            )
            ColorStylePreset.MIDNIGHT_SAPPHIRE -> WidgetPalette(
                backgroundDay = Color(0xFF0F2644),
                backgroundNight = Color(0xFF091729),
                surfaceInnerDay = Color(0xFF17365E),
                surfaceInnerNight = Color(0xFF102542),
                textPrimaryDay = Color(0xFFF5F8FC),
                textPrimaryNight = Color(0xFFEFF4FB),
                textSecondaryDay = Color(0xFFB2C7E2),
                textSecondaryNight = Color(0xFF9CB6D8),
                accentDay = Color(0xFF7CB8FF),
                accentNight = Color(0xFF7CB8FF)
            )
            ColorStylePreset.DESERT_AMBER -> WidgetPalette(
                backgroundDay = Color(0xFF3E2411),
                backgroundNight = Color(0xFF26150A),
                surfaceInnerDay = Color(0xFF543218),
                surfaceInnerNight = Color(0xFF3A2110),
                textPrimaryDay = Color(0xFFFCF8F2),
                textPrimaryNight = Color(0xFFF8F2E9),
                textSecondaryDay = Color(0xFFDCC3AA),
                textSecondaryNight = Color(0xFFCBB096),
                accentDay = Color(0xFFF2B66D),
                accentNight = Color(0xFFF2B66D)
            )
            ColorStylePreset.OBSIDIAN_NIGHT -> WidgetPalette(
                backgroundDay = Color(0xFF101419),
                backgroundNight = Color(0xFF080A0D),
                surfaceInnerDay = Color(0xFF1A2129),
                surfaceInnerNight = Color(0xFF12171D),
                textPrimaryDay = Color(0xFFF4F7F9),
                textPrimaryNight = Color(0xFFEDF2F5),
                textSecondaryDay = Color(0xFFAEBBC6),
                textSecondaryNight = Color(0xFF99A7B3),
                accentDay = Color(0xFF5CE1B8),
                accentNight = Color(0xFF5CE1B8)
            )
        }
    }
}

object MiqatWidgetUpdater {
    const val UNIQUE_BOUNDARY_REFRESH_WORK = "miqat_widget_next_prayer_rollover"

    suspend fun updateAll(context: Context) {
        runCatching {
            MiqatPrayerWidget().updateAll(context.applicationContext)
        }
    }

    suspend fun requestPin(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return runCatching {
            val manager = GlanceAppWidgetManager(context)
            manager.requestPinGlanceAppWidget(
                receiver = MiqatWidgetReceiver::class.java,
                preview = MiqatPrayerWidget(),
                previewState = DpSize(260.dp, 120.dp)
            )
        }.getOrDefault(false)
    }

    fun scheduleNextPrayerRollover(context: Context, triggerMillis: Long) {
        val now = System.currentTimeMillis()
        val delayMillis = (triggerMillis - now) + 2_000L
        if (delayMillis <= 2_000L) return
        val workManager = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull()
            ?: return
        val request = OneTimeWorkRequestBuilder<WidgetRefreshWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .addTag(UNIQUE_BOUNDARY_REFRESH_WORK)
            .build()
        workManager.enqueueUniqueWork(UNIQUE_BOUNDARY_REFRESH_WORK, ExistingWorkPolicy.REPLACE, request)
    }
}

class WidgetRefreshWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        MiqatWidgetUpdater.updateAll(applicationContext)
        return Result.success()
    }
}

class RefreshPrayerWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        MiqatPrayerWidget().update(context, glanceId)
    }
}

class MiqatWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MiqatPrayerWidget()
}

private data class WidgetUiModel(
    val cityName: String,
    val schedule: DayPrayerSchedule,
    val remainingMillis: Long,
    val muezzinName: String,
    val isNextAdhanEnabled: Boolean,
    val palette: WidgetPalette
)

class MiqatPrayerWidget : GlanceAppWidget() {

    companion object {
        private val COMPACT_SIZE = DpSize(140.dp, 96.dp)
        private val WIDE_COMPACT_SIZE = DpSize(250.dp, 64.dp)
        private val MEDIUM_SIZE = DpSize(240.dp, 110.dp)
        private val EXPANDED_SIZE = DpSize(280.dp, 175.dp)
    }

    override val sizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, WIDE_COMPACT_SIZE, MEDIUM_SIZE, EXPANDED_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val model = withContext(Dispatchers.IO) {
            val prefs = PreferencesRepository(context.applicationContext).getSnapshot()
            val now = System.currentTimeMillis()
            val computed = PrayerTimesCalculator.calculateWithPreferences(
                prefs = prefs,
                referenceTimeMillis = now,
                dayOffset = 0
            )
            val nextType = computed.nextPrayer?.type
            val muezzinId = if (nextType != null) {
                prefs.effectiveMuezzinId(nextType)
            } else {
                prefs.selectedMuezzinId
            }
            val muezzinName = MuezzinCatalog.findVoiceOrCustom(muezzinId, prefs.customAudioNames).nameAr
            val isNextEnabled = nextType == null ||
                (prefs.alertConfigs[nextType]?.mode != PrayerAlertMode.OFF)

            computed.nextPrayer?.triggerTimeMillis?.let { triggerMs ->
                MiqatWidgetUpdater.scheduleNextPrayerRollover(context, triggerMs)
            }

            WidgetUiModel(
                cityName = prefs.location.nameAr,
                schedule = computed,
                remainingMillis = computed.remainingMillis,
                muezzinName = muezzinName,
                isNextAdhanEnabled = isNextEnabled,
                palette = WidgetPalette.forColorStyle(prefs.appearance.colorStyle)
            )
        }

        val baseElapsed = SystemClock.elapsedRealtime() + model.remainingMillis
        val chronometerRemoteViews = RemoteViews(
            context.packageName,
            R.layout.widget_countdown_chronometer
        ).apply {
            setChronometer(R.id.widget_chronometer, baseElapsed, "المتبقي %s", true)
            setChronometerCountDown(R.id.widget_chronometer, true)
        }

        provideContent {
            MiqatWidgetContent(
                model = model,
                chronometerRemoteViews = chronometerRemoteViews
            )
        }
    }

    @Composable
    private fun MiqatWidgetContent(
        model: WidgetUiModel,
        chronometerRemoteViews: RemoteViews
    ) {
        val size = LocalSize.current
        val isWideStrip = size.height < 90.dp && size.width >= 220.dp
        val isCompact = !isWideStrip && size.width < 220.dp
        val isExpanded = size.height >= 165.dp && size.width >= 250.dp

        val palette = model.palette
        val bgProvider = ColorProvider(day = palette.backgroundDay, night = palette.backgroundNight)
        val cardInnerProvider = ColorProvider(day = palette.surfaceInnerDay, night = palette.surfaceInnerNight)
        val textPrimaryProvider = ColorProvider(day = palette.textPrimaryDay, night = palette.textPrimaryNight)
        val textSecondaryProvider = ColorProvider(day = palette.textSecondaryDay, night = palette.textSecondaryNight)
        val accentProvider = ColorProvider(day = palette.accentDay, night = palette.accentNight)

        val cornerModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            GlanceModifier.cornerRadius(android.R.dimen.system_app_widget_background_radius)
        } else {
            GlanceModifier.cornerRadius(22.dp)
        }

        val nextPrayer = model.schedule.nextPrayer
        val nextName = nextPrayer?.type?.arabicName ?: "الفجر"
        val nextTime = nextPrayer?.formattedTime ?: "--:--"

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .then(cornerModifier)
                .background(bgProvider)
                .clickable(actionStartActivity<MainActivity>())
                .padding(if (isCompact || isWideStrip) 12.dp else 16.dp)
        ) {
            if (isWideStrip) {
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_mosque),
                        contentDescription = null,
                        modifier = GlanceModifier.size(22.dp)
                    )
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = "الصلاة القادمة: $nextName",
                            style = TextStyle(
                                color = textPrimaryProvider,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = model.cityName,
                            style = TextStyle(
                                color = textSecondaryProvider,
                                fontSize = 11.sp
                            ),
                            maxLines = 1
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = nextTime,
                            style = TextStyle(
                                color = accentProvider,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        AndroidRemoteViews(remoteViews = chronometerRemoteViews)
                    }
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_refresh),
                        contentDescription = "تحديث الودجت",
                        modifier = GlanceModifier
                            .size(20.dp)
                            .clickable(actionRunCallback<RefreshPrayerWidgetAction>())
                    )
                }
                return@Box
            }

            Column(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Header: Mosque icon + City & Hijri + Refresh
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_mosque),
                        contentDescription = null,
                        modifier = GlanceModifier.size(16.dp)
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Text(
                        text = if (isCompact) model.cityName else "${model.cityName} • ${model.schedule.hijriDateAr}",
                        style = TextStyle(
                            color = textSecondaryProvider,
                            fontSize = if (isCompact) 11.sp else 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_refresh),
                        contentDescription = "تحديث الودجت",
                        modifier = GlanceModifier
                            .size(20.dp)
                            .clickable(actionRunCallback<RefreshPrayerWidgetAction>())
                    )
                }

                Spacer(modifier = GlanceModifier.height(if (isCompact) 6.dp else 8.dp))

                // Next Prayer label + Muezzin / Adhan status
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الصلاة القادمة",
                        style = TextStyle(
                            color = textSecondaryProvider,
                            fontSize = 11.sp
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    if (!isCompact) {
                        Text(
                            text = if (model.isNextAdhanEnabled) model.muezzinName else "الأذان معطّل",
                            style = TextStyle(
                                color = textSecondaryProvider,
                                fontSize = 10.sp
                            ),
                            maxLines = 1
                        )
                    }
                }

                // Next Prayer Hero Row
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = nextName,
                        style = TextStyle(
                            color = textPrimaryProvider,
                            fontSize = if (isCompact) 20.sp else 24.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Text(
                        text = nextTime,
                        style = TextStyle(
                            color = accentProvider,
                            fontSize = if (isCompact) 17.sp else 21.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }

                Spacer(modifier = GlanceModifier.height(4.dp))

                // Live OS-level Countdown Chronometer
                AndroidRemoteViews(remoteViews = chronometerRemoteViews)

                // Expanded Mode: Today's obligatory prayer strip
                if (isExpanded) {
                    Spacer(modifier = GlanceModifier.height(10.dp))
                    val obligatory = model.schedule.entries.filter { it.type.isObligatory }
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .cornerRadius(14.dp)
                            .background(cardInnerProvider)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        obligatory.forEach { entry ->
                            Column(
                                modifier = GlanceModifier.defaultWeight(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = entry.type.arabicName,
                                    style = TextStyle(
                                        color = if (entry.isNext) accentProvider else textSecondaryProvider,
                                        fontSize = 10.sp,
                                        fontWeight = if (entry.isNext) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    maxLines = 1
                                )
                                Text(
                                    text = entry.formattedTime.replace(" ص", "").replace(" م", ""),
                                    style = TextStyle(
                                        color = if (entry.isNext) accentProvider else textPrimaryProvider,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
