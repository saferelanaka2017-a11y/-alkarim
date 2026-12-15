package com.example.data.local

internal object PostPrayerAdhkarSeed {

    private fun quranText(index: Int, fromEvening: Boolean = false): String {
        val list = if (fromEvening) {
            MorningEveningAdhkarSeed.eveningItems
        } else {
            MorningEveningAdhkarSeed.morningItems
        }
        return list[index].arabicText
    }

    val postPrayerItems: List<DhikrEntity> = listOf(
        DhikrEntity(
            categoryId = DhikrCategory.POST_PRAYER.id,
            arabicText = "أَسْتَغْفِرُ اللَّهَ (ثلاثاً)، اللَّهُمَّ أَنْتَ السَّلاَمُ، وَمِنْكَ السَّلاَمُ، تَبَارَكْتَ يَا ذَا الْجَلاَلِ وَالإِكْرَامِ.",
            virtueOrSource = "رواه مسلم — أول ما يُقال بعد التسليم",
            targetCount = 1,
            sortOrder = 1
        ),
        DhikrEntity(
            categoryId = DhikrCategory.POST_PRAYER.id,
            arabicText = "لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، اللَّهُمَّ لاَ مَانِعَ لِمَا أَعْطَيْتَ، وَلاَ مُعْطِيَ لِمَا مَنَعْتَ، وَلاَ يَنْفَعُ ذَا الْجَدِّ مِنْكَ الْجَدُّ.",
            virtueOrSource = "متفق عليه — بعد السلام من الفريضة",
            targetCount = 1,
            sortOrder = 2
        ),
        DhikrEntity(
            categoryId = DhikrCategory.POST_PRAYER.id,
            arabicText = "لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، لاَ حَوْلَ وَلاَ قُوَّةَ إِلاَّ بِاللَّهِ، لاَ إِلَهَ إِلاَّ اللَّهُ، وَلاَ نَعْبُدُ إِلاَّ إِيَّاهُ، لَهُ النِّعْمَةُ وَلَهُ الْفَضْلُ وَلَهُ الثَّنَاءُ الْحَسَنُ، لاَ إِلَهَ إِلاَّ اللَّهُ مُخْلِصِينَ لَهُ الدِّينَ وَلَوْ كَرِهَ الْكَافِرُونَ.",
            virtueOrSource = "رواه مسلم",
            targetCount = 1,
            sortOrder = 3
        ),
        DhikrEntity(
            categoryId = DhikrCategory.POST_PRAYER.id,
            arabicText = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ، وَشُكْرِكَ، وَحُسْنِ عِبَادَتِكَ.",
            virtueOrSource = "وصية النبي صلى الله عليه وسلم لمعاذ بن جبل دبر كل صلاة — رواه أبو داود",
            targetCount = 1,
            sortOrder = 4
        ),
        DhikrEntity(
            categoryId = DhikrCategory.POST_PRAYER.id,
            arabicText = "سُبْحَانَ اللَّهِ",
            virtueOrSource = "التسبيح دبر كل صلاة ثلاثاً وثلاثين — رواه مسلم",
            targetCount = 33,
            sortOrder = 5
        ),
        DhikrEntity(
            categoryId = DhikrCategory.POST_PRAYER.id,
            arabicText = "الْحَمْدُ لِلَّهِ",
            virtueOrSource = "التحميد دبر كل صلاة ثلاثاً وثلاثين — رواه مسلم",
            targetCount = 33,
            sortOrder = 6
        ),
        DhikrEntity(
            categoryId = DhikrCategory.POST_PRAYER.id,
            arabicText = "اللَّهُ أَكْبَرُ",
            virtueOrSource = "التكبير دبر كل صلاة ثلاثاً وثلاثين — رواه مسلم",
            targetCount = 33,
            sortOrder = 7
        ),
        DhikrEntity(
            categoryId = DhikrCategory.POST_PRAYER.id,
            arabicText = "لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
            virtueOrSource = "تمام المائة — غُفرت خطاياه وإن كانت مثل زبد البحر — رواه مسلم",
            targetCount = 1,
            sortOrder = 8
        ),
        DhikrEntity(
            categoryId = DhikrCategory.POST_PRAYER.id,
            arabicText = quranText(0).removePrefix("أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ: "),
            virtueOrSource = "آية الكرسي — من قرأها دبر كل صلاة مكتوبة لم يمنعه من دخول الجنة إلا أن يموت",
            targetCount = 1,
            sortOrder = 9
        ),
        DhikrEntity(
            categoryId = DhikrCategory.POST_PRAYER.id,
            arabicText = quranText(1),
            virtueOrSource = "سورة الإخلاص — مرة بعد كل صلاة، وثلاث مرات بعد الفجر والمغرب",
            targetCount = 1,
            sortOrder = 10
        ),
        DhikrEntity(
            categoryId = DhikrCategory.POST_PRAYER.id,
            arabicText = quranText(2),
            virtueOrSource = "سورة الفلق — مرة بعد كل صلاة، وثلاث مرات بعد الفجر والمغرب",
            targetCount = 1,
            sortOrder = 11
        ),
        DhikrEntity(
            categoryId = DhikrCategory.POST_PRAYER.id,
            arabicText = quranText(3),
            virtueOrSource = "سورة الناس — مرة بعد كل صلاة، وثلاث مرات بعد الفجر والمغرب",
            targetCount = 1,
            sortOrder = 12
        ),
        DhikrEntity(
            categoryId = DhikrCategory.POST_PRAYER.id,
            arabicText = "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْماً نَافِعاً، وَرِزْقاً طَيِّباً، وَعَمَلاً مُتَقَبَّلاً.",
            virtueOrSource = "يقال بعد السلام من صلاة الفجر — رواه ابن ماجه",
            targetCount = 1,
            sortOrder = 13
        ),
        DhikrEntity(
            categoryId = DhikrCategory.POST_PRAYER.id,
            arabicText = "رَبِّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ.",
            virtueOrSource = "دعاء بعد الصلاة — رواه مسلم",
            targetCount = 1,
            sortOrder = 14
        )
    )
}
