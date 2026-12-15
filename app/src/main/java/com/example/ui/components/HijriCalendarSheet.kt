package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.HijriCalendarCatalog
import com.example.domain.HijriCalendarCell
import java.util.TimeZone

private enum class OccasionFilter(val id: String, val labelAr: String) {
    ALL("all", "الكل"),
    HOLIDAYS("holidays", "الأجازات الرسمية"),
    RELIGIOUS("religious", "المناسبات الدينية")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HijriCalendarSheet(
    timeZoneId: String = TimeZone.getDefault().id,
    hijriDateAr: String = "",
    gregorianDateAr: String = "",
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val todayYmd = remember(timeZoneId) { HijriCalendarCatalog.todayHijriYmd(timeZoneId = timeZoneId) }
    var viewYear by remember { mutableIntStateOf(todayYmd.first) }
    var viewMonth by remember { mutableIntStateOf(todayYmd.second) }
    var selectedCell by remember { mutableStateOf<HijriCalendarCell?>(null) }
    var activeFilter by remember { mutableStateOf(OccasionFilter.ALL) }

    val monthCells = remember(viewYear, viewMonth, todayYmd) {
        HijriCalendarCatalog.buildHijriMonthCells(viewYear, viewMonth, todayYmd)
    }
    val todayOccasions = remember(todayYmd) {
        HijriCalendarCatalog.occasionsForHijriDate(todayYmd.second, todayYmd.third)
    }
    val upcomingList = remember(timeZoneId, activeFilter) {
        HijriCalendarCatalog.upcomingOccasions(
            timeZoneId = timeZoneId,
            holidaysOnly = activeFilter == OccasionFilter.HOLIDAYS
        ).filter { item ->
            when (activeFilter) {
                OccasionFilter.ALL -> true
                OccasionFilter.HOLIDAYS -> item.occasion.isOfficialHoliday
                OccasionFilter.RELIGIOUS -> !item.occasion.isOfficialHoliday
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp)
                .testTag("hijri_calendar_sheet")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "التقويم الهجري والمناسبات والأجازات",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = hijriDateAr.ifBlank {
                            HijriCalendarCatalog.formatHijri(todayYmd.first, todayYmd.second, todayYmd.third)
                        } + if (gregorianDateAr.isNotBlank()) " • $gregorianDateAr" else "",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("hijri_calendar_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "إغلاق التقويم الهجري"
                    )
                }
            }

            if (todayOccasions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Celebration,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "مناسبة اليوم: ${todayOccasions.joinToString(" • ") { it.titleAr }}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = todayOccasions.first().subtitleAr,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Interactive Hijri Month Calendar Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = {
                                if (viewMonth > 1) viewMonth-- else {
                                    viewMonth = 12
                                    viewYear--
                                }
                                selectedCell = null
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("hijri_prev_month_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "الشهر الهجري السابق"
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${HijriCalendarCatalog.monthName(viewMonth)} $viewYear هـ",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "اضغط على أي يوم لعرض التاريخ الميلادي والمناسبة",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = {
                                if (viewMonth < 12) viewMonth++ else {
                                    viewMonth = 1
                                    viewYear++
                                }
                                selectedCell = null
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("hijri_next_month_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "الشهر الهجري التالي"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Weekday headers (Sunday=1 .. Saturday=7)
                    Row(modifier = Modifier.fillMaxWidth()) {
                        HijriCalendarCatalog.arabicWeekDaysShort.forEach { dayLabel ->
                            Text(
                                text = dayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    val leadingBlanks = (monthCells.firstOrNull()?.dayOfWeekIndex ?: 1) - 1
                    val paddedCells: List<HijriCalendarCell?> = List(leadingBlanks) { null } + monthCells
                    val rows = paddedCells.chunked(7)

                    rows.forEach { weekRow ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (idx in 0 until 7) {
                                val cell = weekRow.getOrNull(idx)
                                if (cell == null) {
                                    Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                                } else {
                                    val hasHoliday = cell.occasions.any { it.isOfficialHoliday }
                                    val hasOccasion = cell.occasions.isNotEmpty()
                                    val isSelected = selectedCell?.hijriDay == cell.hijriDay &&
                                        selectedCell?.hijriMonth == cell.hijriMonth
                                    val bg = when {
                                        cell.isToday -> MaterialTheme.colorScheme.primary
                                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                                        hasHoliday -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f)
                                        hasOccasion -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                                        cell.isWhiteDay -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                                        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                                    }
                                    val fg = when {
                                        cell.isToday -> MaterialTheme.colorScheme.onPrimary
                                        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                                        hasHoliday -> MaterialTheme.colorScheme.onTertiaryContainer
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = bg,
                                        border = if (hasHoliday || cell.isWhiteDay) {
                                            BorderStroke(
                                                1.dp,
                                                if (hasHoliday) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                                            )
                                        } else null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clickable { selectedCell = cell }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "${cell.hijriDay}",
                                                fontSize = 12.sp,
                                                fontWeight = if (cell.isToday || hasOccasion) FontWeight.Bold else FontWeight.Medium,
                                                color = fg
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    selectedCell?.let { cell ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "${HijriCalendarCatalog.formatHijri(cell.hijriYear, cell.hijriMonth, cell.hijriDay)} • يوافق ${cell.gregorianDateAr}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                val desc = when {
                                    cell.occasions.isNotEmpty() -> cell.occasions.joinToString(" | ") { "${it.titleAr} (${it.categoryLabelAr})" }
                                    cell.isWhiteDay -> "من الأيام البيض — يُستحب صيامها"
                                    else -> "يوم عادي في التقويم الهجري"
                                }
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "اللون الذهبي: إجازة رسمية • الأخضر الفاتح: مناسبة أو أيام بيض (١٣-١٥)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "المناسبات والأجازات الإسلامية القادمة",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OccasionFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        label = { Text(filter.labelAr) },
                        modifier = Modifier.testTag("hijri_filter_${filter.id}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("hijri_occasions_list")
            ) {
                upcomingList.forEach { item ->
                    val occ = item.occasion
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (occ.isOfficialHoliday) {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                        },
                        border = BorderStroke(
                            0.8.dp,
                            if (occ.isOfficialHoliday) {
                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (occ.isOfficialHoliday) {
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f)
                                } else {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (occ.isOfficialHoliday) Icons.Default.Celebration else Icons.Default.Star,
                                        contentDescription = null,
                                        tint = if (occ.isOfficialHoliday) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = occ.titleAr,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${item.hijriDateAr} • ${item.gregorianDateAr}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = occ.subtitleAr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (occ.isOfficialHoliday) {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    }
                                ) {
                                    Text(
                                        text = occ.categoryLabelAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (occ.isOfficialHoliday) {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = when (item.daysRemaining) {
                                        0 -> "اليوم"
                                        1 -> "غداً"
                                        else -> "بعد ${item.daysRemaining} يوم"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
