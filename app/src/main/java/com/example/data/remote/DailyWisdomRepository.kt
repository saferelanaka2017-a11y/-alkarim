package com.example.data.remote

import android.content.Context
import com.example.data.model.QuranCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.random.Random

data class DailyWisdomItem(
    val id: String,
    val titleAr: String,
    val wisdomTextAr: String,
    val sourceAr: String,
    val lessonAr: String,
    val categoryAr: String = "حكمة اليوم",
    val isOnlineSynced: Boolean = false
)

data class DailyWisdomPack(
    val dateKey: String,
    val offsetIndex: Int = 0,
    val syncedFromInternet: Boolean = false,
    val lastSyncMillis: Long = 0L,
    val hijriDateLabelAr: String = "",
    val item: DailyWisdomItem
)

data class DailyWisdomUiState(
    val dateKey: String = "",
    val offsetIndex: Int = 0,
    val syncedFromInternet: Boolean = false,
    val lastSyncMillis: Long = 0L,
    val hijriDateLabelAr: String = "",
    val isRefreshing: Boolean = false,
    val statusMessageAr: String? = null,
    val item: DailyWisdomItem = DailyWisdomCatalog.curatedWisdoms.first()
)

object DailyWisdomCatalog {
    val curatedWisdoms: List<DailyWisdomItem> = listOf(
        DailyWisdomItem(
            id = "w_01",
            titleAr = "حكمة في الرضا والطمأنينة",
            wisdomTextAr = "مَنْ رَضِيَ بقضاء اللهِ أَرْضَاهُ اللهُ بجمالِ قَدَرِهِ، وجعلَ في قلبهِ سَكِينَةً لا تَغِيب.",
            sourceAr = "مأثورة إيمانية",
            lessonAr = "الرضا بالله وتدبيره يبدّل القلق طمأنينةً ويفتح أبواب الفرج القريب.",
            categoryAr = "تزكية النفس"
        ),
        DailyWisdomItem(
            id = "w_02",
            titleAr = "أحب الأعمال إلى الله",
            wisdomTextAr = "أَدْوَمُ الأعمالِ عند اللهِ ما داومَ عليهِ العبدُ وإن قَلَّ؛ فالقليلُ الدائمُ يَغْلِبُ الكثيرَ المُنْقَطِع.",
            sourceAr = "مستفاد من حديث أم المؤمنين عائشة رضي الله عنها • متفق عليه",
            lessonAr = "حافظ على وردٍ يوميٍ ثابت من القرآن والذكر ولو كان يسيراً.",
            categoryAr = "من هدي النبوة"
        ),
        DailyWisdomItem(
            id = "w_03",
            titleAr = "الكلمة الطيبة صدقة",
            wisdomTextAr = "اجعلْ لسانَكَ مَفْتَاحاً للخيرِ؛ فالكلمةُ الطيبةُ تُطَيِّبُ القلوبَ وتُكتَبُ لكَ عند اللهِ صَدَقَة.",
            sourceAr = "متفق عليه",
            lessonAr = "كلمةُ تشجيعٍ أو دعاءٌ صادق لأخيك قد ترفع همّاً وتُجبر خاطراً.",
            categoryAr = "حسن الخلق"
        ),
        DailyWisdomItem(
            id = "w_04",
            titleAr = "التقوى ومفتاح المخارج",
            wisdomTextAr = "﴿وَمَن يَتَّقِ اللَّهَ يَجْعَل لَّهُ مَخْرَجًا ۝ وَيَرْزُقْهُ مِنْ حَيْثُ لَا يَحْتَسِبُ﴾.",
            sourceAr = "سورة الطلاق • الآيتان 2-3",
            lessonAr = "مراقبة الله في السر والعلن تفتح للإنسان أبواب الرزق واليسر من حيث لا يتوقع.",
            categoryAr = "تدبر قرآني"
        ),
        DailyWisdomItem(
            id = "w_05",
            titleAr = "اغتنام الأوقات",
            wisdomTextAr = "الوقتُ أنفَسُ ما عُنِيتَ بحفظهِ، وأراهُ أسهلَ ما عليكَ يضيعُ؛ فاجعل ليومكَ أثراً باقياً.",
            sourceAr = "حكمة مأثورة للوزير ابن هبيرة",
            lessonAr = "تنظيم اليوم حول مواقيت الصلاة يبارك في الساعات والأعمال.",
            categoryAr = "إدارة الوقت"
        ),
        DailyWisdomItem(
            id = "w_06",
            titleAr = "النية الصادقة",
            wisdomTextAr = "العاداتُ تَصيرُ بالنيةِ الصالحةِ عباداتٍ؛ فأصلحْ نيتكَ في سعيكَ وعملك يباركِ اللهُ لكَ.",
            sourceAr = "مستفاد من حديث: إنما الأعمال بالنيات • متفق عليه",
            lessonAr = "احتسب عند الله خطواتك في طلب الرزق وخدمة أهلك وإتقان عملك.",
            categoryAr = "من هدي النبوة"
        ),
        DailyWisdomItem(
            id = "w_07",
            titleAr = "الأثر الطيب للذكر",
            wisdomTextAr = "﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾؛ كلما زاد القلبُ ذكراً سكنت مخاوفهُ واستنار دربه.",
            sourceAr = "سورة الرعد • الآية 28",
            lessonAr = "لا تهجر الاستغفار والصلاة على النبي ﷺ في فراغك وتنقلاتك.",
            categoryAr = "تدبر قرآني"
        ),
        DailyWisdomItem(
            id = "w_08",
            titleAr = "الرفق ما كان في شيء إلا زانه",
            wisdomTextAr = "إنَّ الرفقَ لا يكونُ في شيءٍ إلا زانهُ، ولا يُنزعُ من شيءٍ إلا شانهُ؛ فكن هيّناً ليّناً قريباً.",
            sourceAr = "رواه مسلم",
            lessonAr = "اللين والابتسامة والحلم في التعامل تفتح مغاليق القلوب.",
            categoryAr = "من هدي النبوة"
        ),
        DailyWisdomItem(
            id = "w_09",
            titleAr = "بركة البكور",
            wisdomTextAr = "بورِك لأمتي في بكورها؛ ففي ساعات الفجر الأولى صفاءُ الذهن وبركةُ الرزق والتوفيق.",
            sourceAr = "رواه أبو داود والترمذي",
            lessonAr = "ابدأ يومك بصلاة الفجر وأذكار الصباح وتلاوة صفحة من كتاب الله.",
            categoryAr = "الهمة والعمل"
        ),
        DailyWisdomItem(
            id = "w_10",
            titleAr = "الصبر الجميل",
            wisdomTextAr = "ما أُعطي أحدٌ عطاءً خيراً وأوسعَ من الصبر؛ فمع كل عُسرٍ يُسرانِ بإذن الله.",
            sourceAr = "متفق عليه • سورة الشرح",
            lessonAr = "اثبت عند الشدائد، فإن الفرج مقرون بالصبر وحسن الظن بالله.",
            categoryAr = "الصبر واليقين"
        ),
        DailyWisdomItem(
            id = "w_11",
            titleAr = "جبر الخواطر",
            wisdomTextAr = "أحبُّ الناسِ إلى اللهِ أنفعُهم للناس، وأحبُّ الأعمالِ سرورٌ تُدخلهُ على مسلم.",
            sourceAr = "رواه الطبراني وحسنه الألباني",
            lessonAr = "سؤالٌ صادق أو قضاءُ حاجة أو كلمةٌ طيبة تصنع فرقاً عظيماً في يوم غيرك.",
            categoryAr = "التكافل"
        ),
        DailyWisdomItem(
            id = "w_12",
            titleAr = "قوة الاستغفار",
            wisdomTextAr = "من لزمَ الاستغفارَ جعلَ اللهُ لهُ من كلِّ همٍّ فرجاً، ومن كلِّ ضيقٍ مخرجاً، ورزقهُ من حيث لا يحتسب.",
            sourceAr = "مأثور في فضل الاستغفار",
            lessonAr = "اجعل «أستغفر الله العظيم وأتوب إليه» رفيقاً لقلبك ولسانك اليوم.",
            categoryAr = "الذكر والدعاء"
        ),
        DailyWisdomItem(
            id = "w_13",
            titleAr = "الصدق منجاة",
            wisdomTextAr = "عليكم بالصدقِ فإن الصدقَ يهدي إلى البرِّ، وإن البرَّ يهدي إلى الجنة.",
            sourceAr = "متفق عليه",
            lessonAr = "الصدق في القول والوعد والمعاملة يورث الهيبة والبركة والطمأنينة.",
            categoryAr = "حسن الخلق"
        ),
        DailyWisdomItem(
            id = "w_14",
            titleAr = "شكر النعم",
            wisdomTextAr = "﴿لَئِن شَكَرْتُمْ لَأَزِيدَنَّكُمْ﴾؛ الشكرُ قيدُ النعمِ الموجودةِ وصيدُ النعمِ المفقودة.",
            sourceAr = "سورة إبراهيم • الآية 7",
            lessonAr = "تأمّل ثلاث نعم تعيشها الآن واحمد الله عليها بقلبك ولسانك.",
            categoryAr = "الشكر والحمد"
        ),
        DailyWisdomItem(
            id = "w_15",
            titleAr = "العفو والتسامح",
            wisdomTextAr = "ما زادَ اللهُ عبداً بعفوٍ إلا عزّاً، وما تواضعَ أحدٌ للهِ إلا رفعهُ الله.",
            sourceAr = "رواه مسلم",
            lessonAr = "التجاوز عن الهفوات يطهّر القلب من الضغينة ويرفع منزلة المؤمن.",
            categoryAr = "سلامة الصدر"
        ),
        DailyWisdomItem(
            id = "w_16",
            titleAr = "القرآن ربيع القلوب",
            wisdomTextAr = "من أراد أن يكلّمَهُ اللهُ فليقرأ القرآن، فإن فيه شفاءَ الصدورِ ونورَ البصائر.",
            sourceAr = "أثر السلف في فضل القرآن",
            lessonAr = "اجعل لنفسك حظاً يومياً من القراءة بالتدبر والسكينة.",
            categoryAr = "القرآن الكريم"
        ),
        DailyWisdomItem(
            id = "w_17",
            titleAr = "المبادرة إلى الصلاة",
            wisdomTextAr = "إذا أذّنَ المؤذنُ فلبِّ نداءَ ربك؛ ففي الصلاةِ راحةُ المتعبين وأنسُ الموحدين.",
            sourceAr = "أرحنا بها يا بلال",
            lessonAr = "الصلاة على وقتها تمنح اليوم نظاماً وبركةً وانشراحاً في الصدر.",
            categoryAr = "أحكام وآداب"
        ),
        DailyWisdomItem(
            id = "w_18",
            titleAr = "حسن الظن بالله",
            wisdomTextAr = "أنا عند ظنِّ عبدي بي؛ فأحسنْ ظنكَ بربك في دعائك ورجائك، فإن خزائنهُ لا تنفد.",
            sourceAr = "حديث قدسي • متفق عليه",
            lessonAr = "ادعُ الله وأنت موقن بالإجابة والخير في كل اختيار يختاره لك.",
            categoryAr = "اليقين بالله"
        ),
        DailyWisdomItem(
            id = "w_19",
            titleAr = "العلم والعمل",
            wisdomTextAr = "قيمةُ كلِّ امرئٍ ما يُحسنه، وزينةُ العلمِ العملُ به والتواضعُ للناس.",
            sourceAr = "مأثور عن أمير المؤمنين علي بن أبي طالب رضي الله عنه",
            lessonAr = "طبّق كل فائدة أو آية تتعلمها اليوم ولو بخطوة عملية واحدة.",
            categoryAr = "العلم والحكمة"
        ),
        DailyWisdomItem(
            id = "w_20",
            titleAr = "بر الوالدين",
            wisdomTextAr = "برُّ الوالدينِ بابُ الجنةِ الأوسط؛ فبِرُّهما ورضاهما يُفتحان لك أبواب السعادة في الدنيا والآخرة.",
            sourceAr = "حديث شريف • رواه الترمذي",
            lessonAr = "بادر اليوم بتواصلٍ لطيف أو دعاءٍ صادق لوالديك بالرحمة والعافية.",
            categoryAr = "البر والصلة"
        ),
        DailyWisdomItem(
            id = "w_21",
            titleAr = "ترك ما لا يعني",
            wisdomTextAr = "من حُسنِ إسلامِ المرءِ تركُهُ ما لا يعنيهِ؛ فاشتغل بما ينفعُ دينكَ ودنياك.",
            sourceAr = "حديث شريف • الأربعون النووية",
            lessonAr = "حفظ اللسان والوقت عن فضول الكلام يورث الصفاء والوقار.",
            categoryAr = "تزكية النفس"
        ),
        DailyWisdomItem(
            id = "w_22",
            titleAr = "الصدقة تطفئ الخطيئة",
            wisdomTextAr = "الصدقةُ لا تنقصُ من مالٍ، بل تباركُ في الرزق وتدفعُ البلاء وتظلُّ صاحبَها يوم القيامة.",
            sourceAr = "رواه مسلم",
            lessonAr = "تصدق ولو بيسير أو ابتسامة صادقة أو إطعام طير في يومك.",
            categoryAr = "البذل والعطاء"
        ),
        DailyWisdomItem(
            id = "w_23",
            titleAr = "التوكل مع الأخذ بالأسباب",
            wisdomTextAr = "﴿فَإِذَا عَزَمْتَ فَتَوَكَّلْ عَلَى اللَّهِ﴾؛ أتقن عملكَ وأسبابكَ ثم سلّمِ النتائجَ للهِ مطمئناً.",
            sourceAr = "سورة آل عمران • الآية 159",
            lessonAr = "التوكل الحق يجمع بين السعي الجاد والاعتماد القلبي الكامل على الله.",
            categoryAr = "التوكل"
        ),
        DailyWisdomItem(
            id = "w_24",
            titleAr = "الرفقة الصالحة",
            wisdomTextAr = "المرءُ على دينِ خليلهِ؛ فاصحبْ مَنْ يُذكّركَ بالله حالُه، ويدلكَ على الخيرِ مقالُه.",
            sourceAr = "رواه أبو داود والترمذي",
            lessonAr = "الصحبة الطيبة عونٌ على الثبات والارتقاء في الأخلاق.",
            categoryAr = "الأخوة في الله"
        ),
        DailyWisdomItem(
            id = "w_25",
            titleAr = "الدعاء سلاح المؤمن",
            wisdomTextAr = "﴿وَإِذَا سَأَلَكَ عِبَادِي عَنِّي فَإِنِّي قَرِيبٌ أُجِيبُ دَعْوَةَ الدَّاعِ إِذَا دَعَانِ﴾.",
            sourceAr = "سورة البقرة • الآية 186",
            lessonAr = "ناجِ ربك في سجودك وبين الأذان والإقامة بما في قلبك من آمال.",
            categoryAr = "الدعاء"
        ),
        DailyWisdomItem(
            id = "w_26",
            titleAr = "الغنى غنى النفس",
            wisdomTextAr = "ليس الغنى عن كثرةِ العَرَض، ولكنَّ الغنى غنى النفسِ القانعةِ الراضية.",
            sourceAr = "متفق عليه",
            lessonAr = "القناعة تجعل القليل كثيراً وتغني القلب عن الحسد والتطلع.",
            categoryAr = "القناعة"
        ),
        DailyWisdomItem(
            id = "w_27",
            titleAr = "العدل والإحسان",
            wisdomTextAr = "﴿ادْفَعْ بِالَّتِي هِيَ أَحْسَنُ فَإِذَا الَّذِي بَيْنَكَ وَبَيْنَهُ عَدَاوَةٌ كَأَنَّهُ وَلِيٌّ حَمِيمٌ﴾.",
            sourceAr = "سورة فصلت • الآية 34",
            lessonAr = "مقابلة الإساءة بالإحسان ترفع قدرك وتطفئ نار الخلافات.",
            categoryAr = "تدبر قرآني"
        ),
        DailyWisdomItem(
            id = "w_28",
            titleAr = "الأمل وعدم القنوط",
            wisdomTextAr = "لا تيأس إذا تعثرت خطواتكَ، فرحمةُ الله أوسعُ من كل ذنبٍ وأقربُ من كل كرب.",
            sourceAr = "مستفاد من سورة الزمر: 53",
            lessonAr = "جدّد التوبة والأمل كل صباح؛ فباب الله مفتوح لا يُغلق.",
            categoryAr = "الرجاء بالله"
        ),
        DailyWisdomItem(
            id = "w_29",
            titleAr = "حفظ اللسان",
            wisdomTextAr = "من كان يؤمنُ باللهِ واليومِ الآخر فليقلْ خيراً أو ليصمتْ؛ فالصمتُ عن السوء حكمة.",
            sourceAr = "متفق عليه",
            lessonAr = "زِن الكلمة قبل نطقها: هل فيها أجر أو نفع أو جبر خاطر؟",
            categoryAr = "آداب الإسلام"
        ),
        DailyWisdomItem(
            id = "w_30",
            titleAr = "قيام الليل شرف المؤمن",
            wisdomTextAr = "سهامُ الليلِ لا تخطئ؛ ركعتان في جوف الليل أو قبل الفجر تغسل الهموم وتنير القلب.",
            sourceAr = "مأثور في فضل القيام والوتر",
            lessonAr = "لا تنم قبل أن تصلي الوتر ولو بركعة واحدة خالصة لله.",
            categoryAr = "العبادة"
        )
    )
}

class DailyWisdomRepository(
    private val context: Context,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
) {
    private val cacheFile: File
        get() = File(context.filesDir, CACHE_FILE_NAME)

    fun loadCachedPack(): DailyWisdomPack? {
        val file = cacheFile
        if (!file.exists()) return null
        return runCatching {
            jsonToCache(file.readText(Charsets.UTF_8))
        }.getOrNull()
    }

    fun saveCachedPack(pack: DailyWisdomPack) {
        runCatching {
            cacheFile.writeText(cacheToJson(pack), Charsets.UTF_8)
        }
    }

    suspend fun loadOrGenerateDailyWisdom(
        dateKey: String,
        offsetIndex: Int = 0
    ): DailyWisdomPack = withContext(Dispatchers.IO) {
        val cached = loadCachedPack()
        if (cached != null && cached.dateKey == dateKey && cached.offsetIndex == offsetIndex) {
            return@withContext cached
        }
        val offline = generateOfflineDailyWisdom(dateKey = dateKey, offsetIndex = offsetIndex)
        saveCachedPack(offline)
        offline
    }

    fun generateOfflineDailyWisdom(
        dateKey: String,
        offsetIndex: Int = 0
    ): DailyWisdomPack {
        val list = DailyWisdomCatalog.curatedWisdoms
        val baseSeed = DailyIslamicQuizRepository.seedFor(dateKey, offsetIndex)
        val index = (abs(baseSeed) % list.size.toLong()).toInt()
        val chosen = list[index]
        return DailyWisdomPack(
            dateKey = dateKey,
            offsetIndex = offsetIndex,
            syncedFromInternet = false,
            lastSyncMillis = 0L,
            hijriDateLabelAr = "",
            item = chosen
        )
    }

    /**
     * Fetches a fresh live wisdom for [dateKey] when internet is connected,
     * alternating between inspiring Quranic tadabbur verses (AlQuran Cloud) and
     * authentic Prophetic wisdoms (Nawawi Hadith API) plus today's Hijri date (AlAdhan).
     */
    suspend fun syncDailyWisdomFromInternet(
        dateKey: String,
        offsetIndex: Int = 0
    ): Result<DailyWisdomPack> = withContext(Dispatchers.IO) {
        runCatching {
            var hijriDateLabel = ""
            runCatching {
                val hijriRaw = executeGet("https://api.aladhan.com/v1/gToH")
                if (!hijriRaw.isNullOrBlank()) {
                    hijriDateLabel = DailyIslamicQuizRepository.parseAlAdhanHijriLabel(hijriRaw)
                }
            }

            val seed = abs(DailyIslamicQuizRepository.seedFor(dateKey, offsetIndex))
            val preferHadith = (seed % 2L) == 1L

            var liveWisdom: DailyWisdomItem? = null

            if (preferHadith) {
                liveWisdom = fetchOnlineHadithWisdom(dateKey, offsetIndex, seed)
                    ?: fetchOnlineQuranWisdom(dateKey, offsetIndex, seed)
            } else {
                liveWisdom = fetchOnlineQuranWisdom(dateKey, offsetIndex, seed)
                    ?: fetchOnlineHadithWisdom(dateKey, offsetIndex, seed)
            }

            val resolvedItem = liveWisdom ?: error("تعذّر تحديث الحكمة من الإنترنت الآن")
            val pack = DailyWisdomPack(
                dateKey = dateKey,
                offsetIndex = offsetIndex,
                syncedFromInternet = true,
                lastSyncMillis = System.currentTimeMillis(),
                hijriDateLabelAr = hijriDateLabel,
                item = resolvedItem
            )
            saveCachedPack(pack)
            pack
        }
    }

    private fun fetchOnlineQuranWisdom(
        dateKey: String,
        offsetIndex: Int,
        seed: Long
    ): DailyWisdomItem? {
        val inspiringGlobalAyahs = listOf(
            186 + 7,   // 2:186
            286 + 7,   // 2:286
            452,       // 3:159
            1735,      // 13:28
            1764,      // 14:7
            1990,      // 16:97
            2920,      // 25:74
            3510,      // 31:17
            4111,      // 39:53
            4252,      // 41:34
            5218,      // 65:2-3
            5965,      // 94:5-6
            6125       // 103:1-3
        )
        val pickedAyah = inspiringGlobalAyahs[(seed % inspiringGlobalAyahs.size.toLong()).toInt()]
        val raw = runCatching {
            executeGet("https://api.alquran.cloud/v1/ayah/$pickedAyah/quran-simple")
        }.getOrNull() ?: return null
        return parseAlQuranWisdom(raw, dateKey, offsetIndex)
    }

    private fun fetchOnlineHadithWisdom(
        dateKey: String,
        offsetIndex: Int,
        seed: Long
    ): DailyWisdomItem? {
        val raw = runCatching {
            executeGet("https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ara-nawawi.min.json")
        }.getOrNull() ?: return null
        return parseNawawiWisdom(raw, dateKey, offsetIndex, seed)
    }

    private fun executeGet(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .get()
            .build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) null else response.body?.string()
        }
    }

    companion object {
        private const val CACHE_FILE_NAME = "daily_wisdom_cache.json"

        fun parseAlQuranWisdom(
            rawJson: String,
            dateKey: String,
            offsetIndex: Int = 0
        ): DailyWisdomItem? = runCatching {
            val root = JSONObject(rawJson)
            if (root.optInt("code") != 200) return null
            val data = root.optJSONObject("data") ?: return null
            val text = data.optString("text").trim()
            val numberInSurah = data.optInt("numberInSurah")
            val juz = data.optInt("juz", 1)
            val surahObj = data.optJSONObject("surah") ?: return null
            val surahNum = surahObj.optInt("number", 0)
            val catalogName = QuranCatalog.surahs.firstOrNull { it.number == surahNum }?.nameAr
            val surahName = catalogName
                ?: surahObj.optString("name").removePrefix("سُورَةُ ").removePrefix("سورة ").trim()
            if (text.isBlank() || surahName.isBlank()) return null

            DailyWisdomItem(
                id = "online_quran_wisdom_${dateKey}_$offsetIndex",
                titleAr = "حكمة وتدبر من كتاب الله",
                wisdomTextAr = "﴿$text﴾",
                sourceAr = "سورة $surahName • الآية $numberInSurah (الجزء $juz)",
                lessonAr = "آيةٌ متجددة ليومك من القرآن الكريم تدعو إلى السكينة والعمل الصالح وحسن التوكل.",
                categoryAr = "تدبر قرآني (محدّثة)",
                isOnlineSynced = true
            )
        }.getOrNull()

        fun parseNawawiWisdom(
            rawJson: String,
            dateKey: String,
            offsetIndex: Int,
            seed: Long
        ): DailyWisdomItem? = runCatching {
            val arr = JSONObject(rawJson).optJSONArray("hadiths") ?: return null
            val validList = mutableListOf<Pair<Int, String>>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val num = obj.optInt("hadithnumber", i + 1)
                val fullText = obj.optString("text").trim().replace(Regex("\\s+"), " ")
                val start = fullText.indexOf('«').takeIf { it >= 0 }
                    ?: fullText.indexOf('"').takeIf { it >= 0 }
                    ?: fullText.indexOf(':').takeIf { it in 8..90 }?.plus(1)
                    ?: continue
                val quote = fullText.substring(start).trim()
                if (quote.length in 30..240) {
                    validList.add(num to quote)
                }
            }
            if (validList.isEmpty()) return null
            val chosen = validList[(abs(seed) % validList.size.toLong()).toInt()]
            DailyWisdomItem(
                id = "online_hadith_wisdom_${dateKey}_$offsetIndex",
                titleAr = "حكمة نبوية متجددة",
                wisdomTextAr = chosen.second,
                sourceAr = "الأربعون النووية • الحديث رقم ${chosen.first}",
                lessonAr = "هديٌ نبويٌ جامع يربّي النفس على الإخلاص والرفق وحسن معاملة الناس.",
                categoryAr = "حكمة نبوية (محدّثة)",
                isOnlineSynced = true
            )
        }.getOrNull()

        fun parseRemoteWisdomJson(rawJson: String): DailyWisdomItem? = runCatching {
            val trimmed = rawJson.trim()
            val obj = if (trimmed.startsWith("[")) {
                JSONArray(trimmed).optJSONObject(0) ?: return null
            } else {
                JSONObject(trimmed)
            }
            val text = obj.optString("wisdomTextAr").trim()
            if (text.isEmpty()) return null
            DailyWisdomItem(
                id = obj.optString("id", "remote_wisdom"),
                titleAr = obj.optString("titleAr", "حكمة اليوم"),
                wisdomTextAr = text,
                sourceAr = obj.optString("sourceAr", "مأثورة"),
                lessonAr = obj.optString("lessonAr"),
                categoryAr = obj.optString("categoryAr", "حكمة اليوم"),
                isOnlineSynced = obj.optBoolean("isOnlineSynced", true)
            )
        }.getOrNull()

        fun cacheToJson(pack: DailyWisdomPack): String {
            val root = JSONObject()
            root.put("dateKey", pack.dateKey)
            root.put("offsetIndex", pack.offsetIndex)
            root.put("syncedFromInternet", pack.syncedFromInternet)
            root.put("lastSyncMillis", pack.lastSyncMillis)
            root.put("hijriDateLabelAr", pack.hijriDateLabelAr)
            val itemObj = JSONObject()
            itemObj.put("id", pack.item.id)
            itemObj.put("titleAr", pack.item.titleAr)
            itemObj.put("wisdomTextAr", pack.item.wisdomTextAr)
            itemObj.put("sourceAr", pack.item.sourceAr)
            itemObj.put("lessonAr", pack.item.lessonAr)
            itemObj.put("categoryAr", pack.item.categoryAr)
            itemObj.put("isOnlineSynced", pack.item.isOnlineSynced)
            root.put("item", itemObj)
            return root.toString()
        }

        fun jsonToCache(rawJson: String): DailyWisdomPack? = runCatching {
            val root = JSONObject(rawJson)
            val dateKey = root.optString("dateKey").trim()
            val itemObj = root.optJSONObject("item") ?: return null
            val item = parseRemoteWisdomJson(itemObj.toString()) ?: return null
            if (dateKey.isEmpty()) return null
            DailyWisdomPack(
                dateKey = dateKey,
                offsetIndex = root.optInt("offsetIndex", 0),
                syncedFromInternet = root.optBoolean("syncedFromInternet", false),
                lastSyncMillis = root.optLong("lastSyncMillis", 0L),
                hijriDateLabelAr = root.optString("hijriDateLabelAr"),
                item = item
            )
        }.getOrNull()
    }
}
