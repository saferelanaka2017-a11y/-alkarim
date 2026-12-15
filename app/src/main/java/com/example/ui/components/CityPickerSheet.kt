package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.BuiltInCities
import com.example.data.model.CityLocation
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CityPickerSheet(
    currentLocation: CityLocation,
    isDetectingGps: Boolean,
    isSyncingOnline: Boolean = false,
    onRequestGpsLocation: () -> Unit,
    onSelectCity: (CityLocation) -> Unit,
    onSearchOnlineCity: (String, String, (Boolean) -> Unit) -> Unit = { _, _, cb -> cb(false) },
    onDismiss: () -> Unit
) {
    var modeTab by remember { mutableIntStateOf(0) } // 0 = Built-in, 1 = Online, 2 = Manual coords
    var query by remember { mutableStateOf("") }

    var onlineCity by remember { mutableStateOf("") }
    var onlineCountry by remember { mutableStateOf("") }

    var manualName by remember { mutableStateOf(currentLocation.nameAr) }
    var manualCountry by remember { mutableStateOf(currentLocation.countryAr) }
    var manualLat by remember { mutableStateOf(currentLocation.latitude.toString()) }
    var manualLon by remember { mutableStateOf(currentLocation.longitude.toString()) }
    var manualTz by remember { mutableStateOf(currentLocation.timeZoneId) }
    var manualError by remember { mutableStateOf<String?>(null) }

    val commonTimeZones = remember {
        listOf(
            currentLocation.timeZoneId,
            TimeZone.getDefault().id,
            "Asia/Riyadh",
            "Africa/Cairo",
            "Asia/Dubai",
            "Asia/Amman",
            "Asia/Baghdad",
            "Africa/Casablanca",
            "Europe/Istanbul",
            "Europe/London",
            "America/New_York"
        ).distinct()
    }

    val filteredCities = remember(query) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) BuiltInCities.all
        else BuiltInCities.all.filter {
            it.nameAr.contains(trimmed, ignoreCase = true) ||
                it.countryAr.contains(trimmed, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "اختيار المنطقة والموقع",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "حدّد منطقتك عبر GPS أو القائمة أو البحث أونلاين أو بإدخال الإحداثيات يدوياً",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = modeTab == 0,
                    onClick = { modeTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                    modifier = Modifier.testTag("region_mode_list")
                ) {
                    Text("المدن وGPS", maxLines = 1)
                }
                SegmentedButton(
                    selected = modeTab == 1,
                    onClick = { modeTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                    modifier = Modifier.testTag("region_mode_online")
                ) {
                    Text("أونلاين", maxLines = 1)
                }
                SegmentedButton(
                    selected = modeTab == 2,
                    onClick = { modeTab = 2 },
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                    modifier = Modifier.testTag("region_mode_manual")
                ) {
                    Text("يدوي", maxLines = 1)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (modeTab) {
                0 -> {
                    Button(
                        onClick = onRequestGpsLocation,
                        enabled = !isDetectingGps,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("gps_detect_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        if (isDetectingGps) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("جاري تحديد موقعك عبر GPS...")
                        } else {
                            Icon(Icons.Default.MyLocation, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("تحديد موقعي تلقائياً عبر GPS")
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("city_search_input"),
                        placeholder = { Text("ابحث باسم المدينة أو الدولة...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "بحث") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredCities, key = { "${it.nameAr}_${it.countryAr}" }) { city ->
                            val isSelected = !currentLocation.isGpsDetected &&
                                currentLocation.nameAr == city.nameAr &&
                                currentLocation.countryAr == city.countryAr

                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectCity(city)
                                        onDismiss()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = city.nameAr,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = city.countryAr,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "محدد",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        if (filteredCities.isEmpty()) {
                            item {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                                Text(
                                    text = "لا توجد مدينة مطابقة — جرب تبويب «أونلاين» أو «يدوي» بالأعلى.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }
                }

                1 -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "ابحث عن أي مدينة أو منطقة في العالم لجلب إحداثياتها ومواقيت الصلاة المعتمدة أونلاين:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = onlineCity,
                            onValueChange = { onlineCity = it },
                            label = { Text("اسم المدينة (مثال: طنجة أو London)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("online_city_input")
                        )
                        OutlinedTextField(
                            value = onlineCountry,
                            onValueChange = { onlineCountry = it },
                            label = { Text("الدولة (اختياري، مثال: Morocco أو UK)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("online_country_input")
                        )
                        Button(
                            onClick = {
                                onSearchOnlineCity(onlineCity, onlineCountry) { success ->
                                    if (success) onDismiss()
                                }
                            },
                            enabled = onlineCity.isNotBlank() && !isSyncingOnline,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("online_city_fetch_btn")
                        ) {
                            if (isSyncingOnline) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("جاري البحث والمزامنة...")
                            } else {
                                Icon(Icons.Default.CloudDownload, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("جلب المنطقة والمواقيت أونلاين")
                            }
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 390.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = manualName,
                            onValueChange = { manualName = it; manualError = null },
                            label = { Text("اسم المنطقة أو المدينة") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("manual_region_name_input")
                        )
                        OutlinedTextField(
                            value = manualCountry,
                            onValueChange = { manualCountry = it },
                            label = { Text("الدولة") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = manualLat,
                                onValueChange = { manualLat = it; manualError = null },
                                label = { Text("خط العرض (Lat)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("manual_lat_input")
                            )
                            OutlinedTextField(
                                value = manualLon,
                                onValueChange = { manualLon = it; manualError = null },
                                label = { Text("خط الطول (Lon)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("manual_lon_input")
                            )
                        }
                        Text(
                            text = "المنطقة الزمنية",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(commonTimeZones) { tz ->
                                FilterChip(
                                    selected = manualTz == tz,
                                    onClick = { manualTz = tz },
                                    label = { Text(tz) }
                                )
                            }
                        }
                        manualError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Button(
                            onClick = {
                                val lat = manualLat.trim().toDoubleOrNull()
                                val lon = manualLon.trim().toDoubleOrNull()
                                if (manualName.isBlank()) {
                                    manualError = "يرجى كتابة اسم المنطقة"
                                } else if (lat == null || lat !in -90.0..90.0 || lon == null || lon !in -180.0..180.0) {
                                    manualError = "إحداثيات غير صالحة (العرض -90..90 والطول -180..180)"
                                } else {
                                    onSelectCity(
                                        CityLocation(
                                            nameAr = manualName.trim(),
                                            countryAr = manualCountry.trim().ifEmpty { "منطقة مخصصة" },
                                            latitude = lat,
                                            longitude = lon,
                                            timeZoneId = manualTz,
                                            isGpsDetected = false
                                        )
                                    )
                                    onDismiss()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("save_manual_region_btn")
                        ) {
                            Icon(Icons.Default.EditLocationAlt, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("حفظ المنطقة يدوياً")
                        }
                    }
                }
            }
        }
    }
}
