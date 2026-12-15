package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.MuezzinCatalog
import com.example.ui.theme.AmiriFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MosqueShowcasePhoto(
    @DrawableRes val drawableResId: Int,
    val titleAr: String
)

data class AdhanVoiceCue(
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val sectionLabel: String = "نداء الأذان"
)

object AdhanVisualCatalog {
    val modernMosquePhotos: List<MosqueShowcasePhoto> = listOf(
        MosqueShowcasePhoto(R.drawable.img_mosque_modern_white, "الجامع الأبيض المعاصر"),
        MosqueShowcasePhoto(R.drawable.img_mosque_futuristic_glass, "عمارة المساجد الحديثة المضيئة"),
        MosqueShowcasePhoto(R.drawable.img_mosque_cairo_citadel, "مساجد القاهرة المضيئة"),
        MosqueShowcasePhoto(R.drawable.img_mosque_makkah_haram, "رحاب الحرم المكي المبارك"),
        MosqueShowcasePhoto(R.drawable.img_mosque_madinah_canopy, "رحاب المظلات النبوية المضيئة"),
        MosqueShowcasePhoto(R.drawable.img_mosque_sheikh_zayed, "جامع الشيخ زايد الكبير"),
        MosqueShowcasePhoto(R.drawable.img_mosque_aqsa_dome, "المسجد الأقصى وقبة الصخرة"),
        MosqueShowcasePhoto(R.drawable.img_mosque_istanbul_blue, "الجامع الأزرق بإسطنبول"),
        MosqueShowcasePhoto(R.drawable.img_mosque_hassan_ii, "مسجد الحسن الثاني بالدار البيضاء"),
        MosqueShowcasePhoto(R.drawable.img_mosque_qatar_modern, "الجامع الحديث ذو الأقواس المضيئة")
    )

    fun phrasesForPrayer(isFajr: Boolean): List<String> = buildList {
        add("اللَّهُ أَكْبَرُ ، اللَّهُ أَكْبَرُ")
        add("اللَّهُ أَكْبَرُ ، اللَّهُ أَكْبَرُ")
        add("أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ")
        add("أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ")
        add("أَشْهَدُ أَنَّ مُحَمَّدًا رَسُولُ اللَّهِ")
        add("أَشْهَدُ أَنَّ مُحَمَّدًا رَسُولُ اللَّهِ")
        add("حَيَّ عَلَى الصَّلَاةِ")
        add("حَيَّ عَلَى الصَّلَاةِ")
        add("حَيَّ عَلَى الْفَلَاحِ")
        add("حَيَّ عَلَى الْفَلَاحِ")
        if (isFajr) {
            add("الصَّلَاةُ خَيْرٌ مِنَ النَّوْمِ")
            add("الصَّلَاةُ خَيْرٌ مِنَ النَّوْمِ")
        }
        add("اللَّهُ أَكْبَرُ ، اللَّهُ أَكْبَرُ")
        add("لَا إِلَهَ إِلَّا اللَّهُ")
    }

    /**
     * Vocal cue timeline derived from the actual vocal/silence envelope of the bundled
     * Standard Adhan recording (`adhan_default_full.mp3`, 173s). Silent pauses stay unmapped
     * so text only appears when the muezzin's voice is reciting.
     */
    val standardDefaultVocalCues: List<AdhanVoiceCue> = listOf(
        AdhanVoiceCue(2_050L, 15_970L, "اللَّهُ أَكْبَرُ ، اللَّهُ أَكْبَرُ", "التكبير الأول"),
        AdhanVoiceCue(17_950L, 36_490L, "اللَّهُ أَكْبَرُ ، اللَّهُ أَكْبَرُ", "التكبير الثاني"),
        AdhanVoiceCue(37_840L, 49_490L, "أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ", "الشهادة الأولى"),
        AdhanVoiceCue(50_100L, 65_540L, "أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ", "الشهادة الأولى"),
        AdhanVoiceCue(66_210L, 81_170L, "أَشْهَدُ أَنَّ مُحَمَّدًا رَسُولُ اللَّهِ", "الشهادة الثانية"),
        AdhanVoiceCue(82_030L, 95_470L, "أَشْهَدُ أَنَّ مُحَمَّدًا رَسُولُ اللَّهِ", "الشهادة الثانية"),
        AdhanVoiceCue(96_040L, 105_840L, "حَيَّ عَلَى الصَّلَاةِ", "النداء إلى الصلاة"),
        AdhanVoiceCue(106_870L, 122_990L, "حَيَّ عَلَى الصَّلَاةِ", "النداء إلى الصلاة"),
        AdhanVoiceCue(124_190L, 133_620L, "حَيَّ عَلَى الْفَلَاحِ", "النداء إلى الفلاح"),
        AdhanVoiceCue(134_730L, 146_790L, "حَيَّ عَلَى الْفَلَاحِ", "النداء إلى الفلاح"),
        AdhanVoiceCue(147_950L, 158_130L, "اللَّهُ أَكْبَرُ ، اللَّهُ أَكْبَرُ", "الختام"),
        AdhanVoiceCue(158_725L, 170_610L, "لَا إِلَهَ إِلَّا اللَّهُ", "كلمة التوحيد")
    )

    /**
     * Vocal cue timeline derived from the actual vocal/silence envelope of the bundled
     * Fajr Adhan recording (`adhan_default_fajr.mp3`, 249s, including Tathwib).
     */
    val fajrDefaultVocalCues: List<AdhanVoiceCue> = listOf(
        AdhanVoiceCue(220L, 15_635L, "اللَّهُ أَكْبَرُ ، اللَّهُ أَكْبَرُ", "التكبير الأول"),
        AdhanVoiceCue(17_835L, 31_835L, "اللَّهُ أَكْبَرُ ، اللَّهُ أَكْبَرُ", "التكبير الثاني"),
        AdhanVoiceCue(34_455L, 46_894L, "أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ", "الشهادة الأولى"),
        AdhanVoiceCue(48_023L, 65_501L, "أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ", "الشهادة الأولى"),
        AdhanVoiceCue(67_217L, 79_710L, "أَشْهَدُ أَنَّ مُحَمَّدًا رَسُولُ اللَّهِ", "الشهادة الثانية"),
        AdhanVoiceCue(81_636L, 99_025L, "أَشْهَدُ أَنَّ مُحَمَّدًا رَسُولُ اللَّهِ", "الشهادة الثانية"),
        AdhanVoiceCue(100_743L, 116_678L, "حَيَّ عَلَى الصَّلَاةِ", "النداء إلى الصلاة"),
        AdhanVoiceCue(118_379L, 136_294L, "حَيَّ عَلَى الصَّلَاةِ", "النداء إلى الصلاة"),
        AdhanVoiceCue(137_870L, 154_867L, "حَيَّ عَلَى الْفَلَاحِ", "النداء إلى الفلاح"),
        AdhanVoiceCue(155_890L, 174_392L, "حَيَّ عَلَى الْفَلَاحِ", "النداء إلى الفلاح"),
        AdhanVoiceCue(178_195L, 192_511L, "الصَّلَاةُ خَيْرٌ مِنَ النَّوْمِ", "التثويب للفجر"),
        AdhanVoiceCue(194_715L, 210_927L, "الصَّلَاةُ خَيْرٌ مِنَ النَّوْمِ", "التثويب للفجر"),
        AdhanVoiceCue(212_879L, 227_420L, "اللَّهُ أَكْبَرُ ، اللَّهُ أَكْبَرُ", "الختام"),
        AdhanVoiceCue(228_480L, 242_633L, "لَا إِلَهَ إِلَّا اللَّهُ", "كلمة التوحيد")
    )

    fun cuesForPlayback(
        muezzinId: String,
        isFajr: Boolean,
        isShortMode: Boolean,
        durationMs: Long
    ): List<AdhanVoiceCue> {
        if (isShortMode || muezzinId == "builtin_takbir_chime" || muezzinId == "builtin_hijaz_chime" || (durationMs in 1L..16_000L)) {
            val isGentleTakbir = !isShortMode && muezzinId == "builtin_hijaz_chime"
            val defaultDur = if (isGentleTakbir) 13_662L else 9_927L
            val end = (durationMs.takeIf { it > 600L } ?: defaultDur) - 180L
            val text = if (isGentleTakbir) "اللَّهُ أَكْبَرُ ، اللَّهُ أَكْبَرُ" else "حَيَّ عَلَى الْفَلَاحِ"
            val label = if (isGentleTakbir) "التكبير الأول" else "النداء إلى الفلاح"
            return listOf(AdhanVoiceCue(120L, end.coerceAtLeast(450L), text, label))
        }

        return when (muezzinId) {
            MuezzinCatalog.DEFAULT_FAJR_ADHAN_ID -> fajrDefaultVocalCues
            MuezzinCatalog.DEFAULT_ADHAN_ID -> standardDefaultVocalCues
            else -> {
                val phrases = phrasesForPrayer(isFajr)
                val safeTotal = if (durationMs >= 20_000L) durationMs else 175_000L
                val leadSilenceMs = 1_200L
                val tailSilenceMs = 1_500L
                val usableMs = (safeTotal - leadSilenceMs - tailSilenceMs).coerceAtLeast(phrases.size * 2_000L)
                val slotMs = usableMs / phrases.size
                val breathGapMs = (slotMs * 0.08).toLong().coerceIn(350L, 950L)

                phrases.mapIndexed { index, phrase ->
                    val start = leadSilenceMs + index * slotMs
                    val end = (start + slotMs - breathGapMs).coerceAtLeast(start + 1_200L)
                    AdhanVoiceCue(
                        startMs = start,
                        endMs = end,
                        text = phrase,
                        sectionLabel = sectionLabelForPhrase(phrase)
                    )
                }
            }
        }
    }

    fun resolveSyncedCue(
        muezzinId: String,
        isFajr: Boolean,
        isShortMode: Boolean,
        positionMs: Long,
        durationMs: Long
    ): AdhanVoiceCue? {
        val cues = cuesForPlayback(
            muezzinId = muezzinId,
            isFajr = isFajr,
            isShortMode = isShortMode,
            durationMs = durationMs
        )
        return cues.firstOrNull { positionMs in it.startMs..it.endMs }
    }

    private fun sectionLabelForPhrase(phrase: String): String = when {
        phrase.contains("النَّوْمِ") -> "التثويب للفجر"
        phrase.contains("الصَّلَاةِ") -> "النداء إلى الصلاة"
        phrase.contains("الْفَلَاحِ") -> "النداء إلى الفلاح"
        phrase.contains("مُحَمَّدًا") -> "الشهادة الثانية"
        phrase.contains("أَشْهَدُ") -> "الشهادة الأولى"
        phrase.contains("أَكْبَرُ") -> "التكبير"
        else -> "كلمة التوحيد"
    }
}

@Composable
fun AdhanOverlayContent(
    prayerName: String,
    muezzinName: String,
    isFajr: Boolean,
    onCloseAdhan: () -> Unit,
    isAudioPlaying: Boolean = true,
    audioPositionMs: Long = 2_500L,
    audioDurationMs: Long = 173_053L,
    muezzinId: String = MuezzinCatalog.DEFAULT_ADHAN_ID,
    isShortMode: Boolean = false,
    alarmVolumePercent: Int = 85,
    onRaiseAlarmVolume: () -> Unit = {},
    onLowerAlarmVolume: () -> Unit = {},
    onSetAlarmVolumePercent: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val photos = AdhanVisualCatalog.modernMosquePhotos
    var activePhotoIndex by remember { mutableIntStateOf(0) }

    val currentTimeText = remember {
        SimpleDateFormat("hh:mm a", Locale("ar")).format(Date())
    }

    // Smooth cinematic photo rotation across iconic mosques
    LaunchedEffect(Unit) {
        while (true) {
            delay(8_500L)
            activePhotoIndex = (activePhotoIndex + 1) % photos.size
        }
    }

    // Smooth continuous Ken Burns camera motion (zoom + subtle pan + ambient twilight glow)
    val motionTransition = rememberInfiniteTransition(label = "mosque_cinematic_motion")
    val kenBurnsScale by motionTransition.animateFloat(
        initialValue = 1.02f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ken_burns_scale"
    )
    val kenBurnsDriftX by motionTransition.animateFloat(
        initialValue = -22f,
        targetValue = 22f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ken_burns_drift_x"
    )
    val kenBurnsDriftY by motionTransition.animateFloat(
        initialValue = -14f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ken_burns_drift_y"
    )
    val ambientGlowPulse by motionTransition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.58f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4_800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_glow_pulse"
    )
    val voiceEqualizerPhase by motionTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "voice_equalizer_phase"
    )

    // Voice-synced cue: text ONLY renders while muezzin voice is actively playing and not muted
    val isVoiceAudible = isAudioPlaying && alarmVolumePercent > 0
    val activeCue = remember(isVoiceAudible, muezzinId, isFajr, isShortMode, audioPositionMs, audioDurationMs) {
        if (!isVoiceAudible) {
            null
        } else {
            AdhanVisualCatalog.resolveSyncedCue(
                muezzinId = muezzinId,
                isFajr = isFajr,
                isShortMode = isShortMode,
                positionMs = audioPositionMs,
                durationMs = audioDurationMs
            )
        }
    }

    val currentPhoto = photos[activePhotoIndex]

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF07110D))
            .testTag("adhan_time_screen")
    ) {
        // Full-bleed smoothly moving & crossfading mosque scenes
        Crossfade(
            targetState = currentPhoto,
            animationSpec = tween(durationMillis = 1_800, easing = FastOutSlowInEasing),
            label = "mosque_photo_crossfade",
            modifier = Modifier.fillMaxSize()
        ) { photo ->
            val directionSign = if (photos.indexOf(photo) % 2 == 0) 1f else -1f
            Image(
                painter = painterResource(id = photo.drawableResId),
                contentDescription = photo.titleAr,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = kenBurnsScale
                        scaleY = kenBurnsScale
                        translationX = kenBurnsDriftX * directionSign
                        translationY = kenBurnsDriftY
                    }
                    .testTag("adhan_mosque_image")
            )
        }

        // Subtle animated golden dawn shimmer + top/bottom edge scrims ONLY,
        // keeping the center open so mosque domes & minarets remain crisp and unobstructed
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFE6C875).copy(alpha = 0.14f * ambientGlowPulse),
                            Color.Transparent
                        ),
                        center = Offset(0.5f, 0.25f),
                        radius = 900f
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xA6040D09),
                        0.22f to Color.Transparent,
                        0.60f to Color.Transparent,
                        0.84f to Color(0xB8040C08),
                        1.0f to Color(0xEB030907)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar: Current Mosque Pill + X Close Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, Color(0xFFE6C875).copy(alpha = 0.55f)),
                    modifier = Modifier
                        .clickable { activePhotoIndex = (activePhotoIndex + 1) % photos.size }
                        .testTag("adhan_switch_photo_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            tint = Color(0xFFE6C875),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = currentPhoto.titleAr,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color(0xCC9B1C1C),
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                    shadowElevation = 6.dp
                ) {
                    IconButton(
                        onClick = onCloseAdhan,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("adhan_close_x_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "إغلاق وقفل الأذان",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Compact Prayer & Muezzin Header Pill (lets the animated mosque background dominate)
            Surface(
                shape = CircleShape,
                color = Color(0x990A2B1F),
                border = BorderStroke(1.dp, Color(0xFFE6C875).copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Mosque,
                        contentDescription = null,
                        tint = Color(0xFFE6C875),
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = "أذان $prayerName • $currentTimeText",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFDF8EC)
                    )
                }
            }

            if (muezzinName.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.34f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = Color(0xFFE6C875),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = muezzinName,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }
            }

            // Wide open window so animated mosque architecture shines uninterrupted
            Spacer(modifier = Modifier.weight(1f))

            // Floating Live-Synced Adhan Phrase Card:
            // Appears ONLY while the muezzin's voice is reciting, synced phrase-by-phrase!
            AnimatedVisibility(
                visible = activeCue != null,
                enter = fadeIn(tween(450)) +
                    slideInVertically(tween(450)) { it / 3 } +
                    scaleIn(tween(450), initialScale = 0.96f),
                exit = fadeOut(tween(380)) +
                    slideOutVertically(tween(380)) { it / 4 } +
                    scaleOut(tween(380), targetScale = 0.97f),
                label = "adhan_voice_only_phrase"
            ) {
                val cue = activeCue
                if (cue != null) {
                    val cueSpan = (cue.endMs - cue.startMs).coerceAtLeast(1L).toFloat()
                    val cueProgress = ((audioPositionMs - cue.startMs).coerceIn(0L, cueSpan.toLong()) / cueSpan)
                        .coerceIn(0f, 1f)

                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = Color(0x9C05150F),
                        border = BorderStroke(1.2.dp, Color(0xFFE6C875).copy(alpha = 0.72f)),
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("adhan_current_phrase_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GraphicEq,
                                    contentDescription = null,
                                    tint = Color(0xFFE6C875),
                                    modifier = Modifier
                                        .size(16.dp)
                                        .graphicsLayer {
                                            scaleY = 0.75f + 0.45f * kotlin.math.abs(
                                                kotlin.math.sin(voiceEqualizerPhase * Math.PI * 2.0).toFloat()
                                            )
                                        }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = cue.sectionLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFE6C875),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            AnimatedContent(
                                targetState = cue.text,
                                transitionSpec = {
                                    (fadeIn(tween(420)) + slideInVertically(tween(420)) { 18 }) togetherWith
                                        (fadeOut(tween(320)) + slideOutVertically(tween(320)) { -18 })
                                },
                                label = "adhan_synced_phrase_text"
                            ) { phraseText ->
                                Text(
                                    text = phraseText,
                                    style = TextStyle(
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 31.sp,
                                        lineHeight = 48.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFFFBF0),
                                        textAlign = TextAlign.Center,
                                        shadow = Shadow(
                                            color = Color.Black.copy(alpha = 0.78f),
                                            offset = Offset(0f, 3f),
                                            blurRadius = 10f
                                        )
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            LinearProgressIndicator(
                                progress = { cueProgress },
                                color = Color(0xFFE6C875),
                                trackColor = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .fillMaxWidth(0.68f)
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .testTag("adhan_cue_progress")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Mosque Slideshow Dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                photos.forEachIndexed { idx, _ ->
                    Surface(
                        shape = CircleShape,
                        color = if (idx == activePhotoIndex) Color(0xFFE6C875) else Color.White.copy(alpha = 0.45f),
                        modifier = Modifier
                            .size(width = if (idx == activePhotoIndex) 18.dp else 7.dp, height = 7.dp)
                            .clickable { activePhotoIndex = idx }
                    ) {}
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Compact Live Alarm Volume Bar (Raise / Lower / Slider for STREAM_ALARM)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xBA061711),
                border = BorderStroke(1.dp, Color(0xFFE6C875).copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("adhan_volume_bar")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Alarm,
                                contentDescription = null,
                                tint = Color(0xFFE6C875),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "صوت المنبه",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFDF8EC)
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFE6C875).copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, Color(0xFFE6C875).copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "$alarmVolumePercent%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFE59D),
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 2.dp)
                                    .testTag("adhan_volume_percent_text")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = onLowerAlarmVolume,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = Color.White.copy(alpha = 0.14f),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("adhan_volume_down_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeDown,
                                contentDescription = "توطية صوت المنبه"
                            )
                        }

                        Slider(
                            value = alarmVolumePercent.toFloat(),
                            onValueChange = { onSetAlarmVolumePercent(it.toInt()) },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFFE6C875),
                                activeTrackColor = Color(0xFFE6C875),
                                inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("adhan_volume_slider")
                        )

                        FilledTonalIconButton(
                            onClick = onRaiseAlarmVolume,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = Color(0xFFE6C875).copy(alpha = 0.28f),
                                contentColor = Color(0xFFFFFBF0)
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("adhan_volume_up_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "تعلية صوت المنبه"
                            )
                        }
                    }
                }
            }
        }
    }
}
