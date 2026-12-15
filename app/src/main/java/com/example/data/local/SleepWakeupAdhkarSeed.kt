package com.example.data.local

internal object SleepWakeupAdhkarSeed {

    private val ayatKursiText: String
        get() = MorningEveningAdhkarSeed.morningItems[0].arabicText
            .removePrefix("أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ: ")

    val sleepItems: List<DhikrEntity> = listOf(
        DhikrEntity(
            categoryId = DhikrCategory.SLEEP.id,
            arabicText = MorningEveningAdhkarSeed.morningItems[1].arabicText,
            virtueOrSource = "يجمع كفيه وينفث فيهما ويقرأ المعوذات ويمسح جسده ثلاث مرات — رواه البخاري",
            targetCount = 3,
            sortOrder = 1
        ),
        DhikrEntity(
            categoryId = DhikrCategory.SLEEP.id,
            arabicText = MorningEveningAdhkarSeed.morningItems[2].arabicText,
            virtueOrSource = "سورة الفلق — عند النوم مع النفث والمسح ثلاث مرات",
            targetCount = 3,
            sortOrder = 2
        ),
        DhikrEntity(
            categoryId = DhikrCategory.SLEEP.id,
            arabicText = MorningEveningAdhkarSeed.morningItems[3].arabicText,
            virtueOrSource = "سورة الناس — عند النوم مع النفث والمسح ثلاث مرات",
            targetCount = 3,
            sortOrder = 3
        ),
        DhikrEntity(
            categoryId = DhikrCategory.SLEEP.id,
            arabicText = ayatKursiText,
            virtueOrSource = "آية الكرسي — من قرأها عند منامه لا يزال عليه من الله حافظ — رواه البخاري",
            targetCount = 1,
            sortOrder = 4
        ),
        DhikrEntity(
            categoryId = DhikrCategory.SLEEP.id,
            arabicText = MorningEveningAdhkarSeed.eveningItems[1].arabicText,
            virtueOrSource = "آخر آيتين من سورة البقرة — كفتاه في ليلته — متفق عليه",
            targetCount = 1,
            sortOrder = 5
        ),
        DhikrEntity(
            categoryId = DhikrCategory.SLEEP.id,
            arabicText = "بِاسْمِكَ رَبِّي وَضَعْتُ جَنْبِي، وَبِكَ أَرْفَعُهُ، فَإِنْ أَمْسَكْتَ نَفْسِي فَارْحَمْهَا، وَإِنْ أَرْسَلْتَهَا فَاحْفَظْهَا بِمَا تَحْفَظُ بِهِ عِبَادَكَ الصَّالِحِينَ.",
            virtueOrSource = "متفق عليه",
            targetCount = 1,
            sortOrder = 6
        ),
        DhikrEntity(
            categoryId = DhikrCategory.SLEEP.id,
            arabicText = "اللَّهُمَّ إِنَّكَ خَلَقْتَ نَفْسِي وَأَنْتَ تَوَفَّاهَا، لَكَ مَمَاتُهَا وَمَحْيَاهَا، إِنْ أَحْيَيْتَهَا فَاحْفَظْهَا، وَإِنْ أَمَتَّهَا فَاغْفِرْ لَهَا، اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَافِيَةَ.",
            virtueOrSource = "رواه مسلم",
            targetCount = 1,
            sortOrder = 7
        ),
        DhikrEntity(
            categoryId = DhikrCategory.SLEEP.id,
            arabicText = "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ.",
            virtueOrSource = "رواه أبو داود والترمذي — ثلاث مرات",
            targetCount = 3,
            sortOrder = 8
        ),
        DhikrEntity(
            categoryId = DhikrCategory.SLEEP.id,
            arabicText = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا.",
            virtueOrSource = "رواه البخاري",
            targetCount = 1,
            sortOrder = 9
        ),
        DhikrEntity(
            categoryId = DhikrCategory.SLEEP.id,
            arabicText = "سُبْحَانَ اللَّهِ",
            virtueOrSource = "تسبيح عند النوم ثلاثاً وثلاثين — متفق عليه",
            targetCount = 33,
            sortOrder = 10
        ),
        DhikrEntity(
            categoryId = DhikrCategory.SLEEP.id,
            arabicText = "الْحَمْدُ لِلَّهِ",
            virtueOrSource = "تحميد عند النوم ثلاثاً وثلاثين — متفق عليه",
            targetCount = 33,
            sortOrder = 11
        ),
        DhikrEntity(
            categoryId = DhikrCategory.SLEEP.id,
            arabicText = "اللَّهُ أَكْبَرُ",
            virtueOrSource = "تكبير عند النوم أربعاً وثلاثين — خير من خادم — متفق عليه",
            targetCount = 34,
            sortOrder = 12
        ),
        DhikrEntity(
            categoryId = DhikrCategory.SLEEP.id,
            arabicText = "اللَّهُمَّ رَبَّ السَّمَاوَاتِ السَّبْعِ وَرَبَّ الْعَرْشِ الْعَظِيمِ، رَبَّنَا وَرَبَّ كُلِّ شَيْءٍ، فَالِقَ الْحَبِّ وَالنَّوَى، وَمُنْزِلَ التَّوْرَاةِ وَالإِنْجِيلِ وَالْفُرْقَانِ، أَعُوذُ بِكَ مِنْ شَرِّ كُلِّ شَيْءٍ أَنْتَ آخِذٌ بِنَاصِيَتِهِ، اللَّهُمَّ أَنْتَ الأَوَّلُ فَلَيْسَ قَبْلَكَ شَيْءٌ، وَأَنْتَ الآخِرُ فَلَيْسَ بَعْدَكَ شَيْءٌ، وَأَنْتَ الظَّاهِرُ فَلَيْسَ فَوْقَكَ شَيْءٌ، وَأَنْتَ الْبَاطِنُ فَلَيْسَ دُونَكَ شَيْءٌ، اقْضِ عَنَّا الدَّيْنَ وَأَغْنِنَا مِنَ الْفَقْرِ.",
            virtueOrSource = "رواه مسلم — دعاء قضاء الدين والغنى من الفقر",
            targetCount = 1,
            sortOrder = 13
        ),
        DhikrEntity(
            categoryId = DhikrCategory.SLEEP.id,
            arabicText = "الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنَا وَسَقَانَا، وَكَفَانَا، وَآوَانَا، فَكَمْ مِمَّنْ لاَ كَافِيَ لَهُ وَلاَ مُؤْوِيَ.",
            virtueOrSource = "رواه مسلم",
            targetCount = 1,
            sortOrder = 14
        ),
        DhikrEntity(
            categoryId = DhikrCategory.SLEEP.id,
            arabicText = "اللَّهُمَّ أَسْلَمْتُ نَفْسِي إِلَيْكَ، وَفَوَّضْتُ أَمْرِي إِلَيْكَ، وَوَجَّهْتُ وَجْهِي إِلَيْكَ، وَأَلْجَأْتُ ظَهْرِي إِلَيْكَ، رَغْبَةً وَرَهْبَةً إِلَيْكَ، لاَ مَلْجَأَ وَلاَ مَنْجَا مِنْكَ إِلاَّ إِلَيْكَ، آمَنْتُ بِكِتَابِكَ الَّذِي أَنْزَلْتَ، وَبِنَبِيِّكَ الَّذِي أَرْسَلْتَ.",
            virtueOrSource = "متفق عليه — آخر ما يقوله قبل نومه",
            targetCount = 1,
            sortOrder = 15
        )
    )

    val wakeupItems: List<DhikrEntity> = listOf(
        DhikrEntity(
            categoryId = DhikrCategory.WAKEUP.id,
            arabicText = "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ.",
            virtueOrSource = "أول ما يقال عند الاستيقاظ — رواه البخاري",
            targetCount = 1,
            sortOrder = 1
        ),
        DhikrEntity(
            categoryId = DhikrCategory.WAKEUP.id,
            arabicText = "الْحَمْدُ لِلَّهِ الَّذِي عَافَانِي فِي جَسَدِي، وَرَدَّ عَلَيَّ رُوحِي، وَأَذِنَ لِي بِذِكْرِهِ.",
            virtueOrSource = "رواه الترمذي وحسنه الألباني",
            targetCount = 1,
            sortOrder = 2
        ),
        DhikrEntity(
            categoryId = DhikrCategory.WAKEUP.id,
            arabicText = "لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَلاَ إِلَهَ إِلاَّ اللَّهُ، وَاللَّهُ أَكْبَرُ، وَلاَ حَوْلَ وَلاَ قُوَّةَ إِلاَّ بِاللَّهِ، اللَّهُمَّ اغْفِرْ لِي.",
            virtueOrSource = "من تعارّ من الليل فقالها ثم دعا استُجيب له — رواه البخاري",
            targetCount = 1,
            sortOrder = 3
        ),
        DhikrEntity(
            categoryId = DhikrCategory.WAKEUP.id,
            arabicText = "أَشْهَدُ أَنْ لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ وَأَشْهَدُ أَنَّ مُحَمَّداً عَبْدُهُ وَرَسُولُهُ، اللَّهُمَّ اجْعَلْنِي مِنَ التَّوَّابِينَ وَاجْعَلْنِي مِنَ الْمُتَطَهِّرِينَ.",
            virtueOrSource = "الذكر بعد الفراغ من الوضوء — رواه مسلم والترمذي",
            targetCount = 1,
            sortOrder = 4
        ),
        DhikrEntity(
            categoryId = DhikrCategory.WAKEUP.id,
            arabicText = "الْحَمْدُ لِلَّهِ الَّذِي كَسَانِي هَذَا الثَّوْبَ وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِنِّي وَلاَ قُوَّةٍ.",
            virtueOrSource = "دعاء لبس الثوب — غُفر له ما تقدم من ذنبه — رواه أبو داود والترمذي",
            targetCount = 1,
            sortOrder = 5
        )
    )
}
