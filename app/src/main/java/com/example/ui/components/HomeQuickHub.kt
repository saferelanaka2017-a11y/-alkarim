package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DayPrayerSchedule
import com.example.data.model.PrayerTimeEntry
import com.example.domain.PrayerTimesCalculator
import com.example.ui.theme.AmiriFontFamily

@Composable
fun FluidHeroPrayerCard(
    schedule: DayPrayerSchedule,
    muezzinName: String,
    prayerLogs: Map<String, Boolean>,
    onNavigateToMuezzins: () -> Unit,
    onPrayerEntryClick: (PrayerTimeEntry) -> Unit,
    currentBackgroundPresetName: String = "",
    onCycleBackground: (() -> Unit)? = null,
    nextOccasionSummary: String = "",
    onOpenHijriCalendar: (() -> Unit)? = null,
    onOpenDailyWisdom: (() -> Unit)? = null,
    dailyWisdomSynced: Boolean = false,
    modifier: Modifier = Modifier
) {
    val nextPrayer = schedule.nextPrayer
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.outlineVariant

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
        ),
        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.34f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            primaryColor.copy(alpha = 0.16f),
                            secondaryColor.copy(alpha = 0.08f),
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.0f)
                        )
                    )
                )
        ) {
            // Subtle architectural mosque dome & minaret silhouette watermark
            Canvas(
                modifier = Modifier
                    .matchParentSize()
            ) {
                val silhouetteColor = primaryColor.copy(alpha = 0.075f)
                val baseY = size.height * 0.72f
                val domeCenterX = size.width * 0.18f
                val domeRadius = size.height * 0.24f

                // Main dome arc
                drawArc(
                    color = silhouetteColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(domeCenterX - domeRadius, baseY - domeRadius),
                    size = Size(domeRadius * 2f, domeRadius * 2f)
                )
                // Dome base rectangle
                drawRect(
                    color = silhouetteColor,
                    topLeft = Offset(domeCenterX - domeRadius, baseY),
                    size = Size(domeRadius * 2f, size.height - baseY)
                )
                // Minaret spire on the left edge
                val minaretW = domeRadius * 0.34f
                val minaretX = domeCenterX - domeRadius - minaretW * 1.4f
                val minaretTop = baseY - domeRadius * 1.35f
                drawRect(
                    color = silhouetteColor,
                    topLeft = Offset(minaretX, minaretTop),
                    size = Size(minaretW, size.height - minaretTop)
                )
                val tipPath = Path().apply {
                    moveTo(minaretX, minaretTop)
                    lineTo(minaretX + minaretW / 2f, minaretTop - domeRadius * 0.45f)
                    lineTo(minaretX + minaretW, minaretTop)
                    close()
                }
                drawPath(path = tipPath, color = silhouetteColor)
            }

            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                // Top Row: Dates Pill & Active Muezzin Chip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (onOpenHijriCalendar != null) {
                                    Modifier
                                        .clickable(onClick = onOpenHijriCalendar)
                                        .testTag("home_hijri_calendar_pill")
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (onOpenHijriCalendar != null) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = "التقويم الهجري والمناسبات",
                                    tint = primaryColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = schedule.hijriDateAr,
                                style = MaterialTheme.typography.titleSmall,
                                color = primaryColor,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = schedule.gregorianDateAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (nextOccasionSummary.isNotBlank()) {
                            Text(
                                text = nextOccasionSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                        modifier = Modifier
                            .clickable(onClick = onNavigateToMuezzins)
                            .testTag("hero_muezzin_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = muezzinName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Center Countdown & Progress Ring
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "الصلاة القادمة",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = nextPrayer?.type?.arabicName ?: "الفجر",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "المتبقي ${PrayerTimesCalculator.formatCountdown(schedule.remainingMillis)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = primaryColor,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier.size(72.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = Stroke(width = 6.5.dp.toPx(), cap = StrokeCap.Round)
                            drawArc(
                                color = trackColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = stroke
                            )
                            drawArc(
                                color = primaryColor,
                                startAngle = -90f,
                                sweepAngle = 360f * schedule.progressToNext,
                                useCenter = false,
                                style = stroke
                            )
                        }
                        Text(
                            text = nextPrayer?.formattedTime ?: "--:--",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if ((onCycleBackground != null && currentBackgroundPresetName.isNotBlank()) || onOpenDailyWisdom != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onCycleBackground != null && currentBackgroundPresetName.isNotBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                                border = BorderStroke(0.5.dp, primaryColor.copy(alpha = 0.25f)),
                                onClick = onCycleBackground,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .defaultMinSize(minHeight = 30.dp)
                                    .testTag("home_cycle_mosque_bg_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoLibrary,
                                        contentDescription = "تبديل خلفية المسجد",
                                        tint = primaryColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "خلفية: $currentBackgroundPresetName",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (onOpenDailyWisdom != null) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.78f),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                                onClick = onOpenDailyWisdom,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 30.dp)
                                    .testTag("home_daily_wisdom_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = "حكمة اليوم",
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (dailyWisdomSynced) "حكمة اليوم • محدّثة" else "حكمة اليوم",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Horizontal 6-Prayer Quick Capsule Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hero_six_prayer_strip"),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    schedule.entries.forEach { entry ->
                        val isDone = prayerLogs[entry.type.id] == true
                        val pillBg by animateColorAsState(
                            targetValue = when {
                                entry.isNext -> primaryColor
                                isDone -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                            },
                            label = "strip_${entry.type.id}"
                        )
                        val pillTextColor = when {
                            entry.isNext -> MaterialTheme.colorScheme.onPrimary
                            isDone -> MaterialTheme.colorScheme.onSecondaryContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = pillBg,
                            border = if (entry.isNext) null else BorderStroke(
                                0.5.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            ),
                            onClick = { onPrayerEntryClick(entry) },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("strip_prayer_${entry.type.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 2.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = entry.type.arabicName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = pillTextColor,
                                        maxLines = 1
                                    )
                                    if (isDone && !entry.isNext) {
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(10.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = entry.formattedTime
                                        .replace(" ص", "")
                                        .replace(" م", ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = pillTextColor.copy(alpha = if (entry.isNext) 0.96f else 0.82f),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FlowingDhikrMarqueeBanner(
    isSpeaking: Boolean,
    onToggleSpeakSalawat: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("dhikr_marquee_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 2.dp, end = 12.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.material3.IconButton(
                onClick = onToggleSpeakSalawat,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("marquee_play_salawat_btn")
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isSpeaking) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = if (isSpeaking) "إيقاف الذكر الصوتي" else "تشغيل الذكر بالصوت",
                            tint = if (isSpeaking) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            Text(
                text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ  ✦  سُبْحَانَ اللَّهِ الْعَظِيمِ  ✦  لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ  ✦  اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى سَيِّدِنَا مُحَمَّدٍ  ✦  أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ",
                fontFamily = AmiriFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier
                    .weight(1f)
                    .basicMarquee(iterations = Int.MAX_VALUE)
            )
        }
    }
}

private data class QuickActionSpec(
    val tag: String,
    val labelAr: String,
    val icon: ImageVector,
    val accentRole: Int, // 0 = primary, 1 = secondary, 2 = tertiary
    val onClick: () -> Unit
)

@Composable
fun QuickActionsButtonHub(
    onOpenQuran: () -> Unit,
    onOpenReciters: () -> Unit,
    onOpenMuezzins: () -> Unit,
    onOpenAdhkar: () -> Unit,
    onOpenTasbih: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenHadith: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenNearbyMosques: () -> Unit,
    onShareSchedule: () -> Unit,
    modifier: Modifier = Modifier
) {
    val actions = listOf(
        QuickActionSpec("quick_btn_quran", "القرآن المصور", Icons.AutoMirrored.Filled.MenuBook, 0, onOpenQuran),
        QuickActionSpec("quick_btn_reciters", "المقرئون", Icons.Default.MusicNote, 1, onOpenReciters),
        QuickActionSpec("quick_btn_muezzins", "الأذان", Icons.AutoMirrored.Filled.VolumeUp, 2, onOpenMuezzins),
        QuickActionSpec("quick_btn_adhkar", "الأذكار", Icons.Default.AutoStories, 0, onOpenAdhkar),
        QuickActionSpec("quick_btn_tasbih", "المسبحة", Icons.Default.TouchApp, 1, onOpenTasbih),
        QuickActionSpec("quick_btn_qibla", "القبلة", Icons.Default.Explore, 2, onOpenQibla),
        QuickActionSpec("quick_btn_hadith", "الحديث", Icons.AutoMirrored.Filled.MenuBook, 0, onOpenHadith),
        QuickActionSpec("quick_btn_quiz", "اختبر نفسك", Icons.Default.Quiz, 1, onOpenQuiz),
        QuickActionSpec("quick_btn_nearby_mosques", "المساجد", Icons.Default.Mosque, 2, onOpenNearbyMosques),
        QuickActionSpec("quick_btn_share_app", "مشاركة", Icons.Default.Share, 0, onShareSchedule)
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("quick_actions_grid"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        actions.chunked(5).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                rowItems.forEach { item ->
                    val (bgColor, iconColor) = when (item.accentRole) {
                        0 -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f) to MaterialTheme.colorScheme.primary
                        1 -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.80f) to MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.78f) to MaterialTheme.colorScheme.tertiary
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                        ),
                        onClick = item.onClick,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 78.dp)
                            .testTag(item.tag)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = bgColor,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.labelAr,
                                        tint = iconColor,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = item.labelAr,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

fun openNearbyMosquesMap(context: Context, latitude: Double, longitude: Double) {
    val geoUri = Uri.parse("geo:$latitude,$longitude?q=${Uri.encode("مسجد")}")
    val geoIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val launchedGeo = runCatching { context.startActivity(geoIntent) }.isSuccess
    if (!launchedGeo) {
        val webUri = Uri.parse(
            "https://www.google.com/maps/search/?api=1&query=${Uri.encode("mosque")}&center=$latitude,$longitude"
        )
        val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(webIntent) }
    }
}

fun shareTodayPrayerTimes(
    context: Context,
    schedule: DayPrayerSchedule,
    cityName: String
) {
    val timesText = schedule.entries.joinToString("\n") { entry ->
        "• ${entry.type.arabicName}: ${entry.formattedTime}"
    }
    val shareMessage = buildString {
        appendLine("مواقيت الصلاة اليوم في $cityName")
        appendLine("${schedule.hijriDateAr} • ${schedule.gregorianDateAr}")
        appendLine()
        appendLine(timesText)
        appendLine()
        append("عبر تطبيق alkarim")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareMessage)
    }
    runCatching {
        context.startActivity(
            Intent.createChooser(intent, "مشاركة مواقيت الصلاة")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
