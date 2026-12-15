package com.example

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTimeFilled
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextButton
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.alarm.DhikrReminderReceiver
import com.example.alarm.DhikrReminderScheduler
import com.example.data.local.DhikrTimerSettings
import com.example.data.local.QuranPrefs
import com.example.data.model.AppAppearanceSettings
import com.example.data.remote.AppUpdateDownloadState
import com.example.service.AdhanPlaybackService
import com.example.service.AlarmVolumeController
import com.example.ui.components.AdhanOverlayContent
import com.example.ui.components.CityPickerSheet
import com.example.ui.components.MiqatBackgroundContainer
import com.example.ui.components.NotificationPermissionsHelper
import com.example.ui.components.NotificationPermissionsSheet
import com.example.ui.screens.AdhkarScreen
import com.example.ui.screens.MuezzinsScreen
import com.example.ui.screens.PrayerTimesScreen
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MiqatTheme
import com.example.ui.viewmodel.MiqatViewModel
import com.example.worker.AppUpdateScheduler

sealed class MiqatDestination(
    val route: String,
    val labelAr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    data object PrayerTimes : MiqatDestination("prayer_times", "المواقيت", Icons.Filled.AccessTimeFilled, Icons.Outlined.AccessTime)
    data object Qibla : MiqatDestination("qibla", "القبلة", Icons.Filled.Explore, Icons.Outlined.Explore)
    data object Adhkar : MiqatDestination("adhkar", "الأذكار", Icons.Filled.MenuBook, Icons.Outlined.MenuBook)
    data object Muezzins : MiqatDestination("muezzins", "المؤذنون", Icons.Filled.MusicNote, Icons.Outlined.MusicNote)
    data object Settings : MiqatDestination("settings", "التخصيص", Icons.Filled.Tune, Icons.Outlined.Tune)
    data object Quran : MiqatDestination("quran", "القرآن", Icons.Filled.AutoStories, Icons.Outlined.AutoStories)
}

private val bottomDestinations = listOf(
    MiqatDestination.PrayerTimes,
    MiqatDestination.Qibla,
    MiqatDestination.Adhkar,
    MiqatDestination.Muezzins,
    MiqatDestination.Settings
)

data class ExternalDhikrLaunch(
    val kind: String,
    val phrase: String,
    val nonce: Int
)

class MainActivity : ComponentActivity() {
    private var updateTriggerNonce by mutableStateOf(0)
    private var dhikrLaunch by mutableStateOf<ExternalDhikrLaunch?>(null)
    private var dhikrLaunchCounter = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        volumeControlStream = AudioManager.STREAM_ALARM
        AlarmVolumeController.readAllStreamsPercent(this)
        handleIncomingIntent(intent)
        setContent {
            MiqatRootApp(
                externalUpdateTriggerNonce = updateTriggerNonce,
                externalDhikrLaunch = dhikrLaunch
            )
        }
    }

    override fun onResume() {
        super.onResume()
        volumeControlStream = AudioManager.STREAM_ALARM
        AlarmVolumeController.readAllStreamsPercent(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(incomingIntent: Intent?) {
        if (incomingIntent == null) return
        if (incomingIntent.getBooleanExtra(AppUpdateScheduler.EXTRA_TRIGGER_APP_UPDATE_INSTALL, false)) {
            updateTriggerNonce++
        }
        if (incomingIntent.getBooleanExtra(DhikrReminderReceiver.EXTRA_OPEN_DHIKR_FROM_NOTIFICATION, false)) {
            val kind = incomingIntent.getStringExtra(DhikrReminderScheduler.EXTRA_REMINDER_KIND)
                ?: DhikrReminderScheduler.KIND_PERIODIC
            val phrase = incomingIntent.getStringExtra(DhikrReminderScheduler.EXTRA_DHIKR_PHRASE).orEmpty()
            dhikrLaunchCounter++
            dhikrLaunch = ExternalDhikrLaunch(
                kind = kind,
                phrase = phrase,
                nonce = dhikrLaunchCounter
            )
            incomingIntent.removeExtra(DhikrReminderReceiver.EXTRA_OPEN_DHIKR_FROM_NOTIFICATION)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP || event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                AlarmVolumeController.handleHardwareVolumeKey(
                    context = this,
                    raise = event.keyCode == KeyEvent.KEYCODE_VOLUME_UP,
                    showSystemUi = true
                )
            }
            return true
        }
        return super.dispatchKeyEvent(event)
    }
}

@Composable
fun MiqatRootApp(
    viewModel: MiqatViewModel = viewModel(),
    externalUpdateTriggerNonce: Int = 0,
    externalDhikrLaunch: ExternalDhikrLaunch? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val schedule by viewModel.scheduleState.collectAsStateWithLifecycle()
    val prayerLogs by viewModel.todayPrayerLogs.collectAsStateWithLifecycle()
    val isDetectingGps by viewModel.isDetectingLocation.collectAsStateWithLifecycle()
    val isSyncingOnline by viewModel.isSyncingOnline.collectAsStateWithLifecycle()
    val onlineSyncStatus by viewModel.onlineSyncStatus.collectAsStateWithLifecycle()
    val locationMessage by viewModel.locationMessage.collectAsStateWithLifecycle()
    val compassReading by viewModel.compassReading.collectAsStateWithLifecycle()
    val selectedDhikrCategory by viewModel.selectedDhikrCategory.collectAsStateWithLifecycle()
    val dhikrCategoryCounts by viewModel.dhikrCategoryCounts.collectAsStateWithLifecycle()
    val dhikrSearchQuery by viewModel.dhikrSearchQuery.collectAsStateWithLifecycle()
    val adhkarList by viewModel.adhkarList.collectAsStateWithLifecycle()
    val tasbihStats by viewModel.tasbihStats.collectAsStateWithLifecycle()
    val dailyTasbihToday by viewModel.dailyTasbihToday.collectAsStateWithLifecycle()
    val recentDailyTasbihLogs by viewModel.recentDailyTasbihLogs.collectAsStateWithLifecycle()
    val notifiedDhikrPhrase by viewModel.notifiedDhikrPhrase.collectAsStateWithLifecycle()
    val downloadedMuezzins by viewModel.downloadedMuezzins.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val dhikrVoiceState by viewModel.dhikrVoiceState.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val downloadErrors by viewModel.downloadErrors.collectAsStateWithLifecycle()
    val dhikrTimerRemainingMillis by viewModel.dhikrTimerRemainingMillis.collectAsStateWithLifecycle()
    val queuedWorkCount by viewModel.queuedBackgroundPrayerWorkCount.collectAsStateWithLifecycle()
    val isCheckingAppUpdate by viewModel.isCheckingAppUpdate.collectAsStateWithLifecycle()
    val appUpdateStatusMessage by viewModel.appUpdateStatusMessage.collectAsStateWithLifecycle()
    val appUpdateDownloadState by viewModel.appUpdateDownloadState.collectAsStateWithLifecycle()
    val showAutoUpdateDialog by viewModel.showAutoUpdateDialog.collectAsStateWithLifecycle()
    val downloadedSurahs by viewModel.downloadedSurahs.collectAsStateWithLifecycle()
    val quranPlaybackState by viewModel.quranPlaybackState.collectAsStateWithLifecycle()
    val quranDownloadProgress by viewModel.quranDownloadProgress.collectAsStateWithLifecycle()
    val quranDownloadErrors by viewModel.quranDownloadErrors.collectAsStateWithLifecycle()
    val quranBatchDownloadState by viewModel.quranBatchDownloadState.collectAsStateWithLifecycle()
    val mushafPagesCache by viewModel.mushafPagesCache.collectAsStateWithLifecycle()
    val loadingMushafPages by viewModel.loadingMushafPages.collectAsStateWithLifecycle()
    val isMushafFullscreenState = remember { mutableStateOf(false) }
    var isMushafFullscreen by isMushafFullscreenState
    val isCachingSurahPages by viewModel.isCachingSurahPages.collectAsStateWithLifecycle()
    val mushafOfflineSummary by viewModel.mushafOfflineSummary.collectAsStateWithLifecycle()
    val mushafOfflineDownloadState by viewModel.mushafOfflineDownloadState.collectAsStateWithLifecycle()
    val alafasyDownloadState by viewModel.alafasyDownloadState.collectAsStateWithLifecycle()
    val isDownloadingShaarawyDua by viewModel.isDownloadingShaarawyDua.collectAsStateWithLifecycle()
    var devicePermsStatus by remember { mutableStateOf(NotificationPermissionsHelper.evaluate(context)) }
    var showPermissionsWizardSheet by remember { mutableStateOf(false) }
    val dynamicQiraatTeachers by viewModel.dynamicQiraatTeachers.collectAsStateWithLifecycle()
    val isLoadingQiraatCatalog by viewModel.isLoadingQiraatCatalog.collectAsStateWithLifecycle()
    val muallimSurahAyahs by viewModel.muallimSurahAyahs.collectAsStateWithLifecycle()
    val isLoadingMuallimAyahs by viewModel.isLoadingMuallimAyahs.collectAsStateWithLifecycle()
    val muallimPlaybackState by viewModel.muallimPlaybackState.collectAsStateWithLifecycle()
    val muallimOfflineDownloadState by viewModel.muallimOfflineDownloadState.collectAsStateWithLifecycle()
    val muallimOfflineCacheVersion by viewModel.muallimOfflineCacheVersion.collectAsStateWithLifecycle()
    val muallimFolderSummary = remember(muallimOfflineCacheVersion) { viewModel.getMuallimFolderSummary() }
    val allRecitersCatalog by viewModel.allRecitersCatalog.collectAsStateWithLifecycle()
    val isLoadingAllReciters by viewModel.isLoadingAllReciters.collectAsStateWithLifecycle()
    val quranSearchQuery by viewModel.quranSearchQuery.collectAsStateWithLifecycle()
    val quranVerseSearchResults by viewModel.quranVerseSearchResults.collectAsStateWithLifecycle()
    val isSearchingQuranVerses by viewModel.isSearchingQuranVerses.collectAsStateWithLifecycle()
    val dailyQuizState by viewModel.dailyQuizState.collectAsStateWithLifecycle()
    val dailyWisdomState by viewModel.dailyWisdomState.collectAsStateWithLifecycle()
    val activeAdhanState by AdhanPlaybackService.activeAdhanState.collectAsStateWithLifecycle()
    val liveAlarmVolumePercent by AlarmVolumeController.liveAlarmVolumePercent.collectAsStateWithLifecycle()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppResumed()
                devicePermsStatus = NotificationPermissionsHelper.evaluate(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(externalUpdateTriggerNonce) {
        if (externalUpdateTriggerNonce > 0) {
            viewModel.installReadyApkNow()
        }
    }

    LaunchedEffect(prefs?.alarmVolume) {
        val alarmVol = prefs?.alarmVolume ?: return@LaunchedEffect
        AlarmVolumeController.syncBoostSettings(alarmVol.boostEnabled, alarmVol.loudnessGainMb)
        AlarmVolumeController.syncVolumeKeyBehavior(alarmVol.hardwareKeysSyncAllStreams)
    }

    DisposableEffect(context) {
        val activity = context as? Activity
        activity?.volumeControlStream = AudioManager.STREAM_ALARM
        AlarmVolumeController.readAllStreamsPercent(context)
        val volumeObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                AlarmVolumeController.readAllStreamsPercent(context)
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                Settings.System.CONTENT_URI,
                true,
                volumeObserver
            )
        }
        onDispose {
            runCatching {
                context.contentResolver.unregisterContentObserver(volumeObserver)
            }
        }
    }

    val appearance = prefs?.appearance ?: AppAppearanceSettings()
    val snackbarHostState = remember { SnackbarHostState() }
    var showCityPicker by remember { mutableStateOf(false) }
    var requestedAdhkarTab by remember { mutableStateOf<Int?>(null) }
    var requestedQuranTab by remember { mutableStateOf<Int?>(null) }

    // Runtime notification-only launcher (triggered from wizard button)
    val runtimeNotifOnlyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        devicePermsStatus = NotificationPermissionsHelper.evaluate(context)
    }

    val isRobolectric = remember { Build.FINGERPRINT.equals("robolectric", ignoreCase = true) }

    // First-install onboarding: request runtime permissions (notifications + location),
    // then open the guided NotificationPermissionsSheet on real devices if special permissions remain.
    val startupRuntimePermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val latest = NotificationPermissionsHelper.evaluate(context)
        devicePermsStatus = latest
        viewModel.markPermissionsOnboardingShown(true)
        val locGranted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (locGranted) {
            viewModel.detectGpsLocation()
        }
        if (!latest.allEssentialNotificationsGranted && !isRobolectric) {
            showPermissionsWizardSheet = true
        }
    }

    var startupPermissionsTriggered by remember { mutableStateOf(false) }
    LaunchedEffect(prefs?.permissionsOnboardingShown, externalDhikrLaunch) {
        val snapshot = prefs ?: return@LaunchedEffect
        if (startupPermissionsTriggered || snapshot.permissionsOnboardingShown || externalDhikrLaunch != null) {
            return@LaunchedEffect
        }
        startupPermissionsTriggered = true
        val missing = NotificationPermissionsHelper.missingStartupRuntimePermissions(context)
        if (missing.isNotEmpty()) {
            startupRuntimePermissionsLauncher.launch(missing)
        } else {
            val latest = NotificationPermissionsHelper.evaluate(context)
            devicePermsStatus = latest
            viewModel.markPermissionsOnboardingShown(true)
            if (!latest.allEssentialNotificationsGranted && !isRobolectric) {
                showPermissionsWizardSheet = true
            }
        }
    }

    // Location permission launcher for GPS detection
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        devicePermsStatus = NotificationPermissionsHelper.evaluate(context)
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.detectGpsLocation()
        }
    }

    val requestGpsWithPermission: () -> Unit = {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            viewModel.detectGpsLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(locationMessage) {
        locationMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearLocationMessage()
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: MiqatDestination.PrayerTimes.route

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    var handledDhikrNonce by remember { mutableStateOf(0) }
    LaunchedEffect(externalDhikrLaunch?.nonce, backStackEntry) {
        val launch = externalDhikrLaunch ?: return@LaunchedEffect
        if (backStackEntry == null || launch.nonce == handledDhikrNonce) return@LaunchedEffect
        handledDhikrNonce = launch.nonce
        val targetTab = viewModel.handleDhikrNotificationTap(
            kind = launch.kind,
            phrase = launch.phrase
        )
        requestedAdhkarTab = targetTab
        navigateTo(MiqatDestination.Adhkar.route)
    }

    val isImmersiveQuran = isMushafFullscreen && currentRoute == MiqatDestination.Quran.route
    val hostView = LocalView.current
    DisposableEffect(isImmersiveQuran, hostView) {
        val window = (hostView.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, hostView) }
        if (isImmersiveQuran && controller != null) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else if (controller != null) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (isImmersiveQuran && controller != null) {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    MiqatTheme(appearance = appearance) {
        MiqatBackgroundContainer(appearance = appearance) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 680.dp

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = if (isImmersiveQuran) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (!useNavRail && !isImmersiveQuran) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                            ) {
                                bottomDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTo(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.labelAr
                                            )
                                        },
                                        label = { Text(dest.labelAr) },
                                        modifier = Modifier.testTag("nav_${dest.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = if (isImmersiveQuran) {
                            Modifier.fillMaxSize()
                        } else {
                            Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        }
                    ) {
                        if (useNavRail && !isImmersiveQuran) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
                            ) {
                                bottomDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTo(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.labelAr
                                            )
                                        },
                                        label = { Text(dest.labelAr) },
                                        modifier = Modifier.testTag("rail_${dest.route}")
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = MiqatDestination.PrayerTimes.route,
                            modifier = Modifier.weight(1f)
                        ) {
                            composable(MiqatDestination.PrayerTimes.route) {
                                PrayerTimesScreen(
                                    schedule = schedule,
                                    prefs = prefs,
                                    prayerLogs = prayerLogs,
                                    isDetectingGps = isDetectingGps,
                                    isSpeakingSalawat = dhikrVoiceState.isSpeaking,
                                    downloadedMuezzinIds = downloadedMuezzins.keys,
                                    onOpenCityPicker = { showCityPicker = true },
                                    onRequestGps = requestGpsWithPermission,
                                    onTogglePrayerLogged = viewModel::togglePrayerCompleted,
                                    onTogglePrayerAdhan = viewModel::togglePrayerAdhanEnabled,
                                    onUpdatePrayerAlert = { type, mode, preMin, muezzinId ->
                                        viewModel.updatePrayerAlert(
                                            type = type,
                                            mode = mode,
                                            preReminderMinutes = preMin,
                                            muezzinId = muezzinId,
                                            updateMuezzin = true
                                        )
                                    },
                                    onPreviewMuezzin = viewModel::togglePreviewMuezzin,
                                    onToggleSpeakSalawat = {
                                        viewModel.toggleSpeakDhikr(
                                            phrase = prefs?.dhikrTimer?.phrase ?: "اللهم صلِّ على سيدنا محمد",
                                            tag = "home_marquee_salawat",
                                            allowCustomAudio = true
                                        )
                                    },
                                    onToggleAlarmBoostEnabled = viewModel::updateAlarmBoostEnabled,
                                    onUpdateAlarmVolumePercent = viewModel::updateAlarmVolumePercent,
                                    onUpdateMusicVolumePercent = viewModel::updateMusicStreamVolumePercent,
                                    onUpdateRingVolumePercent = viewModel::updateRingStreamVolumePercent,
                                    onToggleHardwareKeysSyncAll = viewModel::updateHardwareKeysSyncAllStreams,
                                    onUpdateAlarmLoudnessGainMb = viewModel::updateAlarmLoudnessGainMb,
                                    onMaximizeAlarmVolume = viewModel::activateMaxAlarmBoostNow,
                                    onTestAdhanService = viewModel::testAdhanAlertNow,
                                    onStopAdhanService = viewModel::stopActiveAdhanService,
                                    onNavigateToQuran = {
                                        requestedQuranTab = 0
                                        navController.navigate(MiqatDestination.Quran.route) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onNavigateToReciters = {
                                        requestedQuranTab = 2
                                        navController.navigate(MiqatDestination.Quran.route) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onNavigateToAdhkar = {
                                        requestedAdhkarTab = 0
                                        navigateTo(MiqatDestination.Adhkar.route)
                                    },
                                    onNavigateToTasbih = {
                                        requestedAdhkarTab = 1
                                        navigateTo(MiqatDestination.Adhkar.route)
                                    },
                                    onNavigateToQibla = { navigateTo(MiqatDestination.Qibla.route) },
                                    onNavigateToMuezzins = { navigateTo(MiqatDestination.Muezzins.route) },
                                    onNavigateToSettings = { navigateTo(MiqatDestination.Settings.route) },
                                    onTogglePreReminderVoice = viewModel::updatePreReminderVoiceEnabled,
                                    onSelectPreReminderSoundPack = viewModel::updatePreReminderSoundPack,
                                    onPreviewEgyptianPreReminder = { name, mins ->
                                        viewModel.previewEgyptianPrePrayerVoice(name, mins)
                                    },
                                    onToggleFajrWakeupReminder = viewModel::updateFajrWakeupReminderEnabled,
                                    onCycleBackgroundPreset = viewModel::cycleNextBackgroundPreset,
                                    devicePermissionsStatus = devicePermsStatus,
                                    onOpenPermissionsWizard = { showPermissionsWizardSheet = true },
                                    dailyQuizState = dailyQuizState,
                                    onCheckDailyQuizSync = { viewModel.loadOrAutoRenewDailyQuiz(forceOnline = false) },
                                    onToggleDailyQuizAutoRenew = viewModel::toggleDailyQuizAutoRenew,
                                    onRefreshDailyQuizOnline = { viewModel.loadOrAutoRenewDailyQuiz(forceOnline = true) },
                                    onNextDailyQuizRound = { viewModel.loadOrAutoRenewDailyQuiz(forceOnline = false, nextRound = true) },
                                    onDailyQuizCompleted = viewModel::recordDailyQuizCompletion,
                                    dailyWisdomState = dailyWisdomState,
                                    onCheckDailyWisdomSync = { viewModel.loadOrAutoRenewDailyWisdom(forceOnline = false) },
                                    onToggleDailyWisdomEnabled = viewModel::toggleDailyWisdomEnabled,
                                    onToggleDailyWisdomAutoRenew = viewModel::toggleDailyWisdomAutoRenew,
                                    onRefreshDailyWisdomOnline = { viewModel.loadOrAutoRenewDailyWisdom(forceOnline = true) },
                                    onAnotherDailyWisdom = { viewModel.loadOrAutoRenewDailyWisdom(forceOnline = false, anotherWisdom = true) }
                                )
                            }

                            composable(MiqatDestination.Quran.route) {
                                QuranScreen(
                                    quranPrefs = prefs?.quran ?: QuranPrefs(),
                                    mushafPagesCache = mushafPagesCache,
                                    loadingMushafPages = loadingMushafPages,
                                    isCachingSurahPages = isCachingSurahPages,
                                    downloadedSurahs = downloadedSurahs,
                                    playbackState = quranPlaybackState,
                                    downloadProgress = quranDownloadProgress,
                                    downloadErrors = quranDownloadErrors,
                                    batchDownloadState = quranBatchDownloadState,
                                    dynamicQiraatTeachers = dynamicQiraatTeachers,
                                    isLoadingQiraatCatalog = isLoadingQiraatCatalog,
                                    muallimSurahAyahs = muallimSurahAyahs,
                                    isLoadingMuallimAyahs = isLoadingMuallimAyahs,
                                    muallimPlaybackState = muallimPlaybackState,
                                    muallimOfflineDownloadState = muallimOfflineDownloadState,
                                    muallimOfflineCacheVersion = muallimOfflineCacheVersion,
                                    muallimFolderSummary = muallimFolderSummary,
                                    isMuallimSurahCached = viewModel::isMuallimSurahCached,
                                    requestedSubTab = requestedQuranTab,
                                    onSubTabHandled = { requestedQuranTab = null },
                                    onBack = { navController.popBackStack() },
                                    onLoadMushafPage = viewModel::loadMushafPage,
                                    onPageChanged = viewModel::setLastMushafPage,
                                    onToggleNightMode = viewModel::toggleMushafNightMode,
                                    onToggleBookmarkPage = viewModel::toggleMushafBookmarkPage,
                                    onCacheSurahPages = viewModel::cacheCurrentSurahPages,
                                    onSelectSurahForAudio = viewModel::selectQuranSurah,
                                    onTogglePlaySurah = viewModel::togglePlaySurah,
                                    onStopPlayback = viewModel::stopQuranPlayback,
                                    onDownloadSurah = viewModel::downloadSurah,
                                    onDownloadAllNewReciters = viewModel::downloadAllNewRecitersSurah,
                                    onCancelBatchDownload = viewModel::cancelBatchRecitersDownload,
                                    onDeleteDownloadedSurah = viewModel::deleteDownloadedSurah,
                                    onLoadQiraatCatalog = viewModel::loadQiraatTeachersCatalog,
                                    onLoadMuallimSurahAyahs = viewModel::loadMuallimSurahAyahs,
                                    onSelectMuallimRiwayah = viewModel::selectMuallimRiwayah,
                                    onSelectMuallimTeacher = viewModel::selectMuallimTeacher,
                                    onStartMuallimSession = viewModel::startMuallimSession,
                                    onTogglePauseResumeMuallim = viewModel::togglePauseResumeMuallim,
                                    onStopMuallimSession = viewModel::stopMuallimSession,
                                    onStepMuallimNextAyah = viewModel::stepMuallimNextAyah,
                                    onStepMuallimPrevAyah = viewModel::stepMuallimPrevAyah,
                                    onUpdateMuallimControls = viewModel::updateMuallimControls,
                                    onDownloadMuallimOffline = viewModel::downloadMuallimSurahOffline,
                                    onDownloadAllQiraatForSurah = viewModel::downloadAllQiraatForSurah,
                                    onDeleteMuallimOffline = viewModel::deleteMuallimOfflineSurah,
                                    onCancelMuallimOfflineDownload = viewModel::cancelMuallimOfflineDownload,
                                    mushafOfflineSummary = mushafOfflineSummary,
                                    mushafOfflineDownloadState = mushafOfflineDownloadState,
                                    onStartMushafOfflineDownload = viewModel::startMushafOfflineDownload,
                                    onCancelMushafOfflineDownload = viewModel::cancelMushafOfflineDownload,
                                    onClearMushafOfflineCache = viewModel::clearAllMushafOfflineCache,
                                    onUpdateAutoScrollSpeed = viewModel::updateMushafAutoScrollSpeed,
                                    onMushafFullscreenChanged = { isMushafFullscreen = it },
                                    allRecitersCatalog = allRecitersCatalog,
                                    isLoadingAllReciters = isLoadingAllReciters,
                                    onLoadAllReciters = viewModel::loadAllRecitersDirectory,
                                    quranSearchQuery = quranSearchQuery,
                                    quranVerseSearchResults = quranVerseSearchResults,
                                    isSearchingQuranVerses = isSearchingQuranVerses,
                                    onQuranSearchQueryChange = viewModel::updateQuranSearchQuery
                                )
                            }

                            composable(MiqatDestination.Qibla.route) {
                                QiblaScreen(
                                    location = prefs?.location,
                                    compassReading = compassReading,
                                    onRequestGps = requestGpsWithPermission,
                                    onOpenCityPicker = { showCityPicker = true }
                                )
                            }

                            composable(MiqatDestination.Adhkar.route) {
                                AdhkarScreen(
                                    selectedCategory = selectedDhikrCategory,
                                    adhkarList = adhkarList,
                                    categoryCounts = dhikrCategoryCounts,
                                    dhikrSearchQuery = dhikrSearchQuery,
                                    tasbihStats = tasbihStats,
                                    tasbihHapticEnabled = prefs?.tasbihHapticEnabled ?: true,
                                    dhikrTimerSettings = prefs?.dhikrTimer ?: DhikrTimerSettings(),
                                    dhikrTimerRemainingMillis = dhikrTimerRemainingMillis,
                                    dhikrVoiceState = dhikrVoiceState,
                                    onSelectCategory = viewModel::selectDhikrCategory,
                                    onSearchQueryChange = viewModel::updateDhikrSearchQuery,
                                    onAddCustomDhikr = viewModel::addCustomDhikr,
                                    onDeleteCustomDhikr = viewModel::deleteCustomDhikr,
                                    onIncrementDhikr = viewModel::incrementDhikr,
                                    onResetCategory = viewModel::resetCategoryCounts,
                                    onIncrementTasbih = viewModel::incrementTasbih,
                                    onResetTasbih = viewModel::resetTasbihCurrent,
                                    onUpdateTasbihPhrase = viewModel::updateTasbihPhrase,
                                    onUpdateTasbihTarget = viewModel::updateTasbihTarget,
                                    onToggleTasbihHaptic = viewModel::updateTasbihHaptic,
                                    onTogglePeriodicDhikrTimer = viewModel::togglePeriodicDhikrTimer,
                                    onUpdateDhikrTimerPhrase = viewModel::updateDhikrTimerPhrase,
                                    onUpdateDhikrTimerInterval = viewModel::updateDhikrTimerInterval,
                                    onToggleDhikrTimerSound = viewModel::toggleDhikrTimerSound,
                                    onToggleDhikrTimerVoice = viewModel::toggleDhikrTimerVoice,
                                    onUpdateDhikrVoiceProfile = viewModel::updateDhikrVoiceProfile,
                                    onImportCustomDhikrVoice = viewModel::importCustomDhikrVoice,
                                    onClearCustomDhikrVoice = viewModel::clearCustomDhikrVoice,
                                    onToggleSpeakDhikr = viewModel::toggleSpeakDhikr,
                                    onToggleDhikrTimerQuietNight = viewModel::toggleDhikrTimerQuietNight,
                                    onUpdateMorningAdhkarReminder = viewModel::updateMorningAdhkarReminder,
                                    onUpdateEveningAdhkarReminder = viewModel::updateEveningAdhkarReminder,
                                    onTestDhikrNotification = viewModel::testDhikrNotificationNow,
                                    requestedSubTab = requestedAdhkarTab,
                                    onSubTabHandled = { requestedAdhkarTab = null },
                                    notifiedDhikrPhrase = notifiedDhikrPhrase,
                                    onDismissNotifiedBanner = viewModel::dismissNotifiedDhikrBanner,
                                    dailyTasbihToday = dailyTasbihToday,
                                    recentDailyTasbihLogs = recentDailyTasbihLogs,
                                    onSaveDailyTasbih = viewModel::saveDailyTasbihNow,
                                    tasbihAutoAdvanceEnabled = prefs?.tasbihAutoAdvanceEnabled ?: true,
                                    onToggleTasbihAutoAdvance = viewModel::updateTasbihAutoAdvance,
                                    onSpeakDhikrAlafasy = { phrase, tag ->
                                        viewModel.toggleSpeakDhikr(
                                            phrase = phrase,
                                            tag = tag,
                                            allowCustomAudio = false,
                                            forceProfile = com.example.service.DhikrVoiceProfile.ALAFASY
                                        )
                                    },
                                    alafasyDownloadState = alafasyDownloadState,
                                    onDownloadAlafasyPack = viewModel::downloadAlafasyDhikrAudioPack,
                                    onPlayAlafasySession = viewModel::playAlafasyCategorySession
                                )
                            }

                            composable(MiqatDestination.Muezzins.route) {
                                MuezzinsScreen(
                                    selectedMuezzinId = prefs?.selectedMuezzinId ?: com.example.data.model.MuezzinCatalog.DEFAULT_ADHAN_ID,
                                    downloadedMap = downloadedMuezzins,
                                    customAudioNames = prefs?.customAudioNames ?: emptyMap(),
                                    alertConfigs = prefs?.alertConfigs ?: emptyMap(),
                                    playbackState = playbackState,
                                    downloadProgress = downloadProgress,
                                    downloadErrors = downloadErrors,
                                    onSelectMuezzin = viewModel::selectMuezzin,
                                    onTogglePreview = viewModel::togglePreviewMuezzin,
                                    onDownloadMuezzin = viewModel::downloadMuezzin,
                                    onDeleteDownload = viewModel::deleteMuezzinDownload,
                                    onImportLocalAudio = viewModel::importLocalAudioFile,
                                    onTogglePrayerAdhan = viewModel::togglePrayerAdhanEnabled,
                                    onSelectPrayerMuezzin = viewModel::updatePrayerMuezzin,
                                    onTestAdhanService = viewModel::testAdhanAlertNow,
                                    onStopAdhanService = viewModel::stopActiveAdhanService,
                                    postAdhanDua = prefs?.postAdhanDua ?: com.example.data.local.PostAdhanDuaSettings(),
                                    isDownloadingShaarawyDua = isDownloadingShaarawyDua,
                                    onTogglePostAdhanDua = viewModel::updatePostAdhanDuaEnabled,
                                    onSelectPostAdhanDuaPreset = viewModel::updatePostAdhanDuaPreset,
                                    onDownloadShaarawyDuaAudio = viewModel::downloadShaarawyPostAdhanDuaAudio,
                                    onPreviewPostAdhanDua = viewModel::previewPostAdhanDua,
                                    onBack = {
                                        if (!navController.popBackStack()) {
                                            navigateTo(MiqatDestination.PrayerTimes.route)
                                        }
                                    }
                                )
                            }

                            composable(MiqatDestination.Settings.route) {
                                SettingsScreen(
                                    prefs = prefs,
                                    isDetectingGps = isDetectingGps,
                                    isSyncingOnline = isSyncingOnline,
                                    onlineSyncStatus = onlineSyncStatus,
                                    queuedWorkCount = queuedWorkCount,
                                    isCheckingAppUpdate = isCheckingAppUpdate,
                                    appUpdateStatusMessage = appUpdateStatusMessage,
                                    onOpenCityPicker = { showCityPicker = true },
                                    onRequestGps = requestGpsWithPermission,
                                    onUpdateTimingSource = viewModel::updateTimingSource,
                                    onSyncOnlineNow = viewModel::syncOnlinePrayerTimesNow,
                                    onUpdatePrayerOffset = viewModel::updatePrayerOffset,
                                    onUpdateAutoDstEnabled = viewModel::updateAutoDstEnabled,
                                    onUpdateDstOffset = viewModel::updateDstOffsetMinutes,
                                    onResetManualOffsets = viewModel::resetManualPrayerOffsets,
                                    onTestWorkManagerNotification = viewModel::testWorkManagerPrayerNotification,
                                    onToggleAutoUpdateCheck = viewModel::toggleAutoUpdateCheck,
                                    onSaveAndCheckAppUpdate = viewModel::saveUpdateManifestAndCheckNow,
                                    onUpdateThemeMode = viewModel::updateThemeMode,
                                    onUpdateColorStyle = viewModel::updateColorStyle,
                                    onUpdateBackgroundPreset = viewModel::updateBackgroundPreset,
                                    onUpdateBackgroundDimOpacity = viewModel::updateBackgroundDimOpacity,
                                    onUpdateUse24Hour = viewModel::updateUse24HourFormat,
                                    onUpdateCalcMethod = viewModel::updateCalculationMethod,
                                    onUpdateJuristicMethod = viewModel::updateJuristicMethod,
                                    onUpdateHighLatRule = viewModel::updateHighLatitudeRule,
                                    onClearAllLocalData = viewModel::clearAllLocalUserData,
                                    appUpdateDownloadState = appUpdateDownloadState,
                                    onDownloadAndInstallUpdate = viewModel::downloadAndInstallPendingUpdate,
                                    onInstallReadyApk = viewModel::installReadyApkNow,
                                    onOpenInstallPermission = viewModel::openInstallPermissionSettings,
                                    onResetDefaultManifestUrl = viewModel::resetUpdateFeedToDefault,
                                    onUpdateAutoSilentEnabled = viewModel::updateAutoSilentEnabled,
                                    onToggleAutoSilentPrayer = viewModel::toggleAutoSilentPrayer,
                                    onUpdateAutoSilentDelay = viewModel::updateAutoSilentDelayMinutes,
                                    onUpdateAutoSilentDuration = viewModel::updateAutoSilentDurationMinutes,
                                    onUpdateAutoSilentMode = viewModel::updateAutoSilentMode,
                                    onRestoreRingerNow = viewModel::restoreRingerModeNow,
                                    onUpdatePreReminderVoiceEnabled = viewModel::updatePreReminderVoiceEnabled,
                                    onSelectPreReminderSoundPack = viewModel::updatePreReminderSoundPack,
                                    onApplyGlobalPreReminderMinutes = viewModel::applyGlobalPreReminderMinutes,
                                    onUpdatePrayerPreReminderMinutes = viewModel::updatePrayerPreReminderMinutes,
                                    onPreviewPrePrayerByName = { id, name ->
                                        viewModel.previewEgyptianPrePrayerVoice(name, 10, id)
                                    },
                                    onTestPrePrayerEgyptianVoice = { viewModel.previewEgyptianPrePrayerVoice("الظهر", 10) },
                                    onUpdateRamadanAlertsEnabled = viewModel::updateRamadanAlertsEnabled,
                                    onUpdateRamadanPreSuhoor60Enabled = viewModel::updateRamadanPreSuhoor60Enabled,
                                    onUpdateRamadanPreSuhoorEnabled = viewModel::updateRamadanPreSuhoorEnabled,
                                    onUpdateRamadanSuhoorEnabled = viewModel::updateRamadanSuhoorEnabled,
                                    onUpdateRamadanIftarEnabled = viewModel::updateRamadanIftarEnabled,
                                    onUpdateRamadanSuhoorOffsetMinutes = viewModel::updateRamadanSuhoorMinutesBeforeFajr,
                                    onPreviewRamadanVoice = viewModel::previewRamadanEgyptianVoice,
                                    onUpdatePostAdhanDuaEnabled = viewModel::updatePostAdhanDuaEnabled,
                                    onSelectPostAdhanDuaPreset = viewModel::updatePostAdhanDuaPreset,
                                    onDownloadShaarawyDuaAudio = viewModel::downloadShaarawyPostAdhanDuaAudio,
                                    isDownloadingShaarawyDua = isDownloadingShaarawyDua,
                                    onPickPostAdhanDuaAudio = viewModel::importPostAdhanDuaAudio,
                                    onClearPostAdhanDuaCustomAudio = viewModel::clearPostAdhanDuaCustomAudio,
                                    onPreviewPostAdhanDua = viewModel::previewPostAdhanDua,
                                    onUpdateFajrWakeupReminderEnabled = viewModel::updateFajrWakeupReminderEnabled,
                                    onTestFajrWakeupReminder = viewModel::testFajrWakeupReminderNotification,
                                    onUpdateMorningAdhkarReminder = viewModel::updateMorningAdhkarReminder,
                                    onUpdateEveningAdhkarReminder = viewModel::updateEveningAdhkarReminder,
                                    onTestDailyAdhkarReminder = viewModel::testDailyAdhkarReminderNotification,
                                    onOpenPermissionsWizard = { showPermissionsWizardSheet = true },
                                    onToggleDailyQuizAutoRenew = viewModel::toggleDailyQuizAutoRenew,
                                    onToggleDailyWisdomEnabled = viewModel::toggleDailyWisdomEnabled,
                                    onToggleDailyWisdomAutoRenew = viewModel::toggleDailyWisdomAutoRenew
                                )
                            }
                        }
                    }
                }
            }

            if (showCityPicker && prefs != null) {
                CityPickerSheet(
                    currentLocation = prefs!!.location,
                    isDetectingGps = isDetectingGps,
                    isSyncingOnline = isSyncingOnline,
                    onRequestGpsLocation = {
                        showCityPicker = false
                        requestGpsWithPermission()
                    },
                    onSelectCity = viewModel::selectCity,
                    onSearchOnlineCity = viewModel::searchAndSelectOnlineCity,
                    onDismiss = { showCityPicker = false }
                )
            }

            if (activeAdhanState.isActive && !AdhanAlertActivity.isCurrentlyVisible) {
                BackHandler { viewModel.stopActiveAdhanService() }
                Box(modifier = Modifier.fillMaxSize()) {
                    AdhanOverlayContent(
                        prayerName = activeAdhanState.prayerName,
                        muezzinName = activeAdhanState.muezzinName,
                        isFajr = activeAdhanState.prayerName.contains("الفجر"),
                        onCloseAdhan = viewModel::stopActiveAdhanService,
                        isAudioPlaying = activeAdhanState.isAudioPlaying,
                        audioPositionMs = activeAdhanState.positionMs,
                        audioDurationMs = activeAdhanState.durationMs,
                        muezzinId = activeAdhanState.muezzinId.ifBlank {
                            com.example.data.model.MuezzinCatalog.DEFAULT_ADHAN_ID
                        },
                        isShortMode = activeAdhanState.isShortMode,
                        alarmVolumePercent = liveAlarmVolumePercent,
                        onRaiseAlarmVolume = {
                            AlarmVolumeController.handleHardwareVolumeKey(
                                context = context,
                                raise = true,
                                showSystemUi = true
                            )
                        },
                        onLowerAlarmVolume = {
                            AlarmVolumeController.handleHardwareVolumeKey(
                                context = context,
                                raise = false,
                                showSystemUi = true
                            )
                        },
                        onSetAlarmVolumePercent = { percent ->
                            AlarmVolumeController.applyAlarmStreamVolume(
                                context = context,
                                volumePercent = percent,
                                showSystemUi = false
                            )
                        }
                    )
                }
            }
            if (showAutoUpdateDialog && !activeAdhanState.isActive) {
                val appUpdateInfo = prefs?.appUpdate
                AutoUpdatePromptDialog(
                    latestVersionName = appUpdateInfo?.latestVersionName.orEmpty(),
                    releaseNotes = appUpdateInfo?.releaseNotesAr.orEmpty(),
                    downloadState = appUpdateDownloadState,
                    onInstallNow = viewModel::installReadyApkNow,
                    onGrantPermission = viewModel::openInstallPermissionSettings,
                    onRetryDownload = viewModel::downloadAndInstallPendingUpdate,
                    onDismiss = viewModel::dismissAutoUpdateDialog
                )
            }

            if (showPermissionsWizardSheet) {
                NotificationPermissionsSheet(
                    onRequestRuntimeNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            runtimeNotifOnlyLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onRequestLocation = requestGpsWithPermission,
                    onDismiss = {
                        showPermissionsWizardSheet = false
                        devicePermsStatus = NotificationPermissionsHelper.evaluate(context)
                        viewModel.markPermissionsOnboardingShown(true)
                    }
                )
            }
        }
    }
}

@Composable
private fun AutoUpdatePromptDialog(
    latestVersionName: String,
    releaseNotes: String,
    downloadState: AppUpdateDownloadState,
    onInstallNow: () -> Unit,
    onGrantPermission: () -> Unit,
    onRetryDownload: () -> Unit,
    onDismiss: () -> Unit
) {
    val displayVer = when (downloadState) {
        is AppUpdateDownloadState.Downloading -> downloadState.versionName
        is AppUpdateDownloadState.ReadyToInstall -> downloadState.versionName
        is AppUpdateDownloadState.NeedsInstallPermission -> downloadState.versionName
        else -> latestVersionName.ifBlank { "الإصدار الجديد" }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.SystemUpdate,
                contentDescription = "تحديث التطبيق"
            )
        },
        title = {
            Text(text = "تحديث تلقائي متوفر ($displayVer)")
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (releaseNotes.isNotBlank()) {
                    Text(
                        text = releaseNotes,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                when (downloadState) {
                    is AppUpdateDownloadState.Downloading -> {
                        val pct = if (downloadState.progress >= 0f) (downloadState.progress * 100).toInt() else -1
                        Text(
                            text = if (pct >= 0) "جاري تنزيل التحديث تلقائياً... $pct%" else "جاري تنزيل التحديث تلقائياً...",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (downloadState.progress >= 0f) {
                            LinearProgressIndicator(
                                progress = { downloadState.progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                    is AppUpdateDownloadState.ReadyToInstall -> {
                        Text(
                            text = "اكتمل تنزيل الإصدار $displayVer وهو جاهز للتثبيت الآن.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    is AppUpdateDownloadState.NeedsInstallPermission -> {
                        Text(
                            text = "تم تنزيل الإصدار $displayVer بنجاح. فعّل إذن تثبيت التطبيقات من هذا المصدر لإتمام التحديث.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    is AppUpdateDownloadState.Error -> {
                        Text(
                            text = downloadState.messageAr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    AppUpdateDownloadState.Idle -> {
                        Text(
                            text = "يتوفر إصدار أحدث من التطبيق من الموقع.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (downloadState) {
                is AppUpdateDownloadState.ReadyToInstall -> {
                    Button(
                        onClick = onInstallNow,
                        modifier = Modifier.testTag("dialog_install_update_btn")
                    ) {
                        Icon(Icons.Default.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تثبيت الآن")
                    }
                }
                is AppUpdateDownloadState.NeedsInstallPermission -> {
                    Button(
                        onClick = onGrantPermission,
                        modifier = Modifier.testTag("dialog_grant_install_perm_btn")
                    ) {
                        Text("منح الإذن")
                    }
                }
                is AppUpdateDownloadState.Error, AppUpdateDownloadState.Idle -> {
                    Button(
                        onClick = onRetryDownload,
                        modifier = Modifier.testTag("dialog_download_update_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تنزيل وتثبيت")
                    }
                }
                is AppUpdateDownloadState.Downloading -> {}
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("لاحقاً")
            }
        }
    )
}
