package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.QuranCatalog
import com.example.data.model.QuranReciter
import com.example.data.model.SurahInfo
import com.example.data.remote.QuranVerseSearchHit
import com.example.ui.theme.AmiriFontFamily

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuranGlobalSearchSheet(
    query: String,
    verseResults: List<QuranVerseSearchHit>,
    isSearchingVerses: Boolean,
    allReciters: List<QuranReciter>,
    onQueryChange: (String) -> Unit,
    onOpenMushafPage: (Int) -> Unit,
    onOpenInMuallim: (Int) -> Unit,
    onSelectReciter: (QuranReciter) -> Unit,
    onPlayReciterSample: (QuranReciter) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // 0 = All, 1 = Verses, 2 = Surahs, 3 = Reciters
    var scopeTab by remember { mutableIntStateOf(0) }

    val normalizedQuery = remember(query) {
        QuranTextFormatter.normalizeArabicForSearch(query)
    }

    val matchedSurahs: List<SurahInfo> = remember(normalizedQuery) {
        if (normalizedQuery.isEmpty()) {
            emptyList()
        } else {
            QuranCatalog.surahs.filter { surah ->
                QuranTextFormatter.normalizeArabicForSearch(surah.nameAr).contains(normalizedQuery) ||
                    QuranTextFormatter.normalizeArabicForSearch("سورة ${surah.nameAr}").contains(normalizedQuery) ||
                    surah.number.toString() == normalizedQuery
            }
        }
    }

    val matchedReciters: List<QuranReciter> = remember(normalizedQuery, allReciters) {
        if (normalizedQuery.isEmpty()) {
            emptyList()
        } else {
            allReciters.filter { reciter ->
                QuranTextFormatter.normalizeArabicForSearch(reciter.nameAr).contains(normalizedQuery) ||
                    QuranTextFormatter.normalizeArabicForSearch(reciter.styleAr).contains(normalizedQuery) ||
                    QuranTextFormatter.normalizeArabicForSearch(reciter.countryOrMosqueAr).contains(normalizedQuery)
            }.take(60)
        }
    }

    val quickSuggestions = remember {
        listOf(
            "الله لا إله إلا هو",
            "قل هو الله أحد",
            "ربنا آتنا في الدنيا",
            "الحصري",
            "المنشاوي",
            "عبد الباسط",
            "الكهف",
            "2:255"
        )
    }

    val visibleReciters = if (scopeTab == 0 || scopeTab == 3) matchedReciters else emptyList()
    val visibleSurahs = if (scopeTab == 0 || scopeTab == 2) matchedSurahs else emptyList()
    val visibleVerses = if (scopeTab == 0 || scopeTab == 1) verseResults else emptyList()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
                .testTag("quran_global_search_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "البحث الشامل في القرآن والمقرئين",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "بحث فوري في 6,236 آية بدون نت • 114 سورة • ${allReciters.size} مقرئ",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("global_search_close_btn")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق البحث")
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("ابحث عن آية، سورة، مقرئ، أو رقم آية مثل 2:255...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.testTag("global_search_clear_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_search_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = scopeTab == 0,
                        onClick = { scopeTab = 0 },
                        label = {
                            val total = matchedReciters.size + matchedSurahs.size + verseResults.size
                            Text(if (normalizedQuery.isEmpty()) "الكل" else "الكل ($total)")
                        },
                        modifier = Modifier.testTag("global_search_filter_all")
                    )
                }
                item {
                    FilterChip(
                        selected = scopeTab == 1,
                        onClick = { scopeTab = 1 },
                        label = { Text("الآيات (${verseResults.size})") },
                        modifier = Modifier.testTag("global_search_filter_verses")
                    )
                }
                item {
                    FilterChip(
                        selected = scopeTab == 2,
                        onClick = { scopeTab = 2 },
                        label = { Text("السور (${matchedSurahs.size})") },
                        modifier = Modifier.testTag("global_search_filter_surahs")
                    )
                }
                item {
                    FilterChip(
                        selected = scopeTab == 3,
                        onClick = { scopeTab = 3 },
                        label = { Text("المقرئون (${matchedReciters.size})") },
                        modifier = Modifier.testTag("global_search_filter_reciters")
                    )
                }
            }

            if (isSearchingVerses) {
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (normalizedQuery.isEmpty()) {
                Text(
                    text = "أمثلة للبحث السريع:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickSuggestions.forEach { sample ->
                        AssistChip(
                            onClick = { onQueryChange(sample) },
                            label = { Text(sample) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("global_search_results_list"),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (visibleSurahs.isNotEmpty()) {
                        item {
                            Text(
                                text = "السور (${visibleSurahs.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(visibleSurahs, key = { "surah_${it.number}" }) { surah ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onOpenMushafPage(surah.startPage)
                                        onDismiss()
                                    }
                                    .testTag("global_search_surah_${surah.number}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = surah.number.toString(),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "سورة ${surah.nameAr}",
                                            fontFamily = AmiriFontFamily,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${surah.revelationLabelAr} • ${surah.versesCount} آية • ص ${surah.startPage}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            onOpenInMuallim(surah.number)
                                            onDismiss()
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.RecordVoiceOver,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("المعلم")
                                    }
                                }
                            }
                        }
                    }

                    if (visibleReciters.isNotEmpty()) {
                        item {
                            Text(
                                text = "المقرئون (${visibleReciters.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        items(visibleReciters, key = { "reciter_${it.id}" }) { reciter ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectReciter(reciter)
                                        onDismiss()
                                    }
                                    .testTag("global_search_reciter_${reciter.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.GraphicEq,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = reciter.nameAr,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${reciter.styleAr} • ${reciter.countryOrMosqueAr}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onPlayReciterSample(reciter)
                                            onDismiss()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "استماع بصوت ${reciter.nameAr}",
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (visibleVerses.isNotEmpty()) {
                        item {
                            Text(
                                text = "الآيات الكريمة (${visibleVerses.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(
                            visibleVerses,
                            key = { "verse_${it.surahNumber}_${it.ayahNumber}" }
                        ) { hit ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onOpenMushafPage(hit.pageNumber)
                                        onDismiss()
                                    }
                                    .testTag("global_search_verse_${hit.surahNumber}_${hit.ayahNumber}")
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "سورة ${hit.surahNameAr} • آية ${hit.ayahNumber} • ص ${hit.pageNumber}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            TextButton(
                                                onClick = {
                                                    onOpenInMuallim(hit.surahNumber)
                                                    onDismiss()
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Default.RecordVoiceOver,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text("المعلم", style = MaterialTheme.typography.labelSmall)
                                            }
                                            IconButton(
                                                onClick = {
                                                    onOpenMushafPage(hit.pageNumber)
                                                    onDismiss()
                                                }
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.MenuBook,
                                                    contentDescription = "فتح في المصحف"
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = hit.textAr,
                                        fontFamily = AmiriFontFamily,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    if (visibleSurahs.isEmpty() && visibleReciters.isEmpty() && visibleVerses.isEmpty() && !isSearchingVerses) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "لا توجد نتائج مطابقة لـ \"$query\"",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "جرّب كلمات أوضح بدون تشكيل، أو ابحث باسم السورة أو اسم الشيخ، أو اكتب رقم الآية مثل 2:255",
                                    style = MaterialTheme.typography.bodySmall,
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
