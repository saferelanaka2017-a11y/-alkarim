package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MuezzinCatalog
import com.example.data.model.MuezzinVoice
import com.example.data.model.PrayerAlertConfig
import com.example.data.model.PrayerAlertMode

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PrayerAlertSheet(
    config: PrayerAlertConfig,
    selectedDefaultMuezzinId: String,
    downloadedIds: Set<String>,
    customAudioNames: Map<String, String>,
    onPreviewVoice: ((MuezzinVoice) -> Unit)? = null,
    preReminderVoiceEnabled: Boolean = true,
    onTogglePreReminderVoice: (Boolean) -> Unit = {},
    preReminderSoundPack: com.example.service.PrePrayerSoundPack = com.example.service.PrePrayerSoundPack.CLEAR_VOICE_V2,
    onSelectPreReminderSoundPack: (com.example.service.PrePrayerSoundPack) -> Unit = {},
    onPreviewEgyptianPreReminder: (String, Int) -> Unit = { _, _ -> },
    fajrWakeupReminderEnabled: Boolean = false,
    onToggleFajrWakeupReminder: (Boolean) -> Unit = {},
    onSave: (PrayerAlertMode, Int, String?) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMode by remember(config) { mutableStateOf(config.mode) }
    var lastActiveMode by remember(config) {
        mutableStateOf(
            if (config.mode == PrayerAlertMode.OFF) PrayerAlertMode.FULL_ADHAN else config.mode
        )
    }
    var preReminderMin by remember(config) { mutableIntStateOf(config.preReminderMinutes) }
    var selectedMuezzinId by remember(config) { mutableStateOf(config.muezzinId) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val preReminderOptions = listOf(0, 5, 10, 15, 20, 30)
    val defaultVoice = remember(selectedDefaultMuezzinId, customAudioNames) {
        MuezzinCatalog.findVoiceOrCustom(selectedDefaultMuezzinId, customAudioNames)
    }
    val localVoices = remember(downloadedIds, customAudioNames) {
        val catalogLocal = MuezzinCatalog.voices.filter { it.isBuiltIn || downloadedIds.contains(it.id) }
        val customLocal = customAudioNames.keys
            .filter { downloadedIds.contains(it) }
            .map { id -> MuezzinCatalog.findVoiceOrCustom(id, customAudioNames) }
        catalogLocal + customLocal
    }
    val isEnabled = selectedMode != PrayerAlertMode.OFF

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "تخصيص تنبيه ${config.prayerType.arabicName}",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Prominent ON/OFF toggle for this prayer individually
            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (isEnabled) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "تفعيل الأذان لـ ${config.prayerType.arabicName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isEnabled) "الأذان والتنبيه مفعّلان لهذه الصلاة" else "الأذان معطّل لهذه الصلاة حالياً",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = { enabled ->
                            selectedMode = if (enabled) lastActiveMode else PrayerAlertMode.OFF
                        },
                        modifier = Modifier.testTag("prayer_enable_switch")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "نوع التنبيه عند دخول الوقت",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PrayerAlertMode.entries.forEach { mode ->
                    val isSelected = selectedMode == mode
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedMode = mode
                                if (mode != PrayerAlertMode.OFF) {
                                    lastActiveMode = mode
                                }
                            }
                            .testTag("alert_mode_${mode.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    selectedMode = mode
                                    if (mode != PrayerAlertMode.OFF) {
                                        lastActiveMode = mode
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = when (mode) {
                                    PrayerAlertMode.FULL_ADHAN -> Icons.AutoMirrored.Filled.VolumeUp
                                    PrayerAlertMode.SHORT_TAKBIR -> Icons.Default.NotificationsActive
                                    PrayerAlertMode.SILENT_NOTIFICATION -> Icons.Default.NotificationsActive
                                    PrayerAlertMode.OFF -> Icons.Default.NotificationsOff
                                },
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = mode.arabicName,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (isEnabled) {
                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "صوت المؤذن لهذه الصلاة (ملفات محلية)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "اختر صوتاً خاصاً لـ ${config.prayerType.arabicName} من الأصوات المدمجة أو المحفوظة محلياً",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val isDefaultSelected = selectedMuezzinId == null
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (isDefaultSelected) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedMuezzinId = null }
                            .testTag("sheet_muezzin_default")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isDefaultSelected,
                                onClick = { selectedMuezzinId = null }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "الافتراضي العام للتطبيق",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = defaultVoice.nameAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    localVoices.forEach { voice ->
                        val isVoiceSelected = selectedMuezzinId == voice.id
                        val isCustom = customAudioNames.containsKey(voice.id)
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (isVoiceSelected) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedMuezzinId = voice.id }
                                .testTag("sheet_muezzin_${voice.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isVoiceSelected,
                                    onClick = { selectedMuezzinId = voice.id }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = if (isCustom) Icons.Default.AudioFile else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = null,
                                    tint = if (isVoiceSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = voice.nameAr,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${voice.mosqueAr} • ${if (voice.isBuiltIn) "مدمج" else "محفوظ محلياً"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (onPreviewVoice != null) {
                                    IconButton(
                                        onClick = { onPreviewVoice(voice) },
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "معاينة ${voice.nameAr}",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                } else if (isVoiceSelected) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "تذكير مسبق قبل الأذان",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                preReminderOptions.forEach { minutes ->
                    FilterChip(
                        selected = preReminderMin == minutes,
                        onClick = { preReminderMin = minutes },
                        label = {
                            Text(
                                text = if (minutes == 0) "بدون تذكير" else "قبل $minutes د"
                            )
                        },
                        modifier = Modifier.testTag("pre_reminder_chip_$minutes")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Custom minutes stepper (0..60 minutes)
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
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
                        text = "وقت مخصص لـ ${config.prayerType.arabicName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (preReminderMin > 0) preReminderMin-- },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("sheet_pre_reminder_minus")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "إنقاص دقيقة"
                            )
                        }
                        Text(
                            text = if (preReminderMin == 0) "متوقف" else "قبل $preReminderMin د",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (preReminderMin > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                        IconButton(
                            onClick = { if (preReminderMin < 60) preReminderMin++ },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("sheet_pre_reminder_plus")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "زيادة دقيقة"
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "منبه «اقتربت صلاة ${config.prayerType.arabicName}» (صوت مخصص)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (preReminderMin > 0) {
                                    com.example.service.PrePrayerVoiceHelper.buildEgyptianReminderPhrase(
                                        config.prayerType.arabicName,
                                        preReminderMin
                                    )
                                } else {
                                    "اختر مدة التذكير أعلاه لتفعيل التنبيه الصوتي المخصص قبل أذان ${config.prayerType.arabicName}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = preReminderVoiceEnabled,
                            onCheckedChange = onTogglePreReminderVoice,
                            modifier = Modifier.testTag("pre_reminder_voice_switch")
                        )
                    }
                    if (preReminderVoiceEnabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            com.example.service.PrePrayerSoundPack.entries.forEach { pack ->
                                FilterChip(
                                    selected = preReminderSoundPack == pack,
                                    onClick = { onSelectPreReminderSoundPack(pack) },
                                    label = { Text(pack.arabicShortLabel) },
                                    modifier = Modifier.testTag("sheet_pre_sound_pack_${pack.id}")
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    androidx.compose.material3.OutlinedButton(
                        onClick = {
                            onPreviewEgyptianPreReminder(
                                config.prayerType.arabicName,
                                if (preReminderMin > 0) preReminderMin else 10
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("preview_pre_prayer_voice_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تجربة: اقتربت صلاة ${config.prayerType.arabicName}")
                    }
                }
            }

            if (config.prayerType == com.example.data.model.PrayerType.FAJR) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (fajrWakeupReminderEnabled) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تذكير استيقاظ خاص قبل الفجر بـ 30 دقيقة (اختياري)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "إشعار إضافي قبل أذان الفجر بنصف ساعة للمساعدة على الاستيقاظ.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = fajrWakeupReminderEnabled,
                            onCheckedChange = onToggleFajrWakeupReminder,
                            modifier = Modifier.testTag("sheet_fajr_wakeup_30_switch")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    onSave(selectedMode, preReminderMin, selectedMuezzinId)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_prayer_alert_button")
            ) {
                Text("حفظ إعدادات التنبيه")
            }
        }
    }
}
