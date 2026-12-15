package com.example.data.model

data class IslamicQuizQuestion(
    val id: String = "",
    val promptAr: String,
    val optionsAr: List<String>,
    val correctIndex: Int,
    val explanationAr: String,
    val categoryAr: String = "معلومات إسلامية",
    val isOnlineSynced: Boolean = false
)

data class DailyQuizPack(
    val dateKey: String,
    val batchIndex: Int = 0,
    val syncedFromInternet: Boolean = false,
    val lastSyncMillis: Long = 0L,
    val hijriDateLabelAr: String = "",
    val sourceSummaryAr: String = "بنك الأسئلة اليومي والقرآن الكريم",
    val questions: List<IslamicQuizQuestion> = emptyList()
)

data class DailyQuizUiState(
    val dateKey: String = "",
    val batchIndex: Int = 0,
    val syncedFromInternet: Boolean = false,
    val lastSyncMillis: Long = 0L,
    val hijriDateLabelAr: String = "",
    val sourceSummaryAr: String = "بنك الأسئلة اليومي",
    val isRefreshing: Boolean = false,
    val statusMessageAr: String? = null,
    val questions: List<IslamicQuizQuestion> = IslamicQuizBank.curatedQuestions.take(8)
)

object IslamicQuizBank {

    val curatedQuestions: List<IslamicQuizQuestion> = listOf(
        // أحكام الصلاة (10)
        IslamicQuizQuestion(
            id = "prayer_01",
            promptAr = "ما أول عمل يُسأل عنه العبد يوم القيامة كما صح عن النبي ﷺ؟",
            optionsAr = listOf("الصلاة", "الصدقة", "الحج", "الصيام"),
            correctIndex = 0,
            explanationAr = "قال النبي ﷺ: «أول ما يُحاسب به العبد يوم القيامة الصلاة، فإن صلحت صلح سائر عمله».",
            categoryAr = "أحكام الصلاة"
        ),
        IslamicQuizQuestion(
            id = "prayer_02",
            promptAr = "كم عدد الصلوات المفروضة على المسلم في اليوم والليلة؟",
            optionsAr = listOf("3 صلوات", "5 صلوات", "6 صلوات", "7 صلوات"),
            correctIndex = 1,
            explanationAr = "الصلوات المفروضة خمس صلوات: الفجر والظهر والعصر والمغرب والعشاء.",
            categoryAr = "أحكام الصلاة"
        ),
        IslamicQuizQuestion(
            id = "prayer_03",
            promptAr = "ما الصيغة المشروعة زائدةً في أذان الفجر دون سائر الصلوات؟",
            optionsAr = listOf("حي على الفلاح", "الصلاة خير من النوم", "قد قامت الصلاة", "الله أكبر"),
            correctIndex = 1,
            explanationAr = "يُشرع التثويب في أذان الفجر بقول المؤذن: «الصلاة خير من النوم» مرتين بعد حي على الفلاح.",
            categoryAr = "أحكام الصلاة"
        ),
        IslamicQuizQuestion(
            id = "prayer_04",
            promptAr = "ما عدد ركعات صلاة المغرب؟",
            optionsAr = listOf("ركعتان", "ثلاث ركعات", "أربع ركعات", "خمس ركعات"),
            correctIndex = 1,
            explanationAr = "صلاة المغرب ثلاث ركعات: ركعتان جهريتان وثالثة سرية.",
            categoryAr = "أحكام الصلاة"
        ),
        IslamicQuizQuestion(
            id = "prayer_05",
            promptAr = "ما السورة التي لا تصح الصلاة إلا بقراءتها في كل ركعة؟",
            optionsAr = listOf("سورة الإخلاص", "سورة الفاتحة", "سورة البقرة", "سورة الكوثر"),
            correctIndex = 1,
            explanationAr = "قال النبي ﷺ: «لا صلاة لمن لم يقرأ بفاتحة الكتاب» (متفق عليه).",
            categoryAr = "أحكام الصلاة"
        ),
        IslamicQuizQuestion(
            id = "prayer_06",
            promptAr = "ما الركن الذي يُقال فيه: «سبحان ربي الأعلى» في الصلاة؟",
            optionsAr = listOf("الركوع", "السجود", "الاعتدال من الركوع", "التشهد"),
            correctIndex = 1,
            explanationAr = "يُقال في السجود «سبحان ربي الأعلى»، بينما يُقال في الركوع «سبحان ربي العظيم».",
            categoryAr = "أحكام الصلاة"
        ),
        IslamicQuizQuestion(
            id = "prayer_07",
            promptAr = "ما الاسم الشرعي للركعتين اللتين تُصليان بعد دخول وقت الفجر وقبل الفريضة؟",
            optionsAr = listOf("صلاة الضحى", "سنة الفجر القبلية", "صلاة الشروق", "صلاة الاستخارة"),
            correctIndex = 1,
            explanationAr = "قال النبي ﷺ عن سنة الفجر: «ركعتا الفجر خير من الدنيا وما فيها» (رواه مسلم).",
            categoryAr = "أحكام الصلاة"
        ),
        IslamicQuizQuestion(
            id = "prayer_08",
            promptAr = "ما الصلاة التي تُعرف في القرآن الكريم بالصلاة الوسطى في أرجح أقوال العلماء؟",
            optionsAr = listOf("صلاة المغرب", "صلاة العصر", "صلاة الظهر", "صلاة العشاء"),
            correctIndex = 1,
            explanationAr = "ثبت في الحديث الصحيح عن النبي ﷺ يوم الأحزاب أن الصلاة الوسطى هي صلاة العصر.",
            categoryAr = "أحكام الصلاة"
        ),
        IslamicQuizQuestion(
            id = "prayer_09",
            promptAr = "كم عدد تكبيرات الركعة الأولى في صلاة العيدين بعد تكبيرة الإحرام عند الجمهور؟",
            optionsAr = listOf("ثلاث تكبيرات", "خمس تكبيرات", "سبع تكبيرات", "تسع تكبيرات"),
            correctIndex = 2,
            explanationAr = "يكبّر في الركعة الأولى من صلاة العيد سبع تكبيرات سوى تكبيرة الإحرام عند الشافعية والحنابلة، أو سبعاً بها عند المالكية.",
            categoryAr = "أحكام الصلاة"
        ),
        IslamicQuizQuestion(
            id = "prayer_10",
            promptAr = "ما الصلاة التي ليس فيها ركوع ولا سجود؟",
            optionsAr = listOf("صلاة الكسوف", "صلاة الجنازة", "صلاة الاستسقاء", "صلاة الوتر"),
            correctIndex = 1,
            explanationAr = "صلاة الجنازة تقوم على أربع تكبيرات والدعاء للميت دون ركوع أو سجود.",
            categoryAr = "أحكام الصلاة"
        ),

        // القرآن الكريم (12)
        IslamicQuizQuestion(
            id = "quran_01",
            promptAr = "ما أطول سورة في القرآن الكريم؟",
            optionsAr = listOf("سورة آل عمران", "سورة البقرة", "سورة النساء", "سورة الأعراف"),
            correctIndex = 1,
            explanationAr = "سورة البقرة هي أطول سورة في القرآن الكريم وعدد آياتها 286 آية.",
            categoryAr = "القرآن الكريم"
        ),
        IslamicQuizQuestion(
            id = "quran_02",
            promptAr = "ما السورة التي تُعرف بأنها تعدل ثلث القرآن في الأجر؟",
            optionsAr = listOf("سورة الفلق", "سورة الكافرون", "سورة الإخلاص", "سورة النصر"),
            correctIndex = 2,
            explanationAr = "أخبر النبي ﷺ أن «قُلْ هُوَ اللَّهُ أَحَدٌ» تعدل ثلث القرآن الكريم.",
            categoryAr = "القرآن الكريم"
        ),
        IslamicQuizQuestion(
            id = "quran_03",
            promptAr = "ما أعظم آية في كتاب الله تعالى؟",
            optionsAr = listOf("آية الدين", "آية الكرسي", "خاتمة سورة الحشر", "أول سورة المؤمنون"),
            correctIndex = 1,
            explanationAr = "آية الكرسي (البقرة: 255) هي أعظم آية في القرآن الكريم كما أخبر النبي ﷺ أبي بن كعب.",
            categoryAr = "القرآن الكريم"
        ),
        IslamicQuizQuestion(
            id = "quran_04",
            promptAr = "كم عدد سور القرآن الكريم؟",
            optionsAr = listOf("110 سورة", "112 سورة", "114 سورة", "120 سورة"),
            correctIndex = 2,
            explanationAr = "عدد سور القرآن الكريم 114 سورة تبدأ بالفاتحة وتُختم بسورة الناس.",
            categoryAr = "القرآن الكريم"
        ),
        IslamicQuizQuestion(
            id = "quran_05",
            promptAr = "ما السورة التي لا تبدأ بالبسملة؟",
            optionsAr = listOf("سورة الأنفال", "سورة التوبة", "سورة الحج", "سورة النمل"),
            correctIndex = 1,
            explanationAr = "سورة التوبة هي السورة الوحيدة التي لم تُفتتح بالبسملة، بينما وردت البسملة مرتين في سورة النمل.",
            categoryAr = "القرآن الكريم"
        ),
        IslamicQuizQuestion(
            id = "quran_06",
            promptAr = "ما السورة التي ذُكرت فيها البسملة مرتين؟",
            optionsAr = listOf("سورة الكهف", "سورة النمل", "سورة يوسف", "سورة الأنعام"),
            correctIndex = 1,
            explanationAr = "تبدأ سورة النمل بالبسملة، وتُذكر البسملة مرة أخرى في رسالة سليمان عليه السلام في الآية 30.",
            categoryAr = "القرآن الكريم"
        ),
        IslamicQuizQuestion(
            id = "quran_07",
            promptAr = "كم عدد أجزاء القرآن الكريم؟",
            optionsAr = listOf("20 جزءاً", "25 جزءاً", "30 جزءاً", "60 جزءاً"),
            correctIndex = 2,
            explanationAr = "ينقسم القرآن الكريم إلى 30 جزءاً و60 حزباً.",
            categoryAr = "القرآن الكريم"
        ),
        IslamicQuizQuestion(
            id = "quran_08",
            promptAr = "ما أقصر سورة في القرآن الكريم؟",
            optionsAr = listOf("سورة العصر", "سورة الكوثر", "سورة النصر", "سورة قريش"),
            correctIndex = 1,
            explanationAr = "سورة الكوثر هي أقصر سورة في القرآن الكريم وتتكون من 3 آيات قصيرة.",
            categoryAr = "القرآن الكريم"
        ),
        IslamicQuizQuestion(
            id = "quran_09",
            promptAr = "ما السورة التي يُستحب قراءتها كل يوم جمعة وتكون نوراً بين الجمعتين؟",
            optionsAr = listOf("سورة يس", "سورة الكهف", "سورة الدخان", "سورة الملك"),
            correctIndex = 1,
            explanationAr = "قال النبي ﷺ: «من قرأ سورة الكهف في يوم الجمعة أضاء له من النور ما بين الجمعتين».",
            categoryAr = "القرآن الكريم"
        ),
        IslamicQuizQuestion(
            id = "quran_10",
            promptAr = "ما السورة التي ورد اسم الله «اللَّه» في كل آية من آياتها؟",
            optionsAr = listOf("سورة الحشر", "سورة المجادلة", "سورة الممتحنة", "سورة الصف"),
            correctIndex = 1,
            explanationAr = "سورة المجادلة ورد فيها لفظ الجلالة «الله» في كل آية من آياتها الـ 22.",
            categoryAr = "القرآن الكريم"
        ),
        IslamicQuizQuestion(
            id = "quran_11",
            promptAr = "ما أول سورة نزلت كاملةً في مكة أو من أوائل السور نزولاً بتمامها؟",
            optionsAr = listOf("سورة الفاتحة", "سورة المدثر", "سورة البقرة", "سورة المائدة"),
            correctIndex = 0,
            explanationAr = "أول آيات نزلت هي صدر سورة العلق، ومن أوائل السور نزولاً كاملةً سورة الفاتحة.",
            categoryAr = "القرآن الكريم"
        ),
        IslamicQuizQuestion(
            id = "quran_12",
            promptAr = "ما السورة التي سماها النبي ﷺ «المنجية» وتقي من عذاب القبر؟",
            optionsAr = listOf("سورة السجدة", "سورة تبارك (الملك)", "سورة المزمل", "سورة الواقعة"),
            correctIndex = 1,
            explanationAr = "سورة الملك (30 آية) تشفع لصاحبها وتنجيه من عذاب القبر كما ورد في الحديث الحسن.",
            categoryAr = "القرآن الكريم"
        ),

        // السيرة النبوية (10)
        IslamicQuizQuestion(
            id = "seerah_01",
            promptAr = "في أي عام وُلد النبي محمد ﷺ؟",
            optionsAr = listOf("عام الحزن", "عام الفيل", "عام الفتح", "عام الرمادة"),
            correctIndex = 1,
            explanationAr = "وُلد النبي ﷺ في مكة المكرمة في ربيع الأول من عام الفيل.",
            categoryAr = "السيرة النبوية"
        ),
        IslamicQuizQuestion(
            id = "seerah_02",
            promptAr = "ما الغار الذي كان يتعبد فيه النبي ﷺ ونزل فيه الوحي أول مرة؟",
            optionsAr = listOf("غار ثور", "غار حراء", "جبل أحد", "جبل النور السفلي"),
            correctIndex = 1,
            explanationAr = "نزل جبريل عليه السلام بأول الوحي ﴿اقْرَأْ بِاسْمِ رَبِّكَ﴾ في غار حراء بجبل النور.",
            categoryAr = "السيرة النبوية"
        ),
        IslamicQuizQuestion(
            id = "seerah_03",
            promptAr = "ما الغار الذي اختبأ فيه النبي ﷺ وأبو بكر الصديق أثناء الهجرة؟",
            optionsAr = listOf("غار حراء", "غار ثور", "وادي عسفان", "ثنية الوداع"),
            correctIndex = 1,
            explanationAr = "مكث النبي ﷺ وصاحبه أبو بكر رضي الله عنه ثلاث ليالٍ في غار ثور جنوب مكة.",
            categoryAr = "السيرة النبوية"
        ),
        IslamicQuizQuestion(
            id = "seerah_04",
            promptAr = "كم كان عمر النبي ﷺ عندما نزل عليه الوحي؟",
            optionsAr = listOf("30 عاماً", "35 عاماً", "40 عاماً", "45 عاماً"),
            correctIndex = 2,
            explanationAr = "بُعث النبي ﷺ رحمة للعالمين وهو في سن الأربعين عاماً.",
            categoryAr = "السيرة النبوية"
        ),
        IslamicQuizQuestion(
            id = "seerah_05",
            promptAr = "في أي سنة هجرية وقعت غزوة بدر الكبرى؟",
            optionsAr = listOf("السنة الأولى للهجرة", "السنة الثانية للهجرة", "السنة الثالثة للهجرة", "السنة الخامسة للهجرة"),
            correctIndex = 1,
            explanationAr = "وقعت غزوة بدر الكبرى في السابع عشر من رمضان في السنة الثانية للهجرة.",
            categoryAr = "السيرة النبوية"
        ),
        IslamicQuizQuestion(
            id = "seerah_06",
            promptAr = "من هو أول من آمن بالنبي ﷺ من النساء؟",
            optionsAr = listOf("عائشة بنت أبي بكر", "فاطمة الزهراء", "خديجة بنت خويلد", "أسماء بنت أبي بكر"),
            correctIndex = 2,
            explanationAr = "السيدة خديجة بنت خويلد رضي الله عنها هي أول من آمن برسالة النبي ﷺ وصدّقه وآزره.",
            categoryAr = "السيرة النبوية"
        ),
        IslamicQuizQuestion(
            id = "seerah_07",
            promptAr = "ما اسم ناقة النبي ﷺ التي بركت في موضع المسجد النبوي؟",
            optionsAr = listOf("العضباء", "القصواء", "الجدعاء", "الشقراء"),
            correctIndex = 1,
            explanationAr = "بركت ناقة النبي ﷺ «القصواء» في مربد لسهل وسهيل حيث بُني المسجد النبوي الشريف.",
            categoryAr = "السيرة النبوية"
        ),
        IslamicQuizQuestion(
            id = "seerah_08",
            promptAr = "كم استمرت الدعوة الإسلامية في مكة المكرمة قبل الهجرة إلى المدينة؟",
            optionsAr = listOf("10 سنوات", "13 سنة", "15 سنة", "23 سنة"),
            correctIndex = 1,
            explanationAr = "دعا النبي ﷺ في مكة 13 سنة، ثم هاجر إلى المدينة المنورة وعاش فيها 10 سنوات.",
            categoryAr = "السيرة النبوية"
        ),
        IslamicQuizQuestion(
            id = "seerah_09",
            promptAr = "في أي سنة هجرية تم فتح مكة المكرمة؟",
            optionsAr = listOf("السنة السادسة", "السنة السابعة", "السنة الثامنة", "السنة العاشرة"),
            correctIndex = 2,
            explanationAr = "فُتحت مكة المكرمة في شهر رمضان من السنة الثامنة للهجرة.",
            categoryAr = "السيرة النبوية"
        ),
        IslamicQuizQuestion(
            id = "seerah_10",
            promptAr = "من هو دليل النبي ﷺ وأبي بكر الصديق في طريق الهجرة إلى المدينة؟",
            optionsAr = listOf("عامر بن فهيرة", "عبد الله بن أريقط", "سراقة بن مالك", "زيد بن حارثة"),
            correctIndex = 1,
            explanationAr = "استأجر النبي ﷺ وأبو بكر عبد الله بن أريقط ليكون دليلهما الخبير بطرق الصحراء.",
            categoryAr = "السيرة النبوية"
        ),

        // الأذكار والأدعية (10)
        IslamicQuizQuestion(
            id = "dhikr_01",
            promptAr = "ما الذكر المسمى بـ «سيد الاستغفار»؟",
            optionsAr = listOf(
                "أستغفر الله العظيم",
                "اللهم أنت ربي لا إله إلا أنت خلقتني وأنا عبدك...",
                "رب اغفر لي وتب علي",
                "أستغفر الله الذي لا إله إلا هو الحي القيوم"
            ),
            correctIndex = 1,
            explanationAr = "علمنا النبي ﷺ حديث سيد الاستغفار: «اللهم أنت ربي لا إله إلا أنت خلقتني وأنا عبدك...».",
            categoryAr = "الأذكار والأدعية"
        ),
        IslamicQuizQuestion(
            id = "dhikr_02",
            promptAr = "كم مرة يُقال «سبحان الله، والحمد لله، والله أكبر» دبر كل صلاة مكتوبة؟",
            optionsAr = listOf("10 مرات لكل منها", "33 مرة لكل منها", "50 مرة لكل منها", "100 مرة لكل منها"),
            correctIndex = 1,
            explanationAr = "يُسبّح 33 ويُحمد 33 ويُكبّر 33 ويُختم المئة بـ «لا إله إلا الله وحده لا شريك له...».",
            categoryAr = "الأذكار والأدعية"
        ),
        IslamicQuizQuestion(
            id = "dhikr_03",
            promptAr = "ما الآية التي من قرأها عند نومه لم يزل عليه من الله حافظ ولا يقربه شيطان حتى يصبح؟",
            optionsAr = listOf("آية الكرسي", "آية الدين", "أول سورة يس", "سورة الضحى"),
            correctIndex = 0,
            explanationAr = "صح في البخاري عن أبي هريرة أن قراءة آية الكرسي عند النوم تحفظ المسلم بحفظ الله حتى يصبح.",
            categoryAr = "الأذكار والأدعية"
        ),
        IslamicQuizQuestion(
            id = "dhikr_04",
            promptAr = "ما الكلمتان الخفيفتان على اللسان الثقيلتان في الميزان الحبيبتان إلى الرحمن؟",
            optionsAr = listOf(
                "لا إله إلا الله والله أكبر",
                "سبحان الله وبحمده، سبحان الله العظيم",
                "الحمد لله والشكر لله",
                "لا حول ولا قوة إلا بالله"
            ),
            correctIndex = 1,
            explanationAr = "في الصحيحين: «كلمتان خفيفتان على اللسان، ثقيلتان في الميزان: سبحان الله وبحمده، سبحان الله العظيم».",
            categoryAr = "الأذكار والأدعية"
        ),
        IslamicQuizQuestion(
            id = "dhikr_05",
            promptAr = "ما الكنز الذي أخبر النبي ﷺ أنه «كنز من كنوز الجنة»؟",
            optionsAr = listOf("سبحان الله", "لا حول ولا قوة إلا بالله", "حسبي الله ونعم الوكيل", "الله أكبر"),
            correctIndex = 1,
            explanationAr = "قال النبي ﷺ لأبي موسى الأشعري: «ألا أدلك على كنز من كنوز الجنة؟ لا حول ولا قوة إلا بالله».",
            categoryAr = "الأذكار والأدعية"
        ),
        IslamicQuizQuestion(
            id = "dhikr_06",
            promptAr = "ما السور التي يُسن قراءتها ثلاث مرات في أذكار الصباح والمساء وعند النوم؟",
            optionsAr = listOf("الفاتحة والبقرة", "الإخلاص والفلق والناس", "الكافرون والنصر", "الضحى والشرح"),
            correctIndex = 1,
            explanationAr = "قراءة المعوذات (الإخلاص والفلق والناس) ثلاثاً صباحاً ومساءً تكفي المسلم من كل شيء.",
            categoryAr = "الأذكار والأدعية"
        ),
        IslamicQuizQuestion(
            id = "dhikr_07",
            promptAr = "ماذا يقول المسلم بعد سماع المؤذن مباشرة في تشهده وأذانه؟",
            optionsAr = listOf(
                "يقرأ سورة الإخلاص",
                "يقول مثل ما يقول المؤذن ثم يصلي على النبي ويسأل له الوسيلة",
                "يكتفي بالتسبيح فقط",
                "يقول آمين بعد كل جملة"
            ),
            correctIndex = 1,
            explanationAr = "السنة إجابة المؤذن بقول مثل ما يقول (إلا في الحيعلة فيقول لا حول ولا قوة إلا بالله) ثم الصلاة على النبي والدعاء بالوسيلة.",
            categoryAr = "الأذكار والأدعية"
        ),
        IslamicQuizQuestion(
            id = "dhikr_08",
            promptAr = "ما الدعاء المأثور عند الدخول إلى المسجد؟",
            optionsAr = listOf(
                "اللهم افتح لي أبواب فضلك",
                "اللهم افتح لي أبواب رحمتك",
                "اللهم بارك لنا في رزقنا",
                "اللهم إني أسألك من فضلك"
            ),
            correctIndex = 1,
            explanationAr = "عند الدخول يُقال: «اللهم افتح لي أبواب رحمتك»، وعند الخروج: «اللهم إني أسألك من فضلك».",
            categoryAr = "الأذكار والأدعية"
        ),
        IslamicQuizQuestion(
            id = "dhikr_09",
            promptAr = "ما ثواب من صلى على النبي ﷺ صلاة واحدة؟",
            optionsAr = listOf("صلى الله عليه ثلاثاً", "صلى الله عليه عشراً", "صلى الله عليه مئة", "صلى الله عليه سبعين"),
            correctIndex = 1,
            explanationAr = "قال رسول الله ﷺ: «من صلى عليّ واحدة صلى الله عليه عشراً» (رواه مسلم).",
            categoryAr = "الأذكار والأدعية"
        ),
        IslamicQuizQuestion(
            id = "dhikr_10",
            promptAr = "ماذا كان يقول النبي ﷺ إذا أراد السفر واستوى على راحلته؟",
            optionsAr = listOf(
                "سبحان الذي سخر لنا هذا وما كنا له مقرنين",
                "الحمد لله الذي أطعمنا وسقانا",
                "غفرانك اللهم وبحمدك",
                "أصبحنا وأصبح الملك لله"
            ),
            correctIndex = 0,
            explanationAr = "كان يكبّر ثلاثاً ثم يقول: «سبحان الذي سخر لنا هذا وما كنا له مقرنين وإنا إلى ربنا لمنقلبون».",
            categoryAr = "الأذكار والأدعية"
        ),

        // الصحابة والعلماء (10)
        IslamicQuizQuestion(
            id = "sahaba_01",
            promptAr = "من هو الصحابي الملقب بـ «ترجمان القرآن»؟",
            optionsAr = listOf("عبد الله بن مسعود", "عبد الله بن عباس", "زيد بن ثابت", "أبي بن كعب"),
            correctIndex = 1,
            explanationAr = "دعا النبي ﷺ لابن عباس رضي الله عنهما: «اللهم فقهه في الدين وعلمه التأويل».",
            categoryAr = "الصحابة والعلماء"
        ),
        IslamicQuizQuestion(
            id = "sahaba_02",
            promptAr = "من هو الصحابي الذي اهتز عرش الرحمن لموته؟",
            optionsAr = listOf("مصعب بن عمير", "سعد بن معاذ", "حمزة بن عبد المطلب", "جعفر بن أبي طالب"),
            correctIndex = 1,
            explanationAr = "سعد بن معاذ رضي الله عنه سيد الأوس، قال عنه النبي ﷺ: «اهتز عرش الرحمن لموت سعد بن معاذ».",
            categoryAr = "الصحابة والعلماء"
        ),
        IslamicQuizQuestion(
            id = "sahaba_03",
            promptAr = "من هو أول مؤذن في الإسلام؟",
            optionsAr = listOf("عبد الله بن أم مكتوم", "بلال بن رباح", "أبو محذورة", "سعد القرظ"),
            correctIndex = 1,
            explanationAr = "بلال بن رباح رضي الله عنه هو أول من صدح بالأذان بأمر رسول الله ﷺ في المدينة المنورة.",
            categoryAr = "الصحابة والعلماء"
        ),
        IslamicQuizQuestion(
            id = "sahaba_04",
            promptAr = "من هو الصحابي الملقب بـ «أمين هذه الأمة»؟",
            optionsAr = listOf("عمر بن الخطاب", "أبو عبيدة بن الجراح", "عثمان بن عفان", "سعد بن أبي وقاص"),
            correctIndex = 1,
            explanationAr = "قال النبي ﷺ: «لكل أمة أمين، وأمين هذه الأمة أبو عبيدة بن الجراح».",
            categoryAr = "الصحابة والعلماء"
        ),
        IslamicQuizQuestion(
            id = "sahaba_05",
            promptAr = "من هو أكثر الصحابة روايةً للحديث النبوي الشريف؟",
            optionsAr = listOf("أنس بن مالك", "أبو هريرة", "جابر بن عبد الله", "عبد الله بن عمر"),
            correctIndex = 1,
            explanationAr = "أبو هريرة عبد الرحمن بن صخر الدوسي رضي الله عنه هو أكثر الصحابة حفظاً ورواية للحديث.",
            categoryAr = "الصحابة والعلماء"
        ),
        IslamicQuizQuestion(
            id = "sahaba_06",
            promptAr = "من هو الصحابي الذي أشار على النبي ﷺ بحفر الخندق يوم الأحزاب؟",
            optionsAr = listOf("خالد بن الوليد", "سلمان الفارسي", "عمرو بن العاص", "المقداد بن عمرو"),
            correctIndex = 1,
            explanationAr = "أشار سلمان الفارسي رضي الله عنه بحفر الخندق حول المدينة المنورة لحمايتها في غزوة الأحزاب.",
            categoryAr = "الصحابة والعلماء"
        ),
        IslamicQuizQuestion(
            id = "sahaba_07",
            promptAr = "من هو الخليفة الراشد الذي جمع الناس على مصحف إمام واحد؟",
            optionsAr = listOf("أبو بكر الصديق", "عمر بن الخطاب", "عثمان بن عفان", "علي بن أبي طالب"),
            correctIndex = 2,
            explanationAr = "جمع أبو بكر القرآن في الصحف، ونسخ عثمان بن عفان رضي الله عنه المصحف الإمام ووزعه على الأمصار.",
            categoryAr = "الصحابة والعلماء"
        ),
        IslamicQuizQuestion(
            id = "sahaba_08",
            promptAr = "من هو الصحابي الذي ورد اسمه صريحاً في القرآن الكريم؟",
            optionsAr = listOf("أبو بكر الصديق", "زيد بن حارثة", "عمر بن الخطاب", "بلال بن رباح"),
            correctIndex = 1,
            explanationAr = "ورد اسم زيد بن حارثة رضي الله عنه صريحاً في سورة الأحزاب الآية 37: ﴿فَلَمَّا قَضَىٰ زَيْدٌ مِّنْهَا وَطَرًا﴾.",
            categoryAr = "الصحابة والعلماء"
        ),
        IslamicQuizQuestion(
            id = "sahaba_09",
            promptAr = "من هو الإمام صاحب كتاب «الأربعين النووية»؟",
            optionsAr = listOf("الإمام البخاري", "الإمام يحيى بن شرف النووي", "الإمام السيوطي", "ابن حجر العسقلاني"),
            correctIndex = 1,
            explanationAr = "جمع الإمام محيي الدين النووي رحمه الله أربعين حديثاً تعدّ جوامع أصول الإسلام.",
            categoryAr = "الصحابة والعلماء"
        ),
        IslamicQuizQuestion(
            id = "sahaba_10",
            promptAr = "من أول سفير في الإسلام أرسله النبي ﷺ إلى المدينة ليعلم أهلها القرآن؟",
            optionsAr = listOf("معاذ بن جبل", "مصعب بن عمير", "خباب بن الأرت", "سعيد بن زيد"),
            correctIndex = 1,
            explanationAr = "أرسل النبي ﷺ مصعب بن عمير رضي الله عنه بعد بيعة العقبة الأولى ليعلم الأنصار القرآن.",
            categoryAr = "الصحابة والعلماء"
        ),

        // الفقه والعبادات والتقويم (8)
        IslamicQuizQuestion(
            id = "fiqh_01",
            promptAr = "أي شهر هجري أُنزل فيه القرآن الكريم؟",
            optionsAr = listOf("شعبان", "محرم", "رمضان", "ذو الحجة"),
            correctIndex = 2,
            explanationAr = "قال الله تعالى: ﴿شَهْرُ رَمَضَانَ الَّذِي أُنزِلَ فِيهِ الْقُرْآنُ هُدًى لِّلنَّاسِ﴾.",
            categoryAr = "الفقه والعبادات"
        ),
        IslamicQuizQuestion(
            id = "fiqh_02",
            promptAr = "إلى أي جهة يتوجه المسلمون في صلاتهم؟",
            optionsAr = listOf("المسجد النبوي", "الكعبة المشرفة", "جبل عرفة", "بيت المقدس"),
            correctIndex = 1,
            explanationAr = "يتوجه المسلمون في صلاتهم نحو الكعبة المشرفة في المسجد الحرام بمكة المكرمة.",
            categoryAr = "الفقه والعبادات"
        ),
        IslamicQuizQuestion(
            id = "fiqh_03",
            promptAr = "ما اليوم الذي صيامه يكفّر سنتين: سنة ماضية وسنة باقية؟",
            optionsAr = listOf("يوم عاشوراء", "يوم عرفة لغير الحاج", "أول ذي الحجة", "النصف من شعبان"),
            correctIndex = 1,
            explanationAr = "قال النبي ﷺ: «صيام يوم عرفة أحتسب على الله أن يكفر السنة التي قبله والسنة التي بعده».",
            categoryAr = "الفقه والعبادات"
        ),
        IslamicQuizQuestion(
            id = "fiqh_04",
            promptAr = "ما الأشهر الحرم الأربعة في التقويم الهجري؟",
            optionsAr = listOf(
                "محرم وصفر ورمضان وشوال",
                "ذو القعدة وذو الحجة ومحرم ورجب",
                "رجب وشعبان ورمضان وشوال",
                "ربيع الأول وربيع الآخر ورجب وشعبان"
            ),
            correctIndex = 1,
            explanationAr = "الأشهر الحرم ثلاثة سرد وواحد فرد: ذو القعدة وذو الحجة والمحرم، ورجب الفرد.",
            categoryAr = "الفقه والعبادات"
        ),
        IslamicQuizQuestion(
            id = "fiqh_05",
            promptAr = "كم نصاب زكاة المال بالذهب تقريباً (المقدار المشهور)؟",
            optionsAr = listOf("40 جراماً", "85 جراماً من الذهب الخالص", "150 جراماً", "200 جرام"),
            correctIndex = 1,
            explanationAr = "نصاب الذهب عشرون مثقالاً، ويعادل نحو 85 جراماً من الذهب عيار 24، وبنسبة ربع العشر (2.5%).",
            categoryAr = "الفقه والعبادات"
        ),
        IslamicQuizQuestion(
            id = "fiqh_06",
            promptAr = "ما الركن الأعظم في الحج الذي قال عنه النبي ﷺ: «الحج عرفة»؟",
            optionsAr = listOf("طواف القدوم", "الوقوف بعرفة", "رمي الجمار", "المبيت بمنى"),
            correctIndex = 1,
            explanationAr = "الوقوف بعرفة هو الركن الأعظم من أركان الحج الذي لا يصح الحج إلا به.",
            categoryAr = "الفقه والعبادات"
        ),
        IslamicQuizQuestion(
            id = "fiqh_07",
            promptAr = "متى يحين وقت إخراج زكاة الفطر الأفضل؟",
            optionsAr = listOf(
                "أول شهر شعبان",
                "قبل الخروج إلى صلاة عيد الفطر",
                "بعد صلاة عيد الأضحى",
                "في العاشر من محرم"
            ),
            correctIndex = 1,
            explanationAr = "يُستحب إخراج زكاة الفطر قبل خروج الناس إلى صلاة عيد الفطر، ويجوز قبل العيد بيوم أو يومين.",
            categoryAr = "الفقه والعبادات"
        ),
        IslamicQuizQuestion(
            id = "fiqh_08",
            promptAr = "ما الشهر الأول في التقويم الهجري؟",
            optionsAr = listOf("ربيع الأول", "محرم", "رمضان", "صفر"),
            correctIndex = 1,
            explanationAr = "يبدأ العام الهجري بشهر الله المحرم وينتهي بشهر ذي الحجة.",
            categoryAr = "الفقه والعبادات"
        )
    )
}
