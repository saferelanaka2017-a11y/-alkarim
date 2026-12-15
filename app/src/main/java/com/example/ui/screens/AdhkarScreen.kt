package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AdhkarRepository
import com.example.data.local.DailyTasbihLogEntity
import com.example.data.local.DhikrCategory
import com.example.data.local.DhikrEntity
import com.example.data.local.DhikrTimerSettings
import com.example.data.local.TasbihStatsEntity
import com.example.service.AlafasyAudioDownloadState
import com.example.service.DhikrVoiceProfile
import com.example.service.DhikrVoiceState
import com.example.ui.components.AddDhikrSheet
import com.example.ui.components.AdhkarPagerView
import com.example.ui.components.DhikrTimerSection
import com.example.ui.theme.AmiriFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AdhkarScreen(
    selectedCategory: DhikrCategory?,
    adhkarList: List<DhikrEntity>,
    categoryCounts: Map<String, Int>,
    dhikrSearchQuery: String,
    tasbihStats: TasbihStatsEntity,
    tasbihHapticEnabled: Boolean,
    dhikrTimerSettings: DhikrTimerSettings,
    dhikrTimerRemainingMillis: Long,
    dhikrVoiceState: DhikrVoiceState,
    onSelectCategory: (DhikrCategory?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onAddCustomDhikr: (DhikrCategory, String, String, Int) -> Unit,
    onDeleteCustomDhikr: (DhikrEntity) -> Unit,
    onIncrementDhikr: (DhikrEntity) -> Unit,
    onResetCategory: (DhikrCategory?) -> Unit,
    onIncrementTasbih: () -> Unit,
    onResetTasbih: () -> Unit,
    onUpdateTasbihPhrase: (String) -> Unit,
    onUpdateTasbihTarget: (Int) -> Unit,
    onToggleTasbihHaptic: (Boolean) -> Unit,
    onTogglePeriodicDhikrTimer: (Boolean) -> Unit,
    onUpdateDhikrTimerPhrase: (String) -> Unit,
    onUpdateDhikrTimerInterval: (Int) -> Unit,
    onToggleDhikrTimerSound: (Boolean) -> Unit,
    onToggleDhikrTimerVoice: (Boolean) -> Unit,
    onUpdateDhikrVoiceProfile: (DhikrVoiceProfile) -> Unit,
    onImportCustomDhikrVoice: (Uri) -> Unit,
    onClearCustomDhikrVoice: () -> Unit,
    onToggleSpeakDhikr: (String, String?, Boolean) -> Unit,
    onToggleDhikrTimerQuietNight: (Boolean) -> Unit,
    onUpdateMorningAdhkarReminder: (Boolean, Int, Int) -> Unit,
    onUpdateEveningAdhkarReminder: (Boolean, Int, Int) -> Unit,
    onTestDhikrNotification: () -> Unit,
    requestedSubTab: Int? = null,
    onSubTabHandled: () -> Unit = {},
    notifiedDhikrPhrase: String? = null,
    onDismissNotifiedBanner: () -> Unit = {},
    dailyTasbihToday: DailyTasbihLogEntity = DailyTasbihLogEntity(dateKey = ""),
    recentDailyTasbihLogs: List<DailyTasbihLogEntity> = emptyList(),
    onSaveDailyTasbih: () -> Unit = {},
    tasbihAutoAdvanceEnabled: Boolean = true,
    onToggleTasbihAutoAdvance: (Boolean) -> Unit = {},
    onSpeakDhikrAlafasy: (String, String?) -> Unit = { phrase, tag -> onToggleSpeakDhikr(phrase, tag, false) },
    alafasyDownloadState: AlafasyAudioDownloadState = AlafasyAudioDownloadState(),
    onDownloadAlafasyPack: () -> Unit = {},
    onPlayAlafasySession: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Adhkar, 1 = Tasbih, 2 = Dhikr Timer

    LaunchedEffect(requestedSubTab) {
        if (requestedSubTab != null && requestedSubTab in 0..2) {
            activeTab = requestedSubTab
            onSubTabHandled()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Spacer(modifier = Modifier.height(4.dp))
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
        ) {
            SegmentedButton(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                modifier = Modifier.testTag("tab_adhkar_list")
            ) {
                Text("الأذكار", maxLines = 1)
            }
            SegmentedButton(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                modifier = Modifier.testTag("tab_tasbih_counter")
            ) {
                Text("المسبحة", maxLines = 1)
            }
            SegmentedButton(
                selected = activeTab == 2,
                onClick = { activeTab = 2 },
                shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                modifier = Modifier.testTag("tab_dhikr_timer")
            ) {
                Text("مؤقت الذكر", maxLines = 1)
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        AnimatedContent(targetState = activeTab, label = "adhkar_tasbih_switch") { tab ->
            when (tab) {
                0 -> AdhkarListView(
                    selectedCategory = selectedCategory,
                    adhkarList = adhkarList,
                    categoryCounts = categoryCounts,
                    searchQuery = dhikrSearchQuery,
                    dhikrVoiceState = dhikrVoiceState,
                    alafasyDownloadState = alafasyDownloadState,
                    tasbihStats = tasbihStats,
                    tasbihHapticEnabled = tasbihHapticEnabled,
                    dailyTasbihToday = dailyTasbihToday,
                    onIncrementTasbih = onIncrementTasbih,
                    onResetTasbih = onResetTasbih,
                    onSelectTasbihPhrase = onUpdateTasbihPhrase,
                    onSaveDailyTasbih = onSaveDailyTasbih,
                    onSpeakDhikr = onSpeakDhikrAlafasy,
                    onDownloadAlafasyPack = onDownloadAlafasyPack,
                    onPlayAlafasySession = onPlayAlafasySession,
                    onSelectCategory = onSelectCategory,
                    onSearchQueryChange = onSearchQueryChange,
                    onAddCustomDhikr = onAddCustomDhikr,
                    onDeleteCustomDhikr = onDeleteCustomDhikr,
                    onIncrementDhikr = onIncrementDhikr,
                    onResetCategory = onResetCategory
                )
                1 -> TasbihCounterView(
                    stats = tasbihStats,
                    dailyTasbihToday = dailyTasbihToday,
                    recentDailyTasbihLogs = recentDailyTasbihLogs,
                    hapticEnabled = tasbihHapticEnabled,
                    autoAdvanceEnabled = tasbihAutoAdvanceEnabled,
                    dhikrVoiceState = dhikrVoiceState,
                    notifiedDhikrPhrase = notifiedDhikrPhrase,
                    onDismissNotifiedBanner = onDismissNotifiedBanner,
                    onSpeakPhrase = { phrase -> onSpeakDhikrAlafasy(phrase, "tasbih") },
                    onIncrement = onIncrementTasbih,
                    onReset = onResetTasbih,
                    onSaveDailyTasbih = onSaveDailyTasbih,
                    onSelectPhrase = onUpdateTasbihPhrase,
                    onSelectTarget = onUpdateTasbihTarget,
                    onToggleHaptic = onToggleTasbihHaptic,
                    onToggleAutoAdvance = onToggleTasbihAutoAdvance
                )
                else -> DhikrTimerSection(
                    settings = dhikrTimerSettings,
                    remainingMillis = dhikrTimerRemainingMillis,
                    dhikrVoiceState = dhikrVoiceState,
                    onTogglePeriodic = onTogglePeriodicDhikrTimer,
                    onUpdatePhrase = onUpdateDhikrTimerPhrase,
                    onUpdateInterval = onUpdateDhikrTimerInterval,
                    onToggleSound = onToggleDhikrTimerSound,
                    onToggleVoice = onToggleDhikrTimerVoice,
                    onUpdateVoiceProfile = onUpdateDhikrVoiceProfile,
                    onImportCustomVoice = onImportCustomDhikrVoice,
                    onClearCustomVoice = onClearCustomDhikrVoice,
                    onToggleSpeakDhikr = onToggleSpeakDhikr,
                    onToggleQuietNight = onToggleDhikrTimerQuietNight,
                    onUpdateMorningReminder = onUpdateMorningAdhkarReminder,
                    onUpdateEveningReminder = onUpdateEveningAdhkarReminder,
                    onTestDhikrNotification = onTestDhikrNotification
                )
            }
        }
    }
}

@Composable
private fun AdhkarListView(
    selectedCategory: DhikrCategory?,
    adhkarList: List<DhikrEntity>,
    categoryCounts: Map<String, Int>,
    searchQuery: String,
    dhikrVoiceState: DhikrVoiceState,
    alafasyDownloadState: AlafasyAudioDownloadState,
    tasbihStats: TasbihStatsEntity,
    tasbihHapticEnabled: Boolean,
    dailyTasbihToday: DailyTasbihLogEntity,
    onIncrementTasbih: () -> Unit,
    onResetTasbih: () -> Unit,
    onSelectTasbihPhrase: (String) -> Unit,
    onSaveDailyTasbih: () -> Unit,
    onSpeakDhikr: (String, String) -> Unit,
    onDownloadAlafasyPack: () -> Unit,
    onPlayAlafasySession: (Boolean) -> Unit,
    onSelectCategory: (DhikrCategory?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onAddCustomDhikr: (DhikrCategory, String, String, Int) -> Unit,
    onDeleteCustomDhikr: (DhikrEntity) -> Unit,
    onIncrementDhikr: (DhikrEntity) -> Unit,
    onResetCategory: (DhikrCategory?) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val completedCount = adhkarList.count { it.currentCount >= it.targetCount }
    val totalCount = adhkarList.size.coerceAtLeast(1)
    val totalInDb = remember(categoryCounts) { categoryCounts.values.sum() }
    var showAddDialog by remember { mutableStateOf(false) }
    var showSearchField by remember { mutableStateOf(false) }
    var isPagerMode by remember { mutableStateOf(false) }
    var scrollToTopRequested by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val topItemId = adhkarList.firstOrNull()?.id
    val pagerState = rememberPagerState(pageCount = { adhkarList.size })

    LaunchedEffect(adhkarList.size, topItemId) {
        if (scrollToTopRequested && adhkarList.isNotEmpty()) {
            listState.scrollToItem(0)
            scrollToTopRequested = false
        }
    }

    LaunchedEffect(selectedCategory, searchQuery) {
        if (pagerState.currentPage != 0 && adhkarList.isNotEmpty()) {
            pagerState.scrollToPage(0)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Compact Category Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item {
                val allLabel = if (totalInDb > 0) "الكل ($totalInDb)" else "الكل"
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { onSelectCategory(null) },
                    label = { Text(allLabel, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("dhikr_cat_all")
                )
            }
            items(DhikrCategory.entries.size) { index ->
                val category = DhikrCategory.entries[index]
                val count = categoryCounts[category.id]
                val chipLabel = if (count != null) "${category.arabicTitle} ($count)" else category.arabicTitle
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { onSelectCategory(category) },
                    label = { Text(chipLabel, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("dhikr_cat_${category.id}")
                )
            }
        }

        // Single Slim Action & Progress Toolbar (keeps Adhkar reading area maximized)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "تم $completedCount/${adhkarList.size}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                LinearProgressIndicator(
                    progress = { completedCount.toFloat() / totalCount.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                )
            }

            // Collapsible Search Toggle
            Surface(
                shape = CircleShape,
                color = if (showSearchField || searchQuery.isNotEmpty()) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                },
                onClick = { showSearchField = !showSearchField },
                modifier = Modifier
                    .size(36.dp)
                    .testTag("adhkar_search_toggle_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "بحث في الأذكار",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Download Mishary Rashid Alafasy Audio Pack
            Surface(
                shape = CircleShape,
                color = if (alafasyDownloadState.cachedTracksCount > 0) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f)
                },
                border = BorderStroke(
                    1.dp,
                    if (alafasyDownloadState.cachedTracksCount > 0) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                    }
                ),
                onClick = onDownloadAlafasyPack,
                modifier = Modifier
                    .height(36.dp)
                    .testTag("adhkar_download_alafasy_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (alafasyDownloadState.isDownloading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "${alafasyDownloadState.downloadedCount}/${alafasyDownloadState.totalCount}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(
                            imageVector = if (alafasyDownloadState.cachedTracksCount > 0) {
                                Icons.Default.CheckCircle
                            } else {
                                Icons.Default.Download
                            },
                            contentDescription = "تحميل الأذكار بصوت مشاري راشد",
                            tint = if (alafasyDownloadState.cachedTracksCount > 0) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (alafasyDownloadState.cachedTracksCount > 0) "صوت مشاري ✓" else "تحميل الصوت",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Add Custom Dhikr
            FilledTonalButton(
                onClick = { showAddDialog = true },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                modifier = Modifier
                    .height(36.dp)
                    .testTag("add_dhikr_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(2.dp))
                Text("إضافة", style = MaterialTheme.typography.labelSmall)
            }

            // Card-by-Card vs List toggle
            FilterChip(
                selected = isPagerMode,
                onClick = { isPagerMode = !isPagerMode },
                leadingIcon = {
                    Icon(
                        imageVector = if (isPagerMode) {
                            Icons.AutoMirrored.Filled.ViewList
                        } else {
                            Icons.Default.Swipe
                        },
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                },
                label = {
                    Text(
                        text = if (isPagerMode) "قائمة" else "بطاقة",
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                modifier = Modifier
                    .height(36.dp)
                    .testTag(if (isPagerMode) "adhkar_mode_list" else "adhkar_mode_pager")
            )

            // Reset Category Icon
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                onClick = { onResetCategory(selectedCategory) },
                modifier = Modifier
                    .size(36.dp)
                    .testTag("adhkar_reset_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "إعادة",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Collapsible Search Bar (0dp height when hidden)
        AnimatedVisibility(visible = showSearchField || searchQuery.isNotEmpty()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("ابحث في الأذكار المحفوظة...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = {
                        onSearchQueryChange("")
                        showSearchField = false
                    }) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق البحث")
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
                    .testTag("adhkar_search_input")
            )
        }

        // Optional Full Morning/Evening Alafasy Recitation Pill (or download status feedback)
        val showMorningSession = selectedCategory == DhikrCategory.MORNING
        val showEveningSession = selectedCategory == DhikrCategory.EVENING
        if (!isPagerMode && (showMorningSession || showEveningSession || alafasyDownloadState.statusMessage != null)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showMorningSession || showEveningSession) {
                    val isMorning = showMorningSession
                    val sessionTag = if (isMorning) "alafasy_morning_full" else "alafasy_evening_full"
                    val isPlayingSession = dhikrVoiceState.isSpeaking && dhikrVoiceState.activeTag == sessionTag
                    Surface(
                        shape = CircleShape,
                        color = if (isPlayingSession) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        onClick = { onPlayAlafasySession(isMorning) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("adhkar_play_alafasy_session_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isPlayingSession) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = if (isPlayingSession) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isPlayingSession -> "إيقاف تلاوة الشيخ مشاري راشد"
                                    isMorning -> "استماع أذكار الصباح كاملة — بصوت مشاري راشد"
                                    else -> "استماع أذكار المساء كاملة — بصوت مشاري راشد"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                } else if (alafasyDownloadState.statusMessage != null) {
                    Text(
                        text = alafasyDownloadState.statusMessage.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }

        // MAIN ADHKAR READING AREA (Occupies the largest area of the screen via weight(1f))
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (adhkarList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (searchQuery.isNotBlank()) "لا توجد أذكار مطابقة لبحثك" else "لا توجد أذكار في هذا القسم",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (searchQuery.isNotBlank()) {
                                    TextButton(onClick = { onSearchQueryChange("") }) {
                                        Text("مسح البحث")
                                    }
                                }
                                Button(onClick = { showAddDialog = true }) {
                                    Text("إضافة ذكر جديد")
                                }
                            }
                        }
                    }
                }
            } else if (isPagerMode) {
                AdhkarPagerView(
                    adhkarList = adhkarList,
                    pagerState = pagerState,
                    dhikrVoiceState = dhikrVoiceState,
                    onSpeakDhikr = onSpeakDhikr,
                    onIncrementDhikr = onIncrementDhikr,
                    onDeleteCustomDhikr = onDeleteCustomDhikr
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("adhkar_lazy_list"),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "quick_tasbih_header") {
                        QuickDailyTasbihWidget(
                            tasbihStats = tasbihStats,
                            hapticEnabled = tasbihHapticEnabled,
                            dailyTasbihToday = dailyTasbihToday,
                            onIncrementTasbih = onIncrementTasbih,
                            onResetTasbih = onResetTasbih,
                            onSelectPhrase = onSelectTasbihPhrase,
                            onSaveDailyTasbih = onSaveDailyTasbih,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    itemsIndexed(adhkarList, key = { _, item -> item.id }) { index, dhikr ->
                        val isDone = dhikr.currentCount >= dhikr.targetCount
                        val categoryLabel = remember(dhikr.categoryId) {
                            DhikrCategory.entries.firstOrNull { it.id == dhikr.categoryId }?.arabicTitle
                        }
                        val onCountTap: () -> Unit = {
                            if (!isDone) {
                                val willComplete = dhikr.currentCount + 1 >= dhikr.targetCount
                                haptic.performHapticFeedback(
                                    if (willComplete) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                                )
                                onIncrementDhikr(dhikr)
                                if (willComplete) {
                                    val nextIdx = ((index + 1)..adhkarList.lastIndex)
                                        .firstOrNull { adhkarList[it].currentCount < adhkarList[it].targetCount }
                                        ?: (0 until index).firstOrNull { adhkarList[it].currentCount < adhkarList[it].targetCount }
                                    if (nextIdx != null) {
                                        scope.launch {
                                            delay(240L)
                                            listState.animateScrollToItem(nextIdx + 1)
                                        }
                                    }
                                }
                            }
                        }

                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = if (isDone) {
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
                                }
                            ),
                            border = BorderStroke(
                                1.2.dp,
                                if (isDone) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isDone, onClick = onCountTap)
                                .testTag("dhikr_card_${dhikr.id}")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (selectedCategory == null && categoryLabel != null) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surfaceVariant
                                            ) {
                                                Text(
                                                    text = categoryLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        if (dhikr.isCustom) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.tertiaryContainer
                                            ) {
                                                Text(
                                                    text = "مضاف محلياً",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        val speakTag = "dhikr_${dhikr.id}"
                                        val isSpeakingThis = dhikrVoiceState.isSpeaking && dhikrVoiceState.activeTag == speakTag
                                        IconButton(
                                            onClick = { onSpeakDhikr(dhikr.arabicText, speakTag) },
                                            modifier = Modifier.testTag("dhikr_speak_${dhikr.id}")
                                        ) {
                                            Icon(
                                                imageVector = if (isSpeakingThis) Icons.Default.Stop else Icons.Default.Mic,
                                                contentDescription = if (isSpeakingThis) "إيقاف القراءة الصوتية" else "نطق الذكر بصوت مشاري راشد",
                                                tint = if (isSpeakingThis) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                isPagerMode = true
                                                scope.launch { pagerState.scrollToPage(index) }
                                            },
                                            modifier = Modifier.testTag("open_pager_${dhikr.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Swipe,
                                                contentDescription = "قراءة الذكر بوضع البطاقة",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        if (dhikr.isCustom) {
                                            IconButton(
                                                onClick = { onDeleteCustomDhikr(dhikr) },
                                                modifier = Modifier.testTag("delete_dhikr_${dhikr.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = "حذف الذكر",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = dhikr.arabicText,
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 22.sp,
                                    lineHeight = 36.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = dhikr.virtueOrSource,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                // Dedicated Tactile Count & Auto-Advance Button
                                Surface(
                                    shape = CircleShape,
                                    color = if (isDone) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    onClick = onCountTap,
                                    enabled = !isDone,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("dhikr_count_btn_${dhikr.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.TouchApp,
                                            contentDescription = if (isDone) "مكتمل" else "اضغط للعد والانتقال للتالي",
                                            tint = if (isDone) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (isDone) {
                                                "مكتمل ✓ (${dhikr.targetCount} / ${dhikr.targetCount})"
                                            } else {
                                                "اضغط للعد • ${dhikr.currentCount} / ${dhikr.targetCount}"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDone) {
                                                MaterialTheme.colorScheme.onSecondary
                                            } else {
                                                MaterialTheme.colorScheme.onPrimary
                                            }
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

    if (showAddDialog) {
        AddDhikrSheet(
            initialCategory = selectedCategory ?: DhikrCategory.MORNING,
            onDismiss = { showAddDialog = false },
            onSave = { category, text, source, target ->
                scrollToTopRequested = true
                onAddCustomDhikr(category, text, source, target)
                showAddDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickDailyTasbihWidget(
    tasbihStats: TasbihStatsEntity,
    hapticEnabled: Boolean,
    dailyTasbihToday: DailyTasbihLogEntity,
    onIncrementTasbih: () -> Unit,
    onResetTasbih: () -> Unit,
    onSelectPhrase: (String) -> Unit,
    onSaveDailyTasbih: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var expanded by remember { mutableStateOf(false) }
    val quickPhrases = listOf(
        "سبحان الله",
        "الحمد لله",
        "الله أكبر",
        "لا إله إلا الله",
        "أستغفر الله",
        "اللهم صلِّ على سيدنا محمد"
    )

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
        modifier = modifier.testTag("quick_tasbih_card")
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (hapticEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onIncrementTasbih()
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("quick_tasbih_tap_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "تسبيح",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${tasbihStats.currentCount}",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tasbihStats.activePhrase,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "تسبيحات اليوم: ${dailyTasbihToday.totalCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("quick_tasbih_daily_count")
                    )
                }

                FilledTonalButton(
                    onClick = onSaveDailyTasbih,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("quick_tasbih_save_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.BookmarkAdded,
                        contentDescription = "حفظ التسبيحات اليومية",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "حفظ", style = MaterialTheme.typography.labelMedium)
                }

                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.testTag("quick_tasbih_expand_btn")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "طي عداد التسبيح" else "خيارات عداد التسبيح",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    quickPhrases.forEach { phrase ->
                        FilterChip(
                            selected = tasbihStats.activePhrase == phrase,
                            onClick = { onSelectPhrase(phrase) },
                            label = { Text(phrase, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "المجموع الكلي: ${tasbihStats.totalLifetimeCount}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = onResetTasbih,
                        modifier = Modifier.testTag("quick_tasbih_reset_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تصفير الجلسة")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TasbihCounterView(
    stats: TasbihStatsEntity,
    dailyTasbihToday: DailyTasbihLogEntity,
    recentDailyTasbihLogs: List<DailyTasbihLogEntity>,
    hapticEnabled: Boolean,
    autoAdvanceEnabled: Boolean = true,
    dhikrVoiceState: DhikrVoiceState,
    notifiedDhikrPhrase: String? = null,
    onDismissNotifiedBanner: () -> Unit = {},
    onSpeakPhrase: (String) -> Unit,
    onIncrement: () -> Unit,
    onReset: () -> Unit,
    onSaveDailyTasbih: () -> Unit,
    onSelectPhrase: (String) -> Unit,
    onSelectTarget: (Int) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onToggleAutoAdvance: (Boolean) -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val basePhrases = AdhkarRepository.DEFAULT_TASBIH_PHRASES
    val displayPhrase = notifiedDhikrPhrase?.takeIf { it.isNotBlank() } ?: stats.activePhrase
    val phrases = remember(displayPhrase) {
        if (displayPhrase.isNotBlank() && displayPhrase !in basePhrases) {
            listOf(displayPhrase) + basePhrases
        } else {
            basePhrases
        }
    }
    val currentPhraseIndex = remember(displayPhrase, phrases) {
        phrases.indexOf(displayPhrase).coerceAtLeast(0)
    }
    val nextAutoPhrase = remember(displayPhrase, phrases) {
        AdhkarRepository.nextTasbihPhrase(displayPhrase, phrases)
    }
    val targets = listOf(33, 99, 100, 0) // 0 = open

    // Detect when completing target automatically switches to next Dhikr
    var prevPhrase by remember { mutableStateOf(stats.activePhrase) }
    var prevCount by remember { mutableIntStateOf(stats.currentCount) }
    var autoAdvanceBannerPhrase by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(stats.activePhrase, stats.currentCount) {
        if (stats.activePhrase != prevPhrase &&
            stats.currentCount == 0 &&
            stats.targetCount > 0 &&
            prevCount >= stats.targetCount - 1
        ) {
            autoAdvanceBannerPhrase = stats.activePhrase
        }
        prevPhrase = stats.activePhrase
        prevCount = stats.currentCount
    }

    LaunchedEffect(autoAdvanceBannerPhrase) {
        if (autoAdvanceBannerPhrase != null) {
            delay(3500L)
            autoAdvanceBannerPhrase = null
        }
    }

    val rawProgress = if (stats.targetCount > 0) {
        (stats.currentCount.toFloat() / stats.targetCount.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 260),
        label = "tasbih_dial_progress"
    )
    var tapPulse by remember { mutableStateOf(false) }
    val dialScale by animateFloatAsState(
        targetValue = if (tapPulse) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        finishedListener = { tapPulse = false },
        label = "tasbih_dial_scale"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val isSpeakingTasbih = dhikrVoiceState.isSpeaking && dhikrVoiceState.activeTag == "tasbih"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!notifiedDhikrPhrase.isNullOrBlank()) {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .testTag("notified_dhikr_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "الذكر من رسالة التنبيه",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    IconButton(
                        onClick = onDismissNotifiedBanner,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("dismiss_notified_dhikr_banner")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "إخفاء الشريط",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Modern Step Carousel of Ordered Dhikr Phrases
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tasbih_phrase_carousel")
        ) {
            itemsIndexed(phrases) { index, phrase ->
                val isSelected = displayPhrase == phrase
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.68f)
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.6.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                    ),
                    onClick = {
                        onDismissNotifiedBanner()
                        onSelectPhrase(phrase)
                    },
                    modifier = Modifier.testTag("tasbih_phrase_chip_$index")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(20.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = phrase,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Animated Auto-Advance Toast Pill
        AnimatedVisibility(
            visible = autoAdvanceBannerPhrase != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .testTag("tasbih_auto_advance_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "اكتمل العدد — تم الانتقال تلقائياً إلى: ${autoAdvanceBannerPhrase.orEmpty()}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Active Dhikr Glass Showcase Card + Mishary Alafasy Microphone Pill
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.80f)
            ),
            border = BorderStroke(
                1.2.dp,
                Brush.horizontalGradient(
                    listOf(
                        primaryColor.copy(alpha = 0.65f),
                        secondaryColor.copy(alpha = 0.55f),
                        tertiaryColor.copy(alpha = 0.45f)
                    )
                )
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                    ) {
                        Text(
                            text = "الذكر ${currentPhraseIndex + 1} من ${phrases.size}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = if (autoAdvanceEnabled) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.82f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (autoAdvanceEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        onClick = { onToggleAutoAdvance(!autoAdvanceEnabled) },
                        modifier = Modifier.testTag("tasbih_auto_advance_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "الانتقال التلقائي للذكر التالي",
                                tint = if (autoAdvanceEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (autoAdvanceEnabled) "انتقال تلقائي ✓" else "تكرار نفس الذكر",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (autoAdvanceEnabled) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = displayPhrase,
                    fontFamily = AmiriFontFamily,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("tasbih_active_phrase")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Glowing Microphone Voice Pill (Speaks every Dhikr in Sheikh Mishary Rashid Alafasy voice)
                Surface(
                    shape = CircleShape,
                    color = if (isSpeakingTasbih) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isSpeakingTasbih) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    ),
                    onClick = { onSpeakPhrase(displayPhrase) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("tasbih_speak_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                isSpeakingTasbih -> Icons.Default.Stop
                                else -> Icons.Default.Mic
                            },
                            contentDescription = if (isSpeakingTasbih) "إيقاف الصوت" else "نطق الذكر بصوت مشاري راشد العفاسي",
                            tint = if (isSpeakingTasbih) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isSpeakingTasbih) {
                                "جاري النطق بصوت الشيخ مشاري راشد..."
                            } else {
                                "اضغط الميكروفون للاستماع بصوت مشاري راشد"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSpeakingTasbih) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.testTag("tasbih_mic_voice_label")
                        )
                        if (isSpeakingTasbih) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Modern Electronic Tasbih Smart Dial with Perimeter Illuminated Beads
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            shadowElevation = 10.dp,
            border = BorderStroke(1.5.dp, primaryColor.copy(alpha = 0.35f)),
            modifier = Modifier
                .size(236.dp)
                .scale(dialScale)
                .clickable {
                    tapPulse = true
                    if (hapticEnabled) {
                        val isCycleEnd = stats.targetCount > 0 && stats.currentCount + 1 == stats.targetCount
                        haptic.performHapticFeedback(
                            if (isCycleEnd) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                        )
                    }
                    onIncrement()
                }
                .testTag("tasbih_tap_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                    val outerRadius = (size.minDimension / 2f) - 4.dp.toPx()
                    val innerRadius = outerRadius - 14.dp.toPx()
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Subtle background radial aura
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = 0.12f),
                                secondaryColor.copy(alpha = 0.04f),
                                androidx.compose.ui.graphics.Color.Transparent
                            ),
                            center = center,
                            radius = outerRadius
                        ),
                        radius = outerRadius,
                        center = center
                    )

                    // 33 Electronic Tasbih Perimeter Beads
                    val beadCount = 33
                    val litBeads = (animatedProgress * beadCount).toInt()
                    for (i in 0 until beadCount) {
                        val angleRad = ((-90.0 + (360.0 / beadCount) * i) * PI / 180.0)
                        val bx = center.x + (outerRadius * cos(angleRad)).toFloat()
                        val by = center.y + (outerRadius * sin(angleRad)).toFloat()
                        val isLit = i < litBeads
                        drawCircle(
                            color = if (isLit) primaryColor else trackColor.copy(alpha = 0.45f),
                            radius = if (isLit) 3.2.dp.toPx() else 2.dp.toPx(),
                            center = Offset(bx, by)
                        )
                    }

                    // Smooth inner gradient sweep track & active progress arc
                    val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    val topLeft = Offset(center.x - innerRadius, center.y - innerRadius)
                    val arcSize = androidx.compose.ui.geometry.Size(innerRadius * 2f, innerRadius * 2f)
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = stroke
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(primaryColor, secondaryColor, tertiaryColor, primaryColor),
                            center = center
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = stroke
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Text(
                        text = "${stats.currentCount}",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 54.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val remaining = (stats.targetCount - stats.currentCount).coerceAtLeast(0)
                    Text(
                        text = if (stats.targetCount > 0) {
                            "من ${stats.targetCount} • متبقي $remaining"
                        } else {
                            "عدّ مفتوح"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    if (autoAdvanceEnabled && stats.targetCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                        ) {
                            Text(
                                text = "التالي: $nextAutoPhrase",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Default.TouchApp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Modern Target Count Presets & Quick Controls Strip
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.74f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    targets.forEach { target ->
                        FilterChip(
                            selected = stats.targetCount == target,
                            onClick = { onSelectTarget(target) },
                            label = {
                                Text(
                                    text = if (target == 0) "مفتوح" else "$target",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            onDismissNotifiedBanner()
                            onSelectPhrase(nextAutoPhrase)
                        },
                        modifier = Modifier.testTag("tasbih_next_phrase_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "الانتقال للذكر التالي",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onReset,
                        modifier = Modifier.testTag("tasbih_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "تصفير العداد",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("daily_tasbih_summary_card")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "تسبيحات اليوم المحفوظة",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${dailyTasbihToday.totalCount} تسبيحة",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("tasbih_daily_count_text")
                        )
                    }
                    OutlinedButton(
                        onClick = onSaveDailyTasbih,
                        modifier = Modifier.testTag("tasbih_save_daily_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkAdded,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حفظ لليوم")
                    }
                }
                if (recentDailyTasbihLogs.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_tasbih_history_row")
                    ) {
                        itemsIndexed(recentDailyTasbihLogs, key = { _, item -> item.dateKey }) { index, log ->
                            val dateLabel = if (log.dateKey == dailyTasbihToday.dateKey) {
                                "اليوم"
                            } else {
                                log.dateKey.takeLast(5)
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                            ) {
                                Text(
                                    text = "$dateLabel: ${log.totalCount}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "مجموع التسبيحات المحفوظة محلياً",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${stats.totalLifetimeCount}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Vibration,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "اهتزاز لمسي عند التسبيح",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Switch(
                        checked = hapticEnabled,
                        onCheckedChange = onToggleHaptic
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
