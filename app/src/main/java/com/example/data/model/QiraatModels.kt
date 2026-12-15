package com.example.data.model

enum class QiraatImam(
    val id: String,
    val nameAr: String,
    val fullNameAr: String,
    val cityAr: String
) {
    NAFI("nafi", "نافع المدني", "الإمام نافع بن عبد الرحمن المدني", "المدينة المنورة"),
    IBN_KATHIR("ibn_kathir", "ابن كثير المكي", "الإمام عبد الله بن كثير الداري المكي", "مكة المكرمة"),
    ABU_AMR("abu_amr", "أبو عمرو البصري", "الإمام زبان بن العلاء البصري", "البصرة"),
    IBN_AMIR("ibn_amir", "ابن عامر الشامي", "الإمام عبد الله بن عامر اليحصبي", "دمشق"),
    ASIM("asim", "عاصم الكوفي", "الإمام عاصم بن أبي النجود الأسدي", "الكوفة"),
    HAMZAH("hamzah", "حمزة الكوفي", "الإمام حمزة بن حبيب الزيات", "الكوفة"),
    KISAI("kisai", "الكسائي الكوفي", "الإمام علي بن حمزة الكسائي", "الكوفة"),
    ABU_JAFAR("abu_jafar", "أبو جعفر المدني", "الإمام يزيد بن القعقاع المخزومي", "المدينة المنورة"),
    YAQUB("yaqub", "يعقوب الحضرمي", "الإمام يعقوب بن إسحاق الحضرمي", "البصرة"),
    KHALAF_ASHIR("khalaf_ashir", "خلف العاشر", "الإمام خلف بن هشام البزار", "بغداد")
}

data class QiraatRiwayah(
    val id: String,
    val titleAr: String,
    val shortLabelAr: String,
    val imam: QiraatImam,
    val rawiAr: String,
    val usulSummaryAr: String,
    val fawazEditionSlug: String? = null,
    val mp3QuranKeywords: List<String>,
    val supportsAyahByAyahMuallim: Boolean = false
)

data class MuallimTeacherAudio(
    val id: String,
    val nameAr: String,
    val styleAr: String,
    val riwayahId: String,
    val isAyahByAyah: Boolean,
    val everyAyahFolderUrl: String? = null,
    val surahServerUrl: String? = null,
    val customSurahUrls: Map<Int, String> = emptyMap(),
    val supportedSurahs: Set<Int> = (1..114).toSet(),
    val isFromLiveApi: Boolean = false
) {
    fun supportsSurah(surahNumber: Int): Boolean = surahNumber in supportedSurahs

    fun buildAyahUrl(surahNumber: Int, ayahNumber: Int): String? {
        if (!supportsSurah(surahNumber)) return null
        val base = everyAyahFolderUrl?.trimEnd('/') ?: return null
        val s = surahNumber.coerceIn(1, 114).toString().padStart(3, '0')
        val a = ayahNumber.coerceAtLeast(1).toString().padStart(3, '0')
        return "$base/$s$a.mp3"
    }

    fun buildSurahUrl(surahNumber: Int): String? {
        if (!supportsSurah(surahNumber)) return null
        customSurahUrls[surahNumber]?.let { custom ->
            if (custom.startsWith("https://") || custom.startsWith("http://")) return custom
            val base = surahServerUrl?.trimEnd('/') ?: return null
            return "$base/${custom.trimStart('/')}"
        }
        val base = surahServerUrl?.trimEnd('/') ?: return null
        val s = surahNumber.coerceIn(1, 114).toString().padStart(3, '0')
        return "$base/$s.mp3"
    }
}

data class SurahAyahText(
    val numberInSurah: Int,
    val textAr: String,
    val juz: Int = 1,
    val page: Int = 1
)

object QiraatCatalog {

    private val abuHarithArchiveFiles: Map<Int, String> = mapOf(
        1 to "001%20-%20%D8%A7%D9%84%D9%81%D8%A7%D8%AA%D8%AD%D8%A9%20.mp3",
        2 to "002%20-%20%D8%A7%D9%84%D8%A8%D9%82%D8%B1%D8%A9%20.mp3",
        3 to "003%20-%20%D8%A2%D9%84%20%D8%B9%D9%85%D8%B1%D8%A7%D9%86%20.mp3",
        4 to "004%20-%20%D8%A7%D9%84%D9%86%D8%B3%D8%A7%D8%A1%20.mp3",
        5 to "005%20-%20%D8%A7%D9%84%D9%85%D8%A7%D8%A6%D8%AF%D8%A9%20.mp3",
        6 to "006%20-%20%D8%A7%D9%84%D8%A3%D9%86%D8%B9%D8%A7%D9%85%20.mp3",
        7 to "007%20-%20%D8%A7%D9%84%D8%A3%D8%B9%D8%B1%D8%A7%D9%81%20.mp3",
        8 to "008%20-%20%D8%A7%D9%84%D8%A3%D9%86%D9%81%D8%A7%D9%84%20.mp3",
        9 to "009%20-%20%D8%A7%D9%84%D8%AA%D9%88%D8%A8%D8%A9%20.mp3",
        10 to "010%20-%20%D9%8A%D9%88%D9%86%D8%B3%20.mp3",
        11 to "011%20-%20%D9%87%D9%88%D8%AF%20.mp3",
        12 to "012%20-%20%D9%8A%D9%88%D8%B3%D9%81%20.mp3",
        13 to "013%20-%20%D8%A7%D9%84%D8%B1%D8%B9%D8%AF%20.mp3",
        14 to "014%20-%20%D8%A5%D8%A8%D8%B1%D8%A7%D9%87%D9%8A%D9%85%20.mp3",
        15 to "015%20-%20%D8%A7%D9%84%D8%AD%D8%AC%D8%B1%20.mp3",
        16 to "016%20-%20%D8%A7%D9%84%D9%86%D8%AD%D9%84%20.mp3",
        17 to "017%20-%20%D8%A7%D9%84%D8%A5%D8%B3%D8%B1%D8%A7%D8%A1%20.mp3",
        18 to "018%20-%20%D8%A7%D9%84%D9%83%D9%87%D9%81%20.mp3",
        19 to "019%20-%20%D9%85%D8%B1%D9%8A%D9%85%20.mp3",
        20 to "020%20-%20%D8%B7%D9%87%20.mp3",
        21 to "021%20-%20%D8%A7%D9%84%D8%A3%D9%86%D8%A8%D9%8A%D8%A7%D8%A1%20.mp3",
        22 to "022%20-%20%D8%A7%D9%84%D8%AD%D8%AC%20.mp3",
        23 to "023%20-%20%D8%A7%D9%84%D9%85%D8%A4%D9%85%D9%86%D9%88%D9%86%20.mp3",
        24 to "024%20-%20%D8%A7%D9%84%D9%86%D9%88%D8%B1%20.mp3",
        25 to "025%20-%20%D8%A7%D9%84%D9%81%D8%B1%D9%82%D8%A7%D9%86%20.mp3",
        26 to "026%20-%20%D8%A7%D9%84%D8%B4%D8%B9%D8%B1%D8%A7%D8%A1%20.mp3",
        27 to "027%20-%20%D8%A7%D9%84%D9%86%D9%85%D9%84%20.mp3",
        28 to "028%20-%20%D8%A7%D9%84%D9%82%D8%B5%D8%B5%20.mp3",
        29 to "029%20-%20%D8%A7%D9%84%D8%B9%D9%86%D9%83%D8%A8%D9%88%D8%AA%20.mp3",
        30 to "030%20-%20%D8%A7%D9%84%D8%B1%D9%88%D9%85%20.mp3",
        31 to "031%20-%20%D9%84%D9%82%D9%85%D8%A7%D9%86%20.mp3",
        32 to "032%20-%20%D8%A7%D9%84%D8%B3%D8%AC%D8%AF%D8%A9%20.mp3",
        33 to "033%20-%20%D8%A7%D9%84%D8%A3%D8%AD%D8%B2%D8%A7%D8%A8%20.mp3",
        34 to "034%20-%20%D8%B3%D8%A8%D8%A3%20.mp3",
        35 to "035%20-%20%D9%81%D8%A7%D8%B7%D8%B1%20.mp3",
        36 to "036%20-%20%D9%8A%D8%B3%20.mp3",
        37 to "037%20-%20%D8%A7%D9%84%D8%B5%D8%A7%D9%81%D8%A7%D8%AA%20.mp3",
        38 to "038%20-%20%D8%B5%20.mp3",
        39 to "039%20-%20%D8%A7%D9%84%D8%B2%D9%85%D8%B1%20.mp3",
        40 to "040%20-%20%D8%BA%D8%A7%D9%81%D8%B1%20.mp3",
        41 to "041%20-%20%D9%81%D8%B5%D9%84%D8%AA%20.mp3",
        42 to "042%20-%20%D8%A7%D9%84%D8%B4%D9%88%D8%B1%D9%89%20.mp3",
        43 to "043%20-%20%D8%A7%D9%84%D8%B2%D8%AE%D8%B1%D9%81%20.mp3",
        44 to "044%20-%20%D8%A7%D9%84%D8%AF%D8%AE%D8%A7%D9%86%20.mp3",
        45 to "045%20-%20%D8%A7%D9%84%D8%AC%D8%A7%D8%AB%D9%8A%D8%A9%20.mp3",
        46 to "046%20-%20%D8%A7%D9%84%D8%A3%D8%AD%D9%82%D8%A7%D9%81%20.mp3",
        47 to "047%20-%20%D9%85%D8%AD%D9%85%D8%AF%20.mp3",
        48 to "048%20-%20%D8%A7%D9%84%D9%81%D8%AA%D8%AD%20.mp3",
        49 to "049%20-%20%D8%A7%D9%84%D8%AD%D8%AC%D8%B1%D8%A7%D8%AA%20.mp3",
        50 to "050%20-%20%D9%82%20.mp3",
        51 to "051%20-%20%D8%A7%D9%84%D8%B0%D8%A7%D8%B1%D9%8A%D8%A7%D8%AA%20.mp3",
        52 to "052%20-%20%D8%A7%D9%84%D8%B7%D9%88%D8%B1%20.mp3",
        53 to "053%20-%20%D8%A7%D9%84%D9%86%D8%AC%D9%85%20.mp3",
        54 to "054%20-%20%D8%A7%D9%84%D9%82%D9%85%D8%B1%20.mp3",
        55 to "055%20-%20%D8%A7%D9%84%D8%B1%D8%AD%D9%85%D9%86%20.mp3",
        56 to "056%20-%20%D8%A7%D9%84%D9%88%D8%A7%D9%82%D8%B9%D8%A9%20.mp3",
        57 to "057%20-%20%D8%A7%D9%84%D8%AD%D8%AF%D9%8A%D8%AF%20.mp3",
        58 to "058%20-%20%D8%A7%D9%84%D9%85%D8%AC%D8%A7%D8%AF%D9%84%D8%A9%20.mp3",
        59 to "059%20-%20%D8%A7%D9%84%D8%AD%D8%B4%D8%B1%20.mp3",
        60 to "060%20-%20%D8%A7%D9%84%D9%85%D9%85%D8%AA%D8%AD%D9%86%D8%A9%20.mp3",
        61 to "061%20-%20%D8%A7%D9%84%D8%B5%D9%81%20.mp3",
        62 to "062%20-%20%D8%A7%D9%84%D8%AC%D9%85%D8%B9%D8%A9%20.mp3",
        63 to "063%20-%20%D8%A7%D9%84%D9%85%D9%86%D8%A7%D9%81%D9%82%D9%88%D9%86%20.mp3",
        64 to "064%20-%20%D8%A7%D9%84%D8%AA%D8%BA%D8%A7%D8%A8%D9%86%20.mp3",
        65 to "065%20-%20%D8%A7%D9%84%D8%B7%D9%84%D8%A7%D9%82%20.mp3",
        66 to "066%20-%20%D8%A7%D9%84%D8%AA%D8%AD%D8%B1%D9%8A%D9%85%20.mp3",
        67 to "067%20-%20%D8%A7%D9%84%D9%85%D9%84%D9%83%20.mp3",
        68 to "068%20-%20%D8%A7%D9%84%D9%82%D9%84%D9%85%20.mp3",
        69 to "069%20-%20%D8%A7%D9%84%D8%AD%D8%A7%D9%82%D8%A9%20.mp3",
        70 to "070%20-%20%D8%A7%D9%84%D9%85%D8%B9%D8%A7%D8%B1%D8%AC%20.mp3",
        71 to "071%20-%20%D9%86%D9%88%D8%AD%20.mp3",
        72 to "072%20-%20%D8%A7%D9%84%D8%AC%D9%86%20.mp3",
        73 to "073%20-%20%D8%A7%D9%84%D9%85%D8%B2%D9%85%D9%84%20.mp3",
        74 to "074%20-%20%D8%A7%D9%84%D9%85%D8%AF%D8%AB%D8%B1%20.mp3",
        75 to "075%20-%20%D8%A7%D9%84%D9%82%D9%8A%D8%A7%D9%85%D8%A9%20.mp3",
        76 to "076%20-%20%D8%A7%D9%84%D8%A5%D9%86%D8%B3%D8%A7%D9%86%20.mp3",
        77 to "077%20-%20%D8%A7%D9%84%D9%85%D8%B1%D8%B3%D9%84%D8%A7%D8%AA%20.mp3",
        78 to "078%20-%20%D8%A7%D9%84%D9%86%D8%A8%D8%A3%20.mp3",
        79 to "079%20-%20%D8%A7%D9%84%D9%86%D8%A7%D8%B2%D8%B9%D8%A7%D8%AA%20.mp3",
        80 to "080%20-%20%D8%B9%D8%A8%D8%B3%20.mp3",
        81 to "081%20-%20%D8%A7%D9%84%D8%AA%D9%83%D9%88%D9%8A%D8%B1%20.mp3",
        82 to "082%20-%20%D8%A7%D9%84%D8%A7%D9%86%D9%81%D8%B7%D8%A7%D8%B1%20.mp3",
        83 to "083%20-%20%D8%A7%D9%84%D9%85%D8%B7%D9%81%D9%81%D9%8A%D9%86%20.mp3",
        84 to "084%20-%20%D8%A7%D9%84%D8%A7%D9%86%D8%B4%D9%82%D8%A7%D9%82%20.mp3",
        85 to "085%20-%20%D8%A7%D9%84%D8%A8%D8%B1%D9%88%D8%AC%20.mp3",
        86 to "086%20-%20%D8%A7%D9%84%D8%B7%D8%A7%D8%B1%D9%82%20.mp3",
        87 to "087%20-%20%D8%A7%D9%84%D8%A3%D8%B9%D9%84%D9%89%20.mp3",
        88 to "088%20-%20%D8%A7%D9%84%D8%BA%D8%A7%D8%B4%D9%8A%D8%A9%20.mp3",
        89 to "089%20-%20%D8%A7%D9%84%D9%81%D8%AC%D8%B1%20.mp3",
        90 to "090%20-%20%D8%A7%D9%84%D8%A8%D9%84%D8%AF%20.mp3",
        91 to "091%20-%20%D8%A7%D9%84%D8%B4%D9%85%D8%B3%20.mp3",
        92 to "092%20-%20%D8%A7%D9%84%D9%84%D9%8A%D9%84%20.mp3",
        93 to "093%20-%20%D8%A7%D9%84%D8%B6%D8%AD%D9%89%20.mp3",
        94 to "094%20-%20%D8%A7%D9%84%D8%B4%D8%B1%D8%AD%20.mp3",
        95 to "095%20-%20%D8%A7%D9%84%D8%AA%D9%8A%D9%86%20.mp3",
        96 to "096%20-%20%D8%A7%D9%84%D8%B9%D9%84%D9%82%20.mp3",
        97 to "097%20-%20%D8%A7%D9%84%D9%82%D8%AF%D8%B1%20.mp3",
        98 to "098%20-%20%D8%A7%D9%84%D8%A8%D9%8A%D9%86%D8%A9%20.mp3",
        99 to "099%20-%20%D8%A7%D9%84%D8%B2%D9%84%D8%B2%D9%84%D8%A9%20.mp3",
        100 to "100%20-%20%D8%A7%D9%84%D8%B9%D8%A7%D8%AF%D9%8A%D8%A7%D8%AA%20.mp3",
        101 to "101%20-%20%D8%A7%D9%84%D9%82%D8%A7%D8%B1%D8%B9%D8%A9%20.mp3",
        102 to "102%20-%20%D8%A7%D9%84%D8%AA%D9%83%D8%A7%D8%AB%D8%B1%20.mp3",
        103 to "103%20-%20%D8%A7%D9%84%D8%B9%D8%B5%D8%B1%20.mp3",
        104 to "104%20-%20%D8%A7%D9%84%D9%87%D9%85%D8%B2%D8%A9%20.mp3",
        105 to "105%20-%20%D8%A7%D9%84%D9%81%D9%8A%D9%84%20.mp3",
        106 to "106%20-%20%D9%82%D8%B1%D9%8A%D8%B4%20.mp3",
        107 to "107%20-%20%D8%A7%D9%84%D9%85%D8%A7%D8%B9%D9%88%D9%86%20.mp3",
        108 to "108%20-%20%D8%A7%D9%84%D9%83%D9%88%D8%AB%D8%B1%20.mp3",
        109 to "109%20-%20%D8%A7%D9%84%D9%83%D8%A7%D9%81%D8%B1%D9%88%D9%86%20.mp3",
        110 to "110%20-%20%D8%A7%D9%84%D9%86%D8%B5%D8%B1%20.mp3",
        111 to "111%20-%20%D8%A7%D9%84%D9%85%D8%B3%D8%AF%20.mp3",
        112 to "112%20-%20%D8%A7%D9%84%D8%A5%D8%AE%D9%84%D8%A7%D8%B5%20.mp3",
        113 to "113%20-%20%D8%A7%D9%84%D9%81%D9%84%D9%82%20.mp3",
        114 to "114%20-%20%D8%A7%D9%84%D9%86%D8%A7%D8%B3%20.mp3"
    )

    val riwayat: List<QiraatRiwayah> = listOf(
        QiraatRiwayah(
            id = "hafs",
            titleAr = "رواية حفص عن عاصم",
            shortLabelAr = "حفص",
            imam = QiraatImam.ASIM,
            rawiAr = "حفص بن سليمان الكوفي",
            usulSummaryAr = "توسط المد المنفصل والمتصل (٤ حركات)، تحقيق الهمزتين، قصر البدل، وفتح ياءات الإضافة غالباً.",
            fawazEditionSlug = null,
            mp3QuranKeywords = listOf("حفص", "hafs", "المرتل", "المجود"),
            supportsAyahByAyahMuallim = true
        ),
        QiraatRiwayah(
            id = "warsh",
            titleAr = "رواية ورش عن نافع",
            shortLabelAr = "ورش",
            imam = QiraatImam.NAFI,
            rawiAr = "عثمان بن سعيد المصري (ورش)",
            usulSummaryAr = "إشباع المد المتصل والمنفصل (٦ حركات)، نقل حركة الهمز للساكن قبله، تقليل ذوات الياء، وترقيق الراء واللام في مواضعها.",
            fawazEditionSlug = null,
            mp3QuranKeywords = listOf("ورش", "warsh"),
            supportsAyahByAyahMuallim = true
        ),
        QiraatRiwayah(
            id = "qalun",
            titleAr = "رواية قالون عن نافع",
            shortLabelAr = "قالون",
            imam = QiraatImam.NAFI,
            rawiAr = "عيسى بن مينا المدني (قالون)",
            usulSummaryAr = "جواز قصر وتوسط المنفصل، إسكان وصلة ميم الجمع، وتسهيل الهمزتين من كلمة مع الإدخال.",
            fawazEditionSlug = null,
            mp3QuranKeywords = listOf("قالون", "qalon", "qaloon")
        ),
        QiraatRiwayah(
            id = "shubah",
            titleAr = "رواية شعبة عن عاصم",
            shortLabelAr = "شعبة",
            imam = QiraatImam.ASIM,
            rawiAr = "أبو بكر بن عياش الكوفي (شعبة)",
            usulSummaryAr = "توسط المتصل والمنفصل، إمالة ألفات (رأى، رمى، أعمى، نأى)، وسكتات يسيرة مخالفة لحفص مع كسر الضم في (عُيون/بُيوت).",
            fawazEditionSlug = null,
            mp3QuranKeywords = listOf("شعبة", "shuba", "shubah", "sho'bah")
        ),
        QiraatRiwayah(
            id = "duri_abu_amr",
            titleAr = "رواية الدوري عن أبي عمرو",
            shortLabelAr = "الدوري/أبو عمرو",
            imam = QiraatImam.ABU_AMR,
            rawiAr = "حفص بن عمر الدوري",
            usulSummaryAr = "توسط المنفصل مع القصر، الإمالة والتقليل، وإدغام الهمزتين أحياناً مع إمالة ذوات الراء.",
            fawazEditionSlug = null,
            mp3QuranKeywords = listOf("الدوري عن أبي عمرو", "الدوري عن ابي عمرو", "أبي عمرو", "dori")
        ),
        QiraatRiwayah(
            id = "susi",
            titleAr = "رواية السوسي عن أبي عمرو",
            shortLabelAr = "السوسي",
            imam = QiraatImam.ABU_AMR,
            rawiAr = "صالح بن زياد السوسي",
            usulSummaryAr = "الإدغام الكبير للمثلين والمتقاربين، إبدال الهمز الساكن مطلقاً، قصر المنفصل، وإمالة الألفات المخصوصة.",
            fawazEditionSlug = "ara-quransoosi",
            mp3QuranKeywords = listOf("السوسي", "sousi", "soosi", "susi")
        ),
        QiraatRiwayah(
            id = "bazzi_ibn_kathir",
            titleAr = "رواية البزي عن ابن كثير",
            shortLabelAr = "البزي",
            imam = QiraatImam.IBN_KATHIR,
            rawiAr = "أحمد بن محمد البزي المكي",
            usulSummaryAr = "صلة ميم الجمع مطلقاً بواو، صلة هاء الضمير بعد ساكن، قصر المنفصل، وتسهيل الهمزة الثانية من كلمتين.",
            fawazEditionSlug = null,
            mp3QuranKeywords = listOf("البزي", "bazzi")
        ),
        QiraatRiwayah(
            id = "qunbul_ibn_kathir",
            titleAr = "رواية قنبل عن ابن كثير",
            shortLabelAr = "قنبل",
            imam = QiraatImam.IBN_KATHIR,
            rawiAr = "محمد بن عبد الرحمن المخزومي (قنبل)",
            usulSummaryAr = "صلة ميم الجمع وهاء الكناية، قصر المنفصل، وإبدال أو تسهيل الهمزة الثانية مع قراءة (الصراط) بالسين.",
            fawazEditionSlug = null,
            mp3QuranKeywords = listOf("قنبل", "qunbul", "qonbol")
        ),
        QiraatRiwayah(
            id = "hisham_ibn_amir",
            titleAr = "رواية هشام عن ابن عامر",
            shortLabelAr = "هشام",
            imam = QiraatImam.IBN_AMIR,
            rawiAr = "هشام بن عمار الدمشقي",
            usulSummaryAr = "توسط المنفصل والمتصل، تسهيل أو إبدال الهمز المتطرف وقفاً، وإدخال ألف بين الهمزتين في كلمة.",
            fawazEditionSlug = null,
            mp3QuranKeywords = listOf("هشام", "ابن عامر", "hisham")
        ),
        QiraatRiwayah(
            id = "ibn_dhakwan",
            titleAr = "رواية ابن ذكوان عن ابن عامر",
            shortLabelAr = "ابن ذكوان",
            imam = QiraatImam.IBN_AMIR,
            rawiAr = "عبد الله بن أحمد بن ذكوان",
            usulSummaryAr = "توسط المتصل والمنفصل، إمالة (جاء، شاء، زاد، خاب)، وتحقيق الهمزتين من كلمة دون إدخال غالباً.",
            fawazEditionSlug = null,
            mp3QuranKeywords = listOf("ذكوان", "ابن ذكوان", "zakwan", "dhakwan")
        ),
        QiraatRiwayah(
            id = "khalaf_hamzah",
            titleAr = "رواية خلف عن حمزة",
            shortLabelAr = "خلف/حمزة",
            imam = QiraatImam.HAMZAH,
            rawiAr = "خلف بن هشام البزار",
            usulSummaryAr = "إشباع المتصل والمنفصل (٦ حركات)، ترك الغنة عند اللام والراء، السكت على الساكن قبل الهمز، وإمالة ذوات الياء.",
            fawazEditionSlug = null,
            mp3QuranKeywords = listOf("خلف عن حمزة", "حمزة", "khalaf", "hamzah")
        ),
        QiraatRiwayah(
            id = "khallad_hamzah",
            titleAr = "رواية خلاد عن حمزة",
            shortLabelAr = "خلاد",
            imam = QiraatImam.HAMZAH,
            rawiAr = "خلاد بن خالد الكوفي",
            usulSummaryAr = "إشباع المدود (٦ حركات)، تخفيف الهمز عند الوقف، إمالة ذوات الياء، وترك السكت في المفصول غالباً.",
            fawazEditionSlug = null,
            mp3QuranKeywords = listOf("خلاد", "khallad")
        ),
        QiraatRiwayah(
            id = "abu_harith_kisai",
            titleAr = "رواية أبي الحارث عن الكسائي",
            shortLabelAr = "أبو الحارث",
            imam = QiraatImam.KISAI,
            rawiAr = "الليث بن خالد (أبو الحارث)",
            usulSummaryAr = "توسط المدود، إمالة ذوات الياء وهاء التأنيث وقفاً، وإدغام بعض الحروف المتقاربة.",
            fawazEditionSlug = null,
            mp3QuranKeywords = listOf("أبي الحارث", "ابو الحارث", "الكسائي", "kisai")
        ),
        QiraatRiwayah(
            id = "duri_kisai",
            titleAr = "رواية الدوري عن الكسائي",
            shortLabelAr = "الدوري/الكسائي",
            imam = QiraatImam.KISAI,
            rawiAr = "حفص بن عمر الدوري عن الكسائي",
            usulSummaryAr = "توسط المتصل والمنفصل، إمالة هاء التأنيث قبلها حروف فجثت زينب، وإمالة الألفات المخصوصة.",
            fawazEditionSlug = null,
            mp3QuranKeywords = listOf("الدوري عن الكسائي", "الكسائي", "kisae")
        ),
        QiraatRiwayah(
            id = "abu_jafar",
            titleAr = "قراءة أبي جعفر المدني (ابن وردان وابن جماز)",
            shortLabelAr = "أبو جعفر",
            imam = QiraatImam.ABU_JAFAR,
            rawiAr = "عيسى بن وردان وسليمان بن جماز",
            usulSummaryAr = "إبدال الهمز الساكن، صلة ميم الجمع مطلقاً، إخفاء النون عند الخاء والغين، وقصر المنفصل.",
            fawazEditionSlug = null,
            mp3QuranKeywords = listOf("أبو جعفر", "ابي جعفر", "ابن وردان", "ابن جماز", "jafar")
        ),
        QiraatRiwayah(
            id = "yaqub",
            titleAr = "قراءة يعقوب الحضرمي (رويس وروح)",
            shortLabelAr = "يعقوب",
            imam = QiraatImam.YAQUB,
            rawiAr = "رويس (محمد المتوكل) وروح بن عبد المؤمن",
            usulSummaryAr = "إسكان ميم الجمع والوقف بهاء السكت في المشدد والمرفوع المتصل، قصر المنفصل، وإمالات لطيفة في رواية رويس.",
            fawazEditionSlug = null,
            mp3QuranKeywords = listOf("يعقوب", "رويس", "روح", "yaqub", "ruways")
        ),
        QiraatRiwayah(
            id = "khalaf_ashir",
            titleAr = "قراءة خلف العاشر (إسحاق وإدريس)",
            shortLabelAr = "خلف العاشر",
            imam = QiraatImam.KHALAF_ASHIR,
            rawiAr = "إسحاق الوراق وإدريس الحداد",
            usulSummaryAr = "قراءة مستقلة توافق حمزة والكسائي في كثير من الأصول مع ترك السكت على الهمز وإظهار اللام عند الذال.",
            fawazEditionSlug = null,
            mp3QuranKeywords = listOf("خلف العاشر", "العاشر", "إسحاق", "إدريس")
        )
    )

    val builtInMuallimTeachers: List<MuallimTeacherAudio> = listOf(
        // 1. Hafs an Asim (Ayah-by-Ayah Teaching Editions - All 114 Surahs)
        MuallimTeacherAudio(
            id = "husary_muallim",
            nameAr = "الشيخ محمود خليل الحصري (المصحف المعلم)",
            styleAr = "المصحف المعلم الشهير • آية بآية مع سكتة ترديد",
            riwayahId = "hafs",
            isAyahByAyah = true,
            everyAyahFolderUrl = "https://everyayah.com/data/Husary_Muallim_128kbps"
        ),
        MuallimTeacherAudio(
            id = "tunaiji_muallim",
            nameAr = "الشيخ خليفة الطنيجي (المصحف المعلم)",
            styleAr = "المصحف المعلم التعليمي • آية بآية",
            riwayahId = "hafs",
            isAyahByAyah = true,
            everyAyahFolderUrl = "https://everyayah.com/data/Khalefa_Al_Tunaiji_64kbps"
        ),
        MuallimTeacherAudio(
            id = "minshawy_muallim",
            nameAr = "الشيخ محمد صديق المنشاوي (المرتل التعليمي)",
            styleAr = "ترتيل تعليمي خاشع • آية بآية",
            riwayahId = "hafs",
            isAyahByAyah = true,
            everyAyahFolderUrl = "https://everyayah.com/data/Minshawy_Murattal_128kbps"
        ),
        MuallimTeacherAudio(
            id = "minshawy_mujawwad",
            nameAr = "الشيخ محمد صديق المنشاوي (المجود)",
            styleAr = "تلاوة مجودة للتدبر والمقامات • آية بآية",
            riwayahId = "hafs",
            isAyahByAyah = true,
            everyAyahFolderUrl = "https://everyayah.com/data/Minshawy_Mujawwad_192kbps"
        ),
        MuallimTeacherAudio(
            id = "alafasy_muallim",
            nameAr = "الشيخ مشاري راشد العفاسي (آية بآية)",
            styleAr = "نطق متقن واضح للمراجعة والحفظ",
            riwayahId = "hafs",
            isAyahByAyah = true,
            everyAyahFolderUrl = "https://everyayah.com/data/Alafasy_128kbps"
        ),
        MuallimTeacherAudio(
            id = "basfar_muallim",
            nameAr = "الشيخ عبد الله بصفر (آية بآية)",
            styleAr = "ترتيل منضبط للمتعلمين",
            riwayahId = "hafs",
            isAyahByAyah = true,
            everyAyahFolderUrl = "https://everyayah.com/data/Abdullah_Basfar_192kbps"
        ),

        // 2. Warsh an Nafi (Ayah-by-Ayah + Full Surahs - All 114 Surahs)
        MuallimTeacherAudio(
            id = "warsh_abdulbasit",
            nameAr = "الشيخ عبد الباسط عبد الصمد (ورش عن نافع)",
            styleAr = "ورش عن نافع • تعليم آية بآية",
            riwayahId = "warsh",
            isAyahByAyah = true,
            everyAyahFolderUrl = "https://everyayah.com/data/warsh/warsh_Abdul_Basit_128kbps"
        ),
        MuallimTeacherAudio(
            id = "warsh_dosary",
            nameAr = "الشيخ إبراهيم الدوسري (ورش عن نافع)",
            styleAr = "ورش عن نافع • آية بآية متقن",
            riwayahId = "warsh",
            isAyahByAyah = true,
            everyAyahFolderUrl = "https://everyayah.com/data/warsh/warsh_ibrahim_aldosary_128kbps"
        ),
        MuallimTeacherAudio(
            id = "warsh_yassin",
            nameAr = "الشيخ ياسين الجزائري (ورش عن نافع)",
            styleAr = "ورش عن نافع • آية بآية بتجويد مغاربي",
            riwayahId = "warsh",
            isAyahByAyah = true,
            everyAyahFolderUrl = "https://everyayah.com/data/warsh/warsh_yassin_al_jazaery_64kbps"
        ),
        MuallimTeacherAudio(
            id = "warsh_husary",
            nameAr = "الشيخ محمود خليل الحصري (ورش عن نافع)",
            styleAr = "رواية ورش عن نافع • السورة كاملة (١١٤ سورة)",
            riwayahId = "warsh",
            isAyahByAyah = false,
            surahServerUrl = "https://cdn.mp3quran.net/audio/mahmoud-husary/r3"
        ),

        // 3. Qalun an Nafi (All 114 Surahs - Verified CDN)
        MuallimTeacherAudio(
            id = "qalun_husary",
            nameAr = "الشيخ محمود خليل الحصري (قالون عن نافع)",
            styleAr = "رواية قالون عن نافع • السورة كاملة (١١٤ سورة)",
            riwayahId = "qalun",
            isAyahByAyah = false,
            surahServerUrl = "https://cdn.mp3quran.net/audio/mahmoud-husary/r5"
        ),
        MuallimTeacherAudio(
            id = "qalun_hudhaifi",
            nameAr = "الشيخ علي بن عبد الرحمن الحذيفي (قالون)",
            styleAr = "رواية قالون عن نافع • السورة كاملة (١١٤ سورة)",
            riwayahId = "qalun",
            isAyahByAyah = false,
            surahServerUrl = "https://cdn.mp3quran.net/audio/ali-hudhaifi/r2"
        ),
        MuallimTeacherAudio(
            id = "qalun_tarabulsi",
            nameAr = "الشيخ أحمد الطرابلسي (قالون عن نافع)",
            styleAr = "رواية قالون عن نافع • السورة كاملة (١١٤ سورة)",
            riwayahId = "qalun",
            isAyahByAyah = false,
            surahServerUrl = "https://cdn.mp3quran.net/audio/ahmad-tarabulsi/r1"
        ),

        // 4. Shubah an Asim (All 114 Surahs - Verified CDN, replaced old 404 server16)
        MuallimTeacherAudio(
            id = "shubah_hudhaifi",
            nameAr = "الشيخ علي بن عبد الرحمن الحذيفي (شعبة عن عاصم)",
            styleAr = "رواية شعبة عن عاصم • السورة كاملة (١١٤ سورة)",
            riwayahId = "shubah",
            isAyahByAyah = false,
            surahServerUrl = "https://cdn.mp3quran.net/audio/ali-hudhaifi/r3"
        ),
        MuallimTeacherAudio(
            id = "shubah_deeban",
            nameAr = "الشيخ أحمد ديبان (شعبة عن عاصم)",
            styleAr = "رواية شعبة عن عاصم • السورة كاملة (١١٤ سورة)",
            riwayahId = "shubah",
            isAyahByAyah = false,
            surahServerUrl = "https://cdn.mp3quran.net/audio/ahmad-deeban/r2"
        ),
        MuallimTeacherAudio(
            id = "shubah_abdulhakam",
            nameAr = "الشيخ صابر عبد الحكم (شعبة عن عاصم)",
            styleAr = "رواية شعبة عن عاصم • السورة كاملة (١١٤ سورة)",
            riwayahId = "shubah",
            isAyahByAyah = false,
            surahServerUrl = "https://cdn.mp3quran.net/audio/saber-abdulhakam/r7"
        ),

        // 5. Ad-Duri an Abi Amr (All 114 Surahs - Verified CDN)
        MuallimTeacherAudio(
            id = "duri_husary",
            nameAr = "الشيخ محمود خليل الحصري (الدوري عن أبي عمرو)",
            styleAr = "رواية الدوري عن أبي عمرو • السورة كاملة (١١٤ سورة)",
            riwayahId = "duri_abu_amr",
            isAyahByAyah = false,
            surahServerUrl = "https://cdn.mp3quran.net/audio/mahmoud-husary/r4"
        ),
        MuallimTeacherAudio(
            id = "duri_noreen",
            nameAr = "الشيخ نورين محمد صديق (الدوري عن أبي عمرو)",
            styleAr = "رواية الدوري عن أبي عمرو • السورة كاملة (١١٤ سورة)",
            riwayahId = "duri_abu_amr",
            isAyahByAyah = false,
            surahServerUrl = "https://cdn.mp3quran.net/audio/noreen-siddiq/r1"
        ),

        // 6. As-Susi an Abi Amr (All 114 Surahs - Verified CDN)
        MuallimTeacherAudio(
            id = "susi_sufi",
            nameAr = "الشيخ عبد الرشيد صوفي (السوسي عن أبي عمرو)",
            styleAr = "رواية السوسي عن أبي عمرو • السورة كاملة (١١٤ سورة)",
            riwayahId = "susi",
            isAyahByAyah = false,
            surahServerUrl = "https://cdn.mp3quran.net/audio/abdulrasheed-sufi/r2"
        ),

        // 7 & 8. Bazzi & Qunbul an Ibn Kathir (All 114 Surahs - Verified CDN)
        MuallimTeacherAudio(
            id = "bazzi_deeban",
            nameAr = "الشيخ أحمد ديبان (البزي عن ابن كثير)",
            styleAr = "رواية البزي عن ابن كثير • السورة كاملة (١١٤ سورة)",
            riwayahId = "bazzi_ibn_kathir",
            isAyahByAyah = false,
            surahServerUrl = "https://cdn.mp3quran.net/audio/ahmad-deeban/r4"
        ),
        MuallimTeacherAudio(
            id = "bazzi_kameny",
            nameAr = "الشيخ عكاشة كميني (البزي عن ابن كثير)",
            styleAr = "رواية البزي عن ابن كثير • السورة كاملة (١١٤ سورة)",
            riwayahId = "bazzi_ibn_kathir",
            isAyahByAyah = false,
            surahServerUrl = "https://cdn.mp3quran.net/audio/okasha-kameny/r2"
        ),
        MuallimTeacherAudio(
            id = "qunbul_deeban",
            nameAr = "الشيخ أحمد ديبان (قنبل عن ابن كثير)",
            styleAr = "رواية قنبل عن ابن كثير • السورة كاملة (١١٤ سورة)",
            riwayahId = "qunbul_ibn_kathir",
            isAyahByAyah = false,
            surahServerUrl = "https://cdn.mp3quran.net/audio/ahmad-deeban/r3"
        ),
        MuallimTeacherAudio(
            id = "qunbul_abdullah",
            nameAr = "الشيخ محمد عبد الحكيم العبد الله (البزي وقنبل)",
            styleAr = "قنبل عن ابن كثير • السورة كاملة (١١٤ سورة)",
            riwayahId = "qunbul_ibn_kathir",
            isAyahByAyah = false,
            surahServerUrl = "https://cdn.mp3quran.net/audio/muhammad-abdullah/r1"
        ),

        // 9. Hisham an Ibn Amir (27 verified surahs)
        MuallimTeacherAudio(
            id = "hisham_deeban",
            nameAr = "الشيخ أحمد ديبان (هشام عن ابن عامر)",
            styleAr = "رواية هشام عن ابن عامر • ٢٧ سورة مسجلة",
            riwayahId = "hisham_ibn_amir",
            isAyahByAyah = false,
            surahServerUrl = "https://cdn.mp3quran.net/audio/ahmad-deeban/r12",
            supportedSurahs = setOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 13, 85, 90, 92, 93, 94, 95, 99, 100, 101, 103, 105, 107, 108, 110, 112, 113, 114)
        ),

        // 10. Ibn Dhakwan an Ibn Amir (All 114 Surahs - Verified CDN)
        MuallimTeacherAudio(
            id = "ibn_dhakwan_saltani",
            nameAr = "الشيخ مفتاح السلطني (ابن ذكوان عن ابن عامر)",
            styleAr = "رواية ابن ذكوان عن ابن عامر • السورة كاملة (١١٤ سورة)",
            riwayahId = "ibn_dhakwan",
            isAyahByAyah = false,
            surahServerUrl = "https://cdn.mp3quran.net/audio/muftah-saltani/r5"
        ),

        // 11. Khalaf an Hamzah (All 114 Surahs - Verified CDN)
        MuallimTeacherAudio(
            id = "khalaf_sufi",
            nameAr = "الشيخ عبد الرشيد صوفي (خلف عن حمزة)",
            styleAr = "رواية خلف عن حمزة • السورة كاملة (١١٤ سورة)",
            riwayahId = "khalaf_hamzah",
            isAyahByAyah = false,
            surahServerUrl = "https://cdn.mp3quran.net/audio/abdulrasheed-sufi/r1"
        ),

        // 12. Khallad an Hamzah (Surahs 51..114 - Verified Archive)
        MuallimTeacherAudio(
            id = "khallad_maasarawi",
            nameAr = "الشيخ أحمد عيسى المعصراوي (خلاد عن حمزة)",
            styleAr = "رواية خلاد عن حمزة • من الذاريات إلى الناس (٦٤ سورة)",
            riwayahId = "khallad_hamzah",
            isAyahByAyah = false,
            surahServerUrl = "https://archive.org/download/a7mad_____3esa-alma3srawy-----mp3------quran---by---reeding-of--khallad--an--h",
            supportedSurahs = (51..114).toSet()
        ),

        // 13. Abu Al-Harith an Al-Kisai (All 114 Surahs - Verified Archive)
        MuallimTeacherAudio(
            id = "abu_harith_radwan",
            nameAr = "الشيخ هاني رضوان (أبو الحارث عن الكسائي)",
            styleAr = "رواية أبي الحارث عن الكسائي • السورة كاملة (١١٤ سورة)",
            riwayahId = "abu_harith_kisai",
            isAyahByAyah = false,
            surahServerUrl = "https://archive.org/download/zvzv250625vvvv",
            customSurahUrls = abuHarithArchiveFiles
        ),

        // 14. Ad-Duri an Al-Kisai (All 114 Surahs - Verified CDN, replaced old 404 server16)
        MuallimTeacherAudio(
            id = "kisai_saltani",
            nameAr = "الشيخ مفتاح السلطني (الدوري عن الكسائي)",
            styleAr = "رواية الدوري عن الكسائي • السورة كاملة (١١٤ سورة)",
            riwayahId = "duri_kisai",
            isAyahByAyah = false,
            surahServerUrl = "https://cdn.mp3quran.net/audio/muftah-saltani/r2"
        ),
        MuallimTeacherAudio(
            id = "kisai_sheimy",
            nameAr = "الشيخ محمود الشيمي (الدوري عن الكسائي)",
            styleAr = "رواية الدوري عن الكسائي • السورة كاملة (١١٤ سورة)",
            riwayahId = "duri_kisai",
            isAyahByAyah = false,
            surahServerUrl = "https://cdn.mp3quran.net/audio/mahmoud-sheimy/r1"
        ),

        // 15. Abu Jafar Al-Madani (11 verified surahs)
        MuallimTeacherAudio(
            id = "abu_jafar_deeban",
            nameAr = "الشيخ أحمد ديبان (ابن جماز عن أبي جعفر)",
            styleAr = "قراءة أبي جعفر المدني • ١١ سورة مسجلة",
            riwayahId = "abu_jafar",
            isAyahByAyah = false,
            surahServerUrl = "https://cdn.mp3quran.net/audio/ahmad-deeban/r13",
            supportedSurahs = setOf(1, 93, 100, 102, 103, 109, 110, 111, 112, 113, 114)
        ),

        // 16. Yaqub Al-Hadrami (All 114 Surahs - Verified CDN)
        MuallimTeacherAudio(
            id = "yaqub_mazrouei",
            nameAr = "الشيخ ياسر المزروعي (يعقوب الحضرمي: رويس وروح)",
            styleAr = "قراءة يعقوب الحضرمي • السورة كاملة (١١٤ سورة)",
            riwayahId = "yaqub",
            isAyahByAyah = false,
            surahServerUrl = "https://cdn.mp3quran.net/audio/yasser-mazrouei/r1"
        ),

        // 17. Khalaf Al-Ashir (Ishaq Al-Warraq an Khalaf Al-Ashir - 36 surahs Juz Amma verified Archive)
        MuallimTeacherAudio(
            id = "khalaf_ashir_mustafa",
            nameAr = "الشيخ مصطفى حسين (إسحاق الوراق عن خلف العاشر)",
            styleAr = "قراءة خلف العاشر • ٣٦ سورة (جزء عم عدا التكوير)",
            riwayahId = "khalaf_ashir",
            isAyahByAyah = false,
            surahServerUrl = "https://archive.org/download/rabieaaa2042_gmail_078245724572472457",
            supportedSurahs = (78..114).toSet() - 81
        )
    )

    fun findRiwayah(id: String): QiraatRiwayah =
        riwayat.firstOrNull { it.id == id } ?: riwayat.first()

    fun teachersForRiwayah(
        riwayahId: String,
        dynamicTeachers: List<MuallimTeacherAudio> = emptyList(),
        surahNumber: Int? = null
    ): List<MuallimTeacherAudio> {
        val merged = (builtInMuallimTeachers + dynamicTeachers)
            .filter { it.riwayahId == riwayahId }
            .distinctBy { it.surahServerUrl?.trimEnd('/') ?: it.everyAyahFolderUrl?.trimEnd('/') ?: it.id }
            .sortedWith(
                compareByDescending<MuallimTeacherAudio> { surahNumber != null && it.supportsSurah(surahNumber) }
                    .thenByDescending { it.isAyahByAyah }
                    .thenByDescending { it.supportedSurahs.size }
                    .thenBy { it.isFromLiveApi }
            )
        return merged.ifEmpty {
            listOf(builtInMuallimTeachers.first())
        }
    }

    fun matchRiwayahIdsForMoshafName(moshafName: String): List<String> {
        val n = moshafName.trim().lowercase()
        val matches = mutableListOf<String>()
        if (n.contains("شعبة") || n.contains("shuba") || n.contains("sho'bah")) matches += "shubah"
        if (n.contains("ورش") || n.contains("warsh")) matches += "warsh"
        if (n.contains("قالون") || n.contains("qalon") || n.contains("qaloon")) matches += "qalun"
        if (n.contains("السوسي") || n.contains("susi") || n.contains("assosi")) matches += "susi"
        if (n.contains("البزي") || n.contains("bazzi")) matches += "bazzi_ibn_kathir"
        if (n.contains("قنبل") || n.contains("qunbul") || n.contains("qonbol")) matches += "qunbul_ibn_kathir"
        if (n.contains("هشام") || n.contains("hisham")) matches += "hisham_ibn_amir"
        if (n.contains("ذكوان") || n.contains("dhakwan")) matches += "ibn_dhakwan"
        if (n.contains("خلاد") || n.contains("khallad")) matches += "khallad_hamzah"
        if (n.contains("العاشر") || n.contains("إسحاق") || n.contains("إدريس")) matches += "khalaf_ashir"
        if (n.contains("خلف") && n.contains("حمزة")) matches += "khalaf_hamzah"
        if (n.contains("أبي الحارث") || n.contains("ابو الحارث")) matches += "abu_harith_kisai"
        if (n.contains("الكسائي") || n.contains("kisa")) matches += "duri_kisai"
        if ((n.contains("الدوري") || n.contains("dori") || n.contains("aldori")) && !n.contains("الكسائي") && !n.contains("kisa")) {
            matches += "duri_abu_amr"
        }
        if (n.contains("أبو جعفر") || n.contains("ابي جعفر") || n.contains("وردان") || n.contains("جماز")) matches += "abu_jafar"
        if (n.contains("يعقوب") || n.contains("رويس") || n.contains("روح")) matches += "yaqub"
        if (n.contains("حفص") || n.contains("hafs") || n.contains("المعلم")) matches += "hafs"
        return matches.distinct()
    }

    fun matchRiwayahIdForMoshafName(moshafName: String): String? =
        matchRiwayahIdsForMoshafName(moshafName).firstOrNull()
}
