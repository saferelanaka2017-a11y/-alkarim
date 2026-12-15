package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.MiqatApplication
import com.example.alarm.DhikrReminderReceiver
import com.example.alarm.DhikrReminderScheduler
import com.example.alarm.PrayerAlarmScheduler
import com.example.alarm.PrayerSilentController
import com.example.data.local.AdhkarRepository
import com.example.data.local.AutoSilentMode
import com.example.data.local.DailyTasbihLogEntity
import com.example.data.local.DhikrCategory
import com.example.data.local.DhikrEntity
import com.example.data.local.DhikrTimerSettings
import com.example.data.local.DownloadedMuezzinEntity
import com.example.data.local.DownloadedSurahEntity
import com.example.data.local.PrayerLogEntity
import com.example.data.local.TasbihStatsEntity
import com.example.data.local.UserPreferencesSnapshot
import com.example.data.model.BackgroundPreset
import com.example.data.model.CalculationMethod
import com.example.data.model.CityLocation
import com.example.data.model.ColorStylePreset
import com.example.data.model.DailyQuizUiState
import com.example.data.model.DayPrayerSchedule
import com.example.data.model.HighLatitudeRule
import com.example.data.model.JuristicMethod
import com.example.data.model.MuezzinCatalog
import com.example.data.model.MuezzinVoice
import com.example.data.model.MuallimTeacherAudio
import com.example.data.model.PrayerAlertMode
import com.example.data.model.PrayerTimingSource
import com.example.data.model.PrayerType
import com.example.data.model.QiraatCatalog
import com.example.data.model.QuranCatalog
import com.example.data.model.QuranReciter
import com.example.data.model.SurahAyahText
import com.example.data.model.ThemeMode
import com.example.data.remote.AppUpdateCheckResult
import com.example.data.remote.AppUpdateChecker
import com.example.data.remote.AppUpdateDownloadState
import com.example.data.remote.AppUpdateDownloader
import com.example.data.remote.AppUpdateSettings
import com.example.data.remote.DailyIslamicQuizRepository
import com.example.data.remote.DailyWisdomUiState
import com.example.data.remote.MushafOfflineDownloadState
import com.example.data.remote.MushafOfflineScope
import com.example.data.remote.MushafOfflineSummary
import com.example.data.remote.MushafPageLoadResult
import com.example.data.remote.OnlinePrayerTimesService
import com.example.data.remote.OnlineSyncResult
import com.example.data.remote.QuranVerseSearchHit
import com.example.data.remote.SimpleQuranAssetProvider
import com.example.domain.PrayerTimesCalculator
import com.example.service.RamadanAlertKind
import com.example.service.RamadanVoiceHelper
import com.example.domain.QiblaCalculator
import com.example.sensor.CompassReading
import com.example.sensor.LocationResult
import com.example.service.AdhanPlaybackService
import com.example.service.AlarmVolumeController
import com.example.service.BatchRecitersDownloadState
import com.example.service.AlafasyAudioDownloadState
import com.example.service.DhikrVoiceManager
import com.example.service.DhikrVoiceProfile
import com.example.service.DhikrVoiceState
import com.example.service.MuallimOfflineDownloadState
import com.example.service.MuallimPlaybackState
import com.example.service.MuezzinPlaybackState
import com.example.data.local.PostAdhanDuaPreset
import com.example.data.local.PostAdhanDuaSettings
import com.example.service.PostAdhanDuaHelper
import com.example.service.QiraatFolderSummary
import com.example.service.QuranPlaybackState
import com.example.widget.MiqatWidgetUpdater
import com.example.worker.AppUpdateScheduler
import com.example.worker.DailyQuizSyncScheduler
import com.example.worker.PrayerWorkScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class MiqatViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MiqatApplication
    private val prefsRepo = app.preferencesRepository
    private val db = app.database
    private val adhkarRepo = app.adhkarRepository
    private val audioManager = app.muezzinAudioManager
    private val quranMushafRepo = app.quranMushafRepository
    private val quranAudioManager = app.quranAudioManager
    private val qiraatRepo = app.qiraatRepository
    private val quranMuallimPlayer = app.quranMuallimPlayer
    private val simpleQuranProvider by lazy { SimpleQuranAssetProvider(app) }
    private val dhikrVoiceManager = app.dhikrVoiceManager
    private val locationHelper = app.locationHelper
    private val compassManager = app.qiblaCompassManager
    private val onlineService = OnlinePrayerTimesService()
    private val appUpdateChecker = AppUpdateChecker()
    private val appUpdateDownloader = AppUpdateDownloader()
    private val dailyQuizRepo = app.dailyQuizRepository
    private val dailyWisdomRepo = app.dailyWisdomRepository

    val preferences: StateFlow<UserPreferencesSnapshot?> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val tickerMillisFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000L)
        }
    }

    val scheduleState: StateFlow<DayPrayerSchedule?> = combine(
        prefsRepo.preferencesFlow,
        tickerMillisFlow
    ) { prefs, nowMillis ->
        PrayerTimesCalculator.calculateWithPreferences(
            prefs = prefs,
            referenceTimeMillis = nowMillis,
            dayOffset = 0
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val dhikrTimerRemainingMillis: StateFlow<Long> = combine(
        prefsRepo.preferencesFlow,
        tickerMillisFlow
    ) { prefs, nowMillis ->
        val next = prefs.dhikrTimer.nextPeriodicTriggerMillis
        if (prefs.dhikrTimer.periodicEnabled && next > nowMillis) next - nowMillis else 0L
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val todayPrayerLogs: StateFlow<Map<String, Boolean>> = scheduleState
        .flatMapLatest { schedule ->
            val key = schedule?.dateKey ?: "none"
            db.prayerLogDao().observeForDate(key).map { logs ->
                logs.associate { it.prayerId to it.completed }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // GPS location detection feedback
    private val _isDetectingLocation = MutableStateFlow(false)
    val isDetectingLocation: StateFlow<Boolean> = _isDetectingLocation

    private val _isSyncingOnline = MutableStateFlow(false)
    val isSyncingOnline: StateFlow<Boolean> = _isSyncingOnline

    private val _isDownloadingShaarawyDua = MutableStateFlow(false)
    val isDownloadingShaarawyDua: StateFlow<Boolean> = _isDownloadingShaarawyDua

    private val _onlineSyncStatus = MutableStateFlow<String?>(null)
    val onlineSyncStatus: StateFlow<String?> = _onlineSyncStatus

    private val _locationMessage = MutableStateFlow<String?>(null)
    val locationMessage: StateFlow<String?> = _locationMessage

    private val _isCheckingAppUpdate = MutableStateFlow(false)
    val isCheckingAppUpdate: StateFlow<Boolean> = _isCheckingAppUpdate

    private val _appUpdateStatusMessage = MutableStateFlow<String?>(null)
    val appUpdateStatusMessage: StateFlow<String?> = _appUpdateStatusMessage

    private val _appUpdateDownloadState = MutableStateFlow<AppUpdateDownloadState>(AppUpdateDownloadState.Idle)
    val appUpdateDownloadState: StateFlow<AppUpdateDownloadState> = _appUpdateDownloadState

    private val _showAutoUpdateDialog = MutableStateFlow(false)
    val showAutoUpdateDialog: StateFlow<Boolean> = _showAutoUpdateDialog

    // Qibla state
    val compassReading: StateFlow<CompassReading> = prefsRepo.preferencesFlow
        .flatMapLatest { prefs ->
            compassManager.observeCompass(prefs.location.latitude, prefs.location.longitude)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CompassReading())

    // Adhkar & Tasbih (backed by Room via AdhkarRepository)
    private val _selectedDhikrCategory = MutableStateFlow<DhikrCategory?>(DhikrCategory.MORNING)
    val selectedDhikrCategory: StateFlow<DhikrCategory?> = _selectedDhikrCategory

    private val _dhikrSearchQuery = MutableStateFlow("")
    val dhikrSearchQuery: StateFlow<String> = _dhikrSearchQuery

    private val _notifiedDhikrPhrase = MutableStateFlow<String?>(null)
    val notifiedDhikrPhrase: StateFlow<String?> = _notifiedDhikrPhrase

    val adhkarList: StateFlow<List<DhikrEntity>> = combine(
        _selectedDhikrCategory.flatMapLatest { category -> adhkarRepo.observeAdhkar(category) },
        _dhikrSearchQuery
    ) { items, query ->
        val trimmed = query.trim()
        if (trimmed.isEmpty()) items
        else items.filter {
            it.arabicText.contains(trimmed, ignoreCase = true) ||
                it.virtueOrSource.contains(trimmed, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dhikrCategoryCounts: StateFlow<Map<String, Int>> = adhkarRepo.observeCategoryCounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val tasbihStats: StateFlow<TasbihStatsEntity> = adhkarRepo.tasbihStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TasbihStatsEntity())

    val dailyTasbihToday: StateFlow<DailyTasbihLogEntity> = combine(
        prefsRepo.preferencesFlow,
        tickerMillisFlow
    ) { prefs, nowMillis ->
        AdhkarRepository.dateKeyFor(prefs.location.timeZoneId, nowMillis)
    }
        .distinctUntilChanged()
        .flatMapLatest { dateKey -> adhkarRepo.observeDailyTasbih(dateKey) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            DailyTasbihLogEntity(dateKey = AdhkarRepository.dateKeyFor())
        )

    val recentDailyTasbihLogs: StateFlow<List<DailyTasbihLogEntity>> =
        adhkarRepo.observeRecentDailyTasbihLogs(limit = 7)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Muezzins
    val downloadedMuezzins: StateFlow<Map<String, DownloadedMuezzinEntity>> =
        db.muezzinDao().observeDownloaded()
            .map { list -> list.associateBy { it.muezzinId } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val playbackState: StateFlow<MuezzinPlaybackState> = audioManager.playbackState
    val dhikrVoiceState: StateFlow<DhikrVoiceState> = dhikrVoiceManager.voiceState
    val alafasyDownloadState: StateFlow<AlafasyAudioDownloadState> = dhikrVoiceManager.alafasyDownloadState
    val downloadProgress: StateFlow<Map<String, Float>> = audioManager.downloadProgress
    val downloadErrors: StateFlow<Map<String, String>> = audioManager.downloadErrors

    // Holy Quran (Illustrated Mushaf + New Reciters Audio)
    val downloadedSurahs: StateFlow<Map<String, DownloadedSurahEntity>> =
        db.quranDownloadDao().observeAll()
            .map { list -> list.associateBy { "${it.reciterId}_${it.surahNumber}" } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val quranPlaybackState: StateFlow<QuranPlaybackState> = quranAudioManager.playbackState
    val quranDownloadProgress: StateFlow<Map<String, Float>> = quranAudioManager.downloadProgress
    val quranDownloadErrors: StateFlow<Map<String, String>> = quranAudioManager.downloadErrors
    val quranBatchDownloadState: StateFlow<BatchRecitersDownloadState> = quranAudioManager.batchState

    private val _mushafPagesCache = MutableStateFlow<Map<Int, MushafPageLoadResult>>(emptyMap())
    val mushafPagesCache: StateFlow<Map<Int, MushafPageLoadResult>> = _mushafPagesCache

    private val _loadingMushafPages = MutableStateFlow<Set<Int>>(emptySet())
    val loadingMushafPages: StateFlow<Set<Int>> = _loadingMushafPages

    private val _isCachingSurahPages = MutableStateFlow(false)
    val isCachingSurahPages: StateFlow<Boolean> = _isCachingSurahPages

    private val _mushafOfflineSummary = MutableStateFlow(MushafOfflineSummary())
    val mushafOfflineSummary: StateFlow<MushafOfflineSummary> = _mushafOfflineSummary

    private val _mushafOfflineDownloadState = MutableStateFlow(MushafOfflineDownloadState())
    val mushafOfflineDownloadState: StateFlow<MushafOfflineDownloadState> = _mushafOfflineDownloadState

    private var mushafOfflineJob: Job? = null

    // Al-Mushaf Al-Muallim across All Qiraat
    val muallimPlaybackState: StateFlow<MuallimPlaybackState> = quranMuallimPlayer.state
    val muallimOfflineDownloadState: StateFlow<MuallimOfflineDownloadState> = quranMuallimPlayer.downloadState
    val muallimOfflineCacheVersion: StateFlow<Int> = quranMuallimPlayer.offlineCacheVersion

    private val _dynamicQiraatTeachers = MutableStateFlow<List<MuallimTeacherAudio>>(emptyList())
    val dynamicQiraatTeachers: StateFlow<List<MuallimTeacherAudio>> = _dynamicQiraatTeachers

    private val _isLoadingQiraatCatalog = MutableStateFlow(false)
    val isLoadingQiraatCatalog: StateFlow<Boolean> = _isLoadingQiraatCatalog

    private val _muallimSurahAyahs = MutableStateFlow<List<SurahAyahText>>(emptyList())
    val muallimSurahAyahs: StateFlow<List<SurahAyahText>> = _muallimSurahAyahs

    private val _isLoadingMuallimAyahs = MutableStateFlow(false)
    val isLoadingMuallimAyahs: StateFlow<Boolean> = _isLoadingMuallimAyahs

    // All Reciters Directory (Curated + Live MP3Quran 200+ catalog) & Global Quran Search
    private val _allRecitersCatalog = MutableStateFlow(QuranCatalog.reciters)
    val allRecitersCatalog: StateFlow<List<QuranReciter>> = _allRecitersCatalog

    private val _isLoadingAllReciters = MutableStateFlow(false)
    val isLoadingAllReciters: StateFlow<Boolean> = _isLoadingAllReciters

    private val _quranSearchQuery = MutableStateFlow("")
    val quranSearchQuery: StateFlow<String> = _quranSearchQuery

    private val _quranVerseSearchResults = MutableStateFlow<List<QuranVerseSearchHit>>(emptyList())
    val quranVerseSearchResults: StateFlow<List<QuranVerseSearchHit>> = _quranVerseSearchResults

    private val _isSearchingQuranVerses = MutableStateFlow(false)
    val isSearchingQuranVerses: StateFlow<Boolean> = _isSearchingQuranVerses

    private var quranSearchJob: Job? = null

    // Daily Islamic Quiz & Daily Updated Wisdom
    private val _dailyQuizState = MutableStateFlow(DailyQuizUiState())
    val dailyQuizState: StateFlow<DailyQuizUiState> = _dailyQuizState

    private val _dailyWisdomState = MutableStateFlow(DailyWisdomUiState())
    val dailyWisdomState: StateFlow<DailyWisdomUiState> = _dailyWisdomState

    private var dailyQuizSyncJob: Job? = null
    private var dailyWisdomSyncJob: Job? = null
    private var quizNetworkCallback: ConnectivityManager.NetworkCallback? = null

    val queuedBackgroundPrayerWorkCount: StateFlow<Int> =
        PrayerWorkScheduler.observeQueuedPrayerWorkCount(app)
            .catch { emit(0) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        if (!Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
            checkForUpdatesAndAutoInstall(
                rawSource = null,
                userInitiated = false,
                openInstallerImmediately = true
            )
            registerDailySyncConnectivityCallback()
        }
        viewModelScope.launch {
            refreshMushafOfflineSummary()
        }
        loadOrAutoRenewDailyQuiz(forceOnline = false)
        loadOrAutoRenewDailyWisdom(forceOnline = false)
    }

    fun detectGpsLocation() {
        if (_isDetectingLocation.value) return
        viewModelScope.launch {
            _isDetectingLocation.value = true
            _locationMessage.value = null
            when (val result = locationHelper.fetchCurrentLocation()) {
                is LocationResult.Success -> {
                    prefsRepo.updateLocation(result.location)
                    val recommendedMethod = CalculationMethod.recommendedForRegion(
                        countryCode = result.countryCode,
                        countryNameAr = result.location.countryAr,
                        latitude = result.location.latitude,
                        longitude = result.location.longitude
                    )
                    prefsRepo.updateCalculationMethod(recommendedMethod)
                    val snapshot = prefsRepo.getSnapshot()
                    if (snapshot.timingSource == PrayerTimingSource.ONLINE_ALADHAN) {
                        syncOnlineForCurrentLocationInternal(snapshot)
                    } else {
                        rescheduleAlarms()
                    }
                    _locationMessage.value =
                        "تم تحديد الموقع عبر GPS: ${result.location.nameAr} (${recommendedMethod.arabicName})"
                }
                is LocationResult.Error -> {
                    _locationMessage.value = result.messageAr
                }
            }
            _isDetectingLocation.value = false
        }
    }

    fun selectCity(city: CityLocation) {
        viewModelScope.launch {
            prefsRepo.updateLocation(city)
            val snapshot = prefsRepo.getSnapshot()
            if (snapshot.timingSource == PrayerTimingSource.ONLINE_ALADHAN) {
                syncOnlineForCurrentLocationInternal(snapshot)
            } else {
                rescheduleAlarms()
            }
            _locationMessage.value = "تم اختيار: ${city.nameAr}"
        }
    }

    fun clearLocationMessage() {
        _locationMessage.value = null
    }

    fun togglePrayerCompleted(dateKey: String, prayerType: PrayerType, currentCompleted: Boolean) {
        viewModelScope.launch {
            db.prayerLogDao().upsert(
                PrayerLogEntity(
                    dateKey = dateKey,
                    prayerId = prayerType.id,
                    completed = !currentCompleted
                )
            )
        }
    }

    fun updatePrayerAlert(
        type: PrayerType,
        mode: PrayerAlertMode,
        preReminderMinutes: Int,
        muezzinId: String? = null,
        updateMuezzin: Boolean = false
    ) {
        viewModelScope.launch {
            prefsRepo.updatePrayerAlert(
                type = type,
                mode = mode,
                preReminderMinutes = preReminderMinutes,
                muezzinId = muezzinId,
                updateMuezzin = updateMuezzin
            )
            rescheduleAlarms()
        }
    }

    fun togglePrayerAdhanEnabled(type: PrayerType, enabled: Boolean) {
        viewModelScope.launch {
            val current = prefsRepo.getSnapshot().alertConfigs[type]
            val newMode = if (enabled) {
                val curMode = current?.mode
                if (curMode == null || curMode == PrayerAlertMode.OFF) PrayerAlertMode.FULL_ADHAN else curMode
            } else {
                PrayerAlertMode.OFF
            }
            prefsRepo.updatePrayerAlert(
                type = type,
                mode = newMode,
                preReminderMinutes = current?.preReminderMinutes ?: 0
            )
            rescheduleAlarms()
        }
    }

    fun updatePrayerMuezzin(type: PrayerType, muezzinId: String?) {
        viewModelScope.launch {
            prefsRepo.updatePrayerMuezzin(type, muezzinId)
            rescheduleAlarms()
        }
    }

    fun updateCalculationMethod(method: CalculationMethod) {
        viewModelScope.launch {
            prefsRepo.updateCalculationMethod(method)
            val snapshot = prefsRepo.getSnapshot()
            if (snapshot.timingSource == PrayerTimingSource.ONLINE_ALADHAN) {
                syncOnlineForCurrentLocationInternal(snapshot)
            } else {
                rescheduleAlarms()
            }
        }
    }

    fun updateJuristicMethod(method: JuristicMethod) {
        viewModelScope.launch {
            prefsRepo.updateJuristicMethod(method)
            val snapshot = prefsRepo.getSnapshot()
            if (snapshot.timingSource == PrayerTimingSource.ONLINE_ALADHAN) {
                syncOnlineForCurrentLocationInternal(snapshot)
            } else {
                rescheduleAlarms()
            }
        }
    }

    fun updateHighLatitudeRule(rule: HighLatitudeRule) {
        viewModelScope.launch {
            prefsRepo.updateHighLatitudeRule(rule)
            rescheduleAlarms()
        }
    }

    fun updateTimingSource(source: PrayerTimingSource) {
        viewModelScope.launch {
            prefsRepo.updateTimingSource(source)
            val snapshot = prefsRepo.getSnapshot()
            if (source == PrayerTimingSource.ONLINE_ALADHAN) {
                syncOnlineForCurrentLocationInternal(snapshot)
            } else {
                _onlineSyncStatus.value = null
                rescheduleAlarms()
            }
        }
    }

    fun syncOnlinePrayerTimesNow() {
        if (_isSyncingOnline.value) return
        viewModelScope.launch {
            val snapshot = prefsRepo.getSnapshot()
            if (snapshot.timingSource != PrayerTimingSource.ONLINE_ALADHAN) {
                prefsRepo.updateTimingSource(PrayerTimingSource.ONLINE_ALADHAN)
            }
            syncOnlineForCurrentLocationInternal(prefsRepo.getSnapshot())
        }
    }

    fun searchAndSelectOnlineCity(cityName: String, countryName: String, onDone: (Boolean) -> Unit = {}) {
        if (_isSyncingOnline.value) return
        viewModelScope.launch {
            _isSyncingOnline.value = true
            _onlineSyncStatus.value = "جاري البحث وجلب مواقيت المنطقة أونلاين..."
            val snapshot = prefsRepo.getSnapshot()
            when (
                val result = onlineService.fetchRegionByCityQuery(
                    cityName = cityName,
                    countryName = countryName,
                    method = snapshot.calculationMethod,
                    juristic = snapshot.juristicMethod
                )
            ) {
                is OnlineSyncResult.Success -> {
                    result.resolvedLocation?.let { prefsRepo.updateLocation(it) }
                    prefsRepo.updateTimingSource(PrayerTimingSource.ONLINE_ALADHAN)
                    prefsRepo.saveOnlineCache(result.cache)
                    rescheduleAlarms()
                    val msg = "تم جلب مواقيت ${result.resolvedLocation?.nameAr ?: cityName} أونلاين بنجاح"
                    _onlineSyncStatus.value = msg
                    _locationMessage.value = msg
                    onDone(true)
                }
                is OnlineSyncResult.Error -> {
                    _onlineSyncStatus.value = result.messageAr
                    _locationMessage.value = result.messageAr
                    onDone(false)
                }
            }
            _isSyncingOnline.value = false
        }
    }

    fun updatePrayerOffset(type: PrayerType, minutes: Int) {
        viewModelScope.launch {
            prefsRepo.updatePrayerOffset(type, minutes)
            rescheduleAlarms()
        }
    }

    fun updateAutoDstEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateAutoDstEnabled(enabled)
            rescheduleAlarms()
            _locationMessage.value = if (enabled) {
                "تم تفعيل التوقيت الصيفي والشتوي أوتوماتيكياً حسب المنطقة"
            } else {
                "تم التحويل إلى الضبط اليدوي للتوقيت الصيفي والشتوي"
            }
        }
    }

    fun updateDstOffsetMinutes(minutes: Int) {
        viewModelScope.launch {
            prefsRepo.updateDstOffsetMinutes(minutes)
            rescheduleAlarms()
        }
    }

    fun resetManualPrayerOffsets() {
        viewModelScope.launch {
            prefsRepo.resetManualOffsets()
            rescheduleAlarms()
            _locationMessage.value = "تم إعادة ضبط التعديلات اليدوية للمواقيت"
        }
    }

    private suspend fun syncOnlineForCurrentLocationInternal(snapshot: UserPreferencesSnapshot) {
        _isSyncingOnline.value = true
        _onlineSyncStatus.value = "جاري مزامنة مواقيت ${snapshot.location.nameAr}..."
        when (
            val result = onlineService.fetchTimingsByCoordinates(
                location = snapshot.location,
                method = snapshot.calculationMethod,
                juristic = snapshot.juristicMethod
            )
        ) {
            is OnlineSyncResult.Success -> {
                prefsRepo.saveOnlineCache(result.cache)
                rescheduleAlarms()
                _onlineSyncStatus.value = "تمت المزامنة: ${result.cache.authorityName}"
            }
            is OnlineSyncResult.Error -> {
                rescheduleAlarms()
                _onlineSyncStatus.value = result.messageAr
            }
        }
        _isSyncingOnline.value = false
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.updateThemeMode(mode) }
    }

    fun updateColorStyle(style: ColorStylePreset) {
        viewModelScope.launch {
            prefsRepo.updateColorStyle(style)
            MiqatWidgetUpdater.updateAll(app)
        }
    }

    fun updateBackgroundPreset(preset: BackgroundPreset) {
        viewModelScope.launch { prefsRepo.updateBackgroundPreset(preset) }
    }

    fun cycleNextBackgroundPreset() {
        viewModelScope.launch {
            val current = prefsRepo.getSnapshot().appearance.backgroundPreset
            val presets = BackgroundPreset.entries
            val next = presets[(presets.indexOf(current) + 1) % presets.size]
            prefsRepo.updateBackgroundPreset(next)
        }
    }

    fun updateBackgroundDimOpacity(opacity: Float) {
        viewModelScope.launch { prefsRepo.updateBackgroundDimOpacity(opacity) }
    }

    fun updateUse24HourFormat(use24h: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateUse24HourFormat(use24h)
            MiqatWidgetUpdater.updateAll(app)
        }
    }

    // Adhkar & Tasbih actions
    fun selectDhikrCategory(category: DhikrCategory?) {
        _selectedDhikrCategory.value = category
    }

    fun updateDhikrSearchQuery(query: String) {
        _dhikrSearchQuery.value = query
    }

    fun addCustomDhikr(
        category: DhikrCategory,
        arabicText: String,
        virtueOrSource: String,
        targetCount: Int
    ) {
        viewModelScope.launch {
            val insertedId = adhkarRepo.addCustomDhikr(
                category = category,
                arabicText = arabicText,
                virtueOrSource = virtueOrSource,
                targetCount = targetCount
            )
            if (insertedId > 0L) {
                if (_selectedDhikrCategory.value != null && _selectedDhikrCategory.value != category) {
                    _selectedDhikrCategory.value = category
                }
                _locationMessage.value = "تم حفظ الذكر في قاعدة البيانات المحلية"
            }
        }
    }

    fun deleteCustomDhikr(dhikr: DhikrEntity) {
        if (!dhikr.isCustom) return
        viewModelScope.launch {
            adhkarRepo.deleteCustomDhikr(dhikr.id)
        }
    }

    fun incrementDhikr(dhikr: DhikrEntity) {
        if (dhikr.currentCount >= dhikr.targetCount) return
        viewModelScope.launch {
            adhkarRepo.incrementDhikr(dhikr)
        }
    }

    fun resetCategoryCounts(category: DhikrCategory?) {
        viewModelScope.launch {
            adhkarRepo.resetCategory(category)
        }
    }

    private fun currentTasbihDateKey(): String {
        val tzId = preferences.value?.location?.timeZoneId ?: java.util.TimeZone.getDefault().id
        return AdhkarRepository.dateKeyFor(tzId)
    }

    fun incrementTasbih() {
        viewModelScope.launch {
            val autoAdvance = preferences.value?.tasbihAutoAdvanceEnabled ?: true
            adhkarRepo.recordTasbihTap(
                dateKey = currentTasbihDateKey(),
                autoAdvance = autoAdvance
            )
        }
    }

    fun saveDailyTasbihNow() {
        viewModelScope.launch {
            val saved = adhkarRepo.saveDailyTasbihCheckpoint(currentTasbihDateKey())
            _locationMessage.value = "تم حفظ ${saved.totalCount} تسبيحة في سجل اليوم"
        }
    }

    fun resetTasbihCurrent() {
        viewModelScope.launch {
            val current = adhkarRepo.tasbihStats.first()
            adhkarRepo.upsertTasbih(current.copy(currentCount = 0))
        }
    }

    fun updateTasbihPhrase(phrase: String) {
        viewModelScope.launch {
            val current = adhkarRepo.tasbihStats.first()
            adhkarRepo.upsertTasbih(current.copy(activePhrase = phrase, currentCount = 0))
        }
    }

    fun dismissNotifiedDhikrBanner() {
        _notifiedDhikrPhrase.value = null
    }

    fun handleDhikrNotificationTap(kind: String?, phrase: String?): Int {
        return when (kind) {
            DhikrReminderScheduler.KIND_MORNING -> {
                _selectedDhikrCategory.value = DhikrCategory.MORNING
                _dhikrSearchQuery.value = ""
                _notifiedDhikrPhrase.value = null
                0
            }
            DhikrReminderScheduler.KIND_EVENING -> {
                _selectedDhikrCategory.value = DhikrCategory.EVENING
                _dhikrSearchQuery.value = ""
                _notifiedDhikrPhrase.value = null
                0
            }
            else -> {
                val targetPhrase = phrase?.trim()?.takeIf { it.isNotEmpty() }
                    ?: preferences.value?.dhikrTimer?.phrase
                    ?: "اللهم صلِّ على سيدنا محمد"
                _notifiedDhikrPhrase.value = targetPhrase
                viewModelScope.launch {
                    val current = adhkarRepo.tasbihStats.first()
                    adhkarRepo.upsertTasbih(
                        current.copy(
                            activePhrase = targetPhrase,
                            currentCount = if (current.activePhrase == targetPhrase) current.currentCount else 0
                        )
                    )
                }
                1
            }
        }
    }

    fun updateTasbihTarget(target: Int) {
        viewModelScope.launch {
            val current = adhkarRepo.tasbihStats.first()
            adhkarRepo.upsertTasbih(current.copy(targetCount = target, currentCount = 0))
        }
    }

    fun updateTasbihHaptic(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.updateTasbihHaptic(enabled) }
    }

    fun updateTasbihAutoAdvance(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.updateTasbihAutoAdvance(enabled) }
    }

    // Dhikr Timer actions
    fun togglePeriodicDhikrTimer(enabled: Boolean) {
        updateAndRescheduleDhikrTimer { it.copy(periodicEnabled = enabled) }
    }

    fun updateDhikrTimerPhrase(phrase: String) {
        updateAndRescheduleDhikrTimer { it.copy(phrase = phrase) }
    }

    fun updateDhikrTimerInterval(minutes: Int) {
        updateAndRescheduleDhikrTimer { it.copy(intervalMinutes = minutes) }
    }

    fun toggleDhikrTimerSound(enabled: Boolean) {
        updateAndRescheduleDhikrTimer { it.copy(soundEnabled = enabled) }
    }

    fun toggleDhikrTimerVoice(enabled: Boolean) {
        updateAndRescheduleDhikrTimer { it.copy(voiceAnnouncementEnabled = enabled) }
    }

    fun updateDhikrVoiceProfile(profile: DhikrVoiceProfile) {
        updateAndRescheduleDhikrTimer { it.copy(voiceProfile = profile) }
    }

    fun toggleDhikrTimerQuietNight(enabled: Boolean) {
        updateAndRescheduleDhikrTimer { it.copy(quietNightEnabled = enabled) }
    }

    fun updateMorningAdhkarReminder(enabled: Boolean, hour: Int, minute: Int) {
        updateAndRescheduleDhikrTimer {
            it.copy(morningReminderEnabled = enabled, morningHour = hour, morningMinute = minute)
        }
        val use24h = preferences.value?.appearance?.use24HourFormat ?: false
        val timeText = PrayerTimesCalculator.formatHourMinute(hour, minute, use24h)
        _locationMessage.value = if (enabled) {
            "تم ضبط التنبيه اليومي لأذكار الصباح الساعة $timeText"
        } else {
            "تم إيقاف التنبيه اليومي لأذكار الصباح"
        }
    }

    fun updateEveningAdhkarReminder(enabled: Boolean, hour: Int, minute: Int) {
        updateAndRescheduleDhikrTimer {
            it.copy(eveningReminderEnabled = enabled, eveningHour = hour, eveningMinute = minute)
        }
        val use24h = preferences.value?.appearance?.use24HourFormat ?: false
        val timeText = PrayerTimesCalculator.formatHourMinute(hour, minute, use24h)
        _locationMessage.value = if (enabled) {
            "تم ضبط التنبيه اليومي لأذكار المساء الساعة $timeText"
        } else {
            "تم إيقاف التنبيه اليومي لأذكار المساء"
        }
    }

    fun testDailyAdhkarReminderNotification(isMorning: Boolean) {
        viewModelScope.launch {
            val settings = prefsRepo.getSnapshot().dhikrTimer
            val kind = if (isMorning) {
                DhikrReminderScheduler.KIND_MORNING
            } else {
                DhikrReminderScheduler.KIND_EVENING
            }
            val phrase = if (isMorning) {
                "حان وقت أذكار الصباح — حافظ على وردك اليومي"
            } else {
                "حان وقت أذكار المساء — طمأنينة لقلبك وحفظاً ليومك"
            }
            DhikrReminderReceiver.showDhikrNotification(
                context = app,
                kind = kind,
                phrase = phrase,
                soundEnabled = settings.soundEnabled,
                useSalawatChannel = settings.voiceProfile == DhikrVoiceProfile.BUILTIN_SALAWAT
            )
            _locationMessage.value = if (isMorning) {
                "تم إرسال إشعار تجربة أذكار الصباح"
            } else {
                "تم إرسال إشعار تجربة أذكار المساء"
            }
        }
    }

    fun toggleSpeakDhikr(
        phrase: String = DhikrVoiceManager.DEFAULT_SALAWAT_PHRASE,
        tag: String? = null,
        allowCustomAudio: Boolean = false,
        forceProfile: DhikrVoiceProfile? = null
    ) {
        val timer = preferences.value?.dhikrTimer
        val customPath = if (allowCustomAudio) {
            timer?.customVoiceFilePath?.takeIf { it.isNotBlank() }
        } else {
            null
        }
        val profile = forceProfile ?: timer?.voiceProfile ?: DhikrVoiceProfile.ALAFASY
        dhikrVoiceManager.toggleSpeak(
            phrase = phrase,
            customFilePath = customPath,
            tag = tag,
            profile = profile
        )
    }

    fun downloadAlafasyDhikrAudioPack() {
        viewModelScope.launch {
            val allDbPhrases = runCatching {
                adhkarRepo.observeAdhkar(null).first().map { it.arabicText }
            }.getOrDefault(emptyList())
            val allPhrases = (allDbPhrases + AdhkarRepository.DEFAULT_TASBIH_PHRASES).distinct()
            dhikrVoiceManager.downloadAlafasyAdhkarPack(allPhrases)
        }
    }

    fun playAlafasyCategorySession(isMorning: Boolean) {
        dhikrVoiceManager.playAlafasyFullSession(isMorning)
    }

    fun importCustomDhikrVoice(uri: Uri) {
        viewModelScope.launch {
            val previousPath = preferences.value?.dhikrTimer?.customVoiceFilePath
            val imported = dhikrVoiceManager.importCustomDhikrAudio(uri)
            if (imported != null) {
                val (filePath, displayName) = imported
                if (!previousPath.isNullOrBlank() && previousPath != filePath) {
                    runCatching { java.io.File(previousPath).delete() }
                }
                updateAndRescheduleDhikrTimer {
                    it.copy(
                        customVoiceFilePath = filePath,
                        customVoiceName = displayName,
                        voiceAnnouncementEnabled = true
                    )
                }
                _locationMessage.value = "تم تعيين المقطع الصوتي للذكر: $displayName"
            } else {
                _locationMessage.value = "تعذّر استيراد المقطع الصوتي للذكر"
            }
        }
    }

    fun clearCustomDhikrVoice() {
        viewModelScope.launch {
            val previousPath = preferences.value?.dhikrTimer?.customVoiceFilePath
            dhikrVoiceManager.deleteCustomAudioFile(previousPath)
            updateAndRescheduleDhikrTimer {
                it.copy(customVoiceFilePath = "", customVoiceName = "")
            }
            _locationMessage.value = "تمت العودة إلى الصوت الافتراضي المدمج للذكر"
        }
    }

    fun testDhikrNotificationNow() {
        val timer = preferences.value?.dhikrTimer ?: DhikrTimerSettings()
        val willSpeak = timer.soundEnabled && timer.voiceAnnouncementEnabled
        val useSalawat = timer.phrase.contains("اللهم صل") ||
            timer.voiceProfile == DhikrVoiceProfile.BUILTIN_SALAWAT
        DhikrReminderReceiver.showDhikrNotification(
            context = app,
            kind = DhikrReminderScheduler.KIND_PERIODIC,
            phrase = timer.phrase,
            soundEnabled = timer.soundEnabled && !willSpeak,
            useSalawatChannel = useSalawat
        )
        if (willSpeak) {
            dhikrVoiceManager.speak(
                phrase = timer.phrase,
                customFilePath = timer.customVoiceFilePath.takeIf { it.isNotBlank() },
                tag = "salawat_hero",
                profile = timer.voiceProfile
            )
        }
    }

    private fun updateAndRescheduleDhikrTimer(transform: (DhikrTimerSettings) -> DhikrTimerSettings) {
        viewModelScope.launch {
            prefsRepo.updateDhikrTimerSettings(transform)
            val updated = prefsRepo.getSnapshot().dhikrTimer
            val nextMillis = DhikrReminderScheduler.scheduleAll(app, updated)
            prefsRepo.updateNextDhikrTriggerMillis(nextMillis)
        }
    }

    // Muezzin actions
    fun selectMuezzin(voice: MuezzinVoice) {
        viewModelScope.launch {
            prefsRepo.updateSelectedMuezzin(voice.id)
            rescheduleAlarms()
        }
    }

    fun togglePreviewMuezzin(voice: MuezzinVoice) {
        viewModelScope.launch {
            audioManager.togglePreview(voice)
        }
    }

    fun downloadMuezzin(voice: MuezzinVoice) {
        viewModelScope.launch {
            audioManager.downloadMuezzin(voice)
        }
    }

    fun deleteMuezzinDownload(voice: MuezzinVoice) {
        viewModelScope.launch {
            audioManager.deleteOfflineMuezzin(voice.id)
            prefsRepo.removeCustomAudioName(voice.id)
            if (preferences.value?.selectedMuezzinId == voice.id) {
                val fallback = MuezzinCatalog.voices.first { it.isBuiltIn }
                prefsRepo.updateSelectedMuezzin(fallback.id)
            }
            rescheduleAlarms()
        }
    }

    fun importLocalAudioFile(uri: Uri) {
        viewModelScope.launch {
            val imported = audioManager.importLocalAudioFile(uri)
            if (imported != null) {
                val (id, name) = imported
                prefsRepo.addCustomAudioName(id, name)
                _locationMessage.value = "تمت إضافة الصوت المحلي: $name"
            } else {
                _locationMessage.value = "تعذّر استيراد الملف الصوتي المحلي"
            }
        }
    }

    fun testAdhanAlertNow() {
        val muezzinId = preferences.value?.selectedMuezzinId ?: MuezzinCatalog.DEFAULT_ADHAN_ID
        val intent = Intent(app, AdhanPlaybackService::class.java).apply {
            action = AdhanPlaybackService.ACTION_START_ADHAN
            putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME, "التجربة")
            putExtra(PrayerAlarmScheduler.EXTRA_MUEZZIN_ID, muezzinId)
            putExtra(AdhanPlaybackService.EXTRA_SHORT_MODE, false)
        }
        runCatching {
            androidx.core.content.ContextCompat.startForegroundService(app, intent)
        }
    }

    fun stopActiveAdhanService() {
        AdhanPlaybackService.stopAdhan(app)
    }

    fun testWorkManagerPrayerNotification() {
        viewModelScope.launch {
            val snapshot = prefsRepo.getSnapshot()
            PrayerWorkScheduler.enqueueImmediateTestNotification(app, snapshot)
            _locationMessage.value = "تم إرسال مهمة اختبار إشعار الصلاة عبر WorkManager"
        }
    }

    fun toggleAutoUpdateCheck(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateAppUpdateSettings { it.copy(autoCheckEnabled = enabled) }
            val updated = prefsRepo.getSnapshot().appUpdate
            AppUpdateScheduler.schedulePeriodicCheck(app, updated)
            if (enabled) {
                checkForUpdatesAndAutoInstall(
                    rawSource = updated.manifestUrl,
                    userInitiated = false,
                    openInstallerImmediately = true
                )
            }
        }
    }

    fun saveUpdateManifestAndCheckNow(rawSource: String) {
        val trimmed = rawSource.trim().ifEmpty { AppUpdateChecker.DEFAULT_MANIFEST_URL }
        checkForUpdatesAndAutoInstall(
            rawSource = trimmed,
            userInitiated = true,
            openInstallerImmediately = true
        )
    }

    fun resetUpdateFeedToDefault() {
        saveUpdateManifestAndCheckNow(AppUpdateChecker.DEFAULT_MANIFEST_URL)
    }

    fun dismissAutoUpdateDialog() {
        _showAutoUpdateDialog.value = false
    }

    fun checkForUpdatesAndAutoInstall(
        rawSource: String? = null,
        userInitiated: Boolean = true,
        openInstallerImmediately: Boolean = true
    ) {
        if (_isCheckingAppUpdate.value) return
        viewModelScope.launch {
            val existingSettings = prefsRepo.getSnapshot().appUpdate
            val resolvedSource = (rawSource?.trim()?.ifEmpty { null } ?: existingSettings.manifestUrl)
                .ifBlank { AppUpdateChecker.DEFAULT_MANIFEST_URL }

            if (!userInitiated && !existingSettings.autoCheckEnabled) {
                return@launch
            }

            _isCheckingAppUpdate.value = true
            if (userInitiated) {
                _appUpdateStatusMessage.value = "جاري فحص التحديثات أونلاين..."
            }

            if (rawSource != null) {
                prefsRepo.updateAppUpdateSettings { it.copy(manifestUrl = resolvedSource) }
                val currentSettings = prefsRepo.getSnapshot().appUpdate
                AppUpdateScheduler.schedulePeriodicCheck(app, currentSettings)
            }

            when (
                val result = appUpdateChecker.checkForUpdate(
                    rawSource = resolvedSource,
                    currentVersionCode = BuildConfig.VERSION_CODE,
                    currentVersionName = BuildConfig.VERSION_NAME
                )
            ) {
                is AppUpdateCheckResult.UpdateAvailable -> {
                    prefsRepo.updateAppUpdateSettings {
                        it.copy(
                            latestVersionCode = result.versionCode,
                            latestVersionName = result.versionName,
                            downloadUrl = result.downloadUrl,
                            releaseNotesAr = result.releaseNotes,
                            lastCheckedMillis = System.currentTimeMillis()
                        )
                    }
                    val msg = "يتوفر تحديث جديد (${result.versionName}) — جاري التحديث التلقائي"
                    _appUpdateStatusMessage.value = msg
                    _showAutoUpdateDialog.value = true
                    _isCheckingAppUpdate.value = false

                    downloadAndInstallApkInternal(
                        versionName = result.versionName,
                        downloadUrl = result.downloadUrl,
                        launchInstallerWhenReady = openInstallerImmediately
                    )
                }
                is AppUpdateCheckResult.UpToDate -> {
                    prefsRepo.updateAppUpdateSettings {
                        it.copy(
                            latestVersionCode = BuildConfig.VERSION_CODE,
                            latestVersionName = BuildConfig.VERSION_NAME,
                            downloadUrl = "",
                            releaseNotesAr = "",
                            lastCheckedMillis = System.currentTimeMillis()
                        )
                    }
                    _appUpdateDownloadState.value = AppUpdateDownloadState.Idle
                    val msg = "التطبيق محدّث بالفعل (${result.versionName})"
                    _appUpdateStatusMessage.value = msg
                    if (userInitiated) {
                        _locationMessage.value = msg
                    }
                    _isCheckingAppUpdate.value = false
                }
                is AppUpdateCheckResult.Error -> {
                    prefsRepo.updateAppUpdateSettings {
                        it.copy(lastCheckedMillis = System.currentTimeMillis())
                    }
                    if (userInitiated) {
                        _appUpdateStatusMessage.value = result.messageAr
                        _locationMessage.value = result.messageAr
                    }
                    _isCheckingAppUpdate.value = false
                }
            }
        }
    }

    fun downloadAndInstallPendingUpdate() {
        viewModelScope.launch {
            val appUpdate = prefsRepo.getSnapshot().appUpdate
            if (appUpdate.hasAvailableUpdate(BuildConfig.VERSION_CODE, BuildConfig.VERSION_NAME)) {
                _showAutoUpdateDialog.value = true
                downloadAndInstallApkInternal(
                    versionName = appUpdate.latestVersionName,
                    downloadUrl = appUpdate.downloadUrl,
                    launchInstallerWhenReady = true
                )
            } else {
                checkForUpdatesAndAutoInstall(
                    rawSource = null,
                    userInitiated = true,
                    openInstallerImmediately = true
                )
            }
        }
    }

    fun installReadyApkNow() {
        viewModelScope.launch {
            val currentState = _appUpdateDownloadState.value
            val cachedFile = when (currentState) {
                is AppUpdateDownloadState.ReadyToInstall -> java.io.File(currentState.apkFilePath)
                is AppUpdateDownloadState.NeedsInstallPermission -> java.io.File(currentState.apkFilePath)
                else -> {
                    val ver = prefsRepo.getSnapshot().appUpdate.latestVersionName
                    if (ver.isNotBlank()) AppUpdateDownloader.findCachedApk(app, ver) else null
                }
            }

            if (cachedFile == null || !AppUpdateDownloader.isValidApkFile(cachedFile)) {
                downloadAndInstallPendingUpdate()
                return@launch
            }

            val verName = when (currentState) {
                is AppUpdateDownloadState.ReadyToInstall -> currentState.versionName
                is AppUpdateDownloadState.NeedsInstallPermission -> currentState.versionName
                else -> prefsRepo.getSnapshot().appUpdate.latestVersionName
            }

            if (!AppUpdateDownloader.canInstallPackages(app)) {
                _appUpdateDownloadState.value = AppUpdateDownloadState.NeedsInstallPermission(
                    versionName = verName,
                    apkFilePath = cachedFile.absolutePath
                )
                runCatching { app.startActivity(AppUpdateDownloader.buildInstallPermissionIntent(app)) }
            } else {
                _appUpdateDownloadState.value = AppUpdateDownloadState.ReadyToInstall(
                    versionName = verName,
                    apkFilePath = cachedFile.absolutePath
                )
                AppUpdateDownloader.launchApkInstaller(app, cachedFile)
            }
        }
    }

    fun openInstallPermissionSettings() {
        runCatching { app.startActivity(AppUpdateDownloader.buildInstallPermissionIntent(app)) }
    }

    fun onAppResumed() {
        val state = _appUpdateDownloadState.value
        if (state is AppUpdateDownloadState.NeedsInstallPermission && AppUpdateDownloader.canInstallPackages(app)) {
            val file = java.io.File(state.apkFilePath)
            if (AppUpdateDownloader.isValidApkFile(file)) {
                _appUpdateDownloadState.value = AppUpdateDownloadState.ReadyToInstall(
                    versionName = state.versionName,
                    apkFilePath = state.apkFilePath
                )
                AppUpdateDownloader.launchApkInstaller(app, file)
            }
        }
        loadOrAutoRenewDailyQuiz(forceOnline = false)
        loadOrAutoRenewDailyWisdom(forceOnline = false)
    }

    private fun registerDailySyncConnectivityCallback() {
        runCatching {
            val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    loadOrAutoRenewDailyQuiz(forceOnline = false)
                    loadOrAutoRenewDailyWisdom(forceOnline = false)
                }
            }
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, callback)
            quizNetworkCallback = callback
        }
    }

    fun loadOrAutoRenewDailyQuiz(
        forceOnline: Boolean = false,
        nextRound: Boolean = false
    ) {
        if (dailyQuizSyncJob?.isActive == true && !forceOnline && !nextRound) return
        dailyQuizSyncJob = viewModelScope.launch {
            val snapshot = prefsRepo.getSnapshot()
            val todayKey = AdhkarRepository.dateKeyFor(snapshot.location.timeZoneId)
            val currentBatch = _dailyQuizState.value.batchIndex
            val targetBatch = when {
                _dailyQuizState.value.dateKey != todayKey -> 0
                nextRound -> currentBatch + 1
                else -> currentBatch
            }

            // 1) Immediately ensure today's date-seeded pack is loaded
            val basePack = dailyQuizRepo.loadOrGenerateDailyPack(
                dateKey = todayKey,
                batchIndex = targetBatch
            )
            _dailyQuizState.update {
                it.copy(
                    dateKey = basePack.dateKey,
                    batchIndex = basePack.batchIndex,
                    syncedFromInternet = basePack.syncedFromInternet,
                    lastSyncMillis = basePack.lastSyncMillis,
                    hijriDateLabelAr = basePack.hijriDateLabelAr,
                    sourceSummaryAr = basePack.sourceSummaryAr,
                    questions = basePack.questions,
                    statusMessageAr = if (nextRound) "تم توليد مجموعة أسئلة جديدة لجولتك" else null
                )
            }

            // 2) Renew online if auto-renew is enabled & (not yet synced today or user forced refresh)
            val isRobolectric = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
            val shouldFetchOnline = forceOnline || (
                !isRobolectric &&
                    snapshot.dailyQuizAutoRenewEnabled &&
                    (!basePack.syncedFromInternet || basePack.dateKey != todayKey) &&
                    DailyIslamicQuizRepository.isNetworkConnected(app)
                )
            if (!shouldFetchOnline) {
                if (forceOnline && !DailyIslamicQuizRepository.isNetworkConnected(app)) {
                    _dailyQuizState.update {
                        it.copy(
                            isRefreshing = false,
                            statusMessageAr = "لا يوجد اتصال بالإنترنت حالياً — تم عرض أسئلة اليوم المحلية"
                        )
                    }
                }
                return@launch
            }

            _dailyQuizState.update {
                it.copy(isRefreshing = true, statusMessageAr = "جاري تحديث أسئلة اليوم من الإنترنت...")
            }
            val result = dailyQuizRepo.syncDailyQuizFromInternet(
                dateKey = todayKey,
                batchIndex = targetBatch
            )
            result.onSuccess { syncedPack ->
                _dailyQuizState.update {
                    it.copy(
                        dateKey = syncedPack.dateKey,
                        batchIndex = syncedPack.batchIndex,
                        syncedFromInternet = true,
                        lastSyncMillis = syncedPack.lastSyncMillis,
                        hijriDateLabelAr = syncedPack.hijriDateLabelAr,
                        sourceSummaryAr = syncedPack.sourceSummaryAr,
                        isRefreshing = false,
                        statusMessageAr = "تم تحديث أسئلة اليوم من الإنترنت بنجاح",
                        questions = syncedPack.questions
                    )
                }
            }.onFailure {
                _dailyQuizState.update {
                    it.copy(
                        isRefreshing = false,
                        statusMessageAr = if (forceOnline) {
                            "تعذّر التحديث من الإنترنت الآن — تتجدد الأسئلة تلقائياً عند توفر الاتصال"
                        } else null
                    )
                }
            }
        }
    }

    fun toggleDailyQuizAutoRenew(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateDailyQuizAutoRenew(enabled)
            val snapshot = prefsRepo.getSnapshot()
            DailyQuizSyncScheduler.scheduleDailySync(
                app,
                enabled || snapshot.dailyWisdomAutoRenewEnabled
            )
            if (enabled) {
                loadOrAutoRenewDailyQuiz(forceOnline = false)
            }
        }
    }

    fun recordDailyQuizCompletion(score: Int) {
        viewModelScope.launch {
            val todayKey = _dailyQuizState.value.dateKey.ifBlank {
                AdhkarRepository.dateKeyFor(preferences.value?.location?.timeZoneId ?: java.util.TimeZone.getDefault().id)
            }
            prefsRepo.recordDailyQuizScore(todayKey, score)
        }
    }

    fun loadOrAutoRenewDailyWisdom(
        forceOnline: Boolean = false,
        anotherWisdom: Boolean = false
    ) {
        if (dailyWisdomSyncJob?.isActive == true && !forceOnline && !anotherWisdom) return
        dailyWisdomSyncJob = viewModelScope.launch {
            val snapshot = prefsRepo.getSnapshot()
            val todayKey = AdhkarRepository.dateKeyFor(snapshot.location.timeZoneId)
            val curOffset = _dailyWisdomState.value.offsetIndex
            val targetOffset = when {
                _dailyWisdomState.value.dateKey != todayKey -> 0
                anotherWisdom -> curOffset + 1
                else -> curOffset
            }

            val basePack = dailyWisdomRepo.loadOrGenerateDailyWisdom(
                dateKey = todayKey,
                offsetIndex = targetOffset
            )
            _dailyWisdomState.update {
                it.copy(
                    dateKey = basePack.dateKey,
                    offsetIndex = basePack.offsetIndex,
                    syncedFromInternet = basePack.syncedFromInternet,
                    lastSyncMillis = basePack.lastSyncMillis,
                    hijriDateLabelAr = basePack.hijriDateLabelAr,
                    item = basePack.item,
                    statusMessageAr = null
                )
            }

            if (!snapshot.dailyWisdomEnabled && !forceOnline && !anotherWisdom) return@launch

            val isRobolectric = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
            val shouldFetchOnline = forceOnline || (
                !isRobolectric &&
                    snapshot.dailyWisdomAutoRenewEnabled &&
                    !basePack.syncedFromInternet &&
                    DailyIslamicQuizRepository.isNetworkConnected(app)
                )
            if (!shouldFetchOnline) {
                if (forceOnline && !DailyIslamicQuizRepository.isNetworkConnected(app)) {
                    _dailyWisdomState.update {
                        it.copy(
                            isRefreshing = false,
                            statusMessageAr = "لا يوجد اتصال بالإنترنت حالياً — تم عرض حكمة اليوم المحلية"
                        )
                    }
                }
                return@launch
            }

            _dailyWisdomState.update {
                it.copy(isRefreshing = true, statusMessageAr = "جاري تحديث حكمة اليوم...")
            }
            val result = dailyWisdomRepo.syncDailyWisdomFromInternet(
                dateKey = todayKey,
                offsetIndex = targetOffset
            )
            result.onSuccess { synced ->
                _dailyWisdomState.update {
                    it.copy(
                        dateKey = synced.dateKey,
                        offsetIndex = synced.offsetIndex,
                        syncedFromInternet = true,
                        lastSyncMillis = synced.lastSyncMillis,
                        hijriDateLabelAr = synced.hijriDateLabelAr,
                        isRefreshing = false,
                        statusMessageAr = "تم تحديث حكمة اليوم من الإنترنت",
                        item = synced.item
                    )
                }
            }.onFailure {
                _dailyWisdomState.update {
                    it.copy(
                        isRefreshing = false,
                        statusMessageAr = if (forceOnline) {
                            "تعذّر التحديث من الإنترنت حالياً — سيتم التحديث تلقائياً عند الاتصال"
                        } else null
                    )
                }
            }
        }
    }

    fun toggleDailyWisdomEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateDailyWisdomEnabled(enabled)
            if (enabled) {
                loadOrAutoRenewDailyWisdom(forceOnline = false)
            }
        }
    }

    fun toggleDailyWisdomAutoRenew(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateDailyWisdomAutoRenew(enabled)
            val snapshot = prefsRepo.getSnapshot()
            DailyQuizSyncScheduler.scheduleDailySync(
                app,
                enabled || snapshot.dailyQuizAutoRenewEnabled
            )
            if (enabled) {
                loadOrAutoRenewDailyWisdom(forceOnline = false)
            }
        }
    }

    private suspend fun downloadAndInstallApkInternal(
        versionName: String,
        downloadUrl: String,
        launchInstallerWhenReady: Boolean
    ) {
        if (_appUpdateDownloadState.value is AppUpdateDownloadState.Downloading) return
        _appUpdateDownloadState.value = AppUpdateDownloadState.Downloading(
            versionName = versionName,
            progress = 0f,
            downloadedBytes = 0L,
            totalBytes = 0L
        )
        val result = appUpdateDownloader.downloadApk(
            context = app,
            downloadUrl = downloadUrl,
            versionName = versionName
        ) { progress, downloaded, total ->
            _appUpdateDownloadState.value = AppUpdateDownloadState.Downloading(
                versionName = versionName,
                progress = progress,
                downloadedBytes = downloaded,
                totalBytes = total
            )
        }

        result.onSuccess { apkFile ->
            if (AppUpdateDownloader.canInstallPackages(app)) {
                _appUpdateDownloadState.value = AppUpdateDownloadState.ReadyToInstall(
                    versionName = versionName,
                    apkFilePath = apkFile.absolutePath
                )
                _appUpdateStatusMessage.value = "تم تنزيل التحديث ($versionName) وهو جاهز للتثبيت"
                if (launchInstallerWhenReady) {
                    AppUpdateDownloader.launchApkInstaller(app, apkFile)
                }
            } else {
                _appUpdateDownloadState.value = AppUpdateDownloadState.NeedsInstallPermission(
                    versionName = versionName,
                    apkFilePath = apkFile.absolutePath
                )
                _appUpdateStatusMessage.value = "التحديث ($versionName) جاهز — فعّل إذن تثبيت التطبيقات لإكمال التحديث"
            }
        }.onFailure { err ->
            val msg = err.message?.takeIf { it.isNotBlank() } ?: "تعذّر تنزيل التحديث الآن"
            _appUpdateDownloadState.value = AppUpdateDownloadState.Error(msg)
            _appUpdateStatusMessage.value = msg
        }
    }

    // Unified multi-stream volume & loudness boost actions (Alarm + Music/Media + Ringtone + Notifications)
    fun updateAlarmBoostEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateAlarmVolumeSettings { it.copy(boostEnabled = enabled) }
            val settings = prefsRepo.getSnapshot().alarmVolume
            AlarmVolumeController.syncBoostSettings(settings.boostEnabled, settings.loudnessGainMb)
            if (enabled) {
                AlarmVolumeController.applyAlarmStreamVolume(app, settings.volumePercent)
            }
        }
    }

    fun updateAlarmVolumePercent(percent: Int) {
        val safePercent = percent.coerceIn(0, 100)
        viewModelScope.launch {
            prefsRepo.updateAlarmVolumeSettings { it.copy(volumePercent = safePercent) }
            AlarmVolumeController.applyAlarmStreamVolume(app, safePercent)
        }
    }

    fun updateMusicStreamVolumePercent(percent: Int) {
        val safePercent = percent.coerceIn(0, 100)
        viewModelScope.launch {
            prefsRepo.updateAlarmVolumeSettings { it.copy(musicVolumePercent = safePercent) }
            AlarmVolumeController.applyStreamVolume(app, android.media.AudioManager.STREAM_MUSIC, safePercent)
        }
    }

    fun updateRingStreamVolumePercent(percent: Int) {
        val safePercent = percent.coerceIn(0, 100)
        viewModelScope.launch {
            prefsRepo.updateAlarmVolumeSettings { it.copy(ringVolumePercent = safePercent) }
            AlarmVolumeController.applyStreamVolume(app, android.media.AudioManager.STREAM_RING, safePercent)
        }
    }

    fun updateHardwareKeysSyncAllStreams(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateAlarmVolumeSettings { it.copy(hardwareKeysSyncAllStreams = enabled) }
            AlarmVolumeController.syncVolumeKeyBehavior(enabled)
        }
    }

    fun updateAlarmLoudnessGainMb(gainMb: Int) {
        val safeGain = gainMb.coerceIn(0, 1500)
        viewModelScope.launch {
            prefsRepo.updateAlarmVolumeSettings { it.copy(loudnessGainMb = safeGain) }
            val settings = prefsRepo.getSnapshot().alarmVolume
            AlarmVolumeController.syncBoostSettings(settings.boostEnabled, safeGain)
        }
    }

    fun activateMaxAlarmBoostNow() {
        viewModelScope.launch {
            prefsRepo.updateAlarmVolumeSettings {
                it.copy(
                    boostEnabled = true,
                    volumePercent = 100,
                    musicVolumePercent = 100,
                    ringVolumePercent = 100,
                    loudnessGainMb = 1400
                )
            }
            AlarmVolumeController.syncBoostSettings(true, 1400)
            AlarmVolumeController.applyAllStreamsVolume(app, 100)
            _locationMessage.value = "تم رفع صوت المنبه والأذان والموسيقى والرنة لأقصى حد (100%)"
        }
    }

    // Optional Auto-Silent during selected prayers & automatic ringer restoration
    fun updateAutoSilentEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateAutoSilentSettings { it.copy(enabled = enabled) }
            if (!enabled) {
                PrayerSilentController.restorePreviousRingerMode(app)
            }
            rescheduleAlarms()
        }
    }

    fun toggleAutoSilentPrayer(type: PrayerType) {
        if (!type.isObligatory) return
        viewModelScope.launch {
            prefsRepo.updateAutoSilentSettings { current ->
                val updatedSet = if (type in current.selectedPrayers) {
                    current.selectedPrayers - type
                } else {
                    current.selectedPrayers + type
                }
                current.copy(selectedPrayers = updatedSet)
            }
            rescheduleAlarms()
        }
    }

    fun updateAutoSilentDelayMinutes(minutes: Int) {
        viewModelScope.launch {
            prefsRepo.updateAutoSilentSettings { it.copy(delayAfterAdhanMinutes = minutes.coerceIn(0, 20)) }
            rescheduleAlarms()
        }
    }

    fun updateAutoSilentDurationMinutes(minutes: Int) {
        viewModelScope.launch {
            prefsRepo.updateAutoSilentSettings { it.copy(durationMinutes = minutes.coerceIn(5, 90)) }
            rescheduleAlarms()
        }
    }

    fun updateAutoSilentMode(mode: AutoSilentMode) {
        viewModelScope.launch {
            prefsRepo.updateAutoSilentSettings { it.copy(silentMode = mode) }
            rescheduleAlarms()
        }
    }

    fun restoreRingerModeNow() {
        viewModelScope.launch {
            val restored = PrayerSilentController.restorePreviousRingerMode(app)
            _locationMessage.value = if (restored) {
                "تمت إعادة صوت الهاتف للوضع الطبيعي"
            } else {
                "الهاتف في الوضع الطبيعي بالفعل"
            }
        }
    }

    // Pre-Prayer Egyptian Voice Alert controls
    fun updatePreReminderVoiceEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updatePreReminderVoiceEnabled(enabled)
            rescheduleAlarms()
            _locationMessage.value = if (enabled) {
                "تم تفعيل التنبيه الصوتي قبل الأذان"
            } else {
                "تم إيقاف النطق الصوتي للتنبيه المسبق"
            }
        }
    }

    fun updatePreReminderSoundPack(pack: com.example.service.PrePrayerSoundPack) {
        viewModelScope.launch {
            prefsRepo.updatePreReminderSoundPack(pack)
            rescheduleAlarms()
            _locationMessage.value = "تم اختيار: ${pack.arabicLabel}"
        }
    }

    fun applyGlobalPreReminderMinutes(minutes: Int) {
        viewModelScope.launch {
            prefsRepo.applyGlobalPreReminderMinutes(minutes)
            rescheduleAlarms()
            _locationMessage.value = if (minutes > 0) {
                "تم ضبط التنبيه قبل جميع الصلوات بـ $minutes دقيقة بالأصوات المخصصة"
            } else {
                "تم إيقاف التذكير المسبق للصلوات"
            }
        }
    }

    fun updatePrayerPreReminderMinutes(type: PrayerType, minutes: Int) {
        if (!type.isObligatory) return
        val clamped = minutes.coerceIn(0, 60)
        viewModelScope.launch {
            prefsRepo.updatePrayerPreReminderMinutes(type, clamped)
            rescheduleAlarms()
        }
    }

    fun previewEgyptianPrePrayerVoice(
        prayerName: String = "الظهر",
        minutes: Int = 10,
        prayerId: String = "",
        soundPack: com.example.service.PrePrayerSoundPack? = null
    ) {
        val safeMinutes = if (minutes > 0) minutes else 10
        val effectivePack = soundPack
            ?: preferences.value?.preReminderSoundPack
            ?: com.example.service.PrePrayerSoundPack.CLEAR_VOICE_V2
        val phrase = com.example.service.PrePrayerVoiceHelper.buildEgyptianReminderPhrase(
            prayerName = prayerName,
            preMinutes = safeMinutes
        )
        val rawResId = com.example.service.PrePrayerVoiceHelper.rawResForPrayer(
            prayerId = prayerId,
            prayerName = prayerName,
            soundPack = effectivePack
        )
        if (rawResId != 0) {
            dhikrVoiceManager.toggleRawResource(
                rawResId = rawResId,
                phrase = phrase,
                tag = "pre_prayer_${effectivePack.id}_${prayerId.ifBlank { prayerName }}_preview",
                profile = DhikrVoiceProfile.EGYPTIAN_MALE
            )
        } else {
            dhikrVoiceManager.speak(
                phrase = phrase,
                tag = "pre_prayer_egyptian_preview",
                profile = DhikrVoiceProfile.EGYPTIAN_MALE
            )
        }
    }

    fun updateFajrWakeupReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateFajrWakeupReminderEnabled(enabled)
            rescheduleAlarms()
            _locationMessage.value = if (enabled) {
                "تم تفعيل إشعار التذكير الخاص قبل صلاة الفجر بـ 30 دقيقة للاستيقاظ"
            } else {
                "تم إيقاف تذكير الاستيقاظ قبل صلاة الفجر"
            }
        }
    }

    fun testFajrWakeupReminderNotification() {
        viewModelScope.launch {
            val snapshot = prefsRepo.getSnapshot()
            val schedule = PrayerTimesCalculator.calculateWithPreferences(snapshot)
            val fajrTime = schedule.entries.firstOrNull { it.type == PrayerType.FAJR }?.formattedTime.orEmpty()
            com.example.alarm.FajrWakeupNotificationHelper.showNotification(
                context = app,
                fajrFormattedTime = fajrTime,
                cityName = snapshot.location.nameAr,
                isTest = true
            )
            _locationMessage.value = "تم إرسال إشعار تجربة الاستيقاظ لصلاة الفجر"
        }
    }

    // Ramadan-only Suhoor, 30-min Pre-Suhoor, and Iftar Egyptian voice alerts
    fun updateRamadanAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateRamadanAlertsSettings { it.copy(enabled = enabled) }
            rescheduleAlarms()
            _locationMessage.value = if (enabled) {
                "تم تفعيل تنبيهات السحور والإفطار لشهر رمضان فقط بالصوت المصري"
            } else {
                "تم إيقاف تنبيهات السحور والإفطار"
            }
        }
    }

    fun updateRamadanPreSuhoor60Enabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateRamadanAlertsSettings { it.copy(preSuhoor60MinEnabled = enabled) }
            rescheduleAlarms()
            _locationMessage.value = if (enabled) {
                "تم تفعيل تنبيه «اصحى يا نايم وحد الدايم» قبل السحور بساعة في رمضان"
            } else {
                "تم إيقاف تنبيه قبل السحور بساعة"
            }
        }
    }

    fun updateRamadanPreSuhoorEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateRamadanAlertsSettings { it.copy(preSuhoor30MinEnabled = enabled) }
            rescheduleAlarms()
        }
    }

    fun updateRamadanSuhoorEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateRamadanAlertsSettings { it.copy(suhoorEnabled = enabled) }
            rescheduleAlarms()
        }
    }

    fun updateRamadanIftarEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateRamadanAlertsSettings { it.copy(iftarEnabled = enabled) }
            rescheduleAlarms()
        }
    }

    fun updateRamadanSuhoorMinutesBeforeFajr(minutes: Int) {
        viewModelScope.launch {
            prefsRepo.updateRamadanAlertsSettings {
                it.copy(suhoorMinutesBeforeFajr = minutes.coerceIn(15, 120))
            }
            rescheduleAlarms()
            _locationMessage.value = "تم ضبط السحور قبل الفجر بـ $minutes دقيقة (وقبل السحور بساعة وبـ 30 دقيقة)"
        }
    }

    fun previewRamadanEgyptianVoice(kind: RamadanAlertKind) {
        val phrase = RamadanVoiceHelper.buildEgyptianPhrase(kind)
        val rawResId = RamadanVoiceHelper.rawResForKind(kind)
        if (rawResId != 0) {
            dhikrVoiceManager.toggleRawResource(
                rawResId = rawResId,
                phrase = phrase,
                tag = "ramadan_${kind.id}_preview",
                profile = DhikrVoiceProfile.EGYPTIAN_MALE
            )
        } else {
            dhikrVoiceManager.toggleSpeak(
                phrase = phrase,
                tag = "ramadan_${kind.id}_preview",
                profile = DhikrVoiceProfile.EGYPTIAN_MALE
            )
        }
    }

    // Optional Post-Adhan Dua (Sheikh Al-Shaarawy & Canonical)
    fun updatePostAdhanDuaEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updatePostAdhanDuaSettings { it.copy(enabled = enabled) }
            val currentPreset = prefsRepo.getSnapshot().postAdhanDua.preset
            _locationMessage.value = if (enabled) {
                if (currentPreset == PostAdhanDuaPreset.SHAARAWY) {
                    "تم تفعيل دمج دعاء الشيخ الشعراوي بعد كل أذان"
                } else {
                    "تم تفعيل الدعاء بعد كل أذان"
                }
            } else {
                "تم إيقاف الدعاء بعد الأذان"
            }
        }
    }

    fun updatePostAdhanDuaPreset(preset: PostAdhanDuaPreset) {
        viewModelScope.launch {
            prefsRepo.updatePostAdhanDuaSettings { it.copy(preset = preset) }
            _locationMessage.value = "تم اختيار: ${preset.titleAr}"
        }
    }

    fun downloadShaarawyPostAdhanDuaAudio() {
        if (_isDownloadingShaarawyDua.value) return
        viewModelScope.launch {
            _isDownloadingShaarawyDua.value = true
            val result = PostAdhanDuaHelper.downloadShaarawyDuaAudio(getApplication())
            _isDownloadingShaarawyDua.value = false
            if (result != null) {
                val (path, name) = result
                prefsRepo.updatePostAdhanDuaSettings {
                    it.copy(
                        enabled = true,
                        preset = PostAdhanDuaPreset.SHAARAWY,
                        customAudioPath = path,
                        customAudioName = name
                    )
                }
                _locationMessage.value = "تم تحميل وحفظ دعاء الشيخ الشعراوي بعد الأذان للعمل بدون إنترنت"
            } else {
                prefsRepo.updatePostAdhanDuaSettings {
                    it.copy(enabled = true, preset = PostAdhanDuaPreset.SHAARAWY)
                }
                _locationMessage.value = "تم تفعيل دعاء الشيخ الشعراوي بالصوت المصري، أو يمكنك اختيار ملف MP3 من جهازك"
            }
        }
    }

    fun importPostAdhanDuaAudio(uri: Uri) {
        viewModelScope.launch {
            val imported: Pair<String, String>? = withContext(Dispatchers.IO) {
                PostAdhanDuaHelper.importCustomAudioFile(getApplication(), uri)
            }
            if (imported != null) {
                val path = imported.first
                val name = imported.second
                prefsRepo.updatePostAdhanDuaSettings {
                    it.copy(enabled = true, customAudioPath = path, customAudioName = name)
                }
                _locationMessage.value = "تم حفظ صوت دعاء ما بعد الأذان: $name"
            } else {
                _locationMessage.value = "تعذر قراءة الملف الصوتي المختار للدعاء"
            }
        }
    }

    fun clearPostAdhanDuaCustomAudio() {
        viewModelScope.launch {
            prefsRepo.updatePostAdhanDuaSettings {
                it.copy(customAudioPath = "", customAudioName = "")
            }
            _locationMessage.value = "تمت استعادة الصوت التلقائي لدعاء ما بعد الأذان"
        }
    }

    fun previewPostAdhanDua() {
        val current = preferences.value?.postAdhanDua ?: PostAdhanDuaSettings()
        val audioPath = PostAdhanDuaHelper.effectiveAudioPath(getApplication(), current)
        val phrase = PostAdhanDuaHelper.speechPhraseFor(current.preset)
        val profile = PostAdhanDuaHelper.voiceProfileFor(current.preset)
        if (audioPath.isNotBlank()) {
            dhikrVoiceManager.toggleSpeak(
                phrase = phrase,
                customFilePath = audioPath,
                tag = "post_adhan_dua_preview",
                profile = profile
            )
        } else {
            dhikrVoiceManager.toggleSpeak(
                phrase = phrase,
                tag = "post_adhan_dua_preview",
                profile = profile
            )
        }
    }

    // Illustrated Mushaf & Quran Reciters actions
    fun loadMushafPage(page: Int, forceRefresh: Boolean = false) {
        val safePage = page.coerceIn(1, QuranCatalog.TOTAL_MUSHAF_PAGES)
        if (!forceRefresh && _mushafPagesCache.value[safePage] is MushafPageLoadResult.ImageReady) {
            return
        }
        if (_loadingMushafPages.value.contains(safePage)) return
        viewModelScope.launch {
            _loadingMushafPages.update { it + safePage }
            val result = quranMushafRepo.loadMushafPage(safePage, forceRefresh)
            _mushafPagesCache.update { current ->
                val updated = current + (safePage to result)
                if (updated.size <= 8) {
                    updated
                } else {
                    updated.entries
                        .sortedBy { kotlin.math.abs(it.key - safePage) }
                        .take(8)
                        .associate { it.key to it.value }
                }
            }
            _loadingMushafPages.update { it - safePage }
            refreshMushafOfflineSummary()
        }
    }

    fun setLastMushafPage(page: Int) {
        val safePage = page.coerceIn(1, QuranCatalog.TOTAL_MUSHAF_PAGES)
        viewModelScope.launch {
            prefsRepo.updateQuranPrefs { it.copy(lastMushafPage = safePage) }
        }
    }

    fun toggleMushafNightMode(night: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateQuranPrefs { it.copy(nightMode = night) }
        }
    }

    fun updateMushafAutoScrollSpeed(speedLevel: Int) {
        val clamped = speedLevel.coerceIn(1, 5)
        viewModelScope.launch {
            prefsRepo.updateQuranPrefs { it.copy(mushafAutoScrollSpeed = clamped) }
        }
    }

    fun toggleMushafBookmarkPage(page: Int) {
        val safePage = page.coerceIn(1, QuranCatalog.TOTAL_MUSHAF_PAGES)
        viewModelScope.launch {
            val wasBookmarked = prefsRepo.getSnapshot().quran.bookmarkedPages.contains(safePage)
            prefsRepo.updateQuranPrefs { current ->
                val next = if (wasBookmarked) {
                    current.bookmarkedPages - safePage
                } else {
                    current.bookmarkedPages + safePage
                }
                current.copy(bookmarkedPages = next)
            }
            _locationMessage.value = if (wasBookmarked) {
                "تمت إزالة علامة صفحة $safePage"
            } else {
                "تمت إضافة علامة حفظ لصفحة $safePage"
            }
        }
    }

    fun refreshMushafOfflineSummary() {
        viewModelScope.launch(Dispatchers.IO) {
            _mushafOfflineSummary.value = quranMushafRepo.getOfflineSummary()
        }
    }

    fun cacheCurrentSurahPages(surahNumber: Int) {
        val startPage = QuranCatalog.findSurah(surahNumber).startPage
        startMushafOfflineDownload(MushafOfflineScope.CURRENT_SURAH, currentPage = startPage)
    }

    fun startMushafOfflineDownload(
        scope: MushafOfflineScope,
        currentPage: Int = preferences.value?.quran?.lastMushafPage ?: 1
    ) {
        if (mushafOfflineJob?.isActive == true) return
        val safePage = currentPage.coerceIn(1, QuranCatalog.TOTAL_MUSHAF_PAGES)
        val range = when (scope) {
            MushafOfflineScope.FULL_ILLUSTRATED -> 1..QuranCatalog.TOTAL_MUSHAF_PAGES
            MushafOfflineScope.CURRENT_JUZ -> QuranCatalog.pageRangeForJuz(QuranCatalog.findJuzForPage(safePage))
            MushafOfflineScope.CURRENT_SURAH -> QuranCatalog.pageRangeForSurah(QuranCatalog.findSurahForPage(safePage).number)
        }
        val total = range.last - range.first + 1

        mushafOfflineJob = viewModelScope.launch {
            _isCachingSurahPages.value = true
            var cancelled = false
            _mushafOfflineDownloadState.value = MushafOfflineDownloadState(
                isRunning = true,
                scope = scope,
                completedPages = 0,
                totalPages = total,
                failedPages = 0,
                currentPage = range.first,
                currentPhaseLabelAr = scope.titleAr,
                summaryMessageAr = null
            )

            try {
                val (succeeded, failed) = quranMushafRepo.cachePageRangeWithProgress(
                    fromPage = range.first,
                    toPage = range.last,
                    isCancelled = { cancelled || mushafOfflineJob?.isActive != true },
                    onPhaseChange = { phase ->
                        _mushafOfflineDownloadState.update { it.copy(currentPhaseLabelAr = phase) }
                    },
                    onProgress = { completed, totalCount, pageNow, failedCount ->
                        _mushafOfflineDownloadState.update {
                            it.copy(
                                completedPages = completed,
                                totalPages = totalCount,
                                failedPages = failedCount,
                                currentPage = pageNow
                            )
                        }
                        if (completed % 15 == 0 || completed >= totalCount) {
                            refreshMushafOfflineSummary()
                        }
                    }
                )
                refreshMushafOfflineSummary()
                val msg = if (failed == 0) {
                    "اكتمل تحميل $succeeded صفحة للعمل بدون إنترنت ✓"
                } else {
                    "تم حفظ $succeeded صفحة بدون نت (تعذّر $failed صفحة — يمكنك استكمال الباقي لاحقاً)"
                }
                _mushafOfflineDownloadState.value = MushafOfflineDownloadState(
                    isRunning = false,
                    scope = scope,
                    completedPages = succeeded,
                    totalPages = total,
                    failedPages = failed,
                    summaryMessageAr = msg
                )
                _locationMessage.value = msg
                loadMushafPage(safePage, forceRefresh = false)
            } catch (_: CancellationException) {
                cancelled = true
                refreshMushafOfflineSummary()
                _mushafOfflineDownloadState.update {
                    it.copy(
                        isRunning = false,
                        summaryMessageAr = "تم إيقاف التحميل مؤقتاً — الصفحات المحملة محفوظة ويمكنك الاستكمال لاحقاً"
                    )
                }
            } finally {
                _isCachingSurahPages.value = false
            }
        }
    }

    fun cancelMushafOfflineDownload() {
        mushafOfflineJob?.cancel()
        mushafOfflineJob = null
        _isCachingSurahPages.value = false
        refreshMushafOfflineSummary()
    }

    fun clearAllMushafOfflineCache() {
        if (mushafOfflineJob?.isActive == true) return
        viewModelScope.launch {
            quranMushafRepo.clearAllPageCaches()
            _mushafPagesCache.value = emptyMap()
            refreshMushafOfflineSummary()
            _mushafOfflineDownloadState.value = MushafOfflineDownloadState(
                summaryMessageAr = "تم مسح ذاكرة صفحات المصحف المحملة"
            )
            _locationMessage.value = "تم مسح صفحات المصحف المحملة من الجهاز"
        }
    }

    fun markPermissionsOnboardingShown(shown: Boolean = true) {
        viewModelScope.launch {
            prefsRepo.updatePermissionsOnboardingShown(shown)
        }
    }

    fun selectQuranReciter(reciterId: String) {
        viewModelScope.launch {
            prefsRepo.updateQuranPrefs { it.copy(selectedReciterId = reciterId) }
        }
    }

    fun selectQuranSurah(surahNumber: Int) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        viewModelScope.launch {
            prefsRepo.updateQuranPrefs { it.copy(selectedSurahNumber = safeSurah) }
        }
    }

    fun togglePlaySurah(reciter: QuranReciter, surahNumber: Int) {
        quranMuallimPlayer.stopSession()
        viewModelScope.launch {
            prefsRepo.updateQuranPrefs {
                it.copy(
                    selectedReciterId = reciter.id,
                    selectedSurahNumber = surahNumber.coerceIn(1, 114)
                )
            }
            quranAudioManager.togglePlaySurah(reciter, surahNumber)
        }
    }

    fun stopQuranPlayback() {
        quranAudioManager.stopPlayback()
    }

    // Al-Mushaf Al-Muallim & All Qiraat Actions
    fun loadQiraatTeachersCatalog(forceRefresh: Boolean = false) {
        if (_isLoadingQiraatCatalog.value) return
        viewModelScope.launch {
            _isLoadingQiraatCatalog.value = true
            val dynamicList = qiraatRepo.loadDynamicQiraatTeachers(forceRefresh)
            _dynamicQiraatTeachers.value = dynamicList
            _isLoadingQiraatCatalog.value = false
        }
    }

    fun loadAllRecitersDirectory(forceRefresh: Boolean = false) {
        if (_isLoadingAllReciters.value) return
        viewModelScope.launch {
            _isLoadingAllReciters.value = true
            val liveReciters = qiraatRepo.loadAllMp3QuranReciters(forceRefresh)
            if (liveReciters.isNotEmpty()) {
                _allRecitersCatalog.value = QuranCatalog.mergeWithLiveDirectory(liveReciters)
            }
            if (_dynamicQiraatTeachers.value.isEmpty() || forceRefresh) {
                val dynamicTeachers = qiraatRepo.loadDynamicQiraatTeachers(forceRefresh = false)
                if (dynamicTeachers.isNotEmpty()) {
                    _dynamicQiraatTeachers.value = dynamicTeachers
                }
            }
            _isLoadingAllReciters.value = false
        }
    }

    fun updateQuranSearchQuery(query: String) {
        _quranSearchQuery.value = query
        quranSearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _quranVerseSearchResults.value = emptyList()
            _isSearchingQuranVerses.value = false
            return
        }
        quranSearchJob = viewModelScope.launch {
            _isSearchingQuranVerses.value = true
            val hits = withContext(Dispatchers.Default) {
                simpleQuranProvider.searchVerses(trimmed, limit = 80)
            }
            _quranVerseSearchResults.value = hits
            _isSearchingQuranVerses.value = false
        }
    }

    fun loadMuallimSurahAyahs(surahNumber: Int, riwayahId: String) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        viewModelScope.launch {
            _isLoadingMuallimAyahs.value = true
            val ayahs = qiraatRepo.loadSurahAyahs(safeSurah, riwayahId)
            _muallimSurahAyahs.value = ayahs
            quranMuallimPlayer.updateSurahAyahs(safeSurah, ayahs)
            _isLoadingMuallimAyahs.value = false
        }
    }

    fun selectMuallimRiwayah(riwayahId: String) {
        val riwayah = QiraatCatalog.findRiwayah(riwayahId)
        viewModelScope.launch {
            val currentSurah = prefsRepo.getSnapshot().quran.selectedSurahNumber
            val teachers = QiraatCatalog.teachersForRiwayah(
                riwayah.id,
                _dynamicQiraatTeachers.value,
                surahNumber = currentSurah
            )
            val defaultTeacherId = teachers.firstOrNull()?.id ?: "husary_muallim"
            prefsRepo.updateQuranPrefs {
                it.copy(
                    selectedRiwayahId = riwayah.id,
                    selectedMuallimTeacherId = defaultTeacherId
                )
            }
            loadMuallimSurahAyahs(currentSurah, riwayah.id)
        }
    }

    fun selectMuallimTeacher(teacherId: String) {
        viewModelScope.launch {
            prefsRepo.updateQuranPrefs { it.copy(selectedMuallimTeacherId = teacherId) }
        }
    }

    fun startMuallimSession(
        teacher: MuallimTeacherAudio,
        surahNumber: Int,
        startAyah: Int,
        endAyah: Int,
        initialAyah: Int = startAyah
    ) {
        quranAudioManager.stopPlayback()
        viewModelScope.launch {
            val safeSurah = surahNumber.coerceIn(1, 114)
            val expectedCount = QuranCatalog.findSurah(safeSurah).versesCount
            val qPrefs = prefsRepo.getSnapshot().quran
            prefsRepo.updateQuranPrefs {
                it.copy(
                    selectedRiwayahId = teacher.riwayahId,
                    selectedMuallimTeacherId = teacher.id,
                    selectedSurahNumber = safeSurah
                )
            }
            val currentAyahs = _muallimSurahAyahs.value
            val resolvedAyahs = if (currentAyahs.size == expectedCount && qPrefs.selectedSurahNumber == safeSurah) {
                currentAyahs
            } else {
                qiraatRepo.loadSurahAyahs(safeSurah, teacher.riwayahId).also { loaded ->
                    if (loaded.isNotEmpty()) {
                        _muallimSurahAyahs.value = loaded
                        quranMuallimPlayer.updateSurahAyahs(safeSurah, loaded)
                    }
                }
            }
            quranMuallimPlayer.startTeachingSession(
                teacher = teacher,
                surahNumber = safeSurah,
                startAyah = startAyah,
                endAyah = endAyah,
                initialAyah = initialAyah,
                targetAyahRepeats = qPrefs.muallimAyahRepeats,
                studentPauseSeconds = qPrefs.muallimPauseSeconds,
                playbackSpeed = qPrefs.muallimSpeed,
                surahAyahs = resolvedAyahs
            )
        }
    }

    fun togglePauseResumeMuallim() {
        quranMuallimPlayer.togglePauseResume()
    }

    fun stopMuallimSession() {
        quranMuallimPlayer.stopSession()
    }

    fun stepMuallimNextAyah(teacher: MuallimTeacherAudio) {
        quranMuallimPlayer.stepNextAyah(teacher)
    }

    fun stepMuallimPrevAyah(teacher: MuallimTeacherAudio) {
        quranMuallimPlayer.stepPrevAyah(teacher)
    }

    fun updateMuallimControls(
        repeats: Int? = null,
        pauseSec: Int? = null,
        speed: Float? = null,
        sectionLoops: Int? = null,
        startAyah: Int? = null,
        endAyah: Int? = null
    ) {
        quranMuallimPlayer.updateParameters(
            targetAyahRepeats = repeats,
            targetSectionLoops = sectionLoops,
            studentPauseSeconds = pauseSec,
            playbackSpeed = speed,
            startAyah = startAyah,
            endAyah = endAyah
        )
        viewModelScope.launch {
            prefsRepo.updateQuranPrefs { cur ->
                cur.copy(
                    muallimAyahRepeats = repeats ?: cur.muallimAyahRepeats,
                    muallimPauseSeconds = pauseSec ?: cur.muallimPauseSeconds,
                    muallimSpeed = speed ?: cur.muallimSpeed
                )
            }
        }
    }

    fun isMuallimSurahCached(teacher: MuallimTeacherAudio, surahNumber: Int): Boolean =
        quranMuallimPlayer.isSurahCachedForTeacher(teacher, surahNumber)

    fun getMuallimFolderSummary(): QiraatFolderSummary =
        quranMuallimPlayer.getFolderSummary()

    fun downloadMuallimSurahOffline(teacher: MuallimTeacherAudio, surahNumber: Int) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        quranMuallimPlayer.downloadSurahForOfflineMuallim(
            teacher = teacher,
            surahNumber = safeSurah,
            onCacheTextHook = { qiraatRepo.loadSurahAyahs(safeSurah, teacher.riwayahId) }
        )
    }

    fun downloadAllQiraatForSurah(surahNumber: Int) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val dyn = _dynamicQiraatTeachers.value
        val teachersPerRiwayah = QiraatCatalog.riwayat.mapNotNull { riwayah ->
            QiraatCatalog.teachersForRiwayah(
                riwayahId = riwayah.id,
                dynamicTeachers = dyn,
                surahNumber = safeSurah
            ).firstOrNull { it.riwayahId == riwayah.id && it.supportsSurah(safeSurah) }
        }
        quranMuallimPlayer.downloadAllAvailableQiraatForSurah(
            surahNumber = safeSurah,
            teachersByRiwayah = teachersPerRiwayah,
            onCacheTextsHook = {
                qiraatRepo.loadSurahAyahs(safeSurah, "hafs")
                qiraatRepo.loadSurahAyahs(safeSurah, "susi")
            }
        )
    }

    fun deleteMuallimOfflineSurah(teacher: MuallimTeacherAudio, surahNumber: Int) {
        quranMuallimPlayer.deleteTeacherOfflineSurah(teacher, surahNumber)
    }

    fun cancelMuallimOfflineDownload() {
        quranMuallimPlayer.cancelOfflineDownload()
    }

    fun downloadSurah(reciter: QuranReciter, surahNumber: Int) {
        viewModelScope.launch {
            val ok = quranAudioManager.downloadSurah(reciter, surahNumber)
            val surahName = QuranCatalog.findSurah(surahNumber).nameAr
            _locationMessage.value = if (ok) {
                "تم تحميل سورة $surahName بصوت ${reciter.nameAr}"
            } else {
                "تعذّر تحميل سورة $surahName الآن"
            }
        }
    }

    fun downloadAllNewRecitersSurah(surahNumber: Int) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        viewModelScope.launch {
            prefsRepo.updateQuranPrefs { it.copy(selectedSurahNumber = safeSurah) }
        }
        quranAudioManager.startDownloadForAllNewReciters(safeSurah)
    }

    fun cancelBatchRecitersDownload() {
        quranAudioManager.cancelBatchDownload()
    }

    fun deleteDownloadedSurah(reciterId: String, surahNumber: Int) {
        viewModelScope.launch {
            quranAudioManager.deleteDownloadedSurah(reciterId, surahNumber)
        }
    }

    fun clearAllLocalUserData() {
        viewModelScope.launch {
            audioManager.clearAllDownloads()
            quranAudioManager.clearAllDownloads()
            quranMuallimPlayer.clearAllOfflineQiraatFiles()
            mushafOfflineJob?.cancel()
            mushafOfflineJob = null
            quranMushafRepo.clearAllPageCaches()
            _mushafPagesCache.value = emptyMap()
            _mushafOfflineSummary.value = MushafOfflineSummary()
            _mushafOfflineDownloadState.value = MushafOfflineDownloadState()
            dhikrVoiceManager.deleteCustomAudioFile(preferences.value?.dhikrTimer?.customVoiceFilePath)
            db.prayerLogDao().deleteAll()
            adhkarRepo.resetAllAdhkarCounts()
            adhkarRepo.upsertTasbih(TasbihStatsEntity())
            prefsRepo.clearAllPreferences()
            AppUpdateDownloader.clearCachedApks(app)
            _appUpdateDownloadState.value = AppUpdateDownloadState.Idle
            _showAutoUpdateDialog.value = false
            _appUpdateStatusMessage.value = null
            AppUpdateScheduler.schedulePeriodicCheck(app, AppUpdateSettings())
            rescheduleAlarms()
        }
    }

    fun qiblaBearingFor(location: CityLocation): Double =
        QiblaCalculator.calculateBearing(location.latitude, location.longitude)

    fun distanceToKaabaKm(location: CityLocation): Int =
        QiblaCalculator.distanceToKaabaKm(location.latitude, location.longitude)

    private suspend fun rescheduleAlarms() {
        val snapshot = prefsRepo.getSnapshot()
        PrayerAlarmScheduler.scheduleUpcomingAlarms(app, snapshot)
        val nextDhikr = DhikrReminderScheduler.scheduleAll(app, snapshot.dhikrTimer)
        prefsRepo.updateNextDhikrTriggerMillis(nextDhikr)
        MiqatWidgetUpdater.updateAll(app)
    }

    override fun onCleared() {
        quizNetworkCallback?.let { callback ->
            runCatching {
                val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                cm?.unregisterNetworkCallback(callback)
            }
        }
        quizNetworkCallback = null
        audioManager.stopPreview()
        quranAudioManager.stopPlayback()
        quranMuallimPlayer.stopSession()
        dhikrVoiceManager.stop()
        super.onCleared()
    }
}
