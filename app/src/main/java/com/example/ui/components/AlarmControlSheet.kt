package com.example.ui.components

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RingVolume
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alarm.PrayerAlarmScheduler
import com.example.data.local.AlarmVolumeSettings
import com.example.service.AdhanPlaybackService
import com.example.service.AlarmVolumeController
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmControlSheet(
    alarmVolume: AlarmVolumeSettings,
    onToggleBoostEnabled: (Boolean) -> Unit,
    onUpdateVolumePercent: (Int) -> Unit,
    onUpdateLoudnessGainMb: (Int) -> Unit,
    onMaximizeVolumeNow: () -> Unit,
    onTestAdhanService: () -> Unit,
    onStopAdhanService: () -> Unit,
    onOpenMuezzins: () -> Unit,
    onDismiss: () -> Unit,
    onUpdateMusicVolumePercent: (Int) -> Unit = {},
    onUpdateRingVolumePercent: (Int) -> Unit = {},
    onToggleHardwareKeysSyncAll: (Boolean) -> Unit = { AlarmVolumeController.syncVolumeKeyBehavior(it) },
    onOpenPermissionsWizard: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val liveAlarmPercent by AlarmVolumeController.liveAlarmVolumePercent.collectAsStateWithLifecycle()
    val liveMusicPercent by AlarmVolumeController.liveMusicVolumePercent.collectAsStateWithLifecycle()
    val liveRingPercent by AlarmVolumeController.liveRingVolumePercent.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        AlarmVolumeController.readAllStreamsPercent(context)
    }

    var isDraggingAlarm by remember { mutableStateOf(false) }
    var alarmSliderValue by remember { mutableFloatStateOf(liveAlarmPercent.toFloat()) }
    LaunchedEffect(liveAlarmPercent) {
        if (!isDraggingAlarm) alarmSliderValue = liveAlarmPercent.toFloat()
    }

    var isDraggingMusic by remember { mutableStateOf(false) }
    var musicSliderValue by remember { mutableFloatStateOf(liveMusicPercent.toFloat()) }
    LaunchedEffect(liveMusicPercent) {
        if (!isDraggingMusic) musicSliderValue = liveMusicPercent.toFloat()
    }

    var isDraggingRing by remember { mutableStateOf(false) }
    var ringSliderValue by remember { mutableFloatStateOf(liveRingPercent.toFloat()) }
    LaunchedEffect(liveRingPercent) {
        if (!isDraggingRing) ringSliderValue = liveRingPercent.toFloat()
    }

    var hasExactAlarms by remember { mutableStateOf(PrayerAlarmScheduler.canScheduleExactAlarms(context)) }
    var hasFullScreenIntent by remember { mutableStateOf(AdhanPlaybackService.canUseFullScreenIntent(context)) }
    var notificationsEnabled by remember {
        mutableStateOf(
            runCatching { NotificationManagerCompat.from(context).areNotificationsEnabled() }.getOrDefault(true)
        )
    }
    var hasDndPolicyAccess by remember {
        mutableStateOf(checkDndPolicyAccess(context))
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                AlarmVolumeController.readAllStreamsPercent(context)
                hasExactAlarms = PrayerAlarmScheduler.canScheduleExactAlarms(context)
                hasFullScreenIntent = AdhanPlaybackService.canUseFullScreenIntent(context)
                notificationsEnabled = runCatching {
                    NotificationManagerCompat.from(context).areNotificationsEnabled()
                }.getOrDefault(true)
                hasDndPolicyAccess = checkDndPolicyAccess(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp)
                .testTag("alarm_control_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Alarm,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(9.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "التحكم في الصوت والأذان والأذونات",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "تعلية وخفض صوت المنبه والموسيقى والرنة والإشعارات معاً",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("alarm_sheet_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "إغلاق نافذة الصوت والأذان"
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تفعيل مضخّم الصوت (Loudness Boost)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (alarmVolume.boostEnabled) {
                                    "مفعّل: تضخيم إضافي للأذان والقرآن والأذكار (${alarmVolume.volumePercent}%)"
                                } else {
                                    "معطّل: تحكم مباشر في مستويات الصوت"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = alarmVolume.boostEnabled,
                            onCheckedChange = onToggleBoostEnabled,
                            modifier = Modifier.testTag("alarm_boost_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ربط أزرار الصوت (الموسيقى والرنة والمنبه) معاً",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "تعلية وخفض الثلاث قنوات بأزرار الصوت الجانبية للهاتف",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = alarmVolume.hardwareKeysSyncAllStreams,
                            onCheckedChange = onToggleHardwareKeysSyncAll,
                            modifier = Modifier.testTag("alarm_hardware_sync_switch")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // 1. Alarm & Adhan stream (STREAM_ALARM) — keeps original testTags
                    StreamVolumeRow(
                        icon = Icons.Default.Alarm,
                        title = "صوت المنبه والأذان",
                        percent = alarmSliderValue.roundToInt(),
                        sliderValue = alarmSliderValue,
                        lowerTag = "alarm_sheet_lower_btn",
                        sliderTag = "alarm_volume_slider",
                        raiseTag = "alarm_sheet_raise_btn",
                        badgeTag = "alarm_volume_percent_text",
                        lowerDesc = "خفض صوت المنبه والأذان",
                        raiseDesc = "تعلية صوت المنبه والأذان",
                        onStepDown = {
                            val next = AlarmVolumeController.adjustAlarmStreamStep(
                                context = context,
                                raise = false,
                                showSystemUi = false
                            )
                            alarmSliderValue = next.toFloat()
                            onUpdateVolumePercent(next)
                        },
                        onStepUp = {
                            val next = AlarmVolumeController.adjustAlarmStreamStep(
                                context = context,
                                raise = true,
                                showSystemUi = false
                            )
                            alarmSliderValue = next.toFloat()
                            onUpdateVolumePercent(next)
                        },
                        onSliderChange = { next ->
                            isDraggingAlarm = true
                            alarmSliderValue = next
                            AlarmVolumeController.applyAlarmStreamVolume(
                                context = context,
                                volumePercent = next.roundToInt(),
                                showSystemUi = false
                            )
                        },
                        onSliderFinished = {
                            isDraggingAlarm = false
                            onUpdateVolumePercent(alarmSliderValue.roundToInt())
                        }
                    )

                    // 2. Music / Media stream (STREAM_MUSIC)
                    StreamVolumeRow(
                        icon = Icons.Default.MusicNote,
                        title = "صوت الموسيقى والوسائط",
                        percent = musicSliderValue.roundToInt(),
                        sliderValue = musicSliderValue,
                        lowerTag = "music_lower_btn",
                        sliderTag = "music_volume_slider",
                        raiseTag = "music_raise_btn",
                        badgeTag = "music_volume_percent_text",
                        lowerDesc = "خفض صوت الموسيقى والوسائط",
                        raiseDesc = "تعلية صوت الموسيقى والوسائط",
                        onStepDown = {
                            val next = AlarmVolumeController.adjustStreamStep(
                                context = context,
                                streamType = AudioManager.STREAM_MUSIC,
                                raise = false,
                                showSystemUi = false
                            )
                            musicSliderValue = next.toFloat()
                            onUpdateMusicVolumePercent(next)
                        },
                        onStepUp = {
                            val next = AlarmVolumeController.adjustStreamStep(
                                context = context,
                                streamType = AudioManager.STREAM_MUSIC,
                                raise = true,
                                showSystemUi = false
                            )
                            musicSliderValue = next.toFloat()
                            onUpdateMusicVolumePercent(next)
                        },
                        onSliderChange = { next ->
                            isDraggingMusic = true
                            musicSliderValue = next
                            AlarmVolumeController.applyStreamVolume(
                                context = context,
                                streamType = AudioManager.STREAM_MUSIC,
                                volumePercent = next.roundToInt(),
                                showSystemUi = false
                            )
                        },
                        onSliderFinished = {
                            isDraggingMusic = false
                            onUpdateMusicVolumePercent(musicSliderValue.roundToInt())
                        }
                    )

                    // 3. Ringtone & Notifications stream (STREAM_RING + STREAM_NOTIFICATION)
                    StreamVolumeRow(
                        icon = Icons.Default.RingVolume,
                        title = "صوت الرنة والإشعارات",
                        percent = ringSliderValue.roundToInt(),
                        sliderValue = ringSliderValue,
                        lowerTag = "ring_lower_btn",
                        sliderTag = "ring_volume_slider",
                        raiseTag = "ring_raise_btn",
                        badgeTag = "ring_volume_percent_text",
                        lowerDesc = "خفض صوت الرنة والإشعارات",
                        raiseDesc = "تعلية صوت الرنة والإشعارات",
                        onStepDown = {
                            val next = AlarmVolumeController.adjustStreamStep(
                                context = context,
                                streamType = AudioManager.STREAM_RING,
                                raise = false,
                                showSystemUi = false
                            )
                            ringSliderValue = next.toFloat()
                            onUpdateRingVolumePercent(next)
                        },
                        onStepUp = {
                            val next = AlarmVolumeController.adjustStreamStep(
                                context = context,
                                streamType = AudioManager.STREAM_RING,
                                raise = true,
                                showSystemUi = false
                            )
                            ringSliderValue = next.toFloat()
                            onUpdateRingVolumePercent(next)
                        },
                        onSliderChange = { next ->
                            isDraggingRing = true
                            ringSliderValue = next
                            AlarmVolumeController.applyStreamVolume(
                                context = context,
                                streamType = AudioManager.STREAM_RING,
                                volumePercent = next.roundToInt(),
                                showSystemUi = false
                            )
                        },
                        onSliderFinished = {
                            isDraggingRing = false
                            onUpdateRingVolumePercent(ringSliderValue.roundToInt())
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "التضخيم:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        listOf(
                            600 to "عادي",
                            900 to "مرتفع",
                            1400 to "أقصى حد"
                        ).forEach { (gainMb, label) ->
                            FilterChip(
                                selected = alarmVolume.loudnessGainMb == gainMb,
                                onClick = { onUpdateLoudnessGainMb(gainMb) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("alarm_gain_$gainMb")
                            )
                        }
                    }

                    Button(
                        onClick = {
                            alarmSliderValue = 100f
                            musicSliderValue = 100f
                            ringSliderValue = 100f
                            onMaximizeVolumeNow()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("alarm_max_boost_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("رفع صوت المنبه والموسيقى والرنة 100% الآن")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onTestAdhanService,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("alarm_sheet_test_adhan_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تجربة المنبه")
                }

                OutlinedButton(
                    onClick = onStopAdhanService,
                    modifier = Modifier.testTag("alarm_sheet_stop_adhan_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Stop,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("إيقاف")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { AlarmVolumeController.showSystemVolumePanel(context) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_system_volume_panel_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("شريط صوت النظام")
                }

                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_SOUND_SETTINGS).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_sound_settings_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("إعدادات الصوت")
                }
            }

            // Permissions & Adhan delivery readiness card (always visible so user can inspect or grant anytime)
            val allGranted = hasExactAlarms && hasFullScreenIntent && notificationsEnabled && hasDndPolicyAccess
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (allGranted) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("alarm_permissions_card")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (allGranted) Icons.Default.CheckCircle else Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = if (allGranted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (allGranted) {
                                "أذونات الصوت والأذان والإشعارات مفعّلة بالكامل ✓"
                            } else {
                                "أذونات الأذان والإشعارات وصوت الرنة:"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    PermissionStatusRow(
                        label = "الإشعارات",
                        granted = notificationsEnabled,
                        actionText = "تفعيل الإشعارات",
                        onAction = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }
                        }
                    )

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        PermissionStatusRow(
                            label = "المنبهات الدقيقة للأذان",
                            granted = hasExactAlarms,
                            actionText = "تفعيل المنبه الدقيق",
                            onAction = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }
                            }
                        )
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        PermissionStatusRow(
                            label = "الظهور على شاشة القفل",
                            granted = hasFullScreenIntent,
                            actionText = "السماح بالظهور",
                            onAction = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }
                            }
                        )
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        PermissionStatusRow(
                            label = "التحكم في الرنة وعدم الإزعاج",
                            granted = hasDndPolicyAccess,
                            actionText = "سماح عدم الإزعاج",
                            onAction = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }
                            }
                        )
                    }

                    if (onOpenPermissionsWizard != null) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenPermissionsWizard()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("alarm_open_permissions_wizard_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhoneAndroid,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("معالج فحص وتفعيل جميع الأذونات")
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onOpenMuezzins()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("alarm_sheet_muezzins_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("اختيار صوت المؤذن لكل صلاة")
            }
        }
    }
}

@Composable
private fun StreamVolumeRow(
    icon: ImageVector,
    title: String,
    percent: Int,
    sliderValue: Float,
    lowerTag: String,
    sliderTag: String,
    raiseTag: String,
    badgeTag: String,
    lowerDesc: String,
    raiseDesc: String,
    onStepDown: () -> Unit,
    onStepUp: () -> Unit,
    onSliderChange: (Float) -> Unit,
    onSliderFinished: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary
            ) {
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .padding(horizontal = 9.dp, vertical = 2.dp)
                        .testTag(badgeTag)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = onStepDown,
                modifier = Modifier
                    .size(48.dp)
                    .testTag(lowerTag)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeDown,
                    contentDescription = lowerDesc
                )
            }

            Slider(
                value = sliderValue,
                onValueChange = onSliderChange,
                onValueChangeFinished = onSliderFinished,
                valueRange = 0f..100f,
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .testTag(sliderTag)
            )

            IconButton(
                onClick = onStepUp,
                modifier = Modifier
                    .size(48.dp)
                    .testTag(raiseTag)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = raiseDesc
                )
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(
    label: String,
    granted: Boolean,
    actionText: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                contentDescription = null,
                tint = if (granted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (granted) "$label: مفعّل" else "$label: غير مفعّل",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        if (!granted) {
            OutlinedButton(onClick = onAction) {
                Text(actionText, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

private fun checkDndPolicyAccess(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return true
    return runCatching { nm.isNotificationPolicyAccessGranted }.getOrDefault(false)
}
