package com.example.data.local

object DefaultAdhkarSeed {
    val items: List<DhikrEntity> = buildList {
        addAll(MorningEveningAdhkarSeed.morningItems)
        addAll(MorningEveningAdhkarSeed.eveningItems)
        addAll(PostPrayerAdhkarSeed.postPrayerItems)
        addAll(SleepWakeupAdhkarSeed.sleepItems)
        addAll(SleepWakeupAdhkarSeed.wakeupItems)
        addAll(DailyDuasSeed.mosqueHomeItems)
        addAll(DailyDuasSeed.duasItems)
    }

    private val DIACRITICS_REGEX = Regex("[\\u064B-\\u065F\\u0670\\u0640]")
    private val PUNCTUATION_REGEX = Regex("[\\p{Punct}،؛؟«»﴿﴾:…]")
    private val WHITESPACE_REGEX = Regex("\\s+")

    internal fun normalizeKey(text: String): String {
        return text
            .replace(DIACRITICS_REGEX, "")
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ى', 'ي')
            .replace('ة', 'ه')
            .replace(PUNCTUATION_REGEX, " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
    }

    internal fun matchesBuiltIn(existing: DhikrEntity, seed: DhikrEntity): Boolean {
        if (existing.isCustom || existing.categoryId != seed.categoryId) return false
        val existingKey = normalizeKey(existing.arabicText)
        val seedKey = normalizeKey(seed.arabicText)
        if (existingKey == seedKey) return true

        // Upgrade matches for legacy shortened/truncated seed items from v1..v4
        return when (seed.categoryId) {
            DhikrCategory.MORNING.id ->
                existingKey.startsWith("اصبحنا واصبح الملك لله") &&
                    seedKey.startsWith("اصبحنا واصبح الملك لله")
            DhikrCategory.EVENING.id ->
                (existingKey.startsWith("امسينا وامسي الملك لله") &&
                    seedKey.startsWith("امسينا وامسي الملك لله")) ||
                    (existingKey.startsWith("اللهم عافني في بدني") &&
                        seedKey.startsWith("اللهم عافني في بدني"))
            DhikrCategory.POST_PRAYER.id ->
                existingKey.startsWith("الله لا اله الا هو الحي القيوم") &&
                    seedKey.contains("الحي القيوم")
            else -> false
        }
    }
}
