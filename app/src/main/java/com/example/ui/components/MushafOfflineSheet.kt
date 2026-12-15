package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.QuranCatalog
import com.example.data.remote.MushafOfflineDownloadState
import com.example.data.remote.MushafOfflineScope
import com.example.data.remote.MushafOfflineSummary
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MushafOfflineSheet(
    currentPage: Int,
    summary: MushafOfflineSummary,
    downloadState: MushafOfflineDownloadState,
    onStartDownload: (MushafOfflineScope) -> Unit,
    onCancelDownload: () -> Unit,
    onClearCache: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val currentSurah = QuranCatalog.findSurahForPage(currentPage)
    val currentJuz = QuranCatalog.findJuzForPage(currentPage)
    val storageMb = String.format(Locale.US, "%.1f", summary.storageBytes / (1024f * 1024f))

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("mushaf_offline_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (summary.isFullIllustratedOffline) Icons.Default.DownloadDone else Icons.Default.CloudDownload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "تحميل المصحف للعمل بدون إنترنت",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "احفظ صفحات المصحف المصور داخل التطبيق للقراءة في أي وقت بدون نت",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Offline Storage Readiness Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "الصفحات المصورة المحفوظة:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${summary.cachedImagePages} / ${summary.totalPages} صفحة",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (summary.isFullIllustratedOffline) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("mushaf_offline_images_count")
                        )
                    }
                    LinearProgressIndicator(
                        progress = {
                            (summary.cachedImagePages.toFloat() / summary.totalPages.coerceAtLeast(1).toFloat())
                                .coerceIn(0f, 1f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "مساحة التخزين المستخدمة:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$storageMb MB • المصحف المصور (${summary.totalPages} صفحة)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.testTag("mushaf_offline_storage_size")
                        )
                    }
                }
            }

            // Live Progress Section when Downloading
            if (downloadState.isRunning) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    modifier = Modifier.testTag("mushaf_sheet_active_progress")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val total = downloadState.totalPages.coerceAtLeast(1)
                        val fraction = (downloadState.completedPages.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                        val pct = (fraction * 100f).toInt()
                        Text(
                            text = downloadState.currentPhaseLabelAr.ifBlank { downloadState.scope.titleAr },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "تم ${downloadState.completedPages} من $total ($pct%)" +
                                    if (downloadState.failedPages > 0) " • تعذّر ${downloadState.failedPages}" else "",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            OutlinedButton(
                                onClick = onCancelDownload,
                                modifier = Modifier.testTag("mushaf_offline_cancel_btn")
                            ) {
                                Icon(Icons.Default.PauseCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("إيقاف مؤقت")
                            }
                        }
                        Text(
                            text = "يتم حفظ كل صفحة فور تحميلها، ويمكنك استكمال الباقي في أي وقت.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            } else {
                // Full Illustrated Offline Download CTA
                Button(
                    onClick = { onStartDownload(MushafOfflineScope.FULL_ILLUSTRATED) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("mushaf_download_full_illustrated_btn")
                ) {
                    Icon(
                        imageVector = if (summary.isFullIllustratedOffline) Icons.Default.CheckCircle else Icons.Default.CloudDownload,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            summary.isFullIllustratedOffline ->
                                "المصحف المصور محمّل بالكامل بدون نت ✓"
                            summary.cachedImagePages > 0 ->
                                "استكمال تحميل المصحف المصور كاملاً (${summary.cachedImagePages}/604)"
                            else ->
                                "تحميل المصحف المصور كاملاً (٦٠٤ صفحة بدون نت)"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                // Partial Current Juz & Surah Quick Downloads
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onStartDownload(MushafOfflineScope.CURRENT_JUZ) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("mushaf_download_current_juz_btn")
                    ) {
                        Text("تحميل الجزء $currentJuz")
                    }
                    OutlinedButton(
                        onClick = { onStartDownload(MushafOfflineScope.CURRENT_SURAH) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("mushaf_download_current_surah_btn")
                    ) {
                        Text("سورة ${currentSurah.nameAr}")
                    }
                }
            }

            downloadState.summaryMessageAr?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (summary.storageBytes > 0L && !downloadState.isRunning) {
                    TextButton(
                        onClick = onClearCache,
                        modifier = Modifier.testTag("mushaf_clear_offline_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "حذف الصفحات المحملة",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("mushaf_offline_close_btn")
                ) {
                    Text("إغلاق")
                }
            }
        }
    }
}
