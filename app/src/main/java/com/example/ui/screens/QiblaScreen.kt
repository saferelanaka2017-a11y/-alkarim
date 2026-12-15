package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.CityLocation
import com.example.domain.QiblaCalculator
import com.example.sensor.CompassReading
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaScreen(
    location: CityLocation?,
    compassReading: CompassReading,
    onRequestGps: () -> Unit,
    onOpenCityPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (location == null) return

    val qiblaBearing = remember(location.latitude, location.longitude) {
        QiblaCalculator.calculateBearing(location.latitude, location.longitude)
    }
    val distanceKm = remember(location.latitude, location.longitude) {
        QiblaCalculator.distanceToKaabaKm(location.latitude, location.longitude)
    }
    val cardinalDir = remember(qiblaBearing) {
        QiblaCalculator.cardinalDirectionAr(qiblaBearing)
    }

    val delta = remember(compassReading.azimuthDegrees, qiblaBearing) {
        QiblaCalculator.shortestAngleDelta(compassReading.azimuthDegrees, qiblaBearing)
    }
    val isAligned = compassReading.hasCompassSensor && abs(delta) <= 4f

    // Continuous angle tracking to avoid 360->0 jump during rotation
    var continuousTargetAngle by remember { mutableFloatStateOf(-compassReading.azimuthDegrees) }
    LaunchedEffect(compassReading.azimuthDegrees) {
        val desired = -compassReading.azimuthDegrees
        var diff = (desired - continuousTargetAngle) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        continuousTargetAngle += diff
    }

    val animatedDialAngle by animateFloatAsState(
        targetValue = continuousTargetAngle,
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.85f),
        label = "qibla_dial_rotation"
    )

    val haptic = LocalHapticFeedback.current
    var wasAligned by remember { mutableStateOf(false) }
    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasAligned = isAligned
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "اتجاه القبلة الشريفة",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${location.nameAr} • ${qiblaBearing.roundToInt()}° نحو $cardinalDir",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Alignment status banner
        Surface(
            shape = MaterialTheme.shapes.large,
            color = if (isAligned) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
            },
            border = BorderStroke(
                1.dp,
                if (isAligned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = when {
                        !compassReading.hasCompassSensor -> Icons.Default.Info
                        isAligned -> Icons.Default.CheckCircle
                        else -> Icons.Default.Explore
                    },
                    contentDescription = null,
                    tint = if (isAligned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        !compassReading.hasCompassSensor ->
                            "مستشعر البوصلة غير متوفر — الزاوية المحسوبة ${qiblaBearing.roundToInt()}°"
                        isAligned ->
                            "أنت تواجه القبلة الآن بدقة"
                        delta > 0f ->
                            "أدِر الهاتف ${abs(delta).roundToInt()}° لليمين"
                        else ->
                            "أدِر الهاتف ${abs(delta).roundToInt()}° لليسار"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Astrolabe Qibla Compass Canvas
        val primaryColor = MaterialTheme.colorScheme.primary
        val secondaryColor = MaterialTheme.colorScheme.secondary
        val surfaceColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)
        val outlineColor = MaterialTheme.colorScheme.outline
        val onSurfaceColor = MaterialTheme.colorScheme.onSurface

        Box(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .fillMaxWidth(0.84f)
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                // Outer glow ring when aligned
                if (isAligned) {
                    drawCircle(
                        color = secondaryColor.copy(alpha = 0.20f),
                        radius = radius,
                        center = center
                    )
                }

                // Dial plate
                drawCircle(
                    color = surfaceColor,
                    radius = radius * 0.92f,
                    center = center
                )
                drawCircle(
                    color = if (isAligned) secondaryColor else primaryColor.copy(alpha = 0.7f),
                    radius = radius * 0.92f,
                    center = center,
                    style = Stroke(width = if (isAligned) 4.dp.toPx() else 2.dp.toPx())
                )

                // Fixed device heading marker at top
                drawLine(
                    color = primaryColor,
                    start = Offset(center.x, center.y - radius * 0.98f),
                    end = Offset(center.x, center.y - radius * 0.86f),
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Rotating compass rose + Qibla needle
                val dialRotation = if (compassReading.hasCompassSensor) animatedDialAngle else 0f
                rotate(degrees = dialRotation, pivot = center) {
                    // Degree ticks
                    for (deg in 0 until 360 step 10) {
                        val isMajor = deg % 90 == 0
                        val isMedium = deg % 30 == 0
                        val tickLen = when {
                            isMajor -> 16.dp.toPx()
                            isMedium -> 10.dp.toPx()
                            else -> 5.dp.toPx()
                        }
                        val rad = Math.toRadians(deg.toDouble() - 90.0)
                        val startR = radius * 0.86f
                        val endR = startR - tickLen
                        drawLine(
                            color = if (deg == 0) Color(0xFFE55353) else outlineColor,
                            start = Offset(
                                center.x + (startR * cos(rad)).toFloat(),
                                center.y + (startR * sin(rad)).toFloat()
                            ),
                            end = Offset(
                                center.x + (endR * cos(rad)).toFloat(),
                                center.y + (endR * sin(rad)).toFloat()
                            ),
                            strokeWidth = if (isMajor) 2.5.dp.toPx() else 1.2.dp.toPx()
                        )
                    }

                    // Qibla needle pointing to qiblaBearing on the rotated compass rose
                    rotate(degrees = qiblaBearing.toFloat(), pivot = center) {
                        val needleLength = radius * 0.68f
                        val tailLength = radius * 0.25f

                        val arrowPath = Path().apply {
                            moveTo(center.x, center.y - needleLength)
                            lineTo(center.x - 13.dp.toPx(), center.y)
                            lineTo(center.x + 13.dp.toPx(), center.y)
                            close()
                        }
                        drawPath(
                            path = arrowPath,
                            color = if (isAligned) secondaryColor else primaryColor
                        )

                        val tailPath = Path().apply {
                            moveTo(center.x, center.y + tailLength)
                            lineTo(center.x - 9.dp.toPx(), center.y)
                            lineTo(center.x + 9.dp.toPx(), center.y)
                            close()
                        }
                        drawPath(
                            path = tailPath,
                            color = onSurfaceColor.copy(alpha = 0.25f)
                        )

                        // Kaaba square beacon at the tip
                        val kaabaSize = 18.dp.toPx()
                        drawRect(
                            color = Color(0xFF141414),
                            topLeft = Offset(center.x - kaabaSize / 2f, center.y - needleLength - kaabaSize * 0.55f),
                            size = androidx.compose.ui.geometry.Size(kaabaSize, kaabaSize)
                        )
                        drawRect(
                            color = Color(0xFFE6B84D),
                            topLeft = Offset(center.x - kaabaSize / 2f, center.y - needleLength - kaabaSize * 0.25f),
                            size = androidx.compose.ui.geometry.Size(kaabaSize, kaabaSize * 0.18f)
                        )
                    }
                }

                // Center hub
                drawCircle(
                    color = onSurfaceColor,
                    radius = 7.dp.toPx(),
                    center = center
                )
                drawCircle(
                    color = primaryColor,
                    radius = 3.5.dp.toPx(),
                    center = center
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Info cards row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "المسافة إلى الكعبة",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$distanceKm كم",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "زاوية القبلة",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${qiblaBearing.roundToInt()}°",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (compassReading.needsCalibration) {
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.8f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "دقة البوصلة منخفضة — حرّك الهاتف على شكل رقم 8 في الهواء لمعايرة المستشعر المغناطيسي.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onRequestGps,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("qibla_gps_button")
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("تحديث GPS")
            }

            OutlinedButton(
                onClick = onOpenCityPicker,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("qibla_city_button")
            ) {
                Text("اختيار مدينة", textAlign = TextAlign.Center)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
