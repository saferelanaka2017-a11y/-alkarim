package com.example.data.model

enum class PrayerType(
    val id: String,
    val arabicName: String,
    val isObligatory: Boolean
) {
    FAJR("fajr", "الفجر", true),
    SUNRISE("sunrise", "الشروق", false),
    DHUHR("dhuhr", "الظهر", true),
    ASR("asr", "العصر", true),
    MAGHRIB("maghrib", "المغرب", true),
    ISHA("isha", "العشاء", true)
}

enum class CalculationMethod(
    val id: String,
    val arabicName: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaMinutesAfterMaghrib: Int? = null,
    val aladhanMethodId: Int
) {
    UMM_AL_QURA("umm_al_qura", "أم القرى - مكة المكرمة", 18.5, 0.0, ishaMinutesAfterMaghrib = 90, aladhanMethodId = 4),
    MWL("mwl", "رابطة العالم الإسلامي", 18.0, 17.0, aladhanMethodId = 3),
    EGYPT("egypt", "الهيئة المصرية العامة للمساحة", 19.5, 17.5, aladhanMethodId = 5),
    ISNA("isna", "الجمعية الإسلامية لأمريكا الشمالية", 15.0, 15.0, aladhanMethodId = 2),
    KARACHI("karachi", "جامعة العلوم الإسلامية بكراتشي", 18.0, 18.0, aladhanMethodId = 1),
    DUBAI("dubai", "هيئة الشؤون الإسلامية بدبي", 18.2, 18.2, aladhanMethodId = 16),
    KUWAIT("kuwait", "وزارة الأوقاف الكويتية", 18.0, 17.5, aladhanMethodId = 9),
    QATAR("qatar", "التقويم القطري", 18.0, 0.0, ishaMinutesAfterMaghrib = 90, aladhanMethodId = 10);

    companion object {
        fun recommendedForRegion(
            countryCode: String? = null,
            countryNameAr: String = "",
            latitude: Double = 0.0,
            longitude: Double = 0.0
        ): CalculationMethod {
            val code = countryCode?.uppercase()?.trim().orEmpty()
            val country = countryNameAr.trim()
            return when {
                code == "SA" || country.contains("السعودية") || country.contains("مكة") -> UMM_AL_QURA
                code in setOf("EG", "SD", "LY") || country.contains("مصر") || country.contains("السودان") || country.contains("ليبيا") -> EGYPT
                code == "AE" || country.contains("الإمارات") -> DUBAI
                code == "KW" || country.contains("الكويت") -> KUWAIT
                code == "QA" || country.contains("قطر") -> QATAR
                code in setOf("PK", "IN", "BD", "AF") || country.contains("باكستان") || country.contains("الهند") -> KARACHI
                code in setOf("US", "CA") || country.contains("الولايات المتحدة") || country.contains("كندا") || longitude < -30.0 -> ISNA
                latitude in 16.0..32.2 && longitude in 34.5..56.0 -> UMM_AL_QURA
                else -> MWL
            }
        }
    }
}

enum class PrayerTimingSource(
    val id: String,
    val arabicName: String,
    val subtitleAr: String
) {
    LOCAL_ASTRONOMICAL(
        id = "local",
        arabicName = "فلكي محلي (بدون نت)",
        subtitleAr = "حساب دقيق محلياً على جهازك دون اتصال بالإنترنت"
    ),
    ONLINE_ALADHAN(
        id = "online",
        arabicName = "أونلاين حسب المنطقة",
        subtitleAr = "مزامنة المواقيت المعتمدة لمنطقتك عبر الإنترنت وحفظها محلياً"
    )
}

data class ManualPrayerOffsets(
    val fajrMinutes: Int = 0,
    val sunriseMinutes: Int = 0,
    val dhuhrMinutes: Int = 0,
    val asrMinutes: Int = 0,
    val maghribMinutes: Int = 0,
    val ishaMinutes: Int = 0,
    val dstOffsetMinutes: Int = 0,
    val autoDstEnabled: Boolean = true
) {
    fun offsetFor(type: PrayerType): Int = when (type) {
        PrayerType.FAJR -> fajrMinutes
        PrayerType.SUNRISE -> sunriseMinutes
        PrayerType.DHUHR -> dhuhrMinutes
        PrayerType.ASR -> asrMinutes
        PrayerType.MAGHRIB -> maghribMinutes
        PrayerType.ISHA -> ishaMinutes
    }

    fun totalOffsetFor(type: PrayerType): Int = offsetFor(type) + dstOffsetMinutes

    fun withOffset(type: PrayerType, minutes: Int): ManualPrayerOffsets {
        val clamped = minutes.coerceIn(-60, 60)
        return when (type) {
            PrayerType.FAJR -> copy(fajrMinutes = clamped)
            PrayerType.SUNRISE -> copy(sunriseMinutes = clamped)
            PrayerType.DHUHR -> copy(dhuhrMinutes = clamped)
            PrayerType.ASR -> copy(asrMinutes = clamped)
            PrayerType.MAGHRIB -> copy(maghribMinutes = clamped)
            PrayerType.ISHA -> copy(ishaMinutes = clamped)
        }
    }

    fun hasAnyAdjustment(): Boolean =
        fajrMinutes != 0 || sunriseMinutes != 0 || dhuhrMinutes != 0 ||
            asrMinutes != 0 || maghribMinutes != 0 || ishaMinutes != 0 || dstOffsetMinutes != 0
}

data class OnlinePrayerCache(
    val dateKey: String = "",
    val locationKey: String = "",
    val lastSyncedMillis: Long = 0L,
    val authorityName: String = "",
    val timingsHm: Map<String, String> = emptyMap()
)

enum class JuristicMethod(
    val id: String,
    val arabicName: String,
    val asrShadowFactor: Double
) {
    SHAFI("shafi", "الجمهور (الشافعي، المالكي، الحنبلي)", 1.0),
    HANAFI("hanafi", "الحنفي", 2.0)
}

enum class HighLatitudeRule(
    val id: String,
    val arabicName: String
) {
    MIDNIGHT("midnight", "منتصف الليل"),
    ONE_SEVENTH("one_seventh", "سُبع الليل"),
    ANGLE_BASED("angle_based", "تقدير الزاوية")
}

data class CityLocation(
    val nameAr: String,
    val countryAr: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String,
    val isGpsDetected: Boolean = false
)

data class PrayerTimeEntry(
    val type: PrayerType,
    val hour: Int,
    val minute: Int,
    val triggerTimeMillis: Long,
    val formattedTime: String,
    val isNext: Boolean = false,
    val isPassed: Boolean = false
)

data class DayPrayerSchedule(
    val dateKey: String,
    val gregorianDateAr: String,
    val hijriDateAr: String,
    val entries: List<PrayerTimeEntry>,
    val nextPrayer: PrayerTimeEntry?,
    val previousPrayer: PrayerTimeEntry?,
    val remainingMillis: Long,
    val progressToNext: Float
)

object BuiltInCities {
    val defaultCity = CityLocation(
        nameAr = "القاهرة",
        countryAr = "مصر",
        latitude = 30.0444,
        longitude = 31.2357,
        timeZoneId = "Africa/Cairo"
    )

    val all: List<CityLocation> = listOf(
        defaultCity,
        CityLocation("الإسكندرية", "مصر", 31.2001, 29.9187, "Africa/Cairo"),
        CityLocation("مكة المكرمة", "المملكة العربية السعودية", 21.4225, 39.8262, "Asia/Riyadh"),
        CityLocation("المدينة المنورة", "المملكة العربية السعودية", 24.4672, 39.6111, "Asia/Riyadh"),
        CityLocation("الرياض", "المملكة العربية السعودية", 24.7136, 46.6753, "Asia/Riyadh"),
        CityLocation("جدة", "المملكة العربية السعودية", 21.4858, 39.1925, "Asia/Riyadh"),
        CityLocation("الدمام", "المملكة العربية السعودية", 26.4207, 50.0888, "Asia/Riyadh"),
        CityLocation("دبي", "الإمارات العربية المتحدة", 25.2048, 55.2708, "Asia/Dubai"),
        CityLocation("أبوظبي", "الإمارات العربية المتحدة", 24.4539, 54.3773, "Asia/Dubai"),
        CityLocation("الشارقة", "الإمارات العربية المتحدة", 25.3463, 55.4209, "Asia/Dubai"),
        CityLocation("الدوحة", "قطر", 25.2854, 51.5310, "Asia/Qatar"),
        CityLocation("مدينة الكويت", "الكويت", 29.3759, 47.9774, "Asia/Kuwait"),
        CityLocation("المنامة", "البحرين", 26.2285, 50.5860, "Asia/Bahrain"),
        CityLocation("مسقط", "عُمان", 23.5880, 58.3829, "Asia/Muscat"),
        CityLocation("عمّان", "الأردن", 31.9454, 35.9284, "Asia/Amman"),
        CityLocation("القدس", "فلسطين", 31.7683, 35.2137, "Asia/Jerusalem"),
        CityLocation("غزة", "فلسطين", 31.5017, 34.4668, "Asia/Gaza"),
        CityLocation("بيروت", "لبنان", 33.8938, 35.5018, "Asia/Beirut"),
        CityLocation("دمشق", "سوريا", 33.5138, 36.2765, "Asia/Damascus"),
        CityLocation("بغداد", "العراق", 33.3152, 44.3661, "Asia/Baghdad"),
        CityLocation("أربيل", "العراق", 36.1901, 44.0091, "Asia/Baghdad"),
        CityLocation("صنعاء", "اليمن", 15.3694, 44.1910, "Asia/Aden"),
        CityLocation("الخرطوم", "السودان", 15.5007, 32.5599, "Africa/Khartoum"),
        CityLocation("طرابلس", "ليبيا", 32.8872, 13.1913, "Africa/Tripoli"),
        CityLocation("تونس", "تونس", 36.8065, 10.1815, "Africa/Tunis"),
        CityLocation("الجزائر", "الجزائر", 36.7538, 3.0588, "Africa/Algiers"),
        CityLocation("الرباط", "المغرب", 34.0209, -6.8416, "Africa/Casablanca"),
        CityLocation("الدار البيضاء", "المغرب", 33.5731, -7.5898, "Africa/Casablanca"),
        CityLocation("نواكشوط", "موريتانيا", 18.0735, -15.9582, "Africa/Nouakchott"),
        CityLocation("إسطنبول", "تركيا", 41.0082, 28.9784, "Europe/Istanbul"),
        CityLocation("أنقرة", "تركيا", 39.9334, 32.8597, "Europe/Istanbul"),
        CityLocation("كوالالمبور", "ماليزيا", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
        CityLocation("جاكرتا", "إندونيسيا", -6.2088, 106.8456, "Asia/Jakarta"),
        CityLocation("إسلام آباد", "باكستان", 33.6844, 73.0479, "Asia/Karachi"),
        CityLocation("لندن", "المملكة المتحدة", 51.5072, -0.1276, "Europe/London"),
        CityLocation("باريس", "فرنسا", 48.8566, 2.3522, "Europe/Paris"),
        CityLocation("برلين", "ألمانيا", 52.5200, 13.4050, "Europe/Berlin"),
        CityLocation("مدريد", "إسبانيا", 40.4168, -3.7038, "Europe/Madrid"),
        CityLocation("تورنتو", "كندا", 43.6532, -79.3832, "America/Toronto"),
        CityLocation("نيويورك", "الولايات المتحدة", 40.7128, -74.0060, "America/New_York"),
        CityLocation("لوس أنجلوس", "الولايات المتحدة", 34.0522, -118.2437, "America/Los_Angeles"),
        CityLocation("سيدني", "أستراليا", -33.8688, 151.2093, "Australia/Sydney")
    )
}
