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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DhikrCategory
import com.example.data.local.DhikrEntity
import com.example.service.DhikrVoiceState
import com.example.ui.theme.AmiriFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AdhkarPagerView(
    adhkarList: List<DhikrEntity>,
    pagerState: PagerState,
    dhikrVoiceState: DhikrVoiceState,
    onSpeakDhikr: (String, String) -> Unit,
    onIncrementDhikr: (DhikrEntity) -> Unit,
    onDeleteCustomDhikr: (DhikrEntity) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val currentPage = pagerState.currentPage.coerceIn(0, (adhkarList.size - 1).coerceAtLeast(0))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 2.dp)
            .testTag("adhkar_pager_view")
    ) {
        // Compact position indicator + quick Next / Previous navigation controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    scope.launch {
                        if (currentPage > 0) pagerState.animateScrollToPage(currentPage - 1)
                    }
                },
                enabled = currentPage > 0,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier
                    .height(36.dp)
                    .testTag("prev_dhikr_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "الذكر السابق",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("السابق", style = MaterialTheme.typography.labelLarge)
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
            ) {
                Text(
                    text = "الذكر ${currentPage + 1} من ${adhkarList.size}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                        .testTag("dhikr_pager_counter")
                )
            }

            FilledTonalButton(
                onClick = {
                    scope.launch {
                        if (currentPage < adhkarList.lastIndex) {
                            pagerState.animateScrollToPage(currentPage + 1)
                        }
                    }
                },
                enabled = currentPage < adhkarList.lastIndex,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier
                    .height(36.dp)
                    .testTag("next_dhikr_btn")
            ) {
                Text("التالي", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "الذكر التالي",
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        HorizontalPager(
            state = pagerState,
            key = { index -> adhkarList[index].id },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { pageIndex ->
            val dhikr = adhkarList[pageIndex]
            val isDone = dhikr.currentCount >= dhikr.targetCount
            val categoryTitle = remember(dhikr.categoryId) {
                DhikrCategory.entries.firstOrNull { it.id == dhikr.categoryId }?.arabicTitle ?: "ذكر"
            }
            val performCountTap: () -> Unit = {
                if (!isDone) {
                    val willComplete = dhikr.currentCount + 1 >= dhikr.targetCount
                    haptic.performHapticFeedback(
                        if (willComplete) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                    )
                    onIncrementDhikr(dhikr)
                    if (willComplete) {
                        val nextPage = ((pageIndex + 1)..adhkarList.lastIndex)
                            .firstOrNull { adhkarList[it].currentCount < adhkarList[it].targetCount }
                            ?: (pageIndex + 1).takeIf { it <= adhkarList.lastIndex }
                        if (nextPage != null) {
                            scope.launch {
                                delay(220L)
                                pagerState.animateScrollToPage(nextPage)
                            }
                        }
                    }
                }
            }

            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = if (isDone) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                    }
                ),
                border = BorderStroke(
                    1.5.dp,
                    if (isDone) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(enabled = !isDone, onClick = performCountTap)
                    .testTag("pager_dhikr_card_${dhikr.id}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = categoryTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                            if (dhikr.isCustom) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Text(
                                        text = "مضاف محلياً",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val tag = "pager_dhikr_${dhikr.id}"
                            val isSpeakingThis = dhikrVoiceState.isSpeaking && dhikrVoiceState.activeTag == tag
                            IconButton(
                                onClick = { onSpeakDhikr(dhikr.arabicText, tag) },
                                modifier = Modifier.testTag("pager_dhikr_speak_${dhikr.id}")
                            ) {
                                Icon(
                                    imageVector = if (isSpeakingThis) Icons.Default.Stop else Icons.Default.Mic,
                                    contentDescription = if (isSpeakingThis) "إيقاف القراءة الصوتية" else "نطق الذكر بصوت مشاري راشد",
                                    tint = if (isSpeakingThis) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                            }
                            if (dhikr.isCustom) {
                                IconButton(onClick = { onDeleteCustomDhikr(dhikr) }) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "حذف الذكر",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = dhikr.arabicText,
                                fontFamily = AmiriFontFamily,
                                fontSize = 24.sp,
                                lineHeight = 42.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = dhikr.virtueOrSource,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        shape = CircleShape,
                        color = if (isDone) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        onClick = performCountTap,
                        enabled = !isDone,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("pager_dhikr_count_btn_${dhikr.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.TouchApp,
                                contentDescription = null,
                                tint = if (isDone) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isDone) {
                                    "اكتمل التكرار (${dhikr.targetCount}/${dhikr.targetCount})"
                                } else {
                                    "اضغط للتسبيح • ${dhikr.currentCount} من ${dhikr.targetCount}"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isDone) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddDhikrSheet(
    initialCategory: DhikrCategory,
    onDismiss: () -> Unit,
    onSave: (DhikrCategory, String, String, Int) -> Unit
) {
    var dhikrText by remember { mutableStateOf("") }
    var sourceText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(initialCategory) }
    var targetCount by remember { mutableIntStateOf(3) }
    val repeatChoices = listOf(1, 3, 7, 33, 100)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "إضافة ذكر جديد محلياً",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            OutlinedTextField(
                value = dhikrText,
                onValueChange = { dhikrText = it },
                label = { Text("نص الذكر أو الدعاء") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_dhikr_text_input")
            )
            OutlinedTextField(
                value = sourceText,
                onValueChange = { sourceText = it },
                label = { Text("الفضل أو المصدر (اختياري)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_dhikr_source_input")
            )
            Text(
                text = "التصنيف",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DhikrCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.arabicTitle) }
                    )
                }
            }
            Text(
                text = "عدد التكرار المطلوب",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeatChoices.forEach { count ->
                    FilterChip(
                        selected = targetCount == count,
                        onClick = { targetCount = count },
                        label = { Text("$count") }
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("إلغاء")
                }
                Button(
                    enabled = dhikrText.isNotBlank(),
                    onClick = { onSave(category, dhikrText, sourceText, targetCount) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_dhikr_button")
                ) {
                    Text("حفظ")
                }
            }
        }
    }
}
