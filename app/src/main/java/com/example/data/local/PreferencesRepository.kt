package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppAppearanceSettings
import com.example.data.model.BackgroundPreset
import com.example.data.model.BuiltInCities
import com.example.data.model.CalculationMethod
import com.example.data.model.CityLocation
import com.example.data.model.ColorStylePreset
import com.example.data.model.HighLatitudeRule
import com.example.data.model.JuristicMethod
import com.example.data.model.ManualPrayerOffsets
import com.example.data.model.MuezzinCatalog
import com.example.data.model.OnlinePrayerCache
import com.example.data.model.PrayerAlertConfig
import com.example.data.model.PrayerAlertMode
import com.example.data.model.PrayerTimingSource
import com.example.data.model.PrayerType
import com.example.data.model.ThemeMode
import com.example.data.remote.AppUpdateChecker
import com.example.data.remote.AppUpdateSettings
import com.example.service.DhikrVoiceProfile
import com.example.service.PrePrayerSoundPack
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.miqatDataStore: DataStore<Preferences> by preferencesDataStore(name = "miqat_prefs")

data class DhikrTimerSettings(
    val periodicEnabled: Boolean = false,
    val phrase: String = "اللهم صلِّ على سيدنا محمد",
    val intervalMinutes: Int = 30,
    val soundEnabled: Boolean = true,
    val voiceAnnouncementEnabled: Boolean = true,
    val voiceProfile: DhikrVoiceProfile = DhikrVoiceProfile.BUILTIN_SALAWAT,
    val customVoiceFilePath: String = "",
    val customVoiceName: String = "",
    val quietNightEnabled: Boolean = true,
    val nextPeriodicTriggerMillis: Long = 0L,
    val morningReminderEnabled: Boolean = false,
    val morningHour: Int = 6,
    val morningMinute: Int = 30,
    val eveningReminderEnabled: Boolean = false,
    val eveningHour: Int = 17,
    val eveningMinute: Int = 30
)

data class AlarmVolumeSettings(
    val boostEnabled: Boolean = false,
    val volumePercent: Int = 85,
    val loudnessGainMb: Int = 900,
    val hardwareKeysSyncAllStreams: Boolean = true,
    val musicVolumePercent: Int = 85,
    val ringVolumePercent: Int = 85
)

data class QuranPrefs(
    val lastMushafPage: Int = 1,
    val nightMode: Boolean = true,
    val selectedReciterId: String = "yasser_aldosari",
    val selectedSurahNumber: Int = 1,
    val bookmarkedPages: Set<Int> = emptySet(),
    val selectedRiwayahId: String = "hafs",
    val selectedMuallimTeacherId: String = "husary_muallim",
    val muallimAyahRepeats: Int = 3,
    val muallimPauseSeconds: Int = 3,
    val muallimSpeed: Float = 1.0f,
    val mushafAutoScrollSpeed: Int = 2
)

enum class AutoSilentMode(val id: String, val arabicLabel: String) {
    SILENT("silent", "صامت بالكامل"),
    VIBRATE("vibrate", "اهتزاز فقط");

    companion object {
        fun fromId(raw: String?): AutoSilentMode =
            entries.firstOrNull { it.id == raw } ?: SILENT
    }
}

data class PrayerAutoSilentSettings(
    val enabled: Boolean = false,
    val selectedPrayers: Set<PrayerType> = setOf(
        PrayerType.FAJR,
        PrayerType.DHUHR,
        PrayerType.ASR,
        PrayerType.MAGHRIB,
        PrayerType.ISHA
    ),
    val delayAfterAdhanMinutes: Int = 0,
    val durationMinutes: Int = 20,
    val silentMode: AutoSilentMode = AutoSilentMode.SILENT
)

data class RamadanAlertsSettings(
    val enabled: Boolean = true,
    val preSuhoor60MinEnabled: Boolean = true,
    val preSuhoor30MinEnabled: Boolean = true,
    val suhoorEnabled: Boolean = true,
    val suhoorMinutesBeforeFajr: Int = 60,
    val iftarEnabled: Boolean = true
)

enum class PostAdhanDuaPreset(val id: String, val titleAr: String, val subtitleAr: String) {
    SHAARAWY(
        id = "shaarawy",
        titleAr = "دعاء الشيخ الشعراوي",
        subtitleAr = "الدعاء الكامل للشيخ محمد متولي الشعراوي عقب الأذان"
    ),
    CANONICAL(
        id = "canonical",
        titleAr = "الدعاء المأثور المختصر",
        subtitleAr = "اللهم رب هذه الدعوة التامة والصلاة القائمة آتِ محمداً الوسيلة والفضيلة"
    );

    companion object {
        fun fromId(raw: String?): PostAdhanDuaPreset =
            entries.firstOrNull { it.id == raw } ?: SHAARAWY
    }
}

data class PostAdhanDuaSettings(
    val enabled: Boolean = false,
    val preset: PostAdhanDuaPreset = PostAdhanDuaPreset.SHAARAWY,
    val customAudioPath: String = "",
    val customAudioName: String = ""
)

data class UserPreferencesSnapshot(
    val location: CityLocation,
    val calculationMethod: CalculationMethod,
    val juristicMethod: JuristicMethod,
    val highLatitudeRule: HighLatitudeRule,
    val appearance: AppAppearanceSettings,
    val selectedMuezzinId: String,
    val alertConfigs: Map<PrayerType, PrayerAlertConfig>,
    val tasbihHapticEnabled: Boolean,
    val dhikrTimer: DhikrTimerSettings = DhikrTimerSettings(),
    val timingSource: PrayerTimingSource = PrayerTimingSource.LOCAL_ASTRONOMICAL,
    val manualOffsets: ManualPrayerOffsets = ManualPrayerOffsets(),
    val onlineCache: OnlinePrayerCache = OnlinePrayerCache(),
    val customAudioNames: Map<String, String> = emptyMap(),
    val appUpdate: AppUpdateSettings = AppUpdateSettings(),
    val alarmVolume: AlarmVolumeSettings = AlarmVolumeSettings(),
    val quran: QuranPrefs = QuranPrefs(),
    val autoSilent: PrayerAutoSilentSettings = PrayerAutoSilentSettings(),
    val preReminderVoiceEnabled: Boolean = true,
    val preReminderSoundPack: PrePrayerSoundPack = PrePrayerSoundPack.CLEAR_VOICE_V2,
    val ramadanAlerts: RamadanAlertsSettings = RamadanAlertsSettings(),
    val postAdhanDua: PostAdhanDuaSettings = PostAdhanDuaSettings(),
    val fajrWakeupReminderEnabled: Boolean = false,
    val permissionsOnboardingShown: Boolean = false,
    val tasbihAutoAdvanceEnabled: Boolean = true,
    val dailyQuizAutoRenewEnabled: Boolean = true,
    val dailyQuizLastDate: String = "",
    val dailyQuizBestScore: Int = 0,
    val dailyWisdomEnabled: Boolean = true,
    val dailyWisdomAutoRenewEnabled: Boolean = true
) {
    fun effectiveMuezzinId(type: PrayerType): String {
        val perPrayer = alertConfigs[type]?.muezzinId
        if (!perPrayer.isNullOrBlank()) return perPrayer
        if (type == PrayerType.FAJR && selectedMuezzinId == MuezzinCatalog.DEFAULT_ADHAN_ID) {
            return MuezzinCatalog.DEFAULT_FAJR_ADHAN_ID
        }
        return selectedMuezzinId
    }
}

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val CITY_NAME = stringPreferencesKey("city_name")
        val COUNTRY_NAME = stringPreferencesKey("country_name")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val TIMEZONE_ID = stringPreferencesKey("timezone_id")
        val IS_GPS = booleanPreferencesKey("is_gps")

        val CALC_METHOD = stringPreferencesKey("calc_method")
        val JURISTIC_METHOD = stringPreferencesKey("juristic_method")
        val HIGH_LAT_RULE = stringPreferencesKey("high_lat_rule")

        val THEME_MODE = stringPreferencesKey("theme_mode")
        val COLOR_STYLE = stringPreferencesKey("color_style")
        val BG_PRESET = stringPreferencesKey("bg_preset")
        val BG_DIM_OPACITY = floatPreferencesKey("bg_dim_opacity")
        val USE_24H = booleanPreferencesKey("use_24h")

        val SELECTED_MUEZZIN = stringPreferencesKey("selected_muezzin")
        val TASBIH_HAPTIC = booleanPreferencesKey("tasbih_haptic")
        val TASBIH_AUTO_ADVANCE = booleanPreferencesKey("tasbih_auto_advance")

        val DHIKR_TIMER_ENABLED = booleanPreferencesKey("dhikr_timer_enabled")
        val DHIKR_TIMER_PHRASE = stringPreferencesKey("dhikr_timer_phrase")
        val DHIKR_TIMER_INTERVAL = intPreferencesKey("dhikr_timer_interval")
        val DHIKR_TIMER_SOUND = booleanPreferencesKey("dhikr_timer_sound")
        val DHIKR_VOICE_ENABLED = booleanPreferencesKey("dhikr_voice_enabled")
        val DHIKR_VOICE_PROFILE = stringPreferencesKey("dhikr_voice_profile")
        val DHIKR_CUSTOM_VOICE_PATH = stringPreferencesKey("dhikr_custom_voice_path")
        val DHIKR_CUSTOM_VOICE_NAME = stringPreferencesKey("dhikr_custom_voice_name")
        val DHIKR_TIMER_QUIET_NIGHT = booleanPreferencesKey("dhikr_timer_quiet_night")
        val DHIKR_TIMER_NEXT_TRIGGER = longPreferencesKey("dhikr_timer_next_trigger")
        val DHIKR_MORNING_ENABLED = booleanPreferencesKey("dhikr_morning_enabled")
        val DHIKR_MORNING_HOUR = intPreferencesKey("dhikr_morning_hour")
        val DHIKR_MORNING_MIN = intPreferencesKey("dhikr_morning_min")
        val DHIKR_EVENING_ENABLED = booleanPreferencesKey("dhikr_evening_enabled")
        val DHIKR_EVENING_HOUR = intPreferencesKey("dhikr_evening_hour")
        val DHIKR_EVENING_MIN = intPreferencesKey("dhikr_evening_min")

        val TIMING_SOURCE = stringPreferencesKey("prayer_timing_source")
        val OFFSET_DST = intPreferencesKey("prayer_offset_dst")
        val AUTO_DST_ENABLED = booleanPreferencesKey("prayer_auto_dst_enabled")
        val ONLINE_CACHE_DATE = stringPreferencesKey("online_cache_date")
        val ONLINE_CACHE_LOC_KEY = stringPreferencesKey("online_cache_loc_key")
        val ONLINE_CACHE_SYNC_MILLIS = longPreferencesKey("online_cache_sync_millis")
        val ONLINE_CACHE_AUTHORITY = stringPreferencesKey("online_cache_authority")
        val ONLINE_CACHE_TIMINGS = stringPreferencesKey("online_cache_timings")

        val CUSTOM_AUDIO_NAMES = stringPreferencesKey("custom_local_audio_names")

        val UPDATE_AUTO_CHECK = booleanPreferencesKey("app_update_auto_check")
        val UPDATE_MANIFEST_URL = stringPreferencesKey("app_update_manifest_url")
        val UPDATE_LATEST_CODE = intPreferencesKey("app_update_latest_code")
        val UPDATE_LATEST_NAME = stringPreferencesKey("app_update_latest_name")
        val UPDATE_DOWNLOAD_URL = stringPreferencesKey("app_update_download_url")
        val UPDATE_RELEASE_NOTES = stringPreferencesKey("app_update_release_notes")
        val UPDATE_LAST_CHECKED = longPreferencesKey("app_update_last_checked")

        val ALARM_BOOST_ENABLED = booleanPreferencesKey("alarm_boost_enabled")
        val ALARM_VOLUME_PERCENT = intPreferencesKey("alarm_volume_percent")
        val ALARM_LOUDNESS_GAIN_MB = intPreferencesKey("alarm_loudness_gain_mb")
        val ALARM_HW_KEYS_SYNC_ALL = booleanPreferencesKey("alarm_hw_keys_sync_all")
        val MUSIC_VOLUME_PERCENT = intPreferencesKey("music_volume_percent")
        val RING_VOLUME_PERCENT = intPreferencesKey("ring_volume_percent")

        val QURAN_LAST_PAGE = intPreferencesKey("quran_last_mushaf_page")
        val QURAN_NIGHT_MODE = booleanPreferencesKey("quran_mushaf_night_mode")
        val QURAN_RECITER_ID = stringPreferencesKey("quran_selected_reciter_id")
        val QURAN_SURAH_NUM = intPreferencesKey("quran_selected_surah_num")
        val QURAN_BOOKMARKS = stringPreferencesKey("quran_bookmarked_pages")
        val QURAN_RIWAYAH_ID = stringPreferencesKey("quran_muallim_riwayah_id")
        val QURAN_MUALLIM_TEACHER_ID = stringPreferencesKey("quran_muallim_teacher_id")
        val QURAN_MUALLIM_REPEATS = intPreferencesKey("quran_muallim_repeats")
        val QURAN_MUALLIM_PAUSE_SEC = intPreferencesKey("quran_muallim_pause_sec")
        val QURAN_MUALLIM_SPEED = floatPreferencesKey("quran_muallim_speed")
        val QURAN_MUSHAF_SCROLL_SPEED = intPreferencesKey("quran_mushaf_scroll_speed")

        val AUTO_SILENT_ENABLED = booleanPreferencesKey("prayer_auto_silent_enabled")
        val AUTO_SILENT_PRAYERS = stringPreferencesKey("prayer_auto_silent_prayers")
        val AUTO_SILENT_DELAY_MIN = intPreferencesKey("prayer_auto_silent_delay_min")
        val AUTO_SILENT_DURATION_MIN = intPreferencesKey("prayer_auto_silent_duration_min")
        val AUTO_SILENT_MODE = stringPreferencesKey("prayer_auto_silent_mode")
        val PRE_REMINDER_VOICE_ENABLED = booleanPreferencesKey("prayer_pre_reminder_voice_enabled")
        val PRE_REMINDER_SOUND_PACK = stringPreferencesKey("prayer_pre_reminder_sound_pack")

        val RAMADAN_ALERTS_ENABLED = booleanPreferencesKey("ramadan_alerts_enabled")
        val RAMADAN_PRE_SUHOOR_60_ENABLED = booleanPreferencesKey("ramadan_pre_suhoor_60_enabled")
        val RAMADAN_PRE_SUHOOR_30_ENABLED = booleanPreferencesKey("ramadan_pre_suhoor_30_enabled")
        val RAMADAN_SUHOOR_ENABLED = booleanPreferencesKey("ramadan_suhoor_enabled")
        val RAMADAN_SUHOOR_BEFORE_FAJR_MIN = intPreferencesKey("ramadan_suhoor_before_fajr_min")
        val RAMADAN_IFTAR_ENABLED = booleanPreferencesKey("ramadan_iftar_enabled")

        val POST_ADHAN_DUA_ENABLED = booleanPreferencesKey("post_adhan_dua_enabled")
        val POST_ADHAN_DUA_PRESET = stringPreferencesKey("post_adhan_dua_preset")
        val POST_ADHAN_DUA_AUDIO_PATH = stringPreferencesKey("post_adhan_dua_audio_path")
        val POST_ADHAN_DUA_AUDIO_NAME = stringPreferencesKey("post_adhan_dua_audio_name")
        val FAJR_WAKEUP_30_ENABLED = booleanPreferencesKey("fajr_wakeup_30_enabled")
        val PERMISSIONS_ONBOARDING_SHOWN = booleanPreferencesKey("permissions_onboarding_shown")
        val DAILY_QUIZ_AUTO_RENEW = booleanPreferencesKey("daily_quiz_auto_renew_enabled")
        val DAILY_QUIZ_LAST_DATE = stringPreferencesKey("daily_quiz_last_date")
        val DAILY_QUIZ_BEST_SCORE = intPreferencesKey("daily_quiz_best_score")
        val DAILY_WISDOM_ENABLED = booleanPreferencesKey("daily_wisdom_enabled")
        val DAILY_WISDOM_AUTO_RENEW = booleanPreferencesKey("daily_wisdom_auto_renew_enabled")

        fun prayerOffsetKey(type: PrayerType) = intPreferencesKey("prayer_offset_${type.id}")
        fun alertModeKey(type: PrayerType) = stringPreferencesKey("alert_mode_${type.id}")
        fun preReminderKey(type: PrayerType) = intPreferencesKey("pre_reminder_${type.id}")
        fun prayerMuezzinKey(type: PrayerType) = stringPreferencesKey("prayer_muezzin_${type.id}")
    }

    val preferencesFlow: Flow<UserPreferencesSnapshot> = context.miqatDataStore.data.map { prefs ->
        val defaultCity = BuiltInCities.defaultCity
        val location = CityLocation(
            nameAr = prefs[Keys.CITY_NAME] ?: defaultCity.nameAr,
            countryAr = prefs[Keys.COUNTRY_NAME] ?: defaultCity.countryAr,
            latitude = prefs[Keys.LATITUDE] ?: defaultCity.latitude,
            longitude = prefs[Keys.LONGITUDE] ?: defaultCity.longitude,
            timeZoneId = prefs[Keys.TIMEZONE_ID] ?: defaultCity.timeZoneId,
            isGpsDetected = prefs[Keys.IS_GPS] ?: false
        )
        val calcMethod = CalculationMethod.entries.firstOrNull { it.id == prefs[Keys.CALC_METHOD] }
            ?: CalculationMethod.EGYPT
        val juristic = JuristicMethod.entries.firstOrNull { it.id == prefs[Keys.JURISTIC_METHOD] }
            ?: JuristicMethod.SHAFI
        val highLat = HighLatitudeRule.entries.firstOrNull { it.id == prefs[Keys.HIGH_LAT_RULE] }
            ?: HighLatitudeRule.ANGLE_BASED

        val themeMode = ThemeMode.entries.firstOrNull { it.id == prefs[Keys.THEME_MODE] }
            ?: ThemeMode.DARK
        val colorStyle = ColorStylePreset.entries.firstOrNull { it.id == prefs[Keys.COLOR_STYLE] }
            ?: ColorStylePreset.EMERALD_GOLD
        val bgPreset = BackgroundPreset.entries.firstOrNull { it.id == prefs[Keys.BG_PRESET] }
            ?: BackgroundPreset.MOSQUE_ROTATING
        val bgDim = prefs[Keys.BG_DIM_OPACITY] ?: 0.62f
        val use24h = prefs[Keys.USE_24H] ?: false

        val selectedMuezzin = prefs[Keys.SELECTED_MUEZZIN]
            ?: MuezzinCatalog.DEFAULT_ADHAN_ID

        val alertConfigs = PrayerType.entries.associateWith { type ->
            val defaultMode = if (type == PrayerType.SUNRISE) PrayerAlertMode.OFF else PrayerAlertMode.FULL_ADHAN
            val mode = PrayerAlertMode.entries.firstOrNull { it.id == prefs[Keys.alertModeKey(type)] } ?: defaultMode
            val preMin = prefs[Keys.preReminderKey(type)] ?: if (type.isObligatory) 10 else 0
            val prayerMuezzin = prefs[Keys.prayerMuezzinKey(type)]?.takeIf { it.isNotBlank() }
            PrayerAlertConfig(
                prayerType = type,
                mode = mode,
                preReminderMinutes = preMin,
                muezzinId = prayerMuezzin
            )
        }

        val dhikrTimer = DhikrTimerSettings(
            periodicEnabled = prefs[Keys.DHIKR_TIMER_ENABLED] ?: false,
            phrase = prefs[Keys.DHIKR_TIMER_PHRASE] ?: "اللهم صلِّ على سيدنا محمد",
            intervalMinutes = prefs[Keys.DHIKR_TIMER_INTERVAL] ?: 30,
            soundEnabled = prefs[Keys.DHIKR_TIMER_SOUND] ?: true,
            voiceAnnouncementEnabled = prefs[Keys.DHIKR_VOICE_ENABLED] ?: true,
            voiceProfile = DhikrVoiceProfile.fromId(prefs[Keys.DHIKR_VOICE_PROFILE]),
            customVoiceFilePath = prefs[Keys.DHIKR_CUSTOM_VOICE_PATH].orEmpty(),
            customVoiceName = prefs[Keys.DHIKR_CUSTOM_VOICE_NAME].orEmpty(),
            quietNightEnabled = prefs[Keys.DHIKR_TIMER_QUIET_NIGHT] ?: true,
            nextPeriodicTriggerMillis = prefs[Keys.DHIKR_TIMER_NEXT_TRIGGER] ?: 0L,
            morningReminderEnabled = prefs[Keys.DHIKR_MORNING_ENABLED] ?: false,
            morningHour = prefs[Keys.DHIKR_MORNING_HOUR] ?: 6,
            morningMinute = prefs[Keys.DHIKR_MORNING_MIN] ?: 30,
            eveningReminderEnabled = prefs[Keys.DHIKR_EVENING_ENABLED] ?: false,
            eveningHour = prefs[Keys.DHIKR_EVENING_HOUR] ?: 17,
            eveningMinute = prefs[Keys.DHIKR_EVENING_MIN] ?: 30
        )

        val timingSource = PrayerTimingSource.entries.firstOrNull { it.id == prefs[Keys.TIMING_SOURCE] }
            ?: PrayerTimingSource.LOCAL_ASTRONOMICAL

        val autoDst = prefs[Keys.AUTO_DST_ENABLED] ?: true
        val manualOffsets = ManualPrayerOffsets(
            fajrMinutes = prefs[Keys.prayerOffsetKey(PrayerType.FAJR)] ?: 0,
            sunriseMinutes = prefs[Keys.prayerOffsetKey(PrayerType.SUNRISE)] ?: 0,
            dhuhrMinutes = prefs[Keys.prayerOffsetKey(PrayerType.DHUHR)] ?: 0,
            asrMinutes = prefs[Keys.prayerOffsetKey(PrayerType.ASR)] ?: 0,
            maghribMinutes = prefs[Keys.prayerOffsetKey(PrayerType.MAGHRIB)] ?: 0,
            ishaMinutes = prefs[Keys.prayerOffsetKey(PrayerType.ISHA)] ?: 0,
            dstOffsetMinutes = if (autoDst) 0 else (prefs[Keys.OFFSET_DST] ?: 0),
            autoDstEnabled = autoDst
        )

        val onlineTimingsRaw = prefs[Keys.ONLINE_CACHE_TIMINGS].orEmpty()
        val parsedTimings = onlineTimingsRaw.split(";")
            .mapNotNull { token ->
                val parts = token.split("=")
                if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                    parts[0] to parts[1]
                } else null
            }
            .toMap()

        val onlineCache = OnlinePrayerCache(
            dateKey = prefs[Keys.ONLINE_CACHE_DATE].orEmpty(),
            locationKey = prefs[Keys.ONLINE_CACHE_LOC_KEY].orEmpty(),
            lastSyncedMillis = prefs[Keys.ONLINE_CACHE_SYNC_MILLIS] ?: 0L,
            authorityName = prefs[Keys.ONLINE_CACHE_AUTHORITY].orEmpty(),
            timingsHm = parsedTimings
        )

        val customAudioRaw = prefs[Keys.CUSTOM_AUDIO_NAMES].orEmpty()
        val parsedCustomAudio = customAudioRaw.split(";")
            .mapNotNull { token ->
                val idx = token.indexOf('=')
                if (idx > 0 && idx < token.lastIndex) {
                    token.substring(0, idx) to token.substring(idx + 1)
                } else null
            }
            .toMap()

        val rawManifestUrl = prefs[Keys.UPDATE_MANIFEST_URL]?.trim().orEmpty()
        val resolvedManifestUrl = when {
            rawManifestUrl.isBlank() -> AppUpdateChecker.DEFAULT_MANIFEST_URL
            rawManifestUrl == AppUpdateChecker.LEGACY_GITHUB_MANIFEST_URL -> AppUpdateChecker.DEFAULT_MANIFEST_URL
            else -> rawManifestUrl
        }
        val appUpdate = AppUpdateSettings(
            autoCheckEnabled = prefs[Keys.UPDATE_AUTO_CHECK] ?: true,
            manifestUrl = resolvedManifestUrl,
            latestVersionCode = prefs[Keys.UPDATE_LATEST_CODE] ?: 0,
            latestVersionName = prefs[Keys.UPDATE_LATEST_NAME].orEmpty(),
            downloadUrl = prefs[Keys.UPDATE_DOWNLOAD_URL].orEmpty(),
            releaseNotesAr = prefs[Keys.UPDATE_RELEASE_NOTES].orEmpty(),
            lastCheckedMillis = prefs[Keys.UPDATE_LAST_CHECKED] ?: 0L
        )

        val alarmVolume = AlarmVolumeSettings(
            boostEnabled = prefs[Keys.ALARM_BOOST_ENABLED] ?: false,
            volumePercent = (prefs[Keys.ALARM_VOLUME_PERCENT] ?: 85).coerceIn(0, 100),
            loudnessGainMb = (prefs[Keys.ALARM_LOUDNESS_GAIN_MB] ?: 900).coerceIn(0, 1500),
            hardwareKeysSyncAllStreams = prefs[Keys.ALARM_HW_KEYS_SYNC_ALL] ?: true,
            musicVolumePercent = (prefs[Keys.MUSIC_VOLUME_PERCENT] ?: 85).coerceIn(0, 100),
            ringVolumePercent = (prefs[Keys.RING_VOLUME_PERCENT] ?: 85).coerceIn(0, 100)
        )

        val bookmarksRaw = prefs[Keys.QURAN_BOOKMARKS].orEmpty()
        val parsedBookmarks = bookmarksRaw.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..604 }
            .toSet()

        val quranPrefs = QuranPrefs(
            lastMushafPage = (prefs[Keys.QURAN_LAST_PAGE] ?: 1).coerceIn(1, 604),
            nightMode = prefs[Keys.QURAN_NIGHT_MODE] ?: true,
            selectedReciterId = prefs[Keys.QURAN_RECITER_ID] ?: "yasser_aldosari",
            selectedSurahNumber = (prefs[Keys.QURAN_SURAH_NUM] ?: 1).coerceIn(1, 114),
            bookmarkedPages = parsedBookmarks,
            selectedRiwayahId = prefs[Keys.QURAN_RIWAYAH_ID] ?: "hafs",
            selectedMuallimTeacherId = prefs[Keys.QURAN_MUALLIM_TEACHER_ID] ?: "husary_muallim",
            muallimAyahRepeats = (prefs[Keys.QURAN_MUALLIM_REPEATS] ?: 3).coerceIn(0, 10),
            muallimPauseSeconds = (prefs[Keys.QURAN_MUALLIM_PAUSE_SEC] ?: 3).coerceIn(0, 10),
            muallimSpeed = (prefs[Keys.QURAN_MUALLIM_SPEED] ?: 1.0f).coerceIn(0.75f, 1.5f),
            mushafAutoScrollSpeed = (prefs[Keys.QURAN_MUSHAF_SCROLL_SPEED] ?: 2).coerceIn(1, 5)
        )

        val defaultSilentPrayers = setOf(
            PrayerType.FAJR,
            PrayerType.DHUHR,
            PrayerType.ASR,
            PrayerType.MAGHRIB,
            PrayerType.ISHA
        )
        val rawSilentPrayers = prefs[Keys.AUTO_SILENT_PRAYERS]
        val parsedSilentPrayers = if (rawSilentPrayers == null) {
            defaultSilentPrayers
        } else if (rawSilentPrayers.isBlank()) {
            emptySet()
        } else {
            rawSilentPrayers.split(",")
                .mapNotNull { id -> PrayerType.entries.firstOrNull { it.id == id.trim() && it.isObligatory } }
                .toSet()
        }
        val autoSilent = PrayerAutoSilentSettings(
            enabled = prefs[Keys.AUTO_SILENT_ENABLED] ?: false,
            selectedPrayers = parsedSilentPrayers,
            delayAfterAdhanMinutes = (prefs[Keys.AUTO_SILENT_DELAY_MIN] ?: 0).coerceIn(0, 20),
            durationMinutes = (prefs[Keys.AUTO_SILENT_DURATION_MIN] ?: 20).coerceIn(5, 90),
            silentMode = AutoSilentMode.fromId(prefs[Keys.AUTO_SILENT_MODE])
        )

        val ramadanAlerts = RamadanAlertsSettings(
            enabled = prefs[Keys.RAMADAN_ALERTS_ENABLED] ?: true,
            preSuhoor60MinEnabled = prefs[Keys.RAMADAN_PRE_SUHOOR_60_ENABLED] ?: true,
            preSuhoor30MinEnabled = prefs[Keys.RAMADAN_PRE_SUHOOR_30_ENABLED] ?: true,
            suhoorEnabled = prefs[Keys.RAMADAN_SUHOOR_ENABLED] ?: true,
            suhoorMinutesBeforeFajr = (prefs[Keys.RAMADAN_SUHOOR_BEFORE_FAJR_MIN] ?: 60).coerceIn(15, 120),
            iftarEnabled = prefs[Keys.RAMADAN_IFTAR_ENABLED] ?: true
        )

        val postAdhanDua = PostAdhanDuaSettings(
            enabled = prefs[Keys.POST_ADHAN_DUA_ENABLED] ?: false,
            preset = PostAdhanDuaPreset.fromId(prefs[Keys.POST_ADHAN_DUA_PRESET]),
            customAudioPath = prefs[Keys.POST_ADHAN_DUA_AUDIO_PATH].orEmpty(),
            customAudioName = prefs[Keys.POST_ADHAN_DUA_AUDIO_NAME].orEmpty()
        )

        UserPreferencesSnapshot(
            location = location,
            calculationMethod = calcMethod,
            juristicMethod = juristic,
            highLatitudeRule = highLat,
            appearance = AppAppearanceSettings(
                themeMode = themeMode,
                colorStyle = colorStyle,
                backgroundPreset = bgPreset,
                backgroundDimOpacity = bgDim,
                use24HourFormat = use24h
            ),
            selectedMuezzinId = selectedMuezzin,
            alertConfigs = alertConfigs,
            tasbihHapticEnabled = prefs[Keys.TASBIH_HAPTIC] ?: true,
            dhikrTimer = dhikrTimer,
            timingSource = timingSource,
            manualOffsets = manualOffsets,
            onlineCache = onlineCache,
            customAudioNames = parsedCustomAudio,
            appUpdate = appUpdate,
            alarmVolume = alarmVolume,
            quran = quranPrefs,
            autoSilent = autoSilent,
            preReminderVoiceEnabled = prefs[Keys.PRE_REMINDER_VOICE_ENABLED] ?: true,
            preReminderSoundPack = PrePrayerSoundPack.fromId(prefs[Keys.PRE_REMINDER_SOUND_PACK]),
            ramadanAlerts = ramadanAlerts,
            postAdhanDua = postAdhanDua,
            fajrWakeupReminderEnabled = prefs[Keys.FAJR_WAKEUP_30_ENABLED] ?: false,
            permissionsOnboardingShown = prefs[Keys.PERMISSIONS_ONBOARDING_SHOWN] ?: false,
            tasbihAutoAdvanceEnabled = prefs[Keys.TASBIH_AUTO_ADVANCE] ?: true,
            dailyQuizAutoRenewEnabled = prefs[Keys.DAILY_QUIZ_AUTO_RENEW] ?: true,
            dailyQuizLastDate = prefs[Keys.DAILY_QUIZ_LAST_DATE].orEmpty(),
            dailyQuizBestScore = prefs[Keys.DAILY_QUIZ_BEST_SCORE] ?: 0,
            dailyWisdomEnabled = prefs[Keys.DAILY_WISDOM_ENABLED] ?: true,
            dailyWisdomAutoRenewEnabled = prefs[Keys.DAILY_WISDOM_AUTO_RENEW] ?: true
        )
    }

    suspend fun getSnapshot(): UserPreferencesSnapshot = preferencesFlow.first()

    suspend fun updateLocation(location: CityLocation) {
        context.miqatDataStore.edit { prefs ->
            prefs[Keys.CITY_NAME] = location.nameAr
            prefs[Keys.COUNTRY_NAME] = location.countryAr
            prefs[Keys.LATITUDE] = location.latitude
            prefs[Keys.LONGITUDE] = location.longitude
            prefs[Keys.TIMEZONE_ID] = location.timeZoneId
            prefs[Keys.IS_GPS] = location.isGpsDetected
        }
    }

    suspend fun updateCalculationMethod(method: CalculationMethod) {
        context.miqatDataStore.edit { it[Keys.CALC_METHOD] = method.id }
    }

    suspend fun updateJuristicMethod(method: JuristicMethod) {
        context.miqatDataStore.edit { it[Keys.JURISTIC_METHOD] = method.id }
    }

    suspend fun updateHighLatitudeRule(rule: HighLatitudeRule) {
        context.miqatDataStore.edit { it[Keys.HIGH_LAT_RULE] = rule.id }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.miqatDataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun updateColorStyle(style: ColorStylePreset) {
        context.miqatDataStore.edit { it[Keys.COLOR_STYLE] = style.id }
    }

    suspend fun updateBackgroundPreset(preset: BackgroundPreset) {
        context.miqatDataStore.edit { it[Keys.BG_PRESET] = preset.id }
    }

    suspend fun updateBackgroundDimOpacity(opacity: Float) {
        context.miqatDataStore.edit { it[Keys.BG_DIM_OPACITY] = opacity.coerceIn(0.25f, 0.92f) }
    }

    suspend fun updateUse24HourFormat(use24h: Boolean) {
        context.miqatDataStore.edit { it[Keys.USE_24H] = use24h }
    }

    suspend fun updateSelectedMuezzin(muezzinId: String) {
        context.miqatDataStore.edit { it[Keys.SELECTED_MUEZZIN] = muezzinId }
    }

    suspend fun updatePrayerAlert(
        type: PrayerType,
        mode: PrayerAlertMode,
        preReminderMinutes: Int,
        muezzinId: String? = null,
        updateMuezzin: Boolean = false
    ) {
        context.miqatDataStore.edit { prefs ->
            prefs[Keys.alertModeKey(type)] = mode.id
            prefs[Keys.preReminderKey(type)] = preReminderMinutes
            if (updateMuezzin) {
                if (muezzinId.isNullOrBlank()) {
                    prefs.remove(Keys.prayerMuezzinKey(type))
                } else {
                    prefs[Keys.prayerMuezzinKey(type)] = muezzinId
                }
            }
        }
    }

    suspend fun updatePreReminderVoiceEnabled(enabled: Boolean) {
        context.miqatDataStore.edit { it[Keys.PRE_REMINDER_VOICE_ENABLED] = enabled }
    }

    suspend fun updatePreReminderSoundPack(pack: PrePrayerSoundPack) {
        context.miqatDataStore.edit { it[Keys.PRE_REMINDER_SOUND_PACK] = pack.id }
    }

    suspend fun applyGlobalPreReminderMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(0, 60)
        context.miqatDataStore.edit { prefs ->
            PrayerType.entries.filter { it.isObligatory }.forEach { type ->
                prefs[Keys.preReminderKey(type)] = clamped
            }
        }
    }

    suspend fun updatePrayerPreReminderMinutes(type: PrayerType, minutes: Int) {
        if (!type.isObligatory) return
        val clamped = minutes.coerceIn(0, 60)
        context.miqatDataStore.edit { prefs ->
            prefs[Keys.preReminderKey(type)] = clamped
        }
    }

    suspend fun updatePrayerMuezzin(type: PrayerType, muezzinId: String?) {
        context.miqatDataStore.edit { prefs ->
            if (muezzinId.isNullOrBlank()) {
                prefs.remove(Keys.prayerMuezzinKey(type))
            } else {
                prefs[Keys.prayerMuezzinKey(type)] = muezzinId
            }
        }
    }

    suspend fun addCustomAudioName(id: String, name: String) {
        val sanitized = name.replace(";", " ").replace("=", " ").trim().ifEmpty { "ملف أذان محلي" }
        context.miqatDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_AUDIO_NAMES].orEmpty()
                .split(";")
                .mapNotNull { token ->
                    val idx = token.indexOf('=')
                    if (idx > 0 && idx < token.lastIndex) token.substring(0, idx) to token.substring(idx + 1) else null
                }
                .toMap()
                .toMutableMap()
            current[id] = sanitized
            prefs[Keys.CUSTOM_AUDIO_NAMES] = current.entries.joinToString(";") { "${it.key}=${it.value}" }
        }
    }

    suspend fun removeCustomAudioName(id: String) {
        context.miqatDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_AUDIO_NAMES].orEmpty()
                .split(";")
                .mapNotNull { token ->
                    val idx = token.indexOf('=')
                    if (idx > 0 && idx < token.lastIndex) token.substring(0, idx) to token.substring(idx + 1) else null
                }
                .toMap()
                .toMutableMap()
            current.remove(id)
            prefs[Keys.CUSTOM_AUDIO_NAMES] = current.entries.joinToString(";") { "${it.key}=${it.value}" }
            PrayerType.entries.forEach { type ->
                if (prefs[Keys.prayerMuezzinKey(type)] == id) {
                    prefs.remove(Keys.prayerMuezzinKey(type))
                }
            }
        }
    }

    suspend fun updateTasbihHaptic(enabled: Boolean) {
        context.miqatDataStore.edit { it[Keys.TASBIH_HAPTIC] = enabled }
    }

    suspend fun updateTasbihAutoAdvance(enabled: Boolean) {
        context.miqatDataStore.edit { it[Keys.TASBIH_AUTO_ADVANCE] = enabled }
    }

    suspend fun updateDhikrTimerSettings(transform: (DhikrTimerSettings) -> DhikrTimerSettings) {
        val current = getSnapshot().dhikrTimer
        val updated = transform(current)
        context.miqatDataStore.edit { prefs ->
            prefs[Keys.DHIKR_TIMER_ENABLED] = updated.periodicEnabled
            prefs[Keys.DHIKR_TIMER_PHRASE] = updated.phrase
            prefs[Keys.DHIKR_TIMER_INTERVAL] = updated.intervalMinutes
            prefs[Keys.DHIKR_TIMER_SOUND] = updated.soundEnabled
            prefs[Keys.DHIKR_VOICE_ENABLED] = updated.voiceAnnouncementEnabled
            prefs[Keys.DHIKR_VOICE_PROFILE] = updated.voiceProfile.id
            prefs[Keys.DHIKR_CUSTOM_VOICE_PATH] = updated.customVoiceFilePath
            prefs[Keys.DHIKR_CUSTOM_VOICE_NAME] = updated.customVoiceName
            prefs[Keys.DHIKR_TIMER_QUIET_NIGHT] = updated.quietNightEnabled
            prefs[Keys.DHIKR_TIMER_NEXT_TRIGGER] = updated.nextPeriodicTriggerMillis
            prefs[Keys.DHIKR_MORNING_ENABLED] = updated.morningReminderEnabled
            prefs[Keys.DHIKR_MORNING_HOUR] = updated.morningHour
            prefs[Keys.DHIKR_MORNING_MIN] = updated.morningMinute
            prefs[Keys.DHIKR_EVENING_ENABLED] = updated.eveningReminderEnabled
            prefs[Keys.DHIKR_EVENING_HOUR] = updated.eveningHour
            prefs[Keys.DHIKR_EVENING_MIN] = updated.eveningMinute
        }
    }

    suspend fun updateNextDhikrTriggerMillis(triggerMillis: Long) {
        context.miqatDataStore.edit { it[Keys.DHIKR_TIMER_NEXT_TRIGGER] = triggerMillis }
    }

    suspend fun updateTimingSource(source: PrayerTimingSource) {
        context.miqatDataStore.edit { it[Keys.TIMING_SOURCE] = source.id }
    }

    suspend fun updatePrayerOffset(type: PrayerType, minutes: Int) {
        context.miqatDataStore.edit { it[Keys.prayerOffsetKey(type)] = minutes.coerceIn(-60, 60) }
    }

    suspend fun updateAutoDstEnabled(enabled: Boolean) {
        context.miqatDataStore.edit { prefs ->
            prefs[Keys.AUTO_DST_ENABLED] = enabled
            if (enabled) {
                prefs[Keys.OFFSET_DST] = 0
            }
        }
    }

    suspend fun updateDstOffsetMinutes(minutes: Int) {
        context.miqatDataStore.edit { prefs ->
            prefs[Keys.AUTO_DST_ENABLED] = false
            prefs[Keys.OFFSET_DST] = minutes.coerceIn(-60, 60)
        }
    }

    suspend fun resetManualOffsets() {
        context.miqatDataStore.edit { prefs ->
            PrayerType.entries.forEach { prefs[Keys.prayerOffsetKey(it)] = 0 }
            prefs[Keys.OFFSET_DST] = 0
            prefs[Keys.AUTO_DST_ENABLED] = true
        }
    }

    suspend fun saveOnlineCache(cache: OnlinePrayerCache) {
        val serialized = cache.timingsHm.entries.joinToString(";") { "${it.key}=${it.value}" }
        context.miqatDataStore.edit { prefs ->
            prefs[Keys.ONLINE_CACHE_DATE] = cache.dateKey
            prefs[Keys.ONLINE_CACHE_LOC_KEY] = cache.locationKey
            prefs[Keys.ONLINE_CACHE_SYNC_MILLIS] = cache.lastSyncedMillis
            prefs[Keys.ONLINE_CACHE_AUTHORITY] = cache.authorityName
            prefs[Keys.ONLINE_CACHE_TIMINGS] = serialized
        }
    }

    suspend fun updateAppUpdateSettings(transform: (AppUpdateSettings) -> AppUpdateSettings) {
        val current = getSnapshot().appUpdate
        val updated = transform(current)
        context.miqatDataStore.edit { prefs ->
            prefs[Keys.UPDATE_AUTO_CHECK] = updated.autoCheckEnabled
            prefs[Keys.UPDATE_MANIFEST_URL] = updated.manifestUrl
            prefs[Keys.UPDATE_LATEST_CODE] = updated.latestVersionCode
            prefs[Keys.UPDATE_LATEST_NAME] = updated.latestVersionName
            prefs[Keys.UPDATE_DOWNLOAD_URL] = updated.downloadUrl
            prefs[Keys.UPDATE_RELEASE_NOTES] = updated.releaseNotesAr
            prefs[Keys.UPDATE_LAST_CHECKED] = updated.lastCheckedMillis
        }
    }

    suspend fun updateAlarmVolumeSettings(transform: (AlarmVolumeSettings) -> AlarmVolumeSettings) {
        val current = getSnapshot().alarmVolume
        val updated = transform(current)
        context.miqatDataStore.edit { prefs ->
            prefs[Keys.ALARM_BOOST_ENABLED] = updated.boostEnabled
            prefs[Keys.ALARM_VOLUME_PERCENT] = updated.volumePercent.coerceIn(0, 100)
            prefs[Keys.ALARM_LOUDNESS_GAIN_MB] = updated.loudnessGainMb.coerceIn(0, 1500)
            prefs[Keys.ALARM_HW_KEYS_SYNC_ALL] = updated.hardwareKeysSyncAllStreams
            prefs[Keys.MUSIC_VOLUME_PERCENT] = updated.musicVolumePercent.coerceIn(0, 100)
            prefs[Keys.RING_VOLUME_PERCENT] = updated.ringVolumePercent.coerceIn(0, 100)
        }
    }

    suspend fun updateAutoSilentSettings(transform: (PrayerAutoSilentSettings) -> PrayerAutoSilentSettings) {
        val current = getSnapshot().autoSilent
        val updated = transform(current)
        val serializedPrayers = updated.selectedPrayers
            .filter { it.isObligatory }
            .joinToString(",") { it.id }
        context.miqatDataStore.edit { prefs ->
            prefs[Keys.AUTO_SILENT_ENABLED] = updated.enabled
            prefs[Keys.AUTO_SILENT_PRAYERS] = serializedPrayers
            prefs[Keys.AUTO_SILENT_DELAY_MIN] = updated.delayAfterAdhanMinutes.coerceIn(0, 20)
            prefs[Keys.AUTO_SILENT_DURATION_MIN] = updated.durationMinutes.coerceIn(5, 90)
            prefs[Keys.AUTO_SILENT_MODE] = updated.silentMode.id
        }
    }

    suspend fun updateRamadanAlertsSettings(transform: (RamadanAlertsSettings) -> RamadanAlertsSettings) {
        val current = getSnapshot().ramadanAlerts
        val updated = transform(current)
        context.miqatDataStore.edit { prefs ->
            prefs[Keys.RAMADAN_ALERTS_ENABLED] = updated.enabled
            prefs[Keys.RAMADAN_PRE_SUHOOR_60_ENABLED] = updated.preSuhoor60MinEnabled
            prefs[Keys.RAMADAN_PRE_SUHOOR_30_ENABLED] = updated.preSuhoor30MinEnabled
            prefs[Keys.RAMADAN_SUHOOR_ENABLED] = updated.suhoorEnabled
            prefs[Keys.RAMADAN_SUHOOR_BEFORE_FAJR_MIN] = updated.suhoorMinutesBeforeFajr.coerceIn(15, 120)
            prefs[Keys.RAMADAN_IFTAR_ENABLED] = updated.iftarEnabled
        }
    }

    suspend fun updatePostAdhanDuaSettings(transform: (PostAdhanDuaSettings) -> PostAdhanDuaSettings) {
        val current = getSnapshot().postAdhanDua
        val updated = transform(current)
        context.miqatDataStore.edit { prefs ->
            prefs[Keys.POST_ADHAN_DUA_ENABLED] = updated.enabled
            prefs[Keys.POST_ADHAN_DUA_PRESET] = updated.preset.id
            prefs[Keys.POST_ADHAN_DUA_AUDIO_PATH] = updated.customAudioPath
            prefs[Keys.POST_ADHAN_DUA_AUDIO_NAME] = updated.customAudioName
        }
    }

    suspend fun updateFajrWakeupReminderEnabled(enabled: Boolean) {
        context.miqatDataStore.edit { it[Keys.FAJR_WAKEUP_30_ENABLED] = enabled }
    }

    suspend fun updatePermissionsOnboardingShown(shown: Boolean) {
        context.miqatDataStore.edit { it[Keys.PERMISSIONS_ONBOARDING_SHOWN] = shown }
    }

    suspend fun updateDailyQuizAutoRenew(enabled: Boolean) {
        context.miqatDataStore.edit { it[Keys.DAILY_QUIZ_AUTO_RENEW] = enabled }
    }

    suspend fun recordDailyQuizScore(dateKey: String, score: Int) {
        context.miqatDataStore.edit { prefs ->
            val prevDate = prefs[Keys.DAILY_QUIZ_LAST_DATE].orEmpty()
            val prevBest = prefs[Keys.DAILY_QUIZ_BEST_SCORE] ?: 0
            prefs[Keys.DAILY_QUIZ_LAST_DATE] = dateKey
            prefs[Keys.DAILY_QUIZ_BEST_SCORE] = if (prevDate == dateKey) maxOf(prevBest, score) else score
        }
    }

    suspend fun updateDailyWisdomEnabled(enabled: Boolean) {
        context.miqatDataStore.edit { it[Keys.DAILY_WISDOM_ENABLED] = enabled }
    }

    suspend fun updateDailyWisdomAutoRenew(enabled: Boolean) {
        context.miqatDataStore.edit { it[Keys.DAILY_WISDOM_AUTO_RENEW] = enabled }
    }

    suspend fun updateQuranPrefs(transform: (QuranPrefs) -> QuranPrefs) {
        val current = getSnapshot().quran
        val updated = transform(current)
        context.miqatDataStore.edit { prefs ->
            prefs[Keys.QURAN_LAST_PAGE] = updated.lastMushafPage.coerceIn(1, 604)
            prefs[Keys.QURAN_NIGHT_MODE] = updated.nightMode
            prefs[Keys.QURAN_RECITER_ID] = updated.selectedReciterId
            prefs[Keys.QURAN_SURAH_NUM] = updated.selectedSurahNumber.coerceIn(1, 114)
            prefs[Keys.QURAN_BOOKMARKS] = updated.bookmarkedPages.sorted().joinToString(",")
            prefs[Keys.QURAN_RIWAYAH_ID] = updated.selectedRiwayahId
            prefs[Keys.QURAN_MUALLIM_TEACHER_ID] = updated.selectedMuallimTeacherId
            prefs[Keys.QURAN_MUALLIM_REPEATS] = updated.muallimAyahRepeats.coerceIn(0, 10)
            prefs[Keys.QURAN_MUALLIM_PAUSE_SEC] = updated.muallimPauseSeconds.coerceIn(0, 10)
            prefs[Keys.QURAN_MUALLIM_SPEED] = updated.muallimSpeed.coerceIn(0.75f, 1.5f)
            prefs[Keys.QURAN_MUSHAF_SCROLL_SPEED] = updated.mushafAutoScrollSpeed.coerceIn(1, 5)
        }
    }

    suspend fun clearAllPreferences() {
        context.miqatDataStore.edit { it.clear() }
    }
}
