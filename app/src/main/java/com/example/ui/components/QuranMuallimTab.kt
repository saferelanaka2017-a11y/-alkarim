package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.QuranPrefs
import com.example.data.model.MuallimTeacherAudio
import com.example.data.model.QiraatCatalog
import com.example.data.model.QuranCatalog
import com.example.data.model.SurahAyahText
import com.example.service.MuallimOfflineDownloadState
import com.example.service.MuallimPlaybackState
import com.example.service.QiraatFolderSummary
import com.example.ui.theme.AmiriFontFamily
import java.util.Locale

@Composable
fun QuranMuallimTab(
    quranPrefs: QuranPrefs,
    dynamicTeachers: List<MuallimTeacherAudio>,
    isLoadingCatalog: Boolean,
    surahAyahs: List<SurahAyahText>,
    isLoadingAyahs: Boolean,
    muallimState: MuallimPlaybackState,
    offlineDownloadState: MuallimOfflineDownloadState,
    offlineCacheVersion: Int = 0,
    folderSummary: QiraatFolderSummary = QiraatFolderSummary(),
    isSurahCached: (MuallimTeacherAudio, Int) -> Boolean = { _, _ -> false },
    onLoadQiraatCatalog: (Boolean) -> Unit,
    onLoadSurahAyahs: (Int, String) -> Unit,
    onSelectRiwayah: (String) -> Unit,
    onSelectTeacher: (String) -> Unit,
    onSelectSurah: (Int) -> Unit,
    onStartSession: (MuallimTeacherAudio, Int, Int, Int, Int) -> Unit,
    onTogglePauseResume: () -> Unit,
    onStopSession: () -> Unit,
    onStepNextAyah: (MuallimTeacherAudio) -> Unit,
    onStepPrevAyah: (MuallimTeacherAudio) -> Unit,
    onUpdateControls: (Int?, Int?, Float?, Int?, Int?, Int?) -> Unit,
    onDownloadOffline: (MuallimTeacherAudio, Int) -> Unit,
    onDownloadAllQiraat: (Int) -> Unit = {},
    onDeleteOffline: (MuallimTeacherAudio, Int) -> Unit = { _, _ -> },
    onCancelOfflineDownload: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedSurah = QuranCatalog.findSurah(quranPrefs.selectedSurahNumber)
    val selectedRiwayah = QiraatCatalog.findRiwayah(quranPrefs.selectedRiwayahId)
    val availableTeachers = remember(selectedRiwayah.id, dynamicTeachers, selectedSurah.number) {
        QiraatCatalog.teachersForRiwayah(selectedRiwayah.id, dynamicTeachers, surahNumber = selectedSurah.number)
    }
    val selectedTeacher = remember(availableTeachers, quranPrefs.selectedMuallimTeacherId) {
        availableTeachers.firstOrNull { it.id == quranPrefs.selectedMuallimTeacherId }
            ?: availableTeachers.first()
    }
    val selectedTeacherSupportsSurah = selectedTeacher.supportsSurah(selectedSurah.number)
    val selectedTeacherIsCached = remember(selectedTeacher.id, selectedSurah.number, offlineCacheVersion) {
        isSurahCached(selectedTeacher, selectedSurah.number)
    }

    var startAyah by remember(selectedSurah.number) { mutableIntStateOf(1) }
    var endAyah by remember(selectedSurah.number) { mutableIntStateOf(selectedSurah.versesCount) }
    var showUsulDetails by remember { mutableStateOf(false) }
    var showSurahPicker by remember { mutableStateOf(false) }
    var showTeacherSearch by remember { mutableStateOf(false) }
    var teacherSearchQuery by remember { mutableStateOf("") }
    val filteredTeachers = remember(availableTeachers, teacherSearchQuery) {
        val norm = QuranTextFormatter.normalizeArabicForSearch(teacherSearchQuery)
        if (norm.isEmpty()) {
            availableTeachers
        } else {
            availableTeachers.filter {
                QuranTextFormatter.normalizeArabicForSearch(it.nameAr).contains(norm) ||
                    QuranTextFormatter.normalizeArabicForSearch(it.styleAr).contains(norm)
            }
        }
    }
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) {
        onLoadQiraatCatalog(false)
    }

    LaunchedEffect(selectedSurah.number, selectedRiwayah.id) {
        onLoadSurahAyahs(selectedSurah.number, selectedRiwayah.id)
    }

    // Smooth auto-scroll to active ayah across ALL Qiraat modes (ayah-by-ayah and full-surah)
    LaunchedEffect(muallimState.isActive, muallimState.currentAyah, surahAyahs.size) {
        if (muallimState.isActive &&
            muallimState.surahNumber == selectedSurah.number &&
            surahAyahs.isNotEmpty()
        ) {
            val idx = surahAyahs.indexOfFirst { it.numberInSurah == muallimState.currentAyah }
            if (idx >= 0) {
                // Header items occupy indices 0..2 (Qiraat, Studio, Ayah Header)
                val targetIndex = idx + 3
                val layoutInfo = listState.layoutInfo
                val visibleItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIndex }
                val needsScroll = visibleItem == null ||
                    visibleItem.offset < 0 ||
                    visibleItem.offset + visibleItem.size > layoutInfo.viewportEndOffset - 40
                if (needsScroll) {
                    listState.animateScrollToItem(targetIndex, scrollOffset = -20)
                }
            }
        }
    }

    val showStickySyncBar by remember(muallimState.isActive, muallimState.surahNumber, selectedSurah.number) {
        derivedStateOf {
            muallimState.isActive &&
                muallimState.surahNumber == selectedSurah.number &&
                listState.firstVisibleItemIndex >= 2
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(visible = showStickySyncBar) {
            Surface(
                color = if (muallimState.isWaitingStudentEcho) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
                tonalElevation = 4.dp,
                shadowElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("muallim_sticky_sync_bar")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (muallimState.isWaitingStudentEcho) {
                                Icons.Default.RecordVoiceOver
                            } else {
                                Icons.Default.GraphicEq
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "سورة ${muallimState.surahNameAr} • الآية ${muallimState.currentAyah} / ${selectedSurah.versesCount}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    muallimState.isWaitingStudentEcho ->
                                        "دورك الآن في الترديد (${muallimState.echoCountdownSeconds} ث)"
                                    muallimState.isPaused -> "متوقف مؤقتاً"
                                    else -> "متزامن مع الصوت • ${muallimState.teacherNameAr}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onStepPrevAyah(selectedTeacher) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "الآية السابقة")
                        }
                        IconButton(
                            onClick = onTogglePauseResume,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = if (muallimState.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = if (muallimState.isPaused) "استئناف" else "إيقاف مؤقت"
                            )
                        }
                        IconButton(
                            onClick = { onStepNextAyah(selectedTeacher) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Default.SkipNext, contentDescription = "الآية التالية")
                        }
                        IconButton(
                            onClick = onStopSession,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = "إيقاف")
                        }
                    }
                    LinearProgressIndicator(
                        progress = { muallimState.ayahProgressFraction.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("quran_muallim_list"),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
        // 1. Qira'at / Riwayat Selector Card (All 10 Qira'at)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("muallim_qiraat_card")
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "القراءات العشر والروايات (${QiraatCatalog.riwayat.size} رواية)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${selectedRiwayah.titleAr} • ${selectedRiwayah.imam.fullNameAr}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onLoadQiraatCatalog(true) },
                            enabled = !isLoadingCatalog,
                            modifier = Modifier.testTag("muallim_refresh_qiraat_btn")
                        ) {
                            if (isLoadingCatalog) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "تحديث قراء القراءات العشر من الشبكة"
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(QiraatCatalog.riwayat, key = { it.id }) { riwayah ->
                            FilterChip(
                                selected = riwayah.id == selectedRiwayah.id,
                                onClick = { onSelectRiwayah(riwayah.id) },
                                label = {
                                    Text(
                                        text = if (riwayah.supportsAyahByAyahMuallim) {
                                            "${riwayah.shortLabelAr} • آية بآية"
                                        } else {
                                            riwayah.shortLabelAr
                                        },
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                modifier = Modifier.testTag("riwayah_chip_${riwayah.id}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Expandable Usul & Tajweed Rules card for selected Riwayah
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showUsulDetails = !showUsulDetails }
                            .testTag("qiraat_usul_toggle")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.MenuBook,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "أصول ${selectedRiwayah.titleAr}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Icon(
                                    imageVector = if (showUsulDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            AnimatedVisibility(visible = showUsulDetails) {
                                Column {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "الإمام: ${selectedRiwayah.imam.fullNameAr} (${selectedRiwayah.imam.cityAr}) • الراوي: ${selectedRiwayah.rawiAr}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = selectedRiwayah.usulSummaryAr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Teacher / Qari Selector for this Riwayah
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "المعلم / القارئ لهذه الرواية (${filteredTeachers.size}/${availableTeachers.size}):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                showTeacherSearch = !showTeacherSearch
                                if (!showTeacherSearch) teacherSearchQuery = ""
                            },
                            modifier = Modifier.testTag("muallim_teacher_search_toggle")
                        ) {
                            Icon(
                                imageVector = if (showTeacherSearch) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = if (showTeacherSearch) "إغلاق بحث القراء" else "بحث عن قارئ في المعلم",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    AnimatedVisibility(visible = showTeacherSearch) {
                        OutlinedTextField(
                            value = teacherSearchQuery,
                            onValueChange = { teacherSearchQuery = it },
                            placeholder = { Text("ابحث باسم القارئ في هذه الرواية...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (teacherSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { teacherSearchQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "مسح")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .testTag("muallim_teacher_search_input")
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filteredTeachers, key = { it.id }) { teacher ->
                            val isChosen = teacher.id == selectedTeacher.id
                            val teacherCached = remember(teacher.id, selectedSurah.number, offlineCacheVersion) {
                                isSurahCached(teacher, selectedSurah.number)
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isChosen) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isChosen) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                onClick = { onSelectTeacher(teacher.id) },
                                modifier = Modifier.testTag("muallim_teacher_${teacher.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = teacher.nameAr,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isChosen) {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        if (teacherCached) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                imageVector = Icons.Default.OfflinePin,
                                                contentDescription = "محمّل أوفلاين",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = when {
                                            teacherCached -> "محفوظ في alkarim_qiraat • يعمل بدون نت"
                                            teacher.isAyahByAyah -> "معلم آية بآية مع الترديد"
                                            else -> teacher.styleAr
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (teacherCached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Dedicated System Folder Info Bar
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("muallim_folder_summary_bar")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "مجلد النظام: ${folderSummary.folderDisplayName} • ${folderSummary.audioFilesCount} ملف صوتي أوفلاين (${String.format(Locale.US, "%.1f", folderSummary.totalSizeMb)} MB)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    if (!selectedTeacherSupportsSurah && selectedTeacher.supportedSurahs.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "هذا التسجيل للقارئ يغطي ${selectedTeacher.supportedSurahs.size} سورة فقط ولا يشمل سورة ${selectedSurah.nameAr}. اختر سورة متاحة من هنا:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                val sampleSupported = remember(selectedTeacher.id) {
                                    selectedTeacher.supportedSurahs.sorted().take(12).map { QuranCatalog.findSurah(it) }
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(sampleSupported, key = { it.number }) { s ->
                                        FilterChip(
                                            selected = false,
                                            onClick = {
                                                startAyah = 1
                                                endAyah = s.versesCount
                                                onSelectSurah(s.number)
                                            },
                                            label = { Text(s.nameAr) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Mu'allim Repetition, Student Echo Pause & Range Control Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("muallim_studio_card")
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    // Surah chooser
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        onClick = { showSurahPicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("muallim_surah_picker_btn")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "سورة ${selectedSurah.nameAr} (${selectedSurah.versesCount} آية)",
                                fontFamily = AmiriFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "تغيير السورة",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Ayah range controls
                    if (selectedTeacher.isAyahByAyah) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AyahNumberStepper(
                                label = "من آية",
                                value = startAyah,
                                onDecrement = {
                                    if (startAyah > 1) {
                                        startAyah--
                                        onUpdateControls(null, null, null, null, startAyah, endAyah)
                                    }
                                },
                                onIncrement = {
                                    if (startAyah < endAyah) {
                                        startAyah++
                                        onUpdateControls(null, null, null, null, startAyah, endAyah)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            AyahNumberStepper(
                                label = "إلى آية",
                                value = endAyah,
                                onDecrement = {
                                    if (endAyah > startAyah) {
                                        endAyah--
                                        onUpdateControls(null, null, null, null, startAyah, endAyah)
                                    }
                                },
                                onIncrement = {
                                    if (endAyah < selectedSurah.versesCount) {
                                        endAyah++
                                        onUpdateControls(null, null, null, null, startAyah, endAyah)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Ayah Repeat count
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Repeat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "تكرار الآية:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf(1, 2, 3, 5, 7, 0)) { rep ->
                                FilterChip(
                                    selected = quranPrefs.muallimAyahRepeats == rep,
                                    onClick = { onUpdateControls(rep, null, null, null, null, null) },
                                    label = { Text(if (rep == 0) "مستمر ∞" else "${rep}×") },
                                    modifier = Modifier.testTag("muallim_repeat_$rep")
                                )
                            }
                        }

                        // Student Echo Pause duration
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "سكتة الترديد خلف الشيخ:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf(0, 2, 3, 5, 8)) { pauseSec ->
                                FilterChip(
                                    selected = quranPrefs.muallimPauseSeconds == pauseSec,
                                    onClick = { onUpdateControls(null, pauseSec, null, null, null, null) },
                                    label = { Text(if (pauseSec == 0) "بدون" else "$pauseSec ث") },
                                    modifier = Modifier.testTag("muallim_pause_$pauseSec")
                                )
                            }
                        }
                    }

                    // Speed control
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "السرعة:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0.75f to "0.75×", 1.0f to "1×", 1.25f to "1.25×").forEach { (spd, label) ->
                                FilterChip(
                                    selected = kotlin.math.abs(quranPrefs.muallimSpeed - spd) < 0.05f,
                                    onClick = { onUpdateControls(null, null, spd, null, null, null) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Live Teacher / Student Echo Banner when active
                    if (muallimState.isActive) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (muallimState.isWaitingStudentEcho) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("muallim_live_status_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (muallimState.isWaitingStudentEcho) {
                                        Icons.Default.RecordVoiceOver
                                    } else {
                                        Icons.Default.GraphicEq
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        muallimState.isWaitingStudentEcho ->
                                            "دورك الآن في الترديد خلف المعلم (${muallimState.echoCountdownSeconds} ث)"
                                        muallimState.isPreparing ->
                                            "جاري تحضير الآية ${muallimState.currentAyah}..."
                                        muallimState.isPaused ->
                                            "متوقف مؤقتاً عند الآية ${muallimState.currentAyah}"
                                        muallimState.isAyahByAyahMode -> {
                                            val repLabel = if (muallimState.targetAyahRepeats == 0) {
                                                "تكرار ${muallimState.currentAyahRepeat}"
                                            } else {
                                                "تكرار ${muallimState.currentAyahRepeat}/${muallimState.targetAyahRepeats}"
                                            }
                                            "تلاوة الآية ${muallimState.currentAyah} من سورة ${muallimState.surahNameAr} ($repLabel)"
                                        }
                                        else ->
                                            "تلاوة الآية ${muallimState.currentAyah} من سورة ${muallimState.surahNameAr} (${muallimState.riwayahTitleAr})"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    muallimState.errorMessage?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    // Action Buttons Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (muallimState.isActive) {
                            FilledTonalIconButton(
                                onClick = { onStepPrevAyah(selectedTeacher) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.SkipPrevious, contentDescription = "الآية السابقة")
                            }
                        }

                        Button(
                            onClick = {
                                if (muallimState.isActive) {
                                    onTogglePauseResume()
                                } else {
                                    onStartSession(selectedTeacher, selectedSurah.number, startAyah, endAyah, startAyah)
                                }
                            },
                            enabled = muallimState.isActive || selectedTeacherSupportsSurah || selectedTeacherIsCached,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("muallim_play_pause_btn")
                        ) {
                            Icon(
                                imageVector = when {
                                    muallimState.isActive && !muallimState.isPaused -> Icons.Default.Pause
                                    else -> Icons.Default.PlayArrow
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    muallimState.isActive && !muallimState.isPaused -> "إيقاف مؤقت"
                                    muallimState.isActive && muallimState.isPaused -> "استئناف التلاوة"
                                    selectedTeacherIsCached -> "تشغيل أوفلاين (بدون نت)"
                                    selectedTeacher.isAyahByAyah -> "بدء المصحف المعلم"
                                    else -> "تشغيل القراءة كاملة"
                                }
                            )
                        }

                        if (muallimState.isActive) {
                            FilledTonalIconButton(
                                onClick = { onStepNextAyah(selectedTeacher) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.SkipNext, contentDescription = "الآية التالية")
                            }
                            FilledTonalIconButton(
                                onClick = onStopSession,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("muallim_stop_btn")
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = "إنهاء الجلسة")
                            }
                        } else if (selectedTeacherIsCached) {
                            OutlinedButton(
                                onClick = { onDeleteOffline(selectedTeacher, selectedSurah.number) },
                                enabled = !offlineDownloadState.isDownloading,
                                modifier = Modifier.testTag("muallim_delete_offline_btn")
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("حذف")
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onDownloadOffline(selectedTeacher, selectedSurah.number) },
                                enabled = !offlineDownloadState.isDownloading && selectedTeacherSupportsSurah,
                                modifier = Modifier.testTag("muallim_download_offline_btn")
                            ) {
                                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("حفظ")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    FilledTonalButton(
                        onClick = { onDownloadAllQiraat(selectedSurah.number) },
                        enabled = !offlineDownloadState.isDownloading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("muallim_download_all_qiraat_btn")
                    ) {
                        Icon(Icons.Default.DownloadForOffline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تحميل سورة ${selectedSurah.nameAr} بجميع القراءات العشر المتاحة (بدون نت)")
                    }

                    if (offlineDownloadState.isDownloading || offlineDownloadState.statusMessageAr != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        if (offlineDownloadState.isDownloading) {
                            val prog = if (offlineDownloadState.totalItems > 0) {
                                offlineDownloadState.completedItems.toFloat() / offlineDownloadState.totalItems.toFloat()
                            } else 0f
                            LinearProgressIndicator(progress = { prog }, modifier = Modifier.fillMaxWidth())
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = offlineDownloadState.statusMessageAr.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(onClick = onCancelOfflineDownload) {
                                    Text("إلغاء")
                                }
                            }
                        } else {
                            Text(
                                text = offlineDownloadState.statusMessageAr.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // 3. Ayah Section Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "آيات سورة ${selectedSurah.nameAr} (اضغط على أي آية للترديد)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (isLoadingAyahs) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                }
            }
        }

        // 4. Interactive Ayahs List
        if (surahAyahs.isEmpty() && !isLoadingAyahs) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "تأكد من الاتصال بالإنترنت لتحميل نص الآيات أول مرة",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FilledTonalButton(onClick = { onLoadSurahAyahs(selectedSurah.number, selectedRiwayah.id) }) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إعادة تحميل السورة")
                        }
                    }
                }
            }
        } else {
            items(surahAyahs, key = { it.numberInSurah }) { ayah ->
                val isCurrentAyah = muallimState.isActive &&
                    muallimState.surahNumber == selectedSurah.number &&
                    muallimState.currentAyah == ayah.numberInSurah
                val isCompletedAyah = muallimState.isActive &&
                    muallimState.surahNumber == selectedSurah.number &&
                    ayah.numberInSurah in startAyah until muallimState.currentAyah
                val inRange = ayah.numberInSurah in startAyah..endAyah

                val targetCardColor = when {
                    isCurrentAyah && muallimState.isWaitingStudentEcho ->
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.94f)
                    isCurrentAyah ->
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f)
                    isCompletedAyah ->
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.36f)
                    inRange ->
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                    else ->
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                }
                val animatedCardColor by animateColorAsState(
                    targetValue = targetCardColor,
                    animationSpec = tween(durationMillis = 200),
                    label = "ayah_card_bg"
                )
                val targetBorderColor = when {
                    isCurrentAyah && muallimState.isWaitingStudentEcho -> MaterialTheme.colorScheme.tertiary
                    isCurrentAyah -> MaterialTheme.colorScheme.primary
                    isCompletedAyah -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                }
                val animatedBorderColor by animateColorAsState(
                    targetValue = targetBorderColor,
                    animationSpec = tween(durationMillis = 200),
                    label = "ayah_card_border"
                )

                val primaryColor = MaterialTheme.colorScheme.primary
                val tertiaryColor = MaterialTheme.colorScheme.tertiary
                val onSurfaceColor = MaterialTheme.colorScheme.onSurface
                val activeWordBgColor = primaryColor.copy(alpha = 0.24f)
                val passedWordBgColor = primaryColor.copy(alpha = 0.10f)
                val syncedAyahText = remember(
                    ayah.textAr,
                    ayah.numberInSurah,
                    isCurrentAyah,
                    muallimState.isPlaying,
                    muallimState.isWaitingStudentEcho,
                    muallimState.ayahProgressFraction,
                    primaryColor,
                    tertiaryColor,
                    onSurfaceColor
                ) {
                    buildSyncedAyahAnnotatedText(
                        textAr = ayah.textAr,
                        ayahNumber = ayah.numberInSurah,
                        isCurrentAyah = isCurrentAyah,
                        isPlaying = muallimState.isPlaying,
                        isWaitingEcho = muallimState.isWaitingStudentEcho,
                        progressFraction = muallimState.ayahProgressFraction,
                        activeWordTextColor = primaryColor,
                        activeWordBgColor = activeWordBgColor,
                        passedWordTextColor = onSurfaceColor,
                        passedWordBgColor = passedWordBgColor,
                        echoTextColor = tertiaryColor
                    )
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = animatedCardColor),
                    border = BorderStroke(
                        width = if (isCurrentAyah) 2.2.dp else 1.dp,
                        color = animatedBorderColor
                    ),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = if (isCurrentAyah) 4.dp else 0.dp
                    ),
                    onClick = {
                        val effectiveStart = minOf(startAyah, ayah.numberInSurah)
                        val effectiveEnd = maxOf(endAyah, ayah.numberInSurah)
                        startAyah = effectiveStart
                        endAyah = effectiveEnd
                        onStartSession(
                            selectedTeacher,
                            selectedSurah.number,
                            effectiveStart,
                            effectiveEnd,
                            ayah.numberInSurah
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("muallim_ayah_card_${ayah.numberInSurah}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        if (isCurrentAyah) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .testTag("muallim_active_ayah_badge"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (muallimState.isWaitingStudentEcho) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                muallimState.isWaitingStudentEcho -> Icons.Default.RecordVoiceOver
                                                muallimState.isPaused -> Icons.Default.Pause
                                                else -> Icons.Default.GraphicEq
                                            },
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = when {
                                                muallimState.isWaitingStudentEcho ->
                                                    "دورك في الترديد (${muallimState.echoCountdownSeconds} ث)"
                                                muallimState.isPaused -> "متوقف مؤقتاً"
                                                muallimState.isPreparing -> "تحضير التلاوة..."
                                                else -> "يتلى الآن • مزامنة مع الصوت"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }

                                val progressPct = (muallimState.ayahProgressFraction.coerceIn(0f, 1f) * 100).toInt()
                                val sideMeta = if (muallimState.isAyahByAyahMode) {
                                    val repTarget = if (muallimState.targetAyahRepeats == 0) "∞" else "${muallimState.targetAyahRepeats}"
                                    "تكرار ${muallimState.currentAyahRepeat}/$repTarget"
                                } else {
                                    "$progressPct%"
                                }
                                Text(
                                    text = sideMeta,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = when {
                                    isCurrentAyah && muallimState.isWaitingStudentEcho -> MaterialTheme.colorScheme.tertiary
                                    isCurrentAyah -> MaterialTheme.colorScheme.primary
                                    isCompletedAyah -> MaterialTheme.colorScheme.secondary
                                    else -> MaterialTheme.colorScheme.secondaryContainer
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isCompletedAyah) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "تمت تلاوتها",
                                            tint = MaterialTheme.colorScheme.onSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Text(
                                            text = "${ayah.numberInSurah}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCurrentAyah) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            }
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = syncedAyahText,
                                fontFamily = AmiriFontFamily,
                                fontSize = if (isCurrentAyah) 22.sp else 21.sp,
                                lineHeight = 38.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (isCurrentAyah) {
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { muallimState.ayahProgressFraction.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.5.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .testTag("muallim_active_ayah_progress")
                            )
                        }
                    }
                }
            }
        }
        }
    }

    if (showSurahPicker) {
        SurahIndexSheet(
            titleAr = "اختر السورة للمصحف المعلم",
            bookmarkedPages = emptySet(),
            selectedSurahNumber = selectedSurah.number,
            onSelectSurah = { surah ->
                startAyah = 1
                endAyah = surah.versesCount
                onSelectSurah(surah.number)
            },
            onJumpToPage = null,
            onDismiss = { showSurahPicker = false }
        )
    }
}

private val arabicWordRegex = Regex("\\S+")

internal fun buildSyncedAyahAnnotatedText(
    textAr: String,
    ayahNumber: Int,
    isCurrentAyah: Boolean,
    isPlaying: Boolean,
    isWaitingEcho: Boolean,
    progressFraction: Float,
    activeWordTextColor: Color,
    activeWordBgColor: Color,
    passedWordTextColor: Color,
    passedWordBgColor: Color,
    echoTextColor: Color
): AnnotatedString = buildAnnotatedString {
    if (!isCurrentAyah) {
        append("$textAr ﴿$ayahNumber﴾")
        return@buildAnnotatedString
    }

    if (isWaitingEcho) {
        withStyle(SpanStyle(color = echoTextColor, fontWeight = FontWeight.SemiBold)) {
            append("$textAr ﴿$ayahNumber﴾")
        }
        return@buildAnnotatedString
    }

    val wordMatches = arabicWordRegex.findAll(textAr).toList()
    val clampedProgress = progressFraction.coerceIn(0f, 1f)
    val shouldHighlightWords = wordMatches.isNotEmpty() && (isPlaying || clampedProgress > 0.01f)
    if (!shouldHighlightWords) {
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
            append(textAr)
        }
        append(" ")
        withStyle(SpanStyle(color = activeWordTextColor, fontWeight = FontWeight.Bold)) {
            append("﴿$ayahNumber﴾")
        }
        return@buildAnnotatedString
    }

    val activeWordIndex = if (clampedProgress <= 0f) {
        0
    } else {
        (clampedProgress * wordMatches.size).toInt().coerceIn(0, wordMatches.lastIndex)
    }

    var cursor = 0
    wordMatches.forEachIndexed { idx, match ->
        if (match.range.first > cursor) {
            append(textAr.substring(cursor, match.range.first))
        }
        val word = match.value
        when {
            idx < activeWordIndex -> {
                withStyle(SpanStyle(color = passedWordTextColor, background = passedWordBgColor)) {
                    append(word)
                }
            }
            idx == activeWordIndex -> {
                withStyle(
                    SpanStyle(
                        color = activeWordTextColor,
                        background = activeWordBgColor,
                        fontWeight = FontWeight.Bold
                    )
                ) {
                    append(word)
                }
            }
            else -> append(word)
        }
        cursor = match.range.last + 1
    }
    if (cursor < textAr.length) {
        append(textAr.substring(cursor))
    }
    append(" ")
    withStyle(SpanStyle(color = activeWordTextColor, fontWeight = FontWeight.Bold)) {
        append("﴿$ayahNumber﴾")
    }
}

@Composable
private fun AyahNumberStepper(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onDecrement, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.Remove, contentDescription = "إنقاص $label", modifier = Modifier.size(18.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$value",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onIncrement, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.Add, contentDescription = "زيادة $label", modifier = Modifier.size(18.dp))
            }
        }
    }
}
