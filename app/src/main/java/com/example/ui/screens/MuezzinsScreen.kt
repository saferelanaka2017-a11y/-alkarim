package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DownloadedMuezzinEntity
import com.example.data.local.PostAdhanDuaPreset
import com.example.data.local.PostAdhanDuaSettings
import com.example.data.model.MuezzinCatalog
import com.example.data.model.MuezzinVoice
import com.example.data.model.PrayerAlertConfig
import com.example.data.model.PrayerAlertMode
import com.example.data.model.PrayerType
import com.example.service.MuezzinPlaybackState
import com.example.service.PostAdhanDuaHelper
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MuezzinsScreen(
    selectedMuezzinId: String,
    downloadedMap: Map<String, DownloadedMuezzinEntity>,
    customAudioNames: Map<String, String>,
    alertConfigs: Map<PrayerType, PrayerAlertConfig>,
    playbackState: MuezzinPlaybackState,
    downloadProgress: Map<String, Float>,
    downloadErrors: Map<String, String>,
    onSelectMuezzin: (MuezzinVoice) -> Unit,
    onTogglePreview: (MuezzinVoice) -> Unit,
    onDownloadMuezzin: (MuezzinVoice) -> Unit,
    onDeleteDownload: (MuezzinVoice) -> Unit,
    onImportLocalAudio: (Uri) -> Unit,
    onTogglePrayerAdhan: (PrayerType, Boolean) -> Unit,
    onSelectPrayerMuezzin: (PrayerType, String?) -> Unit,
    onTestAdhanService: () -> Unit,
    onStopAdhanService: () -> Unit,
    postAdhanDua: PostAdhanDuaSettings = PostAdhanDuaSettings(),
    isDownloadingShaarawyDua: Boolean = false,
    onTogglePostAdhanDua: (Boolean) -> Unit = {},
    onSelectPostAdhanDuaPreset: (PostAdhanDuaPreset) -> Unit = {},
    onDownloadShaarawyDuaAudio: () -> Unit = {},
    onPreviewPostAdhanDua: () -> Unit = {},
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val activeVoice = MuezzinCatalog.findVoiceOrCustom(selectedMuezzinId, customAudioNames)
    var assigningPrayerType by remember { mutableStateOf<PrayerType?>(null) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let(onImportLocalAudio)
    }

    val customVoices = remember(customAudioNames, downloadedMap) {
        customAudioNames.keys
            .filter { id ->
                val entity = downloadedMap[id]
                entity != null && File(entity.localFilePath).exists()
            }
            .map { id -> MuezzinCatalog.findVoiceOrCustom(id, customAudioNames) }
    }

    val localAvailableVoices = remember(downloadedMap, customVoices) {
        val catalogLocal = MuezzinCatalog.voices.filter { voice ->
            voice.isBuiltIn || (downloadedMap[voice.id]?.let { File(it.localFilePath).exists() } == true)
        }
        catalogLocal + customVoices
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = androidx.compose.foundation.shape.CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("muezzins_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "العودة للرئيسية"
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "أصوات المؤذنين",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "اختر صوت المؤذن العام أو خصّص صوت مؤذن محلي مختلف لكل صلاة مع التحكم بتفعيل الأذان",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "المؤذن الافتراضي العام",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "${activeVoice.nameAr} — ${activeVoice.mosqueAr}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onTestAdhanService,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("test_adhan_service_btn")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تجربة منبّه الأذان")
                        }
                        OutlinedButton(
                            onClick = onStopAdhanService,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("stop_adhan_service_btn")
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("إيقاف")
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("import_local_audio_btn")
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("استيراد ملف أوديو محلي للأذان من الجهاز")
                    }
                }
            }
        }

        item {
            PerPrayerMuezzinCard(
                defaultMuezzinId = selectedMuezzinId,
                defaultVoiceName = activeVoice.nameAr,
                alertConfigs = alertConfigs,
                customAudioNames = customAudioNames,
                onTogglePrayerAdhan = onTogglePrayerAdhan,
                onPickMuezzinForPrayer = { type -> assigningPrayerType = type }
            )
        }

        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("muezzins_post_adhan_dua_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "دعاء بعد كل أذان (الشعراوي والمأثور)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (postAdhanDua.preset == PostAdhanDuaPreset.SHAARAWY) {
                                    "يدمج دعاء الشيخ الشعراوي تلقائياً بعد انتهاء الأذان."
                                } else {
                                    "تشغيل «اللهم رب هذه الدعوة التامة» تلقائياً بعد انتهاء الأذان."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = postAdhanDua.enabled,
                            onCheckedChange = onTogglePostAdhanDua,
                            modifier = Modifier.testTag("muezzins_post_adhan_dua_switch")
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PostAdhanDuaPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = postAdhanDua.preset == preset,
                                onClick = { onSelectPostAdhanDuaPreset(preset) },
                                label = { Text(preset.titleAr, style = MaterialTheme.typography.labelMedium) },
                                modifier = Modifier.testTag("muezzins_dua_preset_${preset.id}")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPreviewPostAdhanDua,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("muezzins_preview_post_adhan_dua_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (postAdhanDua.preset == PostAdhanDuaPreset.SHAARAWY) {
                                    "سماع دعاء الشعراوي"
                                } else {
                                    "سماع دعاء ما بعد الأذان"
                                },
                                maxLines = 1
                            )
                        }
                        if (postAdhanDua.preset == PostAdhanDuaPreset.SHAARAWY) {
                            OutlinedButton(
                                onClick = onDownloadShaarawyDuaAudio,
                                enabled = !isDownloadingShaarawyDua,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("muezzins_download_shaarawy_dua_btn")
                            ) {
                                Text(if (isDownloadingShaarawyDua) "جاري التحميل..." else "تحميل MP3")
                            }
                        }
                    }
                }
            }
        }

        if (customVoices.isNotEmpty()) {
            item {
                Text(
                    text = "ملفات الأوديو المحلية المستوردة (${customVoices.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(customVoices, key = { it.id }) { voice ->
                val isSelected = selectedMuezzinId == voice.id
                val isPlayingThis = playbackState.playingMuezzinId == voice.id && playbackState.isPlaying
                MuezzinCard(
                    voice = voice,
                    isSelected = isSelected,
                    isOfflineReady = true,
                    isCustomLocal = true,
                    isPlaying = isPlayingThis,
                    downloadProgress = null,
                    errorMsg = null,
                    onSelect = { onSelectMuezzin(voice) },
                    onTogglePlay = { onTogglePreview(voice) },
                    onDownload = {},
                    onDelete = { onDeleteDownload(voice) }
                )
            }
        }

        item {
            Text(
                text = "مكتبة المؤذنين والملفات المدمجة",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(MuezzinCatalog.voices, key = { it.id }) { voice ->
            val downloadedEntity = downloadedMap[voice.id]
            val isOfflineReady = voice.isBuiltIn ||
                (downloadedEntity != null && File(downloadedEntity.localFilePath).exists())
            val isSelected = selectedMuezzinId == voice.id
            val isPlayingThis = playbackState.playingMuezzinId == voice.id && playbackState.isPlaying
            val progress = downloadProgress[voice.id]
            val errorMsg = downloadErrors[voice.id]

            MuezzinCard(
                voice = voice,
                isSelected = isSelected,
                isOfflineReady = isOfflineReady,
                isCustomLocal = false,
                isPlaying = isPlayingThis,
                downloadProgress = progress,
                errorMsg = errorMsg,
                onSelect = { onSelectMuezzin(voice) },
                onTogglePlay = { onTogglePreview(voice) },
                onDownload = { onDownloadMuezzin(voice) },
                onDelete = { onDeleteDownload(voice) }
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    assigningPrayerType?.let { prayerType ->
        val currentAssignedId = alertConfigs[prayerType]?.muezzinId
        val pickerSheetState = androidx.compose.material3.rememberModalBottomSheetState(
            skipPartiallyExpanded = true
        )
        ModalBottomSheet(
            onDismissRequest = { assigningPrayerType = null },
            sheetState = pickerSheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "اختيار صوت المؤذن لصلاة ${prayerType.arabicName}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "اختر من ملفات الأوديو المخزنة محلياً أو الأصوات المدمجة",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (currentAssignedId == null) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelectPrayerMuezzin(prayerType, null)
                            assigningPrayerType = null
                        }
                        .testTag("assign_local_muezzin_default")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentAssignedId == null,
                            onClick = {
                                onSelectPrayerMuezzin(prayerType, null)
                                assigningPrayerType = null
                            }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            val resolvedDefaultLabel = if (prayerType == PrayerType.FAJR &&
                                selectedMuezzinId == MuezzinCatalog.DEFAULT_ADHAN_ID
                            ) {
                                MuezzinCatalog.findById(MuezzinCatalog.DEFAULT_FAJR_ADHAN_ID).nameAr
                            } else {
                                activeVoice.nameAr
                            }
                            Text(
                                text = "استخدام الافتراضي العام",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = resolvedDefaultLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                localAvailableVoices.forEach { voice ->
                    val selected = currentAssignedId == voice.id
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectPrayerMuezzin(prayerType, voice.id)
                                assigningPrayerType = null
                            }
                            .testTag("assign_local_muezzin_${voice.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = {
                                    onSelectPrayerMuezzin(prayerType, voice.id)
                                    assigningPrayerType = null
                                }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = if (customAudioNames.containsKey(voice.id)) {
                                    Icons.Default.AudioFile
                                } else {
                                    Icons.AutoMirrored.Filled.VolumeUp
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = voice.nameAr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${voice.mosqueAr} • ${if (voice.isBuiltIn) "مدمج" else "محفوظ محلياً"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onTogglePreview(voice) },
                                modifier = Modifier.size(44.dp)
                            ) {
                                val playing = playbackState.playingMuezzinId == voice.id && playbackState.isPlaying
                                Icon(
                                    imageVector = if (playing) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = "معاينة",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("استيراد ملف صوتي آخر من الجهاز")
                }
            }
        }
    }
}

@Composable
private fun PerPrayerMuezzinCard(
    defaultMuezzinId: String,
    defaultVoiceName: String,
    alertConfigs: Map<PrayerType, PrayerAlertConfig>,
    customAudioNames: Map<String, String>,
    onTogglePrayerAdhan: (PrayerType, Boolean) -> Unit,
    onPickMuezzinForPrayer: (PrayerType) -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("per_prayer_muezzin_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "تخصيص الأذان والمؤذن لكل صلاة",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "عيّن صوت مؤذن محلي مختلف لكل صلاة أو أوقف الأذان لها بشكل مستقل",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))

            PrayerType.entries.forEachIndexed { index, type ->
                val config = alertConfigs[type] ?: PrayerAlertConfig(type)
                val enabled = config.mode != PrayerAlertMode.OFF
                val voiceLabel = if (!config.muezzinId.isNullOrBlank()) {
                    MuezzinCatalog.findVoiceOrCustom(config.muezzinId, customAudioNames).nameAr
                } else if (type == PrayerType.FAJR && defaultMuezzinId == MuezzinCatalog.DEFAULT_ADHAN_ID) {
                    "الافتراضي (${MuezzinCatalog.findById(MuezzinCatalog.DEFAULT_FAJR_ADHAN_ID).nameAr})"
                } else {
                    "الافتراضي ($defaultVoiceName)"
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = type.arabicName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (enabled) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            },
                            modifier = Modifier
                                .clickable { onPickMuezzinForPrayer(type) }
                                .testTag("muezzin_prayer_picker_${type.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = voiceLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Switch(
                        checked = enabled,
                        onCheckedChange = { onTogglePrayerAdhan(type, it) },
                        modifier = Modifier.testTag("muezzin_prayer_switch_${type.id}")
                    )
                }

                if (index < PrayerType.entries.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
            }
        }
    }
}

@Composable
private fun MuezzinCard(
    voice: MuezzinVoice,
    isSelected: Boolean,
    isOfflineReady: Boolean,
    isCustomLocal: Boolean,
    isPlaying: Boolean,
    downloadProgress: Float?,
    errorMsg: String?,
    onSelect: () -> Unit,
    onTogglePlay: () -> Unit,
    onDownload: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.80f)
            }
        ),
        border = if (isSelected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer
                ) {
                    IconButton(
                        onClick = onTogglePlay,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("muezzin_play_${voice.id}")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "إيقاف المعاينة" else "تشغيل معاينة",
                            tint = if (isPlaying) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = voice.nameAr,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${voice.mosqueAr} • ${voice.countryAr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "${voice.styleAr} • ${voice.durationLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        if (isOfflineReady) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.OfflinePin,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = when {
                                            voice.isBuiltIn -> "مدمج"
                                            isCustomLocal -> "ملف محلي"
                                            else -> "بدون نت"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (downloadProgress != null) {
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { downloadProgress },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "جاري التحميل للاستماع بدون إنترنت (${(downloadProgress * 100).toInt()}%)...",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (errorMsg != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMsg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSelected) {
                    OutlinedButton(
                        onClick = onSelect,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("muezzin_selected_${voice.id}")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("الافتراضي المختار")
                    }
                } else {
                    Button(
                        onClick = onSelect,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("muezzin_select_${voice.id}")
                    ) {
                        Text("اعتماد كافتراضي")
                    }
                }

                if (!voice.isBuiltIn) {
                    if (!isOfflineReady && !isCustomLocal && downloadProgress == null) {
                        OutlinedButton(
                            onClick = onDownload,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("muezzin_download_${voice.id}")
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تحميل (${voice.sizeEstimateLabel})")
                        }
                    } else if (isOfflineReady) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("muezzin_delete_${voice.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "حذف الملف المحلي",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}
