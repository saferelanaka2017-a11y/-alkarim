package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.local.UserPreferencesSnapshot
import com.example.data.model.DailyQuizUiState
import com.example.data.model.DayPrayerSchedule
import com.example.data.model.MuezzinCatalog
import com.example.data.model.MuezzinVoice
import com.example.data.model.PrayerAlertConfig
import com.example.data.model.PrayerAlertMode
import com.example.data.model.PrayerTimeEntry
import com.example.data.model.PrayerType
import com.example.data.remote.AppUpdateChecker
import com.example.data.remote.DailyWisdomUiState
import com.example.ui.components.AboutCopyrightSheet
import com.example.ui.components.AlarmControlSheet
import com.example.ui.components.DailyWisdomCard
import com.example.ui.components.DailyWisdomSheet
import com.example.ui.components.DevicePermissionsStatus
import com.example.ui.components.FlowingDhikrMarqueeBanner
import com.example.ui.components.FluidHeroPrayerCard
import com.example.ui.components.HijriCalendarSheet
import com.example.ui.components.IslamicQuizSheet
import com.example.ui.components.ModernHadithSheet
import com.example.ui.components.PrayerAlertSheet
import com.example.ui.components.QuickActionsButtonHub
import com.example.ui.components.openNearbyMosquesMap
import com.example.ui.components.shareTodayPrayerTimes

@Composable
fun PrayerTimesScreen(
    schedule: DayPrayerSchedule?,
    prefs: UserPreferencesSnapshot?,
    prayerLogs: Map<String, Boolean>,
    isDetectingGps: Boolean,
    isSpeakingSalawat: Boolean,
    downloadedMuezzinIds: Set<String>,
    onOpenCityPicker: () -> Unit,
    onRequestGps: () -> Unit,
    onTogglePrayerLogged: (String, PrayerType, Boolean) -> Unit,
    onTogglePrayerAdhan: (PrayerType, Boolean) -> Unit,
    onUpdatePrayerAlert: (PrayerType, PrayerAlertMode, Int, String?) -> Unit,
    onPreviewMuezzin: (MuezzinVoice) -> Unit,
    onToggleSpeakSalawat: () -> Unit,
    onToggleAlarmBoostEnabled: (Boolean) -> Unit,
    onUpdateAlarmVolumePercent: (Int) -> Unit,
    onUpdateAlarmLoudnessGainMb: (Int) -> Unit,
    onMaximizeAlarmVolume: () -> Unit,
    onUpdateMusicVolumePercent: (Int) -> Unit = {},
    onUpdateRingVolumePercent: (Int) -> Unit = {},
    onToggleHardwareKeysSyncAll: (Boolean) -> Unit = {},
    onTestAdhanService: () -> Unit,
    onStopAdhanService: () -> Unit,
    onNavigateToQuran: () -> Unit,
    onNavigateToReciters: () -> Unit,
    onNavigateToAdhkar: () -> Unit,
    onNavigateToTasbih: () -> Unit,
    onNavigateToQibla: () -> Unit,
    onNavigateToMuezzins: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onTogglePreReminderVoice: (Boolean) -> Unit = {},
    onSelectPreReminderSoundPack: (com.example.service.PrePrayerSoundPack) -> Unit = {},
    onPreviewEgyptianPreReminder: (String, Int) -> Unit = { _, _ -> },
    onToggleFajrWakeupReminder: (Boolean) -> Unit = {},
    onCycleBackgroundPreset: (() -> Unit)? = null,
    devicePermissionsStatus: DevicePermissionsStatus? = null,
    onOpenPermissionsWizard: () -> Unit = {},
    dailyQuizState: DailyQuizUiState = DailyQuizUiState(),
    onCheckDailyQuizSync: () -> Unit = {},
    onToggleDailyQuizAutoRenew: (Boolean) -> Unit = {},
    onRefreshDailyQuizOnline: () -> Unit = {},
    onNextDailyQuizRound: () -> Unit = {},
    onDailyQuizCompleted: (Int) -> Unit = {},
    dailyWisdomState: DailyWisdomUiState = DailyWisdomUiState(),
    onCheckDailyWisdomSync: () -> Unit = {},
    onToggleDailyWisdomEnabled: (Boolean) -> Unit = {},
    onToggleDailyWisdomAutoRenew: (Boolean) -> Unit = {},
    onRefreshDailyWisdomOnline: () -> Unit = {},
    onAnotherDailyWisdom: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var editingAlertConfig by remember { mutableStateOf<PrayerAlertConfig?>(null) }
    var showHadithSheet by remember { mutableStateOf(false) }
    var showQuizSheet by remember { mutableStateOf(false) }
    var showWisdomSheet by remember { mutableStateOf(false) }
    var showAlarmSheet by remember { mutableStateOf(false) }
    var showAboutSheet by remember { mutableStateOf(false) }
    var showHijriCalendarSheet by remember { mutableStateOf(false) }

    if (schedule == null || prefs == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val context = LocalContext.current
    val nextOccasionSummary = remember(prefs.location.timeZoneId, schedule.dateKey) {
        val next = com.example.domain.HijriCalendarCatalog
            .upcomingOccasions(timeZoneId = prefs.location.timeZoneId)
            .firstOrNull()
        if (next != null) {
            val whenLabel = when (next.daysRemaining) {
                0 -> "اليوم"
                1 -> "غداً"
                else -> "بعد ${next.daysRemaining} يوم"
            }
            "${next.occasion.titleAr} • $whenLabel"
        } else ""
    }
    val defaultMuezzinName = MuezzinCatalog
        .findVoiceOrCustom(prefs.selectedMuezzinId, prefs.customAudioNames)
        .nameAr
    val hasAppUpdate = prefs.appUpdate.hasAvailableUpdate(
        currentVersionCode = BuildConfig.VERSION_CODE,
        currentVersionName = BuildConfig.VERSION_NAME
    )

    val openUpdateDownload: () -> Unit = {
        val url = prefs.appUpdate.downloadUrl
        if (AppUpdateChecker.isSafeHttpUrl(url)) {
            val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(viewIntent) }
        }
    }

    val openAlertForEntry: (PrayerTimeEntry) -> Unit = { entry ->
        editingAlertConfig = prefs.alertConfigs[entry.type] ?: PrayerAlertConfig(entry.type)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(modifier = Modifier.weight(0.46f)) {
                    TopLocationRow(
                        cityName = prefs.location.nameAr,
                        countryName = prefs.location.countryAr,
                        isGps = prefs.location.isGpsDetected,
                        isDetectingGps = isDetectingGps,
                        isAlarmBoostActive = prefs.alarmVolume.boostEnabled,
                        onOpenCityPicker = onOpenCityPicker,
                        onRequestGps = onRequestGps,
                        onOpenAlerts = { showAlarmSheet = true },
                        onOpenAbout = { showAboutSheet = true },
                        onOpenSettings = onNavigateToSettings
                    )
                    if (hasAppUpdate) {
                        Spacer(modifier = Modifier.height(8.dp))
                        HomeAppUpdateBanner(
                            versionName = prefs.appUpdate.latestVersionName,
                            onClick = openUpdateDownload
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FluidHeroPrayerCard(
                        schedule = schedule,
                        muezzinName = defaultMuezzinName,
                        prayerLogs = prayerLogs,
                        onNavigateToMuezzins = onNavigateToMuezzins,
                        onPrayerEntryClick = openAlertForEntry,
                        currentBackgroundPresetName = prefs.appearance.backgroundPreset.arabicName,
                        onCycleBackground = onCycleBackgroundPreset,
                        nextOccasionSummary = nextOccasionSummary,
                        onOpenHijriCalendar = { showHijriCalendarSheet = true },
                        onOpenDailyWisdom = { showWisdomSheet = true },
                        dailyWisdomSynced = dailyWisdomState.syncedFromInternet
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowingDhikrMarqueeBanner(
                        isSpeaking = isSpeakingSalawat,
                        onToggleSpeakSalawat = onToggleSpeakSalawat
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    QuickActionsButtonHub(
                        onOpenQuran = onNavigateToQuran,
                        onOpenReciters = onNavigateToReciters,
                        onOpenMuezzins = onNavigateToMuezzins,
                        onOpenAdhkar = onNavigateToAdhkar,
                        onOpenTasbih = onNavigateToTasbih,
                        onOpenQibla = onNavigateToQibla,
                        onOpenHadith = { showHadithSheet = true },
                        onOpenQuiz = { showQuizSheet = true },
                        onOpenNearbyMosques = {
                            openNearbyMosquesMap(
                                context = context,
                                latitude = prefs.location.latitude,
                                longitude = prefs.location.longitude
                            )
                        },
                        onShareSchedule = {
                            shareTodayPrayerTimes(
                                context = context,
                                schedule = schedule,
                                cityName = prefs.location.nameAr
                            )
                        }
                    )
                }

                LazyColumn(
                    modifier = Modifier.weight(0.54f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(schedule.entries, key = { it.type.id }) { entry ->
                        val alertConfig = prefs.alertConfigs[entry.type] ?: PrayerAlertConfig(entry.type)
                        val isCompleted = prayerLogs[entry.type.id] ?: false
                        val manualMin = prefs.manualOffsets.totalOffsetFor(entry.type)
                        val assignedMuezzinLabel = resolveMuezzinLabel(alertConfig, prefs)
                        PrayerRowCard(
                            entry = entry,
                            alertConfig = alertConfig,
                            assignedMuezzinLabel = assignedMuezzinLabel,
                            manualOffsetMinutes = manualMin,
                            isCompleted = isCompleted,
                            onToggleCompleted = {
                                onTogglePrayerLogged(schedule.dateKey, entry.type, isCompleted)
                            },
                            onToggleAdhanEnabled = { enabled ->
                                onTogglePrayerAdhan(entry.type, enabled)
                            },
                            onOpenAlertSettings = { editingAlertConfig = alertConfig }
                        )
                    }

                    if (devicePermissionsStatus != null && !devicePermissionsStatus.allEssentialNotificationsGranted) {
                        item {
                            HomePermissionsStatusCard(
                                status = devicePermissionsStatus,
                                onOpenWizard = onOpenPermissionsWizard
                            )
                        }
                    }

                    if (prefs.dailyWisdomEnabled) {
                        item {
                            DailyWisdomCard(
                                state = dailyWisdomState,
                                onRefreshOnline = onRefreshDailyWisdomOnline,
                                onAnotherWisdom = onAnotherDailyWisdom,
                                onOpenSettingsSheet = { showWisdomSheet = true }
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("prayer_times_list"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    TopLocationRow(
                        cityName = prefs.location.nameAr,
                        countryName = prefs.location.countryAr,
                        isGps = prefs.location.isGpsDetected,
                        isDetectingGps = isDetectingGps,
                        isAlarmBoostActive = prefs.alarmVolume.boostEnabled,
                        onOpenCityPicker = onOpenCityPicker,
                        onRequestGps = onRequestGps,
                        onOpenAlerts = { showAlarmSheet = true },
                        onOpenAbout = { showAboutSheet = true },
                        onOpenSettings = onNavigateToSettings
                    )
                }

                if (hasAppUpdate) {
                    item {
                        HomeAppUpdateBanner(
                            versionName = prefs.appUpdate.latestVersionName,
                            onClick = openUpdateDownload
                        )
                    }
                }

                item {
                    FluidHeroPrayerCard(
                        schedule = schedule,
                        muezzinName = defaultMuezzinName,
                        prayerLogs = prayerLogs,
                        onNavigateToMuezzins = onNavigateToMuezzins,
                        onPrayerEntryClick = openAlertForEntry,
                        currentBackgroundPresetName = prefs.appearance.backgroundPreset.arabicName,
                        onCycleBackground = onCycleBackgroundPreset,
                        nextOccasionSummary = nextOccasionSummary,
                        onOpenHijriCalendar = { showHijriCalendarSheet = true },
                        onOpenDailyWisdom = { showWisdomSheet = true },
                        dailyWisdomSynced = dailyWisdomState.syncedFromInternet
                    )
                }

                item {
                    FlowingDhikrMarqueeBanner(
                        isSpeaking = isSpeakingSalawat,
                        onToggleSpeakSalawat = onToggleSpeakSalawat
                    )
                }

                item {
                    QuickActionsButtonHub(
                        onOpenQuran = onNavigateToQuran,
                        onOpenReciters = onNavigateToReciters,
                        onOpenMuezzins = onNavigateToMuezzins,
                        onOpenAdhkar = onNavigateToAdhkar,
                        onOpenTasbih = onNavigateToTasbih,
                        onOpenQibla = onNavigateToQibla,
                        onOpenHadith = { showHadithSheet = true },
                        onOpenQuiz = { showQuizSheet = true },
                        onOpenNearbyMosques = {
                            openNearbyMosquesMap(
                                context = context,
                                latitude = prefs.location.latitude,
                                longitude = prefs.location.longitude
                            )
                        },
                        onShareSchedule = {
                            shareTodayPrayerTimes(
                                context = context,
                                schedule = schedule,
                                cityName = prefs.location.nameAr
                            )
                        }
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, start = 4.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "مواقيت اليوم",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        val completedCount = schedule.entries.count {
                            it.type.isObligatory && (prayerLogs[it.type.id] == true)
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = "أُدّيت $completedCount من 5 صلوات",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                items(schedule.entries, key = { it.type.id }) { entry ->
                    val alertConfig = prefs.alertConfigs[entry.type] ?: PrayerAlertConfig(entry.type)
                    val isCompleted = prayerLogs[entry.type.id] ?: false
                    val manualMin = prefs.manualOffsets.totalOffsetFor(entry.type)
                    val assignedMuezzinLabel = resolveMuezzinLabel(alertConfig, prefs)
                    PrayerRowCard(
                        entry = entry,
                        alertConfig = alertConfig,
                        assignedMuezzinLabel = assignedMuezzinLabel,
                        manualOffsetMinutes = manualMin,
                        isCompleted = isCompleted,
                        onToggleCompleted = {
                            onTogglePrayerLogged(schedule.dateKey, entry.type, isCompleted)
                        },
                        onToggleAdhanEnabled = { enabled ->
                            onTogglePrayerAdhan(entry.type, enabled)
                        },
                        onOpenAlertSettings = { editingAlertConfig = alertConfig }
                    )
                }

                if (devicePermissionsStatus != null && !devicePermissionsStatus.allEssentialNotificationsGranted) {
                    item {
                        HomePermissionsStatusCard(
                            status = devicePermissionsStatus,
                            onOpenWizard = onOpenPermissionsWizard
                        )
                    }
                }

                if (prefs.dailyWisdomEnabled) {
                    item {
                        DailyWisdomCard(
                            state = dailyWisdomState,
                            onRefreshOnline = onRefreshDailyWisdomOnline,
                            onAnotherWisdom = onAnotherDailyWisdom,
                            onOpenSettingsSheet = { showWisdomSheet = true }
                        )
                    }
                }

                item {
                    DhikrSpotlightCard(onNavigateToAdhkar = onNavigateToAdhkar)
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    editingAlertConfig?.let { config ->
        PrayerAlertSheet(
            config = config,
            selectedDefaultMuezzinId = prefs.selectedMuezzinId,
            downloadedIds = downloadedMuezzinIds,
            customAudioNames = prefs.customAudioNames,
            onPreviewVoice = onPreviewMuezzin,
            preReminderVoiceEnabled = prefs.preReminderVoiceEnabled,
            onTogglePreReminderVoice = onTogglePreReminderVoice,
            preReminderSoundPack = prefs.preReminderSoundPack,
            onSelectPreReminderSoundPack = onSelectPreReminderSoundPack,
            onPreviewEgyptianPreReminder = onPreviewEgyptianPreReminder,
            fajrWakeupReminderEnabled = prefs.fajrWakeupReminderEnabled,
            onToggleFajrWakeupReminder = onToggleFajrWakeupReminder,
            onSave = { mode, preMin, muezzinId ->
                onUpdatePrayerAlert(config.prayerType, mode, preMin, muezzinId)
            },
            onDismiss = { editingAlertConfig = null }
        )
    }

    if (showHadithSheet) {
        ModernHadithSheet(onDismiss = { showHadithSheet = false })
    }

    if (showQuizSheet) {
        IslamicQuizSheet(
            quizState = dailyQuizState,
            autoRenewEnabled = prefs.dailyQuizAutoRenewEnabled,
            onOpenCheckSync = onCheckDailyQuizSync,
            onToggleAutoRenew = onToggleDailyQuizAutoRenew,
            onRefreshOnlineNow = onRefreshDailyQuizOnline,
            onNextNewRound = onNextDailyQuizRound,
            onQuizCompleted = onDailyQuizCompleted,
            onDismiss = { showQuizSheet = false }
        )
    }

    if (showWisdomSheet) {
        DailyWisdomSheet(
            state = dailyWisdomState,
            wisdomVisibleOnHome = prefs.dailyWisdomEnabled,
            autoRenewEnabled = prefs.dailyWisdomAutoRenewEnabled,
            onOpenCheckSync = onCheckDailyWisdomSync,
            onToggleVisibleOnHome = onToggleDailyWisdomEnabled,
            onToggleAutoRenew = onToggleDailyWisdomAutoRenew,
            onRefreshOnline = onRefreshDailyWisdomOnline,
            onAnotherWisdom = onAnotherDailyWisdom,
            onDismiss = { showWisdomSheet = false }
        )
    }

    if (showAlarmSheet) {
        AlarmControlSheet(
            alarmVolume = prefs.alarmVolume,
            onToggleBoostEnabled = onToggleAlarmBoostEnabled,
            onUpdateVolumePercent = onUpdateAlarmVolumePercent,
            onUpdateLoudnessGainMb = onUpdateAlarmLoudnessGainMb,
            onMaximizeVolumeNow = onMaximizeAlarmVolume,
            onUpdateMusicVolumePercent = onUpdateMusicVolumePercent,
            onUpdateRingVolumePercent = onUpdateRingVolumePercent,
            onToggleHardwareKeysSyncAll = onToggleHardwareKeysSyncAll,
            onOpenPermissionsWizard = onOpenPermissionsWizard,
            onTestAdhanService = onTestAdhanService,
            onStopAdhanService = onStopAdhanService,
            onOpenMuezzins = onNavigateToMuezzins,
            onDismiss = { showAlarmSheet = false }
        )
    }

    if (showAboutSheet) {
        AboutCopyrightSheet(onDismiss = { showAboutSheet = false })
    }

    if (showHijriCalendarSheet) {
        HijriCalendarSheet(
            timeZoneId = prefs.location.timeZoneId,
            hijriDateAr = schedule.hijriDateAr,
            gregorianDateAr = schedule.gregorianDateAr,
            onDismiss = { showHijriCalendarSheet = false }
        )
    }
}

private fun resolveMuezzinLabel(
    config: PrayerAlertConfig,
    prefs: UserPreferencesSnapshot
): String {
    if (config.mode == PrayerAlertMode.OFF) return "الأذان معطّل"
    val specificId = config.muezzinId
    val voiceName = MuezzinCatalog.findVoiceOrCustom(
        id = if (!specificId.isNullOrBlank()) specificId else prefs.selectedMuezzinId,
        customAudioNames = prefs.customAudioNames
    ).nameAr
    return if (!specificId.isNullOrBlank()) {
        "مؤذن مخصص: $voiceName"
    } else {
        "الافتراضي: $voiceName"
    }
}

@Composable
private fun TopLocationRow(
    cityName: String,
    countryName: String,
    isGps: Boolean,
    isDetectingGps: Boolean,
    isAlarmBoostActive: Boolean,
    onOpenCityPicker: () -> Unit,
    onRequestGps: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .weight(1f, fill = false)
                .clickable(onClick = onOpenCityPicker)
                .testTag("city_picker_chip")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = "الموقع",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Column {
                    Text(
                        text = cityName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isGps) "$countryName • تلقائي" else countryName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                onClick = onOpenAbout,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("quick_about_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "حول التطبيق وحقوق النشر",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "حول",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = if (isAlarmBoostActive) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
                } else {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                },
                border = BorderStroke(
                    1.dp,
                    if (isAlarmBoostActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                IconButton(
                    onClick = onOpenAlerts,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("quick_alerts_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Alarm,
                        contentDescription = "زر المنبه للتحكم في جميع أصوات التطبيق",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("quick_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "الإعدادات والتخصيص",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                IconButton(
                    onClick = onRequestGps,
                    enabled = !isDetectingGps,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("quick_gps_button")
                ) {
                    if (isDetectingGps) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = "تحديث الموقع تلقائياً",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayerRowCard(
    entry: PrayerTimeEntry,
    alertConfig: PrayerAlertConfig,
    assignedMuezzinLabel: String,
    manualOffsetMinutes: Int,
    isCompleted: Boolean,
    onToggleCompleted: () -> Unit,
    onToggleAdhanEnabled: (Boolean) -> Unit,
    onOpenAlertSettings: () -> Unit
) {
    val isAdhanEnabled = alertConfig.mode != PrayerAlertMode.OFF
    val containerColor by animateColorAsState(
        targetValue = when {
            entry.isNext -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.90f)
            isCompleted -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.84f)
        },
        label = "prayer_row_bg"
    )
    val borderStroke = if (entry.isNext) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = borderStroke,
        elevation = CardDefaults.cardElevation(defaultElevation = if (entry.isNext) 3.dp else 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_card_${entry.type.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 12.dp, top = 10.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (entry.type.isObligatory) {
                    IconButton(
                        onClick = onToggleCompleted,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("prayer_check_${entry.type.id}")
                    ) {
                        Icon(
                            imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = if (isCompleted) "تمت الصلاة" else "تسجيل إتمام الصلاة",
                            tint = if (isCompleted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = iconForPrayer(entry.type),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                Surface(
                    shape = CircleShape,
                    color = if (entry.isNext) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = iconForPrayer(entry.type),
                            contentDescription = null,
                            tint = if (entry.isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = entry.type.arabicName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (entry.isNext) FontWeight.Bold else FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (entry.isNext) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "التالية",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (manualOffsetMinutes != 0) {
                        val sign = if (manualOffsetMinutes > 0) "+" else ""
                        Text(
                            text = "تعديل يدوي ${sign}$manualOffsetMinutes د",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Text(
                    text = entry.formattedTime,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (entry.isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.width(10.dp))

                Switch(
                    checked = isAdhanEnabled,
                    onCheckedChange = onToggleAdhanEnabled,
                    modifier = Modifier.testTag("prayer_adhan_switch_${entry.type.id}")
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                modifier = Modifier.padding(horizontal = 14.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onOpenAlertSettings)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("prayer_alert_btn_${entry.type.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = when (alertConfig.mode) {
                            PrayerAlertMode.FULL_ADHAN -> Icons.AutoMirrored.Filled.VolumeUp
                            PrayerAlertMode.SHORT_TAKBIR,
                            PrayerAlertMode.SILENT_NOTIFICATION -> Icons.Default.NotificationsActive
                            PrayerAlertMode.OFF -> Icons.Default.NotificationsOff
                        },
                        contentDescription = "إعداد تنبيه ${entry.type.arabicName}",
                        tint = if (isAdhanEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = buildString {
                            append(assignedMuezzinLabel)
                            if (alertConfig.preReminderMinutes > 0 && isAdhanEnabled) {
                                append(" • تذكير قبل ${alertConfig.preReminderMinutes} د")
                            }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isAdhanEnabled) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "اختيار المؤذن",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun DhikrSpotlightCard(onNavigateToAdhkar: () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onNavigateToAdhkar)
            .testTag("dhikr_spotlight_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "حصن المسلم والأذكار",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "أذكار الصباح والمساء وبعد الصلاة والمسبحة الإلكترونية",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "الانتقال إلى الأذكار",
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
private fun HomeAppUpdateBanner(
    versionName: String,
    onClick: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("home_app_update_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "تحديث جديد متاح ($versionName)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "اضغط لفتح رابط تنزيل app-debug.apk أونلاين",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.OpenInBrowser,
                contentDescription = "فتح رابط التحديث",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun HomePermissionsStatusCard(
    status: DevicePermissionsStatus,
    onOpenWizard: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenWizard)
            .testTag("home_permissions_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.VerifiedUser,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "تفعيل أذونات الإشعارات والتنبيهات (${status.grantedEssentialCount}/٤)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    text = "اضغط لمنح الأذونات اللازمة لعمل الأذان والأذكار على الهاتف بدون انقطاع",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                )
            }
            Button(
                onClick = onOpenWizard,
                modifier = Modifier.testTag("home_open_permissions_btn")
            ) {
                Text("تفعيل")
            }
        }
    }
}

private fun iconForPrayer(type: PrayerType): ImageVector = when (type) {
    PrayerType.FAJR -> Icons.Default.WbTwilight
    PrayerType.SUNRISE -> Icons.Default.WbSunny
    PrayerType.DHUHR -> Icons.Default.WbSunny
    PrayerType.ASR -> Icons.Default.WbTwilight
    PrayerType.MAGHRIB -> Icons.Default.NightsStay
    PrayerType.ISHA -> Icons.Default.DarkMode
}
