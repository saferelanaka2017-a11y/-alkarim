package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DownloadedSurahEntity
import com.example.data.local.QuranPrefs
import com.example.data.model.MuallimTeacherAudio
import com.example.data.model.QuranCatalog
import com.example.data.model.QuranReciter
import com.example.data.model.SurahAyahText
import com.example.data.remote.MushafOfflineDownloadState
import com.example.data.remote.MushafOfflineScope
import com.example.data.remote.MushafOfflineSummary
import com.example.data.remote.MushafPageLoadResult
import com.example.data.remote.QuranVerseSearchHit
import com.example.service.BatchRecitersDownloadState
import com.example.service.MuallimOfflineDownloadState
import com.example.service.MuallimPlaybackState
import com.example.service.QiraatFolderSummary
import com.example.service.QuranPlaybackState
import com.example.ui.components.KeepScreenOnEffect
import com.example.ui.components.MushafOfflineSheet
import com.example.ui.components.PageJumpDialog
import com.example.ui.components.QuranGlobalSearchSheet
import com.example.ui.components.QuranMuallimTab
import com.example.ui.components.QuranTextFormatter
import com.example.ui.components.SurahIndexSheet
import com.example.ui.components.twoFingerPinchZoom
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.AttachedMushafFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.floor

@Composable
fun QuranScreen(
    quranPrefs: QuranPrefs,
    mushafPagesCache: Map<Int, MushafPageLoadResult>,
    loadingMushafPages: Set<Int>,
    isCachingSurahPages: Boolean,
    downloadedSurahs: Map<String, DownloadedSurahEntity>,
    playbackState: QuranPlaybackState,
    downloadProgress: Map<String, Float>,
    downloadErrors: Map<String, String>,
    batchDownloadState: BatchRecitersDownloadState,
    dynamicQiraatTeachers: List<MuallimTeacherAudio> = emptyList(),
    isLoadingQiraatCatalog: Boolean = false,
    muallimSurahAyahs: List<SurahAyahText> = emptyList(),
    isLoadingMuallimAyahs: Boolean = false,
    muallimPlaybackState: MuallimPlaybackState = MuallimPlaybackState(),
    muallimOfflineDownloadState: MuallimOfflineDownloadState = MuallimOfflineDownloadState(),
    muallimOfflineCacheVersion: Int = 0,
    muallimFolderSummary: QiraatFolderSummary = QiraatFolderSummary(),
    isMuallimSurahCached: (MuallimTeacherAudio, Int) -> Boolean = { _, _ -> false },
    requestedSubTab: Int?,
    onSubTabHandled: () -> Unit,
    onBack: () -> Unit,
    onLoadMushafPage: (Int, Boolean) -> Unit,
    onPageChanged: (Int) -> Unit,
    onToggleNightMode: (Boolean) -> Unit,
    onToggleBookmarkPage: (Int) -> Unit,
    onCacheSurahPages: (Int) -> Unit,
    onSelectSurahForAudio: (Int) -> Unit,
    onTogglePlaySurah: (QuranReciter, Int) -> Unit,
    onStopPlayback: () -> Unit,
    onDownloadSurah: (QuranReciter, Int) -> Unit,
    onDownloadAllNewReciters: (Int) -> Unit,
    onCancelBatchDownload: () -> Unit,
    onDeleteDownloadedSurah: (String, Int) -> Unit,
    onLoadQiraatCatalog: (Boolean) -> Unit = {},
    onLoadMuallimSurahAyahs: (Int, String) -> Unit = { _, _ -> },
    onSelectMuallimRiwayah: (String) -> Unit = {},
    onSelectMuallimTeacher: (String) -> Unit = {},
    onStartMuallimSession: (MuallimTeacherAudio, Int, Int, Int, Int) -> Unit = { _, _, _, _, _ -> },
    onTogglePauseResumeMuallim: () -> Unit = {},
    onStopMuallimSession: () -> Unit = {},
    onStepMuallimNextAyah: (MuallimTeacherAudio) -> Unit = {},
    onStepMuallimPrevAyah: (MuallimTeacherAudio) -> Unit = {},
    onUpdateMuallimControls: (Int?, Int?, Float?, Int?, Int?, Int?) -> Unit = { _, _, _, _, _, _ -> },
    onDownloadMuallimOffline: (MuallimTeacherAudio, Int) -> Unit = { _, _ -> },
    onDownloadAllQiraatForSurah: (Int) -> Unit = {},
    onDeleteMuallimOffline: (MuallimTeacherAudio, Int) -> Unit = { _, _ -> },
    onCancelMuallimOfflineDownload: () -> Unit = {},
    mushafOfflineSummary: MushafOfflineSummary = MushafOfflineSummary(),
    mushafOfflineDownloadState: MushafOfflineDownloadState = MushafOfflineDownloadState(),
    onStartMushafOfflineDownload: (MushafOfflineScope, Int) -> Unit = { _, _ -> },
    onCancelMushafOfflineDownload: () -> Unit = {},
    onClearMushafOfflineCache: () -> Unit = {},
    onUpdateAutoScrollSpeed: (Int) -> Unit = {},
    onMushafFullscreenChanged: (Boolean) -> Unit = {},
    allRecitersCatalog: List<QuranReciter> = QuranCatalog.reciters,
    isLoadingAllReciters: Boolean = false,
    onLoadAllReciters: (Boolean) -> Unit = {},
    quranSearchQuery: String = "",
    quranVerseSearchResults: List<QuranVerseSearchHit> = emptyList(),
    isSearchingQuranVerses: Boolean = false,
    onQuranSearchQueryChange: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf((requestedSubTab ?: 0).coerceIn(0, 2)) }
    var isMushafFullscreen by remember { mutableStateOf(false) }
    var showGlobalSearchSheet by remember { mutableStateOf(false) }
    var searchJumpCounter by remember { mutableIntStateOf(0) }
    var pendingSearchJumpPage by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var recitersSearchOverride by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(requestedSubTab) {
        if (requestedSubTab != null) {
            selectedTab = requestedSubTab.coerceIn(0, 2)
            onSubTabHandled()
        }
    }

    LaunchedEffect(selectedTab, isMushafFullscreen) {
        onMushafFullscreenChanged(selectedTab == 0 && isMushafFullscreen)
    }

    KeepScreenOnEffect(enabled = selectedTab == 0 || selectedTab == 1)

    DisposableEffect(Unit) {
        onDispose { onMushafFullscreenChanged(false) }
    }

    BackHandler(enabled = selectedTab == 0 && isMushafFullscreen) {
        isMushafFullscreen = false
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("quran_screen")
    ) {
        // Header Bar + Segmented Tabs (collapsed when Mushaf is in immersive full screen)
        if (!(selectedTab == 0 && isMushafFullscreen)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("quran_back_btn")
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
                            text = "القرآن الكريم المصور",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "المصحف المصور • المعلم • ${allRecitersCatalog.size} مقرئ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                    ) {
                        IconButton(
                            onClick = {
                                onLoadAllReciters(false)
                                showGlobalSearchSheet = true
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("quran_global_search_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "البحث في القرآن والمقرئين",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                        icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null) },
                        modifier = Modifier.testTag("tab_quran_mushaf")
                    ) {
                        Text("المصحف", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                        icon = { Icon(Icons.Default.RecordVoiceOver, contentDescription = null) },
                        modifier = Modifier.testTag("tab_quran_muallim")
                    ) {
                        Text("المعلم", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SegmentedButton(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                        icon = { Icon(Icons.Default.CloudDownload, contentDescription = null) },
                        modifier = Modifier.testTag("tab_quran_reciters")
                    ) {
                        Text("المقرئون", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                0 -> MushafIllustratedTab(
                    quranPrefs = quranPrefs,
                    mushafPagesCache = mushafPagesCache,
                    loadingMushafPages = loadingMushafPages,
                    isCachingSurahPages = isCachingSurahPages,
                    mushafOfflineSummary = mushafOfflineSummary,
                    mushafOfflineDownloadState = mushafOfflineDownloadState,
                    isFullscreen = isMushafFullscreen,
                    onToggleFullscreen = { isMushafFullscreen = !isMushafFullscreen },
                    onLoadMushafPage = onLoadMushafPage,
                    onPageChanged = onPageChanged,
                    onToggleNightMode = onToggleNightMode,
                    onUpdateAutoScrollSpeed = onUpdateAutoScrollSpeed,
                    onToggleBookmarkPage = onToggleBookmarkPage,
                    onCacheSurahPages = onCacheSurahPages,
                    onStartMushafOfflineDownload = onStartMushafOfflineDownload,
                    onCancelMushafOfflineDownload = onCancelMushafOfflineDownload,
                    onClearMushafOfflineCache = onClearMushafOfflineCache,
                    externalJumpRequest = pendingSearchJumpPage,
                    onExternalJumpHandled = { pendingSearchJumpPage = null }
                )
                1 -> QuranMuallimTab(
                    quranPrefs = quranPrefs,
                    dynamicTeachers = dynamicQiraatTeachers,
                    isLoadingCatalog = isLoadingQiraatCatalog,
                    surahAyahs = muallimSurahAyahs,
                    isLoadingAyahs = isLoadingMuallimAyahs,
                    muallimState = muallimPlaybackState,
                    offlineDownloadState = muallimOfflineDownloadState,
                    offlineCacheVersion = muallimOfflineCacheVersion,
                    folderSummary = muallimFolderSummary,
                    isSurahCached = isMuallimSurahCached,
                    onLoadQiraatCatalog = onLoadQiraatCatalog,
                    onLoadSurahAyahs = onLoadMuallimSurahAyahs,
                    onSelectRiwayah = onSelectMuallimRiwayah,
                    onSelectTeacher = onSelectMuallimTeacher,
                    onSelectSurah = onSelectSurahForAudio,
                    onStartSession = onStartMuallimSession,
                    onTogglePauseResume = onTogglePauseResumeMuallim,
                    onStopSession = onStopMuallimSession,
                    onStepNextAyah = onStepMuallimNextAyah,
                    onStepPrevAyah = onStepMuallimPrevAyah,
                    onUpdateControls = onUpdateMuallimControls,
                    onDownloadOffline = onDownloadMuallimOffline,
                    onDownloadAllQiraat = onDownloadAllQiraatForSurah,
                    onDeleteOffline = onDeleteMuallimOffline,
                    onCancelOfflineDownload = onCancelMuallimOfflineDownload
                )
                else -> RecitersDownloadTab(
                    allReciters = allRecitersCatalog,
                    isLoadingAllReciters = isLoadingAllReciters,
                    selectedSurahNumber = quranPrefs.selectedSurahNumber,
                    downloadedSurahs = downloadedSurahs,
                    playbackState = playbackState,
                    downloadProgress = downloadProgress,
                    downloadErrors = downloadErrors,
                    batchDownloadState = batchDownloadState,
                    searchQueryOverride = recitersSearchOverride,
                    onSearchQueryOverrideHandled = { recitersSearchOverride = null },
                    onLoadAllReciters = onLoadAllReciters,
                    onSelectSurah = onSelectSurahForAudio,
                    onTogglePlaySurah = onTogglePlaySurah,
                    onDownloadSurah = onDownloadSurah,
                    onDownloadAllNewReciters = onDownloadAllNewReciters,
                    onCancelBatchDownload = onCancelBatchDownload,
                    onDeleteDownloadedSurah = onDeleteDownloadedSurah
                )
            }
        }

        // Persistent Mini-Player when either Reciter audio or Mu'allim session is active
        if (muallimPlaybackState.isActive && selectedTab != 1) {
            MuallimMiniPlayerBar(
                state = muallimPlaybackState,
                onTogglePause = onTogglePauseResumeMuallim,
                onStop = onStopMuallimSession
            )
        } else if (playbackState.reciterId != null || playbackState.errorMessage != null) {
            QuranMiniPlayerBar(
                playbackState = playbackState,
                onStop = onStopPlayback
            )
        }
    }

    if (showGlobalSearchSheet) {
        QuranGlobalSearchSheet(
            query = quranSearchQuery,
            verseResults = quranVerseSearchResults,
            isSearchingVerses = isSearchingQuranVerses,
            allReciters = allRecitersCatalog,
            onQueryChange = onQuranSearchQueryChange,
            onOpenMushafPage = { page ->
                searchJumpCounter++
                pendingSearchJumpPage = searchJumpCounter to page
                onPageChanged(page)
                selectedTab = 0
            },
            onOpenInMuallim = { surahNum ->
                onSelectSurahForAudio(surahNum)
                selectedTab = 1
            },
            onSelectReciter = { reciter ->
                recitersSearchOverride = reciter.nameAr
                selectedTab = 2
            },
            onPlayReciterSample = { reciter ->
                val targetSurah = if (reciter.supportsSurah(quranPrefs.selectedSurahNumber)) {
                    quranPrefs.selectedSurahNumber
                } else {
                    reciter.supportedSurahs.minOrNull() ?: 1
                }
                onSelectSurahForAudio(targetSurah)
                onTogglePlaySurah(reciter, targetSurah)
                recitersSearchOverride = reciter.nameAr
                selectedTab = 2
            },
            onDismiss = { showGlobalSearchSheet = false }
        )
    }
}

@Composable
private fun MushafIllustratedTab(
    quranPrefs: QuranPrefs,
    mushafPagesCache: Map<Int, MushafPageLoadResult>,
    loadingMushafPages: Set<Int>,
    isCachingSurahPages: Boolean,
    mushafOfflineSummary: MushafOfflineSummary,
    mushafOfflineDownloadState: MushafOfflineDownloadState,
    isFullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
    onLoadMushafPage: (Int, Boolean) -> Unit,
    onPageChanged: (Int) -> Unit,
    onToggleNightMode: (Boolean) -> Unit,
    onUpdateAutoScrollSpeed: (Int) -> Unit,
    onToggleBookmarkPage: (Int) -> Unit,
    onCacheSurahPages: (Int) -> Unit,
    onStartMushafOfflineDownload: (MushafOfflineScope, Int) -> Unit,
    onCancelMushafOfflineDownload: () -> Unit,
    onClearMushafOfflineCache: () -> Unit,
    externalJumpRequest: Pair<Int, Int>? = null,
    onExternalJumpHandled: () -> Unit = {}
) {
    val initialIndex = remember { (quranPrefs.lastMushafPage - 1).coerceIn(0, QuranCatalog.TOTAL_MUSHAF_PAGES - 1) }
    val pagerState = rememberPagerState(
        initialPage = initialIndex,
        pageCount = { QuranCatalog.TOTAL_MUSHAF_PAGES }
    )
    val continuousListState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var showSurahIndex by remember { mutableStateOf(false) }
    var showPageJumpDialog by remember { mutableStateOf(false) }
    var showOfflineDownloadSheet by remember { mutableStateOf(false) }
    var isContinuousVerticalMode by remember { mutableStateOf(false) }
    var continuousReady by remember { mutableStateOf(false) }
    var isAutoScrolling by remember { mutableStateOf(false) }
    var localSpeed by remember(quranPrefs.mushafAutoScrollSpeed) {
        mutableIntStateOf(quranPrefs.mushafAutoScrollSpeed.coerceIn(1, 5))
    }
    var pngZoomScale by remember { mutableFloatStateOf(1f) }
    var showFullscreenOverlay by remember { mutableStateOf(true) }

    LaunchedEffect(isFullscreen) {
        if (isFullscreen) {
            showFullscreenOverlay = true
        }
    }

    val applyZoomScale: (Float) -> Unit = { target ->
        pngZoomScale = target.coerceIn(1f, 3f)
    }

    val currentPage = if (isContinuousVerticalMode && continuousReady) {
        (continuousListState.firstVisibleItemIndex + 1).coerceIn(1, QuranCatalog.TOTAL_MUSHAF_PAGES)
    } else {
        pagerState.currentPage + 1
    }
    val currentSurah = QuranCatalog.findSurahForPage(currentPage)
    val currentJuz = QuranCatalog.findJuzForPage(currentPage)
    val isBookmarked = quranPrefs.bookmarkedPages.contains(currentPage)

    LaunchedEffect(currentPage) {
        pngZoomScale = 1f
    }

    val speedDpPerSec = when (localSpeed.coerceIn(1, 5)) {
        1 -> 9f
        2 -> 16f
        3 -> 25f
        4 -> 38f
        else -> 56f
    }
    val speedPxPerSec = with(density) { speedDpPerSec.dp.toPx() }
    val speedLabelAr = when (localSpeed.coerceIn(1, 5)) {
        1 -> "بطيء (١)"
        2 -> "هادئ (٢)"
        3 -> "متوسط (٣)"
        4 -> "سريع (٤)"
        else -> "أسرع (٥)"
    }

    val selectSpeedAndScroll: (Int) -> Unit = { chosen ->
        val clamped = chosen.coerceIn(1, 5)
        localSpeed = clamped
        onUpdateAutoScrollSpeed(clamped)
        isContinuousVerticalMode = true
        isAutoScrolling = true
    }

    val jumpToPage: (Int) -> Unit = { targetPage ->
        val idx = (targetPage - 1).coerceIn(0, QuranCatalog.TOTAL_MUSHAF_PAGES - 1)
        scope.launch {
            pagerState.scrollToPage(idx)
            if (isContinuousVerticalMode) {
                continuousListState.scrollToItem(idx)
            }
        }
    }

    LaunchedEffect(externalJumpRequest) {
        externalJumpRequest?.let { (_, page) ->
            jumpToPage(page)
            onExternalJumpHandled()
        }
    }

    // Keep HorizontalPager page sync + prefetch
    LaunchedEffect(pagerState, isContinuousVerticalMode) {
        if (isContinuousVerticalMode) return@LaunchedEffect
        snapshotFlow { pagerState.currentPage + 1 }
            .distinctUntilChanged()
            .collect { page ->
                onPageChanged(page)
                onLoadMushafPage(page, false)
                if (page < QuranCatalog.TOTAL_MUSHAF_PAGES) {
                    onLoadMushafPage(page + 1, false)
                }
            }
    }

    // Sync continuous list scroll position when entering continuous vertical mode & keep pager synced
    LaunchedEffect(isContinuousVerticalMode) {
        if (isContinuousVerticalMode) {
            continuousReady = false
            val targetIdx = pagerState.currentPage.coerceIn(0, QuranCatalog.TOTAL_MUSHAF_PAGES - 1)
            continuousListState.scrollToItem(targetIdx)
            continuousReady = true
        } else {
            continuousReady = false
        }
    }

    LaunchedEffect(continuousListState, continuousReady) {
        if (!continuousReady) return@LaunchedEffect
        snapshotFlow { continuousListState.firstVisibleItemIndex + 1 }
            .distinctUntilChanged()
            .collect { page ->
                val clampedPage = page.coerceIn(1, QuranCatalog.TOTAL_MUSHAF_PAGES)
                onPageChanged(clampedPage)
                pagerState.scrollToPage(clampedPage - 1)
                onLoadMushafPage(clampedPage, false)
                if (clampedPage < QuranCatalog.TOTAL_MUSHAF_PAGES) {
                    onLoadMushafPage(clampedPage + 1, false)
                }
                if (clampedPage + 1 < QuranCatalog.TOTAL_MUSHAF_PAGES) {
                    onLoadMushafPage(clampedPage + 2, false)
                }
            }
    }

    // Smooth 60fps continuous upward electronic-Mushaf auto-scroll loop with sub-pixel accumulator
    LaunchedEffect(isAutoScrolling, continuousReady, speedPxPerSec) {
        if (!isAutoScrolling || !continuousReady) return@LaunchedEffect
        var lastTickNs = System.nanoTime()
        var pendingPx = 0f
        while (isActive && isAutoScrolling && continuousReady) {
            delay(16L)
            val nowNs = System.nanoTime()
            val dtSec = ((nowNs - lastTickNs).coerceIn(0L, 100_000_000L)) / 1_000_000_000f
            lastTickNs = nowNs
            if (!continuousListState.isScrollInProgress) {
                pendingPx += speedPxPerSec * dtSec
                if (pendingPx >= 1f) {
                    val step = floor(pendingPx.toDouble()).toFloat()
                    pendingPx -= step
                    val consumed = continuousListState.dispatchRawDelta(step)
                    if (consumed == 0f && !continuousListState.canScrollForward) {
                        isAutoScrolling = false
                    }
                }
            }
        }
    }

    // True pitch-black inversion filter for scanned Mushaf PNGs matching #000000 AMOLED background
    val nightInvertFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    val pageSurfaceBg = if (quranPrefs.nightMode) Color.Black else Color(0xFFFDF8EC)
    val borderOrnament = if (quranPrefs.nightMode) Color(0xFF7298CC) else Color(0xFFC5A25D)
    val inkColor = if (quranPrefs.nightMode) Color.White else Color(0xFF1F231E)
    val zoomPercent = ((pngZoomScale * 100f).toInt()).coerceIn(100, 300)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pageSurfaceBg)
    ) {
        // Mushaf Toolbar (hidden automatically when expanded to full phone screen)
        if (!isFullscreen) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mushaf_toolbar")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showSurahIndex = true }
                                .testTag("quran_surah_picker_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "سورة ${currentSurah.nameAr}",
                                        fontFamily = AttachedMushafFontFamily,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "جزء $currentJuz • ${currentSurah.revelationLabelAr} • المصحف المصور",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "فهرس السور",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.82f),
                            modifier = Modifier
                                .clickable { showPageJumpDialog = true }
                                .testTag("quran_page_jump_btn")
                        ) {
                            Text(
                                text = "ص $currentPage/${QuranCatalog.TOTAL_MUSHAF_PAGES}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp)
                            )
                        }

                        IconButton(
                            onClick = { onToggleBookmarkPage(currentPage) },
                            modifier = Modifier.size(40.dp).testTag("quran_bookmark_btn")
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "حفظ علامة الصفحة",
                                tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = { onToggleNightMode(!quranPrefs.nightMode) },
                            modifier = Modifier.size(40.dp).testTag("quran_night_toggle")
                        ) {
                            Icon(
                                imageVector = if (quranPrefs.nightMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = if (quranPrefs.nightMode) "وضع القراءة النهاري" else "وضع القراءة الليلي الأسود",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        IconButton(
                            onClick = onToggleFullscreen,
                            modifier = Modifier.size(40.dp).testTag("mushaf_fullscreen_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fullscreen,
                                contentDescription = "تكبير بكامل شاشة الهاتف",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Quick reading actions strip (horizontally scrollable on compact screens)
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            Surface(
                                shape = CircleShape,
                                color = if (isAutoScrolling) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                },
                                onClick = {
                                    if (isAutoScrolling) {
                                        isAutoScrolling = false
                                    } else {
                                        isContinuousVerticalMode = true
                                        isAutoScrolling = true
                                    }
                                },
                                modifier = Modifier.testTag("mushaf_auto_scroll_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isAutoScrolling) Icons.Default.Pause else Icons.Default.VerticalAlignTop,
                                        contentDescription = "تمرير الصفحة للأعلى تلقائياً",
                                        tint = if (isAutoScrolling) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isAutoScrolling) "إيقاف التمرير" else "تمرير تلقائي",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isAutoScrolling) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        if (isContinuousVerticalMode) {
                            item {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                                    onClick = {
                                        isAutoScrolling = false
                                        isContinuousVerticalMode = false
                                    },
                                    modifier = Modifier.testTag("mushaf_page_mode_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ViewCarousel,
                                            contentDescription = "العودة لتقليب الصفحات",
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "صفحات",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Surface(
                                shape = CircleShape,
                                color = if (mushafOfflineSummary.isFullIllustratedOffline) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f)
                                },
                                onClick = { showOfflineDownloadSheet = true },
                                modifier = Modifier.testTag("mushaf_offline_pill_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (mushafOfflineSummary.isFullIllustratedOffline) {
                                            Icons.Default.OfflinePin
                                        } else {
                                            Icons.Default.CloudDownload
                                        },
                                        contentDescription = "إدارة تحميل المصحف بدون نت",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = if (mushafOfflineSummary.isFullIllustratedOffline) {
                                            "بدون نت ✓"
                                        } else if (mushafOfflineSummary.cachedImagePages > 0) {
                                            "${mushafOfflineSummary.cachedImagePages}/٦٠٤"
                                        } else {
                                            "بدون نت"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        item {
                            IconButton(
                                onClick = { showOfflineDownloadSheet = true },
                                modifier = Modifier.size(34.dp).testTag("quran_cache_surah_btn")
                            ) {
                                if (isCachingSurahPages || mushafOfflineDownloadState.isRunning) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.DownloadForOffline,
                                        contentDescription = "تحميل المصحف للعمل بدون نت",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Dedicated Illustrated Mushaf Page Zoom & Fullscreen Bar
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "تكبير الصفحة:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                enabled = pngZoomScale > 1.01f,
                                onClick = { applyZoomScale(pngZoomScale - 0.25f) },
                                modifier = Modifier
                                    .height(30.dp)
                                    .width(38.dp)
                                    .testTag("mushaf_zoom_minus")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "−",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (pngZoomScale > 1.01f) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                                    )
                                }
                            }

                            Text(
                                text = "${QuranTextFormatter.toArabicIndicDigits(zoomPercent)}٪",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("mushaf_zoom_label")
                            )

                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                enabled = pngZoomScale < 2.99f,
                                onClick = { applyZoomScale(pngZoomScale + 0.25f) },
                                modifier = Modifier
                                    .height(30.dp)
                                    .width(38.dp)
                                    .testTag("mushaf_zoom_plus")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "+",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (pngZoomScale < 2.99f) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                                onClick = onToggleFullscreen,
                                modifier = Modifier.height(30.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Fullscreen,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "ملء الشاشة",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Always-visible Electronic Mushaf Speed Bar: 1, 2, 3, 4, 5
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isAutoScrolling) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f)
                        },
                        border = BorderStroke(
                            0.8.dp,
                            if (isAutoScrolling) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mushaf_auto_scroll_controls")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = if (isAutoScrolling) speedLabelAr else "سرعة التمرير:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isAutoScrolling) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            (1..5).forEach { speedValue ->
                                val isSelected = localSpeed == speedValue
                                Surface(
                                    shape = CircleShape,
                                    color = when {
                                        isSelected && isAutoScrolling -> MaterialTheme.colorScheme.primary
                                        isSelected -> MaterialTheme.colorScheme.secondaryContainer
                                        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    onClick = { selectSpeedAndScroll(speedValue) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .testTag("mushaf_speed_$speedValue")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$speedValue",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                isSelected && isAutoScrolling -> MaterialTheme.colorScheme.onPrimary
                                                isSelected -> MaterialTheme.colorScheme.onSecondaryContainer
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (mushafOfflineDownloadState.isRunning) {
                        Spacer(modifier = Modifier.height(4.dp))
                        val total = mushafOfflineDownloadState.totalPages.coerceAtLeast(1)
                        val fraction = (mushafOfflineDownloadState.completedPages.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showOfflineDownloadSheet = true }
                                .testTag("mushaf_download_progress_bar")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "جاري حفظ المصحف بدون نت: ${mushafOfflineDownloadState.completedPages} / $total صفحة",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    LinearProgressIndicator(
                                        progress = { fraction },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                IconButton(
                                    onClick = onCancelMushafOfflineDownload,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Stop,
                                        contentDescription = "إيقاف التحميل مؤقتاً",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Edge-to-Edge Mushaf Viewport (fills 100% of phone screen when isFullscreen == true)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(pageSurfaceBg)
                .clipToBounds()
                .twoFingerPinchZoom { zoomFactor ->
                    applyZoomScale(pngZoomScale * zoomFactor)
                }
                .pointerInput(isFullscreen) {
                    detectTapGestures(
                        onTap = {
                            if (isFullscreen) {
                                showFullscreenOverlay = !showFullscreenOverlay
                            }
                        },
                        onDoubleTap = {
                            pngZoomScale = if (pngZoomScale > 1.25f) 1f else 1.85f
                        }
                    )
                }
        ) {
            if (isContinuousVerticalMode) {
                LazyColumn(
                    state = continuousListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("mushaf_continuous_list")
                ) {
                    items(
                        count = QuranCatalog.TOTAL_MUSHAF_PAGES,
                        key = { idx -> idx + 1 }
                    ) { pageIdx ->
                        val pageNum = pageIdx + 1
                        val pageSurah = QuranCatalog.findSurahForPage(pageNum)
                        val pageJuz = QuranCatalog.findJuzForPage(pageNum)
                        val result = mushafPagesCache[pageNum]
                        val isLoading = loadingMushafPages.contains(pageNum)

                        LaunchedEffect(pageNum) {
                            onLoadMushafPage(pageNum, false)
                            if (pageNum < QuranCatalog.TOTAL_MUSHAF_PAGES) {
                                onLoadMushafPage(pageNum + 1, false)
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(pageSurfaceBg)
                        ) {
                            // Minimal page separator header in normal mode; pure edge-to-edge Mushaf in fullscreen
                            if (!isFullscreen) {
                                Surface(
                                    color = borderOrnament.copy(alpha = 0.14f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 3.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "سورة ${pageSurah.nameAr}",
                                            fontFamily = AttachedMushafFontFamily,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = inkColor
                                        )
                                        Text(
                                            text = "جزء $pageJuz • صفحة $pageNum",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = inkColor.copy(alpha = 0.78f)
                                        )
                                    }
                                }
                            }

                            when (result) {
                                is MushafPageLoadResult.ImageReady -> {
                                    Image(
                                        bitmap = result.bitmap.asImageBitmap(),
                                        contentDescription = "صفحة $pageNum من المصحف الشريف - سورة ${pageSurah.nameAr}",
                                        contentScale = ContentScale.FillWidth,
                                        colorFilter = if (quranPrefs.nightMode) nightInvertFilter else null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .graphicsLayer(
                                                scaleX = pngZoomScale,
                                                scaleY = pngZoomScale
                                            )
                                            .testTag("mushaf_illustrated_page_$pageNum")
                                    )
                                }

                                is MushafPageLoadResult.OfflinePlaceholder -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(340.dp)
                                            .padding(24.dp)
                                            .testTag("mushaf_offline_placeholder_$pageNum"),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "صفحة $pageNum — سورة ${pageSurah.nameAr}",
                                            fontFamily = AttachedMushafFontFamily,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = inkColor
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = result.errorMessageAr,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = inkColor.copy(alpha = 0.78f),
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { onLoadMushafPage(pageNum, true) }) {
                                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("إعادة تحميل")
                                            }
                                            OutlinedButton(onClick = { showOfflineDownloadSheet = true }) {
                                                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("تحميل بدون نت")
                                            }
                                        }
                                    }
                                }

                                null -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(480.dp),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        if (isLoading) {
                                            CircularProgressIndicator(color = Color(0xFF4AD2E8))
                                            Spacer(modifier = Modifier.height(10.dp))
                                        }
                                        Text(
                                            text = "جاري عرض صفحة $pageNum (سورة ${pageSurah.nameAr})",
                                            fontFamily = AttachedMushafFontFamily,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = inkColor
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = borderOrnament.copy(alpha = 0.35f), thickness = 1.dp)
                        }
                    }
                }
            } else {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("quran_mushaf_pager")
                ) { pageIdx ->
                    val pageNum = pageIdx + 1
                    val pageSurah = QuranCatalog.findSurahForPage(pageNum)
                    val result = mushafPagesCache[pageNum]
                    val isLoading = loadingMushafPages.contains(pageNum)
                    val pageScrollState = rememberScrollState()

                    Surface(
                        color = pageSurfaceBg,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            when (result) {
                                is MushafPageLoadResult.ImageReady -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(pageScrollState),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Image(
                                            bitmap = result.bitmap.asImageBitmap(),
                                            contentDescription = "صفحة $pageNum من المصحف الشريف - سورة ${pageSurah.nameAr}",
                                            contentScale = ContentScale.FillWidth,
                                            colorFilter = if (quranPrefs.nightMode) nightInvertFilter else null,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .graphicsLayer(
                                                    scaleX = pngZoomScale,
                                                    scaleY = pngZoomScale
                                                )
                                                .testTag("mushaf_illustrated_page_$pageNum")
                                        )
                                    }
                                }

                                is MushafPageLoadResult.OfflinePlaceholder -> {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(24.dp)
                                            .testTag("mushaf_offline_placeholder_$pageNum"),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "صفحة $pageNum — سورة ${pageSurah.nameAr}",
                                            fontFamily = AttachedMushafFontFamily,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = inkColor
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = result.errorMessageAr,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = inkColor.copy(alpha = 0.78f),
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Button(onClick = { onLoadMushafPage(pageNum, true) }) {
                                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("إعادة تحميل الصفحة")
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        OutlinedButton(onClick = { showOfflineDownloadSheet = true }) {
                                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("تحميل المصحف للعمل بدون نت")
                                        }
                                    }
                                }

                                null -> {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        if (isLoading) {
                                            CircularProgressIndicator(color = Color(0xFF4AD2E8))
                                            Spacer(modifier = Modifier.height(12.dp))
                                        }
                                        Text(
                                            text = "جاري عرض صفحة $pageNum (سورة ${pageSurah.nameAr})",
                                            fontFamily = AttachedMushafFontFamily,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = inkColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Translucent Floating Pill Overlay inside True Fullscreen Mode (tap anywhere to toggle visibility)
            androidx.compose.animation.AnimatedVisibility(
                visible = isFullscreen && showFullscreenOverlay,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xD9101620),
                    border = BorderStroke(1.dp, Color(0xFF7298CC).copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("mushaf_fullscreen_overlay_bar")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = onToggleFullscreen,
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("mushaf_exit_fullscreen_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FullscreenExit,
                                    contentDescription = "إنهاء ملء الشاشة",
                                    tint = Color(0xFF4AD2E8)
                                )
                            }

                            Text(
                                text = "سورة ${currentSurah.nameAr} • ص ${QuranTextFormatter.toArabicIndicDigits(currentPage)}",
                                fontFamily = AttachedMushafFontFamily,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            IconButton(
                                onClick = { if (currentPage > 1) jumpToPage(currentPage - 1) },
                                enabled = currentPage > 1,
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("mushaf_fs_prev_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "الصفحة السابقة",
                                    tint = if (currentPage > 1) Color.White else Color.White.copy(alpha = 0.35f)
                                )
                            }

                            IconButton(
                                onClick = { if (currentPage < QuranCatalog.TOTAL_MUSHAF_PAGES) jumpToPage(currentPage + 1) },
                                enabled = currentPage < QuranCatalog.TOTAL_MUSHAF_PAGES,
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("mushaf_fs_next_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "الصفحة التالية",
                                    tint = if (currentPage < QuranCatalog.TOTAL_MUSHAF_PAGES) Color.White else Color.White.copy(alpha = 0.35f)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                enabled = pngZoomScale > 1.01f,
                                onClick = { applyZoomScale(pngZoomScale - 0.25f) },
                                modifier = Modifier
                                    .height(30.dp)
                                    .width(40.dp)
                                    .testTag("mushaf_fs_zoom_minus")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "−",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            Text(
                                text = "${QuranTextFormatter.toArabicIndicDigits(zoomPercent)}٪",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF4AD2E8),
                                modifier = Modifier.testTag("mushaf_fs_zoom_label")
                            )

                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                enabled = pngZoomScale < 2.99f,
                                onClick = { applyZoomScale(pngZoomScale + 0.25f) },
                                modifier = Modifier
                                    .height(30.dp)
                                    .width(40.dp)
                                    .testTag("mushaf_fs_zoom_plus")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "+",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = if (isAutoScrolling) Color(0xFF4AD2E8) else Color.White.copy(alpha = 0.14f),
                                onClick = {
                                    if (isAutoScrolling) {
                                        isAutoScrolling = false
                                    } else {
                                        isContinuousVerticalMode = true
                                        isAutoScrolling = true
                                    }
                                },
                                modifier = Modifier
                                    .height(30.dp)
                                    .testTag("mushaf_fs_auto_scroll_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isAutoScrolling) Icons.Default.Pause else Icons.Default.VerticalAlignTop,
                                        contentDescription = "تمرير تلقائي",
                                        tint = if (isAutoScrolling) Color.Black else Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = if (isAutoScrolling) "إيقاف" else "تمرير",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isAutoScrolling) Color.Black else Color.White
                                    )
                                }
                            }

                            IconButton(
                                onClick = { onToggleNightMode(!quranPrefs.nightMode) },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("mushaf_fs_night_toggle")
                            ) {
                                Icon(
                                    imageVector = if (quranPrefs.nightMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = "تبديل الإضاءة",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Prev / Next Mushaf Page Strip (hidden when expanded to full phone screen)
        if (!isFullscreen) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mushaf_bottom_nav_strip")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            if (currentPage > 1) jumpToPage(currentPage - 1)
                        },
                        enabled = currentPage > 1,
                        modifier = Modifier.testTag("mushaf_prev_page_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                        Text("السابقة")
                    }

                    Text(
                        text = "صفحة $currentPage من ${QuranCatalog.TOTAL_MUSHAF_PAGES}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    TextButton(
                        onClick = {
                            if (currentPage < QuranCatalog.TOTAL_MUSHAF_PAGES) jumpToPage(currentPage + 1)
                        },
                        enabled = currentPage < QuranCatalog.TOTAL_MUSHAF_PAGES,
                        modifier = Modifier.testTag("mushaf_next_page_btn")
                    ) {
                        Text("التالية")
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                    }
                }
            }
        }
    }

    if (showSurahIndex) {
        SurahIndexSheet(
            titleAr = "فهرس المصحف الشريف (١١٤ سورة)",
            bookmarkedPages = quranPrefs.bookmarkedPages,
            selectedSurahNumber = currentSurah.number,
            onSelectSurah = { surah -> jumpToPage(surah.startPage) },
            onJumpToPage = { page -> jumpToPage(page) },
            onDismiss = { showSurahIndex = false }
        )
    }

    if (showPageJumpDialog) {
        PageJumpDialog(
            currentPage = currentPage,
            onConfirmPage = { page -> jumpToPage(page) },
            onDismiss = { showPageJumpDialog = false }
        )
    }

    if (showOfflineDownloadSheet) {
        MushafOfflineSheet(
            currentPage = currentPage,
            summary = mushafOfflineSummary,
            downloadState = mushafOfflineDownloadState,
            onStartDownload = { chosenScope ->
                onStartMushafOfflineDownload(chosenScope, currentPage)
            },
            onCancelDownload = onCancelMushafOfflineDownload,
            onClearCache = onClearMushafOfflineCache,
            onDismiss = { showOfflineDownloadSheet = false }
        )
    }
}

@Composable
private fun RecitersDownloadTab(
    allReciters: List<QuranReciter>,
    isLoadingAllReciters: Boolean,
    selectedSurahNumber: Int,
    downloadedSurahs: Map<String, DownloadedSurahEntity>,
    playbackState: QuranPlaybackState,
    downloadProgress: Map<String, Float>,
    downloadErrors: Map<String, String>,
    batchDownloadState: BatchRecitersDownloadState,
    searchQueryOverride: String? = null,
    onSearchQueryOverrideHandled: () -> Unit = {},
    onLoadAllReciters: (Boolean) -> Unit = {},
    onSelectSurah: (Int) -> Unit,
    onTogglePlaySurah: (QuranReciter, Int) -> Unit,
    onDownloadSurah: (QuranReciter, Int) -> Unit,
    onDownloadAllNewReciters: (Int) -> Unit,
    onCancelBatchDownload: () -> Unit,
    onDeleteDownloadedSurah: (String, Int) -> Unit
) {
    var filterMode by remember { mutableIntStateOf(1) } // 0 = New Reciters, 1 = All Reciters, 2 = Offline Ready
    var showAudioSurahSheet by remember { mutableStateOf(false) }
    var reciterSearchQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        onLoadAllReciters(false)
    }

    LaunchedEffect(searchQueryOverride) {
        if (searchQueryOverride != null) {
            reciterSearchQuery = searchQueryOverride
            filterMode = 1
            onSearchQueryOverrideHandled()
        }
    }

    val selectedSurah = QuranCatalog.findSurah(selectedSurahNumber)
    val newRecitersCount = QuranCatalog.newReciters.size
    val quickSurahs = remember { listOf(1, 2, 18, 36, 55, 67, 112, 114).map { QuranCatalog.findSurah(it) } }

    val displayedReciters = remember(allReciters, filterMode, downloadedSurahs, reciterSearchQuery) {
        val normQuery = QuranTextFormatter.normalizeArabicForSearch(reciterSearchQuery)
        val baseList = when {
            normQuery.isNotEmpty() && filterMode != 2 -> allReciters
            filterMode == 0 -> allReciters.filter { it.isNewReciter }
            filterMode == 2 -> allReciters.filter { reciter ->
                downloadedSurahs.keys.any { key -> key.startsWith("${reciter.id}_") }
            }
            else -> allReciters
        }
        if (normQuery.isEmpty()) {
            baseList
        } else {
            baseList.filter { reciter ->
                QuranTextFormatter.normalizeArabicForSearch(reciter.nameAr).contains(normQuery) ||
                    QuranTextFormatter.normalizeArabicForSearch(reciter.styleAr).contains(normQuery) ||
                    QuranTextFormatter.normalizeArabicForSearch(reciter.countryOrMosqueAr).contains(normQuery)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Pinned Search & Refresh Bar for all reciters
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = reciterSearchQuery,
                onValueChange = { reciterSearchQuery = it },
                placeholder = { Text("ابحث باسم المقرئ أو الرواية (${allReciters.size})...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (reciterSearchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { reciterSearchQuery = "" },
                            modifier = Modifier.testTag("reciters_search_clear_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("reciters_search_input")
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                IconButton(
                    onClick = { onLoadAllReciters(true) },
                    enabled = !isLoadingAllReciters,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("reciters_refresh_btn")
                ) {
                    if (isLoadingAllReciters) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "تحديث قائمة جميع المقرئين",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("reciters_download_list"),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Featured Batch Downloader for All New Reciters (hidden only while actively filtering with text)
            if (reciterSearchQuery.isBlank()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_reciters_batch_card")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "تحميل أصوات جميع المقرئين الجدد",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "اختر السورة وحمّلها دفعة واحدة بصوت $newRecitersCount من أبرز القراء الجدد",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Surah chooser bar
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showAudioSurahSheet = true }
                                    .testTag("audio_surah_picker_btn")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "السورة المختارة: سورة ${selectedSurah.nameAr} (${selectedSurah.number})",
                                        fontFamily = AmiriFontFamily,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "تغيير السورة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Icon(
                                            Icons.Default.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(quickSurahs, key = { it.number }) { s ->
                                    FilterChip(
                                        selected = s.number == selectedSurahNumber,
                                        onClick = { onSelectSurah(s.number) },
                                        label = { Text(s.nameAr) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            if (batchDownloadState.isRunning) {
                                val fraction = if (batchDownloadState.totalCount > 0) {
                                    batchDownloadState.completedCount.toFloat() / batchDownloadState.totalCount.toFloat()
                                } else {
                                    0f
                                }
                                LinearProgressIndicator(
                                    progress = { fraction },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${batchDownloadState.currentReciterNameAr} (${batchDownloadState.completedCount}/${batchDownloadState.totalCount})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(onClick = onCancelBatchDownload) {
                                        Text("إلغاء")
                                    }
                                }
                            } else {
                                Button(
                                    onClick = { onDownloadAllNewReciters(selectedSurahNumber) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("download_all_new_reciters_btn")
                                ) {
                                    Icon(Icons.Default.DownloadForOffline, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("تحميل سورة ${selectedSurah.nameAr} لجميع المقرئين الجدد ($newRecitersCount)")
                                }
                            }

                            batchDownloadState.summaryMessageAr?.let { summary ->
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = summary,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = filterMode == 1 && reciterSearchQuery.isBlank(),
                            onClick = {
                                filterMode = 1
                                reciterSearchQuery = ""
                            },
                            label = { Text("جميع القراء (${allReciters.size})") },
                            modifier = Modifier.testTag("filter_all_reciters")
                        )
                    }
                    item {
                        FilterChip(
                            selected = filterMode == 0 && reciterSearchQuery.isBlank(),
                            onClick = {
                                filterMode = 0
                                reciterSearchQuery = ""
                            },
                            label = { Text("المقرئون الجدد ($newRecitersCount)") },
                            modifier = Modifier.testTag("filter_new_reciters")
                        )
                    }
                    item {
                        FilterChip(
                            selected = filterMode == 2,
                            onClick = { filterMode = 2 },
                            label = { Text("المحمل أوفلاين") },
                            modifier = Modifier.testTag("filter_offline_reciters")
                        )
                    }
                }
            }

            if (displayedReciters.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (reciterSearchQuery.isNotBlank()) {
                                    "لا يوجد مقرئ مطابق لـ \"$reciterSearchQuery\""
                                } else {
                                    "لا توجد تلاوات محملة بعد"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (reciterSearchQuery.isNotBlank()) {
                                    "جرّب البحث بالاسم الأول للشيخ أو اضغط زر التحديث أعلاه لجلب الدليل الكامل"
                                } else {
                                    "اضغط على زر التحميل بجانب أي مقرئ أو استخدم التحميل الجماعي أعلاه"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(displayedReciters, key = { it.id }) { reciter ->
                    val key = "${reciter.id}_$selectedSurahNumber"
                    val isDownloaded = downloadedSurahs.containsKey(key)
                    val downloadedCountForReciter = downloadedSurahs.keys.count { it.startsWith("${reciter.id}_") }
                    val progress = downloadProgress[key]
                    val error = downloadErrors[key]
                    val supportsSelectedSurah = reciter.supportsSurah(selectedSurahNumber)
                    val isPlayingThis = playbackState.reciterId == reciter.id &&
                        playbackState.surahNumber == selectedSurahNumber &&
                        (playbackState.isPlaying || playbackState.isPreparing)

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isPlayingThis) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reciter_card_${reciter.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = reciter.nameAr,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (reciter.isNewReciter) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.tertiaryContainer
                                            ) {
                                                Text(
                                                    text = "جديد",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${reciter.styleAr} • ${reciter.countryOrMosqueAr}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (downloadedCountForReciter > 0) {
                                        Text(
                                            text = "السور المحملة لهذا القارئ: $downloadedCountForReciter",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }

                            if (!supportsSelectedSurah && reciter.supportedSurahs.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "هذا التسجيل يضم ${reciter.supportedSurahs.size} سورة ولا يشمل سورة ${selectedSurah.nameAr}. اختر سورة متاحة:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                val sampleSurahs = remember(reciter.id) {
                                    reciter.supportedSurahs.sorted().take(8).map { QuranCatalog.findSurah(it) }
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(sampleSurahs, key = { it.number }) { s ->
                                        FilterChip(
                                            selected = false,
                                            onClick = { onSelectSurah(s.number) },
                                            label = { Text(s.nameAr) }
                                        )
                                    }
                                }
                            }

                            if (progress != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (error != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = error,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalButton(
                                    onClick = { onTogglePlaySurah(reciter, selectedSurahNumber) },
                                    enabled = supportsSelectedSurah,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("reciter_play_${reciter.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingThis) Icons.Default.Stop else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isPlayingThis) "إيقاف" else "استماع")
                                }

                                if (isDownloaded) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Default.OfflinePin,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "محمّل",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onDeleteDownloadedSurah(reciter.id, selectedSurahNumber) },
                                        modifier = Modifier.testTag("reciter_delete_${reciter.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "حذف التلاوة المحملة",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { onDownloadSurah(reciter, selectedSurahNumber) },
                                        enabled = progress == null && supportsSelectedSurah,
                                        modifier = Modifier.testTag("reciter_download_${reciter.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.CloudDownload,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (progress != null) "${(progress * 100).toInt()}%" else "تحميل السورة")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAudioSurahSheet) {
        SurahIndexSheet(
            titleAr = "اختر السورة للتحميل أو الاستماع",
            bookmarkedPages = emptySet(),
            selectedSurahNumber = selectedSurahNumber,
            onSelectSurah = { onSelectSurah(it.number) },
            onJumpToPage = null,
            onDismiss = { showAudioSurahSheet = false }
        )
    }
}

@Composable
private fun QuranMiniPlayerBar(
    playbackState: QuranPlaybackState,
    onStop: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quran_mini_player")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.GraphicEq,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                if (playbackState.errorMessage != null) {
                    Text(
                        text = playbackState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Text(
                        text = "سورة ${playbackState.surahNameAr} • ${playbackState.reciterNameAr}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            playbackState.isPreparing -> "جاري تحضير التلاوة..."
                            playbackState.isOfflineFile -> "تشغيل أوفلاين من الجهاز"
                            else -> "تشغيل أونلاين"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
            IconButton(
                onClick = onStop,
                modifier = Modifier.testTag("quran_mini_player_stop")
            ) {
                Icon(Icons.Default.Stop, contentDescription = "إيقاف التلاوة")
            }
        }
    }
}

@Composable
private fun MuallimMiniPlayerBar(
    state: MuallimPlaybackState,
    onTogglePause: () -> Unit,
    onStop: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("muallim_mini_player")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.RecordVoiceOver,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "المعلم: سورة ${state.surahNameAr} (آية ${state.currentAyah}) • ${state.riwayahTitleAr}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (state.isWaitingStudentEcho) {
                        "دورك الآن في الترديد (${state.echoCountdownSeconds} ث)"
                    } else {
                        state.teacherNameAr
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onTogglePause) {
                Icon(
                    imageVector = if (state.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                    contentDescription = if (state.isPaused) "استئناف" else "إيقاف مؤقت"
                )
            }
            IconButton(onClick = onStop) {
                Icon(Icons.Default.Stop, contentDescription = "إنهاء جلسة المعلم")
            }
        }
    }
}
