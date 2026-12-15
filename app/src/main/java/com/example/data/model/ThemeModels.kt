package com.example.data.model

import androidx.annotation.DrawableRes
import com.example.R

enum class ThemeMode(val id: String, val arabicName: String) {
    SYSTEM("system", "تلقائي (حسب النظام)"),
    DARK("dark", "الوضع الليلي"),
    LIGHT("light", "الوضع النهاري")
}

enum class ColorStylePreset(
    val id: String,
    val arabicName: String,
    val subtitleAr: String
) {
    EMERALD_GOLD("emerald_gold", "زمردي وذهبي", "أصالة الحرمين مع لمسات ذهبية"),
    MIDNIGHT_SAPPHIRE("midnight_sapphire", "سماوي ليلي", "زرقة سماوية هادئة للتركيز"),
    DESERT_AMBER("desert_amber", "عنبر ورمال", "دفء الغروب وألوان صحراوية"),
    OBSIDIAN_NIGHT("obsidian_night", "ليل حالك OLED", "تباين عالٍ موفر للبطارية")
}

enum class BackgroundPreset(
    val id: String,
    val arabicName: String,
    val subtitleAr: String,
    @DrawableRes val drawableResId: Int?,
    val isSlideshow: Boolean = false
) {
    MOSQUE_ROTATING("mosque_rotating", "معرض المساجد المتجدد", "عرض متجدد لأجمل المساجد تلقائياً", R.drawable.img_mosque_makkah_haram, isSlideshow = true),
    MAKKAH_HARAM("mosque_makkah_haram", "الحرم المكي المبارك", "رحاب بيت الله الحرام", R.drawable.img_mosque_makkah_haram),
    MADINAH_CANOPY("mosque_madinah_canopy", "المسجد النبوي الشريف", "المظلات والأنوار النبوية", R.drawable.img_mosque_madinah_canopy),
    AQSA_DOME("mosque_aqsa_dome", "المسجد الأقصى", "قبة الصخرة المباركة", R.drawable.img_mosque_aqsa_dome),
    CAIRO_CITADEL("mosque_cairo_citadel", "مساجد القاهرة", "العمارة الإسلامية المضيئة", R.drawable.img_mosque_cairo_citadel),
    SHEIKH_ZAYED("mosque_sheikh_zayed", "جامع الشيخ زايد", "القباب البيضاء والنور الذهبي", R.drawable.img_mosque_sheikh_zayed),
    ISTANBUL_BLUE("mosque_istanbul_blue", "الجامع الأزرق", "إسطنبول والعمارة العثمانية", R.drawable.img_mosque_istanbul_blue),
    HASSAN_II("mosque_hassan_ii", "مسجد الحسن الثاني", "الدار البيضاء والمعمار المغربي", R.drawable.img_mosque_hassan_ii),
    QATAR_MODERN("mosque_qatar_modern", "الجامع الحديث", "أقواس معمارية مضيئة", R.drawable.img_mosque_qatar_modern),
    MODERN_WHITE("mosque_modern_white", "الجامع الأبيض المعاصر", "تصميم هادئ وإضاءة ناعمة", R.drawable.img_mosque_modern_white),
    FUTURISTIC_GLASS("mosque_futuristic_glass", "العمارة الإسلامية الحديثة", "زجاج وإضاءة ليلية راقية", R.drawable.img_mosque_futuristic_glass),
    EMERALD_NIGHT("emerald_night", "ليالي الحرم", "قوس معماري وفانوس ليلي", R.drawable.img_bg_emerald_night),
    DAWN_HORIZON("dawn_horizon", "أفق الفجر", "شفق هادئ فوق الرمال", R.drawable.img_bg_dawn_horizon),
    ANDALUS_MARBLE("andalus_marble", "رخام أندلسي", "زخارف هندسية مشرقة", R.drawable.img_bg_andalus_marble),
    CLEAN_GRADIENT("clean_gradient", "تدرج صافي", "خلفية هادئة بدون صورة", null)
}

data class AppAppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val colorStyle: ColorStylePreset = ColorStylePreset.EMERALD_GOLD,
    val backgroundPreset: BackgroundPreset = BackgroundPreset.MOSQUE_ROTATING,
    val backgroundDimOpacity: Float = 0.62f,
    val use24HourFormat: Boolean = false
)

enum class PrayerAlertMode(val id: String, val arabicName: String) {
    FULL_ADHAN("full_adhan", "أذان كامل"),
    SHORT_TAKBIR("short_takbir", "تكبير قصير"),
    SILENT_NOTIFICATION("silent", "إشعار صامت"),
    OFF("off", "إيقاف التنبيه")
}

data class PrayerAlertConfig(
    val prayerType: PrayerType,
    val mode: PrayerAlertMode = if (prayerType == PrayerType.SUNRISE) PrayerAlertMode.OFF else PrayerAlertMode.FULL_ADHAN,
    val preReminderMinutes: Int = 0,
    val muezzinId: String? = null
)
