package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.outlined.Info
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.alarm.PrayerAlarmScheduler
import com.example.alarm.PrayerSilentController
import com.example.service.AdhanPlaybackService
import com.example.service.PostAdhanDuaHelper
import com.example.service.RamadanAlertKind
import com.example.data.local.AutoSilentMode
import com.example.data.local.PostAdhanDuaPreset
import com.example.data.local.UserPreferencesSnapshot
import com.example.data.model.BackgroundPreset
import com.example.data.model.CalculationMethod
import com.example.data.model.ColorStylePreset
import com.example.data.model.HighLatitudeRule
import com.example.data.model.JuristicMethod
import com.example.data.model.PrayerTimingSource
import com.example.data.model.PrayerType
import com.example.data.model.ThemeMode
import com.example.data.remote.AppUpdateChecker
import com.example.data.remote.AppUpdateDownloadState
import com.example.data.remote.AppUpdateDownloader
import com.example.domain.PrayerTimesCalculator
import com.example.ui.components.AboutCopyrightSheet
import com.example.widget.MiqatWidgetUpdater
import com.example.widget.WidgetPalette
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    prefs: UserPreferencesSnapshot?,
    isDetectingGps: Boolean,
    isSyncingOnline: Boolean,
    onlineSyncStatus: String?,
    queuedWorkCount: Int,
    isCheckingAppUpdate: Boolean,
    appUpdateStatusMessage: String?,
    onOpenCityPicker: () -> Unit,
    onRequestGps: () -> Unit,
    onUpdateTimingSource: (PrayerTimingSource) -> Unit,
    onSyncOnlineNow: () -> Unit,
    onUpdatePrayerOffset: (PrayerType, Int) -> Unit,
    onUpdateAutoDstEnabled: (Boolean) -> Unit = {},
    onUpdateDstOffset: (Int) -> Unit,
    onResetManualOffsets: () -> Unit,
    onTestWorkManagerNotification: () -> Unit,
    onToggleAutoUpdateCheck: (Boolean) -> Unit,
    onSaveAndCheckAppUpdate: (String) -> Unit,
    onUpdateThemeMode: (ThemeMode) -> Unit,
    onUpdateColorStyle: (ColorStylePreset) -> Unit,
    onUpdateBackgroundPreset: (BackgroundPreset) -> Unit,
    onUpdateBackgroundDimOpacity: (Float) -> Unit,
    onUpdateUse24Hour: (Boolean) -> Unit,
    onUpdateCalcMethod: (CalculationMethod) -> Unit,
    onUpdateJuristicMethod: (JuristicMethod) -> Unit,
    onUpdateHighLatRule: (HighLatitudeRule) -> Unit,
    onClearAllLocalData: () -> Unit,
    appUpdateDownloadState: AppUpdateDownloadState = AppUpdateDownloadState.Idle,
    onDownloadAndInstallUpdate: () -> Unit = {},
    onInstallReadyApk: () -> Unit = {},
    onOpenInstallPermission: () -> Unit = {},
    onResetDefaultManifestUrl: () -> Unit = {},
    onUpdateAutoSilentEnabled: (Boolean) -> Unit = {},
    onToggleAutoSilentPrayer: (PrayerType) -> Unit = {},
    onUpdateAutoSilentDelay: (Int) -> Unit = {},
    onUpdateAutoSilentDuration: (Int) -> Unit = {},
    onUpdateAutoSilentMode: (AutoSilentMode) -> Unit = {},
    onRestoreRingerNow: () -> Unit = {},
    onUpdatePreReminderVoiceEnabled: (Boolean) -> Unit = {},
    onSelectPreReminderSoundPack: (com.example.service.PrePrayerSoundPack) -> Unit = {},
    onApplyGlobalPreReminderMinutes: (Int) -> Unit = {},
    onUpdatePrayerPreReminderMinutes: (PrayerType, Int) -> Unit = { _, _ -> },
    onPreviewPrePrayerByName: (String, String) -> Unit = { _, _ -> },
    onTestPrePrayerEgyptianVoice: () -> Unit = {},
    onUpdateRamadanAlertsEnabled: (Boolean) -> Unit = {},
    onUpdateRamadanPreSuhoor60Enabled: (Boolean) -> Unit = {},
    onUpdateRamadanPreSuhoorEnabled: (Boolean) -> Unit = {},
    onUpdateRamadanSuhoorEnabled: (Boolean) -> Unit = {},
    onUpdateRamadanIftarEnabled: (Boolean) -> Unit = {},
    onUpdateRamadanSuhoorOffsetMinutes: (Int) -> Unit = {},
    onPreviewRamadanVoice: (RamadanAlertKind) -> Unit = {},
    onUpdatePostAdhanDuaEnabled: (Boolean) -> Unit = {},
    onSelectPostAdhanDuaPreset: (PostAdhanDuaPreset) -> Unit = {},
    onDownloadShaarawyDuaAudio: () -> Unit = {},
    isDownloadingShaarawyDua: Boolean = false,
    onPickPostAdhanDuaAudio: (Uri) -> Unit = {},
    onClearPostAdhanDuaCustomAudio: () -> Unit = {},
    onPreviewPostAdhanDua: () -> Unit = {},
    onUpdateFajrWakeupReminderEnabled: (Boolean) -> Unit = {},
    onTestFajrWakeupReminder: () -> Unit = {},
    onUpdateMorningAdhkarReminder: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
    onUpdateEveningAdhkarReminder: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
    onTestDailyAdhkarReminder: (Boolean) -> Unit = {},
    onOpenPermissionsWizard: () -> Unit = {},
    onToggleDailyQuizAutoRenew: (Boolean) -> Unit = {},
    onToggleDailyWisdomEnabled: (Boolean) -> Unit = {},
    onToggleDailyWisdomAutoRenew: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (prefs == null) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showClearDialog by remember { mutableStateOf(false) }
    var showAboutSheet by remember { mutableStateOf(false) }
    var pendingAdhkarTimeEditIsMorning by remember { mutableStateOf<Boolean?>(null) }
    var widgetPinFeedback by remember { mutableStateOf<String?>(null) }
    var updateSourceInput by remember(prefs.appUpdate.manifestUrl) {
        mutableStateOf(prefs.appUpdate.manifestUrl)
    }

    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else true
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasNotifPermission = granted }
    val postAdhanDuaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let(onPickPostAdhanDuaAudio)
    }

    var canExactAlarms by remember { mutableStateOf(PrayerAlarmScheduler.canScheduleExactAlarms(context)) }
    var canFullScreenIntent by remember { mutableStateOf(AdhanPlaybackService.canUseFullScreenIntent(context)) }
    var hasDndPolicyAccess by remember { mutableStateOf(PrayerSilentController.hasNotificationPolicyAccess(context)) }
    var isManagingPrayerSilent by remember { mutableStateOf(PrayerSilentController.isManagingSilent(context)) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                        PackageManager.PERMISSION_GRANTED
                } else true
                canExactAlarms = PrayerAlarmScheduler.canScheduleExactAlarms(context)
                canFullScreenIntent = AdhanPlaybackService.canUseFullScreenIntent(context)
                hasDndPolicyAccess = PrayerSilentController.hasNotificationPolicyAccess(context)
                isManagingPrayerSilent = PrayerSilentController.isManagingSilent(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "التخصيص والإعدادات",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Design & Appearance Studio
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "استوديو المظهر والخلفيات",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "وضع العرض",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.appearance.themeMode == mode,
                                onClick = { onUpdateThemeMode(mode) },
                                label = { Text(mode.arabicName) },
                                modifier = Modifier.testTag("theme_mode_${mode.id}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "نمط الألوان",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(ColorStylePreset.entries) { style ->
                            val selected = prefs.appearance.colorStyle == style
                            val previewColors = when (style) {
                                ColorStylePreset.EMERALD_GOLD -> Color(0xFF0F6B54) to Color(0xFFE6B84D)
                                ColorStylePreset.MIDNIGHT_SAPPHIRE -> Color(0xFF1A569B) to Color(0xFF7CB8FF)
                                ColorStylePreset.DESERT_AMBER -> Color(0xFF9E5A14) to Color(0xFFF2B66D)
                                ColorStylePreset.OBSIDIAN_NIGHT -> Color(0xFF0B0D10) to Color(0xFF5CE1B8)
                            }
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier
                                    .width(142.dp)
                                    .clickable { onUpdateColorStyle(style) }
                                    .testTag("color_style_${style.id}")
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(modifier = Modifier.size(22.dp).clip(CircleShape).background(previewColors.first))
                                        Box(modifier = Modifier.size(22.dp).clip(CircleShape).background(previewColors.second))
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = style.arabicName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = style.subtitleAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "خلفيات المساجد والمظهر",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(BackgroundPreset.entries) { preset ->
                            val selected = prefs.appearance.backgroundPreset == preset
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier
                                    .width(122.dp)
                                    .clickable { onUpdateBackgroundPreset(preset) }
                                    .testTag("bg_preset_${preset.id}")
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(86.dp)
                                    ) {
                                        if (preset.drawableResId != null) {
                                            Image(
                                                painter = painterResource(id = preset.drawableResId),
                                                contentDescription = preset.arabicName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            listOf(
                                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                                                MaterialTheme.colorScheme.background
                                                            )
                                                        )
                                                    )
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "محدد",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(6.dp)
                                                    .size(20.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            text = preset.arabicName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = preset.subtitleAr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (prefs.appearance.backgroundPreset.drawableResId != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "تعتيم الخلفية لوضوح النص (${(prefs.appearance.backgroundDimOpacity * 100).toInt()}%)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = prefs.appearance.backgroundDimOpacity,
                            onValueChange = onUpdateBackgroundDimOpacity,
                            valueRange = 0.30f..0.90f
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "استخدام نظام 24 ساعة",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = prefs.appearance.use24HourFormat,
                            onCheckedChange = onUpdateUse24Hour
                        )
                    }
                }
            }
        }

        // Regional Prayer Time Adjustment (Online Sync + Manual Offsets)
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("regional_prayer_settings_card")
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ضبط مواقيت الصلاة حسب المنطقة",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "تحكم بمواقيت منطقتك عبر المزامنة أونلاين أو بالتعديل اليدوي بالدقائق والتوقيت الصيفي.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "${prefs.location.nameAr} — ${prefs.location.countryAr}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (prefs.location.isGpsDetected) {
                                            "${String.format(Locale.US, "%.2f, %.2f", prefs.location.latitude, prefs.location.longitude)} • GPS تلقائي"
                                        } else {
                                            "${String.format(Locale.US, "%.2f, %.2f", prefs.location.latitude, prefs.location.longitude)} • ${prefs.location.timeZoneId}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = onOpenCityPicker,
                                modifier = Modifier.testTag("settings_change_region_btn")
                            ) {
                                Text("تغيير")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onRequestGps,
                        enabled = !isDetectingGps,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_gps_region_btn")
                    ) {
                        if (isDetectingGps) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("جاري تحديد موقعك عبر GPS...")
                        } else {
                            Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ضبط المنطقة والمواقيت تلقائياً عبر GPS")
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "مصدر حساب المواقيت",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PrayerTimingSource.entries.forEach { source ->
                            FilterChip(
                                selected = prefs.timingSource == source,
                                onClick = { onUpdateTimingSource(source) },
                                label = { Text(source.arabicName) },
                                modifier = Modifier.testTag("timing_source_${source.id}")
                            )
                        }
                    }
                    Text(
                        text = prefs.timingSource.subtitleAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onSyncOnlineNow,
                        enabled = !isSyncingOnline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sync_online_button")
                    ) {
                        if (isSyncingOnline) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("جاري مزامنة مواقيت المنطقة أونلاين...")
                        } else {
                            Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("مزامنة مواقيت المنطقة أونلاين الآن")
                        }
                    }

                    val syncTimeLabel = remember(prefs.onlineCache.lastSyncedMillis) {
                        if (prefs.onlineCache.lastSyncedMillis > 0L) {
                            SimpleDateFormat("HH:mm — dd/MM", Locale.US)
                                .format(Date(prefs.onlineCache.lastSyncedMillis))
                        } else null
                    }
                    if (!onlineSyncStatus.isNullOrBlank() || syncTimeLabel != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = onlineSyncStatus
                                ?: "آخر مزامنة أونلاين: $syncTimeLabel (${prefs.onlineCache.authorityName})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp))

                    val dstStatus = remember(prefs.location.timeZoneId, prefs.manualOffsets) {
                        com.example.domain.DstAutoHelper.resolveDstStatus(
                            timeZoneId = prefs.location.timeZoneId,
                            manualOffsets = prefs.manualOffsets
                        )
                    }
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = if (prefs.manualOffsets.autoDstEnabled) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "التوقيت الصيفي والشتوي أوتوماتيك",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = dstStatus.statusLabelAr,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = dstStatus.ruleDescriptionAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(
                                    checked = prefs.manualOffsets.autoDstEnabled,
                                    onCheckedChange = onUpdateAutoDstEnabled,
                                    modifier = Modifier.testTag("auto_dst_switch")
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "أو اختيار سريع للتوقيت الصيفي والشتوي:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val dstChoices = listOf(
                        -60 to "-60 دقيقة",
                        0 to "قياسي (0 د)",
                        60 to "صيفي (+60 د)"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = prefs.manualOffsets.autoDstEnabled,
                            onClick = { onUpdateAutoDstEnabled(true) },
                            label = { Text("تلقائي (أوتوماتيك)") },
                            modifier = Modifier.testTag("dst_chip_auto")
                        )
                        dstChoices.forEach { (minutes, label) ->
                            FilterChip(
                                selected = !prefs.manualOffsets.autoDstEnabled &&
                                    prefs.manualOffsets.dstOffsetMinutes == minutes,
                                onClick = { onUpdateDstOffset(minutes) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("dst_chip_$minutes")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "التعديل اليدوي لكل صلاة (بالدقائق)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (prefs.manualOffsets.hasAnyAdjustment()) {
                            TextButton(
                                onClick = onResetManualOffsets,
                                modifier = Modifier.testTag("reset_manual_offsets_btn")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تصفير")
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PrayerType.entries.forEach { type ->
                            val offset = prefs.manualOffsets.offsetFor(type)
                            val offsetText = when {
                                offset > 0 -> "+$offset د"
                                offset < 0 -> "$offset د"
                                else -> "0 د"
                            }
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = type.arabicName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onUpdatePrayerOffset(type, offset - 1) },
                                            modifier = Modifier.testTag("offset_minus_${type.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Remove,
                                                contentDescription = "إنقاص دقيقة لـ ${type.arabicName}"
                                            )
                                        }
                                        Text(
                                            text = offsetText,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (offset != 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp)
                                        )
                                        IconButton(
                                            onClick = { onUpdatePrayerOffset(type, offset + 1) },
                                            modifier = Modifier.testTag("offset_plus_${type.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "زيادة دقيقة لـ ${type.arabicName}"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Calculation Settings
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "طرق حساب المواقيت",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "الهيئة الفلكية المعتمدة",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CalculationMethod.entries.forEach { method ->
                            FilterChip(
                                selected = prefs.calculationMethod == method,
                                onClick = { onUpdateCalcMethod(method) },
                                label = { Text(method.arabicName) },
                                modifier = Modifier.testTag("settings_calc_method_${method.id}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "مذهب صلاة العصر",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        JuristicMethod.entries.forEach { jur ->
                            FilterChip(
                                selected = prefs.juristicMethod == jur,
                                onClick = { onUpdateJuristicMethod(jur) },
                                label = { Text(jur.arabicName) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "تعديل خطوط العرض العليا",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HighLatitudeRule.entries.forEach { rule ->
                            FilterChip(
                                selected = prefs.highLatitudeRule == rule,
                                onClick = { onUpdateHighLatRule(rule) },
                                label = { Text(rule.arabicName) }
                            )
                        }
                    }
                }
            }
        }

        // Home Screen & Lock Screen Widget Card
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Widgets, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ودجت الشاشة الرئيسية وشاشة القفل",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "يعرض وقت الصلاة القادمة والعدّاد التنازلي المتبقي لها لحظياً دون الحاجة لفتح التطبيق.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val previewSchedule = remember(
                        prefs.location,
                        prefs.calculationMethod,
                        prefs.juristicMethod,
                        prefs.manualOffsets,
                        prefs.appearance.use24HourFormat
                    ) {
                        PrayerTimesCalculator.calculateWithPreferences(prefs)
                    }
                    val widgetPalette = remember(prefs.appearance.colorStyle) {
                        WidgetPalette.forColorStyle(prefs.appearance.colorStyle)
                    }
                    val previewNext = previewSchedule.nextPrayer
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = widgetPalette.backgroundDay,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("widget_live_preview_card")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${prefs.location.nameAr} • ${previewSchedule.hijriDateAr}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = widgetPalette.textSecondaryDay
                                )
                                Text(
                                    text = "معاينة الودجت",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = widgetPalette.accentDay
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "الصلاة القادمة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = widgetPalette.textSecondaryDay
                                    )
                                    Text(
                                        text = previewNext?.type?.arabicName ?: "الفجر",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = widgetPalette.textPrimaryDay
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = previewNext?.formattedTime ?: "--:--",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = widgetPalette.accentDay
                                    )
                                    Text(
                                        text = "المتبقي ${PrayerTimesCalculator.formatCountdown(previewSchedule.remainingMillis)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = widgetPalette.accentDay
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                scope.launch {
                                    val sent = MiqatWidgetUpdater.requestPin(context)
                                    widgetPinFeedback = if (sent) {
                                        "تم إرسال طلب التثبيت — وافق عليه من الشاشة الرئيسية، أو أضفه يدوياً من قائمة الويدجت على شاشة القفل."
                                    } else {
                                        "يمكنك إضافة الودجت بالضغط المطوّل على الشاشة الرئيسية أو شاشة القفل ثم اختيار «alkarim»."
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pin_widget_button")
                        ) {
                            Icon(Icons.Default.Widgets, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إضافة الودجت للشاشة الرئيسية")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    MiqatWidgetUpdater.updateAll(context)
                                    widgetPinFeedback = "تم تحديث بيانات الودجت بنجاح"
                                }
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("refresh_widget_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "تحديث الودجت", modifier = Modifier.size(18.dp))
                        }
                    }
                    widgetPinFeedback?.let { feedback ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = feedback,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Exact Alarms & Notifications Status
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AlarmOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "دقة التنبيهات والأذونات",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (hasNotifPermission) "إذن الإشعارات: مُفعّل" else "إذن الإشعارات: غير مُفعّل",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (hasNotifPermission) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                    )
                    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تفعيل إذن الإشعارات")
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (canExactAlarms) "المنبّه الدقيق (Exact Alarm): مُفعّل" else "المنبّه الدقيق: يحتاج تفعيل من إعدادات النظام",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (canExactAlarms) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                    )
                    if (!canExactAlarms && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                runCatching { context.startActivity(intent) }
                            }
                        ) {
                            Text("فتح إعدادات المنبّه الدقيق")
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (canFullScreenIntent) {
                            "الظهور الفوري على شاشة القفل: مُفعّل"
                        } else {
                            "الظهور الفوري على شاشة القفل: يحتاج تفعيل لفتح الأذان والتلفون مغلق"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (canFullScreenIntent) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("lockscreen_permission_status")
                    )
                    if (!canFullScreenIntent && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                val opened = runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                    true
                                }.getOrDefault(false)
                                if (!opened) {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.testTag("enable_lockscreen_intent_btn")
                        ) {
                            Text("تفعيل الظهور التلقائي على شاشة القفل")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onOpenPermissionsWizard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_open_permissions_wizard_btn")
                    ) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("معالج تفعيل جميع صلاحيات الإشعارات والتنبيهات")
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Text(
                        text = "خدمة الخلفية (WorkManager): نشطة • المهام المجدولة للصلوات: $queuedWorkCount",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.testTag("workmanager_status_text")
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "تعمل في الخلفية لجدولة تنبيهات الصلوات وإظهار الإشعار في وقت كل صلاة تلقائياً حتى بعد إغلاق التطبيق أو إعادة التشغيل.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FilledTonalButton(
                        onClick = onTestWorkManagerNotification,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("test_workmanager_notif_btn")
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("اختبار إشعار الصلاة عبر WorkManager")
                    }
                }
            }
        }

        // Pre-Prayer Egyptian Voice Reminder Card
        item {
            val obligatoryPrayers = remember { PrayerType.entries.filter { it.isObligatory } }
            val commonPreMinutes = remember(prefs.alertConfigs) {
                val mins = obligatoryPrayers.map { prefs.alertConfigs[it]?.preReminderMinutes ?: 0 }.distinct()
                if (mins.size == 1) mins.first() else -1
            }
            val activePrayersCount = remember(prefs.alertConfigs) {
                obligatoryPrayers.count { (prefs.alertConfigs[it]?.preReminderMinutes ?: 0) > 0 }
            }
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pre_prayer_voice_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "منبه «اقتربت الصلاة» بأصوات مخصصة بالاسم",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "يشغّل صوت «اقتربت صلاة ...» الخاص بكل فرض (وبصوت الجمعة يوم الجمعة) بالوقت الذي تحدده.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = prefs.preReminderVoiceEnabled,
                            onCheckedChange = onUpdatePreReminderVoiceEnabled,
                            modifier = Modifier.testTag("pre_prayer_voice_global_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (activePrayersCount > 0) {
                            "التذكير المسبق مفعّل لـ $activePrayersCount من أصل 5 صلوات"
                        } else {
                            "اختر مدة التذكير قبل الصلاة لتفعيل التنبيه الصوتي تلقائياً:"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0, 5, 10, 15, 20, 30).forEach { mins ->
                            FilterChip(
                                selected = commonPreMinutes == mins,
                                onClick = { onApplyGlobalPreReminderMinutes(mins) },
                                label = { Text(if (mins == 0) "بدون" else "قبل $mins د") },
                                modifier = Modifier.testTag("global_pre_reminder_$mins")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "ضبط وقت التنبيه لكل صلاة بالاسم:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        obligatoryPrayers.forEach { prayer ->
                            val preMins = prefs.alertConfigs[prayer]?.preReminderMinutes ?: 0
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (prayer == PrayerType.DHUHR) "الظهر / الجمعة" else prayer.arabicName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onUpdatePrayerPreReminderMinutes(prayer, (preMins - 1).coerceAtLeast(0)) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("pre_minus_${prayer.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Remove,
                                                contentDescription = "إنقاص دقيقة لتنبيه ${prayer.arabicName}"
                                            )
                                        }
                                        Text(
                                            text = if (preMins == 0) "متوقف" else "قبل $preMins د",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (preMins > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp)
                                        )
                                        IconButton(
                                            onClick = { onUpdatePrayerPreReminderMinutes(prayer, (preMins + 1).coerceAtMost(60)) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("pre_plus_${prayer.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "زيادة دقيقة لتنبيه ${prayer.arabicName}"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "نبرة وصوت التنبيه قبل الأذان (اختياري):",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = prefs.preReminderSoundPack.arabicSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        com.example.service.PrePrayerSoundPack.entries.forEach { pack ->
                            FilterChip(
                                selected = prefs.preReminderSoundPack == pack,
                                onClick = { onSelectPreReminderSoundPack(pack) },
                                label = { Text(pack.arabicShortLabel) },
                                modifier = Modifier.testTag("pre_sound_pack_${pack.id}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "معاينة أصوات «اقتربت الصلاة» (${prefs.preReminderSoundPack.arabicShortLabel}):",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val namedPreviewSamples = listOf(
                            Triple(PrayerType.FAJR.id, "الفجر", "test_pre_voice_fajr"),
                            Triple(PrayerType.DHUHR.id, "الظهر", "test_pre_voice_dhuhr"),
                            Triple("jumuah", "الجمعة", "test_pre_voice_jumuah"),
                            Triple(PrayerType.ASR.id, "العصر", "test_pre_voice_asr"),
                            Triple(PrayerType.MAGHRIB.id, "المغرب", "test_pre_voice_maghrib"),
                            Triple(PrayerType.ISHA.id, "العشاء", "test_pre_voice_isha")
                        )
                        namedPreviewSamples.forEach { (id, label, tag) ->
                            FilterChip(
                                selected = false,
                                onClick = { onPreviewPrePrayerByName(id, label) },
                                label = { Text("صوت $label") },
                                leadingIcon = {
                                    Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag(tag)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onTestPrePrayerEgyptianVoice,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("test_pre_prayer_voice_btn")
                        ) {
                            Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تجربة صوت التنبيه")
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(android.speech.tts.TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("install_egyptian_tts_settings_btn")
                        ) {
                            Text("حزمة ar-EG")
                        }
                    }
                }
            }
        }

        // Optional 30-Minute Pre-Fajr Wake-Up Notification Card (year-round)
        item {
            val fajrWakeupEnabled = prefs.fajrWakeupReminderEnabled
            val nextFajrWakeupLabel = remember(
                prefs.location,
                prefs.calculationMethod,
                prefs.juristicMethod,
                prefs.manualOffsets,
                prefs.appearance.use24HourFormat
            ) {
                val now = System.currentTimeMillis()
                val today = PrayerTimesCalculator.calculateWithPreferences(prefs, referenceTimeMillis = now, dayOffset = 0)
                val tomorrow = PrayerTimesCalculator.calculateWithPreferences(prefs, referenceTimeMillis = now, dayOffset = 1)
                val offsetMillis = com.example.alarm.FajrWakeupNotificationHelper.PRE_FAJR_WAKEUP_MINUTES * 60_000L
                val upcomingFajr = listOf(today, tomorrow)
                    .mapNotNull { it.entries.firstOrNull { entry -> entry.type == PrayerType.FAJR } }
                    .firstOrNull { it.triggerTimeMillis - offsetMillis > now }
                upcomingFajr?.let { entry ->
                    com.example.alarm.FajrWakeupNotificationHelper.formatWakeupClockLabel(
                        fajrTriggerMillis = entry.triggerTimeMillis,
                        timeZoneId = prefs.location.timeZoneId,
                        use24HourFormat = prefs.appearance.use24HourFormat
                    )
                }
            }
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fajr_wakeup_30_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AlarmOn,
                                contentDescription = null,
                                tint = if (fajrWakeupEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "تذكير الاستيقاظ قبل صلاة الفجر بـ 30 دقيقة (اختياري)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "يرسل إشعاراً خاصاً ذا أولوية عالية قبل أذان الفجر بنصف ساعة طوال العام للمساعدة في الاستيقاظ.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = fajrWakeupEnabled,
                            onCheckedChange = onUpdateFajrWakeupReminderEnabled,
                            modifier = Modifier.testTag("fajr_wakeup_30_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = if (fajrWakeupEnabled) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (fajrWakeupEnabled) {
                                if (!nextFajrWakeupLabel.isNullOrBlank()) {
                                    "مُفعّل • سيصلك إشعار الاستيقاظ القادم الساعة $nextFajrWakeupLabel"
                                } else {
                                    "مُفعّل • سيصلك إشعار خاص قبل الفجر بـ 30 دقيقة"
                                }
                            } else {
                                "معطّل (ميزة اختيارية للمساعدة في الاستيقاظ قبل الفجر)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (fajrWakeupEnabled) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("fajr_wakeup_30_status")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    FilledTonalButton(
                        onClick = onTestFajrWakeupReminder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("test_fajr_wakeup_notif_btn")
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تجربة إشعار الاستيقاظ قبل الفجر")
                    }
                }
            }
        }

        // Daily Morning & Evening Adhkar Scheduled Reminder Card
        item {
            val dhikrTimer = prefs.dhikrTimer
            val use24h = prefs.appearance.use24HourFormat
            val morningTimeText = PrayerTimesCalculator.formatHourMinute(
                dhikrTimer.morningHour,
                dhikrTimer.morningMinute,
                use24h
            )
            val eveningTimeText = PrayerTimesCalculator.formatHourMinute(
                dhikrTimer.eveningHour,
                dhikrTimer.eveningMinute,
                use24h
            )
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_adhkar_reminders_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تذكير أذكار الصباح والمساء اليومي",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "اضبط ساعة محددة يومياً لتصلك رسالة تنبيه مخصصة تفتح أذكار الصباح أو المساء مباشرة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Morning Adhkar Configuration Block
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = if (dhikrTimer.morningReminderEnabled) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (dhikrTimer.morningReminderEnabled) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WbSunny,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "أذكار الصباح",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (dhikrTimer.morningReminderEnabled) {
                                                "مُفعّل يومياً • $morningTimeText"
                                            } else {
                                                "معطّل • الموعد المحدد $morningTimeText"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (dhikrTimer.morningReminderEnabled) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.testTag("settings_morning_adhkar_status")
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { pendingAdhkarTimeEditIsMorning = true },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("settings_morning_adhkar_time_btn")
                                ) {
                                    Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("تغيير الوقت", style = MaterialTheme.typography.labelMedium)
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Switch(
                                    checked = dhikrTimer.morningReminderEnabled,
                                    onCheckedChange = { enabled ->
                                        onUpdateMorningAdhkarReminder(enabled, dhikrTimer.morningHour, dhikrTimer.morningMinute)
                                    },
                                    modifier = Modifier.testTag("settings_morning_adhkar_switch")
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(5 to 30, 6 to 0, 6 to 30, 7 to 0).forEach { (h, m) ->
                                    val selected = dhikrTimer.morningReminderEnabled &&
                                        dhikrTimer.morningHour == h &&
                                        dhikrTimer.morningMinute == m
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onUpdateMorningAdhkarReminder(true, h, m) },
                                        label = {
                                            Text(
                                                text = PrayerTimesCalculator.formatHourMinute(h, m, use24h),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        modifier = Modifier.testTag("settings_morning_preset_${h}_$m")
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Evening Adhkar Configuration Block
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = if (dhikrTimer.eveningReminderEnabled) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (dhikrTimer.eveningReminderEnabled) {
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WbTwilight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "أذكار المساء",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (dhikrTimer.eveningReminderEnabled) {
                                                "مُفعّل يومياً • $eveningTimeText"
                                            } else {
                                                "معطّل • الموعد المحدد $eveningTimeText"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (dhikrTimer.eveningReminderEnabled) {
                                                MaterialTheme.colorScheme.secondary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.testTag("settings_evening_adhkar_status")
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { pendingAdhkarTimeEditIsMorning = false },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("settings_evening_adhkar_time_btn")
                                ) {
                                    Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("تغيير الوقت", style = MaterialTheme.typography.labelMedium)
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Switch(
                                    checked = dhikrTimer.eveningReminderEnabled,
                                    onCheckedChange = { enabled ->
                                        onUpdateEveningAdhkarReminder(enabled, dhikrTimer.eveningHour, dhikrTimer.eveningMinute)
                                    },
                                    modifier = Modifier.testTag("settings_evening_adhkar_switch")
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(16 to 30, 17 to 0, 17 to 30, 18 to 0).forEach { (h, m) ->
                                    val selected = dhikrTimer.eveningReminderEnabled &&
                                        dhikrTimer.eveningHour == h &&
                                        dhikrTimer.eveningMinute == m
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onUpdateEveningAdhkarReminder(true, h, m) },
                                        label = {
                                            Text(
                                                text = PrayerTimesCalculator.formatHourMinute(h, m, use24h),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        modifier = Modifier.testTag("settings_evening_preset_${h}_$m")
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onTestDailyAdhkarReminder(true) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_test_morning_adhkar_btn")
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تجربة الصباح", style = MaterialTheme.typography.labelMedium)
                        }
                        FilledTonalButton(
                            onClick = { onTestDailyAdhkarReminder(false) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_test_evening_adhkar_btn")
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تجربة المساء", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Ramadan-only Suhoor, 30-min Pre-Suhoor, and Iftar Egyptian Voice Card
        item {
            val ramadan = prefs.ramadanAlerts
            val isCurrentlyRamadan = remember(prefs.location.timeZoneId) {
                PrayerTimesCalculator.isRamadan(timeZoneId = prefs.location.timeZoneId)
            }
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ramadan_alerts_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AlarmOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "تنبيهات السحور والإفطار (رمضان فقط)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "تنبيهات صوتية باللهجة المصرية (ar-EG) تعمل تلقائياً في شهر رمضان فقط مع تنبيه قبل السحور بنصف ساعة.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = ramadan.enabled,
                            onCheckedChange = onUpdateRamadanAlertsEnabled,
                            modifier = Modifier.testTag("ramadan_alerts_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = if (isCurrentlyRamadan) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isCurrentlyRamadan) {
                                "نحن الآن في شهر رمضان المبارك • التنبيهات الصوتية نشطة"
                            } else {
                                "خارج شهر رمضان الآن • ستعمل التنبيهات تلقائياً عند دخول رمضان فقط"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isCurrentlyRamadan) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("ramadan_status_badge")
                        )
                    }

                    if (ramadan.enabled) {
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "تنبيه قبل السحور بساعة (اصحى يا نايم وحد الدايم)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = ramadan.preSuhoor60MinEnabled,
                                onCheckedChange = onUpdateRamadanPreSuhoor60Enabled,
                                modifier = Modifier.testTag("ramadan_pre_suhoor_60_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "تنبيه قبل السحور بنصف ساعة (بالصوت المضاف)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = ramadan.preSuhoor30MinEnabled,
                                onCheckedChange = onUpdateRamadanPreSuhoorEnabled,
                                modifier = Modifier.testTag("ramadan_pre_suhoor_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "تنبيه موعد السحور (اصحى يا نايم)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = ramadan.suhoorEnabled,
                                onCheckedChange = onUpdateRamadanSuhoorEnabled,
                                modifier = Modifier.testTag("ramadan_suhoor_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "تنبيه موعد الإفطار (أذان المغرب)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = ramadan.iftarEnabled,
                                onCheckedChange = onUpdateRamadanIftarEnabled,
                                modifier = Modifier.testTag("ramadan_iftar_switch")
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "موعد السحور قبل الفجر بـ ${ramadan.suhoorMinutesBeforeFajr} د (والتنبيه المسبق قبل الفجر بـ ${ramadan.suhoorMinutesBeforeFajr + 30} د):",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(30, 45, 60, 75, 90).forEach { mins ->
                                FilterChip(
                                    selected = ramadan.suhoorMinutesBeforeFajr == mins,
                                    onClick = { onUpdateRamadanSuhoorOffsetMinutes(mins) },
                                    label = { Text("قبل الفجر $mins د") },
                                    modifier = Modifier.testTag("ramadan_suhoor_offset_$mins")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "تجربة الصوت المصري لتنبيهات رمضان:",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onPreviewRamadanVoice(RamadanAlertKind.PRE_SUHOOR_60) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("test_ramadan_pre_suhoor_60_btn")
                            ) {
                                Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("قبل السحور بساعة")
                            }
                            FilledTonalButton(
                                onClick = { onPreviewRamadanVoice(RamadanAlertKind.PRE_SUHOOR_30) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("test_ramadan_pre_suhoor_btn")
                            ) {
                                Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("قبل السحور 30د")
                            }
                            FilledTonalButton(
                                onClick = { onPreviewRamadanVoice(RamadanAlertKind.SUHOOR) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("test_ramadan_suhoor_btn")
                            ) {
                                Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("السحور")
                            }
                            FilledTonalButton(
                                onClick = { onPreviewRamadanVoice(RamadanAlertKind.IFTAR) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("test_ramadan_iftar_btn")
                            ) {
                                Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("الإفطار")
                            }
                        }
                    }
                }
            }
        }

        // Optional Post-Adhan Dua Card (Sheikh Al-Shaarawy & Canonical)
        item {
            val postDua = prefs.postAdhanDua
            val hasShaarawyAudio = remember(postDua.customAudioPath, isDownloadingShaarawyDua) {
                PostAdhanDuaHelper.hasCachedShaarawyAudio(context) || postDua.customAudioPath.isNotBlank()
            }
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("post_adhan_dua_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = null,
                                tint = if (postDua.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "دعاء بعد كل أذان (دمج دعاء الشعراوي)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "يشغّل دعاء الشيخ محمد متولي الشعراوي أو الدعاء المأثور تلقائياً فور انتهاء صوت الأذان للصلوات المكتوبة.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = postDua.enabled,
                            onCheckedChange = onUpdatePostAdhanDuaEnabled,
                            modifier = Modifier.testTag("post_adhan_dua_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "صيغة الدعاء بعد الأذان:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PostAdhanDuaPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = postDua.preset == preset,
                                onClick = { onSelectPostAdhanDuaPreset(preset) },
                                label = { Text(preset.titleAr) },
                                modifier = Modifier.testTag("post_adhan_preset_${preset.id}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = PostAdhanDuaHelper.displayTextFor(postDua.preset),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .padding(12.dp)
                                .testTag("post_adhan_dua_text")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = when {
                            postDua.customAudioName.isNotBlank() -> "الصوت المحدد للدعاء: ${postDua.customAudioName}"
                            postDua.preset == PostAdhanDuaPreset.SHAARAWY && PostAdhanDuaHelper.hasCachedShaarawyAudio(context) ->
                                "الصوت الحالي: تسجيل دعاء الشيخ الشعراوي محفوظ محلياً بدون إنترنت ✓"
                            postDua.preset == PostAdhanDuaPreset.SHAARAWY ->
                                "الصوت الحالي: دعاء الشيخ الشعراوي بصوت مصري خاشع (أو حمّل MP3 / اختر من جهازك)"
                            else ->
                                "الصوت الحالي: قراءة عربية بالصوت المصري (ar-EG) أو اختر ملف MP3 من جهازك"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onPreviewPostAdhanDua,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("test_post_adhan_dua_btn")
                        ) {
                            Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (postDua.preset == PostAdhanDuaPreset.SHAARAWY) {
                                    "تجربة دعاء الشعراوي"
                                } else {
                                    "تجربة دعاء ما بعد الأذان"
                                }
                            )
                        }
                        if (postDua.preset == PostAdhanDuaPreset.SHAARAWY) {
                            OutlinedButton(
                                onClick = onDownloadShaarawyDuaAudio,
                                enabled = !isDownloadingShaarawyDua,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("download_shaarawy_dua_btn")
                            ) {
                                if (isDownloadingShaarawyDua) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("جاري التحميل...")
                                } else {
                                    Icon(
                                        imageVector = if (hasShaarawyAudio) Icons.Default.CheckCircle else Icons.Default.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (PostAdhanDuaHelper.hasCachedShaarawyAudio(context)) "صوت الشعراوي محفوظ ✓" else "تحميل صوت الشعراوي (MP3)")
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { postAdhanDuaPickerLauncher.launch(arrayOf("audio/*")) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("pick_post_adhan_dua_audio_btn")
                        ) {
                            Text("اختيار ملف صوتي (MP3)")
                        }
                        if (postDua.customAudioPath.isNotBlank()) {
                            OutlinedButton(
                                onClick = onClearPostAdhanDuaCustomAudio,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("clear_post_adhan_dua_audio_btn")
                            ) {
                                Text("العودة للصوت التلقائي")
                            }
                        }
                    }
                }
            }
        }

        // Optional Auto-Silent During Selected Prayer Times Card
        item {
            val autoSilent = prefs.autoSilent
            val obligatoryPrayers = remember { PrayerType.entries.filter { it.isObligatory } }
            val delayOptions = listOf(0, 5, 10)
            val durationOptions = listOf(15, 20, 30, 45)
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auto_silent_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (autoSilent.enabled) Icons.Default.VolumeOff else Icons.Default.NotificationsOff,
                                contentDescription = null,
                                tint = if (autoSilent.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "الوضع الصامت التلقائي أثناء الصلاة (اختياري)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "تحويل الهاتف تلقائياً للصامت أو الاهتزاز وقت الصلاة المحددة ثم إعادة صوت الهاتف كما كان بعد انتهائها (مع بقاء صوت الأذان يعمل).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = autoSilent.enabled,
                            onCheckedChange = { enabled ->
                                onUpdateAutoSilentEnabled(enabled)
                                if (!enabled) {
                                    isManagingPrayerSilent = false
                                }
                            },
                            modifier = Modifier.testTag("auto_silent_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    val selectedCount = autoSilent.selectedPrayers.count { it.isObligatory }
                    Text(
                        text = if (autoSilent.enabled) {
                            "الحالة: مفعّل لـ $selectedCount صلوات • ${autoSilent.silentMode.arabicLabel} لمدة ${autoSilent.durationMinutes} دقيقة"
                        } else {
                            "الحالة: معطّل (ميزة اختيارية)"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (autoSilent.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("auto_silent_summary")
                    )

                    if (autoSilent.enabled) {
                        if (autoSilent.silentMode == AutoSilentMode.SILENT && !hasDndPolicyAccess) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "لتفعيل الوضع الصامت الكامل تلقائياً، يحتاج النظام إلى إذن تعديل وضع عدم الإزعاج.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = { PrayerSilentController.openNotificationPolicySettings(context) },
                                        modifier = Modifier.testTag("grant_dnd_policy_btn")
                                    ) {
                                        Text("منح إذن الوضع الصامت")
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "نوع الصمت",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = autoSilent.silentMode == AutoSilentMode.SILENT,
                                onClick = { onUpdateAutoSilentMode(AutoSilentMode.SILENT) },
                                label = { Text(AutoSilentMode.SILENT.arabicLabel) },
                                leadingIcon = {
                                    Icon(Icons.Default.VolumeOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag("silent_mode_silent")
                            )
                            FilterChip(
                                selected = autoSilent.silentMode == AutoSilentMode.VIBRATE,
                                onClick = { onUpdateAutoSilentMode(AutoSilentMode.VIBRATE) },
                                label = { Text(AutoSilentMode.VIBRATE.arabicLabel) },
                                leadingIcon = {
                                    Icon(Icons.Default.Vibration, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag("silent_mode_vibrate")
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "الصلوات المشمولة",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            obligatoryPrayers.forEach { prayer ->
                                val isSelected = prayer in autoSilent.selectedPrayers
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onToggleAutoSilentPrayer(prayer) },
                                    label = { Text(prayer.arabicName) },
                                    modifier = Modifier.testTag("silent_prayer_chip_${prayer.id}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "توقيت بدء الصمت",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            delayOptions.forEach { delayMin ->
                                FilterChip(
                                    selected = autoSilent.delayAfterAdhanMinutes == delayMin,
                                    onClick = { onUpdateAutoSilentDelay(delayMin) },
                                    label = {
                                        Text(if (delayMin == 0) "عند الأذان مباشرة" else "بعد الأذان بـ $delayMin د")
                                    },
                                    modifier = Modifier.testTag("silent_delay_$delayMin")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "مدة الوضع الصامت قبل إعادة الصوت تلقائياً",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            durationOptions.forEach { durationMin ->
                                FilterChip(
                                    selected = autoSilent.durationMinutes == durationMin,
                                    onClick = { onUpdateAutoSilentDuration(durationMin) },
                                    label = { Text("$durationMin دقيقة") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    modifier = Modifier.testTag("silent_duration_$durationMin")
                                )
                            }
                        }
                    }

                    if (isManagingPrayerSilent) {
                        Spacer(modifier = Modifier.height(12.dp))
                        FilledTonalButton(
                            onClick = {
                                onRestoreRingerNow()
                                isManagingPrayerSilent = PrayerSilentController.isManagingSilent(context)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("restore_ringer_now_btn")
                        ) {
                            Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إعادة صوت الهاتف للوضع الطبيعي الآن")
                        }
                    }
                }
            }
        }

        // Online APK Auto-Update Checker Card
        item {
            val appUpdate = prefs.appUpdate
            val updateAvailable = appUpdate.hasAvailableUpdate(
                currentVersionCode = BuildConfig.VERSION_CODE,
                currentVersionName = BuildConfig.VERSION_NAME
            )
            val canInstallApks = remember(appUpdateDownloadState) {
                AppUpdateDownloader.canInstallPackages(context)
            }
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_update_card")
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "التحديث التلقائي من الموقع",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "الإصدار الحالي: v${BuildConfig.VERSION_NAME.removePrefix("v")} (رمز البناء ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تحديث تلقائي عند نشر إصدار جديد (v1.0 → v2.0)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "يفحص عند فتح التطبيق وكل 15 دقيقة في الخلفية ويحمّل التحديث تلقائياً.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = appUpdate.autoCheckEnabled,
                            onCheckedChange = onToggleAutoUpdateCheck,
                            modifier = Modifier.testTag("auto_update_check_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = updateSourceInput,
                        onValueChange = { updateSourceInput = it },
                        label = { Text("رابط موقع التحديث أو ملف version.json") },
                        placeholder = { Text(AppUpdateChecker.DEFAULT_MANIFEST_URL) },
                        singleLine = true,
                        trailingIcon = {
                            if (updateSourceInput.trim() != AppUpdateChecker.DEFAULT_MANIFEST_URL) {
                                IconButton(
                                    onClick = {
                                        updateSourceInput = AppUpdateChecker.DEFAULT_MANIFEST_URL
                                        onResetDefaultManifestUrl()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Restore,
                                        contentDescription = "استعادة رابط موقع التحديث الافتراضي"
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("update_manifest_url_input")
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "مربوط تلقائياً بموقع التحديث الرسمي للمطور وإصدارات GitHub (alkarim) لرصد أي تحديث جديد تلقائياً.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    FilledTonalButton(
                        onClick = {
                            updateSourceInput = AppUpdateChecker.GITHUB_ALKARIM_RELEASE_APK_URL
                            onSaveAndCheckAppUpdate(AppUpdateChecker.GITHUB_ALKARIM_RELEASE_APK_URL)
                        },
                        enabled = !isCheckingAppUpdate && appUpdateDownloadState !is AppUpdateDownloadState.Downloading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("github_alkarim_update_btn")
                    ) {
                        Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ربط وفحص تحديث GitHub (alkarim)")
                    }

                    if (!canInstallApks) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onOpenInstallPermission,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("grant_apk_install_permission_btn")
                        ) {
                            Text("تفعيل إذن تثبيت التحديثات التلقائية")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { onSaveAndCheckAppUpdate(updateSourceInput) },
                        enabled = !isCheckingAppUpdate && appUpdateDownloadState !is AppUpdateDownloadState.Downloading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("check_app_update_btn")
                    ) {
                        if (isCheckingAppUpdate) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("جاري الفحص أونلاين...")
                        } else {
                            Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("فحص وتحديث الآن")
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            val portalUrl = AppUpdateChecker.resolvePortalUrl(updateSourceInput)
                            val viewIntent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse(portalUrl)
                            ).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(viewIntent) }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_update_portal_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInBrowser,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("فتح موقع التحديث (بوابة المطور)")
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            val directIntent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse(AppUpdateChecker.GITHUB_ALKARIM_RELEASE_APK_URL)
                            ).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(directIntent) }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_github_direct_release_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تنزيل التحديث المباشر (GitHub APK)")
                    }

                    appUpdateStatusMessage?.let { statusMsg ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = statusMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (appUpdate.lastCheckedMillis > 0L) {
                        val checkedStr = remember(appUpdate.lastCheckedMillis) {
                            SimpleDateFormat("yyyy/MM/dd HH:mm", Locale("ar")).format(Date(appUpdate.lastCheckedMillis))
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "آخر فحص: $checkedStr",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (updateAvailable || appUpdateDownloadState !is AppUpdateDownloadState.Idle) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                if (appUpdate.latestVersionName.isNotBlank() && updateAvailable) {
                                    Text(
                                        text = "تحديث جديد متاح: ${appUpdate.latestVersionName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                if (appUpdate.releaseNotesAr.isNotBlank() && updateAvailable) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = appUpdate.releaseNotesAr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }

                                when (val dlState = appUpdateDownloadState) {
                                    is AppUpdateDownloadState.Downloading -> {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        val pct = if (dlState.progress >= 0f) (dlState.progress * 100).toInt() else -1
                                        Text(
                                            text = if (pct >= 0) "جاري تنزيل التحديث (${dlState.versionName})... $pct%" else "جاري تنزيل التحديث (${dlState.versionName})...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        if (dlState.progress >= 0f) {
                                            LinearProgressIndicator(
                                                progress = { dlState.progress.coerceIn(0f, 1f) },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        } else {
                                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                        }
                                    }
                                    is AppUpdateDownloadState.ReadyToInstall -> {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Button(
                                            onClick = onInstallReadyApk,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("install_ready_apk_btn")
                                        ) {
                                            Icon(Icons.Default.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("تثبيت التحديث (${dlState.versionName}) الآن")
                                        }
                                    }
                                    is AppUpdateDownloadState.NeedsInstallPermission -> {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = "اكتمل تنزيل ${dlState.versionName}. اسمح بتثبيت التطبيقات للمتابعة:",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Button(
                                            onClick = onOpenInstallPermission,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                        ) {
                                            Text("منح الإذن وتثبيت التحديث")
                                        }
                                    }
                                    is AppUpdateDownloadState.Error -> {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = dlState.messageAr,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                        if (updateAvailable) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Button(
                                                onClick = onDownloadAndInstallUpdate,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                            ) {
                                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("إعادة محاولة التنزيل والتثبيت")
                                            }
                                        }
                                    }
                                    AppUpdateDownloadState.Idle -> {
                                        if (updateAvailable) {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Button(
                                                onClick = onDownloadAndInstallUpdate,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("open_app_update_link_btn")
                                            ) {
                                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("تنزيل وتثبيت التحديث (${appUpdate.latestVersionName})")
                                            }
                                        }
                                    }
                                }

                                if (updateAvailable && AppUpdateChecker.isSafeHttpUrl(appUpdate.downloadUrl)) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    TextButton(
                                        onClick = {
                                            val viewIntent = Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse(appUpdate.downloadUrl)
                                            ).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            runCatching { context.startActivity(viewIntent) }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.OpenInBrowser,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("أو فتح الرابط في المتصفح")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Quiz & Daily Wisdom Auto-Renewal Settings Card
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_daily_knowledge_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "الاختبار اليومي وحكمة اليوم",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تجديد أسئلة «اختبر نفسك» يومياً بالنت",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "تحديث أسئلة قرآنية وحديثية جديدة كل يوم تلقائياً عند الاتصال بالإنترنت",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = prefs.dailyQuizAutoRenewEnabled,
                            onCheckedChange = onToggleDailyQuizAutoRenew,
                            modifier = Modifier.testTag("settings_daily_quiz_autorenew_switch")
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "إظهار بطاقة «حكمة اليوم» في الرئيسية",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "عرض حكمة إيمانية وتدبر يومي في الشاشة الرئيسية",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = prefs.dailyWisdomEnabled,
                            onCheckedChange = onToggleDailyWisdomEnabled,
                            modifier = Modifier.testTag("settings_daily_wisdom_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تحديث «حكمة اليوم» يومياً عند الاتصال بالنت",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "جلب حكمة قرآنية أو نبوية متجددة تلقائياً كل يوم",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = prefs.dailyWisdomAutoRenewEnabled,
                            onCheckedChange = onToggleDailyWisdomAutoRenew,
                            modifier = Modifier.testTag("settings_daily_wisdom_autorenew_switch")
                        )
                    }
                }
            }
        }

        // Privacy & Free Guarantee Card
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ميثاق الخصوصية والمجانية التامة",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "• مجاني بالكامل للأبد، خالٍ تماماً من الإعلانات أو الاشتراكات.\n" +
                            "• لا توجد أي أدوات تتبع أو تحليلات أو مشاركة بيانات مع أي جهة.\n" +
                            "• حساب المواقيت، القبلة، الأذكار، وسجل صلواتك تتم محلياً على جهازك فقط.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { showAboutSheet = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_about_btn")
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حول التطبيق وحقوق النشر (اعداد She7ata)")
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showClearDialog = true },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("clear_local_data_btn")
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("مسح كافة البيانات المحلية والملفات")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showAboutSheet) {
        AboutCopyrightSheet(onDismiss = { showAboutSheet = false })
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            icon = { Icon(Icons.Default.PrivacyTip, contentDescription = null) },
            title = { Text("مسح جميع البيانات المحلية؟") },
            text = {
                Text("سيتم حذف سجل الصلوات اليومي، عداد الأذكار والتسبيح، أصوات المؤذنين المحمّلة، وإعادة ضبط التفضيلات إلى الوضع الافتراضي.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllLocalData()
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("تأكيد المسح")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    val editIsMorning = pendingAdhkarTimeEditIsMorning
    if (editIsMorning != null) {
        val currentDhikr = prefs.dhikrTimer
        val timePickerState = rememberTimePickerState(
            initialHour = if (editIsMorning) currentDhikr.morningHour else currentDhikr.eveningHour,
            initialMinute = if (editIsMorning) currentDhikr.morningMinute else currentDhikr.eveningMinute,
            is24Hour = prefs.appearance.use24HourFormat
        )
        AlertDialog(
            onDismissRequest = { pendingAdhkarTimeEditIsMorning = null },
            icon = {
                Icon(
                    imageVector = if (editIsMorning) Icons.Default.WbSunny else Icons.Default.WbTwilight,
                    contentDescription = null
                )
            },
            title = {
                Text(
                    text = if (editIsMorning) "تحديد وقت أذكار الصباح" else "تحديد وقت أذكار المساء"
                )
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editIsMorning) {
                            onUpdateMorningAdhkarReminder(true, timePickerState.hour, timePickerState.minute)
                        } else {
                            onUpdateEveningAdhkarReminder(true, timePickerState.hour, timePickerState.minute)
                        }
                        pendingAdhkarTimeEditIsMorning = null
                    },
                    modifier = Modifier.testTag("settings_adhkar_time_confirm_btn")
                ) {
                    Text("حفظ الوقت")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingAdhkarTimeEditIsMorning = null },
                    modifier = Modifier.testTag("settings_adhkar_time_cancel_btn")
                ) {
                    Text("إلغاء")
                }
            }
        )
    }
}
