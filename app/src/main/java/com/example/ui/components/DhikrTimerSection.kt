package com.example.ui.components

import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationManagerCompat
import com.example.alarm.DhikrReminderScheduler
import com.example.alarm.PrayerAlarmScheduler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DhikrTimerSettings
import com.example.domain.PrayerTimesCalculator
import com.example.service.DhikrVoiceProfile
import com.example.service.DhikrVoiceState
import com.example.ui.theme.AmiriFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DhikrTimerSection(
    settings: DhikrTimerSettings,
    remainingMillis: Long,
    dhikrVoiceState: DhikrVoiceState,
    onTogglePeriodic: (Boolean) -> Unit,
    onUpdatePhrase: (String) -> Unit,
    onUpdateInterval: (Int) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleVoice: (Boolean) -> Unit,
    onUpdateVoiceProfile: (DhikrVoiceProfile) -> Unit,
    onImportCustomVoice: (Uri) -> Unit,
    onClearCustomVoice: () -> Unit,
    onToggleSpeakDhikr: (String, String?, Boolean) -> Unit,
    onToggleQuietNight: (Boolean) -> Unit,
    onUpdateMorningReminder: (Boolean, Int, Int) -> Unit,
    onUpdateEveningReminder: (Boolean, Int, Int) -> Unit,
    onTestDhikrNotification: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var customPhraseDraft by remember(settings.phrase) { mutableStateOf(settings.phrase) }
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportCustomVoice(uri)
        }
    }

    val presetPhrases = listOf(
        "اللهم صلِّ على سيدنا محمد",
        "اللهم صلِّ وسلم على نبينا محمد",
        "سبحان الله وبحمده، سبحان الله العظيم",
        "أستغفر الله العظيم وأتوب إليه",
        "لا إله إلا الله وحده لا شريك له",
        "لا حول ولا قوة إلا بالله"
    )
    val intervalOptions = listOf(
        15 to "كل 15 د",
        30 to "كل 30 د",
        60 to "كل ساعة",
        120 to "كل ساعتين",
        180 to "كل 3 ساعات"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Periodic Dhikr Timer Card
        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = if (settings.periodicEnabled) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                } else {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)
                }
            ),
            border = BorderStroke(
                1.2.dp,
                if (settings.periodicEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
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
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "مؤقت الذكر الدوري",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "تذكير مستمر بالصلاة على النبي ﷺ والذكر",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = settings.periodicEnabled,
                        onCheckedChange = onTogglePeriodic,
                        modifier = Modifier.testTag("dhikr_timer_switch")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = settings.phrase,
                            fontFamily = AmiriFontFamily,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (settings.periodicEnabled && remainingMillis > 0L) {
                                "التذكير القادم خلال ${PrayerTimesCalculator.formatCountdown(remainingMillis)}"
                            } else if (settings.periodicEnabled) {
                                "مجدول كل ${settings.intervalMinutes} دقيقة"
                            } else {
                                "المؤقت متوقف — فعّله للبدء بالتذكير"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (settings.periodicEnabled &&
                            DhikrReminderScheduler.isDeferredByQuietNight(
                                nowMillis = System.currentTimeMillis(),
                                intervalMinutes = settings.intervalMinutes,
                                quietNightEnabled = settings.quietNightEnabled
                            )
                        ) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "ملاحظة: وضع النوم الهادئ مفعل (11 م – 5 ص) فيُرحّل التذكير للفجر ما لم توقفه بالأسفل",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                textAlign = TextAlign.Center
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = when {
                                    settings.customVoiceName.isNotBlank() ->
                                        "الصوت المعتمد: ${settings.customVoiceName}"
                                    settings.voiceProfile == DhikrVoiceProfile.BUILTIN_SALAWAT ->
                                        "الصوت الافتراضي: تلاوة مدمجة (اللهم صلِّ وسلم على نبينا محمد)"
                                    settings.voiceProfile == DhikrVoiceProfile.EGYPTIAN_MALE ->
                                        "طابع الصوت: ${settings.voiceProfile.arabicTitle} (ar-EG)"
                                    else ->
                                        "طابع الصوت: ${settings.voiceProfile.arabicTitle}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val isPlayingHero = dhikrVoiceState.isSpeaking && dhikrVoiceState.activeTag == "salawat_hero"
                Button(
                    onClick = {
                        onToggleSpeakDhikr(
                            settings.phrase.ifBlank { "اللهم صلِّ على سيدنا محمد" },
                            "salawat_hero",
                            true
                        )
                    },
                    colors = if (isPlayingHero) {
                        ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("play_salawat_voice_btn")
                ) {
                    Icon(
                        imageVector = if (isPlayingHero) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isPlayingHero) "إيقاف قراءة الذكر" else "استماع للذكر بالصوت الآن")
                }

                if (dhikrVoiceState.statusMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = dhikrVoiceState.statusMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (dhikrVoiceState.needsArabicVoiceInstall && settings.voiceProfile != DhikrVoiceProfile.BUILTIN_SALAWAT) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FilledTonalButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("install_arabic_tts_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تنزيل حزمة الصوت المصري (ar-EG)")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = onTestDhikrNotification,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("test_dhikr_notif_btn")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تجربة إشعار وتنبيه الذكر")
                }

                val hasExactAlarms = PrayerAlarmScheduler.canScheduleExactAlarms(context)
                val notificationsEnabled = runCatching {
                    NotificationManagerCompat.from(context).areNotificationsEnabled()
                }.getOrDefault(true)
                if (!hasExactAlarms || !notificationsEnabled) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "لعمل صوت الأذكار المؤقتة بتوقيتها الدقيق يرجى تفعيل الأذونات:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            if (!hasExactAlarms && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                                    data = Uri.parse("package:${context.packageName}")
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("تفعيل المنبهات الدقيقة للأذكار")
                                }
                            }
                            if (!notificationsEnabled) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("تفعيل الإشعارات للتطبيق")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Phrase Selection & Custom Input
        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "صيغة الذكر",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presetPhrases.forEach { preset ->
                        FilterChip(
                            selected = settings.phrase == preset,
                            onClick = {
                                customPhraseDraft = preset
                                onUpdatePhrase(preset)
                            },
                            label = { Text(preset) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customPhraseDraft,
                        onValueChange = { customPhraseDraft = it },
                        label = { Text("أو اكتب ذكراً مخصصاً") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_dhikr_phrase_input")
                    )
                    Button(
                        onClick = {
                            val clean = customPhraseDraft.trim()
                            if (clean.isNotEmpty()) {
                                onUpdatePhrase(clean)
                            }
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("apply_custom_dhikr_btn")
                    ) {
                        Text("اعتماد")
                    }
                }
            }
        }

        // Interval & Sound/Night Options
        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "تكرار التذكير",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    intervalOptions.forEach { (minutes, label) ->
                        FilterChip(
                            selected = settings.intervalMinutes == minutes,
                            onClick = { onUpdateInterval(minutes) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("dhikr_interval_$minutes")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Default.RecordVoiceOver,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("نطق الذكر بالصوت تلقائياً", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "قراءة «اللهم صلِّ على سيدنا محمد» صوتياً مع التذكير",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = settings.voiceAnnouncementEnabled,
                        onCheckedChange = onToggleVoice,
                        modifier = Modifier.testTag("dhikr_voice_switch")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "طابع الصوت والنبرة",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DhikrVoiceProfile.entries.forEach { profile ->
                        FilterChip(
                            selected = settings.voiceProfile == profile,
                            onClick = { onUpdateVoiceProfile(profile) },
                            label = { Text(profile.arabicTitle) },
                            modifier = Modifier.testTag("voice_profile_${profile.id}")
                        )
                    }
                }
                Text(
                    text = settings.voiceProfile.subtitleAr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("import_dhikr_audio_btn")
                    ) {
                        Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (settings.customVoiceName.isNotBlank()) {
                                "تغيير: ${settings.customVoiceName}"
                            } else {
                                "اختيار مقطع صوتي مخصص من الجهاز"
                            },
                            maxLines = 1
                        )
                    }
                    if (settings.customVoiceFilePath.isNotBlank()) {
                        IconButton(
                            onClick = onClearCustomVoice,
                            modifier = Modifier.testTag("clear_dhikr_audio_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "حذف المقطع الصوتي المخصص",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("تنبيه بصوت رنّة هادئة", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(
                        checked = settings.soundEnabled,
                        onCheckedChange = onToggleSound
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Bedtime, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("إيقاف مؤقت أثناء النوم", style = MaterialTheme.typography.bodyMedium)
                            Text("من 11:00 مساءً حتى 05:00 فجراً", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Switch(
                        checked = settings.quietNightEnabled,
                        onCheckedChange = onToggleQuietNight
                    )
                }
            }
        }

        // Daily Morning & Evening Adhkar Scheduled Alarms
        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "مواعيد أذكار الصباح والمساء",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Morning Adhkar Time Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.WbSunny, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("أذكار الصباح", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = PrayerTimesCalculator.formatHourMinute(settings.morningHour, settings.morningMinute, false),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m -> onUpdateMorningReminder(true, h, m) },
                                settings.morningHour,
                                settings.morningMinute,
                                false
                            ).show()
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("الوقت")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = settings.morningReminderEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateMorningReminder(enabled, settings.morningHour, settings.morningMinute)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Evening Adhkar Time Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.WbTwilight, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("أذكار المساء", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = PrayerTimesCalculator.formatHourMinute(settings.eveningHour, settings.eveningMinute, false),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m -> onUpdateEveningReminder(true, h, m) },
                                settings.eveningHour,
                                settings.eveningMinute,
                                false
                            ).show()
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("الوقت")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = settings.eveningReminderEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateEveningReminder(enabled, settings.eveningHour, settings.eveningMinute)
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}
