package com.example.data.model

data class SurahInfo(
    val number: Int,
    val nameAr: String,
    val versesCount: Int,
    val startPage: Int,
    val juzNumber: Int,
    val isMakki: Boolean
) {
    val revelationLabelAr: String get() = if (isMakki) "مكية" else "مدنية"
}

data class QuranReciter(
    val id: String,
    val nameAr: String,
    val styleAr: String,
    val countryOrMosqueAr: String,
    val baseAudioUrl: String,
    val isNewReciter: Boolean = true,
    val supportedSurahs: Set<Int> = emptySet(),
    val isFromLiveApi: Boolean = false
) {
    fun supportsSurah(surahNumber: Int): Boolean =
        supportedSurahs.isEmpty() || surahNumber in supportedSurahs

    fun buildSurahUrl(surahNumber: Int): String {
        val padded = surahNumber.coerceIn(1, 114).toString().padStart(3, '0')
        return "${baseAudioUrl.trimEnd('/')}/$padded.mp3"
    }
}

object QuranCatalog {
    const val TOTAL_MUSHAF_PAGES = 604

    val juzStartPages: List<Int> = listOf(
        1, 22, 42, 62, 82, 102, 121, 142, 162, 182,
        201, 222, 242, 262, 282, 302, 322, 342, 362, 382,
        402, 422, 442, 462, 482, 502, 522, 542, 562, 582
    )

    val surahs: List<SurahInfo> = listOf(
        SurahInfo(1, "الفاتحة", 7, 1, 1, true),
        SurahInfo(2, "البقرة", 286, 2, 1, false),
        SurahInfo(3, "آل عمران", 200, 50, 3, false),
        SurahInfo(4, "النساء", 176, 77, 4, false),
        SurahInfo(5, "المائدة", 120, 106, 6, false),
        SurahInfo(6, "الأنعام", 165, 128, 7, true),
        SurahInfo(7, "الأعراف", 206, 151, 8, true),
        SurahInfo(8, "الأنفال", 75, 177, 9, false),
        SurahInfo(9, "التوبة", 129, 187, 10, false),
        SurahInfo(10, "يونس", 109, 208, 11, true),
        SurahInfo(11, "هود", 123, 221, 11, true),
        SurahInfo(12, "يوسف", 111, 235, 12, true),
        SurahInfo(13, "الرعد", 43, 249, 13, false),
        SurahInfo(14, "إبراهيم", 52, 255, 13, true),
        SurahInfo(15, "الحجر", 99, 262, 14, true),
        SurahInfo(16, "النحل", 128, 267, 14, true),
        SurahInfo(17, "الإسراء", 111, 282, 15, true),
        SurahInfo(18, "الكهف", 110, 293, 15, true),
        SurahInfo(19, "مريم", 98, 305, 16, true),
        SurahInfo(20, "طه", 135, 312, 16, true),
        SurahInfo(21, "الأنبياء", 112, 322, 17, true),
        SurahInfo(22, "الحج", 78, 332, 17, false),
        SurahInfo(23, "المؤمنون", 118, 342, 18, true),
        SurahInfo(24, "النور", 64, 350, 18, false),
        SurahInfo(25, "الفرقان", 77, 359, 18, true),
        SurahInfo(26, "الشعراء", 227, 367, 19, true),
        SurahInfo(27, "النمل", 93, 377, 19, true),
        SurahInfo(28, "القصص", 88, 385, 20, true),
        SurahInfo(29, "العنكبوت", 69, 396, 20, true),
        SurahInfo(30, "الروم", 60, 404, 21, true),
        SurahInfo(31, "لقمان", 34, 411, 21, true),
        SurahInfo(32, "السجدة", 30, 415, 21, true),
        SurahInfo(33, "الأحزاب", 73, 418, 21, false),
        SurahInfo(34, "سبأ", 54, 428, 22, true),
        SurahInfo(35, "فاطر", 45, 434, 22, true),
        SurahInfo(36, "يس", 83, 440, 22, true),
        SurahInfo(37, "الصافات", 182, 446, 23, true),
        SurahInfo(38, "ص", 88, 453, 23, true),
        SurahInfo(39, "الزمر", 75, 458, 23, true),
        SurahInfo(40, "غافر", 85, 467, 24, true),
        SurahInfo(41, "فصلت", 54, 477, 24, true),
        SurahInfo(42, "الشورى", 53, 483, 25, true),
        SurahInfo(43, "الزخرف", 89, 489, 25, true),
        SurahInfo(44, "الدخان", 59, 496, 25, true),
        SurahInfo(45, "الجاثية", 37, 499, 25, true),
        SurahInfo(46, "الأحقاف", 35, 502, 26, true),
        SurahInfo(47, "محمد", 38, 507, 26, false),
        SurahInfo(48, "الفتح", 29, 511, 26, false),
        SurahInfo(49, "الحجرات", 18, 515, 26, false),
        SurahInfo(50, "ق", 45, 518, 26, true),
        SurahInfo(51, "الذاريات", 60, 520, 26, true),
        SurahInfo(52, "الطور", 49, 523, 27, true),
        SurahInfo(53, "النجم", 62, 526, 27, true),
        SurahInfo(54, "القمر", 55, 528, 27, true),
        SurahInfo(55, "الرحمن", 78, 531, 27, false),
        SurahInfo(56, "الواقعة", 96, 534, 27, true),
        SurahInfo(57, "الحديد", 29, 537, 27, false),
        SurahInfo(58, "المجادلة", 22, 542, 28, false),
        SurahInfo(59, "الحشر", 24, 545, 28, false),
        SurahInfo(60, "الممتحنة", 13, 549, 28, false),
        SurahInfo(61, "الصف", 14, 551, 28, false),
        SurahInfo(62, "الجمعة", 11, 553, 28, false),
        SurahInfo(63, "المنافقون", 11, 554, 28, false),
        SurahInfo(64, "التغابن", 18, 556, 28, false),
        SurahInfo(65, "الطلاق", 12, 558, 28, false),
        SurahInfo(66, "التحريم", 12, 560, 28, false),
        SurahInfo(67, "الملك", 30, 562, 29, true),
        SurahInfo(68, "القلم", 52, 564, 29, true),
        SurahInfo(69, "الحاقة", 52, 566, 29, true),
        SurahInfo(70, "المعارج", 44, 568, 29, true),
        SurahInfo(71, "نوح", 28, 570, 29, true),
        SurahInfo(72, "الجن", 28, 572, 29, true),
        SurahInfo(73, "المزمل", 20, 574, 29, true),
        SurahInfo(74, "المدثر", 56, 575, 29, true),
        SurahInfo(75, "القيامة", 40, 577, 29, true),
        SurahInfo(76, "الإنسان", 31, 578, 29, false),
        SurahInfo(77, "المرسلات", 50, 580, 29, true),
        SurahInfo(78, "النبأ", 40, 582, 30, true),
        SurahInfo(79, "النازعات", 46, 583, 30, true),
        SurahInfo(80, "عبس", 42, 585, 30, true),
        SurahInfo(81, "التكوير", 29, 586, 30, true),
        SurahInfo(82, "الانفطار", 19, 587, 30, true),
        SurahInfo(83, "المطففين", 36, 587, 30, true),
        SurahInfo(84, "الانشقاق", 25, 589, 30, true),
        SurahInfo(85, "البروج", 22, 590, 30, true),
        SurahInfo(86, "الطارق", 17, 591, 30, true),
        SurahInfo(87, "الأعلى", 19, 591, 30, true),
        SurahInfo(88, "الغاشية", 26, 592, 30, true),
        SurahInfo(89, "الفجر", 30, 593, 30, true),
        SurahInfo(90, "البلد", 20, 594, 30, true),
        SurahInfo(91, "الشمس", 15, 595, 30, true),
        SurahInfo(92, "الليل", 21, 595, 30, true),
        SurahInfo(93, "الضحى", 11, 596, 30, true),
        SurahInfo(94, "الشرح", 8, 596, 30, true),
        SurahInfo(95, "التين", 8, 597, 30, true),
        SurahInfo(96, "العلق", 19, 597, 30, true),
        SurahInfo(97, "القدر", 5, 598, 30, true),
        SurahInfo(98, "البينة", 8, 598, 30, false),
        SurahInfo(99, "الزلزلة", 8, 599, 30, false),
        SurahInfo(100, "العاديات", 11, 599, 30, true),
        SurahInfo(101, "القارعة", 11, 600, 30, true),
        SurahInfo(102, "التكاثر", 8, 600, 30, true),
        SurahInfo(103, "العصر", 3, 601, 30, true),
        SurahInfo(104, "الهمزة", 9, 601, 30, true),
        SurahInfo(105, "الفيل", 5, 601, 30, true),
        SurahInfo(106, "قريش", 4, 602, 30, true),
        SurahInfo(107, "الماعون", 7, 602, 30, true),
        SurahInfo(108, "الكوثر", 3, 602, 30, true),
        SurahInfo(109, "الكافرون", 6, 603, 30, true),
        SurahInfo(110, "النصر", 3, 603, 30, false),
        SurahInfo(111, "المسد", 5, 603, 30, true),
        SurahInfo(112, "الإخلاص", 4, 604, 30, true),
        SurahInfo(113, "الفلق", 5, 604, 30, true),
        SurahInfo(114, "الناس", 6, 604, 30, true)
    )

    val reciters: List<QuranReciter> = listOf(
        // Featured New & Contemporary Reciters (kept at top for compatibility)
        QuranReciter(
            id = "raad_alkurdi",
            nameAr = "الشيخ رعد محمد الكردي",
            styleAr = "من أبرز القراء الجدد • تلاوة مؤثرة",
            countryOrMosqueAr = "المصحف المرتل • حفص عن عاصم",
            baseAudioUrl = "https://server6.mp3quran.net/kurdi",
            isNewReciter = true
        ),
        QuranReciter(
            id = "hazza_albalushi",
            nameAr = "الشيخ هزاع البلوشي",
            styleAr = "من القراء الجدد • نبرة هادئة عذبة",
            countryOrMosqueAr = "سلطنة عُمان • حفص عن عاصم",
            baseAudioUrl = "https://server11.mp3quran.net/hazza",
            isNewReciter = true
        ),
        QuranReciter(
            id = "islam_sobhi",
            nameAr = "القارئ إسلام صبحي",
            styleAr = "من القراء الشباب الجدد • أداء خاشع",
            countryOrMosqueAr = "مصر • حفص عن عاصم",
            baseAudioUrl = "https://server14.mp3quran.net/islam/Rewayat-Hafs-A-n-Assem",
            isNewReciter = true
        ),
        QuranReciter(
            id = "ahmad_alnufais",
            nameAr = "الشيخ أحمد النفيس",
            styleAr = "من القراء الجدد • تلاوة حجازية متقنة",
            countryOrMosqueAr = "الكويت • حفص عن عاصم",
            baseAudioUrl = "https://server16.mp3quran.net/nufais/Rewayat-Hafs-A-n-Assem",
            isNewReciter = true
        ),
        QuranReciter(
            id = "yasser_aldosari",
            nameAr = "الشيخ ياسر الدوسري",
            styleAr = "إمام المسجد الحرام • ترتيل مؤثر",
            countryOrMosqueAr = "مكة المكرمة",
            baseAudioUrl = "https://server11.mp3quran.net/yasser",
            isNewReciter = true
        ),
        QuranReciter(
            id = "bandar_balilah",
            nameAr = "الشيخ بندر بليلة",
            styleAr = "إمام المسجد الحرام • نبرة مكيّة",
            countryOrMosqueAr = "مكة المكرمة",
            baseAudioUrl = "https://server6.mp3quran.net/balilah",
            isNewReciter = true
        ),
        QuranReciter(
            id = "khalid_aljaleel",
            nameAr = "الشيخ خالد الجليل",
            styleAr = "أداء مجوّد ومؤثر",
            countryOrMosqueAr = "الرياض",
            baseAudioUrl = "https://server10.mp3quran.net/jleel",
            isNewReciter = true
        ),
        QuranReciter(
            id = "nasser_alqatami",
            nameAr = "الشيخ ناصر القطامي",
            styleAr = "تلاوة ندية خاشعة",
            countryOrMosqueAr = "الرياض",
            baseAudioUrl = "https://server6.mp3quran.net/qtm",
            isNewReciter = true
        ),
        QuranReciter(
            id = "idrees_abkar",
            nameAr = "الشيخ إدريس أبكر",
            styleAr = "أداء روحاني مؤثر",
            countryOrMosqueAr = "أبوظبي",
            baseAudioUrl = "https://server6.mp3quran.net/abkr",
            isNewReciter = true
        ),
        QuranReciter(
            id = "maher_almuaiqly",
            nameAr = "الشيخ ماهر المعيقلي",
            styleAr = "إمام المسجد الحرام • ترتيل مريح",
            countryOrMosqueAr = "مكة المكرمة",
            baseAudioUrl = "https://server12.mp3quran.net/maher",
            isNewReciter = true
        ),
        QuranReciter(
            id = "bader_alturki",
            nameAr = "الشيخ بدر التركي",
            styleAr = "إمام المسجد الحرام • ترتيل خاشع",
            countryOrMosqueAr = "مكة المكرمة • حفص عن عاصم",
            baseAudioUrl = "https://server10.mp3quran.net/bader/Rewayat-Hafs-A-n-Assem",
            isNewReciter = true
        ),
        QuranReciter(
            id = "abdullah_kamel",
            nameAr = "الشيخ عبد الله كامل",
            styleAr = "صوت ندي خاشع ومؤثر",
            countryOrMosqueAr = "مصر • حفص عن عاصم",
            baseAudioUrl = "https://server16.mp3quran.net/kamel/Rewayat-Hafs-A-n-Assem",
            isNewReciter = true
        ),
        QuranReciter(
            id = "hassan_saleh",
            nameAr = "الشيخ حسن صالح",
            styleAr = "تلاوة متقنة بخشوع",
            countryOrMosqueAr = "مصر • حفص عن عاصم",
            baseAudioUrl = "https://server16.mp3quran.net/h_saleh/Rewayat-Hafs-A-n-Assem",
            isNewReciter = true
        ),
        // Classic & Renowned Reciters across the Muslim World
        QuranReciter(
            id = "mishary_alafasy",
            nameAr = "الشيخ مشاري راشد العفاسي",
            styleAr = "تلاوة مرتلة واضحة",
            countryOrMosqueAr = "الكويت",
            baseAudioUrl = "https://server8.mp3quran.net/afs",
            isNewReciter = false
        ),
        QuranReciter(
            id = "fares_abbad",
            nameAr = "الشيخ فارس عباد",
            styleAr = "تلاوة عذبة متواصلة",
            countryOrMosqueAr = "اليمن",
            baseAudioUrl = "https://server8.mp3quran.net/frs_a",
            isNewReciter = false
        ),
        QuranReciter(
            id = "saad_alghamdi",
            nameAr = "الشيخ سعد الغامدي",
            styleAr = "ترتيل منضبط للمراجعة",
            countryOrMosqueAr = "المملكة العربية السعودية",
            baseAudioUrl = "https://server7.mp3quran.net/s_gmd",
            isNewReciter = false
        ),
        QuranReciter(
            id = "abdulrahman_alsudais",
            nameAr = "الشيخ عبد الرحمن السديس",
            styleAr = "إمام المسجد الحرام",
            countryOrMosqueAr = "مكة المكرمة",
            baseAudioUrl = "https://server11.mp3quran.net/sds",
            isNewReciter = false
        ),
        QuranReciter(
            id = "husary_murattal",
            nameAr = "الشيخ محمود خليل الحصري",
            styleAr = "المصحف المرتل • شيخ عموم المقارئ المصرية",
            countryOrMosqueAr = "مصر • حفص عن عاصم",
            baseAudioUrl = "https://server13.mp3quran.net/husr",
            isNewReciter = false
        ),
        QuranReciter(
            id = "husary_mujawwad",
            nameAr = "الشيخ محمود خليل الحصري (المجود)",
            styleAr = "المصحف المجود • تحقيق وتجويد متقن",
            countryOrMosqueAr = "مصر • حفص عن عاصم",
            baseAudioUrl = "https://server13.mp3quran.net/husr/Almusshaf-Al-Mojawwad",
            isNewReciter = false
        ),
        QuranReciter(
            id = "husary_warsh",
            nameAr = "الشيخ محمود خليل الحصري (ورش)",
            styleAr = "المصحف المرتل • برواية ورش عن نافع",
            countryOrMosqueAr = "مصر • ورش عن نافع",
            baseAudioUrl = "https://server13.mp3quran.net/husr/Rewayat-Warsh-A-n-Nafi",
            isNewReciter = false
        ),
        QuranReciter(
            id = "minshawi_murattal",
            nameAr = "الشيخ محمد صديق المنشاوي",
            styleAr = "المصحف المرتل • الصوت الباكي الخاشع",
            countryOrMosqueAr = "مصر • حفص عن عاصم",
            baseAudioUrl = "https://server10.mp3quran.net/minsh",
            isNewReciter = false
        ),
        QuranReciter(
            id = "minshawi_mujawwad",
            nameAr = "الشيخ محمد صديق المنشاوي (المجود)",
            styleAr = "المصحف المجود • أداء روحاني فريد",
            countryOrMosqueAr = "مصر • حفص عن عاصم",
            baseAudioUrl = "https://server10.mp3quran.net/minsh/Almusshaf-Al-Mojawwad",
            isNewReciter = false
        ),
        QuranReciter(
            id = "abdulbasit_murattal",
            nameAr = "الشيخ عبد الباسط عبد الصمد",
            styleAr = "المصحف المرتل • حنجرة ذهبية",
            countryOrMosqueAr = "مصر • حفص عن عاصم",
            baseAudioUrl = "https://server7.mp3quran.net/basit",
            isNewReciter = false
        ),
        QuranReciter(
            id = "abdulbasit_mujawwad",
            nameAr = "الشيخ عبد الباسط عبد الصمد (المجود)",
            styleAr = "المصحف المجود • تلاوة خالدة",
            countryOrMosqueAr = "مصر • حفص عن عاصم",
            baseAudioUrl = "https://server7.mp3quran.net/basit/Almusshaf-Al-Mojawwad",
            isNewReciter = false
        ),
        QuranReciter(
            id = "abdulbasit_warsh",
            nameAr = "الشيخ عبد الباسط عبد الصمد (ورش)",
            styleAr = "المصحف المرتل • برواية ورش عن نافع",
            countryOrMosqueAr = "مصر • ورش عن نافع",
            baseAudioUrl = "https://server7.mp3quran.net/basit/Rewayat-Warsh-A-n-Nafi",
            isNewReciter = false
        ),
        QuranReciter(
            id = "mahmoud_ali_albanna",
            nameAr = "الشيخ محمود علي البنا",
            styleAr = "المصحف المرتل • أداء مصري أصيل",
            countryOrMosqueAr = "مصر • حفص عن عاصم",
            baseAudioUrl = "https://server8.mp3quran.net/bna",
            isNewReciter = false
        ),
        QuranReciter(
            id = "mustafa_ismail",
            nameAr = "الشيخ مصطفى إسماعيل",
            styleAr = "المصحف المرتل • عميد دولة التلاوة",
            countryOrMosqueAr = "مصر • حفص عن عاصم",
            baseAudioUrl = "https://server8.mp3quran.net/mustafa",
            isNewReciter = false
        ),
        QuranReciter(
            id = "muhammad_altablawi",
            nameAr = "الشيخ محمد محمود الطبلاوي",
            styleAr = "نقيب قراء مصر • تلاوة مؤثرة",
            countryOrMosqueAr = "مصر • حفص عن عاصم",
            baseAudioUrl = "https://server12.mp3quran.net/tblawi",
            isNewReciter = false
        ),
        QuranReciter(
            id = "muhammad_jibreel",
            nameAr = "الشيخ محمد جبريل",
            styleAr = "ترتيل عذب خاشع",
            countryOrMosqueAr = "مصر • مسجد عمرو بن العاص",
            baseAudioUrl = "https://server8.mp3quran.net/jbrl",
            isNewReciter = false
        ),
        QuranReciter(
            id = "ahmad_naina",
            nameAr = "الشيخ أحمد نعينع",
            styleAr = "قارئ مصري متقن",
            countryOrMosqueAr = "مصر • حفص عن عاصم",
            baseAudioUrl = "https://server11.mp3quran.net/ahmad_nu",
            isNewReciter = false
        ),
        QuranReciter(
            id = "saud_alshuraim",
            nameAr = "الشيخ سعود الشريم",
            styleAr = "إمام المسجد الحرام سابقاً • ترتيل قوي متقن",
            countryOrMosqueAr = "مكة المكرمة",
            baseAudioUrl = "https://server7.mp3quran.net/shur",
            isNewReciter = false
        ),
        QuranReciter(
            id = "ali_alhudhaify",
            nameAr = "الشيخ علي بن عبد الرحمن الحذيفي",
            styleAr = "إمام المسجد النبوي • ترتيل وقور منضبط",
            countryOrMosqueAr = "المدينة المنورة",
            baseAudioUrl = "https://server9.mp3quran.net/hthfi",
            isNewReciter = false
        ),
        QuranReciter(
            id = "muhammad_ayyub",
            nameAr = "الشيخ محمد أيوب",
            styleAr = "إمام المسجد النبوي سابقاً • ترتيل حجازي خاشع",
            countryOrMosqueAr = "المدينة المنورة",
            baseAudioUrl = "https://server8.mp3quran.net/ayyub",
            isNewReciter = false
        ),
        QuranReciter(
            id = "abdullah_aljuhany",
            nameAr = "الشيخ عبد الله عواد الجهني",
            styleAr = "إمام المسجد الحرام • أداء مكي مؤثر",
            countryOrMosqueAr = "مكة المكرمة",
            baseAudioUrl = "https://server13.mp3quran.net/jhn",
            isNewReciter = false
        ),
        QuranReciter(
            id = "salah_albudair",
            nameAr = "الشيخ صلاح البدير",
            styleAr = "إمام المسجد النبوي • تلاوة خاشعة",
            countryOrMosqueAr = "المدينة المنورة",
            baseAudioUrl = "https://server6.mp3quran.net/s_bud",
            isNewReciter = false
        ),
        QuranReciter(
            id = "abdulmuhsin_alqasim",
            nameAr = "الشيخ عبد المحسن القاسم",
            styleAr = "إمام المسجد النبوي • ترتيل متزن",
            countryOrMosqueAr = "المدينة المنورة",
            baseAudioUrl = "https://server8.mp3quran.net/qasm",
            isNewReciter = false
        ),
        QuranReciter(
            id = "ali_jaber",
            nameAr = "الشيخ علي جابر",
            styleAr = "إمام المسجد الحرام سابقاً • التلاوة الحجازية الخالدة",
            countryOrMosqueAr = "مكة المكرمة",
            baseAudioUrl = "https://server11.mp3quran.net/a_jbr",
            isNewReciter = false
        ),
        QuranReciter(
            id = "abdullah_khayat",
            nameAr = "الشيخ عبد الله خياط",
            styleAr = "إمام المسجد الحرام سابقاً • ترتيل مكي عريق",
            countryOrMosqueAr = "مكة المكرمة",
            baseAudioUrl = "https://server12.mp3quran.net/kyat",
            isNewReciter = false
        ),
        QuranReciter(
            id = "abdulbari_althubaiti",
            nameAr = "الشيخ عبد الباري الثبيتي",
            styleAr = "إمام المسجد النبوي • ترتيل خاشع",
            countryOrMosqueAr = "المدينة المنورة",
            baseAudioUrl = "https://server6.mp3quran.net/thubti",
            isNewReciter = false
        ),
        QuranReciter(
            id = "salah_bukhatir",
            nameAr = "الشيخ صلاح بو خاطر",
            styleAr = "تلاوة هادئة متدبرة",
            countryOrMosqueAr = "الإمارات العربية المتحدة",
            baseAudioUrl = "https://server8.mp3quran.net/bu_khtr",
            isNewReciter = false
        ),
        QuranReciter(
            id = "ahmad_alajamy",
            nameAr = "الشيخ أحمد بن علي العجمي",
            styleAr = "أداء شجي مؤثر",
            countryOrMosqueAr = "المملكة العربية السعودية",
            baseAudioUrl = "https://server10.mp3quran.net/ajm",
            isNewReciter = false
        ),
        QuranReciter(
            id = "abubakr_alshatri",
            nameAr = "الشيخ أبو بكر الشاطري",
            styleAr = "تلاوة ندية عالية الإتقان",
            countryOrMosqueAr = "جدة",
            baseAudioUrl = "https://server11.mp3quran.net/shatri",
            isNewReciter = false
        ),
        QuranReciter(
            id = "abdullah_basfar",
            nameAr = "الشيخ عبد الله بصفر",
            styleAr = "ترتيل واضح متوازن",
            countryOrMosqueAr = "جدة",
            baseAudioUrl = "https://server6.mp3quran.net/bsfr",
            isNewReciter = false
        ),
        QuranReciter(
            id = "muhammad_almuhaisny",
            nameAr = "الشيخ محمد المحيسني",
            styleAr = "أداء خاشع مؤثر",
            countryOrMosqueAr = "الرياض",
            baseAudioUrl = "https://server11.mp3quran.net/mhsny",
            isNewReciter = false
        ),
        QuranReciter(
            id = "khalifa_altunaiji",
            nameAr = "الشيخ خليفة الطنيجي",
            styleAr = "ترتيل هادئ متقن",
            countryOrMosqueAr = "الإمارات العربية المتحدة",
            baseAudioUrl = "https://server12.mp3quran.net/tnjy",
            isNewReciter = false
        ),
        QuranReciter(
            id = "hani_alrifai",
            nameAr = "الشيخ هاني الرفاعي",
            styleAr = "أداء رقيق خاشع",
            countryOrMosqueAr = "جدة",
            baseAudioUrl = "https://server8.mp3quran.net/hani",
            isNewReciter = false
        ),
        QuranReciter(
            id = "tawfiq_alsayegh",
            nameAr = "الشيخ توفيق الصايغ",
            styleAr = "تلاوة مؤثرة خاشعة",
            countryOrMosqueAr = "جدة",
            baseAudioUrl = "https://server6.mp3quran.net/twfeeq",
            isNewReciter = false
        ),
        QuranReciter(
            id = "muhammad_alluhaidan",
            nameAr = "الشيخ محمد اللحيدان",
            styleAr = "أداء مؤثر ومجود",
            countryOrMosqueAr = "الرياض",
            baseAudioUrl = "https://server8.mp3quran.net/lhdan",
            isNewReciter = false
        ),
        QuranReciter(
            id = "abdulwadood_hanif",
            nameAr = "الشيخ عبد الودود حنيف",
            styleAr = "تلاوة عذبة متقنة",
            countryOrMosqueAr = "المدينة المنورة",
            baseAudioUrl = "https://server8.mp3quran.net/wdod",
            isNewReciter = false
        ),
        QuranReciter(
            id = "ibrahim_alakhdar",
            nameAr = "الشيخ إبراهيم الأخضر",
            styleAr = "شيخ قراء المسجد النبوي سابقاً",
            countryOrMosqueAr = "المدينة المنورة",
            baseAudioUrl = "https://server6.mp3quran.net/akdr",
            isNewReciter = false
        ),
        QuranReciter(
            id = "abdulrashid_sofi",
            nameAr = "الشيخ عبد الرشيد صوفي",
            styleAr = "قارئ عالمي جامع للقراءات",
            countryOrMosqueAr = "قطر • حفص عن عاصم",
            baseAudioUrl = "https://server16.mp3quran.net/soufi/Rewayat-Hafs-A-n-Assem",
            isNewReciter = false
        ),
        QuranReciter(
            id = "omar_alqazabri",
            nameAr = "الشيخ عمر القزابري (ورش)",
            styleAr = "إمام مسجد الحسن الثاني • برواية ورش",
            countryOrMosqueAr = "المغرب • ورش عن نافع",
            baseAudioUrl = "https://server9.mp3quran.net/qazabri",
            isNewReciter = false
        ),
        QuranReciter(
            id = "aloyoon_alkoshi",
            nameAr = "الشيخ العيون الكوشي (ورش)",
            styleAr = "أداء مغربي متقن • برواية ورش",
            countryOrMosqueAr = "المغرب • ورش عن نافع",
            baseAudioUrl = "https://server11.mp3quran.net/koshi",
            isNewReciter = false
        ),
        QuranReciter(
            id = "yassin_aljazairi",
            nameAr = "الشيخ ياسين الجزائري (ورش)",
            styleAr = "تلاوة جزائرية متقنة • برواية ورش",
            countryOrMosqueAr = "الجزائر • ورش عن نافع",
            baseAudioUrl = "https://server11.mp3quran.net/qari_yassin",
            isNewReciter = false
        ),
        QuranReciter(
            id = "abdullah_almatrood",
            nameAr = "الشيخ عبد الله المطرود",
            styleAr = "ترتيل مؤثر واضح",
            countryOrMosqueAr = "المملكة العربية السعودية",
            baseAudioUrl = "https://server8.mp3quran.net/mtrod",
            isNewReciter = false
        )
    )

    val newReciters: List<QuranReciter> get() = reciters.filter { it.isNewReciter }

    fun mergeWithLiveDirectory(liveReciters: List<QuranReciter>): List<QuranReciter> {
        if (liveReciters.isEmpty()) return reciters
        val seenUrls = HashSet<String>(reciters.size + liveReciters.size)
        val seenIds = HashSet<String>(reciters.size + liveReciters.size)
        val merged = ArrayList<QuranReciter>(reciters.size + liveReciters.size)

        reciters.forEach { item ->
            val key = item.baseAudioUrl.trimEnd('/').lowercase()
            if (seenIds.add(item.id)) {
                seenUrls.add(key)
                merged.add(item)
            }
        }
        liveReciters.forEach { item ->
            val key = item.baseAudioUrl.trimEnd('/').lowercase()
            if (key.isNotEmpty() && seenUrls.add(key) && seenIds.add(item.id)) {
                merged.add(item)
            }
        }
        return merged
    }

    fun findSurah(surahNumber: Int): SurahInfo =
        surahs.firstOrNull { it.number == surahNumber } ?: surahs.first()

    fun findSurahForPage(page: Int): SurahInfo {
        val safePage = page.coerceIn(1, TOTAL_MUSHAF_PAGES)
        return surahs.lastOrNull { it.startPage <= safePage } ?: surahs.first()
    }

    fun findJuzForPage(page: Int): Int {
        val safePage = page.coerceIn(1, TOTAL_MUSHAF_PAGES)
        val idx = juzStartPages.indexOfLast { it <= safePage }
        return if (idx >= 0) idx + 1 else 1
    }

    fun pageRangeForJuz(juz: Int): IntRange {
        val safeJuz = juz.coerceIn(1, 30)
        val start = juzStartPages[safeJuz - 1]
        val end = if (safeJuz < 30) {
            (juzStartPages[safeJuz] - 1).coerceAtLeast(start)
        } else {
            TOTAL_MUSHAF_PAGES
        }
        return start..end
    }

    fun pageRangeForSurah(surahNumber: Int): IntRange {
        val idx = surahs.indexOfFirst { it.number == surahNumber }.coerceAtLeast(0)
        val start = surahs[idx].startPage
        val nextStart = surahs.getOrNull(idx + 1)?.startPage
        val end = if (nextStart != null) {
            (nextStart - 1).coerceAtLeast(start)
        } else {
            TOTAL_MUSHAF_PAGES
        }
        return start..end
    }

    fun findReciter(id: String, extraCatalog: List<QuranReciter> = emptyList()): QuranReciter =
        extraCatalog.firstOrNull { it.id == id }
            ?: reciters.firstOrNull { it.id == id }
            ?: reciters.first()
}
