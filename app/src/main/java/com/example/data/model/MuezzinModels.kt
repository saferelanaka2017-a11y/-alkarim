package com.example.data.model

import com.example.R

data class MuezzinVoice(
    val id: String,
    val nameAr: String,
    val mosqueAr: String,
    val countryAr: String,
    val styleAr: String,
    val durationLabel: String,
    val sizeEstimateLabel: String,
    val remoteUrl: String? = null,
    val builtInRawResId: Int? = null
) {
    val isBuiltIn: Boolean get() = builtInRawResId != null
}

object MuezzinCatalog {
    const val DEFAULT_ADHAN_ID = "builtin_default_adhan"
    const val DEFAULT_FAJR_ADHAN_ID = "builtin_default_fajr_adhan"

    val voices: List<MuezzinVoice> = listOf(
        MuezzinVoice(
            id = DEFAULT_ADHAN_ID,
            nameAr = "الأذان الافتراضي (إسلام صبحي)",
            mosqueAr = "مدمج في النظام",
            countryAr = "مصر • جميع الصلوات",
            styleAr = "الافتراضي للظهر والعصر والمغرب والعشاء",
            durationLabel = "02:51",
            sizeEstimateLabel = "مدمج",
            builtInRawResId = R.raw.adhan_default_full
        ),
        MuezzinVoice(
            id = DEFAULT_FAJR_ADHAN_ID,
            nameAr = "أذان الفجر الافتراضي (إسلام صبحي)",
            mosqueAr = "مدمج في النظام",
            countryAr = "مصر • صلاة الفجر",
            styleAr = "الصلاة خير من النوم (الفجر الافتراضي)",
            durationLabel = "04:09",
            sizeEstimateLabel = "مدمج",
            builtInRawResId = R.raw.adhan_default_fajr
        ),
        MuezzinVoice(
            id = "makkah_ali_mulla",
            nameAr = "الشيخ علي أحمد ملا",
            mosqueAr = "المسجد الحرام",
            countryAr = "مكة المكرمة",
            styleAr = "الأذان المكي الأصيل",
            durationLabel = "03:45",
            sizeEstimateLabel = "3.4 م.ب",
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan1.mp3"
        ),
        MuezzinVoice(
            id = "madinah_essam_bukhari",
            nameAr = "الشيخ عصام بخاري",
            mosqueAr = "المسجد النبوي الشريف",
            countryAr = "المدينة المنورة",
            styleAr = "مقام الحجاز الخاشع",
            durationLabel = "03:30",
            sizeEstimateLabel = "3.1 م.ب",
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan2.mp3"
        ),
        MuezzinVoice(
            id = "aqsa_adhan",
            nameAr = "أذان المسجد الأقصى",
            mosqueAr = "المسجد الأقصى المبارك",
            countryAr = "القدس الشريف",
            styleAr = "الأذان المقدسي الشجي",
            durationLabel = "03:20",
            sizeEstimateLabel = "2.9 م.ب",
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan3.mp3"
        ),
        MuezzinVoice(
            id = "makkah_fajr_farooq",
            nameAr = "الشيخ فاروق حضراوي (الفجر)",
            mosqueAr = "المسجد الحرام",
            countryAr = "مكة المكرمة",
            styleAr = "أذان الفجر المكي المؤثر",
            durationLabel = "04:05",
            sizeEstimateLabel = "3.7 م.ب",
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan4.mp3"
        ),
        MuezzinVoice(
            id = "madinah_abdulmajid_sirehi",
            nameAr = "الشيخ عبد المجيد السريحي",
            mosqueAr = "المسجد النبوي الشريف",
            countryAr = "المدينة المنورة",
            styleAr = "المقام المدني الكلاسيكي",
            durationLabel = "03:40",
            sizeEstimateLabel = "3.3 م.ب",
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan5.mp3"
        ),
        MuezzinVoice(
            id = "mishary_alafasy",
            nameAr = "الشيخ مشاري راشد العفاسي",
            mosqueAr = "المسجد الكبير",
            countryAr = "الكويت",
            styleAr = "أداء عذب ومتقن",
            durationLabel = "03:18",
            sizeEstimateLabel = "2.8 م.ب",
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan6.mp3"
        ),
        MuezzinVoice(
            id = "egypt_mohamed_refaat",
            nameAr = "الشيخ محمد رفعت",
            mosqueAr = "مسجد مصطفى باشا",
            countryAr = "مصر",
            styleAr = "التراث المصري الخالد",
            durationLabel = "03:28",
            sizeEstimateLabel = "3.0 م.ب",
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan7.mp3"
        ),
        MuezzinVoice(
            id = "makkah_nayef_faydah",
            nameAr = "الشيخ نايف فيده",
            mosqueAr = "المسجد الحرام",
            countryAr = "مكة المكرمة",
            styleAr = "نبرة حجازية رفيعة",
            durationLabel = "03:52",
            sizeEstimateLabel = "3.5 م.ب",
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan8.mp3"
        ),
        MuezzinVoice(
            id = "egypt_mahmoud_alhosary",
            nameAr = "الشيخ محمود خليل الحصري",
            mosqueAr = "الجامع الأزهر",
            countryAr = "مصر",
            styleAr = "أداء رصين ومجود",
            durationLabel = "03:15",
            sizeEstimateLabel = "2.8 م.ب",
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan9.mp3"
        ),
        MuezzinVoice(
            id = "makkah_hashim_saqqaf",
            nameAr = "الشيخ هاشم السقاف",
            mosqueAr = "المسجد الحرام",
            countryAr = "مكة المكرمة",
            styleAr = "أداء مكي هادئ",
            durationLabel = "03:34",
            sizeEstimateLabel = "3.1 م.ب",
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan10.mp3"
        ),
        MuezzinVoice(
            id = "levant_sham_adhan",
            nameAr = "أذان بلاد الشام (الجامع الأموي)",
            mosqueAr = "الجامع الأموي",
            countryAr = "دمشق",
            styleAr = "المقام الشامي الأصيل",
            durationLabel = "03:10",
            sizeEstimateLabel = "2.7 م.ب",
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan11.mp3"
        ),
        MuezzinVoice(
            id = "madinah_hussein_rajab",
            nameAr = "الشيخ حسين رجب",
            mosqueAr = "المسجد النبوي الشريف",
            countryAr = "المدينة المنورة",
            styleAr = "مقام السيكا الروحاني",
            durationLabel = "03:25",
            sizeEstimateLabel = "2.9 م.ب",
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan12.mp3"
        ),
        MuezzinVoice(
            id = "gulf_qatar_mansoor",
            nameAr = "الشيخ منصور الزهراني",
            mosqueAr = "جامع الإمام محمد بن عبد الوهاب",
            countryAr = "الدوحة",
            styleAr = "صوت خليجي ندي",
            durationLabel = "03:05",
            sizeEstimateLabel = "2.6 م.ب",
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan13.mp3"
        ),
        MuezzinVoice(
            id = "egypt_nasser_qattami_fajr",
            nameAr = "الشيخ يحيى حوى (الفجر)",
            mosqueAr = "جامع الكوثر",
            countryAr = "الأردن",
            styleAr = "أذان فجري عذب",
            durationLabel = "03:48",
            sizeEstimateLabel = "3.4 م.ب",
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan14.mp3"
        ),
        MuezzinVoice(
            id = "abdulbasit_abdulsamad",
            nameAr = "الشيخ عبد الباسط عبد الصمد",
            mosqueAr = "مسجد الإمام الشافعي",
            countryAr = "مصر",
            styleAr = "الأداء المصري التراثي",
            durationLabel = "03:50",
            sizeEstimateLabel = "3.5 م.ب",
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan15.mp3"
        ),
        MuezzinVoice(
            id = "turkey_sultan_ahmad",
            nameAr = "أذان مسجد السلطان أحمد",
            mosqueAr = "المسجد الأزرق",
            countryAr = "إسطنبول",
            styleAr = "مقام الصبا التركي",
            durationLabel = "03:22",
            sizeEstimateLabel = "2.9 م.ب",
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan16.mp3"
        ),
        MuezzinVoice(
            id = "uae_zayed_mosque",
            nameAr = "أذان جامع الشيخ زايد الكبير",
            mosqueAr = "جامع الشيخ زايد الكبير",
            countryAr = "أبوظبي",
            styleAr = "أداء إماراتي خاشع",
            durationLabel = "03:16",
            sizeEstimateLabel = "2.8 م.ب",
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan17.mp3"
        ),
        MuezzinVoice(
            id = "nasser_alqatami",
            nameAr = "الشيخ ناصر القطامي",
            mosqueAr = "جامع القاضي",
            countryAr = "الرياض",
            styleAr = "صوت ندي مؤثر",
            durationLabel = "03:12",
            sizeEstimateLabel = "2.7 م.ب",
            remoteUrl = "https://www.islamcan.com/audio/adhan/azan20.mp3"
        ),
        MuezzinVoice(
            id = "builtin_hijaz_chime",
            nameAr = "صوت التكبيرة الأولى (الله أكبر)",
            mosqueAr = "مدمج في التطبيق",
            countryAr = "متاح بدون إنترنت دائماً",
            styleAr = "صوت التكبيرة الأولى فقط (الله أكبر ، الله أكبر) بدون موسيقى",
            durationLabel = "00:14",
            sizeEstimateLabel = "مدمج",
            builtInRawResId = R.raw.adhan_chime_gentle
        ),
        MuezzinVoice(
            id = "builtin_takbir_chime",
            nameAr = "تنبيه صوتي سريع (حيّ على الفلاح)",
            mosqueAr = "مدمج في التطبيق",
            countryAr = "متاح بدون إنترنت دائماً",
            styleAr = "صوت حيّ على الفلاح للتنبيه السريع بدون موسيقى",
            durationLabel = "00:10",
            sizeEstimateLabel = "مدمج",
            builtInRawResId = R.raw.adhan_takbir_chime
        )
    )

    fun findById(id: String): MuezzinVoice =
        voices.firstOrNull { it.id == id } ?: voices.first { it.isBuiltIn }

    fun findVoiceOrCustom(id: String, customAudioNames: Map<String, String>): MuezzinVoice {
        voices.firstOrNull { it.id == id }?.let { return it }
        val customName = customAudioNames[id]
        if (customName != null) {
            return MuezzinVoice(
                id = id,
                nameAr = customName,
                mosqueAr = "ملف صوتي محلي",
                countryAr = "مخزن على الجهاز",
                styleAr = "صوت مخصص",
                durationLabel = "محلي",
                sizeEstimateLabel = "جهازك"
            )
        }
        return voices.first { it.isBuiltIn }
    }
}
